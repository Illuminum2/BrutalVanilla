"""The woolly mammoth: the main model, an adult cow, who leads the herd.

Starts from the African bush elephant's build (branch mob/african_bush_elephant): the same trunk
chain, pillar legs and pivots, so the two read as relatives and share their clips.

Size: 3.4 blocks (54 texels) at the hump, as the card, by the contributor's choice (note #3).
That is a large bull's height (cows stood 2.6-2.9 m, bulls 2.7-3.4 m, Wikipedia, Woolly mammoth);
at the elephant bull's scale (3.2 m = 52 texels) a cow would be 47. The bull form is the game's
scale on top.

Approach: blocky. The body is the elephant's chest and rump with the back as one box tipped down
from the hump to the hips, and the long hair under the belly as one hanging box (the skirt). The
legs are plain pillars, shorter than the elephant's; the head a skull with a dome box on top.
Boxes go where the mammoth reads from far: the domed head, the hump and sloping back, the tusks
curving out and in (three boxes each), the trunk (four segments); the ears are small.

Part list (texels, w x h x l):
  body                    chest 28x28x27, back 26x8x40 from the hump (54, 5 above the chest,
                          behind the neck's dip) tipped 15 deg down, rump 28x23x28 (hips 44)
    skirt                 30x8x44, the hair hanging under the belly to the knees
    head                  skull 20x21x18, dome 16x3x14 on top (HEAD)
      trunk_1..trunk_4    8x10x6, 6x10x5, 4x9x5, 4x7x5, hanging, the tip curled forward
      tusk_right/left     base 4x14x4 down, forward and out (TUSK)
        tusk_mid_*        3x14x3 turned forward
          tusk_tip_*      3x11x3 turned up and in
      ear_right/left      1x8x6, small, flat against the skull's side
    front_leg_right/left  pillars 12x25x12, the top 4 inside the body
    hind_leg_right/left   pillars 12x25x12
    tail                  2x9x2 and a tuft plane 0x5x3
  24 boxes (elephant 22, bison 23, white rhinoceros 25).

Proportion sheet (body 53 long, z -25..28):
  height 54 at the hump and at the dome, the neck's dip 49 between, 44 at the hips; chest 28
  deep (y 21..49)
  legs 21 showing under the body = 0.39 of the height (elephant 0.46: the mammoth was shorter
  in the leg); the skirt hangs to y 14
  head 18 long = 0.34 of the body (elephant 0.30), 20 wide = 0.71 of the body's 28
  trunk 33 from the lower face to 3 above the ground; the tusks reach 25 beyond the face
  legs 12 x 12 (elephant 10 x 10 on a body 26 wide)

Signature features: the domed head over the hump and sloping back, the curved tusks, the shag.

Face (the front of the skull, x -10..10, y 54 at the top of the dome). T trunk_1, K tusk roots:
  . . . . . . . . . . . . . . . .       y 51..53  the dome, 16 wide
  . . . . . . . . . . . . . . . . . . . .   y 38..50  the brow; the eyes are on the sides
  . . . . . . T T T T T T T T . . . . . .   y 33..37  the trunk's root (x -4..4)
  . . . . K K K K . . . . . . K K K K . .   y 30..33  the tusks' roots (x -9..-5, 5..9)
Side: the eye 2x2 on the skull's side at z -38..-37, y 43..44; the ear 4 texels behind it.
"""

from brutalvanilla.build import Box, Model, Part, mirror

import texture

# The body: (name, width, y bottom, y top, z front, z back), centred on x = 0.
BODY = (
    ("chest", 28, 21, 49, -25, 2),
    ("rump", 28, 21, 44, 0, 28),
)
BACK = {"pivot": (0, 54, -14), "size": (26, 8, 40), "slope": 15}   # the hump, tipped rear-down
SKIRT = (30, 14, 22, -22, 22)       # width, y bottom, y top, z front, z back

NECK = (0, 44, -25)                 # the head's pivot, at the chest's front
SKULL = (20, 30, 51, -41, -23)      # width, y bottom, y top, z front, z back
DOME = (16, 51, 54, -39, -25)

TRUNK_TOP = 36
TRUNK_Z = -41
TRUNK = ((8, 10, 6), (6, 10, 5), (4, 9, 5), (4, 7, 5))
TRUNK_CURL = (0, 0, 4, 14)

# A tusk: down from the root, then forward, then up and in. Measures as names, for the forms
# (male: much longer, crossing; old: worn, one broken; young: none).
TUSK = {
    "root": (7, 33, -39),           # x, y, z of the pivot
    "base": (4, 14, 4), "angle": 30, "splay": 18,
    "mid": (3, 14, 3), "mid_angle": 55,
    "tip": (3, 11, 3), "tip_angle": 60, "tip_in": -40,
}

EAR_PIVOT = (10, 48, -32)
EAR = (1, 8, 6)

LEG = (12, 25, 12)
LEG_X = 7
LEG_PIVOT_Y = 25
LEG_Z = {"front": -14, "hind": 15}

TAIL_PIVOT = (0, 40, 27)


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


def tusk(head, t):
    """The right tusk: a base hanging down and out, a middle turned forward, a tip up and in."""
    x, y, z = t["root"]
    part = head.add(Part("tusk_right", pivot=(x, y, z), rotation=(t["angle"], 0, t["splay"])))
    parent = part
    for seg, size, angle, roll in (("", t["base"], None, 0), ("mid", t["mid"], t["mid_angle"], 0),
                                   ("tip", t["tip"], t["tip_angle"], t["tip_in"])):
        w, h, l = size
        if seg:
            parent = parent.add(Part(f"tusk_{seg}_right", pivot=(x, y, z), rotation=(angle, 0, roll)))
        name = f"tusk_{seg}_right" if seg else "tusk_right"
        parent.add(Box(name, size)).at((x - w // 2, y - h, z - l // 2))
        y = y - h + 1
    return part


def build(form=None):
    mob = Model("woolly_mammoth")

    body = mob.add(Part("body", pivot=(0, 32, 0)))
    for name, w, y0, y1, z0, z1 in BODY:
        body.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    bx, by, bz = BACK["pivot"]
    w, h, l = BACK["size"]
    back = body.add(Part("back", pivot=BACK["pivot"], rotation=(BACK["slope"], 0, 0)))
    back.add(Box("back", BACK["size"])).at((-w // 2, by - h, bz))

    w, y0, y1, z0, z1 = SKIRT
    skirt = body.add(Part("skirt", pivot=(0, y1, 0)))
    skirt.add(Box("skirt", (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))

    head = body.add(Part("head", pivot=NECK))
    for name, (w, y0, y1, z0, z1) in (("skull", SKULL), ("dome", DOME)):
        head.add(Box(name, (w, y1 - y0, z1 - z0))).at((-w // 2, y0, z0))
    trunk(head)
    head.add(mirror(tusk(head, TUSK)))
    ex, ey, ez = EAR_PIVOT
    ear = head.add(Part("ear_right", pivot=EAR_PIVOT))
    ear.add(Box("ear_right", EAR)).at((ex, ey - EAR[1], ez))
    head.add(mirror(ear))

    for end in ("front", "hind"):
        right = body.add(leg(end))
        body.add(mirror(right))

    x, y, z = TAIL_PIVOT
    tail = body.add(Part("tail", pivot=TAIL_PIVOT, rotation=(-6, 0, 0)))
    tail.add(Box("tail", (2, 9, 2))).at((x - 1, y - 9, z))
    tail.add(Box("tail_tuft", (0, 5, 3))).at((x, y - 9 - 4, z))

    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
