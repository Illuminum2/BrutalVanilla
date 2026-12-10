"""The domestic sheep's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: sheep_wool (6 near-neutral greys, 0 cool grey .. 5 warm off-white) for the wool layer, the
boxes the game tints with the dye colour and hides on a shorn sheep, so it stays almost without
hue; sheep_skin (6 pinkish beiges) for the bare face, ears, legs, tail and the shorn body under
the wool; skunk_black (6 near-blacks) for the hooves, nostrils and pupils; bear_muzzle (an amber
brown) for the iris. Light from the top left: tops lighter, bottoms and backs darker, darker
towards the belly, one shade darker where boxes meet. The wool is broken into small curly locks;
the shorn skin is smoother, with fine stubble.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WOOL = ramp("sheep_wool")
SKIN = ramp("sheep_skin")
DARK = ramp("skunk_black")
IRIS = ramp("bear_muzzle")

HOOF = 1    # the lowest row of a leg is hoof

# Muzzle front, 4 x 3, from the model stage's face grid: the nostrils in the top row's corners,
# slanting in; the mouth line in the middle of the lowest row.
NOSE = """
    d1 .. .. d1
    .. s2 s2 ..
    .. s1 s1 ..
"""


def is_wool(p):
    return np.char.startswith(np.asarray(p.cube, dtype=str), "wool_")


def measures(sheet):
    """Where things are on this model: the back's top, the skull's front and top."""
    t = sheet.texels
    skull = t.cube == "skull"
    return dict(top=float(np.ceil(t.y[t.cube == "wool_body"].max())),
                skull_front=float(np.floor(t.z[skull].min())),
                skull_top=float(np.ceil(t.y[skull].max())),
                half=float(np.ceil(t.x[skull].max())))


def light(p):
    """The shared shading by orientation: tops up, bottoms, sides and backs down."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.6 - (np.abs(p.nx) > 0.5) * 0.3
            - (p.nz > 0.5) * 0.6 + (p.nz < -0.5) * 0.2)


def wool_rule(m):
    def wool(p):
        """The fleece: lighter up the back, darker to the belly, curly locks of a shade either way."""
        base = 3.8 + light(p) * 0.8 + (p.y - m["top"]) / 8
        base += (p.noise(2.5, 3) - 0.5) * 1.2                   # the locks: soft clumps of wool
        # where the sleeves meet the body; texels hidden at rest show only when a part moves away
        # (the neck lowered to graze, note 7), so they are painted as the fleece around them
        base -= (p.joint < 1) & ~p.hidden
        return np.clip(base, 0.6, 5.4)
    return wool


def skin_rule(m):
    def skin(p):
        """Bare skin: the face, ears and legs pale; the shorn body and neck a little warmer."""
        base = 3.4 + light(p) * 0.8 + np.clip(p.y - 4, -4, 4) / 8
        shorn = np.isin(p.cube, ("torso", "neck"))
        base -= shorn * 0.4
        base -= (p.cube == "muzzle") * 0.3 * (p.nz < -0.5)      # the nose a touch pinker
        base -= p.joint < 1
        return np.clip(base, 0.6, 5.4)
    return skin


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
        hit = (side & (from_corner_side == k)) | (front & (from_corner_front == k))
        return np.where(hit, 0.0 if part == "pupil" else 3.0, np.nan)
    return eye


def paint(model, blink=False, form=None, coat=None):
    """Paint a model's texture (coat None: the main one); blink=True closes the eyes."""
    sheet = Sheet(model.read())
    m = measures(sheet)
    cubes = sorted(set(sheet.texels.cube.tolist()))
    wool = [c for c in cubes if c.startswith("wool_")]
    bare = [c for c in cubes if not c.startswith("wool_")]

    sheet.shade(WOOL, break_up(wool_rule(m), shift=0.5, scale=3, speckle=0.015), cubes=wool)
    face = [c for c in bare if c in ("skull", "muzzle")]
    sheet.shade(SKIN, break_up(skin_rule(m), shift=0.6, scale=2, speckle=0.04), cubes=[c for c in bare if c not in face])
    # the face smoother, so its small faces keep to 3 or 4 shades around the eye and nose
    sheet.shade(SKIN, break_up(skin_rule(m), shift=0.35, scale=2, speckle=0.02), cubes=face)
    legs = [c for c in bare if "_leg_" in c]
    sheet.shade(DARK, hoof, cubes=legs)
    sheet.feature("muzzle", "north", NOSE, {"s": SKIN, "d": DARK}, at=(0, 0))
    if blink:
        # the lid in the face's shade over both eye texels
        lid = lambda p: np.where(~np.isnan(eye_rule(m, "iris")(p)) | ~np.isnan(eye_rule(m, "pupil")(p)), 2.6, np.nan)
        sheet.shade(SKIN, lid, cubes="skull")
    else:
        sheet.shade(IRIS, eye_rule(m, "iris"), cubes="skull")
        sheet.shade(DARK, eye_rule(m, "pupil"), cubes="skull")
    # The skull's back column on each side lies in one plane with the woolly neck's side, so
    # match_flush gives it the wool's shades: the wool reaching onto the back of the head, as on the
    # real sheep. That is why check counts 8 colours on the skull's sides (3 wool, 3 skin, the eye's 2).
    sheet.match_flush()
    for warning in sheet.warnings:
        print("texture:", warning)
    return sheet.image
