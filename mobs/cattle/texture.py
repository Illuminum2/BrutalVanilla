"""The cattle texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat, as the vanilla cow's character, drawn from scratch: brown with irregular white
patches on the flanks, a white belly, white socks and a white blaze down the face; a pink nose
and udder, pale horns with darker tips, dark hooves and eyes.

Ramps (existing ones): bear_fur (7 shades, 0 dark .. 6 light) for the brown coat, steps 1..5;
badger_white (5) for the white and the pale horns, steps 1..4; crocodile_tongue (4) for the pink
skin of muzzle and udder, steps 1..3; badger_dark (5) for hooves, horn tips, eyes and nostrils,
steps 0..2. 15 or 16 colours in a texture (check warns above 16). Tops lighter, bottoms and backs
darker, a little darker towards the belly and the hooves; over everything calm clumps of three
neighbouring shades. The neck is plain coat with no markings: grazing slides it out of the barrel.

The coats (the card's [coats]), each a texture in every model:
  dark      black all over (skunk_black, steps 1..5), the muzzle and udder dark too; no white
  spotted   white (badger_white) with broad black patches (skunk_black), the head black with a white
            blaze, white legs, belly and switch; the pink muzzle and udder
  highland  red-brown all over (red_deer_coat, steps 1..5), no white; its own parts, the forelock
            over the eyes and the long upswept horns (coat_highland_*), shown only with this coat

The heights the rules use (the belly, the legs' tops, the socks) are read from each model, so the
bull and the calf are painted the same way as the cow.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp


def clumps(p, size=2.3):
    """-1, 0 or 1 per texel: calm clumps of 2 to 6 texels with uneven edges, running on from box to box."""
    at = np.stack([p.x, p.y, p.z]) / size
    cell, best, tone = np.floor(at), np.full(len(p), np.inf), np.zeros(len(p))
    for step in np.ndindex(3, 3, 3):
        near = cell + np.array(step)[:, None] - 1
        place = near + np.stack([hash_noise(SEED + axis, *near) for axis in range(3)])
        distance = ((at - place) ** 2).sum(axis=0)
        closer = distance < best
        best = np.where(closer, distance, best)
        tone = np.where(closer, np.floor(hash_noise(SEED + 3, *near) * 3) - 1, tone)
    return tone


def clumped(rule, lo, hi, low=-1, size=2.3):
    """The rule on whole steps of the ramp, moved up or down a step in clumps (down at most `low`), kept to lo..hi."""
    def painted(p):
        base = rule(p)
        return np.where(np.isnan(base), np.nan, np.clip(np.round(base) + np.maximum(clumps(p, size), low), lo, hi))
    return painted


SEED = 7
COATS = (None, "dark", "spotted", "highland")
COAT = ramp("bear_fur")
WHITE = ramp("badger_white")
PINK = ramp("crocodile_tongue")
DARK = ramp("badger_dark")
BLACK = ramp("skunk_black")
RED = ramp("red_deer_coat")

LEGS = tuple(f"{end}_{part}_{side}" for end in ("front", "hind") for part in ("leg", "shin") for side in ("right", "left"))
HORN_PREFIX = ("horn_", "coat_highland_horn", "coat_highland_tip")
FRINGE = "coat_highland_fringe"
NECK = ("neck", "dewlap")
HOOF_TOP = 2      # the lowest 2 rows of each leg are hoof
SOCKS = 0.27      # white up to this share of the leg's length: below the part of a shin that turns up into the thigh
PATCH = 0.60      # noise above this is a white patch on the main coat
SPOTS = 0.48      # noise above this is a black patch on the spotted coat

# The model being painted: its belly (the barrel's underside), its legs' top and length, where they
# stand along the body, and the skull's width; paint() reads them.
G = dict(belly=10.0, leg=11.0, skull=8.0, legs_x=2.0, legs_z=((-10, -6), (6, 10)))


def is_horn(p):
    names = p.cube.astype(str)
    return np.any([np.char.startswith(names, prefix) for prefix in HORN_PREFIX], axis=0)


def shading(p):
    """Orientation and height, as a ramp offset around 0. No shade where boxes meet: the neck slides out of the barrel
    and the shins turn, and either would show it as a painted line."""
    s = (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.5
    height = np.where(np.isin(p.cube, NECK), G["belly"] + 7, p.y)      # the neck one tone
    s += np.clip((height - G["belly"] - 5) / 12, -0.4, 0.6)            # lighter up the back, darker to the belly
    return s - np.isin(p.cube, LEGS) * np.clip((G["leg"] - 1 - p.y) / (G["leg"] - 1), 0, 1) * 0.5


def coat(p):
    return np.clip(3.2 + shading(p), 1.6, 4.4)


def white(p):
    return np.clip(3.0 + shading(p) * 0.8, 1.6, np.where(p.nz > 0.5, 2.4, 3.6))


def black(p):
    return np.clip(2.8 + shading(p) * 0.8, 1.4, 4.4)


def blaze(p):
    """Down the middle of the face and over the forehead, a wobbly edge."""
    half = 2.2 * G["skull"] / 8
    return (p.cube == "skull") & (np.abs(p.x) < half + 1.2 * p.noise(1.5, seed=17)) & (
        (p.nz < -0.5) | ((p.ny > 0.5) & (p.fy > p.fh - 3)))   # clear of the neck


def belly(p):
    """The underside, a ragged edge up the sides."""
    return (p.cube == "barrel") & ((p.ny < -0.5) | (p.y < G["belly"] + 1 + 1.5 * p.noise(2.0, seed=11)))


def over_leg(p):
    """The barrel's side where a leg's top swings in it: in the leg's colour, or the two change places in a gait."""
    above = np.any([(p.z > lo - 1) & (p.z < hi + 1) for lo, hi in G["legs_z"]], axis=0)
    above = np.where(np.abs(p.nz) > 0.5, np.abs(p.x) > G["legs_x"], above)
    return (p.cube == "barrel") & (np.abs(p.ny) < 0.5) & (p.y < G["belly"] + 3) & above


