"""How the game plays a mob's clips: the vocabulary's `play`, the card's [play] table, the rules
both put on the clips, and the play-data file that carries them to the game side
(docs/mobs/layout.md#the-play-table).

The game adds up the clips that play: a gait (or none, standing) as the carrier, one action at a
time (once, with an optional loop section the game repeats while it holds the action), and adders
on top: gestures, at random or when the game starts one, and looping ambients (breathing). In flight the
flight itself weighs the gaits and lays trims on them, still poses such as a steering tail
(docs/behaviour/working/flight.md).
Clips add their offsets, so an action or a gesture must start and end in the rest pose, and a loop
section must show the same pose at both its ends. A clip claims parts: a gait its legs, the parts
between them and the root and what the card adds (wings, a tail fin), an action what the card says, a
gesture the parts it moves; a claim quiets the others on that part.
"""
import json
import math
from fractions import Fraction
from pathlib import Path

import numpy as np

from . import bbmodel, gait, geometry

SIDES = ("right", "left")
SIDED = ("gesture", "trim")   # kinds whose clips may be <name>_right and <name>_left
LOOP_MODE = {"base": "loop", "gait": "loop", "action": "once", "gesture": "once", "ambient": "loop", "trim": "loop"}
# [play] keys: the kinds of clip that may have them. A gesture's claims are generated, and a gait's support
# (its claims in [play] add to it); base is no longer written (it is accepted with a warning).
KEYS = {"loop": ("action",), "base": ("action",), "claims": ("action", "gait"),
        "marks": ("base", "gait", "action", "gesture", "ambient"), "every": ("gesture",), "travel": ("action",),
        "hurry": ("action",), "height": ("action",), "hit": ("action",)}
CHANNELS = ("rotation", "position", "scale")
UNITS = {"rotation": "degrees", "position": "texels", "scale": "of scale"}
# Rest at the ends is exact up to the rounding of written keys; a loop section closes within what
# nobody sees (the fit tolerance of docs/mobs/animating.md is 0.5 degree, 0.05 texel, 0.002 of scale).
REST = {"rotation": 1e-3, "position": 1e-4, "scale": 1e-5}
SEAM = {"rotation": 0.2, "position": 0.02, "scale": 0.002}
# The pose at the end of a hurry stretch: the game fades the action out over its last 0.15 s, so a
# few degrees or half a texel off rest pass unseen; a lying or kneeling body is far outside it.
HURRY_REST = {"rotation": 5.0, "position": 0.5, "scale": 0.02}
# A loop section (the hold) carries everything the action is about, the ways in and out only get there and
# back (docs/mobs/animating.md#actions-and-loop-sections): a hold shorter than this, or than this share of the
# longer way, has most likely left its content in a way or is a sliver.
HOLD_LEAST = 1.0       # seconds
HOLD_SHARE = 1 / 3
GESTURE_LENGTH = 2.0   # seconds, the longest a gesture may be
STRIDE_SPREAD = 0.01   # a card's stride may differ this much (a share) from the one read from the clip
FILE_FORMAT = 3
# The card's [hit] table: the hit-only parts besides the collision box (docs/mobs/hitboxes.md), in blocks.
HIT_KEYS = ("along", "bottom", "top", "width", "length")
HIT_PARTS = 2         # at most, so a mob has 3 boxes at most with its collision box
HIT_LEAST = 0.5       # the least width, length and height of a part, as of the collision box (BodyShape.MIN_SIDE)
# How far a part may reach past the card's length or width at each end or side: the model's mass may sit off the
# centre (the bison's 0.31 toward the head), and a part is rounded to 0.05.
HIT_MARGIN = 0.35
# How far a part may reach past the collision box, on any axis at any facing (BodyShape.REACH). The game finds the
# entities a pick or a projectile may hit in an area 1 block around the ray's path (strictly), which the kit widens
# by 2 more, and clips their parts only; an arrow's own box widens that by 0.25 and its hit margin (up to 0.3)
# narrows it, to 2.95. 2.9 keeps clear.
HIT_REACH = 2.9
HIT_OVERHANG = 0.5    # the least overhang of the body past the collision box, at each end, that gets derived parts


def check_hit(add, card: dict) -> None:
    """The card's [hit] table and the places its actions give the parts ([play] hit), against the rules of
    docs/mobs/hitboxes.md; `add(what, fix)` reports. Parts and places that break a rule are dropped from the card,
    so the play data never carries them."""
    _check_parts(add, card)
    _check_held(add, card)


