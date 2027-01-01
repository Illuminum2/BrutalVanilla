"""Walk cycles for box legs from a kinematic model (docs/mobs/animating.md).

A leg is a rigid part that turns about its hip pivot (rotation x). While a
foot is on the ground its contact point must stay still as the body moves
forward; that gives the hip angle at every moment and the height the hip
must have. A box leg rolls over its sole: reaching forward it stands on the
back edge (heel), reaching back on the front edge (toe), flat in between,
so its hip height is

    h(theta) = L cos(theta) + c |sin(theta)|

with L the pivot's height above the sole and c the distance from the pivot
to the edge it stands on (heel when theta > 0, toe when theta < 0). The
model keeps the hip at that height by moving each leg's pivot up or down
(position y) by h - L; part of it can be carried by the body as a bob.
Without it, the corners sink by up to sqrt(L^2 + c^2) - L.

Playback is driven by distance walked, not time (KeyframeAnimation.applyWalk
in the game), so a cycle is a stride: a distance, not a duration, and the
feet stay planted for any stride. The stride is therefore chosen for the
look, through the swing angle it gives the legs. Units are texels and
Blockbench's axes: +x rotation swings a leg's foot forward (-z).

A body that moves more than the bob (body_motion: roll, pitch, yaw, heave,
surge, sway) carries the legs' sockets with it. The legs are then solved
through the model's own transforms: while a foot is down its sole stays on
its spot on the ground, rolling over its edges (fore and aft, and sideways),
the leg tilting so that its pivot is where the socket carries it; what the
rigid leg cannot reach is taken up by moving its pivot (the socket travel).
"""
import functools
import math
from dataclasses import dataclass, field

import numpy as np

from . import bbmodel, geometry
from .build import Part

BLOCK = 16                     # texels per block
SAMPLES = 480                  # samples per cycle for the ideal curves and the checks

