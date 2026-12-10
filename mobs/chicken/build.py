"""The white hen, the main model; the rooster (form male) and the chick (form young) follow in the
variants step, from their own lines in BODIES.

Size: the card's 0.5 x 0.6 x 0.3 blocks. A Leghorn hen is about 40 cm long and 40 cm to the top of
the head; the model is 1.4 times that, as small birds here are (the capercaillie cock, 74-85 cm in
life, is 1.2 blocks with his fan and 12.4 texels high; the hen is 12 to her comb, with a smaller
body: 6 x 5 x 7 against his 6 x 6 x 5 plus a 4 x 3 x 4 breast).

Part list (texels, w x h x l):
  body              6 x 5 x 7, y 3..8: the round, deep body
    breast          4 x 3 x 1 on its front, y 4..7: the chest pushed forward
  head              4 x 4 x 3 on the body's front top, its bottom 1 texel into the body,
                    reaching 2 past the body's front: the head held up over the breast
    beak            2 x 1 x 2 on its front
    wattle          2 x 2 x 1 under the beak, against the face
    comb            2 x 1 x 3 on its top, from the front edge
  tail              4 x 4 x 2 on the rump's top, tipped 20 degrees back: the upright tuft
  wing_right/left   1 x 4 x 6 along the flanks, flush with the body's sides
  leg_right/left    the shank 1 x 3 x 1, 1 texel into the body, flush with its side
    foot_right/left 3 x 1 x 4 under it: three toes spread 2 texels forward, the hind toe 1
                    back (painted); the feet stand 2 texels apart
  13 boxes in 7 parts; the capercaillie, the closest bird, has 14.

Proportion sheet (against the body length 8, breast front to rump):
  head 3 long + beak 2 = 5, 0.63 of the body; head 4 wide against the body's 6 (0.67, as the
  capercaillie); the vanilla chicken's large head is kept as a block perched over the breast.
  height: legs 3 visible (0.25 of 12), back at 8, head top at 11, comb to 12; head top / back 1.4.
  wings 1 x 4 x 6 make the model 8 wide, as vanilla's chicken.

Signature features: the round body tipped up at the back by the upright tail, the small head held
high with the red comb and wattles, the thin yellow legs on wide, spread feet.

Face (front of the head, 4 wide x 4 high, top row first; C comb above, K beak, W wattle in front
of the face below the beak; the eyes sit on the side faces at y 9, 1 texel behind the front edge):
  .  C  C  .    y 11 (comb, on top)
  .  .  .  .    y 10
  .  .  .  .    y 9   eyes on the sides
  .  K  K  .    y 8   beak, 2 long
  .  W  W  .    y 7   wattle, below the beak to y 6
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Each form's boxes as (size, corner) and its pivots, texels. Only the hen is made now.
BODIES = {
    None: dict(body=((6, 5, 7), (-3, 3, -3)), breast=((4, 3, 1), (-2, 4, -4)),
               head_pivot=(0, 8, -3), head=((4, 4, 3), (-2, 7, -5)), beak=((2, 1, 2), (-1, 8, -7)),
               wattle=((2, 2, 1), (-1, 6, -6)), comb=((2, 1, 3), (-1, 11, -5)),
               tail_pivot=(0, 7, 4), tail=((4, 4, 2), (-2, 6, 3)), tail_tilt=20,
               wing_pivot=(3, 8, -2), wing=((1, 4, 6), (3, 4, -2)),
               leg_pivot=(2, 4, 0), leg=((1, 3, 1), (2, 1, -1)), foot=((3, 1, 4), (1, 0, -3))),
}


def box(name, shape):
    size, corner = shape
    return Box(name, size).at(corner)


def build(form=None):
    mob = Model("chicken")
    shape = BODIES[form]

    body = mob.add(Part("body", pivot=(0, 4, 0)))
    body.add(box("body", shape["body"]))
    body.add(box("breast", shape["breast"]))

    head = body.add(Part("head", pivot=shape["head_pivot"]))
    for name in ("head", "beak", "wattle", "comb"):
        head.add(box(name, shape[name]))

    tail = body.add(Part("tail", pivot=shape["tail_pivot"], rotation=(shape["tail_tilt"], 0, 0)))
    tail.add(box("tail", shape["tail"]))

    wing = Part("wing_right", pivot=shape["wing_pivot"])
    wing.add(box("wing_right", shape["wing"]))
    body.add(wing)
    body.add(mirror(wing))

    leg = Part("leg_right", pivot=shape["leg_pivot"])
    leg.add(box("leg_right", shape["leg"]))
    leg.add(box("foot_right", shape["foot"]))
    body.add(leg)
    body.add(mirror(leg))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
