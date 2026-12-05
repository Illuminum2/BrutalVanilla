"""The lynx (the main model), reworked blocky in the owner's pass: a few clean boxes, the detail
painted (spots, cheek ruff, pale chin, black toe marks, the black tail tip).

Size (note 24, wolf size): card 1.3 x 1.25 x 0.5 blocks (length x height to the tuft tips x width)
-> about 21 long, 20 high, 8 wide texels; the back at 13 like the vanilla wolf's.

Part list (texels, w x h x l):
  body              one box 8x7x12, y 6..13 (note 25: one body box; level back)
    head            a cube 6x6x5, y 9..15, 1 into the body's front; muzzle 4x3x2 at its bottom, sticking out 2;
                    the cheek ruff's beard: a plane 6x2 hanging under the back of the jaw (note 25)
      ear_right/left  2x3x1 on the head's top outer corners, a black tuft plane 1x2 on top
      coat_snow_ruff  the winter ruff hangs 1 lower: a plane 6x1 under the beard, snow coat only (note 23)
    front_leg_right/left, hind_leg_right/left  plain columns 3x7x3, 6 below the body, flush with its sides and ends
    tail            a stub 2x2x4, hanging back 30 deg from the body's top back edge
  13 boxes (3 of them planes) and the snow coat's plane.

Proportion sheet (against the body length 12; the closest mobs: wolf, badger, ibex, marmot):
  head 5 + muzzle 2 = 7 long = 0.58 of the body; 6 wide on the 8-wide body (vanilla wolf: 6 on its 8-wide mane)
  legs 6 below the body = 0.5 of it, 3x3 = 3/8 of the body's width (wolf 2/8, ibex 3/8)
  back 13, head top 15, ear tips 18, tuft tips 20

Signature features: the black ear tufts, the cheek ruff with its beard, the stub tail with the black tip,
the big spotted coat; all but the tufts, the beard and the tail are painted.

Face (front of the head, 6 wide x 6 high, top row first; E eye, P pupil, T tear line, M muzzle, C pale cheek):
      . . . . . .     y 14
      E P . . P E     y 13   eyes 2 wide on the outer columns, pupils inside, 2 apart
      C T . . T C     y 12   pale under the eyes, the dark tear line under the pupils
      C M M M M C     y 11   muzzle 4 wide, centred, rows y 9..11, 2 long; the cheeks beside it pale
      C M M M M C     y 10
      C M M M M C     y 9
"""

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


COATS = (None, "snow", "spotted")   # the card's [coats]: textures painted by texture.paint(coat=...)

# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
LYNX_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
EARS = ("ear_right", "ear_left")
HIND_HIPS = (0, 7, 4)    # the hind legs' pivots
FRONT_HIPS = (0, 7, -5)  # the front legs' pivots

# Pounce: gather onto the haunches with the head low, leap with the forelegs reaching far
# forward (the hind feet stay planted; the game moves the mob), land nose down.
CROUCH = Pose(   # rigid legs cannot let the body sink: it shifts back onto the haunches, the head goes low
    body=pos(0, 0, 1),
    front_leg_right=rot(5), front_leg_left=rot(5),
    head=rot(4) + pos(0, -1, 0), ear_right=rot(-12), ear_left=rot(-12), tail=rot(15),
)
LEAP = Pose(
    body=rot(18, about=HIND_HIPS),
    front_leg_right=rot(55), front_leg_left=rot(55),
    head=rot(-14), ear_right=rot(-15), ear_left=rot(-15), tail=rot(-25),
)
LAND = Pose(    # nose down onto the forepaws; lifted so the pitch does not sink the forefeet
    body=rot(-2, about=HIND_HIPS) + pos(0, 0.3, 0),
    front_leg_right=rot(5), front_leg_left=rot(5),
    head=rot(-8), ear_right=rot(-8), ear_left=rot(-8), tail=rot(5),
)
POSES = {"crouch": CROUCH, "leap": LEAP, "land": LAND}


