"""Compile a checked plan's carry on the ground into the kit's CarryKill (#450).

    python3 tools/carry_plan.py domestic_cat

Shows the Java expression a hunter's CarryDriver takes, and what of the carry is still deferred. A carry the ground
cannot run (one that swims, such as the otter's) is refused with its key, so the caller defers it by name.
"""
import json
import sys

import behaviour_check as bc
from ground_plan import WALKED

# A burrow's mouth lies on the ground: the place is where it stops, going in is not drawn.
CARRIED_TO = WALKED | {"burrow"}


def compile_carry(root, mob):
    """The CarryKill expression and what of the carry it does not play; None for a plan with no carry.

    Raises ValueError, naming the key, for a carry the ground routine cannot run."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    plan = bc.load_toml(root / "mobs" / mob / "behaviour.toml")
    vocab = bc.Vocab(root)
    behaviours = bc.merged_behaviours(plan, vocab)
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}: {message}")

    carries = [n for n, b in behaviours.items() if b.get("template") == "carry"]
    if not carries:
        return None
    require(len(carries) == 1, "behaviours", f"expected one carry, found {' and '.join(carries)}")
    name, carry = carries[0], behaviours[carries[0]]
    key = f"behaviours.{name}"
    for field in sorted(carry.keys() - {"template", "move", "to", "starts"}):
        require(False, f"{key}.{field}", "not supported by the carry")

    place = carry["to"]
    zone = vocab.places[place]["zone"]
    require(zone in CARRIED_TO, f"{key}.to", f"{place} is in {zone}, where the ground routine never goes")
    gait = carry["move"]["gait"]
    speed = plan["profile"]["moves"].get("ground", {}).get(gait, 0)
    require(speed > 0, f"{key}.move.gait", f"{gait} needs a positive profile.moves.ground speed")

    # Its starts: all of has_food and not at_place its to, and threat_within for one that carries only when disturbed.
    starts = carry.get("starts", {})
    tests = starts["all"] if set(starts) == {"all"} else [starts]
    has_food = [t for t in tests if t == {"has_food": True}]
    away = [t["not"]["at_place"] for t in tests if set(t) == {"not"} and set(t["not"]) == {"at_place"}]
    threat = [t["threat_within"] for t in tests if set(t) == {"threat_within"}]
    require(len(has_food) == 1 and len(away) == 1 and len(threat) <= 1 and len(tests) == 2 + len(threat),
            f"{key}.starts", "expected all of has_food and not at_place, with or without threat_within")
    require(away[0] == place, f"{key}.starts.not.at_place",
            f"waits until it is away from {away[0]}, but it carries to {place}")
    if threat:
        require(isinstance(threat[0], (int, float)) and threat[0] > 0, f"{key}.starts.threat_within",
                "expected a positive number")

    deferred = [f"{name} in its mouth (the kill is not drawn while carried)"]
    within = f"{float(threat[0])}" if threat else "null"
    return (f"new CarryKill({quote(name)}, new GroundRestPlace({quote(place)}, {quote(zone)}), "
            f"new Gait({quote(gait)}, {speed}F), {within})"), deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        compiled = compile_carry(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    if compiled:
        print(f"CARRY = {compiled[0]}\nDeferred: {', '.join(compiled[1])}.")
    else:
        print(f"{mob}: no carry.")


if __name__ == "__main__":
    main()
