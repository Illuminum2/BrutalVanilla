"""The orca's texture: glossy blue-black above, sharp white patches below, a grey saddle.

Ramps (all existing): capercaillie_dark (blue-black, 5), badger_white (off-white, 5),
heron_plumage (greys, its middle steps for the saddle patch); the calf's patches are
squirrel_cream (yellowish-orange, 4) instead of white. No pure black, no outlines.

Forms: every rule works on the main model's coordinates. A form's texel is mapped there first,
along the body piecewise between its anchors (melon tip, trunk front and back, peduncle end, fluke
tip; build.layout), across and up by the trunk's width and depth, so the pattern sits on the
female and the calf where it sits on the male.

The pattern, in model space (z from the melon -50 to the fluke 52, y up from the belly 0):
  white  the lower jaw and throat; the belly between the pectorals, narrowing to a band behind
         them; the flank lobes that sweep up the sides of the rear trunk and tail stock; the
         fluke's underside; the eye patch, an oval above and behind the eye on the skull's side
  grey   the saddle behind the dorsal fin, over the back
  black  everything else, the fins included
The orca's borders are crisp, so the white is chosen by a border that only wobbles by noise
(about a texel), not dithered into the black.
"""

import numpy as np
from brutalvanilla.texture import Sheet, break_up, ramp

BLACK = ramp("capercaillie_dark")   # 0..4
WHITE = ramp("badger_white")        # 0..4
GREY = ramp("heron_plumage")        # 0..7, steps 3..4 used
CREAM = ramp("squirrel_cream")      # 0..3, the calf's patches

MAIN = dict(anchors=[-50, -30, 10, 44, 52], w=20, h=22)
form = MAIN    # the measures of the model being painted (paint sets it)


def Z(p):
    return np.interp(p.z, form["anchors"], MAIN["anchors"])


def Y(p):
    return p.y * MAIN["h"] / form["h"]


def X(p):
    return p.x * MAIN["w"] / form["w"]

EYE_Z, EYE_Y = -41, 10      # the eye on the skull's side: 9 texels behind the melon tip, 2 above the mouth line (y 8)


def wobble(p, seed, amount=1.0):
    """A border that runs a texel either way, in clumps, so a patch's edge is not ruled."""
    return amount * (p.noise(2.0, seed) - 0.5) * 2


def belly_half(z):
    """Half the width of the white on the underside, along the body."""
    return np.interp(z, [-50, -32, -20, -6, 4, 40, 44], [8, 10, 10, 4, 3, 3, 0])


def flank_top(z):
    """How high the white reaches up the sides: the throat, then the flank lobe behind the middle."""
    return np.interp(z, [-50, -31, -28, -20, -6, 2, 10, 16, 24, 30, 40, 44],
                        [6, 6, 4, 3, -1, 3, 9, 11, 9, 5, -1, -1])


def is_white(p):
    side = np.abs(p.nx) > 0.5
    bottom = p.ny < -0.5
    fin = np.isin(p.cube, ["fin_top", "fin_top_tip", "fin_right", "fin_left"])
    z, y = Z(p), Y(p)
    fluke_under = (p.cube == "tail_fin") & bottom & (np.abs(X(p)) < 11) & (z < 51)
    under = bottom & (np.abs(X(p)) < belly_half(z) + wobble(p, 3)) & ~fin & (p.cube != "tail_fin")
    flank = (side | (p.nz != 0)) & (y < flank_top(z) + wobble(p, 4)) & ~fin & (p.cube != "tail_fin")
    # the eye patch: an oval on the skull's side, tilted up towards the back
    ez, ey = z - (EYE_Z + 6), y - (EYE_Y + 4 + 0.25 * (z - EYE_Z - 6))
    patch = (p.cube == "skull") & side & ((ez / 5.0) ** 2 + (ey / 2.3) ** 2 < 1 + 0.3 * wobble(p, 5))
    return fluke_under | under | flank | patch


def is_saddle(p):
    up = p.ny > 0.5
    dz = (Z(p) - 10) / 7.0
    return up & ~np.isin(p.cube, ["fin_top", "fin_top_tip"]) & (dz ** 2 < 1 + 0.4 * wobble(p, 6)) & (Y(p) > 17)


def black(p):
    """Glossy: lighter with height and on tops (the sheen), darker under and at joints."""
    return 0.5 + np.minimum(Y(p), 22) / 22 + 1.6 * (p.ny > 0.5) + 0.2 * (p.ny < -0.5) - (p.joint < 1)


def white(p):
    return 2.9 + Y(p) / 20 + 0.6 * (p.ny > 0.5) - 0.5 * (p.ny < -0.5) - 0.7 * (p.joint < 1)


def paint(mob, measures=MAIN, young=False, blink=False):
    global form
    form = measures
    sheet = Sheet(mob.read())
    # 3 steps of black on a face (the tops two steps lighter), 3 of white, 2 of grey on the tops:
    # a face where two of them meet stays at 6 colours
    top = lambda p: (p.ny > 0.5).astype(float)
    sheet.shade(BLACK, lambda p: np.clip(break_up(black, shift=1.4, speckle=0.05)(p), 2 * top(p), 2 + 2 * top(p)))
    if young:   # the calf's patches: the cream ramp has a step less, so one lower
        sheet.shade(CREAM, lambda p: np.clip(break_up(lambda q: white(q) - 1, shift=0.8, speckle=0.04, seed=1)(p), 1, 3),
                    where=is_white)
    else:
        sheet.shade(WHITE, lambda p: np.clip(break_up(white, shift=0.8, speckle=0.04, seed=1)(p), 2, 4),
                    where=is_white)
    sheet.shade(GREY, lambda p: np.clip(break_up(4.0, shift=1.0, speckle=0.04, seed=2)(p), 3, 4),
                where=is_saddle)
    # the eye: one darkest texel on each side of the skull with a lighter texel behind it (the
    # glint of the wet eye), in the black just below the front of the eye patch; uniform on purpose
    ez = int(round(float(np.interp(EYE_Z, MAIN["anchors"], form["anchors"]))))
    ey = int(round(EYE_Y * form["h"] / MAIN["h"]))
    eye = lambda p, dz: (p.cube == "skull") & (np.abs(p.nx) > 0.5) & (np.floor(p.z) == ez + dz) & (np.floor(p.y) == ey)
    # blink: the black lid over both texels, between the two of the open eye: the dark texel gets
    # lighter and the glint goes out; the white patch above is skin, not the eye, and stays
    sheet.shade(BLACK, 2 if blink else 0, where=lambda p: eye(p, 0))
    sheet.shade(BLACK, 2 if blink else 4, where=lambda p: eye(p, 1))
    # inside the mouth, seen only while the jaw is open (attack): the roof, the tongue side of the
    # jaw and the melon's underside, dark
    mouth = lambda p: p.hidden & (((p.cube == "skull") & (p.ny < -0.5) & (Z(p) < -30)) | ((p.cube == "jaw") & (p.ny > 0.5))
                                   | ((p.cube == "melon") & (p.ny < -0.5)))
    sheet.shade(BLACK, lambda p: np.clip(break_up(0.8, shift=0.8, seed=3)(p), 0, 1), where=mouth)
    sheet.match_flush()
    return sheet.image
