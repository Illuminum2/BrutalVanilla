"""The cattle texture, painted by rules in model space (docs/mobs/texturing.md).

The main coat, as the vanilla cow's character, drawn from scratch: brown with irregular white
patches on the flanks, a white belly, white socks and a white blaze down the face; a pink muzzle
and udder, pale horns with darker tips, dark hooves and eyes.

Ramps (existing ones): bear_fur (7 shades, 0 dark .. 6 light) for the brown coat, steps 1..5;
badger_white (5) for the white and the pale horns, steps 1..4; crocodile_tongue (4) for the pink
skin of muzzle and udder, steps 1..3; badger_dark (5) for hooves, horn tips, eyes and nostrils,
steps 0..2. 15 or 16 colours in a texture (check warns above 16). Light from the top left; tops
lighter, bottoms and backs darker, darker towards the belly and the hooves, a shade darker where
boxes meet.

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

from brutalvanilla.texture import Sheet, break_up, ramp


def within(rule, lo, hi, **kw):
    """break_up, kept to the steps lo..hi of the ramp: its speckle and dither may not reach past
    them, so the texture keeps to 16 colours."""
    broken = break_up(rule, **kw)
    return lambda p: np.clip(broken(p), lo, hi)


COAT = ramp("bear_fur")
WHITE = ramp("badger_white")
PINK = ramp("crocodile_tongue")
DARK = ramp("badger_dark")
BLACK = ramp("skunk_black")
RED = ramp("red_deer_coat")

LEGS = tuple(f"{end}_{part}_{side}" for end in ("front", "hind") for part in ("leg", "shin") for side in ("right", "left"))
HORN_PREFIX = ("horn_", "coat_highland_horn", "coat_highland_tip")
FRINGE = "coat_highland_fringe"
HOOF_TOP = 2      # the lowest 2 rows of each leg are hoof
SOCKS = 6 / 11    # white up to this share of the leg's length, a ragged edge
PATCH = 0.60      # noise above this is a white patch on the main coat
SPOTS = 0.48      # noise above this is a black patch on the spotted coat

# The model being painted: its belly (the barrel's underside), its legs' top and length, and the
# skull's width; paint() reads them.
G = dict(belly=10.0, leg=11.0, skull=8.0)


def is_horn(p):
    names = p.cube.astype(str)
    return np.any([np.char.startswith(names, prefix) for prefix in HORN_PREFIX], axis=0)


def shading(p):
    """Orientation, height and joints, as a ramp offset around 0."""
    s = 0.0
    s += (p.ny > 0.5) * 0.8                     # tops
    s -= (p.ny < -0.5) * 1.5                    # bottoms
    s -= (np.abs(p.nx) > 0.5) * 0.3             # sides
    s -= (p.nz > 0.5) * 0.8                     # backs
    s += (p.y - G["belly"] - 5) / 12            # lighter up the back, darker to the belly
    legs = np.isin(p.cube, LEGS)
    s -= legs * np.clip((G["leg"] - 1 - p.y) / (G["leg"] - 1), 0, 1) * 0.8   # legs darken downwards
    s -= (p.joint < 1) & ~(legs & ((p.y > G["leg"] - 1) | (p.y < G["leg"] - 2)))
    # occlusion where boxes meet, not on the legs' top rows nor at the knees and hocks
    return s


def coat(p):
    return np.clip(3.2 + shading(p), 1.6, 4.6)


def white(p):
    return np.clip(3.0 + shading(p) * 0.8, 1.6, 3.6)


def black(p):
    return np.clip(2.8 + shading(p) * 0.8, 1.4, 4.4)


def body_cube(p):
    return np.isin(p.cube, ("barrel", "neck", "dewlap"))


def blaze(p):
    """Down the middle of the face and over the forehead, a wobbly edge."""
    half = 2.2 * G["skull"] / 8
    return (p.cube == "skull") & (np.abs(p.x) < half + 1.2 * p.noise(1.5, seed=17)) & ((p.nz < -0.5) | (p.ny > 0.5))


def belly(p):
    return body_cube(p) & ((p.ny < -0.5) | (p.y < G["belly"] + 1 + 1.5 * p.noise(2.0, seed=11)))


def socks(p):
    return np.isin(p.cube, LEGS) & (p.y < G["leg"] * SOCKS + 2 * p.noise(1.5, seed=13))


def is_white(p):
    """The main coat's white: patches on the flanks, the belly, the socks, the blaze, the switch."""
    patch = body_cube(p) & (p.noise(4.5, seed=7) > PATCH)
    return patch | belly(p) | socks(p) | blaze(p) | (p.cube == "switch")


def is_black(p):
    """The spotted coat's black: broad patches on the body and the upper legs, the head but its
    blaze, the ears, the tail but its switch."""
    upper_legs = np.isin(p.cube, LEGS) & ~socks(p)
    patch = (body_cube(p) | upper_legs) & (p.noise(5.0, seed=23) > SPOTS) & ~belly(p)
    head = np.isin(p.cube, ("skull", "ear_right", "ear_left", FRINGE)) & ~blaze(p)
    return patch | head | (p.cube == "tail")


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


