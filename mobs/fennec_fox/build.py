"""The fennec fox (the main model).

Size: a real fennec is 24-41 cm head and body (about 35), 19-21 cm at the shoulder. A small animal may be up to
twice its real size (style guide, Size); the striped skunk (about 40 cm real) is 12 texels nose to rump, so the
fennec, a little shorter, gets 11 (0.69 blocks, about 2x) with the back at 7 (0.44 blocks, about 2.2x: a texel
more, so the legs show). The card's 0.6 x 0.35 x 0.25 is set to what measure gives.

Part list (texels, w x h x l; z grows backwards, the mob faces -z):
  body              chest 4x4x3 (y 3..7, z -3..0): the deep chest
                    loin 4x3x5 (y 4..7, z -1..4), a texel inside the chest: the belly tucked up a texel behind it
                    (note 2: a little more detail)
    head            skull 4x3x3 (y 5..8, z -5..-2), a texel inside the torso's front and a texel above its back:
                    the head carried a little above the back line (behaviour.md)
      muzzle        muzzle 2x2x2 below the skull's front (y 5..7, z -7..-5): short and pointed; its own group
                    tipped MUZZLE_TIP degrees nose down about the skull's front top, so the nose bridge slopes
                    (as the badger's; note 2)
      ear_right/left  3x4x1 boxes, a texel into the skull's top back edge (y 7..11), meeting in the middle, splayed out
                    EAR_SPLAY degrees at rest about their inner bottom edge: the signature
    front_leg_right/left  1x4x2 (y 0..4), flush with the chest's sides, 3 showing
    hind_leg_right/left   1x5x2 (y 0..5), flush with the loin's sides at its back, 4 showing
    tail            2x2x3 root, a texel inside the loin's top back, hanging TAIL_DROOP degrees
      tail_tip      2x3x4 brush, a texel inside the root, a texel deeper below it, drooping TIP_DROOP more
  12 boxes (skunk 14, badger 21, vanilla fox 10).

Proportion sheet (against the body length 7):
  head 4 showing in front (skull 2 + muzzle 2) = 0.57 of the body; vanilla fox 6/11 = 0.55, skunk 0.5
  head 4 wide = the body's 4 (vanilla fox 8/6): the face is as wide as the slim body; the ears make it read wider
  ears 4 high = 1.33 of the skull's 3: "ears as long as the head" (idea); tip to tip about 7 wide
  legs 3 (front) and 4 (hind) showing below the belly = 0.43 and 0.57 of the body (vanilla fox 6/11 = 0.55, skunk 0.25): lighter on its feet
    than the skunk; 1 wide so the left and right legs stand apart under a 4-wide body (the fennec's legs are thin)
  tail 6 long (3 + 4 less the overlap) = 0.86 of the body; the brush 2 x 3, thicker than the root: bushy

Signature features: the ears (spend the boxes there); the short pointed muzzle with the dark eye stripes
(texture); the bushy black-tipped tail (a thin root and a thicker brush, the tip painted).

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M muzzle in front of it):
  E . . E   y 7    eyes at x -2 and +1 (columns 0 and 3), beside the muzzle's top
  . M M .   y 6    muzzle 2 wide, centred, rows y 5..6, 2 long; the black nose on its front top
  . M M .   y 5
  The dark stripe runs from each eye's inner corner down the muzzle's side (texture).
"""
from brutalvanilla.build import Box, Model, Part, mirror

import texture

EAR = (3, 4, 1)        # w x h x d; a form (young) gives it shorter ears
POINTED_EARS = False   # note 4: the ear's top outer corner left out (option B): a 3x3 ear and a 2x1 tip above its inner side
EAR_SPLAY = 15         # degrees each ear leans out from upright at rest
MUZZLE = (2, 2, 2)     # a form (young) gives it a shorter muzzle
MUZZLE_TIP = 10        # degrees the muzzle tips nose down
TAIL_ROOT = (2, 2, 3)
TAIL_BRUSH = (2, 3, 4)
TAIL_DROOP = 30        # degrees below level: the tail hangs low behind (side.jpg)
TIP_DROOP = 10         # degrees the brush hangs further than the root


def build(form=None, pointed_ears=POINTED_EARS, pink_ears=texture.PINK_EARS):
    mob = Model("fennec_fox")
    body = mob.add(Part("body", pivot=(0, 5, 0)))
    body.add(Box("chest", (4, 4, 3))).at((-2, 3, -3))
    body.add(Box("loin", (4, 3, 5))).at((-2, 4, -1))

    head = body.add(Part("head", pivot=(0, 6, -3)))          # the neck, at the chest's front top
    skull = head.add(Box("skull", (4, 3, 3))).at((-2, 5, -5))
    muzzle = head.add(Part("muzzle", pivot=(0, 7, -5), rotation=(-MUZZLE_TIP, 0, 0)))
    muzzle.add(Box("muzzle", MUZZLE)).attach(skull, "front", align=["bottom"])
    ear = head.add(Part("ear_right", pivot=(0, 8, -3), rotation=(0, 0, -EAR_SPLAY)))
    w, h, d = EAR
    if pointed_ears:
        ear.add(Box("ear_right", (w, h - 1, d))).at((0, 7, -3))
        ear.add(Box("ear_tip_right", (w - 1, 1, d))).at((0, 7 + h - 1, -3))
    else:
        ear.add(Box("ear_right", EAR)).at((0, 7, -3))      # a texel into the skull: no gap under the splayed ear
    head.add(mirror(ear))

    front = body.add(Part("front_leg_right", pivot=(1, 4, -2)))
    front.add(Box("front_leg_right", (1, 4, 2))).at((1, 0, -3))
    body.add(mirror(front))
    hind = body.add(Part("hind_leg_right", pivot=(1, 5, 3)))
    hind.add(Box("hind_leg_right", (1, 5, 2))).at((1, 0, 2))
    body.add(mirror(hind))

    tail = body.add(Part("tail", pivot=(0, 6, 3), rotation=(TAIL_DROOP, 0, 0)))
    w, h, length = TAIL_ROOT
    tail.add(Box("tail", TAIL_ROOT)).at((-w // 2, 7 - h, 3))
    tip = tail.add(Part("tail_tip", pivot=(0, 6, 5), rotation=(TIP_DROOP, 0, 0)))
    w, h, length = TAIL_BRUSH
    tip.add(Box("tail_tip", TAIL_BRUSH)).at((-w // 2, 7 - h, 5))

    mob.add_texture(mob.name, texture.paint(mob, pink_ears=pink_ears))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True, pink_ears=pink_ears))
    return mob