def derived_parts(size: dict) -> dict:
    """The parts the game gives a card of `size` without [hit] (BodyShape.derivedParts): one at each end of a body
    that overhangs the collision box by at least HIT_OVERHANG, from the end back to the box's face (or a copy of the
    box, if the overhang is shorter than its side), as high as the box."""
    side, height = max(size["width"], HIT_LEAST), max(size["height"], HIT_LEAST)
    overhang = (size["length"] - side) / 2
    if overhang < HIT_OVERHANG:
        return {}
    length = max(overhang, side)
    along = size["length"] / 2 - length / 2
    part = {"bottom": 0.0, "top": height, "width": side, "length": length}
    return {"head": {"along": along, **part}, "rump": {"along": -along, **part}}


def _check_parts(add, card: dict) -> None:
    table = card.get("hit")
    size = card.get("size")
    sized = isinstance(size, dict) and set(size) == {"length", "height", "width"} and all(
        _number(v) and v > 0 for v in size.values())
    if table is None:
        for name, part in (derived_parts(size) if sized else {}).items():
            problem = _hit_problem(part, size)
            if problem:
                add(f"the derived '{name}' part {problem[0]}",
                    "Write a [hit] table whose parts the game can find (docs/mobs/hitboxes.md#the-cards-hit)")
        return
    if not isinstance(table, dict):
        add("[hit] is not a table", "Make it a table of part = { along = .., bottom = .., top = .., width = .., "
            "length = .. } (docs/mobs/hitboxes.md)")
        card.pop("hit")
        return
    if len(table) > HIT_PARTS:
        add(f"[hit] has {len(table)} parts, at most {HIT_PARTS}",
            "Keep the head and the rump (docs/mobs/hitboxes.md#how-many-boxes)")
        card.pop("hit")
        return
    for name in list(table):
        part = table[name]
        problem = _hit_problem(part, size if sized else None)
        if problem:
            add(f"[hit] '{name}' {problem[0]}", problem[1])
            table.pop(name)


def _check_held(add, card: dict) -> None:
    """[play] hit: a [hit] part's place while an action holds, the card's part with the keys given changed. It
    is checked as a part of [hit] is, against the height the action holds at."""
    table = card.get("hit") or {}
    size = card.get("size")
    sized = isinstance(size, dict) and set(size) == {"length", "height", "width"} and all(
        _number(v) and v > 0 for v in size.values())
    plays = card.get("play")
    for action, spec in (plays.items() if isinstance(plays, dict) else ()):
        if not isinstance(spec, dict) or "hit" not in spec:
            continue
        if "loop" not in spec:
            add(f"[play] '{action}' has hit, but no loop section",
                "A part's place holds while the action holds: mark the loop, or remove hit")
            spec.pop("hit")
            continue
        held = dict(size, height=spec.get("height", size["height"])) if sized else None
        for name in list(spec["hit"]):
            if name not in table:
                add(f"[play] '{action}' hit names '{name}', which is not a part of [hit]",
                    "Name a part of the card's [hit] (docs/mobs/hitboxes.md#head-down)")
                spec["hit"].pop(name)
                continue
            problem = _hit_problem({**table[name], **spec["hit"][name]}, held, "height" in spec)
            if problem:
                add(f"[play] '{action}' hit '{name}' {problem[0]}", problem[1])
                spec["hit"].pop(name)
        if not spec["hit"]:
            spec.pop("hit")


def _hit_problem(part, size: dict | None, lowered=False):
    """What is wrong with one part of [hit] as (what, fix), or None."""
    if not (isinstance(part, dict) and set(part) == set(HIT_KEYS) and all(map(_number, part.values()))):
        return f"is {part!r}", "Write it as { " + ", ".join(f"{k} = <blocks>" for k in HIT_KEYS) + " }"
    along, bottom, top, width, length = (part[k] for k in HIT_KEYS)
    if not top > bottom >= 0:
        return f"runs from {bottom:g} to {top:g}", "bottom and top are heights above the feet, 0 <= bottom < top"
    if min(width, length, top - bottom) < HIT_LEAST - 1e-9:
        return (f"is {width:g} wide, {length:g} long and {top - bottom:g} high",
                f"Make it at least {HIT_LEAST:g} in each: a thinner part is hard to hit "
                "(docs/mobs/hitboxes.md#small-and-thin-mobs)")
    if size is None:
        return None
    side, height = max(size["width"], HIT_LEAST), max(size["height"], HIT_LEAST)
    end = abs(along) + length / 2
    if lowered and top > height + 1e-9:
        return f"reaches up to {top:g}, above the collision box ({height:g})", "Keep top within the card's height"
    if end > size["length"] / 2 + HIT_MARGIN + 1e-9 or width / 2 > side / 2 + HIT_MARGIN + 1e-9:
        return (f"reaches {end:g} from the centre and is {width:g} wide, past the card's size",
                f"Keep it within the card's length and width, {HIT_MARGIN:g} more at most")
    if end <= side / 2 + 1e-9 and width <= side + 1e-9 and top <= height + 1e-9:
        return "lies inside the collision box, where it adds nothing", "Remove it"
    reach = max(top - height, abs(along) + max(width, length) / 2 - side / 2)
    if reach > HIT_REACH + 1e-9:
        return (f"reaches {reach:g} past the collision box, more than the {HIT_REACH:g} the game can find",
                "Shorten it, or move it closer to the centre (docs/mobs/hitboxes.md#how-many-boxes)")
    return None


