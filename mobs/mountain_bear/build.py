"""The mountain bear (grizzly), the main model.

Size: card 2 x 1.4 x 0.9 blocks -> about 32 long, 22 high, 14 wide texels; 19 high (+ fur) after note 8.

Part list (texels, w x h x l):
  body              chest 14x7x12, shoulders 12x2x11, withers 10x1x9 (no hump box: note 8);
                    rump 14x6x11, haunch 12x1x10, croup 10x1x8: the back rounded in steps (notes 4, 9)
    head            skull 8x7x6, brow 8x2x1 over the eyes, snout 4x3x2, nose 2x3x1 (the dished grizzly face),
                    jaw 4x1x1 under the snout, set back: the chin
      cheek_right/left  planes 0x4x4 flaring back from the skull's sides
      ear_right/left  3x2x1 with a 1x1x1 step on top: round, wide apart at the back of the skull
    front_leg_right/left  leg 6x8x6 (1 inside the body), paw 6x2x7, three claws 1x1x2 in front of it,
                          forearm fur 4x4x1 behind the leg, elbow tuft 1x3x2 outside (notes 11, 12, 14)
    hind_leg_right/left   thigh 6x4x8 (1 inside the body), shank 6x4x6 (note 15), paw 6x2x8 (the long plantigrade
                          sole) with three claws 1x1x1, hip tuft 1x3x2 outside at the back of the thigh
    shoulder_muscle_right/left 1x5x6, haunch_muscle_right/left 1x5x7 on the body's sides (note 18)
    flank_fur_right/left  planes 0x4x6 between them, lower edge out 20 degrees
    collar_right/left     planes 0x6x3 in front of the chest's sides, front edge turned in 30 degrees
    tail            stub 4x4x3
    ruff            plane 8x4 hanging from the chest's lower front edge (the long neck fur)
    fringe_right/left  planes 0x4x4 and 0x3x4 hanging from the belly's side edges, between the legs
    shoulder_fur    plane 10x2 standing on the withers' back edge, laid back 75 degrees (notes 10, 16)
  61 boxes (a hidden neck filler; note 18: flank muscles and fur; note 3: grizzly face, shaggy shoulders, cheek fur; notes 4, 9: rounder back; note 8: no hump
  box; notes 11, 12: paws, claws and forearm fur; note 14: jaw, round ears, collar, ragged fringes,
  tufts, thighs, hind claws, a fuller tail).

Proportion sheet (against the body length 22 = chest 12 + rump 11 - 1 overlap):
  head 9 long (skull + snout) = 0.41; vanilla polar bear about 0.37, forest bear 0.36
  leg 9 high below the body = 0.41 of the body length; body depth 10 (chest to withers) = 0.45
  shoulder top 19 above the ground, rump top 17: the shoulders stand 2 higher (forest bear's hump 4; note 8)
  head top 17: carried below the shoulders

Signature features: the raised, shaggy shoulders, the long front claws, the long overhanging fur
on the neck and belly (and, in the texture, the pale grizzled tips on back and shoulders).

Face (front of the skull, 8 wide x 7 high, top row first; B brow, S snout, N nose, E eye):
  B B B B B B B B   y 16   brow 1 texel in front of the skull, rows y 15..16
  B B B B B B B B   y 15
  . E . . . . E .   y 14   eyes at x -3 and +2 (columns 1 and 6), 4 apart, under the brow
  . . S N N S . .   y 13   snout 4 wide, centred, rows y 11..13, 2 long;
  . . S N N S . .   y 12   nose 2 wide, rows y 11..13, 1 further forward
  . . S N N S . .   y 11
  . . J J J J . .   y 10   jaw 4 wide, 1 behind the snout's front
"""

import math

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

