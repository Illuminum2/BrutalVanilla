"""Animations as poses and formulas, keyed to what the game plays (docs/mobs/animating.md).

    from brutalvanilla.animate import Pose, REST, Timeline, curve, rot, wave

    crouch = Pose(body=rot(-4), head=rot(3))
    reared = Pose(body=rot(62), head=rot(-42))
    rear = Timeline(model.animation("rear", 3, "once"))
    rear.at(0, REST).at(0.15, crouch, ease="in_out").at(0.7, reared, ease="out").hold(until=2.25)
    rear.at(3, REST, ease="in_out")
    rear.write()
    curve(model.animation("sway", 4, "loop"), "head", "rotation", y=wave(4, 4))

A pose gives each part a rotation, position and scale relative to its rest;
parts it does not name are at rest. A timeline and a curve are intended
functions of time; the game can only play linear and catmull-rom keys, so
they are sampled into keys until what the game plays (the renderer's own
sampler, geometry._channel_value) is within a tolerance of the intended
function everywhere, and the largest difference left is reported.
"""
import bisect
import functools
import importlib.util
import math
import sys
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image

from . import bbmodel, gait, geometry, measure, render
from .build import BuildError, CHANNELS, Part

TOLERANCE = {"rotation": 0.5, "position": 0.05, "scale": 0.002}   # degrees, texels, fraction
UNITS = {"rotation": " deg", "position": " texels", "scale": ""}
REST_VALUE = {"rotation": 0.0, "position": 0.0, "scale": 1.0}
PER_SECOND = 240               # intended curves are sampled this densely (and at least MIN_SAMPLES times)
MIN_SAMPLES = 400
GROUND = 1e-3                  # texels: a timeline with ground=True moves nothing for less than this
SEAM = 10                      # a loop's seam may kink by at most tolerance per 1/SEAM second, per second


# Poses

@dataclass(frozen=True)
class Move:
    """One part's offset from rest: rotation (degrees), position (texels), scale (factors). about:
    the point (in the model at rest, texels) the rotation turns about instead of the part's pivot."""
    rotation: tuple = (0.0, 0.0, 0.0)
    position: tuple = (0.0, 0.0, 0.0)
    scale: tuple = (1.0, 1.0, 1.0)
    about: tuple | None = None

    def __add__(self, other: "Move") -> "Move":
        return Move(tuple(a + b for a, b in zip(self.rotation, other.rotation)),
                    tuple(a + b for a, b in zip(self.position, other.position)),
                    tuple(a * b for a, b in zip(self.scale, other.scale)),
                    _same_about(self.about, other.about))

    def channel(self, name: str) -> tuple:
        return getattr(self, name)

    def mirrored(self) -> "Move":
        """Reflected left to right: rotation (x, -y, -z), position (-x, y, z), as build.mirror does."""
        (rx, ry, rz), (px, py, pz) = self.rotation, self.position
        about = None if self.about is None else (-self.about[0], self.about[1], self.about[2])
        return Move((rx, -ry, -rz), (-px, py, pz), self.scale, about)

    def turn_offset(self, pivot, rest=(0, 0, 0), rotation=None) -> np.ndarray:
        """The position that makes the rotation turn about `about` instead of the pivot:
        (I - R_turn)(about - pivot), R_turn the rotation added to the rest rotation."""
        if self.about is None:
            return np.zeros(3)
        r = self.rotation if rotation is None else rotation
        turn = geometry.rotation(*(np.add(rest, r)))[:3, :3] @ geometry.rotation(*rest)[:3, :3].T
        arm = np.subtract(self.about, pivot)
        return arm - turn @ arm


def _same_about(a, b):
    if a is not None and b is not None and tuple(a) != tuple(b):
        raise BuildError(f"two moves turn one part about different points, {a} and {b}; give one")
    return a if a is not None else b


def rot(x=0.0, y=0.0, z=0.0, about=None) -> Move:
    """A rotation in degrees; about=(x, y, z) turns it about that point of the model (at rest)
    instead of the part's pivot: the body rearing about its hind hips. Blends between poses keep
    the point in place all the way, not only at the poses."""
    return Move(rotation=(float(x), float(y), float(z)),
                about=None if about is None else tuple(float(a) for a in about))


def pos(x=0.0, y=0.0, z=0.0) -> Move:
    return Move(position=(float(x), float(y), float(z)))


def scale(x=1.0, y=None, z=None) -> Move:
    """scale(1.03) is uniform; scale(1.03, 1.01, 1) per axis."""
    return Move(scale=(float(x), float(x if y is None else y), float(x if z is None else z)))


def _swap_side(name: str) -> str:
    for a, b in (("_right", "_left"), ("_left", "_right")):
        if name.endswith(a):
            return name[: -len(a)] + b
    return name