def short(animation) -> str:
    return animation.name.rsplit(".", 1)[-1]


def vocabulary_name(clip: str, vocabulary: dict) -> str:
    """The vocabulary's name of a model's clip: the clip's own, or for one side of a gesture
    (<name>_right, <name>_left) the gesture's."""
    if clip not in vocabulary:
        for side in SIDES:
            stem = clip.removesuffix(f"_{side}")
            if stem != clip and vocabulary.get(stem, {}).get("play") in SIDED:
                return stem
    return clip


def _number(value) -> bool:
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def _pair(value) -> bool:
    return isinstance(value, list) and len(value) == 2 and all(_number(v) for v in value)


SHAPES = {
    "loop": (lambda v: _pair(v) and 0 < v[0] < v[1], "[start, end] in seconds, 0 < start < end"),
    "claims": (lambda v: isinstance(v, list) and all(isinstance(x, str) for x in v), "a list of part names"),
    "base": (lambda v: _number(v) and 0 <= v <= 1, "a number from 0 to 1"),
    "marks": (lambda v: isinstance(v, dict) and all(_number(x) and x >= 0 for x in v.values()),
              "a table of name = seconds"),
    "every": (lambda v: _pair(v) and 0 < v[0] <= v[1], "[shortest, longest] seconds between two, shortest above 0"),
    "travel": (lambda v: isinstance(v, dict) and set(v) == {"forward", "from", "to"} and all(map(_number, v.values()))
               and 0 <= v["from"] < v["to"], "{ forward = <blocks>, from = <s>, to = <s> }, 0 <= from < to"),
    "hurry": (lambda v: isinstance(v, dict) and set(v) == {"from", "to", "least"} and all(map(_number, v.values()))
              and 0 <= v["from"] < v["to"] and v["least"] > 0,
              "{ from = <s>, to = <s>, least = <s> }, 0 <= from < to, least above 0"),
    "height": (lambda v: _number(v) and v > 0, "the height in blocks while the action holds, above 0"),
    "hit": (lambda v: isinstance(v, dict) and v and all(
        isinstance(p, dict) and p and set(p) <= set(HIT_KEYS) and all(map(_number, p.values())) for p in v.values()),
        "a table of part = { bottom = .., top = .. }: a [hit] part's place while the action holds, any of "
        + ", ".join(HIT_KEYS)),
}


def check_table(add, card: dict) -> None:
    """The shape of the card's [play] table; `add(what, fix)` reports. Entries that cannot be used are
    dropped from the card, so the rules below can rely on the shapes."""
    table = card.get("play")
    if table is None:
        return
    if not isinstance(table, dict):
        add("[play] is not a table", "Make it a table of animation = { loop = [start, end], ... } "
            "(docs/mobs/layout.md#the-play-table)")
        card.pop("play")
        return
    for name in list(table):
        entry = table[name]
        if not isinstance(entry, dict):
            add(f"[play] '{name}' is {entry!r}", "Write it as { key = value, ... } (docs/mobs/layout.md#the-play-table)")
            table.pop(name)
            continue
        for key in list(entry):
            if key not in SHAPES:
                add(f"[play] '{name}' has an unknown key '{key}'", "Use " + ", ".join(SHAPES))
                entry.pop(key)
            elif not SHAPES[key][0](entry[key]):
                add(f"[play] '{name}' {key} is {entry[key]!r}", f"It must be {SHAPES[key][1]}")
                entry.pop(key)