LEG = (6, 8, 6)          # the front leg, 1 texel sunk into the body, standing on its paw
FRONT_PAW = (6, 2, 7)    # 1 texel further forward than the leg
FRONT_CLAW = (1, 1, 2)   # each front claw; the depth is how far it reaches past the paw
THIGH = (6, 4, 8)        # the hind leg's top, 1 texel sunk into the body
SHANK = (6, 4, 6)        # as wide as the thigh and paw (note 15)
HIND_PAW = (6, 2, 8)     # the long sole: flush with the shank's back, 2 texels further forward
HIND_CLAW = (1, 1, 1)
TUFT = (1, 3, 2)         # the fur tufts on the outside of the elbows and hips
TAIL = (4, 4, 3)
COLLAR = (0, 6, 3)
NECK = (6, 6, 3)         # the hidden neck filler, inside the skull at rest
SHOULDER_MUSCLE = (1, 5, 6)   # on the chest's side over the front leg (note 18)
HAUNCH_MUSCLE = (1, 5, 7)     # on the rump's side over the hind leg
FLANK_FUR = (0, 4, 6)         # between them, hanging from y 15
FLANK_FLARE = 20              # degrees its lower edge stands out from the side
COLLAR_TURN = 30         # degrees the collar's front edge turns in towards the head
CLAW_X = (1, 3, 5)       # the claws' offsets from the paw's inner side
FOREARM_FUR = (4, 4, 1)  # a fur bulge behind the front leg, below the body
RUFF = (8, 4, 0)
FRINGE = (0, 4, 4)
FRINGE_SHORT = (0, 3, 4)
CHEEK = (0, 4, 4)
CHEEK_FLARE = 25        # degrees the cheek fur's back edge stands out from the skull
FUR_LAY = 75            # degrees the fur on the shoulders lies back (40, then 55 before notes 10 and 16)
HUMP = None             # the hump box on the shoulders, e.g. (8, 2, 7); none (note 8: option B)


