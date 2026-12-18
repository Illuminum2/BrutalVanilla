"""The review page for procedural objects: a grid of generated trees or boulders, served on 127.0.0.1.

    python tools/objects_review.py --java-cmd "java -jar game/objects/build/libs/objects.jar" \\
        --definitions <folder of definition JSON>

The page (tools/review/objects/) asks for a batch of seeds of one definition at one age, shows the
objects in a WebGL grid and replays a chosen one from its inputs. The objects come from the object library's
Java process through tools/objects_bridge.py; reviewing needs no Minecraft. Each request carries the chosen
definition inline, read from its file at that moment, so an edited definition shows on the next Regenerate.

Routes: GET /api/definitions (id and family of each definition), POST /api/batch {definition, age, count}
(fresh seeds) or {definition, age, seeds} (these seeds, to see the same objects at another age), POST /api/replay {input} (one object from its retained inputs); any .html, .js, .css or .json
file under tools/review/objects/ by its path, / as index.html.
"""
import argparse
import json
import os
import secrets
import shlex
import signal
import sys
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from objects_bridge import BridgeError, ObjectBridge  # noqa: E402

PAGE = Path(__file__).resolve().parent / "review" / "objects"
PAGE_TYPES = {".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8",
              ".css": "text/css; charset=utf-8", ".json": "application/json; charset=utf-8"}
MAX_BATCH = 64
AGED_FAMILIES = {"tree"}        # families whose inputs carry an age (objects.md: "age where applicable")


def fresh_seed() -> str:
    """A uniformly drawn Java long as a decimal string."""
    return str(secrets.randbits(64) - 2**63)


class Definitions:
    """The definition files of a folder (*.json with an "id"), read again on every use so edits show at once."""

    def __init__(self, folder: Path):
        self.folder = folder

    def all(self) -> dict[str, dict]:
        found = {}
        for file in sorted(self.folder.glob("*.json")):
            try:
                definition = json.loads(file.read_text(encoding="utf-8"))
            except (OSError, json.JSONDecodeError):
                continue
            if isinstance(definition, dict) and isinstance(definition.get("id"), str):
                found[definition["id"]] = definition
        return found


class Review:
    """What the routes do, apart from HTTP: batches and replays through the bridge."""

    def __init__(self, bridge: ObjectBridge, definitions: Definitions):
        self.bridge, self.definitions = bridge, definitions

    def listing(self) -> dict:
        return {"definitions": [{"id": d["id"], "family": d.get("family")} for d in self.definitions.all().values()]}

    def batch(self, definition: str, age, count: int, seeds: list[str] | None = None) -> dict:
        inputs = [self._input(definition, seed, age) for seed in seeds or [fresh_seed() for _ in range(count)]]
        return self._generate(inputs)

    def replay(self, given: dict) -> dict:
        return self._generate([self._input(given.get("definition"), given.get("seed"), given.get("age"),
                                           given.get("environment") or {})])

    def _input(self, definition, seed, age, environment=None) -> dict:
        item = {"definition": definition, "seed": seed, "environment": environment or {}}
        family = self.definitions.all().get(definition, {}).get("family")
        if family in AGED_FAMILIES:
            item["age"] = age
        return item

    def _generate(self, inputs: list[dict]) -> dict:
        known = self.definitions.all()
        inline = {i["definition"]: known[i["definition"]] for i in inputs if i["definition"] in known}
        results = self.bridge.generate(inputs, inline)
        return {"results": [{"input": i, **r} for i, r in zip(inputs, results)]}


class Handler(BaseHTTPRequestHandler):
    review: Review          # set by serve()

    def log_message(self, *args):
        pass

    def do_GET(self):
        if self.path == "/api/definitions":
            return self._send(HTTPStatus.OK, self.review.listing())
        name = self.path.split("?")[0].lstrip("/") or "index.html"
        file = (PAGE / name).resolve()
        ctype = PAGE_TYPES.get(file.suffix)
        if ctype is None or ".." in name.split("/") or not file.is_relative_to(PAGE) or not file.is_file():
            return self._send(HTTPStatus.NOT_FOUND, {"error": {"code": "not_found", "message": self.path}})
        self._reply(HTTPStatus.OK, ctype, file.read_bytes())

    def do_POST(self):
        try:
            body = json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0))) or b"{}")
            if self.path == "/api/batch":
                seeds = body.get("seeds")
                if seeds is not None and not all(isinstance(s, str) for s in seeds):
                    raise ValueError("seeds must be decimal strings")
                count = len(seeds) if seeds is not None else int(body.get("count", 9))
                if not 1 <= count <= MAX_BATCH:
                    raise ValueError(f"count must be 1 to {MAX_BATCH}")
                return self._send(HTTPStatus.OK, self.review.batch(body.get("definition"), body.get("age"), count,
                                                                   seeds))
            if self.path == "/api/replay":
                return self._send(HTTPStatus.OK, self.review.replay(body.get("input") or {}))
            self._send(HTTPStatus.NOT_FOUND, {"error": {"code": "not_found", "message": self.path}})
        except (ValueError, AttributeError) as e:
            self._send(HTTPStatus.BAD_REQUEST, {"error": {"code": "bad_request", "message": str(e)}})
        except BridgeError as e:
            self._send(HTTPStatus.BAD_GATEWAY, {"error": e.error})

    def _send(self, status, data):
        self._reply(status, "application/json; charset=utf-8", json.dumps(data).encode("utf-8"))

    def _reply(self, status, ctype, body: bytes):
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)


def serve(review: Review, port: int) -> ThreadingHTTPServer:
    Handler.review = review
    return ThreadingHTTPServer(("127.0.0.1", port), Handler)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--java-cmd", default=os.environ.get("AOA_OBJECTS_JAVA"),
                        help="the library's process, e.g. 'java -jar objects.jar' (or $AOA_OBJECTS_JAVA)")
    parser.add_argument("--definitions", type=Path, default=os.environ.get("AOA_OBJECTS_DEFINITIONS"),
                        help="the folder of definition JSON files (or $AOA_OBJECTS_DEFINITIONS)")
    parser.add_argument("--port", type=int, default=8790)
    parser.add_argument("--timeout", type=float, default=30.0, help="seconds to wait for one batch")
    parser.add_argument("--log", type=Path, help="append the process's stderr to this file")
    args = parser.parse_args(argv)
    if not args.java_cmd or not args.definitions:
        parser.error("--java-cmd and --definitions are required (or $AOA_OBJECTS_JAVA, $AOA_OBJECTS_DEFINITIONS)")
    bridge = ObjectBridge(shlex.split(args.java_cmd), args.timeout, args.log)
    server = serve(Review(bridge, Definitions(Path(args.definitions))), args.port)
    signal.signal(signal.SIGTERM, signal.default_int_handler)     # stop as on Ctrl-C, closing the process
    print(f"objects review on http://127.0.0.1:{args.port}/ (Ctrl-C stops it)", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
        bridge.close()


if __name__ == "__main__":
    main()
