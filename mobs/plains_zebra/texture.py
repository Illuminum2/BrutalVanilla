"""The plains zebra's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white of the coat, skunk_black (6) for the stripes, the muzzle,
the mane and the tail tuft, badger_dark (5) for the hooves and the eyes; the young form swaps the
white and the black for squirrel_cream and squirrel_dark, and the coat shadow uses squirrel_dark for
the faint brown bands between the stripes.
White body and legs with near-black stripes that wrap from the flanks over the back and the belly and
turn horizontal down the legs, as on the real animal; the stripes continue over the head and the neck;
a black muzzle and jaw, the mane along the crest banded with the neck's stripes, black ear tips, a black tail tuft.
Tops lighter, bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")[1:]   # 4 steps; the darkest is kept for the shading's underside
BLACK = ramp("skunk_black")[:3]    # 3 steps of the stripes, so a striped face stays at 7 colours
DARK = ramp("badger_dark")[:3]     # hooves and eyes
CREAM = ramp("squirrel_cream")     # the young form's coat ground, a warm pale brown (4 steps)
BROWN = ramp("squirrel_dark")      # the young form's brown-black stripes and the coat's shadow stripes


def starts(p, *names):
    cube = p.cube.astype(str)
    return np.logical_or.reduce([np.char.startswith(cube, n) for n in names])


def light(p):
    """Orientation and joints, for every part: tops lighter, bottoms and backs darker."""
    return ((p.ny > 0.5) * 0.8 - (p.ny < -0.5) * 0.9 - (np.abs(p.nx) > 0.5) * 0.2
            - (p.nz > 0.5) * 0.5 - (p.joint < 1) * 0.7)


def white(p):
    """The coat's white: a shade darker towards the belly and down the legs."""
    base = 2.3 + light(p) + np.clip((p.y - 12) / 16, -0.5, 0.7)
    return np.clip(base, 0.4, 3.4)


def leg(p):
    return starts(p, "front_leg", "hind_leg", "thigh")


def head(p):
    return starts(p, "skull", "muzzle", "jaw")


def unturn(y, z, pivot, angle):
    """A point's y and z in a part's own frame: the part's rest rotation about x undone."""
    a = np.radians(angle)
    dy, dz = y - pivot[1], z - pivot[2]
    return (pivot[1] + np.cos(a) * dy + np.sin(a) * dz,
            pivot[2] - np.sin(a) * dy + np.cos(a) * dz)


class Frames:
    """The neck's and the head's own axes, read from the model, so their stripes run across them
    whatever angle they rest at (notes 10, 12)."""

    def __init__(self, model):
        self.neck = model.part("neck")
        self.head = model.part("head")

    def neck_along(self, p):
        return unturn(p.y, p.z, self.neck.pivot, self.neck.rotation[0])[0]

    def head_along(self, p):
        y, z = unturn(p.y, p.z, self.neck.pivot, self.neck.rotation[0])
        return unturn(y, z, self.head.pivot, self.head.rotation[0])[1]


# Bands per part, in whole texels: 2 dark and 2 white on the barrel, the neck and the legs; 2 dark
# and 4 white over the rump and the haunches, where the plains zebra's stripes run broad and wide
# apart (and the shadow coat's brown band has room in the white); 1 dark and 2 white over the face,
# where they are finer. No noise: clean, even bands that read from a distance.
PERIOD, DARK_SHARE = 4.0, 0.5
RUMP_PERIOD, RUMP_SHARE = 6.0, 0.34
FACE_PERIOD, FACE_SHARE = 3.0, 0.34


def stripe_coord(p, frames):
    """Where along the stripe sequence a texel sits: upright bands around the barrel, meeting in a
    shallow chevron over the back; on the front of the chest and the back of the rump upright
    bands from the middle line out; rings across the neck along its lean and across the legs and the
    haunches; across the head along its length."""
    body = p.z + 0.25 * np.abs(p.x)
    ends = (np.abs(p.nz) > 0.5) & starts(p, "chest", "rump")
    body = np.where(ends, 2 * np.abs(p.x) + 1, body)
    return np.where(leg(p), p.y,
                    np.where(starts(p, "neck", "mane"), frames.neck_along(p),
                             np.where(head(p), frames.head_along(p), body)))