def offsets(animation, t: float) -> dict:
    """{(part, channel): offset from rest as an array} at time t; scale as its difference from 1."""
    out = {}
    for part, (rot, pos, scl) in geometry.pose_offsets(animation, t).items():
        out[part, "rotation"], out[part, "position"] = np.asarray(rot), np.asarray(pos)
        out[part, "scale"] = np.asarray(scl) - 1.0
    return out


def apart(a, b, channel: str) -> float:
    """How far two offsets of one channel are apart; a rotation that differs by whole turns shows the
    same pose (a roll that ends two turns on has ended at rest)."""
    difference = np.asarray(a) - np.asarray(b)
    if channel == "rotation":
        difference = (difference + 180.0) % 360.0 - 180.0
    return float(np.abs(difference).max())


def furthest(a: dict, b: dict, tolerance: dict):
    """The (part, channel, amount) where two poses differ most, measured against each channel's
    tolerance, or None when they are the same within it."""
    worst = None
    for key in a.keys() | b.keys():
        amount = apart(a.get(key, np.zeros(3)), b.get(key, np.zeros(3)), key[1])
        ratio = amount / tolerance[key[1]]
        if ratio > 1 and (worst is None or ratio > worst[0]):
            worst = (ratio, key[0], key[1], amount)
    return None if worst is None else worst[1:]


def _where(found) -> str:
    part, channel, amount = found
    return f"'{part}' {channel} by {amount:.3g} {UNITS[channel]}"


def seam(animation, start: float, end: float, step: float = 0.01) -> dict:
    """A loop section's seam per channel: {"jump": {channel: (amount, part)}, "kink": {...}}. The jump is
    the largest difference between the pose at the two ends, the kink the largest difference between the
    speed going into the end and the speed coming out of the start (per second)."""
    at = {t: offsets(animation, t) for t in (start, start + step, end - step, end)}
    out = {"jump": {}, "kink": {}}
    for key in at[start]:
        part, channel = key
        jump = apart(at[end][key], at[start][key], channel)
        speed_in = (at[end][key] - at[end - step][key]) / step
        speed_out = (at[start + step][key] - at[start][key]) / step
        kink = float(np.abs(speed_in - speed_out).max())
        for name, value in (("jump", jump), ("kink", kink)):
            if value > out[name].get(channel, (0.0, ""))[0]:
                out[name][channel] = (value, part)
    return out


def split(animation, start: float, end: float) -> str:
    """The three parts a loop section cuts an action into, with their spans and lengths."""
    return "; ".join(f"{part} {a:g} to {b:g} s ({b - a:.3g} s)" for part, a, b in
                     (("way in", 0.0, start), ("hold", start, end), ("way out", end, animation.length)))


def seam_lines(animation, start: float, end: float) -> list:
    """The split and the seam of a loop section, for `measure`."""
    found = seam(animation, start, end)
    lines = [f"loop section {start:g} to {end:g} s ({end - start:g} s): the game repeats it while it holds the action",
             f"  split: {split(animation, start, end)}"]
    for name, unit in (("jump", ""), ("kink", " per second")):
        parts = [f"{channel} {value:.3g} {UNITS[channel]}{unit} ('{part}')"
                 for channel, (value, part) in found[name].items()]
        lines.append(f"  seam {name}: " + ("; ".join(parts) if parts else "none"))
    lines.append("  a jump must stay within " + ", ".join(f"{SEAM[c]:g} {UNITS[c]}" for c in CHANNELS)
                 + "; a kink is a change of speed across the seam, to judge by eye")
    return lines


