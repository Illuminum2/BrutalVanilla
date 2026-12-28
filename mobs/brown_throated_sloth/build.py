"""The brown-throated sloth (the main model: the female).

Size: card 0.7 x 0.4 x 0.35 blocks -> about 11 long, 6 high, 6 wide texels. Checked against the
closest mobs: the badger (real about 0.75 m nose to rump, model 18 long) gives about 13 texels for the
sloth's 0.55 m; the model is 12 long (0.75 blocks), 6 high, 8 wide over the arms (0.5 blocks).

Closest mobs we have: eurasian_beaver (12 boxes, legs 2x3x2, head/body width 0.75) and badger
(21 boxes, legs 3x3x3, head/body width 0.75). This model has 10 boxes.

Part list (texels, w x h x l; at() corners are the left, bottom, front corner):
  body              torso 6x4x8 (y 1..5, the belly a texel off the ground), back 4x1x6 on it:
                    the round hunched back; the long hanging fur is painted
    head            skull 4x4x4 (a texel inside the torso), muzzle 2x2x1: the short blunt face
    front_leg_right/left  arm 2x5x2, a texel inside the torso's side; claws 2x1x1 in front of the
                          hand: the three long hooked claws, one box, the toes painted
    hind_leg_right/left   leg 2x3x2, under the torso's side; claws painted
  10 boxes. No ears and no tail: both are hidden in the fur, so they are painted.

Proportion sheet (against the body length 8):
  head 5 long (skull + muzzle) = 0.62; beaver 0.62, vanilla heads are large
  head width 4 = 0.67 of the body's 6 (beaver, badger 0.75): the small round head of a sloth
  arm 5 = 0.62 of the body length, hind leg 3 = 0.38: the long arms, the arm 1.7 times the leg
  back top 6, head top 6: the head is carried at the shoulder, with no neck to see

Signature features: the long arms with the hooked claws, the round shaggy body, the pale face with
the dark stripe through each eye.

Face (front of the skull, 4 wide x 4 high, top row first; E eye in its dark stripe, M muzzle):
  . . . .   y 5..6
  E . . E   y 4..5   eyes at x -2 and +1 (columns 0 and 3), the stripes run back along the sides
  . M M .   y 3..4   muzzle 2 wide (x -1..1), rows y 2..4, 1 long
  . M M .   y 2..3   (painted: the dark nose on the muzzle's top row, the pale lip below)
"""

import numpy as np

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

ARM = 6         # the arm's length, shoulder to wrist, lying forward on the ground
LEG = 4         # the hind leg's length, hip to heel, lying back on the ground
SPLAY = 15      # degrees the limbs turn out from the body at rest (note 4: the sprawl)


def both(**parts):
    """A pose for the right limbs and their mirror twins."""
    p = Pose(**parts)
    return p | p.mirrored()


# Poses: offsets from rest. +x lifts a front limb's hand (it lies forward) and the nose, and lowers a hind foot.
CENTRE = (0, 2, 0)    # the middle of the torso
# Curling up: the back arched, the head tucked to the chest, the feet drawn forward along the belly, the arms up beside
# the head.
TUCKED = Pose(body=rot(8, about=CENTRE) + pos(0, 0.75, 0), head=rot(-85) + pos(0, 0, -0.5)) | both(
    front_leg_right=rot(40, 0, 0) + pos(0, 1, 0), hind_leg_right=rot(10, 148, 0))


def curled(lift):
    """Asleep: a ball, the arms folded across each other over the tucked head. lift: how far the right and the left
    shoulder slide (y, z), texels, to lay the arms on the form's head."""
    (right_y, right_z), (left_y, left_z) = lift
    return TUCKED | Pose(front_leg_right=rot(35, 62, 0) + pos(0, right_y, right_z),
                         front_leg_left=rot(5, -55, 0) + pos(0, left_y, left_z))


# Swimming: afloat, the head up.
FLOAT = Pose(body=rot(10, about=CENTRE) + pos(0, 1, 0), head=rot(-10))
SWIPE_UP = Pose(front_leg_right=rot(45, 20, 0), head=rot(-12))
SWIPE_DONE = Pose(front_leg_right=rot(52, 35, 0), head=rot(-16, 12, 0))   # the head back out of the claw's way
REACH = Pose(front_leg_right=rot(60, -10, 0), head=rot(12, -10, 0))    # up to a twig, looking at it
PULL = Pose(front_leg_right=rot(25, 6, 0), head=rot(0, -27, 0))        # the claws at the mouth, the head turned to them
POSES = {"tucked": TUCKED, "reach": REACH, "float": FLOAT, "swipe_up": SWIPE_UP,
         "swipe_done": SWIPE_DONE, "pull": PULL}


