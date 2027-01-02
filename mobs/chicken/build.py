"""The white hen, the main model; the rooster (form male) and the chick (form young) follow in the
variants step, from their own lines in BODIES; the coat dark (brown) is a texture in each.

Size: the card's 0.5 x 0.6 x 0.3 blocks. A Leghorn hen is about 40 cm long and 40 cm to the top of
the head; the model is 1.4 times that, as small birds here are (the capercaillie cock, 74-85 cm in
life, is 1.2 blocks with his fan and 12.4 texels high; the hen is 12 to her comb, with a smaller
body: 6 x 5 x 7 against his 6 x 6 x 5 plus a 4 x 3 x 4 breast).

Part list (texels, w x h x l):
  body              6 x 5 x 7, y 3..8: the round, deep body, one box
  neck              4 x 2 x 4 hidden inside the body's front; slides out to peck
  head              4 x 4 x 3 on the body's front top, its bottom 1 texel into the body,
                    reaching 2 past the body's front: the head held up over the breast
    beak            2 x 1 x 2 on its front
    wattle          2 x 2 x 1 under the beak, against the face
    comb            2 x 1 x 3 on its top, from the front edge
  tail              4 x 4 x 1 on the rump's top, tipped 20 degrees back: the upright tuft
  wing_right/left   1 x 4 x 6 along the flanks, flush with the body's sides
  leg_right/left    the shank 1 x 3 x 1, 1 texel into the body, 1 texel in from its side
    foot_right/left 2 x 1 x 3 under it, two texels ahead of the shank: one flat box, as on every
                    bird here; the feet stand 2 texels apart, inside the body's width (owner's
                    note: the 3-wide slab feet read too wide and too thick)
  13 boxes in 8 parts.

Proportion sheet (against the body length 7):
  head 3 long + beak 2 = 5, 0.71 of the body; head 4 wide against the body's 6 (0.67, as the
  capercaillie); the vanilla chicken's large head is kept as a block perched over the body's front.
  height: legs 3 visible (0.25 of 12), back at 8, head top at 11, comb to 12; head top / back 1.4.
  wings 1 x 4 x 6 make the model 8 wide, as vanilla's chicken.

Signature features: the round body tipped up at the back by the upright tail, the small head held
high with the red comb and wattles, the thin yellow legs on flat feet.

Face (front of the head, 4 wide x 4 high, top row first; C comb above, K beak, W wattle in front
of the face below the beak; the eyes sit on the side faces at y 9, 1 texel behind the front edge):
  .  C  C  .    y 11 (comb, on top)
  .  .  .  .    y 10
  .  .  .  .    y 9   eyes on the sides
  .  K  K  .    y 8   beak, 2 long
  .  W  W  .    y 7   wattle, below the beak to y 6
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror
from brutalvanilla.wingbeat import Beat, still, strokes, wing_trims

import texture

# Each form's boxes as (size, corner) and its pivots, texels. A form without a box (the chick's
# wattle and comb) leaves it out.
BODIES = {
    None: dict(body=((6, 5, 7), (-3, 3, -3)),
               neck_pivot=(0, 6, -1), neck=((4, 2, 4), (-2, 5, -3)),
               head_pivot=(0, 8, -3), head=((4, 4, 3), (-2, 7, -5)), beak=((2, 1, 2), (-1, 8, -7)),
               wattle=((2, 2, 1), (-1, 6, -6)), comb=((2, 1, 3), (-1, 11, -5)),
               tail_pivot=(0, 7, 3), tail=((4, 4, 1), (-2, 6, 2)), tail_tilt=20,
               wing_pivot=(3, 8, -2), wing=((1, 4, 6), (3, 4, -2)),
               leg_pivot=(1, 4, 0), leg=((1, 3, 1), (1, 1, -1)), foot=((2, 1, 3), (1, 0, -3))),
    # The rooster: a texel taller on longer legs, the head a texel higher, a comb 3 high and 5 long with three points,
    # wattles hanging 3 below the beak, and the tail a plume 4 x 5 x 1 tipped 38 degrees back (the
    # hen's is 4 x 4 x 1 at 20): the contributor's choice A of two tails, made smaller and thinner
    # (an upright block, a long plume and a tuft with a sickle plate read wrong). 15 texels to the
    # comb
    # to a half taller than a hen).
    "male": dict(body=((6, 5, 7), (-3, 4, -3)),
                 neck_pivot=(0, 7, -1), neck=((4, 2, 4), (-2, 6, -3)),
                 head_pivot=(0, 9, -3), head=((4, 4, 3), (-2, 8, -5)), beak=((2, 1, 2), (-1, 9, -7)),
                 wattle=((2, 3, 1), (-1, 6, -6)), comb=((2, 1, 5), (-1, 12, -5)),
                 comb_front=((2, 1, 1), (-1, 13, -5)), comb_middle=((2, 2, 1), (-1, 13, -3)),
                 comb_back=((2, 1, 1), (-1, 13, -1)),
                 tail_pivot=(0, 8, 4), tail=((4, 5, 1), (-2, 7, 3)), tail_tilt=38,
                 wing_pivot=(3, 9, -2), wing=((1, 4, 6), (3, 5, -2)),
                 leg_pivot=(1, 5, 0), leg=((1, 4, 1), (1, 1, -1)), foot=((2, 1, 3), (1, 0, -3))),
    # The chick of a few weeks: a round ball of down 4 x 3 x 5 with a head as wide as the body, a
    # short beak, a stub of a tail, little wings and short legs; 6 texels high (0.38 blocks: a
    # chick is about 10-15 cm, so this is at the small-animal limit and above it, as vanilla's
    # baby chicken is drawn large too).
    "young": dict(body=((4, 3, 5), (-2, 1, -2)),
                  neck_pivot=(0, 3, 0), neck=((2, 1, 3), (-1, 2, -2)),
                  head_pivot=(0, 4, -2), head=((4, 3, 3), (-2, 3, -4)), beak=((2, 1, 1), (-1, 4, -5)),
                  tail_pivot=(0, 3, 3), tail=((2, 1, 1), (-1, 3, 2)), tail_tilt=20,
                  wing_pivot=(2, 4, -1), wing=((1, 2, 3), (2, 2, -1)),
                  leg_pivot=(1, 2, 1), leg=((1, 1, 1), (1, 1, 0)), foot=((1, 1, 2), (1, 0, -1))),
}


def box(name, shape):
    size, corner = shape
    return Box(name, size).at(corner)


def build(form=None):
    mob = Model("chicken")
    shape = BODIES[form]

    body = mob.add(Part("body", pivot=(0, 4, 0)))
    body.add(box("body", shape["body"]))

    neck = body.add(Part("neck", pivot=shape["neck_pivot"]))   # inside the body until it slides out to peck
    neck.add(box("neck", shape["neck"]))
    head = neck.add(Part("head", pivot=shape["head_pivot"]))
    for name in ("head", "beak", "wattle", "comb", "comb_front", "comb_middle", "comb_back"):
        if name in shape:
            head.add(box(name, shape[name]))

    tail = body.add(Part("tail", pivot=shape["tail_pivot"], rotation=(shape["tail_tilt"], 0, 0)))
    tail.add(box("tail", shape["tail"]))

    wing = Part("wing_right", pivot=shape["wing_pivot"])
    wing.add(box("wing_right", shape["wing"]))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=shape["leg_pivot"])
    leg.add(box("leg_right", shape["leg"]))
    leg.add(box("foot_right", shape["foot"]))
    body.add(leg)
    body.add(mirror(leg))

    walk_anim(mob, form)
    run_anim(mob, form)
    breathe(mob)
    eat_ground(mob, form)
    fly(mob)
    glide(mob)
    brake(mob)
    wing_trims(mob, both(legs(rot(30))), hand=False)
    take_off(mob)
    land(mob)
    sleep(mob, form)
    lay_egg(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "dark"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# Animations (behaviour.md). The tools are those of docs/mobs/animating.md; the shapes start from
# the capercaillie's, scaled to a lighter, quicker bird.

BIPED = {"left": (0.0, 0.65), "right": (0.5, 0.65)}      # behaviour.md's walk table
BIPED_RUN = {"left": (0.0, 0.34), "right": (0.5, 0.34)}    # the run: shorter contact, a moment in the air
WALK, RUN = 0.8, 0.34  # cycle lengths, seconds; the run 3 strides a second, the plan's 3.4 blocks/s (#253)
RUN_SWING = 42         # with duty 0.34 a stride of about a block, longer than the walk's 0.34


def smooth(t, start, end):
    """0 before start, 1 after end, an S-curve between."""
    s = np.clip((np.asarray(t, dtype=float) - start) / (end - start), 0.0, 1.0)
    return (1 - np.cos(np.pi * s)) / 2


def both(right, **rest):
    """A pose with the right side as given and the left side its mirror image."""
    one = Pose(**right)
    return one | one.mirrored() | Pose(**rest)


def legs(move):
    return {"leg_right": move}


def wings(roll):
    return {"wing_right": rot(0, 0, roll)}


def flying_wings(roll, sweep=0, twist=0):
    """The wings spread: roll 0 hangs down the flank, 90 is straight out."""
    return {"wing_right": rot(sweep, twist, roll) + scale(1, SPAN, 1)}


def head_bob(period, reach):
    """The head holding nearly still in the air and nodding forward: relative to the body it drifts
    back by `reach` texels over the first 60 % of each step and comes forward in the rest, softly at
    both ends, so it is forward as the next foot lands (the steps start at the footfalls)."""
    def z(t):
        ph = np.mod(np.asarray(t, dtype=float) / period, 1.0)
        back = np.where(ph < 0.6, smooth(ph, 0, 0.6), 1 - smooth(ph, 0.6, 1))
        return reach * (back - 0.5)
    return z


def walk_anim(mob, form=None):
    """The walk of behaviour.md: two legs half a cycle apart, the head holding and snapping
    forward once per step, the tail swinging once a stride."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, BIPED, swing=24,
              body=gait.body_motion(roll=2.0, pitch=1.0, heave=0.25, surge=0.2))
    curve(anim, "head", "position", z=head_bob(WALK / 2, 1.0 if form != "young" else 0.5))
    curve(anim, "tail", "rotation", y=wave(3.0, WALK, -0.1))


