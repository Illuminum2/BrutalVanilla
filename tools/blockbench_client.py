#!/usr/bin/env python3
"""Call the Blockbench MCP's tools from Python scripts or the shell, without an MCP-capable harness.

    python tools/blockbench_client.py <tool> ['<json args>'] [--images <dir>]
    python tools/blockbench_client.py --batch calls.json [--images <dir>]   # [[tool, args], ...]
    python tools/blockbench_client.py --review '<request_review args>' [--minutes 30] [--images <dir>]

From a script:

    from blockbench_client import Blockbench
    with Blockbench(images="/abs/dir") as bb:
        bb.call("add_cubes", {"cubes": [...]})

It starts the server through blockbench_mcp.py (so the pinned build is used) and speaks MCP over
stdio. Text results come back as strings; image results are written as PNG files into `images`
and returned as their paths. A tool error raises BlockbenchError. Blockbench must be open with the
bridge plugin (docs/setup.md).
"""

import argparse
import base64
import json
import subprocess
import sys
import time
from pathlib import Path

LAUNCHER = Path(__file__).resolve().with_name("blockbench_mcp.py")
PROTOCOL = "2025-06-18"
# The bridge to Blockbench cuts any command after about 61 s, whatever wait_review's schema allows.
REVIEW_POLL_SECONDS = 50


class BlockbenchError(RuntimeError):
    """A tool call failed (JSON-RPC error or a tool result flagged isError)."""


class Blockbench:
    def __init__(self, images: str | Path | None = None):
        self.images = Path(images) if images else None
        self._next_id = 0
        # Continue after files already in the folder, so repeated runs never overwrite earlier images.
        self._image_count = len(list(self.images.glob("*.png"))) if self.images and self.images.is_dir() else 0
        self._proc: subprocess.Popen | None = None

    def __enter__(self) -> "Blockbench":
        self._proc = subprocess.Popen([sys.executable, str(LAUNCHER)], stdin=subprocess.PIPE,
                                      stdout=subprocess.PIPE, text=True, encoding="utf-8")
        self._request("initialize", {"protocolVersion": PROTOCOL, "capabilities": {},
                                     "clientInfo": {"name": "brutalvanilla-blockbench-client", "version": "1"}})
        self._send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return self

    def __exit__(self, *_exc) -> None:
        if self._proc:
            self._proc.stdin.close()
            self._proc.terminate()
            self._proc.wait(timeout=10)

    def tools(self) -> list[dict]:
        """The server's tool list with input schemas."""
        return self._request("tools/list", {})["tools"]

    def call(self, tool: str, args: dict | None = None) -> list[str]:
        """Run one tool; returns its text parts and saved image paths, in order."""
        result = self._request("tools/call", {"name": tool, "arguments": args or {}})
        parts = [self._content(c, tool) for c in result.get("content", [])]
        if result.get("isError"):
            raise BlockbenchError(f"{tool}: {' '.join(parts)}")
        return parts

    def review(self, args: dict, minutes: float = 30) -> str:
        """request_review, then wait_review until the person at Blockbench answers; returns the verdict text.

        Raises BlockbenchError when nobody has answered within `minutes` (a timeout is not approval).
        """
        parts = self.call("request_review", {"wait_seconds": 25, **args})
        review_id = _pending_review(parts[0])
        deadline = time.monotonic() + minutes * 60
        while review_id is not None:
            if time.monotonic() > deadline:
                raise BlockbenchError(f"review {review_id} still pending after {minutes:g} min; not approved")
            parts = self.call("wait_review", {"review_id": review_id, "wait_seconds": REVIEW_POLL_SECONDS})
            review_id = _pending_review(parts[0])
        return parts[0]

    def _content(self, item: dict, tool: str) -> str:
        if item["type"] == "text":
            return item["text"]
        if item["type"] == "image" and self.images:
            self.images.mkdir(parents=True, exist_ok=True)
            self._image_count += 1
            path = self.images / f"{self._image_count:03d}_{tool}.png"
            path.write_bytes(base64.b64decode(item["data"]))
            return str(path)
        return f"<{item['type']} not saved>"

    def _send(self, message: dict) -> None:
        self._proc.stdin.write(json.dumps(message) + "\n")
        self._proc.stdin.flush()

    def _request(self, method: str, params: dict) -> dict:
        self._next_id += 1
        self._send({"jsonrpc": "2.0", "id": self._next_id, "method": method, "params": params})
        while True:
            line = self._proc.stdout.readline()
            if not line:
                raise BlockbenchError("the Blockbench MCP server exited (see its stderr)")
            message = json.loads(line)
            if message.get("id") == self._next_id:
                if "error" in message:
                    raise BlockbenchError(f"{method}: {message['error'].get('message')}")
                return message["result"]


def _pending_review(text: str) -> str | None:
    """The review id while a review is still open, else None."""
    try:
        data = json.loads(text)
    except ValueError:
        return None
    return data.get("review_id") if isinstance(data, dict) and data.get("pending") else None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("tool", nargs="?")
    parser.add_argument("args", nargs="?", default="{}", help="JSON object of tool arguments")
    parser.add_argument("--batch", help="JSON file with a list of [tool, args] pairs")
    parser.add_argument("--review", help="request_review arguments (JSON); waits for the answer in Blockbench")
    parser.add_argument("--minutes", type=float, default=30, help="how long --review waits (default 30)")
    parser.add_argument("--images", help="directory for image results")
    ns = parser.parse_args()
    if sum(map(bool, (ns.tool, ns.batch, ns.review))) != 1:
        parser.error("give one of: a tool, --batch, --review")
    if ns.review:
        with Blockbench(ns.images) as bb:
            try:
                print(bb.review(json.loads(ns.review), ns.minutes))
            except BlockbenchError as err:
                print(f"ERROR {err}")
                return 1
        return 0
    calls = json.loads(Path(ns.batch).read_text(encoding="utf-8")) if ns.batch else [[ns.tool, json.loads(ns.args)]]
    with Blockbench(ns.images) as bb:
        for tool, args in calls:
            print(f"== {tool}")
            try:
                print("\n".join(bb.call(tool, args)))
            except BlockbenchError as err:
                print(f"ERROR {err}")
                return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
