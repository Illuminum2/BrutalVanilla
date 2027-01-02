"""The domestic sheep's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: sheep_wool (6 near-neutral greys, 0 cool grey .. 5 warm off-white) for the wool layer, the
boxes the game tints with the dye colour and hides on a shorn sheep, so it stays almost without
hue; sheep_skin (6 pinkish beiges) for the bare face, ears, legs, tail and the shorn body under
the wool; skunk_black (6 near-blacks) for the hooves, nostrils and pupils; bear_muzzle (an amber
brown) for the iris; capercaillie_horn (4 greyish horn shades) for the ram's horns. Light from the top left: tops lighter, bottoms and backs darker, darker
towards the belly, in calm clumps some texels across that run on over the seams; the shorn skin is smoother.

Coat dark: the face, ears and legs in skunk_black instead of the skin ramp (a Suffolk-like
black face); the wool, torso, neck and tail stay as they are, so the dye still shows.

Coat winter: the full fleece's boxes (coat_winter_*) and the wool under them painted
lighter than the main coat, with soft streaks running down the long wool instead of clumps. The
other coats' textures leave the winter boxes transparent and are painted on the model without
them, so the fleece hiding the wool changes nothing on them.
"""

import numpy as np

from brutalvanilla import bbmodel
from brutalvanilla.modelspace import value_noise
from brutalvanilla.texture import Sheet, ramp

WOOL = ramp("sheep_wool")
SKIN = ramp("sheep_skin")
DARK = ramp("skunk_black")
IRIS = ramp("bear_muzzle")
HORN = ramp("capercaillie_horn")

WINTER = "coat_winter_"

HOOF = 1    # the lowest row of a leg is hoof

# Muzzle front, 4 x 3, from the model stage's face grid: the nostrils in the top row's corners,
# slanting in; the mouth line in the middle of the lowest row.
NOSE = """
    d1 .. .. d1
    .. s2 s2 ..
    .. s1 s1 ..
"""

# The lamb's muzzle front, 2 x 2: the nostrils in the top row, the mouth's shade under them.
NOSE_LAMB = """
    d1 d1
    s2 s2
"""


def clumped(rule, spread=0.8, noise=lambda p: p.noise(1.7, 0)):
    """The rule in calm clumps: about half of the texels at its own step, the rest a step lighter or darker in patches
    some texels across, uneven and without single dots."""
    def painted(p):
        value = np.asarray(rule(p), dtype=np.float64) + np.clip((noise(p) - 0.5) / 0.17 * spread, -1, 1)
        return np.clip(np.floor(value + 0.5), 0, 5)
    return painted


def is_wool(cube):
    """The wool layer and the winter fleece over it."""
    return cube.startswith(("wool_", WINTER))


def measures(sheet):
    """Where things are on this model: the back's top (the winter fleece's where it has one), the
    skull's front and top."""
    t = sheet.texels
    skull = t.cube == "skull"
    back = np.isin(t.cube, ("wool_body", "coat_winter_fleece"))
    return dict(top=float(np.ceil(t.y[back].max())),
                skull_front=float(np.floor(t.z[skull].min())),
                skull_top=float(np.ceil(t.y[skull].max())),
                half=float(np.ceil(t.x[skull].max())))


def light(p):
    """The shared shading by orientation: tops up, bottoms, sides and backs down."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.6 - (np.abs(p.nx) > 0.5) * 0.3
            - (p.nz > 0.5) * 0.6 + (p.nz < -0.5) * 0.2)


def wool_rule(m):
    def wool(p):
        """The fleece: lighter up the back, darker to the belly."""
        base = 3.9 + light(p) * 0.6 + (p.y - m["top"]) / 9
        base += (p.cube == "wool_neck") * (p.ny < -0.5) * 0.9     # the throat faces a little forward
        return np.clip(base, 0.6, 4.3)
    return wool


def skin_rule(m):
    def skin(p):
        """Bare skin: the face, ears and legs pale; the shorn body and neck a little warmer."""
        base = 3.4 + light(p) * 0.8 + np.clip(p.y - 4, -4, 4) / 8
        shorn = np.isin(p.cube, ("torso", "bare_neck"))
        base -= shorn * 0.4
        base -= (p.cube == "muzzle") * 0.3 * (p.nz < -0.5)      # the nose a touch pinker
        return np.clip(base, 0.6, 5.4)
    return skin


def horn_rule(p):
    """The ram's horn: pale on top, darker under and behind, with a darker growth ridge across the
    curl every third texel."""
    base = 2.2 + light(p) * 0.6
    base -= ((np.floor(p.y) + np.floor(p.z)) % 3 == 0) * 0.9      # the growth ridges
    base -= (p.joint < 1) * 0.6                                     # the base, where it leaves the head
    return np.clip(base, 0.3, 3.4)


def winter_rule(m):
    def wool(p):
        """The long winter fleece, lighter than the main coat, a little darker towards the hem."""
        base = 4.0 - (p.ny < -0.5)       # whole steps, so that every side has its three tones
        return base + np.clip((p.y - m["top"] + 8) / 40, -0.2, 0.0)
    return wool


def hanging(p):
    """Noise stretched along y, so that the winter fleece's clumps are streaks hanging down it."""
    return value_noise(p.x, p.y / 2, p.z, 1.1, 3)


