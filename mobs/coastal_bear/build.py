"""The coastal bear (Kodiak and the coastal brown bears), the main model.

Size: card 2.5 x 1.6 x 1.1 blocks -> about 40 long, 26 high, 18 wide texels.
Blocky, not 3D pixel art (style guide, the owner's PR #72): a few well-sized boxes, the
detail (claws, muzzle, the sleek fur) painted. Closest mobs: the forest bear (16 boxes,
legs 6x10x6, head/body length 0.38) and the mountain bear (61, not the measure).

Part list (texels, w x h x l):
  body              chest 18x14x15, rump 18x12x14 behind it (the back 2 lower over the hips),
                    belly 14x2x9 hanging below between the legs
    head            skull 10x9x7, snout 6x5x4
      ear_right/left  2x2x1 each, small and set wide at the back of the skull
    front_leg_right/left  6x12x8 each
    hind_leg_right/left   6x12x8 each
    tail            stub 4x3x2
  12 boxes. No ruff, fringe or hump box: the fur is short and smooth.

Proportion sheet (against the body length 29 = chest 15 + rump 14):
  head 11 long (skull + snout) = 0.38; forest bear 0.38, vanilla polar bear about 0.37
  leg 12 high = 0.41 of the body length; body depth 14 = 0.48
  shoulders 25 above the ground, hips 23: a modest shoulder, less than the forest bear's 4
  belly bottom 9, the other bears' 9: heavier, as its body is 2 deeper
  head top 21: carried below the back

Signature features: the size and bulk, the massive broad head with a short wide snout,
small ears set wide, the low heavy belly, thick straight legs.

Face (front of the skull, 10 wide x 9 high, top row first; S snout, E eye):
  . . . . . . . . . .   y 20
  . . . . . . . . . .   y 19
  . . E . . . . E . .   y 18   eyes at x -3 and +2 (columns 2 and 7), 4 apart
  . . . . . . . . . .   y 17
  . . S S S S S S . .   y 16   snout 6 wide, centred, rows y 12..16, 4 long
  . . S S S S S S . .   y 15
  . . S S S S S S . .   y 14
  . . S S S S S S . .   y 13
  . . S S S S S S . .   y 12
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

CHEST = (18, 14, 15)
RUMP = (18, 12, 14)
BELLY = (14, 2, 9)
SKULL = (10, 9, 7)
SNOUT = (6, 5, 4)
EAR = (2, 2, 1)
LEG = (6, 12, 8)
TAIL = (4, 3, 2)


def build(form=None):
    mob = Model("coastal_bear")

    body = mob.add(Part("body", pivot=(0, 17, 0)))
    chest = body.add(Box("chest", CHEST)).at((-9, 11, -15))
    rump = body.add(Box("rump", RUMP)).attach(chest, "back", align=["bottom"])
    body.add(Box("belly", BELLY)).at((-7, 9, -5))   # between the legs, 1 texel clear of each

    head = body.add(Part("head", pivot=(0, 17, -14)))   # the neck, a little inside the chest
    skull = head.add(Box("skull", SKULL)).attach(chest, "front", align=["bottom"], inset=1, offset={"top": 1})
    head.add(Box("snout", SNOUT)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    for name, hip, end in (("front_leg", chest, "front"), ("hind_leg", rump, "back")):
        leg = Part(f"{name}_right")
        inward = {"back": 1} if end == "front" else {"front": 1}   # one texel in from the body's end
        box = leg.add(Box(f"{name}_right", LEG)).attach(hip, "bottom", align=["right", end], inset=1, offset=inward)
        leg.pivot = box.point("top")
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail"))
    tail_box = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = tail_box.point("top", "front")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