def build(form=None):
    mob = Model("mountain_bear")

    body = mob.add(Part("body", pivot=(0, 14, 0)))
    # The back is rounded in steps (notes 4 and 9): over the shoulders and over the rump each
    # layer is 2 narrower and 1-2 shorter than the one below, 14 -> 12 -> 10 wide, so the edges
    # step in at the sides, the front and the back. No hump box on top (note 8).
    chest = body.add(Box("chest", (14, 7, 12))).at((-7, 9, -11))
    shoulders = body.add(Box("shoulders", (12, 2, 11))).at((-6, 16, -10))
    withers = body.add(Box("withers", (10, 1, 9))).at((-5, 18, -9))
    rump = body.add(Box("rump", (14, 6, 11))).attach(chest, "back", align=["bottom"], inset=1)
    body.add(Box("haunch", (12, 1, 10))).attach(rump, "top", align=["front"])
    body.add(Box("croup", (10, 1, 8))).attach(rump, "top", align=["front"], offset={"back": 1, "top": 1})

    # The flanks (note 18): the shoulder muscle over each front leg and the haunch over each hind
    # leg stand 1 texel out from the body's side.
    for side, sign in (("right", 1), ("left", -1)):
        for name, size, (y, z) in (("shoulder_muscle", SHOULDER_MUSCLE, (10, -10)), ("haunch_muscle", HAUNCH_MUSCLE, (9, 3))):
            x = 7 if sign > 0 else -7 - size[0]
            body.add(Box(f"{name}_{side}", size)).at((x, y, z))

    flank = body.add(Part("flank_fur_right", rotation=(0, 0, FLANK_FLARE)))   # the shaggy mid-flank (note 18)
    flank_plane = flank.add(Box("flank_fur_right", FLANK_FUR)).at((7, 15 - FLANK_FUR[1], -FLANK_FUR[2] // 2))
    flank.pivot = flank_plane.point("top")
    body.add(mirror(flank))

    furs = [("shoulder_fur", withers, (10, 2, 0))]   # on the withers, lying flatter (note 10)
    if HUMP:
        hump = body.add(Box("hump", HUMP)).at((-HUMP[0] // 2, 19, -9))
        furs.insert(0, ("hump_fur", hump, (HUMP[0], 2, 0)))

    # A neck block buried inside the skull at rest: what shows when the head goes down to dig,
    # eat or look round from the rear (the animation stage's filler, docs/animating.md).
    body.add(Box("neck", NECK)).at((-NECK[0] // 2, 10, -10 - NECK[2]))
    head = body.add(Part("head", pivot=(0, 13, -10)))   # the neck, a little inside the chest
    skull = head.add(Box("skull", (8, 7, 6))).attach(chest, "front", align=["bottom"], inset=1, offset={"top": 1})
    head.add(Box("brow", (8, 2, 1))).attach(skull, "front", align=["top"])
    snout = head.add(Box("snout", (4, 3, 2))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    head.add(Box("nose", (2, 3, 1))).attach(snout, "front", align=["top"])
    head.add(Box("jaw", (4, 1, 1))).attach(snout, "bottom", align=["back"])   # the chin, set back (note 14)
    cheek = head.add(Part("cheek_right", rotation=(0, CHEEK_FLARE, 0)))
    cheek_plane = cheek.add(Box("cheek_right", CHEEK)).at((4, 10, -14))
    cheek.pivot = cheek_plane.point("front")
    head.add(mirror(cheek))
    ear = head.add(Part("ear_right"))   # round: 3 wide, a 1 wide step on top (note 14)
    ear_box = ear.add(Box("ear_right", (3, 2, 1))).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.add(Box("ear_tip_right", (1, 1, 1))).attach(ear_box, "top")
    ear.pivot = (3, 17, -12)   # the ear's back edge on the skull (3 wide: its middle is off the grid)
    head.add(mirror(ear))

    # The neck collar (note 14): long fur in front of the shoulders, framing the head, its front
    # edge turned in towards the cheeks.
    collar = body.add(Part("collar_right", rotation=(0, COLLAR_TURN, 0)))
    collar_plane = collar.add(Box("collar_right", COLLAR)).at((7, 9, -11 - COLLAR[2]))
    collar.pivot = collar_plane.point("back")
    body.add(mirror(collar))

    # Front legs: a column standing on a long paw with three long claws, fur behind the forearm
    # and a tuft at the elbow (notes 11, 12, 14).
    leg = Part("front_leg_right")
    box = leg.add(Box("front_leg_right", LEG)).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                      offset={"back": 1})
    leg.pivot = box.point("top")
    paw = leg.add(Box("front_paw_right", FRONT_PAW)).attach(box, "bottom", align=["back"])
    claws(leg, paw, "claw", FRONT_CLAW)
    leg.add(Box("forearm_fur_right", FOREARM_FUR)).attach(box, "back", align=["top"], offset={"bottom": 1})
    leg.add(Box("elbow_tuft_right", TUFT)).attach(box, "right", align=["top", "back"], offset={"bottom": 1})
    body.add(leg)
    body.add(mirror(leg))

    # Hind legs: a thick thigh, a narrower shank, the long flat sole with short claws, a tuft at
    # the hip (note 14).
    leg = Part("hind_leg_right")
    thigh = leg.add(Box("hind_leg_right", THIGH)).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                        offset={"front": 1})
    leg.pivot = thigh.point("top")
    shank = leg.add(Box("hind_shank_right", SHANK)).attach(thigh, "bottom")
    paw = leg.add(Box("hind_paw_right", HIND_PAW)).attach(shank, "bottom", align=["back"])   # heel flush (note 19)
    claws(leg, paw, "hind_claw", HIND_CLAW)
    leg.add(Box("hip_tuft_right", TUFT)).attach(thigh, "right", align=["top", "back"], offset={"bottom": 1})
    body.add(leg)
    body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    fringe = Part("fringe_right")   # the long belly fur between the legs, ragged: two lengths (note 14)
    front_half = fringe.add(Box("fringe_right", FRINGE)).at((7, 9 - FRINGE[1], -4))
    fringe.add(Box("fringe_short_right", FRINGE_SHORT)).attach(front_half, "back", align=["top"])
    fringe.pivot = (7, 9, -4)
    body.add(fringe)
    body.add(mirror(fringe))

    for name, under, size in furs:
        fur = body.add(Part(name, rotation=(FUR_LAY, 0, 0)))
        plane = fur.add(Box(name, size)).attach(under, "top", align=["back"])
        fur.pivot = plane.point("bottom")

    ruff = body.add(Part("ruff", rotation=(15, 0, 0)))
    ruff_plane = ruff.add(Box("ruff", RUFF)).attach(chest, "bottom", align=["front"])
    ruff.pivot = ruff_plane.point("top")

    for animate in (walk, breathe, sway, gestures, run, dig, rear, attack, eat_ground, sleep):
        animate(mob)

    # The old form has the main body; age shows in its texture: a grey muzzle, scars, a
    # patchier coat. Every model gets the main coat and the pale one (the card's [coats]).
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in (None, "pale"):
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, old=form == "old"))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, old=form == "old"))
    return mob


def claws(leg, paw, name, size):
    """Three claws a texel apart in front of `paw`, the outer one flush with its outer side."""
    for i, x in enumerate(CLAW_X):
        leg.add(Box(f"{name}_{i + 1}_right", size)).attach(paw, "front", align=["bottom", "left"], offset={"right": x})


# ---- Animations (behaviour.md). +x rotation tips a part's top backwards: the front of the body
# or head goes up, a hanging leg's lower end swings forward.

HIND = ("hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
HIND_HIPS = (0, 10, 6)          # the hind legs' pivots: the bear rears and leans about them
PLANES = {"ruff": 0.12, "shoulder_fur": 0.1, "collar_right": 0.1, "collar_left": 0.12,
          "flank_fur_right": 0.15, "flank_fur_left": 0.17, "fringe_right": 0.18, "fringe_left": 0.2}
EARS = {"ear_right": 0.08, "ear_left": 0.1, "cheek_right": 0.1, "cheek_left": 0.12, "tail": 0.15}
LATE = PLANES | EARS
CLOSE = {"rotation": 0.1, "position": 0.01}   # fitted this closely, a loop section's two ends meet


def _hip_kept(angle, pivot=(14, 0), hip=(10, 6)):
    """Body position (y, z) that keeps the hind hips in place when the body turns `angle`
    about its own pivot (for blends between poses turned about different points)."""
    a = math.radians(angle)
    y, z = hip[0] - pivot[0], hip[1] - pivot[1]
    return y - (y * math.cos(a) - z * math.sin(a)), z - (z * math.cos(a) + y * math.sin(a))


# Poses (offsets from rest).
SNIFF = Pose(head=rot(12), ear_right=rot(-8), ear_left=rot(-8))            # nose up, scenting
CROUCH = Pose(head=rot(-8), ear_right=rot(-15), ear_left=rot(-15))         # head low, gathering
REAR_ANGLE = 55
REARED = Pose(
    body=rot(REAR_ANGLE, about=HIND_HIPS),
    head=rot(-REAR_ANGLE + 14),                                             # face level, nose a little up
    hind_leg_right=rot(-REAR_ANGLE), hind_leg_left=rot(-REAR_ANGLE),        # thighs stay upright
    front_leg_right=rot(-REAR_ANGLE + 25, 0, 4), front_leg_left=rot(-REAR_ANGLE + 30, 0, -4),   # forelegs hang
    tail=rot(-20), ruff=rot(-REAR_ANGLE + 5), collar_right=rot(-10), collar_left=rot(-10),
)
HALF_ANGLE = 30
LUNGE = 3
HALF_REARED = Pose(
    body=rot(HALF_ANGLE, about=HIND_HIPS),
    head=rot(-HALF_ANGLE + 10, -6),
    hind_leg_right=rot(-HALF_ANGLE), hind_leg_left=rot(-HALF_ANGLE),
    front_leg_right=rot(-HALF_ANGLE + 70, 0, 30), front_leg_left=rot(-HALF_ANGLE + 40, 0, -10),
    ear_right=rot(-20), ear_left=rot(-20), ruff=rot(-HALF_ANGLE + 20),
)
SWIPE = Pose(
    body=pos(0, 0, -LUNGE),
    head=rot(-6, 12),
    hind_leg_right=rot(-12) + pos(0, 0.45, LUNGE / 2), hind_leg_left=rot(-12) + pos(0, 0.45, LUNGE / 2),
    front_leg_right=rot(-6, 0, -8) + pos(0, 0.6, 0), front_leg_left=rot(8) + pos(0, 0.35, 0),
    ear_right=rot(-20), ear_left=rot(-20),
)
DIG_LEAN = Pose(body=rot(-7, about=HIND_HIPS), head=rot(-14), ear_right=rot(-6), ear_left=rot(-6),
                front_leg_right=rot(7), front_leg_left=rot(7))              # front low, legs kept upright
EAT = Pose(body=rot(-6, about=HIND_HIPS), head=rot(-34) + pos(0, -0.5, 0), front_leg_right=rot(6),
           front_leg_left=rot(6))
LIE_DOWN = 4                      # texels the body sinks lying on the belly: hind paws then touch the ground
LYING = Pose(                     # as before note 21 (reverted in note 23)
    body=pos(0, -LIE_DOWN, 0),
    head=rot(-4) + pos(0, 0, -1),                                          # low, chin forward between the paws
    front_leg_right=rot(86, -30, 0) + pos(0, -1.5, 0), front_leg_left=rot(86, 30, 0) + pos(0, -1.5, 0),   # forelegs flat, apart
    hind_leg_right=rot(-90, 6, 0), hind_leg_left=rot(-90, -6, 0),           # hind legs stretched back
    fringe_right=rot(0, 0, 12), fringe_left=rot(0, 0, -12),                 # belly fur down to the ground
    ruff=rot(70), collar_right=rot(0, -45, 0), collar_left=rot(0, 45, 0),
    tail=rot(-15), ear_right=rot(-10), ear_left=rot(-10),
)
LYING_DOWN = REST.blend(LYING, 0.5) | Pose(head=rot(-4))                  # halfway down
AWAKE = LYING | Pose(head=rot(8) + pos(0, 0, -1))                          # still lying, the head up
# On the way up: the forelegs straight, the front up, the hind legs still folded.
FRONT_UP = Pose(body=rot(14, about=(0, 4, 6)) + pos(0, -LIE_DOWN + 1, 0), head=rot(-10),
                front_leg_right=rot(-14), front_leg_left=rot(-14),
                hind_leg_right=rot(-100), hind_leg_left=rot(-100), ruff=rot(-10))   # hind legs still back, flat
STRETCH = Pose(
    body=rot(-9, about=HIND_HIPS),                                         # front down, rump up
    head=rot(14), front_leg_right=rot(32), front_leg_left=rot(32),         # paws reaching forward
    ear_right=rot(-20), ear_left=rot(-20), tail=rot(15),
)
POSES = {"sniff": SNIFF, "crouch": CROUCH, "reared": REARED, "half_reared": HALF_REARED, "swipe": SWIPE,
         "dig": DIG_LEAN, "eat": EAT, "lying": LYING, "lying_down": LYING_DOWN, "awake": AWAKE,
         "front_up": FRONT_UP, "stretch": STRETCH}


def walk(mob):
    """Slow lateral-sequence walk (behaviour.md, Gait); the passive parts follow the bob."""
    anim = mob.animation("walk", 1.0, "loop")
    gait.walk(mob, anim, gait.WALK, swing=13, body=gait.body_motion(roll=1.5, pitch=1.0, heave=0.3, surge=0.3))
    curve(anim, "head", "rotation", x=wave(3, 0.5, -0.1), y=wave(5, 1.0, -0.05), z=wave(2, 1.0, 0.05))
    curve(anim, "tail", "rotation", x=wave(4, 0.5, -0.25), y=wave(6, 1.0, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=wave(6, 0.5, -0.3), z=wave(4, 1.0, -0.2))
    # Fur swings only across its own surface, after the roll and the dips.
    curve(anim, "ruff", "rotation", x=wave(5, 0.5, -0.3 - PLANES["ruff"]))
    curve(anim, "shoulder_fur", "rotation", x=wave(4, 0.5, -0.3 - PLANES["shoulder_fur"]))
    for plane in ("fringe_right", "fringe_left", "flank_fur_right", "flank_fur_left", "collar_right", "collar_left"):
        axis = "y" if plane.startswith("collar") else "z"
        curve(anim, plane, "rotation", **{axis: wave(6, 1.0, -0.15 - PLANES[plane])})


def breathe(mob):
    """Standing: the barrel widens and settles, one breath in 2.5 s, height a third of the width (the
    bear's numbers); the neck ruff and the belly and flank fur rock with it, a little late."""
    anim = mob.animation("breathe", 5.0, "loop")
    own_scale(anim, "body", x=1.01 + wave(0.01, 2.5), y=1.0033 + wave(0.0033, 2.5))
    curve(anim, "ruff", "rotation", x=wave(1.5, 2.5, -PLANES["ruff"] / 2))
    for plane in ("fringe_right", "fringe_left", "flank_fur_right", "flank_fur_left"):
        curve(anim, plane, "rotation", z=wave(1.5, 2.5, -PLANES[plane] / 2))


def sway(mob):
    """Standing at ease: the low head drifts a little to each side and nods."""
    anim = mob.animation("sway", 8.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 4.0, 0.1), y=wave(6, 8.0) + wave(1.5, 2.0, 0.3))


def gestures(mob):
    """The ear flick and the scenting of the old idle, as gestures the game plays at random. The ear
    stands on its back lower edge: +x tips its top back (the tip 0.95 texel towards the tail at 18
    degrees; the old idle's -18 tipped it forward), -z on the right ear out (the tip 0.53 texel
    out at 10 degrees). The sniff lifts the nose 6 degrees with two of the old idle's nods (3
    degrees, 0.4 s); at 8 the skull came 0.55 texel off the forelegs at the top."""
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))
    anim = mob.animation("sniff", 1.2, "once")
    lift = lambda s: 6 * np.sin(np.pi * np.clip(s / 1.2, 0, 1)) ** 2       # up 6 degrees and down again
    curve(anim, "head", "rotation", x=lambda s: lift(s) + between(wave(3, 0.4), 0.2, 1.0, fade=0.1)(s))


