"""The golden eagle (the main model).

Size: card 0.9 x 0.8 x 0.5 blocks (length x height x width) -> about 14 long, 13 high, 8 wide texels.

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest
(as vanilla's parrot); the head turns back by the same angle so it sits level. Flying turns the
body back down to level.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     feathered leg ("trousers") 2x6x2, 1 into the body; foot 3x1x4 with the talons
  body               torso 6x6x9
    head             skull 4x5x4; beak 2x2x2; hook 2x3x1 in front of the beak, hanging 1 below it
    tail             a slab 4x1x7 from the torso's back, 1 of it inside, between the folded wing tips
    wing_right/left  inner wing 5 span x 7 chord x 1 thick (note 10: 6 -> 7), from the shoulder at the torso's top edge
      wing_tip_right/left  hand 5 x 6 x 1 from the wrist (note 10: 5 -> 6); three finger planes 1 wide, 3-4 long
  Wings are modelled spread (span along x, chord along z) and folded at rest by the part rotation
  FOLD: swept back along the body and rolled down to hang over the flank.
  15 boxes and 6 finger planes.

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3):
  head 4 wide on a 6-wide body, as the chicken; head 5 high
  torso 9 long: head length 4 + beak 3 = 0.78 of it (chicken 0.83); the beak is the eagle's mark
  legs: 7 from hip to ground of a 17 height (chicken 5 of 16); 1 longer than first built, so the folded wing tips clear the ground at the 45 degree perch (note 2)
  folded wing 13 long = torso 9 + tail 6 - 2 (shoulder 2 behind the chest): tips reach the tail's end
  spread span 2 x (1 + 13) + 6 = 34 texels = 2.1 blocks, 2.4 x the length (real eagle about 2.4)

Signature features: the heavy hooked beak, the upright perch, broad wings with finger feathers
(the spread wing), feathered legs, the golden nape (texture).

Face (front of the skull, 4 wide x 5 high, top row first; B brow, E eye at the front corners,
K beak, H hook; the eyes sit on the skull's sides at its front, seen at the corners from the front):
  . . . .   row 0
  B . . B   row 1   brow ridge over the eye (texture)
  E . . E   row 2   eye, columns 0 and 3
  . K K .   row 3   beak box 2x2x2, rows 3-4 (y 1-2 above the skull's bottom), centred
  . K K .   row 4
  . H H .   below   hook 2x3x1 in front of the beak, from its top to 1 below it
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 45            # degrees the body is tipped up about the hips at rest
TAIL = 35             # degrees the tail is raised against the body line, to clear the ground
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank


def build(variant=None):
    mob = Model("golden_eagle")

    # Legs at the root, as the goblin's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(2, 6, 0))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 1, -1))
    leg.add(Box("foot_right", (3, 1, 4))).at((1, 0, -3))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 6, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (6, 6, 9))).at((-3, 5, -6))

    head = body.add(Part("head", pivot=(0, 11, -5), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", (4, 5, 4))).at((-2, 10, -7))
    beak = head.add(Box("beak", (2, 2, 2))).attach(skull, "front", align=["bottom"], offset={"top": 1})
    # The hook: a 2x3x1 block in front of the beak, from its top to 1 below it, the beak's grey
    # (a plane was tried in notes 4 and 11; back to a block in note 12)
    head.add(Box("hook", (2, 3, 1))).attach(beak, "front", align=["top"])

    tail = body.add(Part("tail", pivot=(0, 6, 3), rotation=(-TAIL, 0, 0)))
    tail.add(Box("tail", (4, 1, 7))).at((-2, 5, 2))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick.
    wing = Part("wing_right", pivot=(4, 11, -4), rotation=FOLD)
    wing.add(Box("wing_right", (5, 1, 7))).at((4, 11, -4))
    tip = wing.add(Part("wing_tip_right", pivot=(9, 11, -4)))
    tip.add(Box("wing_tip_right", (5, 1, 6))).at((9, 11, -4))
    for n, (z, length) in enumerate(((-4, 3), (-2, 4), (0, 3))):
        tip.add(Box(f"finger_{n}_right", (length, 0, 1))).at((14, 12, z))
    body.add(wing)
    body.add(mirror(wing))

    name = mob.name if variant is None else f"{mob.name}_{variant}"
    mob.add_texture(name, texture.paint(mob, variant=variant))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, variant=variant))
    return mob
