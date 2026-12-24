"""The white hen, the main model; the rooster (form male) and the chick (form young) follow in the
variants step, from their own lines in BODIES; the coat dark (brown) is a texture in each.

Size: the card's 0.5 x 0.6 x 0.3 blocks. A Leghorn hen is about 40 cm long and 40 cm to the top of
the head; the model is 1.4 times that, as small birds here are (the capercaillie cock, 74-85 cm in
life, is 1.2 blocks with his fan and 12.4 texels high; the hen is 12 to her comb, with a smaller
body: 6 x 5 x 7 against his 6 x 6 x 5 plus a 4 x 3 x 4 breast).

Part list (texels, w x h x l):
  body              6 x 5 x 7, y 3..8: the round, deep body
    breast          4 x 3 x 1 on its front, y 4..7: the chest pushed forward
  head              4 x 4 x 3 on the body's front top, its bottom 1 texel into the body,
                    reaching 2 past the body's front: the head held up over the breast
    beak            2 x 1 x 2 on its front
    wattle          2 x 2 x 1 under the beak, against the face
    comb            2 x 1 x 3 on its top, from the front edge
  tail              4 x 4 x 2 on the rump's top, tipped 20 degrees back: the upright tuft
  wing_right/left   1 x 4 x 6 along the flanks, flush with the body's sides
  leg_right/left    the shank 1 x 3 x 1, 1 texel into the body, 1 texel in from its side
    foot_right/left 1 x 1 x 4 under it: the middle toe 2 texels forward, the hind toe 1 back
    toe_right/left  1 x 1 x 1 beside the middle toe, a texel behind its tip: the outer toe; the
                    feet stand 2 texels apart, inside the body's width (owner's note: the 3-wide
                    slab feet read too wide and too thick)
  15 boxes in 7 parts; the capercaillie, the closest bird, has 14.

Proportion sheet (against the body length 8, breast front to rump):
  head 3 long + beak 2 = 5, 0.63 of the body; head 4 wide against the body's 6 (0.67, as the
  capercaillie); the vanilla chicken's large head is kept as a block perched over the breast.
  height: legs 3 visible (0.25 of 12), back at 8, head top at 11, comb to 12; head top / back 1.4.
  wings 1 x 4 x 6 make the model 8 wide, as vanilla's chicken.

Signature features: the round body tipped up at the back by the upright tail, the small head held
high with the red comb and wattles, the thin yellow legs on thin, forked toes.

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
# breast, wattle and comb) leaves it out.
BODIES = {
    None: dict(body=((6, 5, 7), (-3, 3, -3)), breast=((4, 3, 1), (-2, 4, -4)),
               head_pivot=(0, 8, -3), head=((4, 4, 3), (-2, 7, -5)), beak=((2, 1, 2), (-1, 8, -7)),
               wattle=((2, 2, 1), (-1, 6, -6)), comb=((2, 1, 3), (-1, 11, -5)),
               tail_pivot=(0, 7, 4), tail=((4, 4, 2), (-2, 6, 3)), tail_tilt=20,
               wing_pivot=(3, 8, -2), wing=((1, 4, 6), (3, 4, -2)),
               leg_pivot=(1, 4, 0), leg=((1, 3, 1), (1, 1, -1)), foot=((1, 1, 4), (1, 0, -3)),
               toe=((1, 1, 1), (2, 0, -2))),
    # The rooster: a texel taller on longer legs, the head a texel higher, a comb 3 high and 3 long,
    # wattles hanging 3 below the beak, and the tail a plume 4 x 5 x 2 tipped 38 degrees back (the
    # hen's is 4 x 4 x 2 at 20): the contributor's choice A of two tails, made smaller and thinner
    # (an upright block, a long plume and a tuft with a sickle plate read wrong). 15 texels to the
    # comb
    # to a half taller than a hen).
    "male": dict(body=((6, 5, 7), (-3, 4, -3)), breast=((4, 3, 1), (-2, 5, -4)),
                 head_pivot=(0, 9, -3), head=((4, 4, 3), (-2, 8, -5)), beak=((2, 1, 2), (-1, 9, -7)),
                 wattle=((2, 3, 1), (-1, 6, -6)), comb=((2, 3, 3), (-1, 12, -5)),
                 tail_pivot=(0, 8, 4), tail=((4, 5, 2), (-2, 7, 3)), tail_tilt=38,
                 wing_pivot=(3, 9, -2), wing=((1, 4, 6), (3, 5, -2)),
                 leg_pivot=(1, 5, 0), leg=((1, 4, 1), (1, 1, -1)), foot=((1, 1, 4), (1, 0, -3)),
                 toe=((1, 1, 1), (2, 0, -2))),
    # The chick of a few weeks: a round ball of down 4 x 3 x 5 with a head as wide as the body, a
    # short beak, a stub of a tail, little wings and short legs; 6 texels high (0.38 blocks: a
    # chick is about 10-15 cm, so this is at the small-animal limit and above it, as vanilla's
    # baby chicken is drawn large too).
    "young": dict(body=((4, 3, 5), (-2, 1, -2)),
                  head_pivot=(0, 4, -2), head=((4, 3, 3), (-2, 3, -4)), beak=((2, 1, 1), (-1, 4, -5)),
                  tail_pivot=(0, 3, 3), tail=((2, 1, 1), (-1, 3, 2)), tail_tilt=20,
                  wing_pivot=(2, 4, -1), wing=((1, 2, 3), (2, 2, -1)),
                  leg_pivot=(1, 2, 0), leg=((1, 2, 1), (1, 0, -1)), foot=((1, 1, 2), (1, 0, -2)),
                  toe=((1, 1, 1), (2, 0, -1))),
}


def box(name, shape):
    size, corner = shape
    return Box(name, size).at(corner)


def build(form=None):
    mob = Model("chicken")
    shape = BODIES[form]

    body = mob.add(Part("body", pivot=(0, 4, 0)))
    body.add(box("body", shape["body"]))
    if "breast" in shape:
        body.add(box("breast", shape["breast"]))

    head = body.add(Part("head", pivot=shape["head_pivot"]))
    for name in ("head", "beak", "wattle", "comb"):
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
    leg.add(box("toe_right", shape["toe"]))
    body.add(leg)
    body.add(mirror(leg))

    walk_anim(mob)
    run_anim(mob)
    breathe(mob)
    eat_ground(mob)
    fly(mob)
    glide(mob)
    brake(mob)
    wing_trims(mob, both(legs(rot(30))), hand=False)
    take_off(mob)
    land(mob)
    sleep(mob)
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
BIPED_RUN = {"left": (0.0, 0.4), "right": (0.5, 0.4)}    # the run: shorter contact, a moment in the air
WALK, RUN = 0.8, 0.25  # cycle lengths, seconds; the run 4 strides a second, the plan's 3.4 blocks/s (#253)
RUN_SWING = 36         # with duty 0.4 a 0.85 block stride, longer than the walk's 0.34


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
    """The head holding still in the air and snapping forward: relative to the body it drifts
    back by `reach` texels over the first 75 % of each step, then snaps forward in the last 25 %,
    so the snap ends as the next foot lands (the steps start at the footfalls)."""
    def z(t):
        ph = np.mod(np.asarray(t, dtype=float) / period, 1.0)
        back = np.where(ph < 0.75, ph / 0.75, 1 - (ph - 0.75) / 0.25)
        return reach * (back - 0.5)
    return z


def walk_anim(mob):
    """The walk of behaviour.md: two legs half a cycle apart, the head holding and snapping
    forward once per step, the tail and folded wings following."""
    anim = mob.animation("walk", WALK, "loop")
    gait.walk(mob, anim, BIPED, swing=24,
              body=gait.body_motion(roll=2.0, pitch=1.0, heave=0.25, surge=0.2))
    curve(anim, "head", "position", z=head_bob(WALK / 2, 1.0))
    curve(anim, "head", "rotation", x=wave(2.0, WALK / 2, 0.05))
    gait.follow(anim, "tail", "body", lag=0.06, scale=(-12, 0, 0), source_channel="position",
                source_axis="y")
    for wing in ("wing_right", "wing_left"):
        gait.follow(anim, wing, "body", lag=0.08, scale=(0, 0, 3), source_channel="position",
                    source_axis="y")


RUN_PITCH = -8   # the body flatter, nose down, while running


def run_rock(t):
    """The body's small nose-down rock onto each footfall, twice a stride."""
    return 1.0 * np.cos(4 * np.pi * np.asarray(t, float) / RUN)