GALLOP = {"hind_left": (0.0, 0.35), "hind_right": (0.1, 0.35), "fore_left": (0.45, 0.35), "fore_right": (0.55, 0.35)}


def run(mob):
    """A gallop (transverse, the front feet landing close together): the body bunches and
    stretches; head level, fur streaming back."""
    anim = mob.animation("run", 0.6, "loop")
    gait.walk(mob, anim, GALLOP, swing=18, body=gait.body_motion(heave=0.3))
    curve(anim, "head", "rotation", x=wave(-4, 0.3, -0.05))
    curve(anim, "tail", "rotation", x=12 + wave(5, 0.3, -0.2))
    for ear in ("ear_right", "ear_left"):
        curve(anim, ear, "rotation", x=-18 + wave(4, 0.3, -0.15))
    curve(anim, "ruff", "rotation", x=60 + wave(6, 0.3, -0.25))   # streams forward-up, clear of the forelegs (note 20)
    curve(anim, "shoulder_fur", "rotation", x=wave(6, 0.3, -0.2))
    for plane in ("fringe_right", "fringe_left", "flank_fur_right", "flank_fur_left"):
        sign = 1 if plane.endswith("right") else -1
        curve(anim, plane, "rotation", z=lambda t, s=sign, p=plane: s * (10 + wave(8, 0.3, -0.25 - PLANES[p])(t)))


