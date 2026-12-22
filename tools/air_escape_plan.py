"""The short flights of a ground animal (game/kit AirEscape): a flee in a flying gait, a fly_to that starts at a
threat, now and then, or hungry away from the zone it feeds in, and a soar that patrols when hungry. Part of
tools/ground_plan.py; one it cannot run is left to the ground routine's own refusal."""
import json
import math

import ground_time

FLEE_KEYS = {"template", "starts", "leave", "move", "arrive", "into", "distance", "sends"}
FLY_TO_KEYS = FLEE_KEYS - {"into"}
SOAR_KEYS = {"template", "starts", "move", "height", "time"}
# Blocks a patrol lands within; with its ring of 16 it stays within a wander's 32. Provisional: soar gives no range.
LANDING = (1, 16)


def _number(value):
    return isinstance(value, (int, float)) and 0 < value < math.inf


def _triggers(template, starts):
    """(threat_within, hurt, now_and_then, only a threat on the ground), or None for starts it cannot run."""
    if template == "flee":
        tests = starts["any"] if set(starts) == {"any"} else [starts]
        allowed = {"threat_within", "hurt"}
    elif set(starts) == {"now_and_then"}:
        return (0, 0, starts["now_and_then"], False) if _number(starts["now_and_then"]) else None
    else:
        tests = starts["all"] if set(starts) == {"all"} else [starts]
        allowed = {"threat_within"}
    ground_only = template == "fly_to" and {"not": {"threat_aerial": True}} in tests
    tests = [t for t in tests if not (ground_only and t == {"not": {"threat_aerial": True}})]
    found = {k: v for t in tests for k, v in t.items()}
    if len(found) != len(tests) or not found or not set(found) <= allowed or not all(map(_number, found.values())):
        return None
    # The game forgets who hit a mob after 5 s.
    if found.get("hurt", 0) > 5:
        return None
    return found.get("threat_within", 0), found.get("hurt", 0), 0, ground_only


def _to_zone(starts):
    """(hunger_above, zone) of a fly_to that starts hungry outside a zone, else None. It lands in that zone: nothing
    else ends the start."""
    tests = {k: v for t in starts.get("all", []) for k, v in t.items()}
    zone = tests.get("not", {}).get("in_zone")
    hunger = tests.get("hunger_above")
    fits = set(starts) == {"all"} and len(starts["all"]) == 2 and tests == {"hunger_above": hunger, "not": {"in_zone": zone}}
    return (hunger, zone) if fits and isinstance(zone, str) and _number(hunger) else None


def _patrol(name, b, speeds, numbers, clips):
    """The Flight of a soar that starts hungry, at its times of day if it has any, else None."""
    gait = b.get("move", {}).get("gait")
    height = b.get("height", numbers["height"])
    time = b.get("time", numbers["time"])
    low, high = time if isinstance(time, list) else (time, time)
    try:
        when, starts = ground_time.split(b.get("starts", {}))
    except ValueError:
        return None
    if (b.keys() - SOAR_KEYS or set(starts) != {"hunger_above"} or not _number(starts["hunger_above"])
            or not all(map(_number, (speeds.get(gait), height, low, high))) or low > high):
        return None
    leave, arrive = (json.dumps(a) if clips.get(a, {}).get("play") == "action" else "null"
                     for a in ("take_off", "land"))
    return (f"new AirEscape.Flight({json.dumps(name)}, {leave}, {json.dumps(gait)}, {speeds[gait]}F, {arrive}, "
            f"{LANDING[0]}, {LANDING[1]}, false, 0, 0, 0, false, false).patrolling({height}, {round(low * 20)}, "
            f"{round(high * 20)}, {starts['hunger_above']}, {ground_time.java(when)})")


def flights(plan, behaviours, templates, clips):
    """{behaviour name: the AirEscape.Flight expression} for those that run by air."""
    speeds = plan["profile"]["moves"].get("fly", {})
    out = {}
    for name, b in behaviours.items():
        kind = b.get("template")
        if kind == "soar" and (patrol := _patrol(name, b, speeds, templates[kind]["numbers"], clips)):
            out[name] = patrol
        if kind not in ("flee", "fly_to") or b.keys() - (FLEE_KEYS if kind == "flee" else FLY_TO_KEYS):
            continue
        gait = b.get("move", {}).get("gait")
        actions = [b[slot].get("action") if slot in b else None for slot in ("leave", "arrive")]
        distance = b.get("distance", templates[kind]["numbers"]["distance"])
        low, high = distance if isinstance(distance, list) else (distance, distance)
        triggers = _triggers(kind, b.get("starts", {}))
        zone = _to_zone(b.get("starts", {})) if kind == "fly_to" else None
        if zone:
            # The template flies to a place or a distance away: to a place it flies as near as it lies.
            triggers, low = (0, 0, 0, False), 1
        if (not _number(speeds.get(gait)) or triggers is None or b.get("into") not in (None, "tree")
                or b.get("sends", "") not in ("alarm", "") or not (_number(low) and _number(high) and low <= high)
                or any(a is not None and clips.get(a, {}).get("play") != "action" for a in actions)):
            continue
        within, hurt, minutes, ground_only = triggers
        leave, arrive = (json.dumps(a) if a else "null" for a in actions)
        out[name] = (f"new AirEscape.Flight({json.dumps(name)}, {leave}, {json.dumps(gait)}, {speeds[gait]}F, {arrive}, "
                     f"{low}, {high}, {str(b.get('into') == 'tree').lower()}, {within}, {round(hurt * 20)}, {minutes}, "
                     f"{str(b.get('sends') == 'alarm').lower()}, {str(ground_only).lower()}"
                     + (f", {zone[0]}, {json.dumps(zone[1])}" if zone else "") + ")")
    return out
