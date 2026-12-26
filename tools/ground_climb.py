"""Compile a ground plan's climb up a tree, and the flee that leads to it, for the kit's GroundClimb."""
import json

from ground_time import PHASES, gate_of, java, phases

TREE = "tree"
OFF_TREE = {"not": {"in_zone": TREE}}
YOUNG = "young"


def merged(condition):
    """The tests of a condition or of its all, each once; None for any other shape."""
    tests = condition["all"] if set(condition) == {"all"} else [condition]
    # It climbs only when it is not in a tree already, so that test says nothing more.
    tests = [t for t in tests if t != OFF_TREE]
    found = {k: v for t in tests for k, v in t.items()}
    return found if len(found) == sum(map(len, tests)) else None


def compile_start(name, condition, behaviours):
    """One of its starts as Java, or None and the key it waits for."""
    found = merged(condition)
    open_phases = phases({"time_is": found.pop("time_is")}) if found and "time_is" in found else set(PHASES)
    known = {"after", "threat_within", "place_within", "tired_above", "idle", "now_and_then", "form_is"}
    unknown = ["all"] if found is None else sorted(set(found) - known)
    if not unknown:
        tree = found.get("place_within", {"place": TREE, "blocks": None})
        reasons = {"after", "threat_within", "tired_above", "now_and_then"} & set(found)
        unknown = [key for key, ok in (
            ("after", "after" not in found or behaviours.get(found["after"], {}).get("template") == "flee"),
            ("place_within", tree["place"] == TREE), ("form_is", found.get("form_is", YOUNG) == YOUNG),
            # Else it would climb whenever it is on the ground.
            ("not", bool(reasons))) if not ok]
    if unknown:
        return None, f"{name}.starts.{unknown[0]}"
    gate = gate_of(open_phases)
    time = f", {java(gate)}" if gate else ""
    infinite = "Double.POSITIVE_INFINITY"
    return (f"new GroundClimb.Start({str('after' in found).lower()}, {found.get('threat_within', infinite)}, "
            f"{found.get('tired_above', -1)}, {found.get('now_and_then', 0)}, "
            f"{infinite if tree['blocks'] is None else tree['blocks']}, {str('form_is' in found).lower()}{time})"), None


def about(behaviours, gait):
    """The name of the wander about the crown that GroundClimb runs, in the climb's own gait; None without one."""
    for name, b in behaviours.items():
        if (b.get("template") == "wander" and b.get("stay_in") == [TREE] and b["move"] == {"gait": gait}
                and b.keys() <= {"template", "move", "stay_in", "range", "starts"}
                and merged(b.get("starts", {})) == {"idle": True, "in_zone": TREE}):
            return name
    return None


def compile_ground_climb(plan, vocab, behaviours):
    """The Java GroundClimb.Plan of the plan's climb up a tree, or None; the behaviours without what it takes over, its
    template, a wander about the crown and a flee's way to a tree; and what of it waits, by key."""
    climbs = [n for n, b in behaviours.items() if b.get("template") == "climb"]
    if len(climbs) != 1:
        return None, behaviours, []
    name = climbs[0]
    climb = behaviours[name]
    moves = plan["profile"]["moves"]
    gait, ground = climb["move"].get("gait"), moves.get("ground", {})
    walks = [b["move"]["gait"] for b in behaviours.values() if b.get("template") == "wander"
             and ground.get(b["move"]["gait"], 0) > 0]
    waits = [f"{name}.{key}" for key in sorted(climb.keys() - {"template", "starts", "move", "to", "height"})]
    waits += [f"{name}.{key}" for key, ok in (("to", climb.get("to", TREE) == TREE),
                                              ("height", isinstance(climb.get("height", 0), int)),
                                              ("move.gait", moves.get("climb", {}).get(gait, 0) > 0 and walks)) if not ok]
    if waits:
        return None, behaviours, waits
    starts, deferred = [], []
    condition = climb.get("starts", {})
    for one in condition["any"] if set(condition) == {"any"} else [condition]:
        java, waiting = compile_start(name, one, behaviours)
        (starts if java else deferred).append(java or waiting)
    if not starts:
        return None, behaviours, deferred
    rest = {n: b for n, b in behaviours.items() if n != name}
    stay = "null"
    for n, b in rest.items():
        if b.get("template") == "flee" and b.get("to") == TREE:
            seconds = b.get("stay", vocab.templates["flee"]["numbers"]["stay"])
            low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
            stay = f"new Duration({round(low * 20)}, {round(high * 20)})"
            # What is left is a flight as any other; up in a tree it never starts one.
            rest[n] = {k: v for k, v in b.items() if k not in ("to", "stay")}
            tests = merged(b.get("starts", {}))
            if tests and len(tests) == 1:
                rest[n]["starts"] = tests
    wander, crown = about(rest, gait), ""
    if wander:
        blocks = rest.pop(wander).get("range", vocab.templates["wander"]["numbers"]["range"])
        crown = f", new GroundClimb.About({json.dumps(wander)}, {blocks})"
    height = f".upTo({climb['height']})" if "height" in climb else ""
    return (f"new GroundClimb.Plan({json.dumps(name)}, {json.dumps(gait)}, {moves['climb'][gait]}F, "
            f"{max(ground.values())}F, {ground[walks[0]]}F, List.of({', '.join(starts)}), {stay}{crown}){height}"), rest, deferred
