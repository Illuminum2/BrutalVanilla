"""The common frog (the main model).

Size: card 0.45 x 0.3 x 0.4 blocks (length x height x width) -> about 7 long, 5 high, 6 wide texels.
Built 8 long (nose to rump), 6 high (to the eye tops) and 8 wide (across the folded hind legs), so the
head and the folded hind legs read at vanilla scale; the real frog (6 to 9 cm) is far smaller, so
the size follows vanilla's frog and our small mobs: the marmot is 6 x 8 x 13 for a 0.3 x 0.3 x 0.6 card.

Part list (texels, w x h x l):
  body                  torso 4x3x5, the rounded back is painted
    head                skull 6x2x4 (3 showing, 1 inside the torso's front), broad and flat, a texel wider than the body on each side;
                        eye_right/left 2x1x2 on the skull's top, at its back corners (they bulge up)
      jaw               jaw 6x1x4 (3 showing), the lower jaw, hinged at the back of the head
        tongue          tongue 2x1x2, inside the jaw at rest; it leaves only through the open mouth
        throat          throat 4x1x3, under the jaw: the pulsing and the croak
    front_leg_right/left  1x3x2 each, thin arms under the chest, flush with the torso's sides
    hind_leg_right/left   the thigh, 2x2x4, against the torso's side (outside it), hip at the back
      hind_foot_right/left  shank and long foot, 2x1x6, folded flat on the ground under the thigh,
                            pivot at the heel (the back), so the leg stretches out for the leap;
                            outside the arms, its toes beside the chest as the real frog sits
    tail                no boxes in the adult: the tadpole's tail (the young form)
  13 boxes (the tongue hidden at rest).

Proportion sheet (against the body length 5):
  head 3 long = 0.6 of the body (fox 6/11 = 0.55, marmot 4/7 = 0.57): a big head, as vanilla's
  head 6 wide of the body's 4 = 1.5: wider than the body, the frog's broad flat head
  head 3 high (skull 2 + jaw 1) of the body's 3 = 1.0, the eyes a texel above that
  front legs 3 high, 2 showing below the chest: the chest held up; the rump sits low on the
  folded hind legs (thigh bottom 1, foot on the ground)
  hind leg stretched: thigh 4 + foot 6 = 10, twice the body: the long jumping leg
  width: head 6, across the hind legs 8 (a sitting frog is about as wide as it is long)
  next to the marmot (#22: 11 boxes, legs 2x2, head/body length 0.57): 13 boxes, arms 1 thick
  (a frog's thin arms), hind legs 2, the head much wider and flatter

Signature features: the broad flat head with the two bulging eyes on top; the long hind legs
folded at the sides; the pale throat under the wide mouth.

Face (front of the head, 6 wide x 4 high, top row first; E eye top, S skull, J jaw):
  E E . . E E   y 5    eyes 2 wide on the outer columns (x -3..-1 and 1..3), seen above the skull
  S S S S S S   y 4    the skull's front: the eyes' fronts painted on it (eye centres x -2 and +2)
  S S S S S S   y 3    nostrils painted on this row, x -1 and 0
  J J J J J J   y 2    the jaw: the mouth line is the seam at y 3, the full width
  (the throat, 4 wide at x -2..2, sits under the jaw at y 1, a texel back from its front)
"""

from brutalvanilla.build import Box, Model, Part, mirror

# Measures as names, so the tadpole form can change them.
BODY_W, BODY_H, BODY_L = 4, 3, 5
HEAD_W, HEAD_L = 6, 3
LIFT = 2          # the torso's bottom above the ground
THIGH = (2, 2, 4)
FOOT = (2, 1, 6)


def build(form=None):
    mob = Model("common_frog")

    body = mob.add(Part("body", pivot=(0, LIFT + 1, 1)))
    torso = body.add(Box("torso", (BODY_W, BODY_H, BODY_L))).at((-BODY_W // 2, LIFT, -1))

    head = body.add(Part("head", pivot=(0, LIFT + 2, -1)))   # the neck, at the torso's front
    # The skull and jaw reach a texel into the torso (z -1..0), so no gap opens at the neck when the head nods.
    skull = head.add(Box("skull", (HEAD_W, 2, HEAD_L + 1))).at((-HEAD_W // 2, LIFT + 1, -1 - HEAD_L))
    eye = head.add(Box("eye_right", (2, 1, 2))).attach(skull, "top", align=["right", "back"])
    head.add(Box("eye_left", (2, 1, 2))).attach(skull, "top", align=["left", "back"])

    jaw = head.add(Part("jaw", pivot=(0, LIFT + 1, -1)))       # hinged at the back of the mouth
    jaw_box = jaw.add(Box("jaw", (HEAD_W, 1, HEAD_L + 1))).attach(skull, "bottom")
    tongue = jaw.add(Part("tongue", pivot=(0, LIFT + 1, -1)))
    tongue.add(Box("tongue", (2, 1, 2))).at((-1, LIFT, -3))   # inside the jaw, its root at the back
    throat = jaw.add(Part("throat", pivot=(0, LIFT, -1)))
    throat.add(Box("throat", (4, 1, 3))).attach(jaw_box, "bottom", align=["back"], offset={"front": 1})

    front = Part("front_leg_right", pivot=(BODY_W // 2, LIFT + 1, 0))   # the shoulder, at the box's outer top edge
    front.add(Box("front_leg_right", (1, 3, 2))).at((BODY_W // 2 - 1, 0, -1))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right")
    thigh = hind.add(Box("hind_leg_right", THIGH)).at((BODY_W // 2, 1, 0))
    hind.pivot = (BODY_W // 2 + 1, LIFT, BODY_L - 2)           # the hip, at the rump's side
    foot = hind.add(Part("hind_foot_right"))
    foot_box = foot.add(Box("hind_foot_right", FOOT)).at((BODY_W // 2, 0, BODY_L - 1 - FOOT[2]))
    foot.pivot = foot_box.point("back", "top")                 # the heel, under the hip
    body.add(hind)
    body.add(mirror(hind))

    body.add(Part("tail", pivot=(0, LIFT + 1, BODY_L - 1)))    # empty in the adult

    return mob
