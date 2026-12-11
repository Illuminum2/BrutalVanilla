"""The parrot (the main model): a scarlet macaw, a rework of vanilla's parrot.

Size: card 0.5 x 0.6 x 0.3 blocks (length x height x width) -> about 8 long, 10 high, 5 wide texels
without the tail. The real macaw is about 0.38 m from bill to tail base and 0.35-0.40 m tall
perched, so the model is about 1.3 x life (a small animal may be up to 2 x); the tail is longer
than the body, as in life (0.45-0.55 m).

The body is built lying level, as in flight, and tipped up PERCH degrees about the hips at rest, as
the golden eagle; the head turns back by the same angle so it sits level. On the ground a macaw
holds its long tail a little above level, off the ground; TAIL does that against the tipped body.

Part list (texels, w x h x l, in the body's own level frame):
  leg_right/left     leg 1x3x2 (the zygodactyl toes painted on its foot end), 1 into the body
  body               torso 4x4x6
    head             skull 4x4x4; bill 2x2x2 in front of it, flush with the chin (the hook painted; note 2: 2x3x2 -> 2x2x2)
    tail             a slab 2x1x9 from the torso's back, 1 of it inside: longer than the body
    wing_right/left  one box each, 7 span x 1 x 4 chord, modelled spread from the shoulder at the
                     torso's top edge and folded along the flank by FOLD
  8 boxes (golden eagle 20, capercaillie 14; vanilla's parrot about 10).

Proportion sheet (against vanilla's chicken: head 4x6x3 on a body 6x8x6, legs 3x5x3, and our
golden eagle: skull 4x5x4 on a torso 6x5x9):
  head 4 wide on a 4-wide body: a parrot's head is as wide as its chest, larger than the eagle's
  torso 6 long: skull 4 + bill 2 = 1.0 of it (eagle 0.78): the big head is the mark
  legs: 2 showing of a 10 height (eagle 6 of 18): a macaw's legs are short
  folded wing 7 long: from the shoulder past the torso's end onto the tail's base (8 reached the ground)
  tail 8 showing = 1.33 x the torso (real: about 1.3 x bill to tail base)
  spread span 2 x 6 + 4 = 16 texels = 1.0 blocks (real 1.0-1.2 m; a little short of 1.3 x life)

Signature features: the big hooked bill on a large head, the long pointed tail, the upright perch;
the bare pale face and the red, yellow and blue wing are the texture's.

Face (front of the skull, 4 wide x 4 high, top row first; E eye at the front corners in the bare
face, F bare face, K bill, 2 wide, the skull's bottom 2 rows; the hook's tip painted at its bottom front):
  . . . .   row 0
  E F F E   row 1   eye on the side, at the front corner, in the bare pale face
  F K K F   row 2
  . K K .   row 3
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

PERCH = 45            # degrees the body is tipped up about the hips at rest
TAIL = -50            # degrees the tail is raised against the body line: held a little above level, off the ground, as a macaw on the ground
FOLD = (0, -90, 90)   # the right wing's rest rotation: spread -> folded along the flank


def build():
    mob = Model("parrot")

    # Legs at the root, as the eagle's: the body tips, the legs stand.
    leg = Part("leg_right", pivot=(1, 3, 0))
    leg.add(Box("leg_right", (1, 3, 2))).at((1, 0, -1))
    mob.add(leg)
    mob.add(mirror(leg))

    body = mob.add(Part("body", pivot=(0, 3, 1), rotation=(PERCH, 0, 0)))
    torso = body.add(Box("torso", (4, 4, 6))).at((-2, 2, -3))

    head = body.add(Part("head", pivot=(0, 6, -3), rotation=(-PERCH, 0, 0)))   # the neck, at the chest's top
    skull = head.add(Box("skull", (4, 4, 4))).at((-2, 5, -6))
    head.add(Box("bill", (2, 2, 2))).attach(skull, "front", align=["bottom"])   # 2x3x2 hanging 1 below until note 2

    tail = body.add(Part("tail", pivot=(0, 4, 3), rotation=(TAIL, 0, 0)))
    tail.add(Box("tail", (2, 1, 9))).at((-1, 3, 2))   # 1 into the torso

    # Spread geometry: span along +x from the shoulder, chord back along +z, 1 thick, its top level
    # with the torso's top; the shoulder pivot is on the torso's top edge, so the wing folds about it.
    wing = Part("wing_right", pivot=(2, 6, -2), rotation=FOLD)
    wing.add(Box("wing_right", (7, 1, 4))).at((1, 5, -2))   # 1 into the shoulder
    body.add(wing)
    body.add(mirror(wing))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