def run_anim(mob):
    """The short run: the same alternation with longer, quicker strides and shorter contact, the
    body tipped nose down and level, the neck forward and the head steady, the wings held out a
    little and fluttering."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, BIPED_RUN, swing=RUN_SWING,
              body=gait.body_motion(pitch=lambda t: RUN_PITCH + run_rock(t),
                                    roll=1.5, heave=0.3))
    curve(anim, "head", "rotation", x=lambda t: -RUN_PITCH - run_rock(t))   # level and steady: undoes the body's rock
    curve(anim, "head", "position", z=-0.6)
    curve(anim, "wing_right", "rotation", z=14 + wave(5, RUN / 2, 0.2))
    curve(anim, "wing_left", "rotation", z=-(14 + wave(5, RUN / 2, 0.2)))
    curve(anim, "tail", "rotation", x=-6 + wave(3, RUN / 2, 0.15))


def breathe(mob):
    """A small bird's quick breathing: the body 0 to 3 % wider, two breaths a second; the parts
    hanging from it keep their size and place."""
    anim = mob.animation("breathe", 1.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 0.5))


def turned(points, pitch, pivot):
    """(y, z) points turned by pitch degrees (positive: the front up) about a (y, z) pivot."""
    a = np.radians(pitch)
    y, z = points[:, 0] - pivot[0], points[:, 1] - pivot[1]
    return np.stack([y * np.cos(a) - z * np.sin(a) + pivot[0], y * np.sin(a) + z * np.cos(a) + pivot[1]], axis=1)


LOOK_TILT, LOOK_HEAD = -8, -18   # eyes on the ground before scratching
PECK = -30                       # a peck on top of the foraging head


def beak_low(mob, tilt, pitch):
    """The lowest point of the beak with the body tipped by tilt and the head turned to pitch."""
    beak = next(b for b in mob.part("head").boxes() if b.name == "beak")
    corners = np.array([(y, z) for y in (beak.from_[1], beak.to[1]) for z in (beak.from_[2], beak.to[2])], float)
    head, body = mob.part("head").pivot, mob.part("body").pivot
    return turned(turned(corners, pitch, head[1:]), tilt, body[1:])[:, 0].min()


def forage_tilt(mob, head, clearance=0.4):
    """The least forward tilt of the body at which the bottom of a peck brings the beak within
    `clearance` texels of the ground."""
    for tilt in range(-10, -60, -1):
        if beak_low(mob, tilt, head + PECK) <= clearance:
            return tilt
    return -60


def stance(tilt, head, **more):
    """Tipped forward by tilt about the body's pivot on the hip axis, the legs turned back to stay
    upright, the head at `head`; more: extra parts (a lifted foot)."""
    pose = both(legs(rot(-tilt)), body=rot(tilt), head=rot(head))
    return pose | Pose(**more)


def scratch(side, tilt, lift):
    """One foot reaching forward and up (lift) or drawn back along the ground (not lift)."""
    angle = -tilt + (22 if lift else -24)
    return {f"leg_{side}": rot(angle) + pos(0, 0.8 if lift else 0.2, 0)}


def pecks(start, count, length=0.6):
    """count pecks from start, each `length` long."""
    def f(t):
        c = np.asarray(t, dtype=float) - start
        on = (c >= 0) & (c <= count * length)
        return np.where(on, PECK * np.sin(np.pi * np.mod(c, length) / length) ** 2, 0.0)
    return f


def eat_ground(mob):
    """Scratching and pecking (the loop section, 0.4 to 4.4 s): two backward scrapes with the right
    foot, two with the left, the body tipping forward and two pecks at the scraped spot, then up to
    look again."""
    anim = mob.animation("eat_ground", 5.0, "once")
    tilt = forage_tilt(mob, -20)
    look = stance(LOOK_TILT, LOOK_HEAD)
    t = Timeline(anim)
    t.at(0, REST).at(0.4, look)
    at = 0.6
    for side in ("right", "left"):
        for _ in range(2):
            t.at(at, look | Pose(**scratch(side, LOOK_TILT, True)), ease="out")
            t.at(at + 0.2, look | Pose(**scratch(side, LOOK_TILT, False)), ease="in")
            at += 0.4
        t.at(at, look)
        at += 0.2
    t.at(2.8, stance(tilt, -20), ease="in_out")
    t.hold(until=4.0)
    t.at(4.4, look)
    t.at(5.0, REST)
    t.add("head", "rotation", x=pecks(2.8, 2))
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
    """On the belly: the body down by its own height above the ground, the legs drawn up into it and
    1 texel in, so the feet are inside the body."""
    drop = body_drop(mob)
    return both(legs(pos(-1, drop, 0)), body=pos(0, -drop, 0))


def sleep(mob):
    """Roosting: it settles onto its belly, the legs drawn up, the head drawn back into the shoulders,
    the tail lowered (the way in, 0 to 1.0 s); asleep, breathing slowly (the loop section, 1.4 to
    5.4 s); the head comes up, it stands (5.9 to 7.1 s, the hurry stretch) and shakes."""
    roost = sitting(mob) | Pose(head=rot(-4) + pos(0, -0.6, 0.8), tail=rot(12))
    anim = mob.animation("sleep", 8.2, "once")
    t = Timeline(anim)
    t.at(0, REST)
    t.at(1.0, roost, ease="in", lag={"head": 0.25, "tail": 0.15})
    t.hold(until=5.4, lag={})
    t.at(5.9, roost | Pose(head=rot(6)), lag={})
    up = 7.1
    t.at(up, REST, lag={})
    t.hold(until=8.2, lag={})
    t.add("body", "scale", x=between(wave(0.025, 2.0), 1.4, 5.4))
    t.add("head", "rotation", x=between(wave(1, 2.0, -0.1), 1.4, 5.4))
    decay = lambda s: np.clip(1 - (np.asarray(s, dtype=float) - up) / 0.8, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("wing_right", 10, 0.03), ("wing_left", -10, 0.03),
                                ("tail", 10, 0.06)):
        shake = wave(amount, 0.12, -delay / 0.12)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 0.9, fade=0.06))
    t.write()


def lay_egg(mob):
    """Laying: she settles onto her belly (0 to 0.9 s), strains with the body pushed forward and the
    tail pumping three times (the loop section, 1.0 to 3.4 s), stands up (3.6 to 4.4 s) and cackles
    with the head up, three quick jerks of the beak at the sky (4.6 to 5.8 s)."""
    sit = sitting(mob)
    anim = mob.animation("lay_egg", 6.4, "once")
    t = Timeline(anim)
    t.at(0, REST)
    t.at(0.9, sit | Pose(head=rot(-4)), ease="in")
    t.at(1.0, sit | Pose(body=pos(0, -body_drop(mob), -0.4), head=rot(-8), tail=rot(-6)), lag={})
    t.hold(until=3.4, lag={})
    t.at(3.6, sit | Pose(head=rot(-4)), lag={})
    t.at(4.4, REST, ease="out", lag={})
    t.at(4.7, Pose(head=rot(-16) + pos(0, 0.4, 0), body=rot(4)), lag={"head": 0.05})
    t.hold(until=5.7, lag={})
    t.at(6.3, REST, lag={})
    t.hold(until=6.4, lag={})
    t.add("tail", "rotation", x=between(lambda s: -10 * np.sin(np.pi * np.mod(np.asarray(s, float) - 1.0, 0.8) / 0.8) ** 2,
                                        1.0, 3.4))
    t.add("body", "rotation", x=between(lambda s: -3 * np.sin(np.pi * np.mod(np.asarray(s, float) - 1.0, 0.8) / 0.8) ** 2,
                                        1.0, 3.4))
    t.add("head", "rotation", x=between(lambda s: -7 * np.abs(np.sin(np.pi * (np.asarray(s, float) - 4.7) / 0.33)),
                                        4.7, 5.7))
    t.write()


POSES = {"look": stance(LOOK_TILT, LOOK_HEAD), "forage": stance(-30, -20)}
