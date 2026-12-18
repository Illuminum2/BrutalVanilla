"""The donkey's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps, all existing ones: rhino_hide (its six lighter shades) for the grey-dun coat, a dusty warm
grey-brown; ibex_grey (4) for the mealy muzzle, the eye rings, the belly, the inside of the legs
and the inner ears; badger_dark (its four darker shades) for the stripe on the front of the
back, the mane, the ear rims and tips, the tail tuft, the hooves, the eyes and nostrils.

Coats, the same rules with other ramps: dark (boar_bristle, dark brown), pale (badger_grey's four
lighter shades and badger_white's two lightest, light grey to white; no dark stripe, a grey mane),
winter (rhino_hide_old, greyer, shaggier: more and coarser variation, the stripe blurred), spotted
(the grey-dun coat with large white patches from ibex_grey on the body, neck and legs). The foal
(form young): paler and fluffier, the same marks.

Grey-dun body, darker down the legs' outsides, pale underneath and on the inside of the legs, as
on the real animal. The dark mane runs on as a dark stripe 3 texels onto the back, then only
faintly, a shade darker than the coat, to the tail; no shoulder stripe (note 4: the contributor's
choice over the real donkey's full cross). Tops lighter, bottoms and backs darker, one shade darker where
boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

COAT = ramp("rhino_hide")[1:7]     # 0..5
PALE = ramp("ibex_grey")           # 0..3
DARK = ramp("badger_dark")[:4]     # 0..3

# Per coat: the coat's ramp (6 shades), break_up's shift and speckle, whether the stripe on the
# front of the back is dark, how ragged the stripe's edges are, and whether white patches go on.
# A donkey's coat is short and even: a small shift in large soft clumps and few single texels, so
# the shading carries the form (owner pass: the coat read speckled).
COATS = {None: (COAT, 0.4, 0.01, True, 0.9, False),
         "dark": (ramp("boar_bristle")[1:7], 0.4, 0.01, True, 0.9, False),
         "pale": (ramp("badger_grey")[3:7] + ramp("badger_white")[3:5], 0.5, 0.015, False, 0.9, False),
         "winter": (ramp("rhino_hide_old")[1:7], 1.1, 0.04, True, 1.8, False),
         "spotted": (COAT, 0.4, 0.01, True, 0.9, True)}
COAT_SCALE = 5        # texels across the coat's clumps
# Per form: the coat's lift (steps) and extra break_up shift and speckle: the foal paler and fluffier.
FORMS = {None: (0.0, 0.0, 0.0), "young": (0.4, 0.3, 0.02)}

HOOF_TOP = 2          # texels of dark hoof at the foot
STRIPE_HALF = 1.0     # the dorsal stripe: |x| below this, 2 texels wide
STRIPE_DARK = 3       # texels of dark stripe on the back behind the neck (the adult's); behind
                      # them it is faint (note 4)

# Skull side (east face, 6 x 6; the front is the right-hand column), at (2, 0): the dark eye
# 2 wide inside a pale ring, set high on the head.
EYE = """
    .. p2 p2 ..
    p2 d1 d0 p2
    .. p1 p1 ..