def dig(mob):
    """Front low, the front paws rake the turf in turn, back under the body, with a few quick nods
    of the head and a pull at the turf with the teeth (the loop section, four rakes)."""
    anim = mob.animation("dig", 4.4, "once")
    t = Timeline(anim, planted=HIND, tolerance=CLOSE)
    t.at(0, REST).at(0.5, DIG_LEAN, lag=LATE)
    t.hold(until=3.6, lag={})
    t.at(4.15, REST, lag=LATE)
    t.hold(until=4.4, lag={})
    raking = (0.6, 3.5)
    t.add("front_leg_right", "rotation", x=between(wave(26, 0.6), *raking))
    t.add("front_leg_left", "rotation", x=between(wave(26, 0.6, 0.5), *raking))
    t.add("body", "rotation", z=between(wave(1.5, 0.6, 0.1), *raking))
    t.add("head", "rotation", x=between(wave(3, 0.3), 0.95, 2.15) + between(wave(-6, 0.5), 2.35, 3.05),
          y=between(wave(4, 1.2), *raking))
    t.write()


def rear(mob):
    """Up on the hind legs to look and scent around (not a warning): rise, two bursts of short
    sniffs (the loop section holds one), drop back. The game turns the head to look."""
    anim = mob.animation("rear", 4.2, "once")
    t = Timeline(anim, planted=HIND, tolerance=CLOSE)
    t.at(0, REST).at(0.3, CROUCH)
    t.at(1.0, REARED, ease="in_out", lag=LATE)
    t.hold(until=3.3, lag={})
    t.at(3.8, REST, ease="in", lag=LATE)           # falls: speeds up into the ground
    t.add("head", "rotation", x=between(wave(2.5, 0.25), 1.3, 1.9) + between(wave(2.5, 0.25), 2.5, 3.1))
    t.write()