def socks(p):
    return np.isin(p.cube, LEGS) & (p.y < G["leg"] * SOCKS)


def chest(p):
    """The barrel's front face, which the neck uncovers when it goes down: no markings."""
    return (p.cube == "barrel") & (p.nz < -0.5) & (p.y > G["belly"] + 3)


def is_white(p):
    """The main coat's white: patches on the flanks, the belly, the socks, the blaze, the switch."""
    patch = (p.cube == "barrel") & (p.noise(4.5, seed=7) > PATCH) & ~chest(p)
    return ((patch | belly(p)) & ~over_leg(p)) | socks(p) | blaze(p) | (p.cube == "switch")


def is_black(p):
    """The spotted coat's black: broad patches on the body, the chest and the neck, the head
    but its blaze, the ears, the tail but its switch."""
    patch = (p.cube == "barrel") & (chest(p) | (p.noise(5.0, seed=23) > SPOTS)) & ~belly(p)
    head = np.isin(p.cube, ("skull", "ear_right", "ear_left", FRINGE)) & ~blaze(p)
    return patch | head | np.isin(p.cube, NECK) | (p.cube == "tail")


def muzzle(p):
    """Lighter on top, darker under."""
    return np.clip(2.0 + (p.ny > 0.5) - (p.ny < -0.5) * 1.5 - (p.nz > 0.5), 1.3, 3.4)


def udder(p):
    return np.clip(2.2 - (p.ny < -0.5) * 1.2 - (np.abs(p.nx) > 0.5) * 0.5, 1.3, 3.4)


def horn(p):
    """Smooth and pale, on the white ramp; each tip's top texel is painted dark (horn_tip)."""
    return np.clip(3.0 + (p.ny > 0.5) * 0.6 - (p.ny < -0.5) * 1.0, 1.6, 3.6)


def horn_tip(p):
    """The top texel of each tip (the highest box of a horn): its top face and its sides' top row."""
    names = p.cube.astype(str)
    tip = (np.char.find(names, "tip") >= 0) & is_horn(p)
    return np.where(tip & ((p.ny > 0.5) | (p.fy == 0)), 2.0 - (np.abs(p.nx) > 0.5) * 0.6, np.nan)


def hoof(p):
    return np.where(p.y < HOOF_TOP, np.clip(2.2 - (np.abs(p.nx) > 0.5) * 0.6 - (p.nz > 0.5) * 0.6, 1.1, 2.9), np.nan)


def fringe(p):
    """The Highland forelock: darker at the roots, lighter towards the tips."""
    down = p.fy / np.maximum(p.fh - 1, 1)
    return np.clip(2.4 + down * 1.6, 1.6, 4.6)


# check warns that the skull's front has 8 colours: the coat, the white blaze and the dark eye
# meet there, as they do on the animal's face.
# Skull front, 8 wide x 7 high, from the model stage's face grid: the muzzle covers the middle
# six columns of the lowest four rows, so the eye sits in the corner column, rows 1 and 2.
# Shut, the lid is the coat a step darker than the brow and the cheek, the lashes darker below it.
EYE = """
    c3
    d0
    d1
"""
SHUT = """
    c3
    c2
    c1
"""
# Muzzle front, 6 x 4: nostrils at columns 1 and 4 (x -2 and +1), row 1; the mouth line below.
NOSE = """
    .. .. .. .. .. ..
    .. d1 .. .. d1 ..
    .. .. .. .. .. ..
    .. p0 p0 p0 p0 ..
"""
# The calf's muzzle front, 4 x 3: nostrils a row lower than its top, away from the eyes at the skull's corners.
# In the skin's dark step: black ones read as a second pair of eyes on so small a face.
NOSE_YOUNG = """
    .. .. .. ..
    p0 .. .. p0
    .. .. .. ..
"""


