"""Compile the solitary ground routines of a checked plan for the game kit.

    python3 tools/ground_plan.py bison [output.java]

With no output path, show the playable subset and what is still deferred.
"""
import json
import math
import sys
from pathlib import Path

import behaviour_check as bc


def compile_plan(root, mob):
    for level, file, key, text in bc.check(root, [mob]):
        if level == "error":
            raise ValueError(f"{file} {key}: {text}")
    folder = root / "mobs" / mob
    plan = bc.load_toml(folder / "behaviour.toml")
    vocab = bc.Vocab(root)
    clips = bc.Card(folder).clips
    routines, deferred = {}, []
    quote = json.dumps

    def require(ok, field, message):
        if not ok:
            raise ValueError(f"mobs/{mob}/behaviour.toml {key}.{field}: {message}")

    def only(table, allowed, prefix=""):
        for field in table.keys() - set(allowed):
            require(False, prefix + field, "not supported by the solitary ground routine")

    def duration(field):
        seconds = b.get(field, defaults[field])
        low, high = seconds if isinstance(seconds, list) else (seconds, seconds)
        require(0.05 <= low <= high <= 86400, field, "expected one tick to one day in seconds")
        return f"new Duration({round(low * 20)}, {round(high * 20)})"

    def action(slot, field, extra=()):
        only(b[slot], ["action", *extra], slot + ".")
        clip = b[slot]["action"]
        require("loop" in clips[clip], slot + ".action", f"{clip} needs a hold loop")
        return f"new Action({quote(name)}, {quote(clip)}, {duration(field)})"

    def speed(gait, field):
        value = plan["profile"]["moves"].get("ground", {}).get(gait, 0)
        require(math.isfinite(value) and value > 0, field, f"{gait} needs a positive profile.moves.ground speed")
        return f"{value}F"

    for name, b in bc.merged_behaviours(plan, vocab).items():
        key = f"behaviours.{name}"
        kind = b.get("template")
        if kind not in ("wander", "feed", "rest", "pastime"):
            deferred.append(name)
            continue
        require(kind not in routines, "template", f"only one {kind} supported")
        defaults = vocab.templates[kind]["numbers"]
        starts = b.get("starts", {})
        common = ["template", "starts"]
        if kind == "wander":
            only(b, common + ["move", "range"])
            only(b["move"], ["gait"], "move.")
            require(starts == {"idle": True}, "starts", "expected idle")
            gait = b["move"]["gait"]
            radius = b.get("range", defaults["range"])
            require(isinstance(radius, (int, float)) and 0 < radius < math.inf, "range", "expected a positive radius")
            value = f"new Wander({quote(name)}, {quote(gait)}, {speed(gait, 'move.gait')}, {radius})"
        elif kind == "feed":
            only(b, common + ["source", "feed", "move", "hold"])
            require(b["source"] == "grass", "source", "only grass is available")
            require(set(starts) == {"hunger_above"}, "starts", "expected hunger_above")
            only(b.get("move", {}), ["gait"], "move.")
            gait = b.get("move", {}).get("gait", b["feed"].get("gait"))
            if gait:
                require(b["feed"].get("gait", gait) == gait, "move.gait", "conflicts with feed.gait")
                require(gait in clips[b["feed"]["action"]].get("with", []), "move.gait", "not allowed while feeding")
            step = speed(gait, "move.gait") if gait else "0F"
            value = f"new Feed({action('feed', 'hold', ['gait'])}, {starts['hunger_above']}, {step})"
        elif kind == "rest":
            only(b, common + ["hold", "time", "wake", "wake_above"])
            tests = starts.get("all", [starts])
            require("all" not in starts or set(starts) == {"all"}, "starts", "expected a single all group")
            conditions = {k: v for t in tests for k, v in t.items()}
            require("tired_above" in conditions and set(conditions) <= {"tired_above", "time_is"}
                    and conditions.get("time_is", "night") in ("day", "night")
                    and len(conditions) == sum(map(len, tests)), "starts", "expected tired_above and optional day or night")
            time = conditions.get("time_is", "any").upper()
            value = f"new Rest({action('hold', 'time')}, {conditions['tired_above']}, Time.{time})"
        else:
            only(b, common + ["act", "hold"])
            tests = starts.get("all", [])
            require(set(starts) == {"all"} and len(tests) == 2 and {"idle": True} in tests,
                    "starts", "expected idle and now_and_then")
            minutes = next((t["now_and_then"] for t in tests if set(t) == {"now_and_then"}), 0)
            require(minutes > 0 and math.isfinite(minutes), "starts.now_and_then", "expected positive minutes")
            value = f"new Pastime({action('act', 'hold')}, {minutes})"
        routines[kind] = value

    for kind in ("wander", "feed", "rest"):
        if kind not in routines:
            raise ValueError(f"mobs/{mob}/behaviour.toml: missing {kind} routine")
    return routines, deferred


def main():
    if len(sys.argv) not in (2, 3):
        raise SystemExit(__doc__)
    mob = sys.argv[1]
    if mob not in bc.plan_ids(bc.ROOT):
        raise SystemExit(f"No plan for {mob!r}. Run from a checkout with mobs/<id>/behaviour.toml.")
    try:
        routines, deferred = compile_plan(bc.ROOT, mob)
    except ValueError as error:
        raise SystemExit(str(error))
    print(f"{mob}: {', '.join(routines)}. Deferred: {', '.join(deferred)} (including threat wakes).")
    if len(sys.argv) > 2:
        out = Path(sys.argv[2])
        out.parent.mkdir(parents=True, exist_ok=True)
        args = ",\n\t\t\t".join(routines.get(k, "null") for k in ("wander", "feed", "rest", "pastime"))
        out.write_text(f"""// Generated by tools/ground_plan.py from mobs/{mob}/behaviour.toml.
package brutalvanilla.lab.gen;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.*;

public final class {out.stem} {{
\tpublic static final GroundPlan PLAN = new GroundPlan(
\t\t\t{args});
}}
""", encoding="utf-8")


if __name__ == "__main__":
    main()