def check_clips(r, card_path: Path, model_path: Path, card: dict, model, vocabulary: dict, parts, warnings) -> None:
    """The rules of the layers on the main model's clips and on the card's [play] table."""
    mob_id = card_path.parent.name
    clips = {short(a): a for a in model.animations}
    names = {clip: vocabulary_name(clip, vocabulary) for clip in clips}
    carried = gait_claims(card, model, vocabulary)
    for clip, animation in clips.items():
        entry = vocabulary.get(names[clip], {})
        play = entry.get("play")
        label = f"animation '{clip}'"
        expected = LOOP_MODE.get(play)
        if play == "gesture":
            if animation.loop != "once":
                r.add(model_path, f"{label} is '{animation.loop}', but a gesture plays once", "Make it once")
            if animation.length > GESTURE_LENGTH + 1e-6:
                r.add(model_path, f"{label} is {animation.length:g} s long, a gesture at most {GESTURE_LENGTH:g} s",
                      "Shorten it, or make it an action")
            other = [side for side in SIDES if clip.endswith(f"_{side}")]
            other = SIDES[1 - SIDES.index(other[0])] if other else None
            wrong = sorted(a.name for a in animation.animators if other and a.keyframes and a.name.endswith(f"_{other}"))
            if wrong:
                r.add(model_path, f"{label} moves {', '.join(wrong)}, a part of the other side",
                      "A gesture's clip of one side moves that side's parts only")
        elif play == "trim" and any(len({tuple(p) for k in a.keyframes if k.channel == channel for p in k.points}) > 1
                                    for a in animation.animators for channel in CHANNELS):
            r.add(model_path, f"{label} moves, but a trim is a still pose",
                  "Hold one pose: the flight gives its weight, and beats belong in the flight's gaits")
        elif play == "ambient" and animation.loop != "loop":
            r.add(model_path, f"{label} is '{animation.loop}', but an ambient loops", "Make it loop")
        elif expected and animation.loop != expected and warnings is not None:
            advice = (f"Make it {expected}" if expected == "loop" else
                      "Make it once, from rest back to rest, and mark what repeats as its loop section in "
                      "the card's [play] (docs/mobs/animating.md#actions-and-loop-sections)")
            warnings.append(f"{model_path.relative_to(r.root).as_posix()}: {label} is '{animation.loop}', the "
                            f"vocabulary says '{expected}' ({play}). {advice}")
        if entry.get("by_distance"):
            scaled = sorted(a.name for a in animation.animators if "scale" in moved_channels(a))
            if scaled:
                r.add(model_path, f"{label} scales {', '.join(scaled)}, but a gait keys no scale",
                      "Leave breathing to the ambient 'breathe': it plays on top while the mob stands")
        if play == "gait" and not carried[clip] and warnings is not None:
            warnings.append(f"{card_path.relative_to(r.root).as_posix()}: {label} claims nothing (the model has no "
                            "legs), so every ambient, gesture and action plays on top of it. Name the parts that "
                            f"carry the mob in it: [play] {names[clip]} = {{ claims = [...] }} "
                            "(docs/mobs/animating.md#what-a-gait-claims)")
        if play in ("action", "gesture") and animation.loop == "once":
            for end, t, key in (("starts", 0.0, "from"), ("ends", animation.length, "to")):
                pose = offsets(animation, t)
                other = entry.get(key)
                if other is None:
                    found = furthest(pose, {}, REST)
                    if found:
                        r.add(model_path, f"{label} {end} off the rest pose ({_where(found)})",
                              f"An {play} starts and ends in the rest pose: begin and end its timeline with REST, "
                              "and let every lagged part arrive inside the clip" if play == "action" else
                              "A gesture starts and ends in the rest pose")
                elif other in clips and warnings is not None:
                    found = furthest(pose, offsets(clips[other], 0.0), SEAM)
                    if found:
                        warnings.append(f"{model_path.relative_to(r.root).as_posix()}: {label} {end} off the pose "
                                        f"'{other}' starts with ({_where(found)}). The vocabulary says it "
                                        f"{'starts from' if key == 'from' else 'ends in'} '{other}'")

    for name, spec in card.get("play", {}).items():
        if name not in card.get("animations", {}):
            r.add(card_path, f"[play] '{name}' is not in [animations]", "Add it there, or remove the line")
            continue
        play = vocabulary.get(name, {}).get("play")
        for key in spec:
            if play is not None and play not in KEYS[key]:
                r.add(card_path, f"[play] '{name}' has {key}, but '{name}' is a {play}",
                      f"{key} is for " + " or ".join(f"a{'n' if k[0] == 'a' else ''} {k}" for k in KEYS[key]))
        if "base" in spec and warnings is not None:
            warnings.append(f"{card_path.relative_to(r.root).as_posix()}: [play] '{name}' has base, which the game "
                            "no longer uses (nothing plays under an action but the adders). Remove it")
        for part in spec.get("claims", []):
            if part not in parts:
                r.add(card_path, f"[play] '{name}' claims '{part}', which is not a part of the model",
                      "Claim parts of the model only")
        standing = card.get("size", {}).get("height")
        if "height" in spec and standing is not None and spec["height"] >= standing:
            r.add(card_path, f"[play] '{name}' height {spec['height']} is not below the standing height {standing}",
                  "Give the lower height the mob has while the action holds (lying), or remove it")
        if "hurry" in spec and "loop" not in spec and play in (None, "action"):
            r.add(card_path, f"[play] '{name}' has hurry, but no loop section",
                  "A hurry stretch is a way out after the loop section: mark the loop, or remove hurry")
        for animation in [a for clip, a in clips.items() if names[clip] == name]:
            travel = spec.get("travel")
            if travel and travel["to"] > animation.length + 1e-6:
                r.add(card_path, f"[play] '{name}' travel ends at {travel['to']:g} s, after the animation's "
                      f"{animation.length:g} s", "Put it inside the animation")
            if travel and play == "action" and not joins_gaits(carried, animation):
                r.add(card_path, f"[play] '{name}' has travel, but no gait plays under it: it moves a part each "
                      "gait claims, or the model has no gait",
                      "Leave what the gaits claim to them (the game moves the mob with a gait running), "
                      "or remove travel")
            hurry = spec.get("hurry")
            if hurry and "loop" in spec:
                if hurry["from"] < spec["loop"][1] - 1e-6:
                    r.add(card_path, f"[play] '{name}' hurry starts at {hurry['from']:g} s, inside the loop section "
                          f"(it ends at {spec['loop'][1]:g} s)", "Start the stretch at the loop section's end or later")
                if hurry["to"] > animation.length + 1e-6:
                    r.add(card_path, f"[play] '{name}' hurry ends at {hurry['to']:g} s, after the animation's "
                          f"{animation.length:g} s", "Put it inside the animation")
                else:
                    found = furthest(offsets(animation, hurry["to"]), {}, HURRY_REST)
                    if found:
                        r.add(card_path, f"[play] '{name}' hurry ends at {hurry['to']:g} s off the rest pose "
                              f"({_where(found)})", "End the stretch where the mob stands again (within "
                              + ", ".join(f"{HURRY_REST[c]:g} {UNITS[c]}" for c in CHANNELS) + "): the game fades "
                              "the action out over its last 0.15 s")
            for mark, t in spec.get("marks", {}).items():
                if t > animation.length + 1e-6:
                    r.add(card_path, f"[play] '{name}' mark '{mark}' is at {t:g} s, after the animation's "
                          f"{animation.length:g} s", "Put it inside the animation")
            if "loop" not in spec or play != "action":
                continue
            start, end = spec["loop"]
            if end >= animation.length - 1e-6:
                r.add(card_path, f"[play] '{name}' loop ends at {end:g} s, but the animation is {animation.length:g} s "
                      "long", "End the loop section before the animation's end: after it comes the way back to rest")
                continue
            found = furthest(offsets(animation, start), offsets(animation, end), SEAM)
            if found:
                r.add(card_path, f"the loop section {start:g} to {end:g} s of '{name}' does not close: {_where(found)} "
                      "between its two ends", "Move an end until the pose is the same at both "
                      f"(python tools/assets.py measure {mob_id} --animation {name} prints the seam)")
            way = max(start, animation.length - end)
            if warnings is not None and (end - start < HOLD_LEAST - 1e-6 or end - start < HOLD_SHARE * way - 1e-6):
                warnings.append(f"{card_path.relative_to(r.root).as_posix()}: the loop section of '{name}' is short "
                                f"for its ways in and out ({split(animation, start, end)}); a hold is at least "
                                f"{HOLD_LEAST:g} s and a third of the longer way. Put everything the action is "
                                "about into the hold, keep the way in and the way out to getting there and back, "
                                "and give the hold a full round of what repeats; a wait before a strike is "
                                "held a full second "
                                "(docs/mobs/animating.md#actions-and-loop-sections)")


