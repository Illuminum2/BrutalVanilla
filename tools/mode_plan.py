"""Compile a checked plan's change_mode behaviours on the ground for the kit's ChangeMode (#385).

    python3 tools/mode_plan.py alpine_ibex

Shows the Java expression for new ChangeMode(mob, plan, site) and what is still deferred. A change_mode into a zone its
path goes through is a leap; one into the ground after a cross_water is a shake. A swimmer's haul out is swim_plan's.
"""
import json
import sys

import behaviour_check as bc


def compile_modes(root, mob):
    """The ChangeMode.Plan Java expression and the change_mode behaviours it does not play; None when it plays none."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    behaviours = bc.merged_behaviours(plan, bc.Vocab(root))
    clips = bc.Card(folder).clips
    quote = json.dumps
    hop = shake = None
    deferred = []
    for name, b in behaviours.items():
        if b.get("template") != "change_mode":
            continue
        starts, into, act = b.get("starts", {}), b.get("into"), b.get("act", {})
        playable = (set(b) == {"template", "starts", "act", "into"} and set(act) == {"action"}
                    and "loop" not in clips[act["action"]])
        if playable and not hop and into != "water" and starts == {"path_through": into}:
            hop = f"new ChangeMode.Hop({quote(name)}, {quote(act['action'])}, {quote(into)})"
        elif (playable and not shake and into == "ground" and set(starts) == {"after"}
              and behaviours.get(starts["after"], {}).get("template") == "cross_water"):
            shake = f"new ChangeMode.Shake({quote(name)}, {quote(act['action'])})"
        else:
            deferred.append(f"{name} (change_mode)")
    if not (hop or shake):
        return None
    return f"new ChangeMode.Plan({hop or 'null'}, {shake or 'null'})", deferred


if __name__ == "__main__":
    result = compile_modes(bc.ROOT, sys.argv[1])
    print("no change_mode the ground plays" if result is None else f"{result[0]}\nDeferred: {', '.join(result[1]) or 'none'}")
