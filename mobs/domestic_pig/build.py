"""The domestic pig (the main model: the sow, pink).

A rework of the vanilla pig: its low box barrel, short legs, square head and flat snout disc, with a
model of our own. Slimmer and shorter in the head than our wild boar, without its bristle ridge.

Size: card 1.3 x 0.9 x 0.6 blocks -> about 21 long, 14 high, 10 wide texels (without ears and
tail). Real: a farm sow about 1.2 to 1.5 m head and body, 0.8 to 0.9 m at the shoulder; the wild
boar mob is 1.55 x 0.94 blocks.

Part list (texels, w x h x l):
  body              torso 10x9x14, one even barrel as vanilla's (the saddle sits on its flat top)
    head            skull 8x7x5, snout 4x3x2 (the flat disc, low on the face)
      ear_right/left  planes 2x3 upright at the back of the skull, tipped forward (Large White)
    front_leg_right/left  3x6x4 each, one texel in from the torso's sides
    hind_leg_right/left   3x6x4 each, the same
    tail            plane 2x3 on the rump's back, tilted out; the curl is painted
  10 boxes (the wild boar has 14).

Proportion sheet (against the body length 14):
  head 7 long out of the torso (skull 5 + snout 2) = 0.5, as vanilla's pig 8/16; boar 0.47
  head 7 high against the torso's 9 = 0.78; 8 wide against 10 = 0.8 (boar: 0.88, 0.8)
  leg 6 high = 0.43 of the body length (vanilla pig 6/16 = 0.38, boar 6/17 = 0.35)
  torso y 5..14, level from shoulder to rump; skull y 6..13, a texel under the back
  legs 3 wide (boar: front 3, hind 2): a heavier, even-legged farm animal

Signature features: the long even barrel on short legs, the flat snout disc, the upright ears
tipped forward over the eyes, the curled tail.

Face (front of the skull, 8 wide x 7 high, rows y 6..12, top row first; E eye, S snout):
  . . . . . . . .   y 12
  . E . . . . E .   y 11    eyes at x -3 and +2 (columns 1 and 6), one texel in from the sides
  . . . . . . . .   y 10    the brow between eyes and snout
  . . S S S S . .   y 9     snout disc 4 wide (x -2..2), rows y 7..9, 2 long, 1 above the skull's bottom
  . . S S S S . .   y 8
  . . S S S S . .   y 7
  . . . . . . . .   y 6     the jowl under the snout
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so the forms (male, young) can change them.
TORSO = (10, 9, 14)
SKULL = (8, 7, 5)
SNOUT = (4, 3, 2)
LEG = (3, 6, 4)
EAR = (2, 3, 0)
EAR_TIP = -20      # ears tipped forward (-x tips the top forwards)
EAR_OUT = 10       # and a little out to the side
TAIL = (2, 3, 0)


def build(form=None):
    mob = Model("domestic_pig")

    body = mob.add(Part("body", pivot=(0, 10, 0)))
    torso = body.add(Box("torso", TORSO)).at((-TORSO[0] // 2, LEG[1] - 1, -7))   # the legs reach a texel into it

    # The head hangs from the neck, low inside the torso's front, so it can dip to root.
    head = body.add(Part("head", pivot=(0, 9, -6)))
    skull = head.add(Box("skull", SKULL)).attach(torso, "front", align=["bottom"], offset={"top": 1})
    snout = head.add(Box("snout", SNOUT)).attach(skull, "front", align=["bottom"], offset={"top": 1})

    ear = head.add(Part("ear_right", rotation=(EAR_TIP, 0, EAR_OUT)))
    plane = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "back"], offset={"front": 1})
    ear.pivot = plane.point("bottom")
    head.add(mirror(ear))

    for name, end in (("front_leg", "front"), ("hind_leg", "back")):
        leg = Part(f"{name}_right")
        box = leg.add(Box(f"{name}_right", LEG)).attach(torso, "bottom", align=["right", end],
                                                         inset=1, offset={"left": 1, end == "front" and "back" or "front": 1})
        # The 3-wide leg has no whole-texel middle: its pivot sits half a texel towards the
        # mob's middle, the same on both sides through the mirror.
        top = box.point("top", "left")
        leg.pivot = (top[0] + LEG[0] // 2, top[1], top[2])
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(-30, 0, 0)))   # stands out from the rump; the curl is painted
    tail_plane = tail.add(Box("tail", TAIL)).attach(torso, "back", align=["top"], offset={"bottom": 1})
    tail.pivot = tail_plane.point("top")

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