RUN_PITCH = -8   # the body flatter, nose down, while running


def run_anim(mob, form=None):
    """The short run: the same alternation with longer, quicker strides and shorter contact, the
    body tipped nose down and level, the neck forward and the head steady, the wings held out a
    little. The body only rolls, once a stride: at this pace every bounce more reads as a shiver.
    The chick's does not even roll: its toes, flush with its flanks, would come out through them."""
    anim = mob.animation("run", RUN, "loop")
    swing, lift = (RUN_SWING, 1.0) if form != "young" else (28, 0.4)   # higher, the chick's feet would go into its belly
    gait.walk(mob, anim, BIPED_RUN, swing=swing, lift=lift, bob=None)
    curve(anim, "body", "rotation", x=RUN_PITCH, z=wave(1.5, RUN, -0.15) if form != "young" else None)
    curve(anim, "body", "position", y=0.3)          # the feet touch the ground and do not sink into it
    curve(anim, "head", "rotation", x=-RUN_PITCH)   # level
    curve(anim, "head", "position", z=-0.8)
    curve(anim, "wing_right", "rotation", z=14)
    curve(anim, "wing_left", "rotation", z=-14)
    curve(anim, "tail", "rotation", x=-6, y=wave(3, RUN, -0.1))


def breathe(mob):
    """A small bird's quick breathing: the body 0 to 3 % wider, one breath a second; the parts
    hanging from it keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 1.0))


LOOK_TILT, LOOK_HEAD = -8, -18   # eyes on the ground before scratching
REACH = {None: 3, "male": 3, "young": 1}   # how far the neck slides out of the body to peck, texels
CLEARANCE = 0.2                  # the beak's height over the ground at the bottom of a peck


def lowest(mob, pose, part="head"):
    """The height of the lowest corner of a part's boxes in a pose."""
    frame = gait.world(mob.part(part), {name: offset[:2] for name, offset in pose.offsets(mob).items()})
    corners = [(x, y, z, 1) for b in mob.part(part).children if isinstance(b, Box)
               for x in (b.from_[0], b.to[0]) for y in (b.from_[1], b.to[1]) for z in (b.from_[2], b.to[2])]
    return min((frame @ np.array(c, float))[1] for c in corners)


