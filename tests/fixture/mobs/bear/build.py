"""The bear, built from code: python tools/assets.py build bear (docs/mobs/building.md)."""
from brutalvanilla import gait
from brutalvanilla.build import Box, Model, Part, mirror

import texture                              # texture.py next to this script


def leg(name: str, size, hip: Box, end: str) -> Part:
    """A leg on the hip box's right side at its front or back end, one texel in from
    each side and one texel up into it, turning about the middle of its top."""
    part = Part(name)
    box = part.add(Box(name, size)).attach(hip, "bottom", align=["right", end], inset=1,
                                           offset={"left": 1, "back" if end == "front" else "front": 1})
    part.pivot = box.point("top")
    return part


def build() -> Model:
    bear = Model("bear")
    body = bear.add(Part("body", pivot=(0, 11, 7)))
    chest = body.add(Box("chest", (14, 13, 11))).at((-7, 10, -10))
    rump = body.add(Box("rump", (14, 10, 11))).attach(chest, "back", align=["bottom"])

    head = body.add(Part("head", pivot=(0, 18, -10)))
    skull = head.add(Box("skull", (8, 8, 7))).attach(chest, "front", align=["top"], inset=1, offset={"bottom": 1})
    head.add(Box("snout", (4, 3, 4))).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(3, 22, -12)))
    ear.add(Box("ear_right", (3, 3, 1))).attach(skull, "top", align=["right"], inset=1, offset={"right": 1})
    head.add(mirror(ear))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", (2, 3, 3))).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front", offset={"back": 1})

    front = body.add(leg("front_leg_right", (4, 11, 6), chest, "front"))
    body.add(mirror(front))
    hind = bear.add(leg("hind_leg_right", (4, 11, 8), rump, "back"))
    bear.add(mirror(hind))

    texture.paint(bear)

    for name, length, loop, channels in ANIMATIONS:
        animation = bear.animation(name, length, loop)
        for part, channel, interpolation, keys in channels:
            for time, value in keys:
                animation.key(part, channel, time, value, interpolation)
        if name == "walk":                  # the legs and the body's bob come from the legs' geometry
            gait.walk(bear, animation, gait.WALK, swing=16)
    return bear


