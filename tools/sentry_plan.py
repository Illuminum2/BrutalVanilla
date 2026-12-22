"""Compile a plan's sentry behaviour into the kit's Sentry (#385).

    python3 tools/sentry_plan.py plains_zebra
"""
import json
import math
import sys

import behaviour_check as bc


def compile_sentry(root, mob):
    """The Java expression for a checked plan's one sentry, or None without one. Raises by key for what cannot run."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    vocab = bc.Vocab(root)
    behaviours = bc.merged_behaviours(bc.load_toml(folder / "behaviour.toml"), vocab)
    found = [(n, b) for n, b in behaviours.items() if b.get("template") == "sentry"]
    if not found:
        return None
    name, b = found[-1]

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{name}.{field}: {message}")

    require(len(found) == 1, "template", "only one sentry supported")
    for field in sorted(b.keys() - {"template", "starts", "watch", "hold"}):
        require(False, field, "not supported by a sentry")
    require(set(b["watch"]) == {"action"}, "watch", "expected an action")
    clip = b["watch"]["action"]
    require("loop" in bc.Card(folder).clips[clip], "watch.action", f"{clip} needs a hold loop")
    tests = {k: v for t in b.get("starts", {}).get("all", []) for k, v in t.items()}
    require(set(b.get("starts", {})) == {"all"} and len(tests) == len(b["starts"]["all"])
            and {"now_and_then", "none_running"} <= set(tests) <= {"now_and_then", "none_running", "group_state"},
            "starts", "expected now_and_then and none_running, alone or with group_state (all)")
    require(tests["none_running"] == name, "starts.none_running", "only the sentry itself")
    minutes = tests["now_and_then"]
    require(0 < minutes < math.inf, "starts.now_and_then", "expected a positive number")
    hold = b.get("hold", vocab.templates["sentry"]["numbers"]["hold"])
    low, high = hold if isinstance(hold, list) else (hold, hold)
    require(0.05 <= low <= high <= 86400, "hold", "expected one tick to one day in seconds")
    return (f"new Sentry(new Action({json.dumps(name)}, {json.dumps(clip)}, "
            f"new Duration({round(low * 20)}, {round(high * 20)})), {minutes}, {json.dumps(tests.get('group_state'))})")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    try:
        print(compile_sentry(bc.ROOT, sys.argv[1]) or f"{sys.argv[1]} has no sentry")
    except ValueError as error:
        sys.exit(str(error))