def stance(tilt, head, neck=rot(0), sink=0):
    """Tipped forward by tilt about the body's pivot on the hip axis, the legs turned back to stay
    upright, the neck at `neck`, the head at `head` and `sink` texels down into the neck."""
    return both(legs(rot(-tilt)), body=rot(tilt), neck=neck, head=rot(head) + pos(0, -sink, 0))


def peck(mob, reach):
    """The bottom of a peck: the neck slid out and down in front of the feet, the body tipped just far
    enough that the beak reaches the ground."""
    for tilt in range(-6, -60, -1):
        pose = stance(tilt, PECK_HEAD, rot(PECK_NECK) + pos(0, -reach / 3, -reach), sink=0.6)
        if lowest(mob, pose) <= CLEARANCE:
            break
    return pose, stance(tilt + 6, PECK_HEAD + 24, rot(PECK_NECK + 16) + pos(0, -reach / 6, -reach * 0.6), sink=0.9)


PECK_NECK, PECK_HEAD = -28, -30


def scratch(side, tilt, lift):
    """One foot reaching forward and up (lift) or drawn back along the ground (not lift)."""
    angle = -tilt + (22 if lift else -24)
    return {f"leg_{side}": rot(angle) + pos(0, 0.8 if lift else 0.2, 0)}


