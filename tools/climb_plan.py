"""Compile the checked plan of an animal that lives in the crowns of trees into the kit's ClimbRoutine.

    python3 tools/climb_plan.py brown_throated_sloth

Such a plan wanders in the tree zone in a profile.moves.climb gait and feeds there. Shows the Java expression for the
ClimbRoutine and what is still deferred.
"""
import json
import math
import sys

import behaviour_check as bc
import threat_start
from ground_plan import rest_tests, unread_stand
from recovery_plan import compile_recovery
from young_plan import compile_carrier, compile_young

TREE = "tree"


def compile_climb(root, mob):
    """The Java expression by name and what the plan has that ClimbDriver does not play."""
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    behaviours = bc.merged_behaviours(plan, vocab)
    climbs = plan["profile"].get("moves", {}).get("climb", {})
    quote = json.dumps

    def require(ok, key, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml behaviours.{key}: {message}")

    def only(name, allowed):
        for field in sorted(behaviours[name].keys() - {"template", "starts", *allowed}):
            require(False, f"{name}.{field}", "not supported by the climb routine")

    def one(kind, takes=lambda b: True):
        names = [n for n, b in behaviours.items() if b.get("template") == kind and takes(b)]
        require(len(names) == 1, kind, f"expected one {kind} in the tree, found {len(names)}")
        return names[0], behaviours[names[0]]

    def tests_of(name):
        """The tests of an all, each once; empty for any other starts."""
        starts = behaviours[name].get("starts", {})
        tests = starts["all"] if set(starts) == {"all"} else []
        merged = {k: v for test in tests for k, v in test.items()}
        return merged if len(merged) == sum(map(len, tests)) else {}

    def action(name, slot):
        b = behaviours[name]
        require(set(b[slot]) == {"action"}, f"{name}.{slot}", "expected an action alone")
        clip = b[slot]["action"]
        require("loop" in clips[clip], f"{name}.{slot}.action", f"{clip} needs a hold loop")
        seconds = b.get("hold", vocab.templates[b["template"]]["numbers"]["hold"])
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, f"{name}.hold", "expected one tick to one day in seconds")
        return f"new Action({quote(name)}, {quote(clip)}, new Duration({round(low * 20)}, {round(high * 20)}))"

    def java_set(names):
        return f"Set.of({', '.join(map(quote, sorted(names)))})"

    # An animal of the crown wanders there and nowhere else for long; its other wanders wait.
    wander_name, wander = one("wander", lambda b: b.get("stay_in") == [TREE] and climbs.get(b["move"]["gait"], 0) > 0)
    only(wander_name, ["move", "stay_in", "range"])
    tests = tests_of(wander_name)
    minutes = tests.get("now_and_then", 0)
    require(set(tests) == {"now_and_then", "in_zone"} and tests["in_zone"] == TREE and 0 < minutes < math.inf,
            f"{wander_name}.starts", "expected now_and_then in_zone tree")
    gait = wander["move"]["gait"]
    radius = wander.get("range", vocab.templates["wander"]["numbers"]["range"])
    require(isinstance(radius, (int, float)) and 0 < radius < math.inf, f"{wander_name}.range", "expected blocks > 0")

    climb_name, climb = one("climb")
    only(climb_name, ["move", "to"])
    starts = climb.get("starts", {})
    require(climb.get("to") == TREE and climb["move"] == {"gait": gait}, climb_name, f"expected to tree in its {gait} gait")
    # Its other starts only ask it to climb where it does anyway: whenever it is out of the tree.
    require({"not": {"in_zone": TREE}} in starts.get("any", [starts]), f"{climb_name}.starts", "expected not in_zone tree")

    feed_name, feed = one("feed")
    only(feed_name, ["feed", "source", "hold"])
    require(set(feed.get("starts", {})) == {"hunger_above"}, f"{feed_name}.starts", "expected hunger_above")
    source = feed["source"]
    entries = [d for d in plan.get("diet", []) if d.get("source") == source]
    require(len(entries) == 1, f"{feed_name}.source", f"{source} needs one [[diet]] entry, not {len(entries)}")
    where, own = set(vocab.sources[source]["where"]), entries[0].get("where")
    require(TREE in (own or where), f"{feed_name}.source", f"{source} is never taken in the tree")

    rest_name, rest = one("rest")
    only(rest_name, ["lie", "hold", "wake", "wake_above"])
    conditions = rest_tests(rest.get("starts", {}))
    require(conditions and "tired_in_time" not in conditions, f"{rest_name}.starts",
            "expected tired_above, alone or with (all) or instead of (any) day or night")

    # Its way back to a trunk from the ground: the other wander, on its feet.
    walks = plan["profile"]["moves"].get("ground", {})
    crawl_name, crawl = next(((n, b) for n, b in behaviours.items() if b.get("template") == "wander"
                              and tests_of(n) == {"idle": True, "in_zone": "ground"}
                              and walks.get(b["move"]["gait"], 0) > 0), (None, None))
    crawls = "null"
    if crawl:
        only(crawl_name, ["move", "range"])
        blocks = crawl.get("range", vocab.templates["wander"]["numbers"]["range"])
        require(isinstance(blocks, (int, float)) and 0 < blocks < math.inf, f"{crawl_name}.range", "expected blocks > 0")
        crawls = (f"new Wander({quote(crawl_name)}, {quote(crawl['move']['gait'])}, {walks[crawl['move']['gait']]}F, "
                  f"{blocks})")

    # In water it swims as a ground animal that crosses it.
    swim_name, swim = next(((n, b) for n, b in behaviours.items() if b.get("template") == "cross_water"
                            and b.keys() <= {"template", "starts", "move"}
                            and b.get("starts", {}) in ({}, {"path_through": "water"})), (None, None))
    speed = swim and plan["profile"]["moves"].get("swim", {}).get(swim["move"].get("gait"), 0)
    swims = f"new Crossing({quote(swim_name)}, {quote(swim['move']['gait'])}, {speed}F)" if speed else "null"

    # It turns on what hit it, for one strike. It senses no other threat, so each of its starts needs a hit.
    def turns(b):
        ends = b.get("ends", {"beyond": b.get("give_up_beyond", 0)})
        starts = threat_start.alternatives(b.get("starts", {}))
        return (b.get("template") == "defend"
                and b.keys() <= {"template", "starts", "move", "strike", "ends", "give_up_beyond"}
                and set(b["strike"]) == {"action"} and set(ends) == {"beyond"} and ends["beyond"] > 0
                and walks.get(b["move"].get("gait"), 0) > 0 and not threat_start.check(starts)
                and all("hurt" in {k for k, _, _ in tests} <= {"hurt", "threat_within"}
                        and not any(negated for _, _, negated in tests) for tests in starts))

    defend_name, defend = next(((n, b) for n, b in behaviours.items() if turns(b)), (None, None))
    defends = "null"
    if defend:
        starts = threat_start.alternatives(defend["starts"])
        beyond = defend["ends"]["beyond"] if "ends" in defend else defend["give_up_beyond"]
        defends = (f"new Defend({quote(defend_name)}, {quote(defend['strike']['action'])}, "
                   f"{walks[defend['move']['gait']]}F, {round(threat_start.largest(starts, 'hurt') * 20)}, {beyond}, 0, "
                   f"{threat_start.java(starts, plan['profile']['mass'])})")

    # Idle in its tree it hangs under a branch: the driver finds the branch for this clip only.
    hang_name = next((n for n, b in behaviours.items() if b.get("template") == "pastime"
                      and b.keys() <= {"template", "starts", "act", "hold"} and b["act"] == {"action": "hang"}
                      and "loop" in clips["hang"] and tests_of(n) == {"idle": True, "in_zone": TREE}), None)
    hangs = action(hang_name, "act") if hang_name else "null"

    # Its alert keeps it awake, after a hit and while it senses a threat (HitRecovery): it does nothing else about it.
    recovery, no_recovery = compile_recovery(behaviours)
    alert_name = next((n for n, b in behaviours.items() if b.get("template") == "alert"), None) if not no_recovery else None
    played = {wander_name, climb_name, feed_name, rest_name, crawl_name, swim_name if speed else None, defend_name, hang_name,
              alert_name}
    deferred = [n for n in behaviours if n not in played]
    if alert_name:
        alert = behaviours[alert_name]
        if "watch" in alert:
            deferred.append(f"{alert_name}.watch (a climber only stays awake)")
        if alert.get("sends", vocab.templates["alert"]["sends"]):
            deferred.append(f"{alert_name}.sends (a climber sends no alarm)")
        if "hold" in alert:
            deferred.append(f"{alert_name}.hold (ends.threat_gone decides)")
    if not crawl:
        deferred.append(f"{climb_name} to a trunk that is not beside it (it does not crawl there)")
    if "wake_above" in rest:
        deferred.append(f"{rest_name}.wake_above (only a hit wakes a climber)")
    young, no_young = compile_young(plan)
    carrier = compile_carrier(plan)
    deferred += no_young if carrier == "null" else unread_stand(plan["profile"]["young"])
    if no_recovery:
        deferred.append(f"recovery after a hit ({no_recovery})")
    time = conditions.get("time_is")
    window = f"Gate.is(Phase.{time.upper()})" if time else "Gate.ANY"
    either = str("any" in rest["starts"]).lower()
    hurry = str(rest.get("wake", "release") == "hurry").lower()
    return {
        "routine": (f"new ClimbRoutine({quote(climb_name)}, "
                    f"new Wander({quote(wander_name)}, {quote(gait)}, {climbs[gait]}F, {radius}), {minutes}, "
                    f"new Feed({action(feed_name, 'feed')}, {feed['starts']['hunger_above']}, 0F, "
                    f"new GroundFood.Source({quote(source)}, {java_set(where)}), new GroundFood(List.of("
                    f"new GroundFood.Diet({quote(source)}, {java_set(own) if own else 'null'})))), "
                    f"new Rest({action(rest_name, 'lie')}, {conditions['tired_above']}, {window}, {either}, {hurry}, "
                    f"{rest.get('wake_above', 1.0)}, GroundRestPlace.ANYWHERE), {recovery}, {crawls}, {swims}, {defends}, "
                    f"{hangs}, {young}, {carrier})"),
    }, deferred


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        parts, deferred = compile_climb(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    for name, value in parts.items():
        print(f"{name}: {value}")
    print(f"Deferred: {', '.join(deferred)}.")


if __name__ == "__main__":
    main()