def _hip(box):
    """The top middle of a 3-wide leg box has no whole-texel x (nor z): the pivot sits half a texel
    towards the mob's middle (and the front), the same on both sides through the mirror."""
    return (box.from_[0] + 1, box.to[1], (box.from_[2] + box.to[2]) // 2)


def build():
    mob = Model("lynx")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    torso = body.add(Box("body", (8, 7, 12))).at((-4, 6, -6))

    head = body.add(Part("head", pivot=(0, 11, -6)))   # the neck, at the body's front face inside the head
    skull = head.add(Box("head", (6, 6, 5))).attach(torso, "front", align=["top"], inset=1, offset={"top": 2})
    head.add(Box("muzzle", (4, 3, 2))).attach(skull, "front", align=["bottom"])
    # The cheek ruff below the jaw (note 25): one plane across the back of the jaw, hanging 2 below the head.
    beard = head.add(Box("ruff", (6, 2, 0))).attach(skull, "bottom", align=["back"], offset={"front": 2})
    snow = head.add(Part("coat_snow_ruff"))   # the winter ruff hangs a texel lower (note 23)
    snow.add(Box("coat_snow_ruff", (6, 1, 0))).attach(beard, "bottom", align=["back"])
    snow.pivot = beard.point("bottom")
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", (2, 3, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.add(Box("tuft_right", (1, 2, 0))).attach(ear_box, "top", align=["right", "back"])
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    # Plain column legs 3x3 (note 25), flush with the body's sides and ends, 1 into it: 6 apart, room for the swing.
    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (3, 7, 3))).attach(torso, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (3, 7, 3))).attach(torso, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(30, 0, 0)))   # the stub hangs back and down
    stub = tail.add(Box("tail", (2, 2, 4))).attach(torso, "back", align=["top"], inset=1)
    tail.pivot = stub.point("top", "front")

    walk(mob)
    idle(mob)
    stalk(mob)
    pounce(mob)

    for coat in COATS:
        name = mob.name if coat is None else f"{mob.name}_{coat}"
        mob.add_texture(name, texture.paint(mob, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def walk(mob):
    """Slow lateral-sequence cat walk with weight: the shoulders roll and the body sinks onto each
    fore foot; the head stays nearly level but turns softly with the shoulders, a little late; the
    ears bob back late on each step; the tail swings and bounces after the body."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, LYNX_WALK, swing=20,
                       body=gait.body_motion(roll=1.2, pitch=0.8, heave=0.3, surge=0.25, sway=0.15))
    curve(anim, "head", "rotation", x=wave(-0.8, 0.5, -0.05) + wave(1.2, 0.5, -0.15),   # level against the pitch, a soft nod after it
          y=wave(3, 1.0, -0.1), z=wave(-0.8, 1.0, -0.05))                                # the look follows the shoulders; level against the roll
    for ear, side in (("ear_right", 1), ("ear_left", -1)):
        curve(anim, ear, "rotation", x=wave(4, 0.5, -0.25), z=side * wave(2, 1.0, -0.3))
    curve(anim, "tail", "rotation", y=wave(10, 1.0, -0.25), x=wave(4, 0.5, -0.25))
    return result


def stalk(mob):
    """Low and slow: short placed steps, the body a little lower and nose down, the head low and
    forward, the tail low and still, the ears forward."""
    anim = mob.animation("stalk", 1.6, "loop")
    gait.walk(mob, anim, LYNX_WALK, swing=14,
              body=gait.body_motion(roll=0.6, pitch=lambda t: -1.0, heave=lambda t: -0.2))
    curve(anim, "head", "position", y=-1.0, z=-1.0)
    curve(anim, "head", "rotation", x=1.0 + wave(-0.4, 0.8, -0.05))   # level against the body's pitch
    curve(anim, "tail", "rotation", x=18 + wave(1, 0.8, -0.2))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)


def pounce(mob):
    """Gather low, wiggle the hind end, leap with the forelegs reaching, land nose down, recover."""
    anim = mob.animation("pounce", 2.0, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left"))
    late = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.1}
    t.at(0, REST).at(0.4, CROUCH, lag=late)
    t.hold(until=0.95, lag={})
    t.at(1.15, LEAP, ease="out", lag=late)                 # the push: fast out of the crouch
    t.at(1.4, LAND, ease="in", lag=late)                   # comes down onto the forepaws
    t.at(1.9, REST, ease="settle", amount=0.08, lag=late)
    t.add("body", "rotation", y=between(wave(3, 0.25), 0.45, 0.95, fade=0.1))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(8, 0.25, -0.1), 0.45, 0.95, fade=0.1))
    t.write()


def idle(mob):
    """Standing and watching (note 27): slow breathing, the head looks around and tilts into the
    look, snaps once towards a sound (note 28), the ears turn one at a time towards sounds and settle back, the tail
    sways a little and its tip flicks now and then; uneven times, no clock. The feet stay planted."""
    anim = mob.animation("idle", 9.0, "loop")
    t = Timeline(anim)
    t.at(0, REST).hold(until=9.0)
    # A sound to the left at 5.4 s (note 28): the left ear turns to it first, then the head snaps 18 deg
    # that way in 0.15 s, holds while listening and turns back.
    t.add("head", "rotation", y=wave(14, 9.0) + wave(3, 3.0, 0.2) + between(lambda t: 18 + 0 * t, 5.55, 6.9, fade=0.15),
          x=wave(1.5, 4.5, 0.1), z=wave(4, 9.0, 0.05))
    t.add("ear_right", "rotation", y=twitch(1.3, 25, length=1.2) + twitch(6.1, -15, length=0.8),
          x=twitch(4.4, -10) + twitch(1.35, 6, length=0.6))
    t.add("ear_left", "rotation", y=twitch(2.9, -25, length=1.4) + twitch(5.4, 20, length=1.0) + twitch(7.3, 12, length=0.6),
          x=twitch(2.95, 6, length=0.6))
    t.add("tail", "rotation", y=wave(5, 4.5, 0.1) + twitch(2.2, 12) + twitch(5.0, -10) + twitch(7.9, 9),
          x=wave(2, 3.0, -0.15))                                          # rises and falls a little with the breath, late
    t.write()
    own_scale(anim, "body", x=1.01 + wave(0.01, 3.0), y=1.006 + wave(0.006, 3.0))   # breathing
