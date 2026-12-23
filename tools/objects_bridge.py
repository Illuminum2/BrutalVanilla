"""The bridge to the object library's Java process: one persistent process, newline-delimited JSON.

The process reads one request per stdin line, {"id", "requests": [input, ...], "definitions": {id: definition}},
and writes one response line per request on stdout, {"id", "results": [...]} or {"id", "error": {...}}.
Diagnostics go to stderr, which the bridge keeps in a log file and in its last lines for error messages
(architecture/interfaces/objects.md in AOA, "Review bridge").

The bridge owns the process: it starts it on the first batch, numbers the requests, waits for the answer
with a timeout, restarts the process after a crash or a hang and sends the batch that was in flight once
more, and stops the process on close(). Seeds stay decimal strings throughout; nothing here parses them.
"""
import json
import queue
import subprocess
import threading
from collections import deque
from pathlib import Path

EOF = object()          # the reader's mark that stdout closed: the process ended
STDERR_TAIL = 20        # stderr lines kept for error messages


class BridgeError(Exception):
    """A batch that failed as a whole; `error` is the structured {"code", "message", "path"?} for the page."""

    def __init__(self, code: str, message: str, path=None):
        super().__init__(f"{code}: {message}")
        self.error = {"code": code, "message": message}
        if path is not None:
            self.error["path"] = path


class _Process:
    """One run of the Java process, with threads draining its stdout into a queue and its stderr into the log."""

    def __init__(self, command: list[str], log: Path | None):
        self.popen = subprocess.Popen(command, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                      stderr=subprocess.PIPE, text=True, encoding="utf-8", bufsize=1)
        self.lines: queue.Queue = queue.Queue()
        self.stderr = deque(maxlen=STDERR_TAIL)
        threading.Thread(target=self._read_stdout, daemon=True).start()
        self.last_words = threading.Thread(target=self._read_stderr, args=(log,), daemon=True)
        self.last_words.start()

    def _read_stdout(self):
        for line in self.popen.stdout:
            self.lines.put(line)
        self.lines.put(EOF)

    def _read_stderr(self, log: Path | None):
        out = log.open("a", encoding="utf-8") if log else None
        try:
            for line in self.popen.stderr:
                self.stderr.append(line.rstrip("\n"))
                if out:
                    out.write(line)
                    out.flush()
        finally:
            if out:
                out.close()

    def send(self, line: str):
        self.popen.stdin.write(line + "\n")
        self.popen.stdin.flush()

    def stop(self, grace: float = 2.0):
        try:
            self.popen.stdin.close()
            self.popen.wait(grace)
        except (OSError, subprocess.TimeoutExpired):
            self.popen.kill()
            self.popen.wait()


class _Lost(Exception):
    """The process crashed or hung on a batch: restart it and send the batch once more."""


class ObjectBridge:
    """Generates objects through the Java process; safe to call from several threads (one batch at a time)."""

    def __init__(self, command: list[str], timeout: float = 30.0, log: Path | None = None):
        self.command, self.timeout, self.log = command, timeout, log
        self.process: _Process | None = None
        self.restarts = 0                   # how often a crash or hang restarted the process, for tests and the log
        self._next_id = 0
        self._lock = threading.Lock()

    def generate(self, inputs: list[dict], definitions: dict | None = None) -> list[dict]:
        """The library's result for each input, in order: {"ok": true, "object"} or {"ok": false, "error"}.
        Raises BridgeError when the batch fails as a whole (twice lost, a request error, a malformed answer)."""
        request = {"requests": inputs}
        if definitions:
            request["definitions"] = definitions
        with self._lock:
            try:
                return self._send(request, len(inputs))
            except _Lost:
                self._restart()
            try:
                return self._send(request, len(inputs))
            except _Lost as lost:
                self._restart()
                raise BridgeError("process_lost", f"the Java process failed twice on this batch: {lost}") from None

    def close(self):
        with self._lock:
            if self.process:
                self.process.stop()
                self.process = None

    def _restart(self):
        if self.process:
            self.process.stop(grace=0)
        self.process = None
        self.restarts += 1

    def _send(self, request: dict, count: int) -> list[dict]:
        if self.process is None:
            try:
                self.process = _Process(self.command, self.log)
            except OSError as e:
                raise BridgeError("process_start", f"cannot start {self.command[0]}: {e}") from None
        self._next_id += 1
        request_id = str(self._next_id)
        try:
            self.process.send(json.dumps({"id": request_id, **request}))
        except OSError:
            raise _Lost("it closed its input") from None
        while True:
            try:
                line = self.process.lines.get(timeout=self.timeout)
            except queue.Empty:
                raise _Lost(f"no answer within {self.timeout:g} s") from None
            if line is EOF:
                raise _Lost(f"it exited ({self._stderr_tail()})")
            response = self._parse(line, request_id)
            if response is not None:
                return self._results(response, count)

    def _parse(self, line: str, request_id: str) -> dict | None:
        """The response to this request, or None for an earlier request's late answer, which is skipped."""
        try:
            response = json.loads(line)
        except json.JSONDecodeError:
            self._restart()         # the stream may be out of step with the requests: start clean
            raise BridgeError("malformed_response", f"not JSON: {line.strip()[:200]!r}") from None
        if not isinstance(response, dict):
            self._restart()
            raise BridgeError("malformed_response", f"not an object: {line.strip()[:200]!r}")
        if response.get("id") not in (request_id, None):
            return None
        if "error" in response:
            error = response["error"] if isinstance(response["error"], dict) else {"message": str(response["error"])}
            raise BridgeError(error.get("code", "request_error"), error.get("message", ""), error.get("path"))
        return response

    def _results(self, response: dict, count: int) -> list[dict]:
        results = response.get("results")
        if (not isinstance(results, list) or len(results) != count
                or not all(isinstance(r, dict) and isinstance(r.get("ok"), bool) for r in results)):
            raise BridgeError("malformed_response", f"expected {count} results with ok, got {str(results)[:200]}")
        return results

    def _stderr_tail(self) -> str:
        if self.process:
            # Its stdout ends before the process does, and what it says on stderr may still be on its way.
            self.process.last_words.join(1)
            try:
                self.process.popen.wait(1)
            except subprocess.TimeoutExpired:
                pass
        tail = list(self.process.stderr)[-3:] if self.process else []
        code = self.process.popen.poll() if self.process else None
        return f"exit code {code}" + (": " + " | ".join(tail) if tail else "")