def moved_channels(animator) -> set:
    """The channels of an animator with a key that leaves rest (rotation or position not 0, scale not 1); a
    value that is not a number (Molang) counts as leaving it."""
    out = set()
    for k in animator.keyframes:
        if k.channel in CHANNELS and k.channel not in out:
            rest = 1.0 if k.channel == "scale" else 0.0
            for point in k.points:
                try:
                    leaves = any(abs(float(v) - rest) > 1e-9 for v in point)
                except (TypeError, ValueError):
                    leaves = True
                if leaves:
                    out.add(k.channel)
                    break
    return out


def joins_gaits(carried: dict, animation) -> list:
    """The gaits an action plays over: those whose claims it does not move."""
    moved = set(moved_parts(animation))
    return [gait for gait, claims in carried.items() if not set(claims) & moved]


def gait_claims(card: dict, model, vocabulary: dict) -> dict:
    """{gait clip: the parts it claims}: the support, and what the card's [play] adds for that gait (the wings
    in flight, a tail fin: parts that carry the mob without being legs)."""
    claimed = support(model)
    out = {}
    for animation in model.animations:
        name = vocabulary_name(short(animation), vocabulary)
        if vocabulary.get(name, {}).get("play") == "gait":
            added = card.get("play", {}).get(name, {}).get("claims", [])
            out[short(animation)] = sorted(set(claimed) | set(added))
    return out