# The measures of each form, texels. The young (forms step): a large head on a short body, short limbs.
SHAPES = {
    None: dict(torso=((6, 4, 8), (-3, 0, -4)), back=((4, 1, 6), (-2, 4, -3)), neck=(0, 3, -4),
               skull=((4, 4, 4), (-2, 1, -7)), muzzle=(2, 2, 1), arm=(ARM, (3, 1, -2), 2), leg=(LEG, (2, 1, 3), 1),
               fold=((1.2, 2), (3, -0.5))),
    "young": dict(torso=((4, 3, 6), (-2, 0, -3)), back=((2, 1, 4), (-1, 3, -2)), neck=(0, 2, -3),
                  skull=((4, 3, 3), (-2, 1, -5)), muzzle=(2, 1, 1), arm=(4, (2, 1, -1), 1), leg=(3, (1, 1, 2), 0),
                  fold=((0.75, 0.75), (1.5, -1.5))),
}
POSES |= {"curled": curled(SHAPES[None]["fold"]), "curled_young": curled(SHAPES["young"]["fold"])}
COATS = (None, "pale")


def build(form=None):
    shape = SHAPES.get(form, SHAPES[None])      # the male has the female's body; only his back differs
    mob = Model("brown_throated_sloth")

    body = mob.add(Part("body", pivot=(0, 2, 0)))
    body.add(Box("torso", shape["torso"][0])).at(shape["torso"][1])      # the belly on the ground
    body.add(Box("back", shape["back"][0])).at(shape["back"][1])

    head = body.add(Part("head", pivot=shape["neck"]))   # the neck, a texel inside the torso
    skull = head.add(Box("skull", shape["skull"][0])).at(shape["skull"][1])
    head.add(Box("muzzle", shape["muzzle"])).attach(skull, "front", align=["bottom"])

    # The arm lies forward along the ground from the shoulder, turned out by SPLAY; the claws
    # hook down in front of the hand.
    length, shoulder, x = shape["arm"]
    arm = Part("front_leg_right", pivot=shoulder, rotation=(0, -SPLAY, 0))
    arm_box = arm.add(Box("front_leg_right", (2, 2, length))).at((x, 0, shoulder[2] - length))
    arm.add(Box("claws_right", (2, 1, 1))).attach(arm_box, "front", align=["bottom"])
    body.add(arm)
    body.add(mirror(arm))

    # The hind leg lies back along the ground from the hip, turned out the same way.
    length, hip, x = shape["leg"]
    leg = Part("hind_leg_right", pivot=hip, rotation=(0, SPLAY, 0))
    leg.add(Box("hind_leg_right", (2, 2, length))).at((x, 0, hip[2] - 1))
    body.add(leg)
    body.add(mirror(leg))

    for make in (walk, breathe, sway, lambda m: climb(m, shape["arm"][0]), lambda m: hang(m, shape), browse, swim, lambda m: sleep(m, shape["fold"]), attack):
        make(mob)

    base = f"brown_throated_sloth_{form}" if form else "brown_throated_sloth"
    for coat in COATS:
        name = f"{base}_{coat}" if coat else base
        mob.add_texture(name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# The crawl (behaviour.md): lateral sequence, duty 0.75. The limbs lie flat, so gait.walk (legs hanging
# from the hip) does not fit: each limb slides back along the body's side while its claws hold the
# ground (the shoulder working in its socket), then lifts and reaches forward again.
CRAWL = {"hind_leg_left": 0.0, "front_leg_left": 0.25, "hind_leg_right": 0.5, "front_leg_right": 0.75}
DUTY = 0.75
CYCLE = 2.7          # seconds: the 0.164-block stride at the plan's 0.06 blocks/s (#253)
REACH_Z = 2.0        # texels each limb travels back along the body while its claws are down


def _limb(touchdown, axis, cycle=CYCLE, reach=REACH_Z):
    """Position (axis 'z' or 'y') of a limb over the crawl cycle, as a function of time."""
    def f(t):
        ph = np.mod(np.asarray(t) / cycle - touchdown, 1.0)
        stance = ph < DUTY
        q = np.clip((ph - DUTY) / (1 - DUTY), 0, 1)
        if axis == "z":
            ease = (1 - np.cos(np.pi * q)) / 2
            return np.where(stance, -reach / 2 + reach * ph / DUTY, reach / 2 - reach * ease)
        return np.where(stance, 0.0, 0.8 * np.sin(np.pi * q))
    return f


def _lift(touchdown, angle, cycle=CYCLE):
    """A limb's pitch while it reaches forward: up off the ground and down again."""
    def f(t):
        ph = np.mod(np.asarray(t) / cycle - touchdown, 1.0)
        q = np.clip((ph - DUTY) / (1 - DUTY), 0, 1)
        return np.where(ph < DUTY, 0.0, angle * np.sin(np.pi * q))
    return f


def walk(mob):
    """The belly crawl: each limb in turn reaches forward and hooks in, then holds while the body is pulled
    over it; the head swings a little towards the pulling arm."""
    anim = mob.animation("walk", CYCLE, "loop")
    for leg, td in CRAWL.items():
        curve(anim, leg, "position", y=_limb(td, "y"), z=_limb(td, "z"))
        curve(anim, leg, "rotation", x=_lift(td, 12 if leg.startswith("front") else -8))
    curve(anim, "head", "rotation", y=wave(3, CYCLE, 0.1))
    curve(anim, "body", "rotation", z=wave(1.5, CYCLE, 0.1))


def breathe(mob):
    """Slow breathing, one breath in 3 s: the round body 0 to 3 % wider, a third of that higher."""
    anim = mob.animation("breathe", 6.0, "loop")
    own_scale(anim, "body", x=1.015 + wave(0.015, 3.0), y=1.005 + wave(0.005, 3.0))


def sway(mob):
    """The head drifts very slowly: 3 degrees of yaw over 12 s, a nod of 1 over 6 s."""
    anim = mob.animation("sway", 12.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 6.0, 0.2), y=wave(3, 12.0) + wave(0.8, 4.0, 0.3))


