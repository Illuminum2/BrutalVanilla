"""The sabre-toothed tiger (Smilodon fatalis; the main model, the sexes look alike): a heavy cat
built like a bear in front. A few clean boxes; the coat, the pale belly and muzzle, the paws and
the face are painted. Starts from the tiger's script (mob/tiger, PR #124).

Size: card 2.0 x 1.1 x 0.7 blocks (length with the tail x height to the ear tips x width) -> about
32 long, 17.6 high, 11 wide texels. The real animal: about 1.75 m from nose to rump, 1.0 m at the
shoulder; the tiger (1.7-2.2 m, 0.9-1.1 m) is 28 long with its back at 15. Here: nose to rump 28
texels = 1.75 blocks, the withers at 16 = 1.0 block, the hips at 14.

Part list (texels, w x h x l; the mob faces -z):
  body              chest 10x9x12 (y 7..16) and rump 8x6x9 (y 8..14) behind it (note 2: thinner, 12
                    and 10 before): the back drops 2 from the withers to the hips, the rump 2
                    narrower than the deep chest, the
                    belly rising 1 behind it (the hyena's chest-and-rump build)
    head            skull 8x6x6 (y 9..15), 1 into the chest's front, its top 1 below the withers
                    (carried low); muzzle 4x3x2 on its front, 1 above its bottom (the deep snout)
      jaw           2x2x3 under the muzzle's middle, the hinge at its top back edge: narrow in
                    front, so the sabres hang outside it and stay when it opens wide
      sabre_right/left  1x4x1 under the muzzle's outer columns, 1 behind its front: upper canines,
                    part of the head, reaching 2 below the chin
      ear_right/left  2x2x1 on the skull's top outer corners, 1 in front of the chest: small and round
    front_leg_right/left  heavy columns 4x8x6 (deep, as the polar bear's), flush with the chest's sides, 1 back from its front
    hind_leg_right/left   lighter columns 3x9x4, flush with the rump's sides and back
    tail            2x2x4 from the rump's top back edge, hanging 40 degrees down: the bob
  14 boxes in 10 groups (tiger 16 in 12, bear 16 in 12, lynx 13 in 9).

Proportion sheet (against the body length 21 = chest 12 + rump 9; the closest mobs: the tiger,
the bear, the lynx; vanilla polar bear and ocelot):
  head 6 + muzzle 2 = 8 long = 0.38 of the body (tiger 8/21, bear 9/24 = 0.38); 8 wide on the
  10-wide chest = 0.8 (tiger 8/10, bear 8/14 = 0.57)
  front legs 7 below the chest, 4x6, 4 = 0.4 of the chest's width (bear 6/14 = 0.43, tiger 4/10);
  hind legs 8 below the rump, 3x4, 3 = 0.38 of the rump's width; chest 9 deep of the 16 at the withers
  withers 16, hips 14, skull top 15, ear tips 17; tail 4 (life: about 0.25 m, a bob)

Signature features: the heavy forequarters (the deep chest on deep forelegs) with the back
sloping to the lower, narrower rump; the two sabres below the chin; the bobbed tail. Coat colour,
belly and face are painted.

Face (front of the head, 8 wide, top row first; E eye, P pupil, M muzzle front, N nose pad,
S sabre, J jaw; the skull is 8 wide, the muzzle 4 wide and 2 out in front):
    . . . . . . . .     y 14   brow
    . E P . . P E .     y 13   eyes 2 wide, 2 apart, over the muzzle's outer columns
    . . N N N N . .     y 12   the muzzle 4 wide, rows y 10..12; nose pad on top
    . . M M M M . .     y 11
    . . M M M M . .     y 10
    . . S J J S . .     y  9   the jaw 2 wide between the sabres, rows y 8..9
    . . S J J S . .     y  8
    . . S . . S . .     y  7   the sabre tips, 2 below the chin
    . . S . . S . .     y  6
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

TAIL_HANG = 40      # degrees; the bob at rest, hanging back and down

# The body (texels, w x h x l); a form changes these names.
ADULT = dict(body_pivot=(0, 11, 0), chest=(10, 9, 12), withers=16, rump=(8, 6, 9), hips=14, skull=(8, 6, 6),
             skull_drop=1, muzzle=(4, 3, 2), jaw=(2, 2, 3), sabre=(1, 4, 1), ear=(2, 2, 1), fore=(4, 8, 6),
             hind=(3, 9, 4), tail=(2, 2, 4))
BODY = {None: ADULT}


def build(form=None):
    """The main model (the adult); forms come in the variants step."""
    mob = Model("sabre_toothed_tiger")
    d = BODY[form]
    (cw, ch, cl), (rw, rh, rl) = d["chest"], d["rump"]

    body = mob.add(Part("body", pivot=d["body_pivot"]))
    chest = body.add(Box("chest", d["chest"])).at((-cw // 2, d["withers"] - ch, -cl))
    rump = body.add(Box("rump", d["rump"])).at((-rw // 2, d["hips"] - rh, 0))

    head = body.add(Part("head", pivot=(0, d["withers"] - 3, -cl)))   # the neck, at the chest's front face
    skull = head.add(Box("skull", d["skull"])).attach(chest, "front", align=["top"], inset=1,
                                                      offset={"bottom": d["skull_drop"]})
    muzzle = head.add(Box("muzzle", d["muzzle"])).attach(skull, "front", align=["bottom"], offset={"top": 1})
    jaw = head.add(Part("jaw"))
    chin = jaw.add(Box("jaw", d["jaw"])).attach(muzzle, "bottom", align=["front"])
    jaw.pivot = chin.point("top", "back")
    sabre = head.add(Part("sabre_right"))
    fang = sabre.add(Box("sabre_right", d["sabre"])).attach(muzzle, "bottom", align=["right", "front"], offset={"back": 1})
    sabre.pivot = fang.point("top", "right", "front")   # still: a part of its own only so the old form can shorten one
    head.add(mirror(sabre))
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", d["ear"])).attach(skull, "top", align=["right", "back"], offset={"front": 2})   # 1 clear of the chest
    ear.pivot = ear_box.point("bottom", "back")
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", d["fore"])).attach(chest, "bottom", align=["right", "front"], inset=1,
                                                               offset={"back": 1})
    front.pivot = column.point("top")
    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", d["hind"])).attach(rump, "bottom", align=["right", "back"], inset=1,
                                                             offset={"front": 1})
    hind.pivot = column.point("top", "right")   # the outer edge: the 3-wide column has no whole middle
    for leg in (front, hind):
        body.add(leg)
        body.add(mirror(leg))

    tail = body.add(Part("tail", rotation=(TAIL_HANG, 0, 0)))
    bob = tail.add(Box("tail", d["tail"])).attach(rump, "back", align=["top"], inset=1, offset={"bottom": 1})
    tail.pivot = bob.point("front")

    geo = dict(withers=d["withers"], half=cw // 2, belly=d["withers"] - ch, rump_belly=d["hips"] - rh,
               skull_front=skull.from_[2], skull_bottom=skull.from_[1], tail_pivot=(tail.pivot[1], tail.pivot[2]),
               tail_hang=TAIL_HANG)
    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, geo))
    mob.add_texture(f"{name}_blink", texture.paint(mob, geo, blink=True))
    return mob