def hoof(p):
    return np.where(p.y < HOOF, 1.5 + (p.ny > 0.5) - (p.nz > 0.5), np.nan)


def eye_rule(m, part):
    """The eye, wrapped round the skull's front corner so it reads from the front and the side
    (note 5), one row below the poll: on each face two texels, the pupil on the corner (the side's
    front column and the front's outer column), the iris beside it. part 'iris' or 'pupil'."""
    def eye(p):
        row = np.floor(p.y) == m["skull_top"] - 2
        side = (np.abs(p.nx) > 0.5) & row
        front = (p.nz < -0.5) & row
        from_corner_side = np.floor(p.z) - m["skull_front"]          # 0 at the front column
        from_corner_front = m["half"] - 1 - np.floor(np.abs(p.x))    # 0 at the outer column
        k = 0 if part == "pupil" else 1
        # on the lamb's narrow brow the two irises would meet in a band, so its front has the pupils only
        front &= (k == 0) | (m["half"] > 2)
        hit = (side & (from_corner_side == k)) | (front & (from_corner_front == k))
        return np.where(hit, 0.0 if part == "pupil" else 3.0, np.nan)
    return eye


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture (coat None: the main one); blink=True closes the eyes."""
    built = model.read()
    if coat != "winter":
        built = bbmodel.look(built, "", None, ["dark", "winter"])
    sheet = Sheet(built)
    m = measures(sheet)
    cubes = sorted(set(sheet.texels.cube.tolist()))
    wool = [c for c in cubes if is_wool(c)]
    bare = [c for c in cubes if not is_wool(c)]

    horns = [c for c in bare if c.startswith("horn_")]
    bare = [c for c in bare if c not in horns]
    if coat == "winter":
        sheet.shade(WOOL, clumped(winter_rule(m), spread=1.4, noise=hanging), cubes=wool)
    else:
        sheet.shade(WOOL, clumped(wool_rule(m)), cubes=wool)
    face = [c for c in bare if c in ("skull", "muzzle")]
    legs = [c for c in bare if "_leg_" in c]
    ears = [c for c in bare if c.startswith("ear_")]
    # coat dark: face, ears and legs black; the rest of the bare skin as always
    black = face + ears + legs if coat == "dark" else []
    FACE = DARK if coat == "dark" else SKIN
    body = [c for c in bare if c not in face and c not in black]
    sheet.shade(SKIN, clumped(skin_rule(m)), cubes=body)
    if black:
        sheet.shade(DARK, clumped(skin_rule(m)), cubes=[c for c in black if c not in face])
    # the face smoother, so its small faces keep to 3 or 4 shades around the eye and nose
    sheet.shade(FACE, clumped(skin_rule(m), spread=0.5), cubes=face)
    if horns:
        sheet.shade(HORN, lambda p: np.floor(horn_rule(p) + 0.5), cubes=horns)
    sheet.shade(DARK, hoof, cubes=legs)
    nose = NOSE_LAMB if form == "young" else NOSE
    if coat == "dark":
        # the nostrils the blackest shade, the mouth line a step under the face
        sheet.feature("muzzle", "north", nose.replace("d1", "d0"), {"s": DARK, "d": DARK}, at=(0, 0))
    else:
        sheet.feature("muzzle", "north", nose, {"s": SKIN, "d": DARK}, at=(0, 0))
    if blink:
        # the lid in the face's shade over both eye texels
        lid = lambda p: np.where(~np.isnan(eye_rule(m, "iris")(p)) | ~np.isnan(eye_rule(m, "pupil")(p)), 2.6, np.nan)
        sheet.shade(FACE, lid, cubes="skull")
    else:
        sheet.shade(IRIS, eye_rule(m, "iris"), cubes="skull")
        sheet.shade(DARK, eye_rule(m, "pupil"), cubes="skull")
    # The torso's sides lie in one plane with the woolly neck's inside the fleece, where nothing can
    # flicker, so the torso keeps its skin for the shorn sheep.
    torso = [sheet.faces("torso")[side] for side in ("east", "west")]
    skin = [sheet.pixels[v0:v1, u0:u1].copy() for u0, v0, u1, v1 in torso]
    sheet.match_flush()
    for (u0, v0, u1, v1), before in zip(torso, skin):
        sheet.pixels[v0:v1, u0:u1] = before
    for warning in sheet.warnings:
        print("texture:", warning)
    return sheet.image