# The climb's claws slide back along the body while they grip, so they hold still on the bark at one speed:
# CLIMB_REACH / (DUTY * CLIMB_CYCLE) = 4.17 texels, 0.26 blocks a second, the plan's climb (#253).
CLIMB_CYCLE = 1.28
CLIMB_REACH = 4.0


def climb(mob, arm=ARM):
    """On a trunk, up or down it, flat as on the ground: the game lays the ground plane on the bark. One limb at a
    time lets go, reaches ahead and grips again; a gripping limb slides back along the body as the body climbs past
    it, as far as the arm is long (the young's short limbs would part from the head and each other, so it climbs
    slower: 0.17 blocks a second)."""
    anim = mob.animation("climb", CLIMB_CYCLE, "loop")
    reach = CLIMB_REACH * arm / ARM
    for leg, td in CRAWL.items():
        curve(anim, leg, "position", y=_limb(td, "y", CLIMB_CYCLE), z=_limb(td, "z", CLIMB_CYCLE, reach))
        curve(anim, leg, "rotation", x=_lift(td, 18 if leg.startswith("front") else -18, CLIMB_CYCLE))
    curve(anim, "head", "rotation", y=wave(3, CLIMB_CYCLE, 0.1))


HANG_LOOP = (3.4, 11.4)


def _look_round(t):
    """Hanging: the head turns slowly 50 degrees to one side and then the other, starting and ending still."""
    u = np.clip((np.asarray(t) - HANG_LOOP[0]) / (HANG_LOOP[1] - HANG_LOOP[0]), 0, 1)
    return 65 * np.sin(2 * np.pi * u) * np.sin(np.pi * u)


HANG_OFF, HANG_PITCH = 4.0, 20.0     # how far the grown one's body sinks from the branch, and the front further


def _grip(height, reach):
    """The angle, degrees, at which a limb this long puts its claws on the ground from a shoulder this high. The
    claws' lower edge is a texel below the limb's middle, as the shoulder is over the ground at rest."""
    return np.degrees(np.arcsin(np.clip(height / np.hypot(reach, 1), -1, 1)) - np.arctan(1 / reach))


