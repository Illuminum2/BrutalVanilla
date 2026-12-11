"""The plains zebra's texture, painted by rules in model space (docs/mobs/texturing.md).

Ramps: badger_white (5 shades) for the white of the coat, skunk_black (6) for the stripes, the muzzle,
the mane and the tail tuft, badger_dark (5) for the hooves and the eyes; the young form swaps the
white and the black for squirrel_cream and squirrel_dark, and the coat shadow uses squirrel_dark for
the faint brown bands between the stripes.
White with near-black stripes laid out as on the real animal (the stripe layout below): upright on
the barrel and round the neck and into the mane, leaning back behind the middle of the barrel and
turning into broad level bands over the haunch and the rump, bars round the legs, fine bands over
the face; a dark line along the spine and along the pale belly; a black muzzle and jaw, black ear
tips, a black tail tuft.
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


def turn(y, z, pivot, angle):
    """The inverse of unturn: a point of a part's own frame in model space."""
    return unturn(y, z, pivot, -angle)


class Frames:
    """The neck's and the head's own axes, read from the model, so their stripes run across them
    whatever angle they rest at (notes 10, 12)."""

    def __init__(self, model):
        self.neck = model.part("neck")
        self.head = model.part("head")

    def in_neck(self, p):
        return unturn(p.y, p.z, self.neck.pivot, self.neck.rotation[0])

    def in_head(self, p):
        y, z = self.in_neck(p)
        return unturn(y, z, self.head.pivot, self.head.rotation[0])

    def head_front(self):
        """The skull's front, along the head's own z."""
        return min(box.from_[2] for box in self.head.children if getattr(box, "name", "") == "skull")

    def neck_point(self, along):
        """Model-space z of the point `along` texels up the neck's middle line."""
        return turn(along, self.neck.pivot[2], self.neck.pivot, self.neck.rotation[0])[1]


# The stripe layout of the real plains zebra, drawn on the flank: each body stripe is a straight
# stroke (z, y) to (z, y) with its width at either end, in whole texels (an odd width centred on
# a texel, an even one on a texel edge), on the flank unfolded round the
# body's edges: the top folds out above the back (y 22 at its edge, 26 on the spine), the chest's
# front ahead of z -12 and the rump's back behind z 10, so a stripe runs on round every corner.
# Upright stripes on the barrel run from the spine down and taper to a point above the pale belly,
# one or two forking first; behind the middle of the barrel they lean back, and the "saddle"
# stripe splits there: one arm down to the belly, one back as the first of the broad, near level
# bands over the haunch and the rump, which run round the buttocks to the tail. The two flanks
# differ a little, as on the animal: shifts of a texel, another width, the fork on another stripe.
# Every edge is a whole texel; no noise.
FLANKS = {
    "left": [
        (-14.0, 21.5, -14.0, 15.0, 2, 1),       # on the chest's front
        (-10.0, 26.0, -10.0, 15.0, 2, 1),
        (-5.5, 26.0, -5.5, 17.5, 3, 3),         # forks into two prongs
        (-5.5, 17.5, -6.5, 13.6, 1, 1),
        (-5.5, 17.5, -4.5, 13.6, 1, 1),
        (-1.0, 26.0, -1.5, 14.6, 2, 1),
        (3.0, 26.0, 2.5, 20.0, 2, 2),           # the saddle: down the flank ...
        (2.5, 20.0, 1.5, 14.4, 2, 1),
        (2.5, 20.0, 14.0, 20.0, 2, 2),          # ... and back over the rump
        (2.0, 16.0, 14.0, 16.0, 2, 2),
        (2.5, 10.0, 14.0, 10.0, 2, 2),          # the haunch
    ],
    "right": [
        (-14.5, 21.5, -14.5, 15.5, 1, 1),
        (-10.5, 26.0, -10.5, 14.6, 3, 1),
        (-6.0, 26.0, -6.0, 15.0, 2, 1),
        (-1.5, 26.0, -1.5, 18.0, 3, 3),         # forks into two prongs
        (-1.5, 18.0, -2.5, 13.6, 1, 1),
        (-1.5, 18.0, -0.5, 13.6, 1, 1),
        (3.0, 26.0, 2.5, 20.5, 2, 2),           # the saddle
        (2.5, 20.5, 2.0, 14.4, 2, 1),
        (2.5, 20.5, 14.0, 20.0, 2, 2),
        (2.0, 15.0, 14.0, 15.0, 2, 2),
        (2.5, 11.0, 14.0, 11.0, 2, 2),          # the haunch
        (3.0, 7.5, 14.0, 7.5, 1, 1),
    ],
}
# The shadow coat's faint bands, one texel wide in the white between two level bands.
SHADOWS = [(3.5, 18.5, 14.0, 18.5, 1, 1), (4.0, 12.5, 14.0, 12.5, 1, 1),
           (3.5, 7.5, 14.0, 7.5, 1, 1)]
SPINE = 25.0               # the unfolded height past which the top is the dark line along the spine
NECK_BAND = 4.5            # band to band, along the neck


TAPER = 3.0                # texels over which a stroke narrows to its end's width