def moved_parts(animation) -> list:
    """The parts a clip moves: those with a key that leaves rest, sorted by name."""
    return sorted(a.name for a in animation.animators if a.type == "bone" and moved_channels(a))


def support(model) -> list:
    """What a gait claims: every leg (the outermost groups with 'leg' in the name and the groups inside
    them) and every group between a leg and the root, sorted by name."""
    out = set()
    for group in model.groups():
        if "leg" in group.name and not any("leg" in g.name for g in _ancestors(group)):
            out |= {g.name for g in _ancestors(group)}
            out |= {group.name} | {g.name for g in inside(group)}
    return sorted(out)


def _ancestors(group) -> list:
    out, parent = [], group.parent
    while parent is not None:
        out.append(parent)
        parent = parent.parent
    return out


def inside(group) -> list:
    """Every group in a group."""
    out = []
    for child in group.children:
        if isinstance(child, bbmodel.Group):
            out += [child] + inside(child)
    return out


def anchor(model, parts) -> str:
    """The root-most of the parts an adder moves: the one the others hang from, else the first in outliner
    order. When a claim takes it, the adder goes quiet as a whole."""
    groups = [g for g in model.groups() if g.name in parts]
    for group in groups:
        if all(other is group or group in _ancestors(other) for other in groups):
            return group.name
    return groups[0].name


def legs(model) -> list:
    """The leg parts: the outermost groups with 'leg' in the name, in outliner order."""
    return [g.name for g in model.groups() if "leg" in g.name and not any("leg" in a.name for a in _ancestors(g))]


def play_data(mob_id: str, card: dict, model, vocabulary: dict) -> dict:
    """What the game side needs to play the model's clips, from the card, the vocabulary and the model:
    the content of mobs/<id>/<id>.play.json (docs/mobs/layout.md#the-play-data-file)."""
    clips = {}
    carried, leg_parts = gait_claims(card, model, vocabulary), legs(model)
    for animation in model.animations:
        clip = short(animation)
        name = vocabulary_name(clip, vocabulary)
        entry = vocabulary.get(name, {})
        spec = card.get("play", {}).get(name, {})
        play = entry.get("play")
        data = {}
        if name != clip:
            data["of"] = name
        if play:
            data["play"] = play
        data["length"] = round(animation.length, 4)
        data["loops"] = animation.loop == "loop"
        data["parts"] = moved_parts(animation)
        if play == "gait":
            data["claims"] = carried[clip]
        elif play == "action":
            data["claims"] = spec.get("claims", [])
        elif play == "gesture":
            data["claims"] = data["parts"]
        if entry.get("by_distance") and leg_parts:
            data["stride"] = gait.read_stride(model, animation.name, leg_parts)
        if "loop" in spec:
            data["loop"] = spec["loop"]
        if play == "action":
            data["with"] = joins_gaits(carried, animation)
        for key in ("marks", "travel", "hurry", "height"):
            if key in spec:
                data[key] = spec[key]
        held = {n: {**card["hit"][n], **part} for n, part in spec.get("hit", {}).items() if n in card.get("hit", {})}
        if held:
            data["hit"] = held
        if play in ("gesture", "ambient") and data["parts"]:
            data["anchor"] = anchor(model, data["parts"])
        if "every" in spec:
            data["every"] = spec["every"]
        for key in ("from", "to"):
            if key in entry:
                data[key] = entry[key]
        clips[clip] = data
    data = {"format": FILE_FORMAT, "id": mob_id}
    if "size" in card:
        data["size"] = card["size"]
    if card.get("hit"):
        data["hit"] = card["hit"]
    data["clips"] = clips
    return data


def section(data: dict):
    """An action's loop section [start, end] from its play data, where it lies inside the clip; else None."""
    span = data.get("loop")
    return span if span and data.get("play") == "action" and span[1] <= data["length"] else None


def under(clips: dict, clip: str) -> list:
    """The clips of the play data the game may have under a clip while it plays: for an action the gaits of
    its `with`; for a gesture or an ambient the gaits, and the actions with a loop section (held there), that
    leave it free: an ambient its anchor, a gesture every part it keys, since the game starts no gesture on
    a claimed part. Nothing for a gait, which is the carrier itself."""
    data = clips.get(clip, {})
    if data.get("play") == "action":
        return list(data["with"])
    if data.get("play") not in ("gesture", "ambient") or "anchor" not in data:
        return []
    needs = set(data["parts"]) if data["play"] == "gesture" else {data["anchor"]}
    return [name for name, other in clips.items()
            if (other.get("play") == "gait" or section(other)) and not needs & set(other["claims"])]