class Pose:
    """Parts at an offset from rest: Pose(body=rot(62), head=rot(-42) + pos(0, 1, 0)).
    A plain (x, y, z) is a rotation. Parts not named are at rest."""

    def __init__(self, **parts):
        self.parts = {}
        for name, move in parts.items():
            if isinstance(move, (tuple, list)):
                move = rot(*move)
            if not isinstance(move, Move):
                raise BuildError(f"Pose({name}=...): give rot(...), pos(...), scale(...) or their sum")
            self.parts[name] = move

    def __repr__(self):
        return f"Pose({', '.join(f'{k}={v}' for k, v in self.parts.items())})"

    def __eq__(self, other):
        return isinstance(other, Pose) and self.parts == other.parts

    def move(self, part: str) -> Move:
        return self.parts.get(part, Move())

    def __or__(self, other: "Pose") -> "Pose":
        """Both poses' parts; where both name a part, the right one's."""
        return Pose(**{**self.parts, **other.parts})

    def mirrored(self) -> "Pose":
        """The pose reflected left to right: _left and _right parts swap, the signs that mirror flip."""
        return Pose(**{_swap_side(name): move.mirrored() for name, move in self.parts.items()})

    def blend(self, other: "Pose", amount: float) -> "Pose":
        """amount 0 is this pose, 1 the other; every channel in between, linearly."""
        out = {}
        for name in {**self.parts, **other.parts}:
            a, b = self.move(name), other.move(name)
            out[name] = Move(*(tuple(x + (y - x) * amount for x, y in zip(a.channel(c), b.channel(c)))
                               for c in CHANNELS), _same_about(a.about, b.about))
        return Pose(**out)

    def offsets(self, model=None) -> dict:
        """{part: (rotation, position, scale)} as geometry.posed_quads takes them; a rotation about
        a point needs the model (builder or read) for the part's pivot."""
        out = {}
        for name, m in self.parts.items():
            rotation, position, size = (np.array(m.channel(c), dtype=float) for c in CHANNELS)
            if m.about is not None:
                if model is None:
                    raise BuildError(f"pose: '{name}' turns about a point; pass the model to offsets()")
                position = position + m.turn_offset(*_pivot(model, name))
            out[name] = (rotation, position, size)
        return out


REST = Pose()


def _pivot(model, name: str) -> tuple:
    """(pivot, rest rotation) of a part of a builder Model or a group of a read model."""
    if hasattr(model, "part"):
        part = model.part(name)
        return part.pivot, part.rotation
    group = next((g for g in model.groups() if g.name == name), None)
    if group is None:
        raise BuildError(f"the model has no part '{name}'")
    return group.origin, group.rotation


# Eases: s in [0, 1] -> progress, 0 at the start and 1 at the end.

def _back_out(c: float, s):
    return 1 + (c + 1) * (s - 1) ** 3 + c * (s - 1) ** 2


def _back_constant(amount: float) -> float:
    """The back-out constant whose curve peaks at 1 + amount."""
    low, high, s = 0.0, 20.0, np.linspace(0, 1, 2001)
    for _ in range(60):
        mid = (low + high) / 2
        low, high = (mid, high) if _back_out(mid, s).max() - 1 < amount else (low, mid)
    return (low + high) / 2


def easing(name: str, amount: float = 0.1):
    """The ease called `name` as a function of s (numpy arrays welcome).

    linear: s. in: 1 - cos(pi s / 2), starts slow. out: sin(pi s / 2), ends slow.
    in_out: (1 - cos(pi s)) / 2. overshoot: back-out, 1 + (c + 1)(s - 1)^3 + c (s - 1)^2,
    which passes the target by `amount` of the move and comes back. settle: arrives fast
    and wobbles, 1 - exp(-d s) cos(2.5 pi s) with d = -2.5 ln(amount): at the target by
    s = 0.2, past it by `amount` at 0.4, short of it by amount^2 at 0.8, exactly on it at 1.
    """
    if name == "linear":
        return lambda s: s
    if name == "in":
        return lambda s: 1 - np.cos(np.pi * s / 2)
    if name == "out":
        return lambda s: np.sin(np.pi * s / 2)
    if name == "in_out":
        return lambda s: (1 - np.cos(np.pi * s)) / 2
    if name == "overshoot":
        c = _back_constant(amount)
        return lambda s: _back_out(c, s)
    if name == "settle":
        d = -2.5 * math.log(amount)
        return lambda s: 1 - np.exp(-d * s) * np.cos(2.5 * np.pi * s)
    raise BuildError(f"ease {name!r}: use one of linear, in, out, in_out, overshoot, settle")


# Formulas of time

class Curve:
    """A function of time in seconds that adds, subtracts and scales: 1.015 + wave(0.015, 2)."""

    def __init__(self, f):
        self.f = f

    def __call__(self, t):
        return self.f(t)

    def __add__(self, other):
        return Curve(lambda t: self(t) + _call(other, t))

    __radd__ = __add__

    def __sub__(self, other):
        return Curve(lambda t: self(t) - _call(other, t))

    def __rsub__(self, other):
        return Curve(lambda t: _call(other, t) - self(t))

    def __mul__(self, k):
        return Curve(lambda t: self(t) * _call(k, t))

    __rmul__ = __mul__

    def __neg__(self):
        return Curve(lambda t: -self(t))


def _call(f, t):
    """A number, or a function of time evaluated on an array (element by element if it must)."""
    if not callable(f):
        return np.full_like(t, float(f))
    try:
        out = np.asarray(f(t), dtype=float)
        if out.shape == t.shape:
            return out
    except TypeError:
        pass
    return np.array([float(f(x)) for x in t])


def wave(amplitude: float, period: float, phase: float = 0.0) -> Curve:
    """amplitude * sin(2 pi (t / period + phase)); phase in fractions of a period (0.25 starts at the top)."""
    return Curve(lambda t: amplitude * np.sin(2 * np.pi * (t / period + phase)))


def twitch(at: float, amount: float, length: float = 0.3) -> Curve:
    """A flick that starts at `at`: up to `amount` in the first fifth of `length`, a small
    rebound past rest, back at rest with no kink at at + length; 0 outside."""
    s = np.linspace(0, 1, 2001)
    peak = (np.sin(2 * np.pi * s) * (1 - s) ** 2).max()

    def f(t):
        u = np.clip((t - at) / length, 0, 1)
        return amount * np.sin(2 * np.pi * u) * (1 - u) ** 2 / peak
    return Curve(f)