def eat_ground(mob, form):
    """Scratching and pecking (the loop section, 0.4 to 2.6 s): a backward scrape with the right foot,
    one with the left, then one peck in front of the feet, and up to look again."""
    anim = mob.animation("eat_ground", 3.2, "once")
    down, up = peck(mob, REACH[form])
    look = stance(LOOK_TILT, LOOK_HEAD)
    t = Timeline(anim)
    t.at(0, REST).at(0.4, look)
    for side, at in (("right", 0.6), ("left", 1.1)):
        t.at(at, look | Pose(**scratch(side, LOOK_TILT, True)), ease="out")
        t.at(at + 0.25, look | Pose(**scratch(side, LOOK_TILT, False)), ease="in")
        t.at(at + 0.45, look)
    t.at(1.8, up).at(2.05, down, ease="in").at(2.3, up, ease="out")
    t.at(2.6, look)
    t.at(3.2, REST)
    t.write()


FLAP = 0.16    # one wing beat in fly, seconds: fast and wide, as a chicken flaps
SPAN = 1.3     # the wing is this much longer spread than folded
STROKE = 82    # the roll of the wings in the middle of a beat
DEPTH = 46     # and how far they go up and down from there
# In the air: the body tipped up, the head level, the legs hanging back, the tail spread down.
LEVEL = both(legs(rot(-50) + pos(0, 0.6, 0)), body=rot(14), head=rot(-12), tail=rot(12))
FLYING = LEVEL | both(flying_wings(STROKE))    # fly's first frame: take_off ends in it, land starts from it
BRAKING = both(legs(rot(20)), body=rot(32), head=rot(-28), tail=rot(22))   # body up, feet forward


def beating(t, size):
    """Lays fly's beat on a Timeline, `size(s)` degrees deep at time s."""
    t.add("wing_right", "rotation", z=lambda s: -size(s) * np.sin(2 * np.pi * np.asarray(s, dtype=float) / FLAP))
    t.add("wing_left", "rotation", z=lambda s: size(s) * np.sin(2 * np.pi * np.asarray(s, dtype=float) / FLAP))


def fly(mob):
    """Fast, wide flaps that slow a fall or carry a short hop up. The body is still: the way it flies is the game's."""
    strokes(mob, "fly", Beat(FLAP), LEVEL | both(flying_wings(STROKE + DEPTH, 0, 9)),
            LEVEL | both(flying_wings(STROKE - DEPTH, 0, -9)))


def glide(mob):
    still(mob, "glide", LEVEL | both(flying_wings(92)))


def brake(mob):
    strokes(mob, "brake", Beat(FLAP), BRAKING | both(flying_wings(STROKE + 48, -10, 14)),
            BRAKING | both(flying_wings(STROKE - 40, -18, -4)))


def take_off(mob):
    """A crouch and a jump with hard beats; the feet leave the ground at 0.28 s."""
    length = 5 * FLAP
    t = Timeline(mob.animation("take_off", length, "once"))
    t.at(0, REST).at(0.18, both(legs(rot(8) + pos(0, 0.8, 0)), body=rot(-8) + pos(0, -0.8, 0), head=rot(10)))
    t.at(0.3, both(legs(rot(-10)) | flying_wings(STROKE), body=rot(20) + pos(0, 0.5, 0), head=rot(-14), tail=rot(6)),
         ease="out")
    t.at(length, FLYING)
    beating(t, lambda s: DEPTH * smooth(s, 0.18, 0.34))
    t.write()


