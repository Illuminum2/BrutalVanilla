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
  60 boxes (note 18: flank muscles and fur; note 3: grizzly face, shaggy shoulders, cheek fur; notes 4, 9: rounder back; note 8: no hump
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

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob


def claws(leg, paw, name, size):
    """Three claws a texel apart in front of `paw`, the outer one flush with its outer side."""
    for i, x in enumerate(CLAW_X):
        leg.add(Box(f"{name}_{i + 1}_right", size)).attach(paw, "front", align=["bottom", "left"], offset={"right": x})