def between(f, start: float, end: float, fade: float = 0.15) -> Curve:
    """f faded in over `fade` seconds from start and out over `fade` seconds to end; 0 outside."""
    def window(t):
        up = np.clip((t - start) / fade, 0, 1)
        down = np.clip((end - t) / fade, 0, 1)
        return (1 - np.cos(np.pi * up)) / 2 * (1 - np.cos(np.pi * down)) / 2
    return Curve(lambda t: _call(f, t) * window(t))


# Fitting keys to an intended function, checked with the game's sampler

@dataclass
class Fit:
    """One channel as keyed: what the game plays from the keys against what was intended."""
    part: str
    channel: str
    keys: int
    interpolation: str         # of the keys between the ends ("linear" or "catmullrom")
    error: float               # largest difference over the animation, in the channel's unit
    seam: float | None         # a loop's slope difference across its seam (unit per second); None if not a loop

    def __str__(self):
        unit = UNITS[self.channel]
        seam = "" if self.seam is None else f", seam kink {self.seam:.2g}{unit}/s"
        return (f"{self.part} {self.channel}: {self.keys} {self.interpolation} keys, plays within "
                f"{self.error:.2g}{unit} of the intended curve{seam}")


def _play(times, values, cat, t):
    """geometry._channel_value for many times at once (tested equal to it)."""
    n = len(times)
    has_cat = bool(cat.any())
    if n == 3 and not has_cat:
        t0, t1, t2 = times[0], times[1], times[2]
        v0, v1, v2 = values[0], values[1], values[2]
        d01, d12 = t1 - t0, t2 - t1
        a0 = np.clip((t - t0) / d01, 0.0, 1.0) if d01 > 0 else np.zeros_like(t)
        a1 = np.clip((t - t1) / d12, 0.0, 1.0) if d12 > 0 else np.zeros_like(t)
        return np.where((t <= t1)[:, None],
                        v0 + (v1 - v0) * a0[:, None],
                        v1 + (v2 - v1) * a1[:, None])
    i = np.clip(np.searchsorted(times, t, side="left") - 1, 0, n - 1)
    j = np.minimum(n - 1, i + 1)
    ti = times[i]
    span = times[j] - ti
    alpha = np.where(j != i, np.clip((t - ti) / np.where(span > 0, span, 1.0), 0.0, 1.0), 0.0)[:, None]
    p1, p2 = values[i], values[j]
    out = p1 + (p2 - p1) * alpha
    if has_cat:
        c = cat[j]
        if c.any():
            p0, p3 = values[np.maximum(0, i - 1)], values[np.minimum(n - 1, j + 1)]
            out[c] = geometry.catmull_rom(alpha[c], p0[c], p1[c], p2[c], p3[c])
    return out


def _slope_gap(f, length: float) -> float:
    """|slope just after 0 - slope just before the end| of a sampled function f(times)."""
    h = 1e-4 * length
    v = f(np.array([0.0, h, length - h, length]))
    return float(np.abs((v[1] - v[0]) / h - (v[3] - v[2]) / h).max())


def _keys(sample_t, target, idx, interpolation, loop):
    times, values = sample_t[idx], np.round(target[idx], 3) + 0.0
    if loop:
        values[-1] = values[0]
    cat = np.full(len(idx), interpolation == "catmullrom")
    if loop and interpolation == "catmullrom" and len(idx) > 2:
        # The game's catmull-rom clamps its neighbours at the first and last key, which halves
        # the slope there: the two segments at a loop's seam are linear (and short, see _fit).
        cat[1] = cat[-1] = False
    return times, values, cat


