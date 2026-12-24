"""What the flight clips of every bird share: the course of one wing beat, and clips that hold a pose
(docs/behaviour/working/flight.md, The clips of a flight)."""

from dataclasses import dataclass

import numpy as np

from .animate import Pose, Timeline, curve, pos, rot, scale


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


@dataclass(frozen=True)
class SideWing:
    """How a wing beats that rests folded along the flank (rest rotation (0, -90, 90), its span along x). On the
    downstroke it is stretched, its leading edge down and the hand bent up by the load; on the upstroke it is drawn in,
    the leading edge up, the hand hanging down and swept back. The hand follows the arm late."""
    beat: Beat
    span: float = 1.0              # scale along the span, spread
    raised: float = 6              # degrees the arm is above level in the middle of a stroke
    depth: float = 38              # degrees the arm goes up and down from there
    sweep: float = 93              # 90 straight out, more is forward
    hand: tuple | None = (12, -32)   # degrees the hand is bent up on the downstroke and on the upstroke; None without a hand
    back: tuple = (2, 28)          # degrees it is swept back
    late: float = 0.09             # of a beat the hand follows late
    give: float = 0.45             # texels the shoulder moves out at the ends of a stroke, so the wing stays out of the body

    def right(self, t) -> dict:
        """The right wing at time t: {part: {channel: (x, y, z)}}."""
        stroke, up, trail = self.beat.stroke(t), self.beat.up(t), self.beat.up(t, self.late)
        moves = {"wing_right": {
            "scale": (self.span * (1.03 - 0.13 * up), 1, 1),
            "rotation": (-7 + 19 * up, self.sweep + 7 * stroke - 4 * up, -90 + self.raised - self.depth * stroke),
            "position": (self.give * stroke ** 2, 0, 0)}}
        if self.hand:
            (down, hanging), (near, far) = self.hand, self.back
            moves["wing_tip_right"] = {"rotation": (0, -near - (far - near) * trail, down + (hanging - down) * trail)}
        return moves

    def pose(self, t: float = 0.0):
        """Both wings at time t of the beat."""
        right = Pose(**{part: rot(*m["rotation"]) + pos(*m.get("position", (0, 0, 0))) + scale(*m.get("scale", (1, 1, 1)))
                        for part, m in self.right(t).items()})
        return right | right.mirrored()

    def fly(self, mob, level) -> None:
        """The clip `fly`: the wings beat, the rest of the bird keeps the pose `level`, the tail giving a little."""
        anim = mob.animation("fly", self.beat.length, "loop")
        for part in level.parts:
            move = level.move(part)
            for channel, rest in (("rotation", 0), ("position", 0), ("scale", 1)):
                x, y, z = move.channel(channel)
                if part == "tail" and channel == "rotation":
                    curve(anim, part, channel, x=lambda t, x=x: x + 2.5 * self.beat.stroke(t), y=y, z=z)
                elif (x, y, z) != (rest,) * 3:
                    curve(anim, part, channel, x=x, y=y, z=z)
        for part, channels in self.right(0.0).items():
            for channel in channels:
                for side, mirror in (("right", (1, 1, 1)), ("left", (1, -1, -1) if channel == "rotation" else (-1, 1, 1))):
                    signs = (1, 1, 1) if channel == "scale" else mirror
                    x, y, z = (lambda t, i=i, p=part, c=channel, s=signs[i]: s * (self.right(t)[p][c][i] + 0 * np.asarray(t))
                               for i in range(3))
                    curve(anim, part.replace("right", side), channel, x=x, y=y, z=z)


def side_wing_trims(mob, push, hand: bool = True) -> None:
    """What the flight lays on its gaits, for a bird with a `SideWing`. Turning, the tail twists and slides into the turn,
    the head stays more level than the body and looks into it, the inner hand is drawn in. In a stall one wing drops with
    its hand bent up, the other reaches out, and the body twists after it. Under load the wings bend up, the hands most;
    just off the ground the legs still hang from the push (the pose `push`)."""
    def with_hands(pose, **hands):
        return pose | Pose(**hands) if hand else pose

    turn = with_hands(Pose(tail=rot(0, 7, -16) + scale(1.15, 1, 1), head=rot(0, -8, 14),
                           wing_right=rot(5, 0, 0), wing_left=rot(-4, 0, 0)),
                      wing_tip_right=rot(0, -12, 8), wing_tip_left=rot(0, -3, 5))
    stall = with_hands(Pose(body=rot(0, -3, 5), head=rot(0, 3, -5), tail=rot(-8, 6, -10) + scale(1.2, 1, 1),
                            wing_right=rot(8, -8, -24), wing_left=rot(-5, -4, -8)),
                       wing_tip_right=rot(0, -10, 24))
    for name, pose in (("trim_turn", turn), ("trim_stall", stall)):
        still(mob, f"{name}_right", pose)
        still(mob, f"{name}_left", pose.mirrored())
    load = with_hands(Pose(wing_right=rot(0, 3, 5)), wing_tip_right=rot(0, 5, 13))
    still(mob, "trim_strain", load | load.mirrored())
    still(mob, "trim_push", push)