# Gaits as {leg role: (touchdown, duty)}: touchdown is the fraction of the cycle at
# which the foot lands, duty the fraction of the cycle it stays down. Phases follow
# Hildebrand's symmetrical-gait scheme (Hildebrand 1965, Science 150:701; 1976, in
# Neural Control of Locomotion): limb phase = the fraction of the cycle by which the
# fore foot lands after the hind foot of the same side; the two sides are half a cycle
# apart. Duty factors are typical values inside each gait's band, our choice.
WALK = {   # lateral-sequence walk, limb phase 0.25, duty > 0.5: most quadrupeds walking slowly, bears included
    "hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
TROT = {   # diagonal pairs together, limb phase 0.5: dogs, horses, deer at medium speed (not bears)
    "hind_left": (0.0, 0.45), "fore_right": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_left": (0.5, 0.45)}
PACE = {   # same-side pairs together, limb phase 0: camels, giraffes; black bears at medium speed
    "hind_left": (0.0, 0.45), "fore_left": (0.0, 0.45), "hind_right": (0.5, 0.45), "fore_right": (0.5, 0.45)}
BIPED_WALK = {   # two legs half a cycle apart, each down 60 % of the cycle (human walking)
    "left": (0.0, 0.6), "right": (0.5, 0.6)}

# Body motion: how far a leg may compensate before a rigid box leg looks wrong (warnings).
SPLAY_LIMIT = 4.0              # degrees of extra rotation about y or z (the leg leans or twists under the body)
TRAVEL_LIMIT = 0.75            # texels the pivot moves in its socket beyond the walk without body motion
LOAD_DELAY = 0.05              # cycles from a footfall to the deepest point of the body's dip onto it


@dataclass(frozen=True)
class BodyMotion:
    """The body's motion over the walk cycle, on top of the bob. Each is a number (the amplitude
    each way, its phase from the footfalls) or a function of time in seconds (any f(t), such as
    animate.wave): roll (about z, +: the right side up), pitch (about x, +: the front up) and yaw
    (about y, +: the nose to the left) in degrees; heave (up), surge (back) and sway (to the
    right) in texels."""
    roll: object = 0.0
    pitch: object = 0.0
    yaw: object = 0.0
    heave: object = 0.0
    surge: object = 0.0
    sway: object = 0.0

    def still(self) -> bool:
        return all(not callable(v) and v == 0 for v in (self.roll, self.pitch, self.yaw, self.heave, self.surge,
                                                        self.sway))


def body_motion(roll=0.0, pitch=0.0, yaw=0.0, heave=0.0, surge=0.0, sway=0.0) -> BodyMotion:
    """The body's motion in a walk: body_motion(roll=2, pitch=1, heave=0.4, surge=0.3, sway=0.3).

    A number is the amplitude each way, phased from the gait's footfalls: roll and sway once per
    cycle, the side with more feet down up and the mass towards it; yaw once per cycle, the nose
    towards the side whose fore foot is down; heave, pitch and surge twice per cycle, the body
    lowest, the nose lowest and the body furthest back just after each fore footfall (each
    footfall for legs without fore and hind). A negative number turns the phase over. A function
    of time in seconds is taken as it is."""
    return BodyMotion(roll, pitch, yaw, heave, surge, sway)


class GaitError(ValueError):
    """A call the gait tools refuse; the message names the fix."""


@functools.lru_cache(maxsize=256)
def _stance_table(length: float, heel: float, toe: float) -> tuple[np.ndarray, np.ndarray]:
    theta = np.linspace(-80.0, 80.0, 16001)
    t = np.radians(theta)
    c = np.where(t >= 0, heel, toe)
    xs = np.where(t >= 0, c * (np.cos(t) - 1), c * (1 - np.cos(t))) - length * np.sin(t)
    xs_rev, theta_rev = xs[::-1].copy(), theta[::-1].copy()
    xs_rev.setflags(write=False)
    theta_rev.setflags(write=False)
    return xs_rev, theta_rev


@dataclass
class Leg:
    """A leg's measured geometry: pivot height above its sole, and the sole's ends from the pivot."""
    name: str
    part: Part
    length: float              # pivot y minus the lowest y of the leg's boxes
    heel: float                # sole's back edge, texels behind the pivot (+z)
    toe: float                 # sole's front edge, texels in front of the pivot (-z)
    side: tuple = (0.0, 0.0)   # the sole's x range (its inner and outer edges), texels

    def hip_height(self, theta):
        """h(theta): the pivot's height above the ground when the leg stands on its lowest edge."""
        t = np.radians(theta)
        return self.length * np.cos(t) + np.where(t >= 0, self.heel, -self.toe) * np.sin(t)

    def stance_angle(self, x):
        """Hip angle (degrees) when the hip is x texels ahead of where the sole lies flat.

        Heel contact (x < 0, the foot ahead): x = heel (cos - 1) - L sin; toe contact
        (x > 0): x = toe (1 - cos) - L sin. Both fall as theta rises, so they invert.
        """
        xs, theta = _stance_table(float(self.length), float(self.heel), float(self.toe))
        return np.interp(x, xs, theta)


def leg(model, name: str) -> Leg:
    """Measure a leg part of a built Model: its pivot, and the bottom face of its lowest boxes."""
    part = model.part(name)
    boxes = part.boxes()
    if not boxes or any(b.from_ is None for b in boxes):
        raise GaitError(f"leg '{name}': it has no placed boxes")
    p = part
    while isinstance(p, Part):
        if any(p.rotation):
            raise GaitError(f"leg '{name}': part '{p.name}' has a rest rotation; the gait needs legs that hang "
                            "straight down at rest")
        p = p.parent
    bottom = min(b.from_[1] for b in boxes)
    sole = [b for b in boxes if b.from_[1] == bottom]
    _, py, pz = part.pivot
    return Leg(name, part, py - bottom, max(b.to[2] for b in sole) - pz, pz - min(b.from_[2] for b in sole),
               (min(b.from_[0] for b in sole), max(b.to[0] for b in sole)))


def roles(model) -> dict:
    """Default leg roles from part names: '<fore|front|hind|back>...<left|right>' -> 'fore_left' etc.,
    and a lone '...leg_left/right' -> 'left'/'right' for a biped. Outermost parts with 'leg' in the name."""
    out = {}

    def walk(parts):
        for part in parts:
            if "leg" not in part.name:
                walk([c for c in part.children if isinstance(c, Part)])
                continue
            words = part.name.split("_")
            side = next((w for w in words if w in ("left", "right")), None)
            end = "fore" if {"front", "fore"} & set(words) else "hind" if {"hind", "back"} & set(words) else None
            if side:
                out[f"{end}_{side}" if end else side] = part.name
    walk(model.parts)
    return out


@dataclass
class LegResult:
    name: str
    keys: int                  # keys written for the leg (rotation and position)
    swing: tuple               # hip angle range in degrees, (back, front)
    socket: tuple              # the leg's own position y range in texels (+ = out of its parent, down is -)
    slide: float = 0.0         # keyed result: contact travel per stance, texels
    sink: float = 0.0          # keyed result: deepest point below y = 0, texels
    hover: float = 0.0         # keyed result: highest lowest point while it should be down, texels
    touchdown: float = 0.0     # keyed result: measured touchdown, fraction of the cycle
    duty: float = 0.0          # keyed result: measured share of the cycle on the ground
    compensation: tuple | None = None   # with body motion: largest extra (pitch, yaw, splay) degrees, travel texels


@dataclass
class Result:
    stride: float              # blocks per cycle
    seconds_per_block: float   # animation seconds per block walked: what the game's playback must give
    bob: tuple                 # the bob part's position y range, texels
    length: float = 0.0        # the animation's length, seconds
    legs: list = field(default_factory=list)
    warnings: list = field(default_factory=list)
    body: dict = field(default_factory=dict)   # with body motion: {name: (low, high)} as keyed

    def lines(self) -> list:
        out = [f"stride {self.stride:.3g} blocks per cycle; the game must play {self.seconds_per_block:.3g} "
               f"seconds of this animation per block walked",
               f"bob {self.bob[0]:+.2f}..{self.bob[1]:+.2f} texels"]
        if self.body:
            out.append("body " + ", ".join(f"{k} {lo:+.2f}..{hi:+.2f}{' deg' if k in ('roll', 'pitch', 'yaw') else ''}"
                                           for k, (lo, hi) in self.body.items()) + " (other lengths texels)")
        out.append(f"{'leg':<18} {'keys':>4} {'swing deg':>13} {'socket':>13} {'slide':>6} {'sink':>5} "
                   f"{'hover':>5} {'down at':>7} {'duty':>5}")
        for r in self.legs:
            out.append(f"{r.name:<18} {r.keys:>4} {r.swing[0]:>6.1f}..{r.swing[1]:<5.1f} "
                       f"{r.socket[0]:>+6.2f}..{r.socket[1]:<+5.2f} {r.slide:>6.2f} {r.sink:>5.2f} "
                       f"{r.hover:>5.2f} {r.touchdown:>7.3f} {r.duty:>5.2f}")
        if self.body:
            out.append("compensation for the body's motion, largest over the cycle: extra pitch, yaw and splay of "
                       "the leg in degrees, extra travel of its pivot in the socket in texels")
            out += [f"{r.name:<18} pitch {r.compensation[0]:>5.2f} yaw {r.compensation[1]:>5.2f} splay "
                    f"{r.compensation[2]:>5.2f} travel {r.compensation[3]:>5.2f}" for r in self.legs]
        return out + [f"warning: {w}" for w in self.warnings]


def cycle(leg_: Leg, touchdown: float, duty: float, stride: float, lift: float, phase):
    """Ideal hip angle (degrees), the pivot's offset y that keeps the lowest edge on the
    ground (texels), and the swing's lift on top of it, at cycle phases in [0, 1).

    Stance: the hip moves from S/2 behind to S/2 ahead of the flat-sole point at
    constant speed (S = stride * duty, the ground covered while the foot is down).
    Swing: a cubic from the last stance angle back to the first whose end slopes
    equal the stance's, so the angle has no kink at lift-off or touchdown; the pivot
    rises so the lowest edge follows lift * (1 - cos 2 pi s) / 2 above the ground.
    """
    span = stride * BLOCK * duty
    p = np.mod(np.asarray(phase, dtype=float) - touchdown, 1.0)
    stance = p < duty
    x = -span / 2 + span * np.where(stance, p, 0) / duty
    theta = leg_.stance_angle(x)
    a0, a1 = leg_.stance_angle(span / 2), leg_.stance_angle(-span / 2)     # lift-off and touchdown angles
    eps = 1e-4 * span
    rate = (leg_.stance_angle(-eps) - leg_.stance_angle(eps)) / (2 * eps) * span / duty   # deg per cycle
    s = np.where(stance, 0, (p - duty) / (1 - duty))
    m = rate * (1 - duty)                                                  # slope in swing units
    h00, h10, h01, h11 = 2 * s**3 - 3 * s**2 + 1, s**3 - 2 * s**2 + s, -2 * s**3 + 3 * s**2, s**3 - s**2
    swing = h00 * a0 + h10 * m + h01 * a1 + h11 * m
    theta = np.where(stance, theta, swing)
    raise_ = np.where(stance, 0, lift * (1 - np.cos(2 * np.pi * s)) / 2)
    return theta, leg_.hip_height(theta) - leg_.length, raise_


def fit_keys(times, values, events, tolerance: float) -> list:
    """Fewest linear keys (time, value) that stay within tolerance of the sampled curve.

    Starts from the cycle's ends and the given event times (contacts, where the curve
    has kinks) and adds the worst sample until every sample is within tolerance.
    Linear, because the game's catmull-rom clamps its neighbours at the first and last
    key instead of wrapping, which kinks a loop at its seam; stance angles are close to
    linear in time, so few keys are needed there. values may have one column per axis
    (n x 3), then tolerance may be one per axis.
    """
    n = len(times) - 1
    chosen = {0, n} | {int(round(e * n)) % n for e in events}
    columns = values.reshape(len(values), -1)          # several axes of one channel share their key times
    scale = np.broadcast_to(np.asarray(tolerance, dtype=float), columns.shape[1:])
    while True:
        idx = sorted(chosen)
        approx = np.stack([np.interp(times, times[idx], c[idx]) for c in columns.T], axis=1)
        err = (np.abs(approx - columns) * (scale.min() / scale)).max(axis=1)   # in units of the tightest axis
        worst = int(np.argmax(err))
        if err[worst] <= scale.min() or worst in chosen:
            return [(times[i], values[i]) for i in idx]
        chosen.add(worst)


def _ancestors(part: Part) -> set:
    out, p = set(), part.parent
    while isinstance(p, Part):
        out.add(p.name)
        p = p.parent
    return out


def stride_from_swing(leg_: Leg, duty: float, swing: float) -> float:
    """The stride (blocks per cycle) at which the leg turns `swing` degrees each way while
    its foot is down: half the sweep from touchdown to lift-off. The swing between steps
    overshoots that a little (see LegResult.swing)."""
    def half_sweep(span):
        touchdown, lift_off = leg_.stance_angle(np.array([-span / 2, span / 2]))
        return float(touchdown - lift_off) / 2

    low, high = 0.0, 4.0 * leg_.length
    if not 0 < swing < half_sweep(high):
        raise GaitError(f"walk: swing {swing} degrees is out of reach for leg '{leg_.name}'; give 5 to 45")
    for _ in range(60):
        mid = (low + high) / 2
        low, high = (mid, high) if half_sweep(mid) < swing else (low, mid)
    return (low + high) / 2 / (BLOCK * duty)


def _rotated_z(leg_: Leg, theta: float) -> tuple:
    """(lowest z, highest z) of the leg's boxes turned theta degrees about its pivot."""
    pivot = np.array(leg_.part.pivot, dtype=float)
    corners = np.array([(x, y, z) for b in leg_.part.boxes() for x in (b.from_[0], b.to[0])
                        for y in (b.from_[1], b.to[1]) for z in (b.from_[2], b.to[2])], dtype=float)
    z = ((corners - pivot) @ geometry.rotation(theta, 0, 0)[:3, :3].T)[:, 2] + pivot[2]
    return float(z.min()), float(z.max())


def _x_range(part: Part) -> tuple:
    boxes = part.boxes()
    return min(b.from_[0] for b in boxes), max(b.to[0] for b in boxes)


def _overlap_warnings(measured: dict, curves: dict) -> list:
    """Fore and hind leg of one side: the fore leg's backmost point against the hind leg's
    foremost point, each at its extreme angles (a conservative test: the two extremes need
    not come at the same moment)."""
    out = []
    for side in ("left", "right"):
        fore, hind = measured.get(f"fore_{side}"), measured.get(f"hind_{side}")
        if not fore or not hind:
            continue
        (f0, f1), (h0, h1) = _x_range(fore.part), _x_range(hind.part)
        if f1 <= h0 or h1 <= f0:
            continue
        back = max(_rotated_z(fore, a)[1] for a in (curves[f"fore_{side}"][0].min(), curves[f"fore_{side}"][0].max()))
        front = min(_rotated_z(hind, a)[0] for a in (curves[f"hind_{side}"][0].min(), curves[f"hind_{side}"][0].max()))
        if front < back:
            out.append(f"{fore.name} and {hind.name} overlap by up to {back - front:.2f} texels at the ends of "
                       "their swing: give a smaller swing or set the legs further apart")
    return out


def _socket(model, leg_: Leg):
    """(inset, part) of the box the leg's top sits in: how far the leg reaches into it, and its part."""
    mine = leg_.part.boxes()
    top = max(b.to[1] for b in mine)
    upper = [b for b in mine if b.to[1] == top]
    x0, x1 = min(b.from_[0] for b in upper), max(b.to[0] for b in upper)
    z0, z1 = min(b.from_[2] for b in upper), max(b.to[2] for b in upper)
    found = [(top - b.from_[1], b.parent) for b in model.boxes() if b not in mine
             and b.from_[0] < x1 and x0 < b.to[0] and b.from_[2] < z1 and z0 < b.to[2]
             and b.from_[1] <= top <= b.to[1]]
    return max(found, key=lambda f: f[0]) if found else (0, None)


# Legs under a moving body

_STILL = (np.zeros(3), np.zeros(3))


def local(part: Part, offset=_STILL) -> np.ndarray:
    """The part's own matrix for an animation offset (rotation degrees, position texels), as
    geometry.cube_matrices builds it: T(pivot + position) . R(rest + rotation) . T(-pivot).
    Offsets with one row per moment (n x 3) give a stack of matrices, here and in world()."""
    rot, pos = offset
    p = np.array(part.pivot or (0, 0, 0), dtype=float)
    return (geometry.translation(p + np.asarray(pos, dtype=float))
            @ geometry.rotations(np.array(part.rotation) + np.asarray(rot, dtype=float))
            @ geometry.translation(-p))


def world(part, offsets: dict) -> np.ndarray:
    """A builder part's matrix from rest to where offsets {name: (rotation, position)} put it,
    through its parents; the identity for None (the model's root)."""
    chain = []
    while isinstance(part, Part):
        chain.append(part)
        part = part.parent
    m = np.eye(4)
    for p in reversed(chain):
        m = m @ local(p, offsets.get(p.name, _STILL))
    return m


def euler(m) -> np.ndarray:
    """(x, y, z) degrees of the rotation in a matrix, in Blockbench's order R = Rz . Ry . Rx; a row for
    each matrix of a stack."""
    if m.ndim > 2:
        return np.array([euler(one) for one in m]).reshape(-1, 3)
    r = m[:3, :3].tolist()
    y = math.asin(max(-1.0, min(1.0, -r[2][0])))
    return np.degrees([math.atan2(r[2][1], r[2][2]), y, math.atan2(r[1][0], r[0][0])])


def _point(m, p) -> np.ndarray:
    return (m @ np.append(p, 1.0))[..., :3]


def stand(leg_: Leg, parent, target, ground_z: float = 0.0, guess=(0.0, 0.0)) -> tuple:
    """The leg standing on its sole's spot on the ground (its place at rest moved ground_z texels
    back), rolling over the sole's edges, tilted so that its pivot is straight above or below
    `target` (a point in the model, where the socket carries the pivot); the height the rigid
    leg cannot reach is left to its socket. parent: the world matrix of the leg's parent.

    Returns (tilt, rotation, position): the leg's tilt about x and z in the world (degrees) and
    its own rotation and position offset that pose it so."""
    tilt = _tilts(leg_, np.array([target], dtype=float), np.array([ground_z]), np.array([guess], dtype=float))
    rotation, position = _standing(leg_, parent, tilt, np.array([ground_z]))
    return tilt[0], rotation[0], position[0]


def _tilted(leg_: Leg, tilt, ground_z) -> np.ndarray:
    """The leg's matrices in the world, tilted (n x 2 degrees about x and z) over the edge or corner of its
    sole it then stands on: the heel when tipped forward (+x), the toe when back; the inner or outer side
    when tipped about z (+z lifts the +x side). ground_z: n numbers."""
    pivot = leg_.part.pivot
    n = len(tilt)
    tx, tz = tilt[:, 0], tilt[:, 1]
    side_x = np.where(tz >= 0, float(leg_.side[0]), float(leg_.side[1]))
    corner_y = float(pivot[1]) - leg_.length
    corner_z = float(pivot[2]) + ground_z + np.where(tx >= 0, leg_.heel, -leg_.toe)
    ax, az = np.radians(tx), np.radians(tz)
    cx, sx = np.cos(ax), np.sin(ax)
    cz, sz = np.cos(az), np.sin(az)
    m = np.zeros((n, 4, 4), dtype=float)
    m[:, 0, 0] = cz
    m[:, 0, 1] = -sz * cx
    m[:, 0, 2] = sz * sx
    m[:, 1, 0] = sz
    m[:, 1, 1] = cz * cx
    m[:, 1, 2] = -cz * sx
    m[:, 2, 1] = sx
    m[:, 2, 2] = cx
    m[:, 3, 3] = 1.0
    dx, dy, dz = -side_x, -corner_y, ground_z - corner_z
    m[:, 0, 3] = side_x + cz * dx - sz * cx * dy + sz * sx * dz
    m[:, 1, 3] = corner_y + sz * dx + cz * cx * dy - cz * sx * dz
    m[:, 2, 3] = corner_z + sx * dy + cx * dz
    return m


def _tilted_pivot_xz(leg_: Leg, tilt, ground_z, px: float, pz: float) -> np.ndarray:
    """_point(_tilted(leg_, tilt, ground_z), pivot)[:, [0, 2]] without building 4x4 matrices."""
    tx, tz = tilt[:, 0], tilt[:, 1]
    side_x = np.where(tz >= 0, float(leg_.side[0]), float(leg_.side[1]))
    edge_z = np.where(tx >= 0, leg_.heel, -leg_.toe)
    ax, az = np.radians(tx), np.radians(tz)
    cx, sx = np.cos(ax), np.sin(ax)
    cz, sz = np.cos(az), np.sin(az)
    dx = px - side_x
    dy = leg_.length
    dz = -edge_z
    out = np.empty((len(tilt), 2), dtype=float)
    out[:, 0] = side_x + cz * dx - sz * cx * dy + sz * sx * dz
    out[:, 1] = pz + ground_z + edge_z + sx * dy + cx * dz
    return out


def _tilts(leg_: Leg, targets, ground_z, guesses) -> np.ndarray:
    """stand()'s tilt for n legs at once, each solved by itself (Newton steps until it fits)."""
    px, pz = float(leg_.part.pivot[0]), float(leg_.part.pivot[2])
    targets_xz = targets[:, [0, 2]]

    def miss(t, i):
        return _tilted_pivot_xz(leg_, t, ground_z[i], px, pz) - targets_xz[i]

    t, h = guesses.copy(), 1e-4
    left = np.arange(len(t))
    steps = np.array([(h, 0.0), (0.0, h), (-h, 0.0), (0.0, -h)])
    for _ in range(30):
        r = miss(t[left], left)
        far = ~(np.abs(r).max(axis=1) < 1e-7)
        left, r = left[far], r[far]
        if not len(left):
            break
        around = miss((t[left][:, None] + steps).reshape(-1, 2), np.repeat(left, 4)).reshape(-1, 4, 2)
        jacobian = ((around[:, :2] - around[:, 2:]) / (2 * h)).swapaxes(1, 2)
        t[left] = t[left] - np.linalg.solve(jacobian, r[:, :, None])[:, :, 0]
    return t


def _standing(leg_: Leg, parents, tilts, ground_z) -> tuple:
    """(rotations, positions): the leg's own offsets that tilt it so in the world, under its parent's matrix."""
    pivot = np.array(leg_.part.pivot, dtype=float)
    own = np.linalg.inv(parents) @ _tilted(leg_, tilts, ground_z)
    return euler(own), _point(own, pivot) - pivot


def _evaluate(f, t) -> np.ndarray:
    """A number or a function of time on an array of times (element by element if it must)."""
    if not callable(f):
        return np.full_like(t, float(f))
    try:
        out = np.asarray(f(t), dtype=float)
        if out.shape == t.shape:
            return out
    except TypeError:
        pass
    return np.array([float(f(x)) for x in t])


def _side(*names) -> int:
    words = set("_".join(names).split("_"))
    return 1 if "right" in words else -1 if "left" in words else 0


def _harmonic(signals, phase, k: int = 1):
    """cos(2 pi k phase + a), the k-th harmonic of the first signal (sampled at phase) that has one."""
    for s in signals:
        c = np.sum(s[:-1] * np.exp(-2j * np.pi * k * phase[:-1]))
        if abs(c) > 1e-6 * len(phase):
            return np.cos(2 * np.pi * k * phase + np.angle(c))
    return np.zeros_like(phase)


def body_curves(body: BodyMotion, gait: dict, legs: dict, phase, length: float) -> dict:
    """{roll, pitch, yaw, heave, surge, sway}: the body's motion at the cycle's phases, a number's
    phase taken from the gait (body_motion)."""
    down = {r: np.mod(phase - td, 1.0) < duty for r, (td, duty) in gait.items()}
    fore = [r for r in gait if r.startswith("fore")]
    support = sum(_side(r, legs[r]) * down[r].astype(float) for r in gait)
    fore_support = sum(_side(r, legs[r]) * down[r].astype(float) for r in fore) if fore else support
    sideways = _harmonic([support, fore_support], phase)            # 1 when the right side carries most
    nose = _harmonic([fore_support, support], phase)                # 1 when the right fore foot is down
    falls = np.array([gait[r][0] for r in (fore or gait)])
    c = np.sum(np.exp(-4j * np.pi * falls))
    first = (-np.angle(c) / (4 * np.pi)) if abs(c) > 1e-6 else falls[0]
    loaded = 2 * np.pi * 2 * (phase - first - LOAD_DELAY)          # 0 just after each fore footfall
    default = {"roll": sideways, "sway": sideways, "yaw": -nose, "pitch": -np.cos(loaded),
               "heave": -np.cos(loaded), "surge": np.sin(loaded)}
    out = {}
    for name, unit in default.items():
        value = getattr(body, name)
        out[name] = _evaluate(value, phase * length) if callable(value) else float(value) * unit
        if abs(out[name][0] - out[name][-1]) > 1e-3:
            raise GaitError(f"walk: body {name} ends at {out[name][-1]:.3g}, not at its start {out[name][0]:.3g}; "
                            f"a function of time must repeat every {length:g} s")
    return out


def _played(keys, times) -> np.ndarray:
    """What the game plays from linear keys [(time, (x, y, z))] at the given times."""
    frames = [_Key(t, "linear", [tuple(v)]) for t, v in keys]
    return geometry.channel_values(frames, times)


def _rounded(v) -> tuple:
    return tuple(round(float(x), 3) + 0.0 for x in v)


def _moving_walk(model, animation, gait, legs, measured, curves, bob, bob_curve, body, stride, lift, phase, times,
                 events, tolerance):
    """walk() for a body that moves more than the bob: keys the body, then each leg solved
    against the body as the game plays it. Returns (leg results, warnings, body ranges)."""
    length = animation.length
    carrier = model.part(bob)
    motion = body_curves(body, gait, legs, phase, length)
    reach = max(np.linalg.norm(np.array(measured[r].part.pivot, dtype=float) - np.array(carrier.pivot, dtype=float))
                + measured[r].length for r in gait)
    rotation = np.stack([motion["pitch"], motion["yaw"], motion["roll"]], axis=1)
    position = np.stack([motion["sway"], bob_curve + motion["heave"], motion["surge"]], axis=1)
    rot_keys = [(round(t, 4), _rounded(v)) for t, v in
                fit_keys(times, rotation, events, tolerance / (math.radians(1) * reach))]
    pos_keys = [(round(t, 4), _rounded(v)) for t, v in fit_keys(times, position, events, tolerance)]
    turns = any(np.abs(rotation).max(axis=0) > 0)
    for t, v in pos_keys:
        animation.key(bob, "position", t, v, "linear")
    if turns:
        for t, v in rot_keys:
            animation.key(bob, "rotation", t, v, "linear")
    played_rot = _played(rot_keys, times) if turns else np.zeros((len(times), 3))
    played_pos = _played(pos_keys, times)

    def body_at(ph):
        """(moving, bob only) offsets of the carrier at phases between the samples."""
        t = ph % 1.0 * length
        r = np.stack([np.interp(t, times, played_rot[:, a]) for a in range(3)], axis=1)
        p = np.stack([np.interp(t, times, played_pos[:, a]) for a in range(3)], axis=1)
        return {bob: (r, p)}, {bob: bobbing(np.interp(t, times, bob_curve))}

    def bobbing(y):
        return np.zeros((len(y), 3)), np.stack([np.zeros(len(y)), y, np.zeros(len(y))], axis=1)

    body_all = {bob: (played_rot, played_pos)}, {bob: bobbing(bob_curve)}
    results, warnings, finals = [], [], {}
    for role in gait:
        lg = measured[role]
        touchdown, duty = gait[role]
        inset, socket = _socket(model, lg)
        pivot = np.array(lg.part.pivot, dtype=float)
        hangs = bob in _ancestors(lg.part)

        def carried(ph, offsets, theta, ground, raise_):
            """At phases ph, a row each: (the leg's rotation and position carried by the body, the pivot's target
            where the socket carries it, the parent's matrix, the sole's ground z)."""
            full, still = offsets
            none = np.zeros(len(ph))
            down = ground + raise_ - (np.interp(ph % 1 * length, times, bob_curve) if hangs else 0)
            today = local(lg.part, (np.stack([theta, none, none], axis=1), np.stack([none, down, none], axis=1)))
            parent = world(lg.part.parent, full)
            moved = world(socket, full) @ np.linalg.inv(world(socket, still)) @ world(lg.part.parent, still) @ today
            own = np.linalg.inv(parent) @ moved
            p = np.mod(ph - touchdown, 1.0)
            span = stride * BLOCK * duty
            return (np.concatenate([euler(own), _point(own, pivot) - pivot], axis=1), _point(moved, pivot),
                    np.broadcast_to(parent, own.shape), -span / 2 + span * np.minimum(p, duty) / duty)

        def correction(c, target, parent, ground_z, theta):
            """What standing still on the ground adds to carried()'s rows."""
            tilt = _tilts(lg, target, ground_z, np.stack([theta, np.zeros(len(theta))], axis=1))
            return np.concatenate(_standing(lg, parent, tilt, ground_z), axis=1) - c

        p_all = np.mod(phase - touchdown, 1.0)
        rows = carried(phase, body_all, *curves[role])
        carried_all, corr = rows[0], np.zeros((len(phase), 6))
        stance = p_all < duty
        corr[stance] = correction(*(row[stance] for row in rows), curves[role][0][stance])
        # Between steps the correction goes over smoothly from lift-off to the next touchdown.
        dp = 1e-3
        lift_off, touch = touchdown + duty, touchdown
        ends = np.array([lift_off, lift_off - dp, touch, touch + dp])
        # one phase at a time: numpy's vector functions may round the last digit differently in an array
        leg_at = [np.concatenate(v) for v in zip(*(cycle(lg, touchdown, duty, stride, lift, ends[i:i + 1])
                                                   for i in range(4)))]
        c0, before, c1, after = correction(*carried(ends, body_at(ends), *leg_at), leg_at[0])
        m0 = (c0 - before) / dp * (1 - duty)
        m1 = (after - c1) / dp * (1 - duty)
        swinging = p_all >= duty
        s = ((p_all[swinging] - duty) / (1 - duty))[:, None]
        corr[swinging] = ((2 * s**3 - 3 * s**2 + 1) * c0 + (s**3 - 2 * s**2 + s) * m0
                          + (-2 * s**3 + 3 * s**2) * c1 + (s**3 - s**2) * m1)
        final = carried_all + corr
        finals[role] = final

        full = body_all[0]
        moved = world(lg.part.parent, full) @ local(lg.part, (final[:, :3], final[:, 3:]))
        drop = max(0.0, -float((_point(np.linalg.inv(world(socket, full)) @ moved, pivot) - pivot)[:, 1].min()))
        if drop > inset + 1e-6:
            warnings.append(f"{lg.name} leaves its socket downward by up to {drop:.2f} texels, more than its inset "
                            f"of {inset} into {socket.name if socket else 'the body'}: a gap shows; set the leg "
                            "deeper, give less heave or pitch, or a smaller swing")
        extra = np.abs(corr[:, :3]).max(axis=0)
        travel = float(np.linalg.norm(corr[:, 3:], axis=1).max())
        if max(extra[1], extra[2]) > SPLAY_LIMIT:
            warnings.append(f"{lg.name} leans or twists up to {max(extra[1], extra[2]):.1f} degrees under the body to "
                            f"keep its foot planted (over {SPLAY_LIMIT:g}): give less roll, yaw or sway")
        if travel > TRAVEL_LIMIT:
            warnings.append(f"{lg.name}'s pivot travels up to {travel:.2f} texels in its socket to keep its foot "
                            f"planted (over {TRAVEL_LIMIT:g}): give less heave, pitch, roll or surge")

        # The leg follows the body's keys: keys at the same times, or the body's kinks show at the foot.
        kinks = sorted(set(events) | {t / length for t, _ in rot_keys + pos_keys})
        rad = math.radians(1) * math.hypot(lg.length, max(lg.heel, lg.toe))
        rot = fit_keys(times, final[:, :3], kinks, tolerance / rad)
        pos = fit_keys(times, final[:, 3:], kinks, tolerance)
        for t, v in rot:
            animation.key(lg.name, "rotation", round(t, 4), _rounded(v), "linear")
        for t, v in pos:
            animation.key(lg.name, "position", round(t, 4), _rounded(v), "linear")
        results.append(LegResult(lg.name, len(rot) + len(pos), (float(final[:, 0].min()), float(final[:, 0].max())),
                                 (float(final[:, 4].min()), float(final[:, 4].max())),
                                 compensation=(float(extra[0]), float(extra[1]), float(extra[2]), travel)))
    ranges = {k: (float(v.min()), float(v.max())) for k, v in motion.items() if np.abs(v).max() > 0}
    return results, warnings + _overlap_warnings(measured, {r: (finals[r][:, 0],) for r in gait}), ranges


def walk(model, animation, gait: dict = WALK, swing: float | None = None, stride: float | None = None,
         legs: dict | None = None, lift: float = 1.0, bob: str | None = "body", tolerance: float = 0.05,
         body: BodyMotion | None = None) -> Result:
    """Key a walk cycle for the legs into a builder animation and check the keyed result.

    gait: {role: (touchdown, duty)}; legs: {role: part name}, by default from the part
    names (roles()). Give exactly one of swing and stride: swing is the hip angle in
    degrees each way at touchdown and lift-off of the longest leg (the largest pivot
    height; shorter legs swing more), from which the stride follows; stride is blocks
    walked per cycle. lift: foot lift mid-swing in texels. bob: a part that carries the
    legs' common up and down (None: each leg moves alone). tolerance: the largest error
    of a key fit, in texels at the foot. body: the bob part's motion on top of the bob
    (body_motion()); the legs are then solved under it and keyed on all three axes.

    Writes rotation x and position y for each leg and position y for the bob part (with body
    motion: rotation and position x, y, z of each, rotation of the bob part only if it turns),
    all linear, keys at the cycle's ends equal so it loops.
    """
    if (swing is None) == (stride is None):
        raise GaitError("walk: give exactly one of swing= (degrees each way) and stride= (blocks per cycle)")
    moving = body is not None and not body.still()
    if moving and not bob:
        raise GaitError("walk: body motion needs the part that carries it: bob='body'")
    legs = legs or roles(model)
    missing = sorted(set(gait) - set(legs))
    if missing:
        raise GaitError(f"walk: no leg for {', '.join(missing)}. Pass legs={{role: part name}}; found {legs}")
    for role, (touchdown, duty) in gait.items():
        if not 0 < duty < 1 or not 0 <= touchdown < 1:
            raise GaitError(f"walk: {role} has touchdown {touchdown} and duty {duty}; both are fractions of the "
                            "cycle, touchdown in [0, 1) and duty in (0, 1)")
    names = [legs[r] for r in gait] + ([bob] if bob else [])
    taken = sorted({part for part, channel, _ in animation.keys if part in names and
                    (channel == "position" or (channel == "rotation" and (part != bob or moving)))})
    if taken:
        raise GaitError(f"walk: animation '{animation.name}' already has keys for {', '.join(taken)}. "
                        "Start from an empty walk")
    length = animation.length
    phase = np.linspace(0, 1, SAMPLES + 1)
    times = phase * length
    measured = {r: leg(model, legs[r]) for r in gait}
    if swing is not None:
        longest = max(gait, key=lambda r: measured[r].length)
        stride = stride_from_swing(measured[longest], gait[longest][1], swing)
    curves = {r: cycle(measured[r], *gait[r], stride, lift, phase) for r in gait}
    # The body carries the legs' common height change (not the swing lift, which is each leg's own).
    bob_curve = np.mean([curves[r][1] for r in gait], axis=0) if bob else np.zeros_like(phase)
    events = sorted({e for td, d in gait.values() for e in (td, (td + d) % 1)})
    if moving:
        results, warnings, ranges = _moving_walk(model, animation, gait, legs, measured, curves, bob, bob_curve, body,
                                                 stride, lift, phase, times, events, tolerance)
        result = Result(stride, length / stride, (float(bob_curve.min()), float(bob_curve.max())), length, results,
                        warnings, ranges)
        contacts(model, animation.name, {legs[r]: gait[r] for r in gait}, stride, result)
        return result
    if bob:
        for t, v in fit_keys(times, bob_curve, events, tolerance):
            animation.key(bob, "position", round(t, 4), (0, round(v, 3), 0), "linear")

    results, warnings = [], _overlap_warnings(measured, curves)
    for role in gait:
        lg = measured[role]
        theta, ground, raise_ = curves[role]
        offset = ground + raise_
        if bob and bob in _ancestors(lg.part):
            offset = offset - bob_curve
        inset, socket = _socket(model, lg)
        carried = bob and socket is not None and (socket.name == bob or bob in _ancestors(socket))
        drop = -float(np.min(ground + raise_ - (bob_curve if carried else 0)))
        if drop > inset + 1e-6:
            warnings.append(f"{lg.name} leaves its socket downward by up to {drop:.2f} texels, more than its inset "
                            f"of {inset} into {socket.name if socket else 'the body'}: a gap shows; set the leg "
                            "deeper, give a smaller swing, or bob=None")
        touchdown, duty = gait[role]
        mine = [touchdown, (touchdown + duty) % 1]
        rad = math.radians(1) * math.hypot(lg.length, max(lg.heel, lg.toe))   # texels at the foot per degree
        rot = fit_keys(times, theta, mine, tolerance / rad)
        pos = fit_keys(times, offset, events if bob else mine, tolerance)
        for t, v in rot:
            animation.key(lg.name, "rotation", round(t, 4), (round(v, 3), 0, 0), "linear")
        for t, v in pos:
            animation.key(lg.name, "position", round(t, 4), (0, round(v, 3), 0), "linear")
        results.append(LegResult(lg.name, len(rot) + len(pos), (float(theta.min()), float(theta.max())),
                                 (float(offset.min()), float(offset.max()))))
    result = Result(stride, length / stride, (float(bob_curve.min()), float(bob_curve.max())), length, results,
                    warnings)
    contacts(model, animation.name, {legs[r]: gait[r] for r in gait}, stride, result)
    return result


def _cube_names(bb, part: str) -> set:
    """Names of the cubes in a group of a read model and in the groups inside it."""
    group = next((g for g in bb.groups() if g.name == part), None)
    if group is None:
        raise GaitError(f"the model has no part '{part}'")
    out, todo = set(), [group]
    while todo:
        for item in todo.pop().children:
            if isinstance(item, bbmodel.Group):
                todo.append(item)
            else:
                out.add(item.name)
    return out


def _leg_frames(bb, anim, parts) -> tuple:
    """(times, {part: frames x points x 3}): the legs' corners as the game poses them, SAMPLES frames."""
    times = np.linspace(0, anim.length, SAMPLES, endpoint=False)
    cubes = {p: _cube_names(bb, p) for p in parts}
    wanted = set().union(*cubes.values())
    pts = {p: [] for p in parts}
    for cube, m in geometry.cube_matrices(bb, geometry.stacked_poses(anim, times)):
        if cube.name in wanted:
            rest = np.concatenate([np.c_[q.points, np.ones(4)] for q in geometry.cube_quads(cube)])   # 24 x 4
            placed = np.broadcast_to((rest @ m.swapaxes(-1, -2))[..., :3], (len(times), 24, 3))
            for p, names in cubes.items():
                if cube.name in names:
                    pts[p].append(placed)
    return times, {p: np.concatenate(v, axis=1) for p, v in pts.items()}


def _read(model, animation_name: str) -> tuple:
    """(read model, its animation) from a builder Model or a model read from a file."""
    bb = model.read() if hasattr(model, "read") else model
    anim = next((a for a in bb.animations if a.name == animation_name or a.name.endswith("." + animation_name)),
                None)
    if anim is None:
        raise GaitError(f"the model has no animation '{animation_name}'")
    return bb, anim


def measured_gait(model, animation_name: str, parts) -> dict:
    """{part: (touchdown, duty)} read from a keyed walk, for a walk whose gait table is not at
    hand: a foot is taken as down in the longest run of frames in which its lowest corner
    moves backwards under the body (the hip passing over it), the part of the cycle in which
    a planted foot must hold still on the ground."""
    bb, anim = _read(model, animation_name)
    _, frames = _leg_frames(bb, anim, parts)
    return {p: _down_run(f) for p, f in frames.items()}


def read_stride(model, animation_name: str, parts) -> float:
    """Blocks per cycle, read from a keyed walk: per leg, the backward travel of its lowest corner over
    the run of frames in which it moves backwards (as _down_run finds it), divided by that run's share
    of the cycle; the median over the legs, to three decimals. A planted foot moves back under the
    body exactly as fast as the ground goes by, so this is the stride the clip was made for."""
    bb, anim = _read(model, animation_name)
    _, legs = _leg_frames(bb, anim, parts)
    strides = []
    for frames in legs.values():
        travel, first, run = _planted(frames)
        if run:
            strides.append(travel[(first + np.arange(run)) % len(frames)].sum() * SAMPLES / run / BLOCK)
    return round(float(np.median(strides)), 3)


def _down_run(frames) -> tuple:
    """(touchdown, duty) of one leg's frames (frames x points x 3, in the body's frame), see _planted."""
    _, first, run = _planted(frames)
    return first / SAMPLES, run / SAMPLES


def _planted(frames) -> tuple:
    """(backward travel of the lowest corner per frame, start and length of the run in which the foot is planted).

    That is the run of frames in which the lowest corner moves backwards the farthest. Not the longest one: a leg that
    folds a lot in a fast gait has another, slow one while its hoof is tucked up."""
    low = frames[:, :, 1].argmin(axis=1)
    rows = np.arange(len(frames))
    travel = frames[(rows + 1) % len(frames), low, 2] - frames[rows, low, 2]
    best, left = (0.0, 0, 0), travel > 0
    while left.any():
        first, run = _longest_run(left)
        frame = (first + np.arange(run)) % len(frames)
        best = max(best, (travel[frame].sum(), first, run), key=lambda r: r[0])
        left = left.copy()
        left[frame] = False
    return travel, best[1], best[2]


def contacts(model, animation_name: str, gait_by_part: dict, stride: float, result: Result | None = None) -> dict:
    """Check a keyed walk as the game plays it: pose the model at SAMPLES frames while the
    ground moves back under it at stride per cycle, and per leg report

    slide: horizontal travel of the contact (the lowest corner, followed from frame to
    frame) summed over the frames the gait table says the foot is down, per stance;
    sink: how far the leg's lowest point goes below y = 0 at any time;
    hover: how high the lowest point is at most while the foot should be down;
    touchdown and duty: the start and length of the longest run of frames in which the lowest
    corner moves backwards under the body (as measured_gait reads them).
    model: a builder Model or a model read from a file. Returns {part: LegResult}; fills
    result.legs when given.
    """
    bb, anim = _read(model, animation_name)
    times, legs = _leg_frames(bb, anim, gait_by_part)
    speed = stride * BLOCK / anim.length                       # texels of ground per animation second
    by_name = {r.name: r for r in (result.legs if result else [])}
    out = {}
    for p, (touchdown, duty) in gait_by_part.items():
        frames = legs[p]                                       # frames x points x 3
        r = by_name.get(p) or LegResult(p, 0, (0, 0), (0, 0))
        r.touchdown, r.duty = _down_run(frames)
        frames[:, :, 2] -= speed * times[:, None]              # world z: the body walks towards -z
        low = frames[:, :, 1].min(axis=1)
        phase = times / anim.length
        down = np.mod(phase - touchdown, 1.0) < duty
        slide = 0.0
        for i in range(SAMPLES):
            j = (i + 1) % SAMPLES
            if down[i] and down[j]:
                k = int(np.argmin(frames[i, :, 1]))
                dz = frames[j, k, 2] - frames[i, k, 2] + (-stride * BLOCK if j == 0 else 0)
                slide += abs(dz)
        r.slide, r.sink = slide, max(0.0, -float(low.min()))
        r.hover = float(low[down].max())
        out[p] = r
    return out


def _longest_run(flags) -> tuple:
    """(start, length) of the longest run of True in a looping sequence; (0, n) if all are True."""
    n = len(flags)
    if flags.all():
        return 0, n
    start = int(np.flatnonzero(~flags)[0]) + 1         # begin just after a False, so no run wraps
    best, i = (0, 0), 0
    while i < n:
        j = i
        while j < n and flags[(start + j) % n]:
            j += 1
        if j - i > best[1]:
            best = ((start + i) % n, j - i)
        i = j + 1
    return best


def follow(animation, part: str, source: str, lag: float, scale, channel: str = "rotation",
           source_channel: str | None = None, source_axis: str | None = None) -> None:
    """Key `part` to repeat `source`'s channel later and smaller: a passive part (head
    counter-bob, tail, ears). lag in seconds (wraps on a loop); scale a number or (x, y, z),
    negative to oppose. source_channel defaults to channel; source_axis ('x', 'y' or 'z')
    feeds that one source axis to every axis of the part, e.g. a head's rotation x from the
    body's position y: scale=(-4, 0, 0), source_axis="y", in degrees per texel. On a loop the part follows
    the source's swing about its average over the cycle, so a bob that never goes below 0
    does not tilt the head for good."""
    source_channel = source_channel or channel
    keys = [(t, v, interp) for (p, c, t), (v, interp) in animation.keys.items() if p == source and c == source_channel]
    if not keys:
        raise GaitError(f"follow: '{source}' has no {source_channel} keys in '{animation.name}'. Key it first")
    if any(p == part and c == channel for p, c, _ in animation.keys):
        raise GaitError(f"follow: '{part}' already has {channel} keys in '{animation.name}'")
    k = np.array(scale if isinstance(scale, (tuple, list)) else (scale,) * 3, dtype=float)
    length = animation.length
    keys.sort()
    frames = [_Key(t, i, [tuple(float(x) for x in v)]) for t, v, i in keys]

    wrap = animation.loop == "loop"
    centre = np.zeros(3)
    if wrap:
        centre = np.mean(geometry.channel_values(frames, np.linspace(0, length, SAMPLES, endpoint=False)), axis=0)

    def value(t):
        v = geometry._channel_value(frames, t) - centre          # the game's own sampling of the source
        return (v["xyz".index(source_axis)] if source_axis else v) * k

    def interp_at(t):
        return next((i for kt, _, i in keys if kt >= t), keys[-1][2])

    shifted = {}
    for t, _, _ in keys:
        s = (t + lag) % length if wrap else t + lag
        if 0 <= s <= length:
            shifted[round(s, 4)] = (value(t), interp_at(t))
    for edge in (0.0, length):
        if edge not in shifted:
            src = (edge - lag) % length if wrap else max(0.0, edge - lag)
            shifted[edge] = (value(src), interp_at(src))
    for t in sorted(shifted):
        v, interp = shifted[t]
        animation.key(part, channel, t, tuple(round(float(x), 3) + 0.0 for x in v), interp)


@dataclass
class _Key:                    # the shape geometry's sampler reads (bbmodel.Keyframe's fields)
    time: float
    interpolation: str
    points: list
