"""The African bush elephant: the main model, an adult bull.

Size: card 5.5 x 3.3 x 2 blocks -> about 88 long, 53 high, 32 wide texels. A bull stands about
3.20 m at the shoulder (Wikipedia, African bush elephant: 90 % of bulls 3.04-3.36 m): 51-52
texels. The white rhinoceros (1.7 m real) is 27 texels high here, so the elephant at 52 is at
life size beside it, as the rhino is.

Approach: blocky, as the style guide asks. The body is three whole boxes (chest, lower rump,
hanging belly), the legs plain pillars, the head one large box; the skin folds, toenails, eye
and ear veins are painted. Boxes go where the animal reads from far: the trunk (a chain of four
segments, so it curls), the tusks (two boxes each, the tip turned forward), the huge ears.

Part list (texels, w x h x l):
  body                    chest 26x28x26, rump 26x25x28 (the saddle: 3 lower), belly 22x4x32
    head                  skull 18x20x16, its back 2 into the chest (HEAD)
      trunk_1             8x10x6 at the lower face, hanging
        trunk_2           6x10x4
          trunk_3         4x9x4
            trunk_4       4x5x4, the tip, curled a little forward at rest
      tusk_right/left     4x12x4 down and forward from beside the trunk's root (TUSK)
        tusk_tip_right/left   2x9x2, turned on to point forward and a little down
      ear_right/left      upper 1x14x18 and lower lobe 1x10x9, hanging back from the head's
                          back corner flat over the shoulder, the lobe at the front edge
    front_leg_right/left  a pillar 10x30x10, its top 6 inside the chest
    hind_leg_right/left   a pillar 10x30x10, its top 6 inside the rump
    tail                  2x16x2 and a tuft plane 0x5x3
  22 boxes (bison 23, white rhinoceros 25).

Proportion sheet (body 54 long, z -26..28):
  height 52 at the shoulder, 49 at the rump; body 28 deep at the chest (y 24..52), 32 with
  the belly; legs 24 showing under the chest = 0.46 of the shoulder height (a bull's legs are
  long: about half its height)
  head 16 long = 0.30 of the body (vanilla cow 0.33), 18 wide = 0.69 of the body's 26
  trunk 31 from the lower face to a texel above the ground; tusks reach 17 beyond the face
  ears 24 high x 18 long (real: up to 2 x 1.5 m), the widest part of the mob at about 34
  legs 10 x 10 (white rhinoceros 7 x 8 on a body 18 wide: the same share of the width)

Signature features: the trunk, the huge ears, the tusks; then the pillar legs and the size.

Face (the front of the skull, x -9..9 left to right on the page as seen from the front,
y 50 at the top). T trunk_1 (1 texel proud of the face), K tusk roots below the skull:
  . . . . . . . . . . . . . . . . . .   y 46..49  the domed forehead
  . . . . . . . . . . . . . . . . . .   y 36..45  the brow; the eyes are on the sides
  . . . . . . . . . . . . . . . . . .   y 32..35
  . . . . . T T T T T T T T . . . . .   y 30..31  the trunk's root (x -4..4)
          K K K K T T T T T T T T K K K K       y 26..29  below the skull: tusks (x -9..-5, 5..9)
Side: the eye 2x2 on the skull's side at z -38..-36, y 40..41, a texel above the trunk's
root line seen from the side; the ear's front edge 11 texels behind it.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 26, 24, 52, -26, 0),
    ("rump", 26, 24, 49, 0, 28),        # 3 lower than the shoulder: the saddle back
    ("belly", 22, 20, 24, -14, 18),     # the barrel hanging between the legs
)

NECK = (0, 42, -26)                     # the head's pivot, at the chest's front
SKULL = (18, 30, 50, -40, -24)          # width, y bottom, y top, z front, z back

# The trunk, top to tip: (width, height, depth), each hanging from the one above, centred on
# x = 0 and z = TRUNK_Z; each overlaps the one above by a texel. TRUNK_CURL: rest rotations.
TRUNK_TOP = 32
TRUNK_Z = -39
TRUNK = ((8, 10, 6), (6, 10, 4), (4, 9, 4), (4, 5, 4))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: its root at the side of the trunk's root, a base box hanging down and turned forward,
# and a thinner tip turned on further. Measures as names, for the forms (female: thinner and
# shorter; old: longer and heavier).
TUSK = {
    "root": (7, 30, -38),     # x, y, z of the pivot
    "base": (4, 12, 4),       # w x h x l
    "tip": (2, 9, 2),
    "angle": 25,              # the base's turn forward from hanging straight down
    "tip_angle": 45,          # the tip's further turn: 70 in all, forward and a little down
    "splay": 6,               # outward
}

# An ear: pivot at the head's back corner; boxes hang back from it over the shoulder.
EAR_PIVOT = (12, 51, -27)     # a texel inside the chest's side at the root
EAR_UPPER = (1, 14, 18)
EAR_LOBE = (1, 10, 9)
EAR_OUT = 8                   # the back edge turned out from the shoulder, degrees

LEG = (10, 30, 10)            # w x h x l, a plain pillar
LEG_X = 7                     # the legs' axis, 1 texel in from the body's side at its outer face
LEG_PIVOT_Y = 28
LEG_Z = {"front": -16, "hind": 16}

TAIL_PIVOT = (0, 45, 27)    # a texel into the rump


def leg(end):
    """The right leg: a pillar from the ground into the body, pivot at the shoulder or hip."""
    z = LEG_Z[end]
    w, h, l = LEG
    part = Part(f"{end}_leg_right", pivot=(LEG_X, LEG_PIVOT_Y, z))
    part.add(Box(f"{end}_leg_right", LEG)).at((LEG_X - w // 2, 0, z - l // 2))
    return part


def trunk(head):
    """The trunk: four segments, each a part hanging from the one above."""
    parent, top = head, TRUNK_TOP
    for i, ((w, h, d), curl) in enumerate(zip(TRUNK, TRUNK_CURL)):
        part = parent.add(Part(f"trunk_{i + 1}", pivot=(0, top, TRUNK_Z), rotation=(curl, 0, 0)))
        overlap = 0 if i == 0 else 1
        part.add(Box(f"trunk_{i + 1}", (w, h, d))).at((-w // 2, top - h + overlap, TRUNK_Z - d // 2))
        parent, top = part, top - h + overlap


def tusk(head, tusk_measures):
    """The right tusk: a base hanging down from the root, turned forward, and its tip."""
    x, y, z = tusk_measures["root"]
    bw, bh, bl = tusk_measures["base"]
    tw, th, tl = tusk_measures["tip"]
    part = head.add(Part("tusk_right", pivot=(x, y, z), rotation=(tusk_measures["angle"], 0, tusk_measures["splay"])))
    part.add(Box("tusk_right", (bw, bh, bl))).at((x - bw // 2, y - bh, z - bl // 2))
    end = y - bh
    tip = part.add(Part("tusk_tip_right", pivot=(x, end, z), rotation=(tusk_measures["tip_angle"], 0, 0)))
    tip.add(Box("tusk_tip_right", (tw, th, tl))).at((x - tw // 2, end - th + 1, z - tl // 2))
    return part


def ear(head):
    """The right ear: the broad upper part and the lobe below its front edge, hanging back."""
    x, y, z = EAR_PIVOT
    part = head.add(Part("ear_right", pivot=(x, y, z), rotation=(0, EAR_OUT, 0)))
    w, h, l = EAR_UPPER
    part.add(Box("ear_upper_right", EAR_UPPER)).at((x, y - h, z))
    lw, lh, ll = EAR_LOBE
    part.add(Box("ear_lobe_right", EAR_LOBE)).at((x, y - h - lh, z))
    return part


def build(form=None):
    mob = Model("african_bush_elephant")

    body = mob.add(Part("body", pivot=(0, 36, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK))
    w, y0, y1, z0, z1 = SKULL
    head.add(Box("skull", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head)
    head.add(mirror(tusk(head, TUSK)))
    head.add(mirror(ear(head)))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(-8, 0, 0)))
    x, y, z = TAIL_PIVOT
    tail.add(Box("tail", (2, 16, 2))).at((x - 1, y - 16, z))
    tail.add(Box("tail_tuft", (0, 5, 3))).at((x, y - 16 - 4, z))

    name = mob.name if form is None else f"{mob.name}_{form}"
    mob.add_texture(name, texture.paint(mob, form=form))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, form=form))
    return mob