def attack(mob):
    """Lunge and swipe: gather, rise half onto the hind legs, come down hard and forward with the
    right paw swiping across, then back to the stance."""
    anim = mob.animation("attack", 1.4, "once")
    t = Timeline(anim, planted=HIND)
    quick = {p: lag / 2 for p, lag in LATE.items()}
    t.at(0, REST).at(0.2, CROUCH)
    t.at(0.5, HALF_REARED, lag=quick)
    t.at(0.68, SWIPE, ease="in", lag=quick)
    t.hold(until=0.85, lag={})
    t.at(1.25, REST, lag=quick)
    t.hold(until=1.4, lag={})
    t.write()


def eat_ground(mob):
    """Head down at what it dug up: tearing jerks, then chewing nods (the loop section, two nods)."""
    anim = mob.animation("eat_ground", 4.0, "once")
    t = Timeline(anim, planted=HIND + FRONT, tolerance=CLOSE)
    t.at(0, REST).at(0.6, EAT, lag=LATE)
    t.hold(until=3.2, lag={})
    t.at(3.75, REST, lag=LATE)
    t.hold(until=4.0, lag={})
    t.add("head", "rotation", x=between(wave(6, 0.45), 0.7, 1.6) + between(wave(3, 0.3), 1.8, 3.1),
          y=between(wave(-8, 0.45, 0.25), 0.7, 1.6))
    t.write()


