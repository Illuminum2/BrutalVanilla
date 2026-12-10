"""The plains zebra's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white of the coat, skunk_black (6) for the stripes, the muzzle,
the mane and the tail tuft, badger_dark (5) for the hooves and the eyes; the young form swaps the
white and the black for squirrel_cream and squirrel_dark, and the coat shadow uses squirrel_dark for
the faint brown bands between the stripes.
White body and legs with near-black stripes that wrap from the flanks over the back and the belly and
turn horizontal down the legs, as on the real animal; the stripes continue over the head and the neck;
a black muzzle and jaw, a black-and-white mane along the crest, black ear tips, a black tail tuft.
Tops lighter, bottoms and backs darker, one shade darker where boxes meet.
"""

import numpy as np

from brutalvanilla.texture import Sheet, break_up, ramp

WHITE = ramp("badger_white")[1:]   # 4 steps; the darkest is kept for the shading's underside
BLACK = ramp("skunk_black")[:3]    # 3 steps of the stripes, so a striped face stays at 7 colours
DARK = ramp("badger_dark")[:3]     # hooves and eyes
CREAM = ramp("squirrel_cream")     # the young form's coat ground, a warm pale brown (4 steps)
BROWN = ramp("squirrel_dark")      # the young form's brown-black stripes and the coat's shadow stripes

# The stripe pattern: bands about 2 texels wide, bending down the flanks and the legs.
STRIPE_PERIOD = 4.2
STRIPE_SHARE = 0.46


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


def neck_axis(p):
    """Along the neck, whose box rests leaning forward 25 degrees about (0, 20, -7) in build.py: the
    stripes across the neck follow its own length, so they do not run diagonally on it (note 10)."""
    return 0.906 * (p.y - 20) - 0.423 * (p.z + 7)


def stripe_coord(p):
    """Where along the stripe sequence a texel sits: around the barrel and down the flanks, across the
    neck along its lean, horizontal down the legs (their short axis), denser over the head."""
    body = p.z + 0.55 * np.abs(p.x) + 1.6 * p.noise(4.5)
    legs = p.y + 0.9 * p.noise(2.5, seed=3)
    face = p.z + 0.4 * np.abs(p.x) + 0.8 * p.noise(3.0, seed=5)
    neck = neck_axis(p) + 0.5 * np.abs(p.x) + 1.2 * p.noise(4.0, seed=7)
    # At the base the neck's stripes are the body's, bending up into its own axis at the poll, so
    # the pattern flows across the joint from body to head (note 12).
    rise = np.clip((p.y - 17.0) / 6.0, 0.0, 1.0)
    neck = (1.0 - rise) * body + rise * neck
    # And its top hands the bands on to the head's, so the neck reads as one line from the withers
    # into the face (note 12).
    top = np.clip((p.y - 24.0) / 3.0, 0.0, 1.0)
    neck = (1.0 - top) * neck + top * face
    return np.where(leg(p), legs, np.where(starts(p, "neck", "mane"), neck,
                                           np.where(head(p), face, body)))


def stripes(p):
    """Finer and denser on the neck and the head, as the contributor's photo shows (note 11)."""
    period = np.where(starts(p, "neck", "mane"), 3.0, STRIPE_PERIOD)
    return (stripe_coord(p) / period) % 1.0 < STRIPE_SHARE


def shadow(p):
    """The coat shadow: a faint brown band in the pale stretch between two dark stripes, on the rump
    and the haunches, as on the southern herds (Burchell's and Chapman's zebra)."""
    band = (stripe_coord(p) / STRIPE_PERIOD) % 1.0
    return (starts(p, "rump", "thigh") & ~stripes(p) & (band > 0.56) & (band < 0.73)
            & (p.y > 12))


def mane(p):
    """Black and white in narrow bars along the crest, as the mane in the contributor's photo."""
    return (p.y / 1.5) % 1.0 < 0.5


def muzzle(p):
    return head(p) & (p.nz < -0.5)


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
    sheet = Sheet(model.read())
    cubes = sorted(set(sheet.texels.cube.tolist()))
    pick = lambda *n: [c for c in cubes if c.startswith(n)]
    ground_shade = (lambda p: 1.7 + light(p) * 0.8 + np.clip((p.y - 12) / 16, -0.5, 0.7)) if foal else white
    sheet.shade(ground, break_up(ground_shade, **fuzz))
    if coat == "shadow":
        sheet.shade(BROWN, break_up(lambda p: (2.6 if foal else 1.2) + light(p) * 0.5,
                                    shift=0.6, scale=2, speckle=0.05), where=shadow)
    sheet.shade(ink, break_up(lambda p: 1.6 + light(p) * 0.8, shift=0.6, scale=2, speckle=0.04),
                where=stripes)
    sheet.shade(ink, break_up(lambda p: 1.7 + light(p) * 0.7, shift=0.5, scale=2, speckle=0.03),
                cubes=["mane"], where=mane)
    sheet.shade(ink, break_up(lambda p: 1.5 + light(p) * 0.5, shift=0.4, speckle=0.0),
                cubes=pick("muzzle", "jaw"), where=muzzle)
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