def land(mob):
    """From fly's first frame: the body rears, the wings brake, the feet touch at 0.4 s, a dip, the wings fold."""
    t = Timeline(mob.animation("land", 0.95, "once"))
    t.at(0, FLYING).at(0.2, BRAKING | both(flying_wings(STROKE, -14, 4)))
    t.at(0.4, both(legs(rot(-8)) | flying_wings(65, -6), body=rot(10), head=rot(-8), tail=rot(10)))
    t.at(0.55, both(legs(rot(4) + pos(0, 0.8, 0)) | wings(10), body=rot(-4) + pos(0, -0.8, 0), head=rot(4)), ease="out")
    t.at(0.9, REST)
    beating(t, lambda s: DEPTH * (1 - smooth(s, 0.3, 0.48)))
    t.write()


def body_drop(mob):
    """How far the body sinks to sit on the ground: the height of its lowest box."""
    return min(b.from_[1] for b in mob.part("body").children if isinstance(b, Box))


def sitting(mob):
    """On the belly: the body down by its own height above the ground, the legs drawn up into it,
    a little in and back, so the feet are inside the body, clear of its faces."""
    drop = body_drop(mob)
    body = next(b for b in mob.part("body").children if isinstance(b, Box))
    top = mob.part("leg_right").pivot[1]
    fold = min(1, (body.size[1] - 0.8) / top)      # the rooster's legs are as long as his body is deep
    return both(legs(pos(-0.5, drop + 0.4 - top * (1 - fold), 1.5) + scale(1, fold, 1)), body=pos(0, -drop, 0))


def sleep(mob, form):
    """Roosting: it settles onto its belly, the legs drawn up, the head drawn back into the shoulders,
    the tail lowered (the way in, 0 to 1.0 s); asleep, breathing slowly (the loop section, 1.4 to
    5.4 s); the head comes up, it stands (5.9 to 7.1 s, the hurry stretch) and shakes itself once."""
    tuck = pos(0, -0.6, 0.8) if form != "young" else pos(0, -0.2, 0)   # the chick's shoulders would cover its eye
    roost = sitting(mob) | Pose(head=rot(-4) + tuck, tail=rot(12))
    anim = mob.animation("sleep", 8.2, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1})
    t.at(0, REST)
    t.at(1.0, roost, ease="in", lag={"head": 0.25, "tail": 0.15})
    t.hold(until=5.4, lag={})
    t.at(5.9, roost | Pose(head=rot(6)), lag={})
    up = 7.1
    t.at(up, REST, lag={})
    t.hold(until=8.2, lag={})
    t.add("body", "scale", x=between(wave(0.025, 2.0), 1.4, 5.4))
    t.add("head", "rotation", x=between(wave(1, 2.0, -0.1), 1.4, 5.4))
    for part, amount, delay in (("head", 12, 0.0), ("wing_right", 8, 0.06), ("wing_left", -8, 0.06),
                                ("tail", 8, 0.1)):
        t.add(part, "rotation", z=between(wave(amount, 0.4, -(up + delay) / 0.4), up + delay, up + delay + 0.8, fade=0.1))
    t.write()


def lay_egg(mob):
    """Laying: she settles onto her belly (0 to 0.9 s), strains with the body pushed forward, the tail
    pumping once (the loop section, 1.0 to 2.2 s), stands up (2.4 to 3.2 s) and cackles, the head
    thrown up once with the beak at the sky (3.5 to 4.1 s)."""
    sit = sitting(mob)
    anim = mob.animation("lay_egg", 4.8, "once")
    t = Timeline(anim)
    t.at(0, REST)
    t.at(0.9, sit | Pose(head=rot(-4)), ease="in")
    t.at(1.0, sit | Pose(body=pos(0, -body_drop(mob), -0.4), head=rot(-8), tail=rot(-6)), lag={})
    t.hold(until=2.2, lag={})
    t.at(2.4, sit | Pose(head=rot(-4)), lag={})
    t.at(3.2, REST, ease="out", lag={})
    t.at(3.6, Pose(head=rot(14) + pos(0, 0.4, 0), body=rot(4)), lag={"head": 0.05})
    t.hold(until=4.1, lag={})
    t.at(4.7, REST, lag={})
    t.hold(until=4.8, lag={})
    pump = lambda s: np.sin(np.pi * np.clip((np.asarray(s, float) - 1.0) / 1.2, 0, 1)) ** 2
    t.add("tail", "rotation", x=lambda s: -10 * pump(s))
    t.add("body", "rotation", x=lambda s: 3 * pump(s))      # the breast up, the vent pressed down
    t.write()


POSES = {"look": stance(LOOK_TILT, LOOK_HEAD), "peck": stance(-20, PECK_HEAD, rot(PECK_NECK) + pos(0, -1, -3), sink=0.6)}