"""
SHUT = """
    .. p2 p2 ..
    p2 p1 p1 p2
    .. d2 d2 ..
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
    """Orientation and joints, for every part."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 1.0 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def coat_rule(p, m, lift=0.0):
    """Grey-dun: lighter on the back, darker towards the belly and down the outside of the legs."""
    base = 3.0 + lift + light(p) + np.clip((p.y - (m["top"] - 4)) / (8 * m["k"]), -0.8, 0.8)
    leg = starts(p, "front_leg", "hind_leg", "front_shin", "hind_shin")
    base -= leg * np.clip((m["chest_bottom"] - p.y) / (m["chest_bottom"] - 2), 0, 1) * 0.9
    base -= starts(p, "neck") * 0.2
    return np.clip(base, 0.6, 5.0)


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


def dorsal_line(p, m, ragged=0.9):
    """The middle line of the back, from the withers to the tail, with ragged edges."""
    wobble = (p.noise(1.5, seed=4) - 0.5) * ragged
    line = starts(p, "chest", "rump") & (p.ny > 0.5) & (np.abs(p.x) < STRIPE_HALF + wobble * 0.6)
    line |= starts(p, "rump") & (p.nz > 0.5) & (np.abs(p.x) < STRIPE_HALF) & (p.y > m["top"] - 3)
    return line


def stripe(p, m, ragged=0.9):
    """The dark stripe: on the back only its first STRIPE_DARK texels behind the neck (note 4)."""
    dark = dorsal_line(p, m, ragged) & (p.z < m["front"] + STRIPE_DARK * m["k"])
    return np.where(dark, 2.0 + light(p) * 0.5, np.nan)


def faint_stripe(p, m, ragged=0.9, lift=0.0, everywhere=False):
    """The rest of the dorsal line, only a shade darker than the coat (note 4); the whole line on a
    coat without the dark stripe."""
    faint = dorsal_line(p, m, ragged) & ((p.z >= m["front"] + STRIPE_DARK * m["k"]) | everywhere)
    return np.where(faint, coat_rule(p, m, lift) - 0.9, np.nan)


def patches(p):
    """The spotted coat's white patches: large clumps of 3D noise on body, neck and legs, the head
    and tail left whole."""
    body = starts(p, "chest", "rump", "neck", "front_leg", "hind_leg", "front_shin", "hind_shin") & (p.y >= HOOF_TOP)
    n = p.noise(4.5, seed=21)
    return np.where(body & (n > 0.6), 2.4 + light(p) * 0.5 + (n > 0.68) * 0.4, np.nan)


def mane(p):
    """The stiff mane: near-black, a little lighter on its crest."""
    return np.clip(1.6 + (p.ny > 0.5) * 0.8 + light(p) * 0.4, 0.3, 3.0)


def grey_mane(p):
    """The pale coat's mane: the coat's darker shades."""
    return np.clip(1.2 + (p.ny > 0.5) * 0.8 + light(p) * 0.4, 0.3, 3.0)


def hoof(p):
    return np.where(p.y < HOOF_TOP, 0.9 + light(p) * 0.5, np.nan)


def tuft(p):
    return np.clip(1.4 + light(p) * 0.5, 0.0, 3.0)


def ear_dark(p):
    """Dark rims down the sides of the ear's front and its tip all round (the top two rows)."""
    front = p.nz < -0.5
    rim = front & ((p.fx == 0) | (p.fx == p.fw - 1))
    tip = (p.fy <= 1) & (np.abs(p.ny) < 0.5) | (p.ny > 0.5)
    return np.where(rim | tip, 1.4 + light(p) * 0.4, np.nan)


def inner_ear(p):
    front = p.nz < -0.5
    inside = (p.fx > 0) & (p.fx < p.fw - 1) & (p.fy > 1)
    return np.where(front & inside, 2.4 - (p.fy > p.fh - 3) * 0.6, np.nan)


def paint(model, m, blink=False, form=None, coat=None):
    """The texture of one model (the main one or a form's; m: its measures from build.py) in one coat."""
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ears = pick("ear")
    fur, shift, speckle, dark_stripe, ragged, spotted = COATS[coat]
    lift, more_shift, more_speckle = FORMS[form]
    shift, speckle = shift + more_shift, speckle + more_speckle
    sheet.shade(fur, break_up(lambda p: coat_rule(p, m, lift), shift=shift, scale=COAT_SCALE, speckle=speckle))
    if spotted:
        sheet.shade(PALE, break_up(patches, shift=0.4, scale=2, speckle=0.02))
    sheet.shade(PALE, break_up(lambda p: pale_rule(p, m), shift=0.5, scale=2, speckle=0.03))
    body = ["chest", "rump"]
    sheet.shade(fur, break_up(lambda p: faint_stripe(p, m, ragged, lift, not dark_stripe), shift=0.5, scale=2,
                              speckle=0.03), cubes=body)
    if dark_stripe:
        sheet.shade(DARK, break_up(lambda p: stripe(p, m, ragged), shift=0.4 + ragged * 0.2, scale=2, speckle=0.02), cubes=body)
        sheet.shade(DARK, break_up(mane, shift=0.5, scale=2, speckle=0.04 + more_speckle), cubes="mane")
    else:
        sheet.shade(fur, break_up(grey_mane, shift=0.5, scale=2, speckle=0.04), cubes="mane")
    sheet.shade(DARK, break_up(hoof, shift=0.3, speckle=0.0), cubes=pick("front_leg", "hind_leg", "front_shin", "hind_shin"))
    sheet.shade(DARK, break_up(tuft, shift=0.6, scale=1.5, speckle=0.05), cubes="tail_tuft")
    sheet.shade(PALE, break_up(inner_ear, shift=0.4, speckle=0.0), cubes=ears)
    sheet.shade(DARK, ear_dark, cubes=ears)
    sheet.feature("muzzle", "north", NOSE, {"d": DARK})
    eye_at = (2, 0) if form is None else (1, 0)    # the foal's skull side is 5 long, the adult's 6
    sheet.feature("skull", "east", SHUT if blink else EYE, {"d": DARK, "p": PALE}, at=eye_at, mirror=True)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
