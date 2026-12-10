"""The common frog (the main model).

Size: card 0.45 x 0.3 x 0.4 blocks (length x height x width) -> about 7 long, 5 high, 6 wide texels.
Built 8 long (nose to rump), 6 high (to the eye tops) and 10 wide (across the folded hind legs), so the
head and the folded hind legs read at vanilla scale; the real frog (6 to 9 cm) is far smaller, so
the size follows vanilla's frog and our small mobs: the marmot is 6 x 8 x 13 for a 0.3 x 0.3 x 0.6 card.

Part list (texels, w x h x l):
  body                  torso 6x3x5 (note 3: 4 -> 6 wide), the rounded back is painted
    head                skull 6x2x4 (3 showing, 1 inside the torso's front), broad and flat, as wide as the body;
                        eye_right/left 2x1x2 on the skull's top, at its back corners (they bulge up)
      jaw               jaw 4x1x3, the lower jaw, a texel in from the skull's sides, hinged at the back of the head
        tongue          tongue 2x1x2, inside the jaw at rest; it leaves only through the open mouth
    front_leg_right/left  the arm 1x3x2, straight down at the chest's side, its top row in the torso
                          (x 2..3, z -2..0; notes 9, 10, 14, 15), rolled 8 degrees with the hand in
                          front_tilt_right/left, the undersides a little out (note 15)
      front_foot_right/left the hand 2x1x3, flat on the ground beside the head, fingers forward (z -3..0)
    hind_leg_right/left   the thigh, 2x2x4, a texel sunk in the torso's side (note 11), hip at the back,
                          turned 12 degrees out at the hip with the foot, knees to the sides, and rolled
                          15 degrees (in hind_tilt_right/left) so the undersides face a little out (note 12)
      hind_foot_right/left  shank and long foot, 2x1x5 (note 10: 6 -> 5, the toes end at the hands), folded flat on the ground under the thigh,
                            pivot at the heel (the back), so the leg stretches out for the leap;
                            outside the arms, its toes beside the chest as the real frog sits
    tail                no boxes in the adult: the tadpole's tail (the young form)
  14 boxes (the tongue hidden at rest).

Proportion sheet (against the body length 5):
  head 3 long = 0.6 of the body (fox 6/11 = 0.55, marmot 4/7 = 0.57): a big head, as vanilla's
  head 6 wide of the body's 6 = 1.0: as wide as the body, the frog's broad flat head
  head 3 high (skull 2 + jaw 1) of the body's 3 = 1.0, the eyes a texel above that
  front legs 3 high, 2 showing below the jaw: the head held up; the rump sits low on the
  folded hind legs (thigh bottom 1, foot on the ground)
  hind leg stretched: thigh 4 + foot 5 = 9, nearly twice the body: the long jumping leg
  width: head and body 6, across the hind legs 8, the hands 10 (a sitting frog is about as wide as it is long)
  next to the marmot (#22: 11 boxes, legs 2x2, head/body length 0.57): 14 boxes, arms 1 thick (note 8) with flat hands, hind legs 2,
  the head much wider and flatter

Signature features: the broad flat head with the two bulging eyes on top; the long hind legs
folded at the sides; the pale throat (the jaw's underside) under the wide mouth.

Face (front of the head, 6 wide x 4 high, top row first; E eye top, S skull, J jaw):
  E E . . E E   y 5    eyes 2 wide on the outer columns (x -3..-1 and 1..3), seen above the skull
  S S S S S S   y 4    the skull's front: the eyes' fronts painted on it (eye centres x -2 and +2)
  S S S S S S   y 3    nostrils painted on this row, x -1 and 0
  . J J J J .   y 2    the jaw, 4 wide (x -2..2): the mouth line is the seam at y 3
  (no throat box: note 4; the jaw's pale underside is the throat, and breathe and croak swell the jaw down)
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so the tadpole form can change them.
BODY_W, BODY_H, BODY_L = 6, 3, 5   # note 3: 4 -> 6 wide, as wide as the head
HEAD_W, HEAD_L = 6, 3
JAW_W = 4   # note 2: the head tapers down, skull 6, jaw 4
LIFT = 2          # the torso's bottom above the ground
THIGH = (2, 2, 4)
FOOT = (2, 1, 5)   # note 10: a texel shorter at the toes, so they end where the hands begin
ARM_ROLL = 8      # degrees the front legs roll, undersides a little outwards (note 15, round 3; hind legs 15)
HIND_SPLAY = 12   # degrees the folded hind legs turn out at the hip, knees to the sides (note 12: 20 -> 12)
HIND_ROLL = 15    # degrees the hind legs roll, the undersides facing a little outwards (note 12, round 2)


def build(form=None):
    mob = Model("common_frog")

    body = mob.add(Part("body", pivot=(0, LIFT + 1, 1)))
    torso = body.add(Box("torso", (BODY_W, BODY_H, BODY_L))).at((-BODY_W // 2, LIFT, -1))

    head = body.add(Part("head", pivot=(0, LIFT + 2, -1)))   # the neck, at the torso's front
    # The skull reaches a texel into the torso (z -1..0), so no gap opens at the neck when the head nods; the
    # jaw stops at the torso's front, as wide as the torso it would lie flush with its sides (and flicker).
    skull = head.add(Box("skull", (HEAD_W, 2, HEAD_L + 1))).at((-HEAD_W // 2, LIFT + 1, -1 - HEAD_L))
    eye = head.add(Box("eye_right", (2, 1, 2))).attach(skull, "top", align=["right", "back"])
    head.add(Box("eye_left", (2, 1, 2))).attach(skull, "top", align=["left", "back"])

    jaw = head.add(Part("jaw", pivot=(0, LIFT + 1, -1)))       # hinged at the back of the mouth
    jaw_box = jaw.add(Box("jaw", (JAW_W, 1, HEAD_L))).attach(skull, "bottom", align=["front"])   # note 2: a texel in on each side
    tongue = jaw.add(Part("tongue", pivot=(0, LIFT + 1, -1)))
    tongue.add(Box("tongue", (2, 1, 2))).at((-1, LIFT, -3))   # inside the jaw, its root at the back

    # Notes 9 to 15: the arm stands at the chest's side (its top texel row inside the torso) on the hand lying flat,
    # fingers forward. Like the hind legs, arm and hand roll ARM_ROLL degrees (less than the hind legs) about their
    # inner bottom edge, in a part of their own, so the undersides face a little out and nothing sinks into the
    # ground; the leg's own part turns at the shoulder for the animations.
    front = Part("front_leg_right", pivot=(BODY_W // 2 - 1, LIFT + 1, -1))                    # the shoulder
    tilt = front.add(Part("front_tilt_right", pivot=(BODY_W // 2 - 1, 0, -1), rotation=(0, 0, ARM_ROLL)))
    tilt.add(Box("front_leg_right", (1, 3, 2))).at((BODY_W // 2 - 1, 0, -2))   # note 15: a texel in (x 2..3)
    hand = tilt.add(Part("front_foot_right", pivot=(BODY_W // 2 - 1, 0, -1)))
    hand.add(Box("front_foot_right", (2, 1, 3))).at((BODY_W // 2 - 1, 0, -3))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", rotation=(0, -HIND_SPLAY, 0))   # note 12: the knee turned out, as a real frog sits
    # Note 9: a texel further back than first built, so the front legs show in front of the hind toes.
    hind.pivot = (BODY_W // 2, LIFT, BODY_L - 1)               # the hip, at the rump's side
    # Note 12, round 2: the leg rolls HIND_ROLL degrees so its underside faces a little outwards. The roll turns
    # about the leg's inner bottom edge, in a part of its own, so the foot's inner edge stays on the ground; the
    # hip (hind_leg) and the heel (hind_foot) keep their pivots for the animations.
    tilt = hind.add(Part("hind_tilt_right", pivot=(BODY_W // 2 - 1, 0, BODY_L - 1), rotation=(0, 0, HIND_ROLL)))
    thigh = tilt.add(Box("hind_leg_right", THIGH)).at((BODY_W // 2 - 1, 1, 1))   # note 11: a texel in, sunk in the torso
    foot = tilt.add(Part("hind_foot_right"))
    foot_box = foot.add(Box("hind_foot_right", FOOT)).at((BODY_W // 2 - 1, 0, BODY_L - FOOT[2]))
    foot.pivot = foot_box.point("back", "top")                 # the heel, under the hip
    body.add(hind)
    body.add(mirror(hind))

    body.add(Part("tail", pivot=(0, LIFT + 1, BODY_L - 1)))    # empty in the adult

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