# (name, length in seconds, loop mode, [(part, channel, interpolation, [(time, (x, y, z)), ...])])
ANIMATIONS = [
    ("rear", 3, "once", [
        ("body", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (-4, 0, 0)), (0.45, (35, 0, 0)), (0.7, (62, 0, 0)), (0.9, (57, 0, 0)),
            (1.4, (60, 0, 1)), (1.9, (58, 0, -1)), (2.25, (60, 0, 0)), (2.7, (6, 0, 0)), (2.85, (-3, 0, 0)),
            (3, (0, 0, 0))]),
        ("head", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (3, 0, 0)), (0.7, (-42, 0, 0)), (1, (-40, 0, 0)), (1.15, (-33, 0, 0)),
            (1.3, (-41, 0, 0)), (1.45, (-33, 0, 0)), (1.6, (-40, 0, 0)), (1.85, (-40, 18, 0)),
            (2.15, (-40, -14, 0)), (2.35, (-42, 0, 0)), (2.7, (-6, 0, 0)), (2.85, (3, 0, 0)), (3, (0, 0, 0))]),
        ("ear_right", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.6, (-12, 0, -6)), (2.4, (-12, 0, -6)), (2.8, (0, 0, 0)), (3, (0, 0, 0))]),
        ("ear_left", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.6, (-12, 0, 6)), (2.4, (-12, 0, 6)), (2.8, (0, 0, 0)), (3, (0, 0, 0))]),
        ("tail", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.7, (20, 0, 0)), (2.4, (20, 0, 0)), (2.85, (0, 0, 0)), (3, (0, 0, 0))]),
        ("front_leg_right", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.45, (-20, 0, 4)), (0.7, (-38, 0, 8)), (1.2, (-30, 0, 8)), (1.7, (-38, 0, 8)),
            (2.25, (-32, 0, 8)), (2.7, (-4, 0, 0)), (3, (0, 0, 0))]),
        ("front_leg_left", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.45, (-20, 0, -4)), (0.7, (-36, 0, -8)), (1.45, (-28, 0, -8)),
            (1.95, (-37, 0, -8)), (2.25, (-32, 0, -8)), (2.7, (-4, 0, 0)), (3, (0, 0, 0))]),
        ("hind_leg_right", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.45, (0, 0, 0)), (0.7, (8, 0, 0)), (2.4, (8, 0, 0)), (2.85, (0, 0, 0)),
            (3, (0, 0, 0))]),
        ("hind_leg_left", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.45, (0, 0, 0)), (0.7, (8, 0, 0)), (2.4, (8, 0, 0)), (2.85, (0, 0, 0)),
            (3, (0, 0, 0))]),
    ]),
    ("walk", 1.2, "loop", [
        ("head", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (-2.5, 1.768, 0)), (0.3, (0, 2.5, 0)), (0.45, (2.5, 1.768, 0)),
            (0.6, (0, 0, 0)), (0.75, (-2.5, -1.768, 0)), (0.9, (0, -2.5, 0)), (1.05, (2.5, -1.768, 0)),
            (1.2, (0, 0, 0))]),
        ("ear_right", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (4, 0, 1.061)), (0.3, (0, 0, 1.5)), (0.45, (-4, 0, 1.061)),
            (0.6, (0, 0, 0)), (0.75, (4, 0, -1.061)), (0.9, (0, 0, -1.5)), (1.05, (-4, 0, -1.061)),
            (1.2, (0, 0, 0))]),
        ("ear_left", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (3, 0, -1.414)), (0.3, (0, 0, -2)), (0.45, (-3, 0, -1.414)),
            (0.6, (0, 0, 0)), (0.75, (3, 0, 1.414)), (0.9, (0, 0, 2)), (1.05, (-3, 0, 1.414)),
            (1.2, (0, 0, 0))]),
        ("tail", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.15, (0, -7.071, 0)), (0.3, (0, -10, 0)), (0.45, (0, -7.071, 0)),
            (0.6, (0, 0, 0)), (0.75, (0, 7.071, 0)), (0.9, (0, 10, 0)), (1.05, (0, 7.071, 0)),
            (1.2, (0, 0, 0))]),
    ]),
    ("idle", 4, "loop", [
        ("body", "scale", "catmullrom", [
            (0, (1.015, 1.005, 1)), (0.5, (1.03, 1.01, 1)), (1, (1.015, 1.005, 1)), (1.5, (1, 1, 1)),
            (2, (1.015, 1.005, 1)), (2.5, (1.03, 1.01, 1)), (3, (1.015, 1.005, 1)), (3.5, (1, 1, 1)),
            (4, (1.015, 1.005, 1))]),
        ("head", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.5, (2, 3.536, 0)), (1, (0, 5, 0)), (1.5, (-2, 3.536, 0)), (2, (0, 0, 0)),
            (2.5, (2, -3.536, 0)), (3, (0, -5, 0)), (3.5, (-2, -3.536, 0)), (4, (0, 0, 0))]),
        ("ear_right", "rotation", "linear", [
            (0, (0, 0, 0)), (1.6, (0, 0, 0)), (1.68, (25, 0, -12)), (1.78, (-6, 0, 4)), (1.9, (0, 0, 0)),
            (4, (0, 0, 0))]),
        ("ear_left", "rotation", "linear", [
            (0, (0, 0, 0)), (3.3, (0, 0, 0)), (3.38, (15, 0, 8)), (3.5, (0, 0, 0)), (4, (0, 0, 0))]),
        ("tail", "rotation", "catmullrom", [
            (0, (0, 0, 0)), (0.5, (0, 2.828, 0)), (1, (0, 4, 0)), (1.5, (0, 2.828, 0)), (2, (0, 0, 0)),
            (2.5, (0, -2.828, 0)), (3, (0, -4, 0)), (3.5, (0, -2.828, 0)), (4, (0, 0, 0))]),
    ]),
]