def ambients(clips: dict, clip: str) -> list:
    """The ambients the game plays with a clip, standing included: every ambient but the clip itself. None for
    a clip the vocabulary gives no layer, and for the old `idle`, which is all of standing in one clip."""
    if clips.get(clip, {}).get("play") not in ("gait", "action", "gesture", "ambient"):
        return []
    return [name for name, data in clips.items() if data.get("play") == "ambient" and name != clip]


def heard(clips: dict, clip: str, over: str | None = None, standing: bool = False) -> dict:
    """What plays when the game adds to a clip, and where: {name: the parts on which its keys count}, the
    clip first, then the clip it plays over (one of `under`) and, with `standing`, the ambients. By
    docs/mobs/animating.md#claims: a part an action claims is the action's alone, so a gait under it is quiet
    there; a part a gait or an action claims is quiet for every gesture and ambient, and one whose anchor is
    claimed is quiet as a whole (no parts). A gesture's own claims quiet nothing here: nothing is played on
    top of a gesture. KeyError for a clip the play data lacks, ValueError for one that does not play over
    `over`."""
    if clip not in clips:
        raise KeyError(f"no animation {clip!r}")
    if over is not None and over not in under(clips, clip):
        raise ValueError(f"'{clip}' does not play over '{over}': " + (
            "it plays over " + ", ".join(under(clips, clip)) if under(clips, clip) else "it plays over no other clip"))
    names = [clip] + ([over] if over else []) + (ambients(clips, clip) if standing else [])
    claims = {name: set(clips[name]["claims"]) for name in names if clips[name].get("play") in ("gait", "action")}
    out = {}
    for name in names:
        data = clips[name]
        quiet = set()
        if data.get("play") == "gait":
            quiet = set().union(*(parts for other, parts in claims.items() if clips[other]["play"] == "action"))
        elif data.get("play") in ("gesture", "ambient"):
            quiet = set().union(*claims.values())
            if data.get("anchor") in quiet:
                quiet = set(data["parts"])
        out[name] = [part for part in data["parts"] if part not in quiet]
    return out


def _span(clips: dict, model, name: str) -> tuple:
    """(start, end) of what a clip under or on another goes round: an action its loop section, a gait or
    an ambient the whole clip."""
    return tuple(section(clips[name]) or (0.0, next(a.length for a in model.animations if short(a) == name)))


def period(clips: dict, model, clip: str, over: str | None = None, standing: bool = False):
    """The seconds after which everything heard with a clip (heard, without the clip itself) shows the same
    again: the least common multiple of what each goes round, to a thousandth; None when nothing is."""
    spans = [Fraction(end - start).limit_denominator(1000)
             for start, end in (_span(clips, model, name) for name, parts in heard(clips, clip, over, standing).items()
                                if name != clip and parts) if end > start]
    if not spans:
        return None
    return math.lcm(*(s.numerator for s in spans)) / math.gcd(*(s.denominator for s in spans))


def layered(model, clips: dict, clip: str, times, over: str | None = None, standing: bool = False,
            clock: float = 0.0) -> list:
    """geometry.pose_offsets of a clip at each of `times` with what the game adds to it (heard): the clip at
    the time itself; the clip under it and the ambients `clock` seconds further on, each going round (_span),
    since they run on while the clip turns back at a held loop section or at its own end. Offsets add, a
    scale as its difference from 1. No blend between states, no hurry, nothing the game moves itself."""
    animations = {short(a): a for a in model.animations}
    times = np.asarray(times, dtype=float)
    out = [{} for _ in times]
    for name, parts in heard(clips, clip, over, standing).items():
        at = times
        if name != clip:
            start, end = _span(clips, model, name)
            at = start + ((times + clock) % (end - start) if end > start else 0.0 * times)
        for summed, pose in zip(out, geometry.poses_over(animations[name], at)):
            for part in parts:
                rot, pos, scl = summed.get(part, (np.zeros(3), np.zeros(3), np.ones(3)))
                summed[part] = (rot + pose[part][0], pos + pose[part][1], scl + pose[part][2] - 1.0)
    return out


def dumps(data: dict) -> str:
    return json.dumps(data, indent=2) + "\n"


def file_path(folder: Path) -> Path:
    return folder / f"{folder.name}.play.json"