def haunch(p):
    return starts(p, "rump", "thigh")


def stripe_band(p, frames):
    """0..1 across one dark and one white band."""
    period = np.where(head(p), FACE_PERIOD, np.where(haunch(p), RUMP_PERIOD, PERIOD))
    return (stripe_coord(p, frames) / period) % 1.0


def stripes(p, frames):
    share = np.where(head(p), FACE_SHARE, np.where(haunch(p), RUMP_SHARE, DARK_SHARE))
    return stripe_band(p, frames) < share


def shadow(p, frames):
    """The coat shadow: a faint brown band one texel wide in the middle of the white between two
    dark stripes, on the rump and the haunches, as on the southern herds (Burchell's and Chapman's
    zebra)."""
    band = stripe_band(p, frames)
    return haunch(p) & (band > 0.55) & (band < 0.72)


def hoof(p):
    return leg(p) & (p.y < 1.6)


def ear(p):
    """Dark tips and rims, the inside pale."""
    rim = (p.fy == 0) | (p.fx == 0) | (p.fx == p.fw - 1)
    return np.where(rim | ~ear_inside(p), 1.6 + light(p) * 0.4, np.nan)


def ear_inside(p):
    return (p.nz < -0.5) & (p.fy > 0)


def eye(p):
    """A dark eye two texels long on the skull's side, one texel in from its top."""
    return (np.abs(p.nx) > 0.5) & (p.fy == 1) & (p.fx >= 1) & (p.fx <= 2)


def paint(model, blink=False, form=None, coat=None):
    # The young form wears a warm pale brown ground with brown-black stripes and a fuzzier coat (a
    # coarser break-up of the shade, more speckle), as the foals of the plains zebra do.
    foal = form == "young"
    ground = CREAM if foal else WHITE
    ink = BROWN if foal else BLACK
    fuzz = dict(shift=0.8, scale=2, speckle=0.14) if foal else dict(shift=1.0, scale=3, speckle=0.05)
    frames = Frames(model)
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ground_shade = (lambda p: 1.7 + light(p) * 0.8 + np.clip((p.y - 12) / 16, -0.5, 0.7)) if foal else white
    sheet.shade(ground, break_up(ground_shade, **fuzz))
    if coat == "shadow":
        sheet.shade(BROWN, break_up(lambda p: (2.6 if foal else 4.0) + light(p) * 0.5,
                                    shift=0.6, scale=2, speckle=0.05), where=lambda p: shadow(p, frames))
    sheet.shade(ink, break_up(lambda p: 1.6 + light(p) * 0.8, shift=0.4, scale=2, speckle=0.0),
                where=lambda p: stripes(p, frames))
    sheet.shade(ink, break_up(lambda p: 1.5 + light(p) * 0.5, shift=0.4, speckle=0.0),
                cubes=pick("muzzle", "jaw"))   # the black muzzle, all round
    sheet.shade(ink, break_up(lambda p: 1.4 + light(p) * 0.4, shift=0.4, speckle=0.02),
                cubes=pick("tail_tuft"))
    sheet.shade(ink, break_up(lambda p: 0.4 + light(p) * 0.3, shift=0.2, speckle=0.0), where=hoof)
    sheet.shade(ink, break_up(lambda p: 1.4 + light(p) * 0.4, shift=0.3, speckle=0.0),
                cubes=pick("ear"), where=ear)
    sheet.shade(ground, break_up(lambda p: 2.6 + light(p) * 0.4, shift=0.3, speckle=0.0),
                cubes=pick("ear"), where=ear_inside)
    sheet.shade(ground if blink else DARK, lambda p: np.where(eye(p), 2.4 if blink else 1.0, np.nan),
                cubes=pick("skull"))
    sheet.match_flush()
    if sheet.warnings:
        raise ValueError("\n".join(sheet.warnings))
    return sheet.image