def hang(mob, shape):
    """Under a branch, flat as in climb: the game lays the ground plane on the underside, so its up is down. The slack
    body sinks from the branch at the ends of its limbs while the claws hold; hangs, the head turning slowly to look
    round (the loop: once to each side); then draws itself up again."""
    anim = mob.animation("hang", 14.4, "once")
    arm, shoulder, _ = shape["arm"]
    leg, hip, _ = shape["leg"]
    off = HANG_OFF * arm / ARM

    def sunk(t):
        u = np.interp(t, (0.2, 3.2, 11.6, 14.2), (0, 1, 1, 0))
        return u * u * (3 - 2 * u)

    def joint(t, at):
        """Height of a limb's joint over the ground."""
        pitch = np.radians(HANG_PITCH * sunk(t))
        return CENTRE[1] + off * sunk(t) + (at[1] - CENTRE[1]) * np.cos(pitch) - at[2] * np.sin(pitch)

    def slide(t):
        """How far the short hind legs slide out of the fur to reach."""
        return np.minimum(0, 0.97 * np.hypot(leg - 1, 1) - joint(t, hip)) / np.cos(np.radians(HANG_PITCH * sunk(t)))

    def turned(t):
        """How much of the body's pitch a limb turned out from it takes up."""
        return HANG_PITCH * np.cos(np.radians(SPLAY)) * sunk(t)

    fine = {"tolerance": 0.05}      # so the claws keep hold between the keys, and the long loop section closes
    curve(anim, "body", "position", y=lambda t: off * sunk(t), **fine)
    curve(anim, "body", "rotation", x=lambda t: HANG_PITCH * sunk(t), **fine)
    for side in ("right", "left"):
        curve(anim, f"front_leg_{side}", "rotation",
              x=lambda t: -_grip(joint(t, shoulder), arm + 1) - turned(t), **fine)
        curve(anim, f"hind_leg_{side}", "position", y=slide, **fine)
        curve(anim, f"hind_leg_{side}", "rotation",
              x=lambda t: _grip(np.minimum(joint(t, hip), 0.97 * np.hypot(leg - 1, 1)), leg - 1) - turned(t), **fine)
    curve(anim, "head", "rotation", x=lambda t: -HANG_PITCH / 2 * sunk(t), y=_look_round, **fine)


BROWSE_LOOP = (1.6, 7.6)


def browse(mob):
    """One arm reaches out and up, hooks a twig and pulls it to the mouth; chewing in small nods. The loop is
    two pulls."""
    anim = mob.animation("browse", 9.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.6, REACH, ease="in_out")
    for start in (1.6, 4.6):
        t.at(start + 1.4, PULL, ease="in_out").hold(until=start + 2.4).at(start + 3.0, REACH, ease="in_out")
    t.at(9.0, REST, ease="in_out", lag={})
    for start in (1.6, 4.6):
        t.add("head", "rotation", x=between(wave(2.5, 0.5), start + 1.4, start + 2.4, fade=0.1))
    t.write()


SWIM_CYCLE, SWIM_SWING = 1.2, 75   # seconds a stroke cycle, degrees each way: the plan's 0.43 blocks/s (#253)


def swim(mob):
    """A slow front crawl: afloat, the head up, the long arms reaching forward over the water and pulling back
    in turn; the hind legs trail and kick a little. The pulling arms move back past the body as fast as the game
    moves it (#253)."""
    anim = mob.animation("swim", SWIM_CYCLE, "loop")
    t = Timeline(anim)
    t.at(0, FLOAT).hold(until=SWIM_CYCLE)
    for leg, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        t.add(leg, "rotation", x=wave(SWIM_SWING, SWIM_CYCLE, phase) + 8, y=wave(15, SWIM_CYCLE, phase + 0.25)
              * (1 if leg.endswith("right") else -1))
    for leg, phase in (("hind_leg_right", 0.25), ("hind_leg_left", 0.75)):
        t.add(leg, "rotation", x=wave(8, SWIM_CYCLE, phase))
    t.add("body", "rotation", z=wave(3, SWIM_CYCLE, 0.05))
    t.add("head", "rotation", y=wave(2, SWIM_CYCLE, 0.1))
    t.write()


SLEEP_LOOP = (3.0, 9.0)


def sleep(mob, fold):
    """Curls up, head tucked, then the arms folded over it (the way in); asleep, breathing slowly (the loop:
    two breaths of 3 s, 3.0 to 9.0 s); uncurls, lifts the head and stretches the right arm far forward, slowly."""
    anim = mob.animation("sleep", 14.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.5, TUCKED, ease="in_out").at(2.8, curled(fold), ease="in_out").hold(until=9.3)
    t.at(10.2, TUCKED, ease="in_out").at(11.4, Pose(head=rot(8)), ease="in_out")
    stretch = Pose(head=rot(14), front_leg_right=rot(18, 0, 0) + pos(0, 0, -1))
    t.at(12.4, stretch, ease="in_out").at(14.0, REST, ease="in_out")
    t.add("body", "scale", x=between(0.015 + wave(0.015, 3.0, -0.25), 3.0, 9.0, fade=0.01))   # 0 to 3 %, from 0 at rest
    t.write()


def attack(mob):
    """Hurt or cornered: head raised, one foreclaw lifts and sweeps slowly across in front of it, hooked."""
    anim = mob.animation("attack", 2.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(0.6, SWIPE_UP, ease="in_out")
    t.at(1.0, SWIPE_DONE, ease="in").hold(until=1.2)
    t.at(2.0, REST, ease="in_out", lag={})
    t.write()