# check warns that the skull's front has 9 colours: the coat, the white blaze and the dark eye
# meet there, as they do on the animal's face.
# Skull front, 8 wide x 7 high, from the model stage's face grid: the muzzle covers the middle
# six columns of the lowest four rows, so the eye sits in the corner column, rows 1 and 2.
EYE = """
    c1
    d0
    d1
"""
SHUT = """
    c1
    c1
    c2
"""
# Muzzle front, 6 x 4: nostrils at columns 1 and 4 (x -2 and +1), row 1; the mouth line below.
NOSE = """
    .. .. .. .. .. ..
    .. d1 .. .. d1 ..
    .. .. .. .. .. ..
    .. p0 p0 p0 p0 ..
"""
# The calf's muzzle front, 4 x 3: nostrils at its corners, the mouth below.
NOSE_YOUNG = """
    d1 .. .. d1
    .. .. .. ..
    .. p0 p0 ..
"""


def eye_side(top, front):
    """The eye on each side face of the skull too, its front column at the eye's rows."""
    def rule(p):
        return np.where((np.abs(p.nx) > 0.5) & (p.z < front + 1) & np.isin(np.floor(p.y), (top - 3, top - 2)),
                        0.0, np.nan)
    return rule


def measure(sheet):
    """Read the heights the rules use from the model being painted."""
    t = sheet.texels
    legs = np.isin(t.cube, LEGS)
    G.update(belly=float(np.floor(t.y[t.cube == "barrel"].min())), leg=float(np.ceil(t.y[legs].max())),
             skull=float(np.ceil(t.x[t.cube == "skull"].max()) * 2))


def paint(model, blink=False, form=None, coat_name=None):
    """Paint a model's texture for a coat (None: the main one); with blink=True the same with the
    eyes shut."""
    sheet = Sheet(model.read())
    measure(sheet)
    have = set(sheet.texels.cube.tolist())
    horns = sorted(c for c in have if c.startswith(HORN_PREFIX))
    calm = dict(shift=0.6, scale=4, speckle=0.02)
    base, lid = COAT, COAT
    if coat_name == "dark":
        sheet.shade(BLACK, within(black, 1, 5, **calm))
        base = lid = BLACK
    elif coat_name == "spotted":
        sheet.shade(WHITE, within(white, 1, 4, **calm))
        sheet.shade(BLACK, within(lambda p: np.where(is_black(p), black(p), np.nan), 1, 5, **calm))
        lid = BLACK
    elif coat_name == "highland":
        sheet.shade(RED, within(coat, 1, 5, **calm))
        sheet.shade(RED, within(fringe, 1, 5, shift=0.5, scale=1.5, speckle=0.0), cubes=[c for c in have if c == FRINGE])
        base = lid = RED
    else:
        sheet.shade(COAT, within(coat, 1, 5, **calm))
        sheet.shade(WHITE, within(lambda p: np.where(is_white(p), white(p), np.nan), 1, 4, **calm))
    skin = BLACK if coat_name == "dark" else PINK
    sheet.shade(skin, within(muzzle, 1, 3, shift=0.5, speckle=0.01), cubes="muzzle")
    if "udder" in have:
        sheet.shade(skin, within(udder, 1, 3, shift=0.5, speckle=0.01), cubes="udder")
    if horns:
        sheet.shade(WHITE, within(horn, 1, 4, shift=0.4, speckle=0.0), cubes=horns)
        # with the Highland horns the short horn goes on past its tip: only the long horn's end is dark
        tips = [c for c in horns if c.startswith("coat_highland")] if coat_name == "highland" else horns
        sheet.shade(DARK, horn_tip, cubes=tips)
    sheet.shade(DARK, within(hoof, 0, 2, shift=0.4, speckle=0.0), cubes=list(LEGS))
    young = form == "young"
    sheet.feature("muzzle", "north", NOSE_YOUNG if young else NOSE, {"d": DARK, "p": skin})
    sheet.feature("skull", "north", SHUT if blink else EYE, {"d": DARK, "c": lid}, at=(0, 1), mirror=True)
    if not blink:
        skull = sheet.texels.cube == "skull"
        top = int(np.ceil(sheet.texels.y[skull].max()))
        front = int(np.floor(sheet.texels.z[skull].min()))
        sheet.shade(DARK, eye_side(top, front), cubes="skull")
    if FRINGE in have:
        # a ragged lower edge, different on each side of the face
        sheet.clear(cubes=FRINGE, where=lambda p: (p.fy == p.fh - 1) & (p.noise(0.7, 7) < 0.45))
    sheet.match_flush()   # the legs' top rows lie in the barrel's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