# Sleep, one action (seconds): lying down to 2.6, asleep to 9.6 (the loop section 3.0 to 9.0, two
# breaths), waking and looking round to 12.2, getting up to 14.4 (the hurry stretch), the long
# stretch, the shake from 16.15.
ASLEEP = 9.6


def sleep(mob):
    """Lies down: front legs forward, the body sinks onto the belly, hind legs back, the head onto
    the paws. Asleep with slow breathing and an ear twitch. Then unhurried (note 22): the head
    comes up and looks round, the forelegs push the front up, the hind legs come under and the
    rump rises, a long stretch forward, and a shake that runs from the head back to the rump and
    dies away."""
    anim = mob.animation("sleep", 17.4, "once")
    t = Timeline(anim, ground=True, tolerance=CLOSE)   # the legs fold without passing through the ground
    t.at(0, REST).at(1.2, LYING_DOWN, lag=LATE)
    t.at(2.4, LYING, lag=LATE)
    t.hold(until=ASLEEP, lag={})
    t.at(ASLEEP + 1.0, AWAKE, lag={})
    t.hold(until=ASLEEP + 2.6, lag={})                  # looks round
    t.at(ASLEEP + 3.6, FRONT_UP, lag=LATE)
    t.at(ASLEEP + 4.6, REST, lag=LATE)
    t.at(ASLEEP + 5.4, STRETCH, lag=LATE)
    t.hold(until=ASLEEP + 6.0, lag={})
    t.at(ASLEEP + 6.5, REST, lag=LATE)
    t.hold(until=ASLEEP + 7.8, lag={})
    asleep = (2.6, ASLEEP - 0.1)
    t.add("body", "position", y=between(wave(0.15, 3, 0.25), *asleep))   # the loop's ends at the top of a breath
    t.add("head", "rotation", x=between(wave(1, 3, 0.15), *asleep),
          y=between(wave(12, 1.6), ASLEEP + 1.0, ASLEEP + 2.6))
    t.add("ear_left", "rotation", x=twitch(7.2, -12))
    shake_at = ASLEEP + 6.55
    decay = lambda s: np.clip(1 - (s - shake_at) / 1.1, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("body", 5, 0.06), ("ear_right", 18, 0.1), ("ear_left", 18, 0.1),
                                ("ruff", 10, 0.12), ("collar_right", 12, 0.12), ("collar_left", 12, 0.12),
                                ("flank_fur_right", 14, 0.16), ("flank_fur_left", 14, 0.16),
                                ("fringe_right", 14, 0.2), ("fringe_left", 14, 0.2), ("tail", 12, 0.22)):
        shake = wave(amount, 0.22, -delay / 0.22)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), shake_at, shake_at + 1.2, fade=0.1))
    t.write()
