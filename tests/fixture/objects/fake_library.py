"""A stand-in for the object library's Java process, speaking its stdin/stdout protocol (tools/objects_bridge.py).

It makes a stick-and-cone tree for the tree family and a lump for the boulder family, from the seed, so the
review page and its tests run without Java. The input's environment can ask it to misbehave:
{"fake": "crash"} exits, "hang" stops answering, "garbage" writes a line that is not JSON;
"crash_once" and "hang_once" do so only while the file named by "marker" does not exist yet (and create it).
"""
import json
import os
import random
import sys
import time
from pathlib import Path

FAMILIES = {"aoa:fir": "tree", "aoa:mixed_boulder": "boulder"}     # what it knows without inline definitions
REVISION = "fake-1"


def tree(rng: random.Random, age: float) -> dict:
    height = max(1, round(1 + 15 * age))
    radius = max(0, round(3 * age))
    blocks = [[0, y, 0, "bark", "y"] for y in range(height - 1)]
    trunk = list(range(len(blocks)))
    branches, foliage = [{"id": "trunk", "parent": None, "blocks": trunk}], []
    for y in range(max(1, height // 3), height - 1, 2):
        reach = max(1, round(radius * (height - y) / height) + rng.choice((0, 1)))
        for k, (dx, dz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
            if rng.random() < 0.25:
                continue
            ids = []
            for step in range(1, reach + 1):
                ids.append(len(blocks))
                foliage.append(len(blocks))
                blocks.append([dx * step, y, dz * step, "foliage", "none"])
            branches.append({"id": f"b{y}-{k}", "parent": "trunk", "blocks": ids})
    foliage.append(len(blocks))
    blocks.append([0, height - 1, 0, "foliage", "none"])
    attachments = [{"pos": [0, 0, 0], "face": "north", "role": "bark", "branch": "trunk"}]
    return {"blocks": blocks, "branches": branches, "foliage": foliage, "attachments": attachments}


def boulder(rng: random.Random) -> dict:
    r = rng.uniform(1.2, 2.4)
    blocks = []
    for x in range(-2, 3):
        for y in range(0, 4):
            for z in range(-2, 3):
                if x * x + (y - 1) ** 2 * 1.6 + z * z <= r * r + rng.uniform(-0.6, 0.6):
                    blocks.append([x, y, z, "vein" if rng.random() < 0.15 else "bed", "none"])
    return {"blocks": blocks, "branches": [], "foliage": [], "attachments": []}


def misbehave(environment: dict):
    how = environment.get("fake")
    if how in ("crash_once", "hang_once"):
        marker = Path(environment["marker"])
        if marker.exists():
            return
        marker.touch()
        how = how.removesuffix("_once")
    if how == "crash":
        print("fake: crashing as asked", file=sys.stderr, flush=True)
        os._exit(3)
    if how == "hang":
        time.sleep(3600)
    if how == "garbage":
        print("this is not json", flush=True)


def result(item: dict, definitions: dict) -> dict:
    definition = item.get("definition")
    family = (definitions.get(definition) or {}).get("family") or FAMILIES.get(definition)
    if family is None:
        return {"ok": False, "error": {"code": "unknown_definition", "message": f"no definition {definition}",
                                       "path": "definition"}}
    seed = item.get("seed")
    if not isinstance(seed, str) or not seed.lstrip("-").isdigit() or not -2**63 <= int(seed) < 2**63:
        return {"ok": False, "error": {"code": "bad_seed", "message": "seed must be a decimal long", "path": "seed"}}
    rng = random.Random(int(seed))
    shape = tree(rng, float(item.get("age", 0.65))) if family == "tree" else boulder(rng)
    shape["meta"] = {"definition": definition, "seed": seed, "age": item.get("age"), "revision": REVISION}
    return {"ok": True, "object": shape}


def main():
    for line in sys.stdin:
        request = None
        try:
            request = json.loads(line)
            assert isinstance(request, dict) and isinstance(request["requests"], list)
        except (json.JSONDecodeError, AssertionError, KeyError):
            request_id = request.get("id") if isinstance(request, dict) else None
            print(json.dumps({"id": request_id, "error": {"code": "malformed_request", "message": "bad line"}}),
                  flush=True)
            continue
        for item in request["requests"]:
            misbehave(item.get("environment") or {})
        results = [result(item, request.get("definitions") or {}) for item in request["requests"]]
        print(json.dumps({"id": request["id"], "results": results}), flush=True)


if __name__ == "__main__":
    main()