def strokes(z, y, lines):
    """True where (z, y) lies within a stroke's width of it: the first end's width, narrowing to the
    other end's over the last TAPER texels."""
    hit = np.zeros(z.shape, dtype=bool)
    for z0, y0, z1, y1, w0, w1 in lines:
        dz, dy = z1 - z0, y1 - y0
        length = np.hypot(dz, dy)
        along = np.clip(((z - z0) * dz + (y - y0) * dy) / (length * length), 0.0, 1.0)
        off = np.hypot(z - z0 - along * dz, y - y0 - along * dy)
        end = np.clip((along * length - (length - TAPER)) / TAPER, 0.0, 1.0)
        hit |= off < (w0 + (w1 - w0) * end) / 2
    return hit


def body_unfold(p):
    """Each body texel as a point of its flank: the front of the chest, the top and the back of the
    rump are folded out from the flank's edge, so the stripes run on round the corners."""
    edge = np.where(starts(p, "chest", "rump"), 4 - np.abs(p.x), 0.0)
    z = np.where(p.face == "north", p.z - edge, np.where(p.face == "south", p.z + edge, p.z))
    y = np.where(p.face == "up", p.y + edge, p.y)
    return z, y


def body_stripes(p):
    """Barrel, rump, haunch and tail: the flank's strokes, the dark line along the spine and the one
    along the pale belly."""
    z, y = body_unfold(p)
    dark = np.where(p.x > 0, strokes(z, y, FLANKS["right"]), strokes(z, y, FLANKS["left"]))
    trunk = starts(p, "chest", "rump")
    middle = np.abs(p.x) < 1
    dark |= trunk & (p.face == "up") & (y > SPINE)
    return np.where(p.face == "down", trunk & middle, dark)


def band(s, period, side, widths):
    """Bands along a coordinate s: band index and the distance from the band's middle. Each band
    has its own width (one of two) and a small shift, drawn per flank."""
    s = s + 0.8 * side
    k = np.floor(s / period)
    d = s - (k + 0.5) * period - (pick(k, side, 2) - 0.5) * 0.8
    w = widths[0] + (widths[1] - widths[0]) * (pick(k, side, 1) > 0.65)
    return k, d, w


def pick(k, side, seed):
    """A fixed value in [0, 1) for band k on one flank."""
    v = np.sin(k * 12.9898 + side * 78.233 + seed * 37.719) * 43758.5453
    return v - np.floor(v)


def neck_stripes(p, frames):
    """Rings round the neck along its lean, running on into the mane, counted from the neck's base
    so they start where the chest's stripes reach the withers."""
    side = (p.x > 0).astype(float)
    along, _ = frames.in_neck(p)
    base = frames.neck.pivot[1] + 2
    s = frames.neck_point(base) - (along - base)
    k, d, w = band(s, NECK_BAND, side, (2.0, 3.0))
    return np.abs(d) < w / 2


def face_stripes(p, frames):
    """Fine bands across the cheeks, closer and narrower towards the black muzzle; on the forehead
    and the nose bridge (the skull's top and front, facing forward as the head hangs) narrow lines
    running lengthwise down the face, the outer pair stopping short of the muzzle, so they draw
    together towards it, as the real animal's do."""
    _, along = frames.in_head(p)
    u = along - frames.head_front()                 # texels back from the skull's front
    s = np.log(2.0 + 0.15 * u) / 0.15                # a band per 2 texels at the front, 3 at the eyes
    k, d, w = band(s * 2.0, 2.0, 0.0, (1.0, 1.0))
    cheeks = np.abs(d) < w / 2
    middle, outer = np.abs(p.x) < 1, np.abs(np.abs(p.x) - 2.5) < 0.1
    forehead = middle | (outer & (u > 3))            # the outer lines stop short of the muzzle
    return np.where((p.face == "up") | (p.face == "north"), forehead, cheeks)


def leg_stripes(p):
    """Level bars round the legs, closer and narrower towards the hoof."""
    side = (p.x > 0).astype(float) + 2 * (p.z > 0)
    s = np.log(2.4 + 0.12 * p.y) / 0.12          # one bar per 2.6 texels at the hoof, 4 at the top
    k, d, w = band(s * 2.0, 2.0, side, (1.0, 1.0))
    return np.abs(d) < w / 2


def stripes(p, frames):
    """The dark bands everywhere but the muzzle, the hooves, the ears and the tail tuft."""
    body = body_stripes(p)
    on_body = starts(p, "chest", "rump", "thigh", "tail")
    return np.where(starts(p, "front_leg", "hind_leg"), leg_stripes(p),
                    np.where(starts(p, "neck", "mane"), neck_stripes(p, frames),
                             np.where(head(p), face_stripes(p, frames),
                                      np.where(on_body, body, False))))


def shadow(p, frames):
    """The coat shadow: a faint brown band in the middle of the white between two dark stripes,
    where the bands have turned level over the rump and the haunches, as on the southern herds
    (Burchell's and Chapman's zebra)."""
    z, y = body_unfold(p)
    return (starts(p, "rump", "thigh") & (np.abs(p.nx) > 0.5) & strokes(z, y, SHADOWS)
            & ~body_stripes(p))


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