def eye_side(top, front, upper, lower):
    """The eye on each side face of the skull too, its front column at the eye's rows: the ramp steps
    of its upper and lower texel."""
    def rule(p):
        there = (np.abs(p.nx) > 0.5) & (p.z < front + 1)
        row = np.floor(p.y)
        return np.select([there & (row == top - 2), there & (row == top - 3)], [upper, lower], np.nan)
    return rule


def measure(sheet):
    """Read the heights the rules use from the model being painted."""
    t = sheet.texels
    legs = np.isin(t.cube, LEGS)
    G.update(belly=float(np.floor(t.y[t.cube == "barrel"].min())), leg=float(np.ceil(t.y[legs].max())),
             skull=float(np.ceil(t.x[t.cube == "skull"].max()) * 2),
             legs_x=float(np.abs(t.x[legs]).min() // 1),
             legs_z=tuple((float(np.floor(z.min())), float(np.ceil(z.max())))
                          for z in (t.z[t.cube == f"{end}_leg_right"] for end in ("front", "hind"))))


def paint(model, blink=False, form=None, coat_name=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    measure(sheet)
    have = set(sheet.texels.cube.tolist())
    horns = sorted(c for c in have if c.startswith(HORN_PREFIX))
    base, lid = COAT, COAT
    if coat_name == "dark":
        sheet.shade(BLACK, clumped(black, 1, 5))
        base = lid = BLACK
    elif coat_name == "spotted":
        sheet.shade(WHITE, clumped(white, 1, 4))
        sheet.shade(BLACK, clumped(lambda p: np.where(is_black(p), black(p), np.nan), 1, 5))
        lid = BLACK
    elif coat_name == "highland":
        sheet.shade(RED, clumped(coat, 1, 5))
        sheet.shade(RED, clumped(fringe, 1, 5), cubes=[c for c in have if c == FRINGE])
        base = lid = RED
    else:
        sheet.shade(COAT, clumped(coat, 1, 5))
        sheet.shade(COAT, clumped(coat, 1, 3), cubes=list(LEGS))
        sheet.shade(WHITE, clumped(lambda p: np.where(is_white(p), white(p), np.nan), 1, 4))
        sheet.shade(WHITE, clumped(lambda p: np.where(socks(p), white(p), np.nan), 2, 3), cubes=list(LEGS))
    # the muzzle's skin; on the black coat a slate a step lighter than the head, so the nose shows
    skin, light, most = (BLACK, 1.4, 5) if coat_name == "dark" else (PINK, 0.0, 3)
    sheet.shade(skin, clumped(lambda p: muzzle(p) + light, 1, most), cubes="muzzle")
    # The coat runs a texel onto the muzzle; the skin is only the nose before it.
    ring = lambda rule: clumped(lambda p: np.where(p.z > p.z.max() - 1, rule(p), np.nan), 1, 4)
    if coat_name in (None, "spotted"):
        sheet.shade(WHITE, ring(white), cubes="muzzle")
    elif coat_name == "highland":
        sheet.shade(RED, ring(coat), cubes="muzzle")
    if "udder" in have:
        sheet.shade(skin, clumped(udder, 1, 3), cubes="udder")
    if horns:
        sheet.shade(WHITE, clumped(horn, 1, 4), cubes=horns)
        # with the Highland horns the short horn goes on past its tip: only the long horn's end is dark
        tips = [c for c in horns if c.startswith("coat_highland")] if coat_name == "highland" else horns
        sheet.shade(DARK, horn_tip, cubes=tips)
    sheet.shade(DARK, clumped(hoof, 0, 2), cubes=list(LEGS))
    young = form == "young"
    sheet.feature("muzzle", "north", NOSE_YOUNG if young else NOSE, {"d": DARK, "p": skin})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "c": lid}, at=(0, 1), mirror=True)
    skull = sheet.texels.cube == "skull"
    top = int(np.ceil(sheet.texels.y[skull].max()))
    front = int(np.floor(sheet.texels.z[skull].min()))
    if blink:
        sheet.shade(lid, eye_side(top, front, 2.0, 1.0), cubes="skull")
    else:
        sheet.shade(DARK, eye_side(top, front, 0.0, 0.0), cubes="skull")
    if FRINGE in have:
        # a ragged lower edge, different on each side of the face
        sheet.clear(cubes=FRINGE, where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 7) < 0.45))
    sheet.match_flush()   # the legs' top rows lie in the barrel's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
