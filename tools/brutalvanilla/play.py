"""How the game plays a mob's clips: the vocabulary's `play`, the card's [play] table, the rules
both put on the clips, and the play-data file that carries them to the game side
(docs/layout.md#the-play-table).

The game plays clips in layers: a base and a gait as loops, one action at a time (once, with an
optional loop section the game repeats while it holds the action), and gestures on top, at random
or when the game starts one.
Clips add their offsets, so an action or a gesture must start and end in the rest pose, and a loop
section must show the same pose at both its ends.
"""
import json
from pathlib import Path

import numpy as np

from . import geometry

SIDES = ("right", "left")
LOOP_MODE = {"base": "loop", "gait": "loop", "action": "once", "gesture": "once"}
# [play] keys: the kinds of clip that may have them
KEYS = {"loop": ("action",), "base": ("action",), "claims": ("base", "gait", "action"),
        "marks": ("base", "gait", "action", "gesture"), "every": ("gesture",)}
CHANNELS = ("rotation", "position", "scale")
UNITS = {"rotation": "degrees", "position": "texels", "scale": "of scale"}
# Rest at the ends is exact up to the rounding of written keys; a loop section closes within what
# nobody sees (the fit tolerance of docs/animating.md is 0.5 degree, 0.05 texel, 0.002 of scale).
REST = {"rotation": 1e-3, "position": 1e-4, "scale": 1e-5}
SEAM = {"rotation": 0.2, "position": 0.02, "scale": 0.002}
GESTURE_LENGTH = 2.0   # seconds, the longest a gesture may be
FILE_FORMAT = 1


def short(animation) -> str:
    return animation.name.rsplit(".", 1)[-1]


def vocabulary_name(clip: str, vocabulary: dict) -> str:
    """The vocabulary's name of a model's clip: the clip's own, or for one side of a gesture
    (<name>_right, <name>_left) the gesture's."""
    if clip not in vocabulary:
        for side in SIDES:
            stem = clip.removesuffix(f"_{side}")
            if stem != clip and vocabulary.get(stem, {}).get("play") == "gesture":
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
}


def check_table(add, card: dict) -> None:
    """The shape of the card's [play] table; `add(what, fix)` reports. Entries that cannot be used are
    dropped from the card, so the rules below can rely on the shapes."""
    table = card.get("play")
    if table is None:
        return
    if not isinstance(table, dict):
        add("[play] is not a table", "Make it a table of animation = { loop = [start, end], ... } "
            "(docs/layout.md#the-play-table)")
        card.pop("play")
        return
    for name in list(table):
        entry = table[name]
        if not isinstance(entry, dict):
            add(f"[play] '{name}' is {entry!r}", "Write it as { key = value, ... } (docs/layout.md#the-play-table)")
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


def seam_lines(animation, start: float, end: float) -> list:
    """The seam of a loop section, for `measure`."""
    found = seam(animation, start, end)
    lines = [f"loop section {start:g} to {end:g} s ({end - start:g} s): the game repeats it while it holds the action"]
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
        elif expected and animation.loop != expected and warnings is not None:
            advice = (f"Make it {expected}" if expected == "loop" else
                      "Make it once, from rest back to rest, and mark what repeats as its loop section in "
                      "the card's [play] (docs/animating.md#actions-and-loop-sections)")
            warnings.append(f"{model_path.relative_to(r.root).as_posix()}: {label} is '{animation.loop}', the "
                            f"vocabulary says '{expected}' ({play}). {advice}")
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
        for part in spec.get("claims", []):
            if part not in parts:
                r.add(card_path, f"[play] '{name}' claims '{part}', which is not a part of the model",
                      "Claim parts of the model only")
        for animation in [a for clip, a in clips.items() if names[clip] == name]:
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


def play_data(mob_id: str, card: dict, model, vocabulary: dict) -> dict:
    """What the game side needs to play the model's clips, from the card, the vocabulary and the model:
    the content of mobs/<id>/<id>.play.json (docs/layout.md#the-play-data-file)."""
    clips = {}
    for animation in model.animations:
        clip = short(animation)
        name = vocabulary_name(clip, vocabulary)
        entry = vocabulary.get(name, {})
        data = {}
        if name != clip:
            data["of"] = name
        if entry.get("play"):
            data["play"] = entry["play"]
        data["length"] = round(animation.length, 4)
        data["loops"] = animation.loop == "loop"
        data["parts"] = sorted(a.name for a in animation.animators if a.type == "bone" and a.keyframes)
        table = card.get(name)
        if entry.get("by_distance") and isinstance(table, dict) and "stride" in table:
            data["stride"] = table["stride"]
        for key in ("from", "to"):
            if key in entry:
                data[key] = entry[key]
        spec = card.get("play", {}).get(name, {})
        for key in SHAPES:
            if key in spec:
                data[key] = spec[key]
        clips[clip] = data
    return {"format": FILE_FORMAT, "id": mob_id, "clips": clips}


def dumps(data: dict) -> str:
    return json.dumps(data, indent=2) + "\n"


def file_path(folder: Path) -> Path:
    return folder / f"{folder.name}.play.json"
