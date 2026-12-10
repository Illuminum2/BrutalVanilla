"""Domestic sheep (Ovis aries): a rework of the vanilla sheep, the ewe as the main model.

Part list (texels, width x height x length; x = right, y = up, z = back):

  body              shorn torso 8 x 6 x 12, its pivot in the middle of the torso
    wool_body       the wool over it, 12 x 9 x 14: +2 on the sides, +2 on top, +1 below and in front
    neck            shorn neck 4 x 4 x 4, out of the torso's front, top
      wool_neck     6 x 6 x 5 around it: the woolly shoulders
      head          pivot at the neck's front top
        skull       6 x 5 x 4
        muzzle      4 x 3 x 3, flush with the skull's underside: the long narrow face
        wool_head   8 x 2 x 4, the woolly poll on top behind the eyes
        ear_right/left   3 x 1 x 2, held out sideways below the poll
    tail            2 x 5 x 1, a short (docked) tail hanging against the rump
    front_leg_right/left, hind_leg_right/left   2 x 8 x 2, thin bare legs
      wool_<leg>    4 x 4 x 4 sleeve on the leg's upper half, 2 texels apart

  The wool is a layer of its own: every wool box is in a group `wool_<part>` inside the part it
  covers, so it moves with that part, and the game hides the `wool_*` groups on a shorn sheep and
  tints them with the dye colour. Under the wool the shorn torso, neck and legs are whole.

Proportion sheet (ratios of the wool body's length, 14; vanilla sheep: head 6 x 6 x 8 on a body
16 long, wool 19.5 x 11.5 wide, legs 4 x 12 x 4; ours 2 x 8 x 2 bare, 4 x 4 x 4 with the wool sleeve):

  head length 7 / 14 = 0.50     (vanilla 8/16 = 0.50; ibex 8/14 = 0.57)
  head width 6 / wool width 12 = 0.50
  bare leg below the wool 4 / height of the back 16 = 0.25 (vanilla about 0.35: ours is shorter
    legged, as a real woolly ewe)
  back height 16 = 1.0 block, head top 19 = 1.19 blocks; length without tail 22 = 1.375 blocks

Size: a ewe is 1.2-1.5 m long (head and body) and about 0.7-0.8 m at the withers; the wool adds
about 0.1 m. The ibex (real 1.4 m, model 1.44) and the musk ox (real 2.2 m, model 2.19) are kept
near life, so the sheep is too: 22 texels long, the back at 16.

Closest mobs: alpine_ibex (25 cubes, legs 3 x 3, head/body length 0.57), musk_ox (18 cubes, legs
4 x 4, head/body 0.38). The sheep has 18 cubes, of which 7 are the wool layer over the others.

Face grid, the head from the front (one character a texel; x from the mob's right to its left):

        x:  3 2 1 0 -1 -2 -3
  y 19      W W W W W W W W      wool_head (8 wide, one texel past the skull on each side)
  y 18      W W W W W W W W
  y 17    e . . . . . . e        skull 6 wide; the eyes on the skull's sides, at y 16..17, 1 texel
  y 16      . . . . . .           behind the skull's front (z -11), as a sheep's are: lateral
  y 15      . M M M M .          ears out of the skull's sides at y 15..16, below the poll
  y 14      . M n n M .          muzzle 4 wide; nostrils on its top row's front corners
  y 13      . M m m M .          the mouth line along its bottom
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so a form (the ram, the lamb) can change them.
EWE = dict(
    leg=(2, 8, 2),          # bare leg
    torso=(8, 6, 12),       # shorn torso, on top of the legs
    wool=(2, 2, 1, 1, 1),   # wool beyond the torso: sides, top, bottom, front, back
    neck=(4, 4, 4),
    skull=(6, 5, 4),
    muzzle=(4, 3, 3),
    poll=(8, 2, 4),
    ear=(3, 1, 2),
    tail=(2, 5, 1),
    sleeve=4,               # height of the wool sleeve on a leg's upper part
    leg_in=1,               # the legs' inset from the torso's front and back
)


def build(form=None):
    m = EWE
    mob = Model("domestic_sheep")

    lw, lh, ld = m["leg"]
    tw, th, tl = m["torso"]
    side, top, bottom, front, back = m["wool"]

    # the shorn torso sits on the legs; z runs from the torso's front (-tl/2) to its back
    z0, z1 = -tl // 2, tl // 2
    body = mob.add(Part("body", pivot=(0, lh + th // 2, 0)))
    torso = body.add(Box("torso", m["torso"])).at((-tw // 2, lh, z0))

    wool_body = body.add(Part("wool_body", pivot=body.pivot))
    wool_body.add(Box("wool_body", (tw + 2 * side, th + top + bottom, tl + front + back))).at(
        (-tw // 2 - side, lh - bottom, z0 - front))

    # the neck comes out of the torso's front, at its top
    nw, nh, nd = m["neck"]
    neck_y = lh + th - 2
    # its pivot deep in the chest, so the muzzle reaches the ground when grazing (about 12 texels)
    neck = body.add(Part("neck", pivot=(0, neck_y, z0 + 2)))
    neck_box = neck.add(Box("neck", m["neck"])).at((-nw // 2, neck_y, z0 - nd + 1))
    wool_neck = neck.add(Part("wool_neck", pivot=neck.pivot))
    wool_neck.add(Box("wool_neck", (nw + 2, nh + 2, nd + 1))).at((-nw // 2 - 1, neck_y - 1, z0 - nd))

    # the head at the neck's front top
    sw, sh, sd = m["skull"]
    head_z = z0 - nd + 1
    head = neck.add(Part("head", pivot=(0, neck_y + nh - 1, head_z)))
    skull = head.add(Box("skull", m["skull"])).at((-sw // 2, neck_y + 1, head_z - sd))
    head.add(Box("muzzle", m["muzzle"])).attach(skull, "front", align=["bottom"])
    wool_head = head.add(Part("wool_head", pivot=head.pivot))
    pw, ph, pd = m["poll"]
    wool_head.add(Box("wool_head", m["poll"])).at((-pw // 2, neck_y + 1 + sh - 1, head_z - sd + 1))

    # ears out of the skull's sides, below the poll, held out sideways
    ew, eh, ed = m["ear"]
    ear = head.add(Part("ear_right"))
    ear.add(Box("ear_right", m["ear"])).at((sw // 2, neck_y + sh - 2, head_z - ed))
    ear.pivot = (sw // 2, neck_y + sh - 2, head_z - ed // 2)
    head.add(mirror(ear))

    # a short tail hanging against the rump, out of the wool's back
    aw, ah, ad = m["tail"]
    tail = body.add(Part("tail", pivot=(0, lh + th, z1 + back)))
    tail.add(Box("tail", m["tail"])).at((-aw // 2, lh + th - ah + 1, z1 + back))

    # legs: thin columns under the torso's corners, a wool sleeve on each upper part
    inset = m["leg_in"]
    for name, z in (("front", z0 + inset), ("hind", z1 - inset - ld)):
        part = Part(f"{name}_leg_right", pivot=(tw // 2 - lw // 2, lh, z + ld // 2))
        part.add(Box(f"{name}_leg_right", m["leg"])).at((tw // 2 - lw, 0, z))
        sleeve = part.add(Part(f"wool_{name}_leg_right", pivot=part.pivot))
        sleeve.add(Box(f"wool_{name}_leg_right", (lw + 2, m["sleeve"], ld + 2))).at(
            (tw // 2 - lw - 1, lh - m["sleeve"], z - 1))
        body.add(part)
        body.add(mirror(part))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
