"""The dire wolf (the main model): a heavier grey wolf, a few clean boxes with the detail painted.

Size (note 2): card 1.65 x 1.2 x 0.65 blocks (length without the tail x height to the ear tips x width)
-> about 26 long, 20 high, 10 wide texels (note 5: the head 1 higher, 1.25 blocks to the ear tips). A real dire wolf stands about 0.8 m at the shoulder and is
about 1.5 m nose to rump; the lynx (real shoulder 0.6-0.75 m) has its back at 13, so the dire wolf's
shoulders are at 15 (0.94 m) and its rump at 14.

Part list (texels, w x h x l):
  body              chest 10x9x9, y 6..15: the deep chest with the neck ruff, 1 above the back (the hackles)
                    rump 8x7x8, y 7..14, behind it: narrower and lower, the back level
    head            skull 8x6x6, y 11..17 (note 5), 1 into the chest; muzzle 6x2x4 in front, y 12..14, tipped 12 deg nose-down with the jaw (note 6) (broad, heavy)
      jaw           the lower jaw 4x1x4 under the muzzle, narrower than it, y 11..12, hinged at its top back edge
      ear_right/left  2x3x1 on the skull's top outer corners, upright
    front_leg_right/left  columns 4x7x4 under the chest, flush with its sides and front, 1 into it
    hind_leg_right/left   columns 3x8x3 under the rump, flush with its sides and back, 1 into it
    tail            4x4x9 (bushy), from the rump's top back edge, hanging 45 deg (the tip at y 5, near the hocks)
  12 boxes in 10 groups.

Proportion sheet (against the torso length 17; the closest mobs: the lynx (13 boxes, legs 3x3, head
0.58 of its body), the bear (16 boxes, legs 6x6, head 0.38) and vanilla's wolf (legs 2x2)):
  head 6 + muzzle 4 = 10 long, 9 of it in front of the chest = 0.59 of the torso (lynx 0.58)
  skull 8 wide on the 10-wide chest = 0.8 (lynx 0.75, vanilla wolf 6 on its 8-wide mane), muzzle 6 of
  the skull's 8 = 0.75 (lynx 4 of 6 = 0.67): broad and heavy
  legs 7 to 8 below the body, about half the shoulder height (a grey wolf's are a little longer);
  front 4x4 (heavy forequarters), hind 3x3: sturdier than the lynx's 3x3, far slimmer than the bear's
  back: shoulders 15, rump 14, head top 17, ear tips 20

Signature features: the broad head with the wide, deep muzzle; the ruffed deep chest standing above the
back; the heavy forelegs. The jaw is its own part for the bite, the snarl and the howl (behaviour.md).

Face (front of the skull, 8 wide x 6 high, top row first; B brow, E eye, F forehead, M muzzle front
(4 texels further forward), J jaw):
      . B B F F B B .     y 16   dark brows over the eyes
      . E . F F . E .     y 15   eyes 1 texel, on columns 1 and 6, 4 apart, set forward
      . . . F F . . .     y 14   the stop, where the muzzle meets the forehead
      . M M M M M M .     y 13   the muzzle, 6 wide, centred, rows y 12..13, 4 long; the nose pad on its top front
      . M M M M M M .     y 12
      . . J J J J . .     y 11   the jaw, 4 wide under the muzzle
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

CHEST = (10, 9, 9)
RUMP = (8, 7, 8)
SKULL = (8, 6, 6)
MUZZLE = (6, 2, 4)
JAW = (4, 1, 4)
EAR = (2, 3, 1)
FRONT_LEG = (4, 7, 4)
HIND_LEG = (3, 8, 3)
TAIL = (4, 4, 9)
MUZZLE_TIP = -12   # degrees nose-down at rest (note 6), as the badger's
TAIL_HANG = 45   # degrees down from level; steeper, its underside would cut into the hind legs


def _hip(box):
    """The top middle of a leg box; an odd width or depth puts it half a texel towards the mob's
    middle (and the front), the same on both sides through the mirror."""
    return (box.from_[0] + box.size[0] // 2 if box.size[0] % 2 == 0 else box.from_[0] + 1,
            box.to[1], box.from_[2] + box.size[2] // 2)


def build(form=None):
    mob = Model("dire_wolf")

    body = mob.add(Part("body", pivot=(0, 11, 0)))
    chest = body.add(Box("chest", CHEST)).at((-5, 6, -9))
    rump = body.add(Box("rump", RUMP)).at((-4, 7, 0))

    head = body.add(Part("head", pivot=(0, 14, -9)))   # the neck, at the chest's front face inside the skull
    skull = head.add(Box("head", SKULL)).attach(chest, "front", align=["top"], inset=1, offset={"top": 2})   # note 5: 1 higher
    # Muzzle and jaw tipped together nose-down from the muzzle's top back edge (note 6), as the
    # badger's: the bridge of the nose slopes down from the forehead instead of stepping.
    snout = head.add(Part("muzzle", rotation=(MUZZLE_TIP, 0, 0)))
    muzzle = snout.add(Box("muzzle", MUZZLE)).attach(skull, "front", align=["bottom"], offset={"top": 1})
    snout.pivot = muzzle.point("top", "back")
    jaw = snout.add(Part("jaw"))
    jaw_box = jaw.add(Box("jaw", JAW)).attach(muzzle, "bottom")
    jaw.pivot = jaw_box.point("top", "back")

    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", EAR)).attach(skull, "top", align=["right", "back"], offset={"front": 2})
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", FRONT_LEG)).attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", HIND_LEG)).attach(rump, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    brush = tail.add(Box("tail", TAIL)).attach(rump, "back", align=["top"])
    tail.pivot = brush.point("top", "front")

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
