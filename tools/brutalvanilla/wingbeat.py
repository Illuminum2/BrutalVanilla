"""What the flight clips of every bird share: the course of one wing beat, and clips that hold a pose
(docs/behaviour/working/flight.md, The clips of a flight)."""

import numpy as np

from .animate import Timeline, curve


class Beat:
    """One beat of `length` seconds, 0 s in the middle of the downstroke. `late` is the share of a beat a part
    follows the shoulder by: the hand trails the arm, the tail trails the wings."""

    def __init__(self, length: float, slow_down: float = 0.0):
        """`slow_down`: 0 for strokes of one speed, up to 0.3 for a downstroke that takes longer than the upstroke."""
        self.length, self.slow_down = length, slow_down

    def _angle(self, t, late):
        return 2 * np.pi * (np.asarray(t) / self.length - late)

    def stroke(self, t, late: float = 0.0):
        """Where the wing is: 0 level, +1 at the bottom, -1 at the top."""
        angle = self._angle(t, late)
        return np.sin(angle - self.slow_down * np.sin(angle))

    def up(self, t, late: float = 0.0):
        """How far it is in the upstroke: 0 in the middle of the downstroke, 1 in the middle of the upstroke."""
        return (1 - np.cos(self._angle(t, late))) / 2


def strokes(mob, name: str, beat: Beat, top, bottom, late: dict | None = None) -> None:
    """A loop that beats between two poses, the wings at the `top` and at the `bottom` of the stroke; `late` as in Beat,
    by part."""
    anim = mob.animation(name, beat.length, "loop")
    for part in top.parts:
        behind = (late or {}).get(part, 0.0)
        for channel, rest in (("rotation", 0.0), ("position", 0.0), ("scale", 1.0)):
            high, low = (np.array(pose.move(part).channel(channel), dtype=float) for pose in (top, bottom))
            if (high == rest).all() and (low == rest).all():
                continue
            x, y, z = (lambda t, h=h, w=w, b=behind: h + (w - h) * (1 + beat.stroke(t, b)) / 2 for h, w in zip(high, low))
            curve(anim, part, channel, x=x, y=y, z=z)


def still(mob, name: str, pose) -> None:
    """A loop that holds one pose: a glide, a dive, a trim."""
    t = Timeline(mob.animation(name, 1.0, "loop"))
    t.at(0, pose).hold(until=1.0, lag={})
    t.write()
