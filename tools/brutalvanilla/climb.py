"""Climbing clips for four box legs (docs/mobs/clips/climb.md): flat, as a gait of the ground.

The game turns the whole animal so that its ground lies on the bark and moves it on at the plan's
speed. So a gripping paw stands at y 0 and moves back along the body at that speed, and a cling pose
is held all through. A leg turns about its pivot and is moved in its socket for the rest. Units are
texels, degrees and seconds.
"""
import itertools
import math

import numpy as np

from .animate import Pose, Timeline, pos, rot, wave
from .build import Box
from .gait import BLOCK

# {leg: when in the cycle it takes hold}
IN_TURN = {"front_leg_right": 0.0, "hind_leg_left": 0.15, "front_leg_left": 0.5, "hind_leg_right": 0.65}
IN_BOUNDS = {"front_leg_right": 0.0, "front_leg_left": 0.1, "hind_leg_left": 0.5, "hind_leg_right": 0.6}

SINK = 0.35     # of the legs' height below the body it lies lower than it stands


def clinging(mob, name: str, pose: Pose, touch_down: dict, cycle: float, duty: float, speed: float, sweep: dict,
             lift: float) -> Timeline:
    """A looping clip with `pose` held and the legs climbing, for the caller to add to and write.

    Each leg takes hold at its `touch_down` of the `cycle` for `duty` of it. Meanwhile its paw moves back at `speed`,
    the plan's in blocks a second, and the leg swings from `sweep` degrees ahead of its pose to as many behind, by
    "front" and "hind"; reaching ahead again it is up to `lift` off the bark. Nothing may move the body on top: that
    would move the gripping paws."""
    t = Timeline(mob.animation(name, cycle, "loop"))
    t.at(0, pose).hold(until=cycle)
    travel = speed * BLOCK * duty * cycle
    for leg, start in touch_down.items():
        pitch, height, slide = _paw(mob.part(leg), pose, cycle, duty, start, travel, sweep[leg.split("_")[0]], lift)
        t.add(leg, "rotation", x=pitch)
        t.add(leg, "position", y=height, z=slide)
    return t


def _paw(leg, pose, cycle, duty, start, travel, sweep, lift):
    """(pitch, height, slide) of a leg on top of its pose, as functions of time."""
    rest, _, splay = pose.move(leg.name).rotation
    drop = pose.move("body").position[1]
    ground = -leg.pivot[1] - drop                          # the bark, from the pivot
    offsets = [[(low - p, high - p) for low, high, p in zip(box.from_, box.to, leg.pivot)] for box in leg.boxes()]
    corners = [corner for box in offsets for corner in itertools.product(*box)]
    low = min(y for _, y, _ in corners)
    paw = (low, float(np.mean([z for _, y, z in corners if y == low])))

    def reach(x):
        return np.clip((np.mod(np.asarray(x) / cycle - start, 1.0) - duty) / (1 - duty), 0, 1)

    def back(x):    # 0 as the paw takes hold, 1 as it lets go
        grip = np.clip(np.mod(np.asarray(x) / cycle - start, 1.0) / duty, 0, 1)
        return np.where(grip < 1, grip, (1 + np.cos(np.pi * reach(x))) / 2)

    def pitch(x):
        return sweep * (1 - 2 * back(x))

    def height(x):
        a, s = np.radians(rest + pitch(x)), math.radians(splay)
        lowest = np.min([cx * math.sin(s) + (cy * np.cos(a) - cz * np.sin(a)) * math.cos(s) for cx, cy, cz in corners], axis=0)
        return ground - lowest + lift * np.sin(np.pi * reach(x))

    def along(a):
        return paw[0] * np.sin(a) + paw[1] * np.cos(a)

    def slide(x):   # the pitch about the shoulder moves the paw too
        return travel * (back(x) - 0.5) - along(np.radians(rest + pitch(x))) + along(math.radians(rest))

    return pitch, height, slide


def write_clips(mob, ease: float, haste: float) -> None:
    """The clips `climb` at `ease` blocks a second, a leg after the other, and `scramble` at `haste`, in bounds, for a
    body with a head, ears, front and hind legs and a tail by the usual names: low on the bark, the legs out round the
    trunk, the tail straight out behind. All of it follows from the length of its legs, so it fits any form."""
    length = mob.part("front_leg_right").pivot[1]
    belly = min(box.from_[1] for box in mob.part("body").children if isinstance(box, Box))
    # Each section of the tail in line with the body.
    tail = {part.name: rot(-part.rotation[0]) for part in mob.part("tail").parts()}
    for name, touch_down, speed, duty, step, ears in (("climb", IN_TURN, ease, 0.6, 0.9, 0),
                                                      ("scramble", IN_BOUNDS, haste, 0.55, 1.1, 18)):
        cycle = round(step * length / (speed * BLOCK * duty), 3)     # a grip is `step` leg lengths long
        pose = Pose(body=pos(0, -SINK * belly, 0), head=rot(6), ear_right=rot(ears), ear_left=rot(ears),
                    front_leg_right=rot(14, 0, 20), front_leg_left=rot(14, 0, -20),
                    hind_leg_right=rot(-8, 0, 15), hind_leg_left=rot(-8, 0, -15), **tail)
        t = clinging(mob, name, pose, touch_down, cycle, duty, speed, {"front": 22, "hind": 20}, 0.15 * length)
        t.add("head", "rotation", x=wave(1.5, cycle, -0.2))
        t.write()