def _fit(sample_t, target, events, tolerance, loop, interpolation, enough=math.inf) -> list:
    """Sample indices to key so that the keys play within tolerance of target at every sample.

    Linear: start from the ends and events and add the worst sample until all are within
    tolerance. Catmull-rom: split each stretch between events into equal pieces (the game's
    catmull-rom assumes evenly spaced keys) and split further where the error is too large.
    On a loop both also shorten the segments at the seam until its kink is under SEAM times
    the tolerance per second. A linear fit stops once it has more than `enough` keys.
    """
    n = len(sample_t) - 1
    anchors = sorted({0, n} | set(events))
    chosen, pieces = set(anchors), [1] * (len(anchors) - 1)
    intended_gap = _slope_gap(lambda t: np.array([np.interp(t, sample_t, target[:, a]) for a in range(3)]).T,
                              sample_t[-1]) if loop else 0.0
    if interpolation == "linear":
        ends = _keys(sample_t, target, np.arange(n + 1), interpolation, loop)[1]     # what a key at each sample holds
    split = None                                     # linear: the stretch (key, new key, key) the last key split
    while True:
        if interpolation == "catmullrom":
            chosen = set(anchors) | {int(round(a + (b - a) * k / m)) for a, b, m in zip(anchors, anchors[1:], pieces)
                                     for k in range(1, m)}
        idx = sorted(chosen)
        if len(idx) > enough:
            return idx
        if split:                                    # the other stretches play as before
            s0, s1, s2 = split
            a, mid, b = s0 + 1, s1 + 1, s2 + 1
            t0, t1, t2 = sample_t[s0], sample_t[s1], sample_t[s2]
            v0, v1, v2 = ends[s0], ends[s1], ends[s2]
            alpha_l = ((sample_t[a:mid] - t0) / (t1 - t0))[:, None]
            err[a:mid] = np.abs(v0 + (v1 - v0) * alpha_l - target[a:mid]).max(axis=1)
            if mid < b:
                alpha_r = ((sample_t[mid:b] - t1) / (t2 - t1))[:, None]
                err[mid:b] = np.abs(v1 + (v2 - v1) * alpha_r - target[mid:b]).max(axis=1)
        else:
            times, values, cat = _keys(sample_t, target, idx, interpolation, loop)
            err = np.abs(_play(times, values, cat, sample_t) - target).max(axis=1)
        if interpolation == "linear":
            worst = int(np.argmax(err))
            if err[worst] > tolerance and worst not in chosen:
                k = bisect.bisect(idx, worst)
                split = [idx[k - 1], worst, idx[k]]
                chosen.add(worst)
                continue
            if split:
                split = None
                times, values, cat = _keys(sample_t, target, idx, interpolation, loop)
        else:
            grow = [i for i, (a, b) in enumerate(zip(anchors, anchors[1:]))
                    if err[a:b + 1].max() > tolerance and pieces[i] < b - a]
            if grow:
                for i in grow:
                    pieces[i] = min(anchors[i + 1] - anchors[i], pieces[i] + max(1, pieces[i] // 2))
                continue
        if loop and len(idx) > 2:
            gap = _slope_gap(lambda t: _play(times, values, cat, t), sample_t[-1]) - intended_gap
            if gap > tolerance * SEAM:
                if interpolation == "linear":
                    new = {(idx[0] + idx[1]) // 2, (idx[-2] + idx[-1]) // 2} - chosen
                    if new:
                        chosen |= new
                        continue
                elif pieces[0] < anchors[1] - anchors[0] or pieces[-1] < anchors[-1] - anchors[-2]:
                    pieces[0] = min(anchors[1] - anchors[0], pieces[0] + 1)
                    pieces[-1] = min(anchors[-1] - anchors[-2], pieces[-1] + 1)
                    continue
        return idx


def _verify(part, channel, frames, f, length, loop) -> Fit:
    """What the game plays from frames (sorted _Key) against f, with the renderer's own sampler,
    at 4 times the fitting density and offset from its samples; for a loop also the seam."""
    t = np.linspace(0, length, 4 * max(MIN_SAMPLES, int(round(length * PER_SECOND))) + 1)
    t = np.clip(t + (t[1] - t[0]) / 3, 0, length)
    played = geometry.channel_values(frames, t)
    error = float(np.abs(played - f(t)).max())
    seam = None
    if loop:
        seam = max(0.0, _slope_gap(lambda x: geometry.channel_values(frames, x), length)
                   - _slope_gap(f, length))
    inner = {k.interpolation for k in frames[1:-1]} or {frames[-1].interpolation}
    return Fit(part, channel, len(frames), "catmullrom" if "catmullrom" in inner else "linear", error, seam)


@functools.lru_cache(maxsize=2048)
def _solve_channel(length: float, loop: bool, n: int, tolerance: float, event_idx: tuple,
                   target_bytes: bytes, verify_bytes: bytes, seam_bytes: bytes) -> tuple:
    """Pure curve-fit and verification result cached across identical curves (e.g. forms/variants)."""
    sample_t = np.linspace(0, length, n + 1)
    target = np.frombuffer(target_bytes, dtype=np.float64).reshape(n + 1, 3)
    verify_t = np.linspace(0, length, 4 * n + 1)
    verify_t = np.clip(verify_t + (verify_t[1] - verify_t[0]) / 3, 0, length)
    verify_target = np.frombuffer(verify_bytes, dtype=np.float64).reshape(len(verify_t), 3)
    intended_seam = None
    if loop:
        h = 1e-4 * length
        sv = np.frombuffer(seam_bytes, dtype=np.float64).reshape(4, 3)
        intended_seam = float(np.abs((sv[1] - sv[0]) / h - (sv[3] - sv[2]) / h).max())
    goal = tolerance
    for _ in range(8):
        smooth = _fit(sample_t, target, event_idx, goal, loop, "catmullrom")
        fits = [(_fit(sample_t, target, event_idx, goal, loop, "linear", len(smooth)), "linear"), (smooth, "catmullrom")]
        idx, interpolation = min(fits, key=lambda fit: len(fit[0]))
        times, values, cat = _keys(sample_t, target, idx, interpolation, loop)
        frames = [_Key(round(float(t), 4), "catmullrom" if c else "linear", [tuple(float(x) for x in v)])
                  for t, v, c in zip(times, values, cat)]
        played = geometry.channel_values(frames, verify_t)
        error = float(np.abs(played - verify_target).max())
        seam = None
        if loop:
            seam = max(0.0, _slope_gap(lambda x: geometry.channel_values(frames, x), length) - intended_seam)
        inner = {k.interpolation for k in frames[1:-1]} or {frames[-1].interpolation}
        fit_interp = "catmullrom" if "catmullrom" in inner else "linear"
        if error <= tolerance and (seam is None or seam <= tolerance * SEAM):
            break
        goal *= 0.7
    packed = tuple((k.time, k.interpolation, k.points[0]) for k in frames)
    return packed, (len(frames), fit_interp, error, seam)


def _write(animation, part, channel, f, events, tolerance) -> Fit:
    """Key f(times) -> (n, 3) into the animation: the fewer keys of a linear and a catmull-rom
    fit, tightened until the renderer's sampler plays them within tolerance of f."""
    if any(p == part and c == channel for p, c, _ in animation.keys):
        raise BuildError(f"animation '{animation.name}': '{part}' already has {channel} keys. Give each part's "
                         "channel one source: a timeline, a curve or .key()")
    length, loop = animation.length, animation.loop == "loop"
    n = max(MIN_SAMPLES, int(round(length * PER_SECOND)))
    sample_t = np.linspace(0, length, n + 1)
    target = np.ascontiguousarray(f(sample_t), dtype=np.float64)
    if loop and np.abs(target[0] - target[-1]).max() > tolerance:
        raise BuildError(f"animation '{animation.name}' loops but {part} {channel} ends at "
                         f"{np.round(target[-1], 3).tolist()}, not at its start {np.round(target[0], 3).tolist()}. "
                         "Make every period divide the length")
    event_idx = tuple(sorted({int(round(e / length * n)) for e in events if 0 <= e <= length}))
    verify_t = np.linspace(0, length, 4 * n + 1)
    verify_t = np.clip(verify_t + (verify_t[1] - verify_t[0]) / 3, 0, length)
    verify_target = np.ascontiguousarray(f(verify_t), dtype=np.float64)
    if loop:
        h = 1e-4 * length
        seam_target = np.ascontiguousarray(f(np.array([0.0, h, length - h, length])), dtype=np.float64)
        seam_bytes = seam_target.tobytes()
    else:
        seam_bytes = b""
    packed, (count, fit_interp, error, seam) = _solve_channel(
        length, loop, n, float(tolerance), event_idx, target.tobytes(), verify_target.tobytes(), seam_bytes)
    for time, interp, value in packed:
        animation.key(part, channel, time, value, interp)
    return Fit(part, channel, count, fit_interp, error, seam)


def check(animation, part: str, channel: str, f) -> Fit:
    """What the game plays from the keys of part's channel against f(times) -> (n, 3): the
    largest difference and, for a loop, the slope difference across the seam."""
    frames = sorted((_Key(t, i, [tuple(float(x) for x in v)]) for (p, c, t), (v, i) in animation.keys.items()
                     if p == part and c == channel), key=lambda k: k.time)
    return _verify(part, channel, frames, f, animation.length, animation.loop == "loop")


@dataclass
class _Key:                    # the shape geometry's sampler reads (bbmodel.Keyframe's fields)
    time: float
    interpolation: str
    points: list


def curve(animation, part: str, channel: str, x=None, y=None, z=None, tolerance: float | None = None) -> Fit:
    """Key one channel of a part from formulas of time in seconds, one per axis (a number or a
    function; an axis left out stays at rest): curve(sway, "head", "rotation", y=wave(4, 4))."""
    if channel not in CHANNELS:
        raise BuildError(f"curve: channel must be one of {', '.join(CHANNELS)}")
    axes = [REST_VALUE[channel] if a is None else a for a in (x, y, z)]
    return _write(animation, part, channel, lambda t: np.stack([_call(a, t) for a in axes], axis=1), [],
                  TOLERANCE[channel] if tolerance is None else tolerance)


def own_scale(animation, part: str, x=None, y=None, z=None, tolerance: float | None = None) -> list:
    """Scale a part's own boxes only: its scale from formulas (as curve), and on each part hanging
    from it the inverse scale and the position that keeps its pivot where it was, so that legs,
    head and the rest keep their size and place (breathing: own_scale(breathe, "body", x=1.012 +
    wave(0.012, 2))). Exact for child parts without a rest rotation. Returns one Fit per channel."""
    axes = [1.0 if a is None else a for a in (x, y, z)]
    builder = animation.model.part(part)
    fits = [curve(animation, part, "scale", *axes, tolerance=tolerance)]
    for child in (c for c in builder.children if isinstance(c, Part)):
        arm = np.subtract(child.pivot, builder.pivot)
        inverse = [lambda t, a=a: 1 / _call(a, t) for a in axes]
        fits.append(curve(animation, child.name, "scale", *inverse, tolerance=tolerance))
        shift = [lambda t, a=a, d=d: (1 / _call(a, t) - 1) * d for a, d in zip(axes, arm)]
        fits.append(curve(animation, child.name, "position", *shift))
    return fits


def _rotations(angles) -> np.ndarray:
    """geometry.rotation for each row of angles (n, 3) in degrees: (n, 3, 3)."""
    out = np.repeat(np.eye(3)[None], len(angles), axis=0)
    for axis in (2, 1, 0):
        a = np.radians(angles[:, axis])
        m = np.repeat(np.eye(3)[None], len(angles), axis=0)
        i, j = [(1, 2), (2, 0), (0, 1)][axis]
        m[:, i, i], m[:, i, j], m[:, j, i], m[:, j, j] = np.cos(a), -np.sin(a), np.sin(a), np.cos(a)
        out = out @ m
    return out


class Timeline:
    """Poses at times: rear.at(0, REST).at(0.7, reared, ease="out", lag={"tail": 0.15}).hold(until=2.25).

    Each at() is reached from the previous one with its ease; lag delays a part's
    arrival (and, through hold, its departure) by seconds. add() layers a formula on
    top of a part's channel. write() keys it all and returns one Fit per channel.
    planted: leg parts whose feet stay on their spot on the ground while the body moves
    (gait.stand at every sample, against the body as the game plays it); their own poses
    are then only a starting point.
    ground: nothing solid sinks into the ground on the way between the poses. Where the body's
    side (every part but the legs) would, the whole mob is lifted, so it rolls over its own
    edges; where a leg would, the leg is drawn up into its parent (the bent knee of a leg that
    is one box). Flat boxes (hair, fins) and the parts named in loose are left out. `lifted`
    then holds the most each was moved, in texels: {"mob": ..., "<leg>": ...}.
    """

    def __init__(self, animation, tolerance: dict | None = None, planted=(), ground: bool = False, loose=()):
        self.animation = animation
        self.tolerance = {**TOLERANCE, **(tolerance or {})}
        self.stops = []                          # (time, pose, ease function, lag)
        self.extra = {}                          # (part, channel) -> [functions giving (n, 3)]
        self.planted = tuple(planted)
        self.ground, self.loose = ground, tuple(loose)
        self.lifted = {}

    def at(self, time: float, pose: Pose, ease: str = "in_out", amount: float = 0.1, lag: dict | None = None):
        call = f"timeline '{self.animation.name}'.at({time!r})"
        if not isinstance(pose, Pose):
            raise BuildError(f"{call}: give a Pose")
        if self.stops and time <= self.stops[-1][0]:
            raise BuildError(f"{call}: times must rise; the last was {self.stops[-1][0]:g}")
        lag = dict(lag or {})
        for part, delay in lag.items():
            if not 0 <= time + delay <= self.animation.length:
                raise BuildError(f"{call}: '{part}' lagged by {delay:g} s arrives at {time + delay:g} s, "
                                 f"outside the animation's 0..{self.animation.length:g} s")
        self.stops.append((float(time), pose, easing(ease, amount), lag))
        return self

    def hold(self, until: float, lag: dict | None = None):
        """Stay in the last pose until `until` (each part's lag kept unless lag is given)."""
        if not self.stops:
            raise BuildError(f"timeline '{self.animation.name}'.hold: put a pose first with at()")
        _, pose, _, last_lag = self.stops[-1]
        return self.at(until, pose, "linear", lag=last_lag if lag is None else lag)

    def add(self, part: str, channel: str, x=None, y=None, z=None):
        """Layer formulas of time on top of the part's channel (axes left out add nothing)."""
        axes = [0.0 if a is None else a for a in (x, y, z)]
        self.extra.setdefault((part, channel), []).append(lambda t: np.stack([_call(a, t) for a in axes], axis=1))
        return self

    def _blended(self, part: str, values: list):
        """f(times) -> (n, 3) blending values (one per pose) with the poses' eases and the part's lag."""
        stops = [(t + lag.get(part, 0.0), np.array(v, dtype=float), e) for (t, _, e, lag), v in zip(self.stops, values)]
        for (a, _, _), (b, _, _) in zip(stops, stops[1:]):
            if b <= a:
                raise BuildError(f"timeline '{self.animation.name}': with its lag, '{part}' would arrive at "
                                 f"{b:g} s before leaving at {a:g} s. Shorten the lag")
        times = np.array([s[0] for s in stops])

        def f(t):
            t = np.asarray(t, dtype=float)
            out = np.repeat(stops[0][1][None], len(t), axis=0)
            k = np.searchsorted(times, t, side="left")
            for i in range(1, len(stops)):
                (t0, v0, _), (t1, v1, e) = stops[i - 1], stops[i]
                m = k == i
                s = (t[m] - t0) / (t1 - t0)
                out[m] = v0 + (v1 - v0) * np.asarray(e(s), dtype=float)[:, None]
            out[t >= times[-1]] = stops[-1][1]
            return out
        return f, [s[0] for s in stops]

    def _turns_about(self, part: str) -> bool:
        return any(p.move(part).about is not None for _, p, _, _ in self.stops)

    def function(self, part: str, channel: str):
        """The intended curve of part's channel: f(times) -> (n, 3)."""
        base, events = self._blended(part, [p.move(part).channel(channel) for _, p, _, _ in self.stops])
        extra = self.extra.get((part, channel), [])
        turn = None
        if channel == "position" and self._turns_about(part):
            # A turn about a point: the pivot moves round it as the rotation (eased, lagged, with
            # what add() puts on it) goes, so the point stays where it is all the way.
            pivot, rest = (np.array(v, dtype=float) for v in _pivot(self.animation.model, part))
            rotation, _ = self.function(part, "rotation")
            # A pose without a point turns about the nearest pose's point (before it, else after it).
            points = [p.move(part).about for _, p, _, _ in self.stops]
            known = [a for a in points if a is not None]
            arms, last = [], known[0]
            for a in points:
                last = a if a is not None else last
                arms.append(np.subtract(last, pivot))
            arm, _ = self._blended(part, arms)

            back = geometry.rotation(*rest)[:3, :3].T

            def turn(t):                             # Move.turn_offset at every time
                turns = geometry.rotations(rest + rotation(t))[:, :3, :3] @ back
                arms = arm(t) + pivot - pivot
                return arms - (turns @ arms[:, :, None])[:, :, 0]

        def f(t):
            out = base(t)
            for g in extra:
                out = out + g(t)
            return out + turn(np.asarray(t, dtype=float)) if turn else out
        return f, events

    def write(self) -> list:
        """Key every part and channel the poses and add() touch; one Fit per channel."""
        if not self.stops:
            raise BuildError(f"timeline '{self.animation.name}': it has no poses. Add them with at()")
        moved = {}
        for _, pose, _, _ in self.stops:
            for part, move in pose.parts.items():
                for c in CHANNELS:
                    if move.channel(c) != Move().channel(c) or (c == "position" and move.about is not None):
                        moved.setdefault((part, c), None)
        for key in self.extra:
            moved.setdefault(key, None)
        functions = {(part, channel): self.function(part, channel) for part, channel in moved
                     if part not in self.planted or channel == "scale"}
        if self.ground:
            self._keep_above_ground(functions)
        fits = [_write(self.animation, part, channel, f, events, self.tolerance[channel])
                for (part, channel), (f, events) in functions.items()]
        for leg in self.planted:
            fits += self._plant(leg)
        return fits

    def _keep_above_ground(self, functions: dict) -> None:
        """Add to functions {(part, channel): (f, events)} what keeps the solid boxes on or above y = 0
        at every sample: a lift on every top-level part's position, and on each leg that would still
        sink a move up, in its parent's frame."""
        model, anim = self.animation.model, self.animation
        n = max(MIN_SAMPLES, int(round(anim.length * PER_SECOND)))
        t = np.linspace(0, anim.length, n + 1)
        moves = {key: f(t) for key, (f, _) in functions.items() if key[1] != "scale"}
        still = np.zeros((len(t), 3))
        legs = set(gait.roles(model).values())
        lowest = {}                               # None (the body's side) or a leg -> its lowest y per sample
        parents = {}                              # leg -> its parent's rotation in the world per sample

        def walk(part, turn, shift, leg, loose):
            rest = np.array(part.rotation, dtype=float)
            own = _rotations(rest + moves.get((part.name, "rotation"), still))
            pivot = np.array(part.pivot or (0, 0, 0), dtype=float)
            moved = pivot + moves.get((part.name, "position"), still) - own @ pivot
            if leg is None and part.name in legs:
                leg, parents[part.name] = part.name, turn
            loose = loose or part.name in self.loose or part.name in self.planted
            shift = (turn @ moved[:, :, None])[:, :, 0] + shift
            turn = turn @ own
            for child in part.children:
                if isinstance(child, Part):
                    walk(child, turn, shift, leg, loose)
                elif not loose and all(child.size):
                    corners = np.array([[(child.from_[0], child.to[0])[i], (child.from_[1], child.to[1])[j],
                                         (child.from_[2], child.to[2])[k]] for i in (0, 1) for j in (0, 1) for k in (0, 1)],
                                       dtype=float)
                    low = (corners @ turn[:, 1, :].T).min(axis=0) + shift[:, 1]
                    lowest[leg] = np.minimum(lowest[leg], low) if leg in lowest else low

        for top in model.parts:
            walk(top, np.repeat(np.eye(3)[None], len(t), axis=0), still, None, False)

        events = sorted({s[0] for s in self.stops})

        def add(part, delta):
            f, at = functions.get((part, "position"), (lambda x: np.zeros((len(x), 3)), events))
            functions[(part, "position")] = (lambda x: f(x) + np.stack(
                [np.interp(x, t, delta[:, axis]) for axis in range(3)], axis=1), at)

        lift = np.maximum(0.0, -lowest[None]) if None in lowest else np.zeros(len(t))
        self.lifted = {"mob": float(lift.max())}
        if lift.max() > GROUND:
            for top in model.parts:
                add(top.name, np.outer(lift, (0.0, 1.0, 0.0)))
        for leg in sorted(k for k in lowest if k is not None):
            up = np.maximum(0.0, -(lowest[leg] + lift))
            self.lifted[leg] = float(up.max())
            if up.max() > GROUND:
                add(leg, up[:, None] * parents[leg][:, 1, :])        # straight up in the world, in the parent's frame

    def _plant(self, name: str) -> list:
        """Key a planted leg: at every sample its sole stands on its spot at rest (gait.stand),
        the leg tilted under where the body, as its keys play, carries the leg's pivot."""
        model, anim = self.animation.model, self.animation
        leg = gait.leg(model, name)
        chain, p = [], leg.part.parent
        while isinstance(p, Part):
            chain.append(p.name)
            p = p.parent
        n = max(MIN_SAMPLES, int(round(anim.length * PER_SECOND)))
        t = np.linspace(0, anim.length, n + 1)
        keyed = {}
        for (part, channel, time), (v, interp) in anim.keys.items():
            if part in chain and channel in ("rotation", "position"):
                keyed.setdefault((part, channel), []).append(_Key(time, interp, [tuple(float(x) for x in v)]))
        played = {k: geometry.channel_values(frames, t) for k, frames in keyed.items()}
        own = {c: self.function(name, c)[0](t) for c in ("rotation", "position")}
        still = np.zeros((len(t), 3))
        parents = gait.world(leg.part.parent, {part: tuple(played.get((part, c), still) for c in ("rotation", "position"))
                                               for part in chain})
        targets = gait._point(parents @ gait.local(leg.part, (own["rotation"], own["position"])), leg.part.pivot)
        ground = np.zeros(len(t))
        tilts = gait._tilts(leg, targets, ground, np.zeros((len(t), 2)))
        out = np.concatenate(gait._standing(leg, parents, tilts, ground), axis=1)
        events = sorted({s[0] for s in self.stops})
        return [_write(anim, name, c, lambda x, a=out[:, k:k + 3]: np.stack(
                    [np.interp(x, t, a[:, j]) for j in range(3)], axis=1), events, self.tolerance[c])
                for c, k in (("rotation", 0), ("position", 3))]


# Poses in a mob's script, for preview and measure

def load_poses(script) -> dict:
    """The POSES dict of a mob's build.py: {name: Pose}; empty when the script has none.
    Imported as run_script does it: its sibling modules (texture.py) loaded fresh."""
    script = Path(script).resolve()
    folder = script.parent
    local = {p.stem for p in folder.glob("*.py")} | {p.parent.name for p in folder.glob("*/__init__.py")}
    ours = lambda name: name.split(".")[0] in local
    saved = {name: sys.modules.pop(name) for name in list(sys.modules) if ours(name)}
    sys.path.insert(0, str(folder))
    try:
        spec = importlib.util.spec_from_file_location(f"_poses_{folder.name}", script)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
    finally:
        sys.path.remove(str(folder))
        for name in [n for n in sys.modules if ours(n)]:
            del sys.modules[name]
        sys.modules.update(saved)
    poses = getattr(module, "POSES", {})
    if not isinstance(poses, dict) or not all(isinstance(p, Pose) for p in poses.values()):
        raise BuildError(f"{script.name}: POSES must be a dict of name -> Pose")
    return poses


def render_pose(model, mob_id: str, name: str, pose: Pose, view: str | None = None):
    """A still of the pose: one named view (640 x 480), or all six views of render.VIEWS in a 3 x 2 sheet."""
    offsets = pose.offsets(model)
    if view is not None:
        yaw, pitch = render.VIEWS[view]
        return Image.fromarray(render.camera_view(model, mob_id, yaw, pitch, offsets=offsets,
                                                  label=f"pose {name} - {view}").rgb)
    cells = [render.camera_view(model, mob_id, *render.VIEWS[v], size=(400, 300), offsets=offsets,
                                label=f"pose {name} - {v}").rgb for v in render.VIEWS]
    h, w = cells[0].shape[:2]
    sheet = Image.new("RGB", (3 * w, 2 * h))
    for i, cell in enumerate(cells):
        sheet.paste(Image.fromarray(cell), ((i % 3) * w, (i // 3) * h))
    return sheet


def _corners(quads) -> dict:
    """{cube: unique corner points} from posed quads."""
    out = {}
    for q in quads:
        out.setdefault(id(q.cube), (q.cube, []))[1].append(q.points)
    return {k: (c, np.unique(np.round(np.concatenate(p), 6), axis=0)) for k, (c, p) in out.items()}


def _axes(points) -> list:
    """The edge directions of a (possibly flat) box from its corners, and their normal."""
    d = points[1:] - points[0]
    d = d[np.argsort(np.linalg.norm(d, axis=1))]
    edges = []
    for v in d:
        n = np.linalg.norm(v)
        if n > 1e-9 and all(np.linalg.norm(np.cross(v / n, e)) > 1e-6 for e in edges):
            edges.append(v / n)
        if len(edges) == 2:
            break
    return edges + [np.cross(*edges)] if len(edges) == 2 else edges


def penetration(a, b) -> float:
    """How deep two boxes (corner arrays) overlap, in texels: the smallest overlap of their
    projections on the separating axes; 0 when they touch, below 0 when apart. A flat box (a
    plane) has no thickness to overlap with, so for it: how deep its deepest point lies inside
    the other box (as joints measures it)."""
    a, b = (np.unique(np.round(x, 9), axis=0) for x in (a, b))
    ea, eb = _axes(a), _axes(b)
    depth = math.inf
    for axis in ea + eb + [np.cross(x, y) for x in ea for y in eb]:
        n = np.linalg.norm(axis)
        if n < 1e-6:
            continue
        pa, pb = a @ (axis / n), b @ (axis / n)
        depth = min(depth, min(pa.max(), pb.max()) - max(pa.min(), pb.min()))
    for plane, box, axes in ((a, b, eb), (b, a, ea)):
        if depth >= 0 and len(plane) == 4 and len(box) == 8:
            depth = max(0.0, _deepest(plane, box, axes))
    return float(depth)


def _deepest(plane, box, axes) -> float:
    """The largest distance from a point of the plane (four corners) inside the box to the box's
    nearest face; at most 0 when no point of it is inside."""
    p0 = plane[0]
    edges = sorted(plane[1:] - p0, key=np.linalg.norm)[:2]
    s = np.linspace(0, 1, 25)
    points = (p0 + s[:, None, None] * edges[0] + s[None, :, None] * edges[1]).reshape(-1, 3)
    inside = np.full(len(points), np.inf)
    for axis in axes:
        proj, ends = points @ axis, box @ axis
        inside = np.minimum(inside, np.minimum(proj - ends.min(), ends.max() - proj))
    return float(inside.max())


def pose_report(model, name: str, pose: Pose) -> list:
    """Numbers to check a pose: what it turns, how low each leg and the whole model reach, and
    the boxes of different parts that sink into each other more than at rest."""
    rest, posed = geometry.posed_quads(model), geometry.posed_quads(model, pose.offsets(model))
    groups = {g.name: g for g in model.groups()}
    unknown = sorted(set(pose.parts) - set(groups))
    lines = [f"pose {name}: offsets from rest (rotation degrees, position texels, scale)"]
    if unknown:
        lines.append(f"  not parts of the model (ignored): {', '.join(unknown)}")
    for part, move in pose.parts.items():
        if part in groups:
            lines.append(f"  {part:<20} rotation {measure._vec(move.rotation)}"
                         + (f"  position {measure._vec(move.position)}" if any(move.position) else "")
                         + (f"  scale {measure._vec(move.scale)}" if move.scale != (1, 1, 1) else ""))
    pts = np.concatenate([q.points for q in posed])
    lines.append(f"lowest point y {measure._n(pts[:, 1].min())} (ground 0), highest {measure._n(pts[:, 1].max())}")
    for g in measure.legs(model):
        ids = {id(c) for c in measure._subtree_cubes(g)}
        low = min(q.points[:, 1].min() for q in posed if id(q.cube) in ids)
        state = "on the ground" if abs(low) < 0.05 else "below the ground" if low < 0 else "lifted"
        lines.append(f"  {g.name:<20} lowest y {measure._n(low)}: {state}")
    owner = {id(c): g.name for g in model.groups() for c in g.children if isinstance(c, bbmodel.Cube)}
    at_rest, now = _corners(rest), _corners(posed)
    keys = sorted(now, key=lambda k: now[k][0].name)
    joints, clashes = [], []
    for i, a in enumerate(keys):
        for b in keys[i + 1:]:
            if owner.get(a) == owner.get(b):
                continue
            before = penetration(at_rest[a][1], at_rest[b][1])
            grown = max(0.0, penetration(now[a][1], now[b][1])) - max(0.0, before)
            if grown > 0.5:
                line = (f"  {now[a][0].name} ({owner.get(a)}) and {now[b][0].name} ({owner.get(b)}): "
                        f"{measure._n(grown)} texels deeper than at rest")
                (joints if before > -1e-6 else clashes).append(line)
    lines.append("through each other: boxes of different parts, apart at rest, now overlapping by over 0.5 texel: "
                 + ("none" if not clashes else ""))
    lines += clashes
    lines.append("at joints: boxes that touch at rest, now sunk over 0.5 texel deeper (a turning joint does "
                 "this; look when it is large): " + ("none" if not joints else ""))
    return lines + joints
