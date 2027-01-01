"""The capercaillie cock's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: capercaillie_dark (5 shades) for the blue-black plumage on body,
neck, head and legs; the darkest parrot_green for the bottle-green gloss of the breast shield; bear_fur for the brown wings, with fine darker bars;
capercaillie_white for the one shoulder spot on each wing and the flecks on
the fan; capercaillie_red for the brow; capercaillie_horn for the beak, the lower mandible darker.

Light from the top left: tops a step lighter, bottoms and backs darker, lighter
higher up, one step darker where boxes meet. The eye is one dark texel on each
side of the head, 1 behind the front edge, paler feathers round it so it shows, the red rose above it. Blink texture:
the same sheet with the eye texel in a plumage shade.

The hen (form female) has a sheet of her own: brown with black and silver barring above, lighter
and buffish below (Wikipedia, Western capercaillie), an unbarred orange-buff breast and throat
(squirrel_fur's three lightest), a rufous tail with black bars, the white spot on the wing bow that
both sexes have, a small red spot above the eye, a paler bill.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

DARK = ramp("capercaillie_dark")
RUFOUS = ramp("squirrel_fur")
BROWN = ramp("bear_fur")
RED = ramp("capercaillie_red")
HORN = ramp("capercaillie_horn")
WHITE = ramp("capercaillie_white")
GREEN = ramp("parrot_green")
BEAK = ["beak", "beak_lower"]

WINGS = ["wing_right", "wing_left"]
TAIL = ["tail_outer_left", "tail_fan", "tail_outer_right"]


def plum(p):
    """The blue-black plumage: orientation, height, joints, clumped noise."""
    base = 2.0
    base += (p.ny > 0.5) * 0.8
    base -= (p.ny < -0.5) * 0.9
    base -= (p.nz > 0.5) * 0.4
    base += np.maximum(p.y - 7, -2.5) / 7
    base -= (p.joint < 1) * 0.8
    base += (p.noise(2.0, seed=3) - 0.5) * (2.0 + (p.ny < -0.5))
    return np.clip(base, 0, 3)


def wing(p):
    """The brown wing: a little lighter on top and towards the coverts at the top, darker
    towards the flight feathers below, clumps of feathers."""
    base = 2.4
    base += (p.ny > 0.5) * 0.7
    base += (p.y - 7) / 3
    base -= (p.joint < 1) * 0.6
    base += (p.noise(3, seed=38) - 0.5) * 1.6   # a seed that breaks up both wings' outer faces
    return np.clip(base, 1, 4)


def fan(p):
    """The feather plates: dark, lightly clumped, darker where they leave the rump."""
    base = 1.9
    base += (p.ny > 0.5) * 0.6
    base -= (p.joint < 1) * 0.4
    base += (p.noise(2.0, seed=4) - 0.5) * 2.4
    return np.clip(base, 0, 3)


# The rare white flecks: one or two per feather, a little short of its tip, as (column, row)
# on the plates' faces (row 0 is the tip); both faces of a plate carry the same ones.
FLECKS = {
    "tail_outer_left": [(2, 2), (3, 4)],
    "tail_fan": [(0, 3), (2, 1)],
    "tail_outer_right": [(1, 3), (0, 1)],
}


def fleck_texels(p):
    """The texels FLECKS names."""
    out = np.zeros(len(p), dtype=bool)
    for cube, spots in FLECKS.items():
        for column, row in spots:
            out |= (p.cube == cube) & (np.abs(p.ny) > 0.3) & (p.fx == column) & (p.fy == row)
    return out


def beak(p):
    """Horn: smooth, lit from above, the lower mandible a step darker (a beak is one material, not a coat)."""
    return 2.0 + (p.ny > 0.5) - np.maximum(p.ny < -0.5, p.cube == "beak_lower") * 1.0


def eye_texels(p):
    """One texel on each side of the head, 1 behind the front edge, at y 10.5."""
    return (np.abs(p.nx) > 0.5) & (p.y > 10.2) & (p.y < 10.8) & (p.z > -4.8) & (p.z < -4.2)


def brow_texels(p):
    """The red rose above the eye: two texels along the head's side at y 11.5."""
    return (np.abs(p.nx) > 0.5) & (p.y > 11.2) & (p.z > -4.8) & (p.z < -3.2)


