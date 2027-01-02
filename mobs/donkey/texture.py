"""The donkey's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, all existing ones: rhino_hide (its six lighter shades) for the grey-dun coat, a dusty warm
grey-brown; ibex_grey (4) for the mealy muzzle, the eye rings, the belly, the inside of the legs
and the inner ears; badger_dark (its four darker shades) for the mane, the ear rims and tips, the tail tuft, the hooves,
the eyes and nostrils.

Coats, the same rules with other ramps: dark (boar_bristle, dark brown), pale (badger_grey's four
lighter shades and badger_white's two lightest, light grey to white; a grey mane), winter (rhino_hide_old, greyer), spotted
(the grey-dun coat with large white patches from ibex_grey on the body, neck and legs). The foal
(form young): paler, the same marks.

Grey-dun body, darker down the legs' outsides, pale underneath and on the inside of the legs, as
on the real animal. A line only a shade darker than the coat runs along the back to the tail; the mane's own dark ends
with the mane, since the neck leaves its place on the back to graze, and no shoulder stripe (note 4: the contributor's
choice over the real donkey's full cross). Tops lighter, bottoms and backs darker; over everything calm clumps of
three neighbouring shades.
"""

import numpy as np

from brutalvanilla.modelspace import hash_noise
from brutalvanilla.texture import Sheet, ramp

COAT = ramp("rhino_hide")[1:7]     # 0..5
PALE = ramp("ibex_grey")           # 0..3
DARK = ramp("badger_dark")[:4]     # 0..3

SEED = 1379           # picked over every form and coat for the smallest one-colour patches

# Per coat: the coat's ramp (6 shades), whether the mane is dark, and whether white patches go on.
COATS = {None: (COAT, True, False),
         "dark": (ramp("boar_bristle")[1:7], True, False),
         "pale": (ramp("badger_grey")[3:7] + ramp("badger_white")[3:5], False, False),
         "winter": (ramp("rhino_hide_old")[1:7], True, False),
         "spotted": (COAT, True, True)}
LIFT = {None: 0.0, "young": 0.4}   # the foal is paler

HOOF_TOP = 2          # texels of dark hoof at the foot
STRIPE_HALF = 1.0     # the line along the back: |x| below this, 2 texels wide

# Skull side (east face, 6 x 6; the front is the right-hand column), at (2, 0): the dark eye
# 2 wide inside a pale ring, set high on the head.
EYE = """
    .. p2 p2 ..
    p2 d1 d0 p2
    .. p1 p1 ..
"""
SHUT = """
    .. p2 p2 ..
    p2 l0 l0 p2
    .. p1 p1 ..
"""
# Muzzle front, 4 wide: pale, the nostrils dark at its upper corners.
NOSE = """
    .. .. .. ..
    d2 .. .. d2
"""


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation, for every part. No shade where boxes meet: the neck slides out of the chest to graze and the shins
    turn, and either would show it as a painted line."""
    return (p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2 - (p.nz > 0.5) * 0.5


def clumps(p, size=2.6):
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


def clumped(rule, top, low=-1, size=2.6):
    """The rule on whole steps, at most `top`, moved up or down a step in clumps."""
    return lambda p: np.clip(np.round(rule(p)) + np.maximum(clumps(p, size), low), 0, top)


def coat_rule(p, m, lift=0.0):
    """Grey-dun: lighter on the back, darker towards the belly and down the outside of the legs."""
    base = 3.0 + lift + light(p) + np.clip((p.y - (m["top"] - 4)) / (8 * m["k"]), -0.8, 0.8)
    leg = starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin")
    base -= leg * np.clip((m["chest_bottom"] - p.y) / (m["chest_bottom"] - 2), 0, 1) * 0.9
    # The neck one tone from the chest to the poll, its underside hardly darker (a step read as a wedge under it).
    base = np.where(starts(p, "neck"), 3.0 + lift + light(p) + (p.ny < -0.5) * 1.1, base)
    base += starts(p, "skull") * (p.nz < -0.5) * 0.8
    return np.clip(base, 1.0, 4.0)


def inner_leg(p):
    """The leg's face towards the other legs, and its back on the upper leg."""
    inside = np.sign(p.x) * p.nx < -0.5
    return inside


def pale_rule(p, m):
    """Mealy muzzle and jaw, belly, the inside of the legs, the throat."""
    muzzle = starts(p, "muzzle", "jaw") & ~((p.ny > 0.5) & starts(p, "muzzle"))
    belly = (p.ny < -0.5) & starts(p, "chest", "rump") & (np.abs(p.x) < m["half_width"] - 1)
    # The pale reaches a texel up the barrel's sides, so it reads from the side too.
    belly |= (np.abs(p.nx) > 0.5) & starts(p, "chest", "rump") & (p.y < m["rump_bottom"] + 1)
    legs = starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin") & inner_leg(p) & (p.y >= HOOF_TOP)
    throat = (p.ny < -0.5) & starts(p, "skull")
    # The skull's front around the muzzle and the front column of its sides below the eye, so the
    # pale runs from the muzzle onto the skull without a cut (note 11).
    front_column = ((p.face == "east") & (p.fx == p.fw - 1)) | ((p.face == "west") & (p.fx == 0))
    around = starts(p, "skull") & (((p.face == "north") & (p.fy > 0)) | front_column & (p.fy >= 3))
    area = muzzle | belly | legs | throat | around
    value = 2.2 + light(p) * 0.6 - starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin") * 0.4
    return np.where(area, np.clip(value, 0.4, 3.0), np.nan)


