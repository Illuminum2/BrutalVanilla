"""Compile a checked plan's dig_out (digging prey out of its burrow) into the kit's DigOut (#450).

    python3 tools/dig_plan.py badger

Shows the Java expression for DigOutDriver and what is still deferred. The names it uses are DigOut's (DigOut.Dig,
DigOut.Diet), HuntRoutine.Selector, FlightDriver.Gait and GroundPlan's Action and Duration. What a mob is as prey is
hunt_plan.prey_profiles.
"""
import json
import sys

import behaviour_check as bc
import hunt_plan

HOW = "dig"


def compile_dig(root, mob):
    """The DigOut expression and what of the plan's digging it does not play; None for a plan without dig_out."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    profile = plan["profile"]
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}: {message}")

    def duration(key, seconds):
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, key, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    digs = [n for n, b in behaviours.items() if b.get("template") == "dig_out"]
    if not digs:
        return None
    require(len(digs) == 1, "behaviours", f"expected one dig_out, found {' and '.join(digs)}")
    name, dig = digs[0], behaviours[digs[0]]
    key = f"behaviours.{name}"
    for field in sorted(dig.keys() - {"template", "starts", "sends", "dig", "finish", "hold"}):
        require(False, f"{key}.{field}", "not supported by the dig")
    defaults = vocab.templates["dig_out"]["numbers"]
    deferred = []

    # Its starts: hunger_above, with or without prey_within (all of them).
    starts = dig.get("starts", {})
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    found = {k: v for t in tests for k, v in t.items()}
    require(set(found) <= {"hunger_above", "prey_within"} and "hunger_above" in found
            and len(found) == sum(map(len, tests)), f"{key}.starts",
            "expected hunger_above, with or without prey_within (all of them)")
    hungry = found["hunger_above"]
    if "prey_within" in found:
        within = found["prey_within"]
        require(isinstance(within, (int, float)) and within > 0, f"{key}.starts.prey_within", "expected a positive number")
    else:
        # The sand cat names no reach for its dig: it digs for what its own hunt starts on, by hunt_plan's rule.
        hunts = [b for b in behaviours.values() if b.get("template") in hunt_plan.HUNTS]
        reach = [v for b in hunts for t in b.get("starts", {}).get("all", []) for k, v in t.items() if k == "prey_within"]
        require(len(reach) == 1, f"{key}.starts", "needs prey_within, as the plan has no hunt to take a reach from")
        within = min(reach[0], hunts[0].get("start_within", reach[0]))

    walk = profile["moves"].get("ground", {}).get("walk", 0)
    require(walk > 0, "profile.moves.ground.walk", "the dig walks to the burrow and needs a walk speed")

    slot = dig["dig"]
    require(set(slot) == {"action"}, f"{key}.dig", "expected an action")
    clip = slot["action"]
    require("loop" in clips[clip], f"{key}.dig.action", f"{clip} needs a hold loop to dig for a while")
    require("finish" in dig, f"{key}.finish", "needs a finish: without one nothing kills the prey it dug out")
    require(set(dig["finish"]) == {"action"}, f"{key}.finish", "expected an action")
    finish = dig["finish"]["action"]
    require("hit" in clips[finish].get("marks", {}), f"{key}.finish.action", f"{finish} has no hit mark for its strike")

    def selectors(entries):
        return f"List.of({', '.join(f'new HuntRoutine.Selector({quote(k)}, {quote(v)})' for e in entries for k, v in e.items())})"

    diets = []
    for i, entry in enumerate(plan["diet"]):
        if entry.get("takes") != "animal" or entry.get("how") != HOW:
            continue
        if "burrow" not in entry["where"]:
            deferred.append(f"diet[{i}] (dug for only at a burrow, it lists none)")
            continue
        for zone in sorted(set(entry["where"]) - {"burrow"}):
            deferred.append(f"diet[{i}].where {zone} (prey in the open is not dug for)")
        low, high = entry["mass"]
        diets.append(f"new DigOut.Diet({low}, {high}, {selectors(entry.get('never', []))}, "
                     f"{selectors(entry.get('prefers', []))}, {str(entry.get('own_species', False)).lower()})")
    require(diets, "diet", "no animals taken by dig at a burrow")

    meals = [n for n, b in behaviours.items() if b.get("template") == "eat_kill"]
    require(len(meals) == 1, "behaviours.eat_kill", f"expected one eat_kill, found {len(meals)}")
    eat_name, eat = meals[0], behaviours[meals[0]]
    eat_key = f"behaviours.{eat_name}"
    require(eat.get("starts") == {"has_food": True}, f"{eat_key}.starts", "expected has_food")
    eaten = eat["eat"]["action"]
    require("loop" in clips[eaten], f"{eat_key}.eat.action", f"{eaten} needs a hold loop")
    if eat.get("returns"):
        deferred.append(f"{eat_key}.returns (a dug-out kill is eaten at once)")

    for n, b in behaviours.items():
        if b.get("template") == "carry":
            deferred.append(f"{n} (a dug-out kill is eaten where it was dug)")
    # Digging makes noise (style/signals.toml), though the template names no signal; "" keeps a digger silent.
    signal = dig.get("sends", vocab.templates["dig_out"].get("sends", "noise"))
    if signal not in ("", "noise"):
        deferred.append(f"{name}.sends ({signal} is not sent)")
    deferred.append("the dug ground is not changed (no hole is left)")

    return (f"new DigOut(new DigOut.Dig({quote(name)}, {hungry}, {within}, {quote(mob)}, "
            f"new Gait(\"walk\", {walk}F), List.of({', '.join(diets)}), "
            f"new Action({quote(name)}, {quote(clip)}, {duration(key + '.hold', dig.get('hold', defaults['hold']))}), "
            f"{quote(finish)}), "
            f"new Action({quote(eat_name)}, {quote(eaten)}, "
            f"{duration(eat_key + '.hold', eat.get('hold', vocab.templates['eat_kill']['numbers']['hold']))}))"
            f"{'.heard()' if signal == 'noise' else ''}"), deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_dig(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled:
        print(f"DIG = {compiled[0]}\nDeferred: {', '.join(compiled[1])}.")
    else:
        print(f"{mob}: no dig_out.")


if __name__ == "__main__":
    main()