def cheek_texels(p):
    """The head's side round the eye, a step or two paler than the plumage, so the eye shows."""
    return (np.abs(p.nx) > 0.5) & (p.y > 10.2) & (p.y < 10.8) & (p.z < -3.2)


# The green gloss on the body's front, seen from the front, top row first (G green): a shield, ragged below.
SHIELD = ("GGGGGG",
          "GGGGGG",
          "GGG.GG",
          ".GG.G.",
          "..G...",
          "......")


def shield_texels(p):
    """SHIELD on the body's front and its upper two rows on round the sides."""
    drawn = np.array([[c == "G" for c in row] for row in SHIELD])
    row, column = np.clip(p.fy, 0, 5).astype(int), np.clip(p.fx, 0, 5).astype(int)
    front = (p.nz < -0.5) & drawn[row, column]
    side = (np.abs(p.nx) > 0.5) & (p.y > 7) & (p.z < -3.5 - (p.y < 8))
    return front | side | ((p.ny > 0.5) & (p.z < -4))


def patch_texels(p):
    """The white shoulder spot at the bend of the wing, the only white on the folded wing: the
    top front texel of each wing's outer face and the texel above it on the wing's top, so it
    wraps the shoulder edge and shows from the side and from above."""
    outer = p.nx * np.sign(p.x) > 0.5
    front = (p.z > -2.8) & (p.z < -2.2)
    return front & ((outer & (p.y > 8.2) & (p.y < 8.8)) | (p.ny > 0.5))


def bar_texels(p):
    """Fine dark bars across the wing coverts (they were white; the folded wing is brown)."""
    return (np.floor((p.z + 0.5 * p.y) / 2.5) % 3 == 0) & (p.noise(2.0, seed=8) > 0.35)


def spot(p):
    """The spot is one bright mark, not a coat: one shade (the fan's flecks use it too, so the
    texture stays at 16 colours)."""
    return 2.0


def paint(model, blink=False, form=None):
    """Paint the texture of the main model (the cock) or of a form; with blink=True the same with
    the eyes shut."""
    if form == "female":
        return paint_hen(model, blink)
    sheet = Sheet(model.read())
    sheet.shade(DARK, break_up(plum))
    sheet.shade(BROWN, break_up(wing), cubes=WINGS)
    sheet.shade(DARK, break_up(fan), cubes=TAIL)
    sheet.shade(GREEN, 0.0, cubes="body", where=shield_texels)
    sheet.shade(HORN, beak, cubes=BEAK)
    sheet.shade(BROWN, lambda p: np.maximum(wing(p) - 1.0, 1.0), cubes=WINGS, where=bar_texels)
    sheet.shade(WHITE, spot, cubes=WINGS, where=patch_texels)
    sheet.shade(WHITE, spot, cubes=TAIL, where=fleck_texels)
    sheet.shade(RED, 2.0, cubes="head", where=brow_texels)
    sheet.shade(DARK, 4.0, cubes="head", where=cheek_texels)
    sheet.shade(DARK, lambda p: 2.0 if blink else 0.0, cubes="head", where=eye_texels)
    sheet.match_flush()                 # wings and legs lie in the body's sides: same colours, no flicker
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image


HEN_PLUMAGE = ["body", "neck", "head"]
LEGS = ["leg_right", "leg_left", "foot_right", "foot_left"]


def hen_plum(p):
    """Her brown: lighter higher up and on top, darker at joints and on the back, buff below."""
    base = 3.2
    base += (p.ny > 0.5) * 0.6
    base -= (p.nz > 0.5) * 0.5
    base += (p.y - 6) / 6
    base -= (p.joint < 1) * 0.6
    base += (p.ny < -0.5) * (1.2 + 1.6 * (p.noise(2.0, seed=5) - 0.5))   # the underside buffish
    return base


def hen_bars(p):
    """Black bars across the brown, every third row, broken up so they read as barring, not stripes;
    not on the underside nor round the eye."""
    return (np.floor(p.y + 0.4 * p.z + 1.5 * p.noise(2.0, seed=21)) % 3 == 0) & (p.ny > -0.5) & ((p.cube != "head") | (p.ny > 0.5))