def dorsal_line(p, m, lift):
    """The line along the middle of the back to the tail, a shade darker than the coat, with uneven edges."""
    line = starts(p, "chest", "rump") & (p.ny > 0.5) & (np.abs(p.x) < STRIPE_HALF + (p.noise(1.5, seed=4) - 0.5) * 0.9)
    line |= starts(p, "rump") & (p.nz > 0.5) & (np.abs(p.x) < STRIPE_HALF) & (p.y > m["top"] - 3)
    return np.where(line, np.clip(np.round(coat_rule(p, m, lift)) + clumps(p) - 1, 0, 5), np.nan)


def patches(p):
    """The spotted coat's white patches: large clumps of 3D noise on body, neck and legs, the head
    and tail left whole."""
    body = starts(p, "chest", "rump", "neck", "front_leg", "hind_leg", "front_shin", "hind_shin") & (p.y >= HOOF_TOP)
    n = p.noise(4.5, seed=21)
    return np.where(body & (n > 0.6), 2.4 + light(p) * 0.5 + (n > 0.68) * 0.4, np.nan)


def mane(p):
    """The stiff mane: near-black, lighter at its roots, so it grows out of the neck."""
    # On the sides the column next to the neck (the box's front one is sunk in the neck).
    root = p.cube == "mane"
    root &= ((p.face == "east") & (p.fx == p.fw - 2)) | ((p.face == "west") & (p.fx == 1))
    return np.clip(1.4 + root * 1.3 + light(p) * 0.4, 0.3, 3.0)


def grey_mane(p):
    """The pale coat's mane: the coat's darker shades."""
    return np.clip(1.2 + (p.ny > 0.5) * 0.8 + light(p) * 0.4, 0.3, 3.0)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.9 + light(p) * 0.5, np.nan)


def tuft(p):
    return np.clip(1.4 + light(p) * 0.5, 0.0, 3.0)


def ear_rim(p):
    """The sides of the ear's front; on the foal's ear, 2 wide, only the outer one."""
    if p.fw.max() > 2:
        return (p.fx == 0) | (p.fx == p.fw - 1)
    return p.fx == np.where(p.x > 0, 0, p.fw - 1)


def ear_dark(p):
    """Dark rims down the sides of the ear's front and its tip all round (the top two rows)."""
    front = p.nz < -0.5
    rim = front & ear_rim(p)
    tip = (p.fy <= 1) & (np.abs(p.ny) < 0.5) | (p.ny > 0.5)
    return np.where(rim | tip, 1.4 + light(p) * 0.4, np.nan)


def inner_ear(p):
    front = p.nz < -0.5
    inside = ~ear_rim(p) & (p.fy > 1)
    return np.where(front & inside, 2.4 - (p.fy > p.fh - 3) * 0.6, np.nan)


def measures(texels):
    """The back's and the bellies' heights and the body's half width of the form being painted; k: its leg length
    against the adult's."""
    chest, rump = texels.cube == "chest", texels.cube == "rump"
    bottom = float(np.round(texels.y[chest].min()))
    return {"top": float(np.round(texels.y[chest].max())), "chest_bottom": bottom, "k": bottom / 12,
            "rump_bottom": float(np.round(texels.y[rump].min())), "half_width": float(np.round(texels.x[chest].max()))}


def paint(model, blink=False, form=None, coat=None):
    """The texture of one model (the main one or a form's) in one coat."""
    sheet = Sheet(model.read())
    m = measures(sheet.texels)
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ears = pick("ear")
    legs = pick("front_leg", "hind_leg", "front_shin", "hind_shin")
    fur, dark_mane, spotted = COATS[coat]
    lift = LIFT[form]
    sheet.shade(fur, clumped(lambda p: coat_rule(p, m, lift), top=5))
    sheet.shade(fur, clumped(lambda p: coat_rule(p, m, lift), top=5, low=0), cubes=["skull"])   # calm round the eye
    if spotted:
        sheet.shade(PALE, clumped(patches, top=3, size=1.8))
    sheet.shade(PALE, clumped(lambda p: pale_rule(p, m), top=3, size=1.8))
    sheet.shade(PALE, lambda p: np.round(pale_rule(p, m)), cubes=["skull"])
    sheet.shade(fur, lambda p: dorsal_line(p, m, lift), cubes=["chest", "rump"])
    hair = ["mane", "forelock"]
    if dark_mane:
        sheet.shade(DARK, clumped(mane, top=3, size=1.8), cubes=hair)
    else:
        sheet.shade(fur, clumped(grey_mane, top=3, size=1.8), cubes=hair)
    sheet.shade(DARK, hoof, cubes=legs)
    sheet.shade(DARK, clumped(tuft, top=3, size=1.8), cubes="tuft")
    sheet.shade(PALE, inner_ear, cubes=ears)
    sheet.shade(DARK, ear_dark, cubes=ears)
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    lid = [fur[2]]    # a step darker than the coat round the eye, the ring round it unchanged
    eye_at = (2, 0) if form is None else (1, 0)    # the foal's skull side is 5 long, the adult's 6
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "p": PALE, "l": lid}, at=eye_at, mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