def hen_silver(p):
    """A few silver flecks on the upper body, next to the bars."""
    return (p.noise(1.0, seed=23) > 0.84) & (p.ny > -0.5) & (p.y > 5)


def hen_breast(p):
    """The orange-buff breast and throat: the front of the body and of the
    neck, and the lowest row of the head's front."""
    front = (p.cube == "body") & (p.nz < -0.5)
    throat = ((p.cube == "head") & (p.nz < -0.5) & (p.y < 9)) | ((p.cube == "neck") & (p.nz < -0.5))
    return front | throat


def hen_tail(p):
    """Rufous, a step darker towards the root."""
    return 3.0 + (p.ny > 0.5) * 0.5 - (p.joint < 1) * 0.5


def hen_tail_bars(p):
    """Black bars across each feather, every second texel row from the tip, the tip row left out."""
    return (p.fy % 2 == 1)


def hen_eye(p):
    """One texel on each side of the head, 1 behind its front edge, in the middle row."""
    return (np.abs(p.nx) > 0.5) & (p.y > 9.2) & (p.y < 9.8) & (p.z > -3.8) & (p.z < -3.2)


def hen_face(p):
    """The head's front and its side round the eye: plain brown, so the eye shows."""
    return (p.cube == "head") & (p.y > 9.2) & (p.y < 9.8) & (np.abs(p.ny) < 0.5)


def hen_brow(p):
    """The small red spot above her eye, one texel."""
    return (np.abs(p.nx) > 0.5) & (p.y > 10.2) & (p.y < 10.8) & (p.z > -3.8) & (p.z < -3.2)


def hen_patch(p):
    """The white spot on the wing bow: the top front texel of each wing's outer face and the one
    above it on the wing's top, as on the cock."""
    outer = p.nx * np.sign(p.x) > 0.5
    front = (p.z > -1.8) & (p.z < -1.2)
    return front & ((outer & (p.y > 7.2) & (p.y < 7.8)) | (p.ny > 0.5))


# The barring of her folded wing, shoulder to tip, top row first (shades of bear_fur): short dark bars that
# never line up, the spot on the wing bow painted over the first.
WING_BARS = np.array([[4, 4, 3, 4, 2],
                      [3, 1, 1, 3, 3],
                      [2, 3, 3, 1, 1]])


def hen_wing(p):
    """WING_BARS on the outer and inner faces, the rest the cock's wing."""
    side = np.abs(p.nx) > 0.5
    row, column = np.clip(np.floor(8 - p.y), 0, 2).astype(int), np.clip(np.floor(p.z + 2), 0, 4).astype(int)
    return np.where(side, WING_BARS[row, column], wing(p))


def paint_hen(model, blink=False):
    sheet = Sheet(model.read())
    sheet.shade(BROWN, break_up(hen_plum, shift=1.2), cubes=HEN_PLUMAGE + LEGS)
    sheet.shade(BROWN, lambda p: 0.0 + (p.ny > 0.5), cubes=HEN_PLUMAGE, where=hen_bars)
    sheet.shade(WHITE, 1.0, cubes=HEN_PLUMAGE, where=lambda p: hen_silver(p) & ~hen_bars(p))
    sheet.shade(RUFOUS, break_up(lambda p: 4.0 + (p.y - 6) / 5 + (p.noise(2.0, seed=6) - 0.5) * 3.6, shift=0.5), where=hen_breast)
    sheet.shade(BROWN, hen_wing, cubes=WINGS)
    sheet.shade(WHITE, spot, cubes=WINGS, where=hen_patch)
    sheet.shade(RUFOUS, break_up(hen_tail, shift=1.0), cubes=TAIL)
    sheet.shade(BROWN, 0.0, cubes=TAIL, where=hen_tail_bars)
    sheet.shade(HORN, lambda p: beak(p) + 1.0, cubes="beak")
    sheet.shade(BROWN, 4.0, where=hen_face)
    sheet.shade(RED, 2.0, cubes="head", where=hen_brow)
    sheet.shade(BROWN, lambda p: 3.0 if blink else 0.0, cubes="head", where=hen_eye)
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
