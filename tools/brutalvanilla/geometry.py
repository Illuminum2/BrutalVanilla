"""Box-UV faces, poses and animation sampling, in Blockbench coordinates.

Blockbench coordinates: x is the mob's right, y up, z back (the mob faces -z),
one unit is one texel. The game's model space is x' = -x, y' = 24 - y, z' = z,
a half turn about z, so rotations keep their handedness.
"""
import math
from dataclasses import dataclass

import numpy as np

from . import bbmodel

FACES = ("north", "east", "south", "west", "up", "down")


@dataclass
class Quad:
    cube: object           # the bbmodel.Cube
    face: str              # Blockbench face name
    points: np.ndarray     # 4 x 3 corners in Blockbench coordinates
    uvs: np.ndarray        # 4 x 2 texture coordinates in texels, matching points
    rect: tuple            # (u0, v0, u1, v1) the face's rectangle on the texture, u0 <= u1, v0 <= v1
    normal: np.ndarray     # outward unit normal


def face_rects(cube) -> dict:
    """The texture rectangle (u0, v0, u1, v1) each face of a box-UV cube takes.

    Box UV unfolds the cube from its offset (u, v) with size w x h x d:

        row v .. v+d:        [ d ][ up w ][ down w ]
        row v+d .. v+d+h:    [ east d ][ north w ][ west d ][ south w ]

    east and west are the cube's own +x and -x sides (the mob's right and
    left). This is the game's ModelPart.Cube layout; its DOWN/UP/WEST/EAST
    are Blockbench's up/down/east/west because the game flips x and y.
    """
    u, v = cube.uv_offset
    w, h, d = cube.size
    return {
        "up": (u + d, v, u + d + w, v + d),
        "down": (u + d + w, v, u + d + 2 * w, v + d),
        "east": (u, v + d, u + d, v + d + h),
        "north": (u + d, v + d, u + d + w, v + d + h),
        "west": (u + d + w, v + d, u + 2 * d + w, v + d + h),
        "south": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def cube_quads(cube) -> list:
    """The six faces of a cube at rest, with the game's corner-to-UV assignment.

    Mirrors ModelPart.Cube and ModelPart.Polygon: the corners are built in game
    space (mirror swaps min x and max x, so the texture flips and east/west
    trade places), each polygon's four corners get (u1,v0) (u0,v0) (u0,v1)
    (u1,v1) of its rectangle, then the corners go back to Blockbench space.
    """
    w, h, d = cube.size
    g = cube.inflate
    x0, y0, z0 = -cube.to[0] - g, 24 - cube.to[1] - g, cube.from_[2] - g
    x1, y1, z1 = -cube.from_[0] + g, 24 - cube.from_[1] + g, cube.to[2] + g
    if cube.mirror:
        x0, x1 = x1, x0
    t0, t1, t2, t3 = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    l0, l1, l2, l3 = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    u, v = cube.uv_offset
    us = (u, u + d, u + d + w, u + d + 2 * w, u + 2 * d + w, u + 2 * d + 2 * w)
    vs = (v, v + d, v + d + h)
    # (game face, corners, u0, v0, u1, v1, Blockbench face, outward normal in Blockbench space)
    polys = (
        ("down", (l1, l0, t0, t1), us[1], vs[0], us[2], vs[1], "up", (0, 1, 0)),
        ("up", (t2, t3, l3, l2), us[2], vs[1], us[3], vs[0], "down", (0, -1, 0)),
        ("west", (t0, l0, l3, t3), us[0], vs[1], us[1], vs[2], "east", (1, 0, 0)),
        ("north", (t1, t0, t3, t2), us[1], vs[1], us[2], vs[2], "north", (0, 0, -1)),
        ("east", (l1, t1, t2, l2), us[2], vs[1], us[4], vs[2], "west", (-1, 0, 0)),
        ("south", (l0, l1, l2, l3), us[4], vs[1], us[5], vs[2], "south", (0, 0, 1)),
    )
    quads = []
    for _, corners, a0, b0, a1, b1, bb_face, normal in polys:
        uvs = [(a1, b0), (a0, b0), (a0, b1), (a1, b1)]
        pts = np.array([(-x, 24 - y, z) for x, y, z in corners], dtype=np.float64)
        n = np.array(normal, dtype=np.float64)
        if cube.mirror and n[0] != 0:
            # The swapped corners put this face on the other x side.
            n = -n
            bb_face = "west" if bb_face == "east" else "east"
        rect = (min(a0, a1), min(b0, b1), max(a0, a1), max(b0, b1))
        quads.append(Quad(cube, bb_face, pts, np.array(uvs, dtype=np.float64), rect, n))
    return quads


# The matrix functions below take one transform or a stack of them (any leading dimensions). The products stay
# matrix products, one per transform, and the angles go through math's sin and cos: a stack gives the very numbers
# the single calls give.
_EYE = np.eye(4)
_PLANES = ((1, 2), (2, 0), (0, 1))          # the two axes a turn about x, y and z mixes


def _cos_sin(degrees: float) -> tuple:
    # Exact values at quarter turns keep axis-aligned renders identical on every OS.
    q = degrees / 90
    if q == int(q):
        return ((1, 0), (0, 1), (-1, 0), (0, -1))[int(q) % 4]
    a = math.radians(degrees)
    return math.cos(a), math.sin(a)


def _rot_axis(axis: int, degrees: float) -> np.ndarray:
    c, s = _cos_sin(float(degrees))
    m = _EYE.copy()
    i, j = _PLANES[axis]
    m[i, i], m[i, j], m[j, i], m[j, j] = c, -s, s, c
    return m


def rotation(rx: float, ry: float, rz: float) -> np.ndarray:
    """Blockbench's Euler order ZYX: R = Rz . Ry . Rx, right-handed, in degrees.

    The game rotates by (-rx, -ry, rz) in its own space (Quaternionf.rotationZYX);
    the half turn about z between the spaces turns that back into (rx, ry, rz).
    """
    return _rot_axis(2, rz) @ _rot_axis(1, ry) @ _rot_axis(0, rx)


def rotations(angles) -> np.ndarray:
    """rotation(*angles) for one (x, y, z) in degrees, or a stack of 4 x 4 matrices for a stack of them."""
    angles = np.asarray(angles, dtype=float)
    if angles.ndim == 1:
        return rotation(*angles)
    shape = angles.shape[:-1]
    axes = []
    for axis, (i, j) in enumerate(_PLANES):
        deg = angles[..., axis]
        rad = np.radians(deg)
        c = np.cos(rad)
        s = np.sin(rad)
        q = deg / 90.0
        exact = q == np.floor(q)
        if exact.any():
            qi = q[exact].astype(np.int64) % 4
            c[exact] = np.take((1.0, 0.0, -1.0, 0.0), qi)
            s[exact] = np.take((0.0, 1.0, 0.0, -1.0), qi)
        m = np.zeros(shape + (4, 4))
        m[..., 0, 0] = m[..., 1, 1] = m[..., 2, 2] = m[..., 3, 3] = 1.0
        m[..., i, i] = c
        m[..., i, j] = -s
        m[..., j, i] = s
        m[..., j, j] = c
        axes.append(m)
    return axes[2] @ axes[1] @ axes[0]


# The rotation notation the review page shows and notes use: pitch, yaw and roll are the degrees of
# rotation (and of build's Part rotation and animate.rot) about x, y and z, about the part's pivot. A
# positive amount turns the part as the words say, counter-clockwise seen from the side named.
NOTATION = {
    "pitch": (0, "nose up", "the mob's right"),
    "yaw": (1, "nose to the mob's left", "above"),
    "roll": (2, "right side up", "behind"),
}


def turned(point, pivot, name: str, degrees: float) -> np.ndarray:
    """Where a point of a part goes when the part turns by `degrees` of NOTATION's `name` about its pivot."""
    angles = [0.0, 0.0, 0.0]
    angles[NOTATION[name][0]] = degrees
    p = np.r_[np.asarray(point, float) - np.asarray(pivot, float), 1.0]
    return (rotation(*angles) @ p)[:3] + np.asarray(pivot, float)


def translation(t) -> np.ndarray:
    m = np.empty(np.shape(t)[:-1] + (4, 4))
    m[...] = _EYE
    m[..., :3, 3] = t
    return m


def scaling(s) -> np.ndarray:
    s = np.asarray(s, dtype=float)
    m = np.zeros(s.shape[:-1] + (4, 4))
    m[..., (0, 1, 2), (0, 1, 2)] = s
    m[..., 3, 3] = 1.0
    return m


def channel_values(keyframes: list, times) -> np.ndarray:
    """The game's KeyframeAnimations sampling at each of `times`, (n, 3): the segment ending at
    the next keyframe uses that keyframe's interpolation; values hold before the first and after
    the last keyframe; catmull-rom neighbours are clamped, not wrapped.
    """
    ks = sorted(keyframes, key=lambda k: k.time)
    at = np.array([k.time for k in ks], dtype=float)
    pre = np.array([[_num(x) for x in k.points[0]] for k in ks])
    post = np.array([[_num(x) for x in k.points[-1]] for k in ks])
    cat = np.array([k.interpolation == "catmullrom" for k in ks])
    t = np.asarray(times, dtype=float)
    last = len(ks) - 1
    i = np.maximum(0, np.searchsorted(at, t, side="left") - 1)      # the key before the first one at or after t
    j = np.minimum(last, i + 1)
    between = j != i
    alpha = np.where(between, np.clip((t - at[i]) / np.where(between, at[j] - at[i], 1.0), 0.0, 1.0), 0.0)[:, None]
    out = post[i] + (pre[j] - post[i]) * alpha
    c = cat[j]
    if c.any():
        out[c] = catmull_rom(alpha[c], post[np.maximum(0, i - 1)][c], post[i][c], post[j][c],
                             post[np.minimum(last, j + 1)][c])
    return out


def _channel_value(keyframes: list, t: float) -> np.ndarray:
    """channel_values at one time."""
    return channel_values(keyframes, [t])[0]


def catmull_rom(t, p0, p1, p2, p3):
    """Mth.catmullrom."""
    return 0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
                  + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t)


def _num(value) -> float:
    return value if isinstance(value, float) else 0.0   # Molang is rejected by the checker


def pose_offsets(animation, t: float) -> dict:
    """Group name -> (rotation degrees, position, scale) the animation adds at time t.

    5.0 keyframe values in Blockbench space need no sign change: the game's
    degreeVec(-x, -y, z) and posVec(-x, y, z) are undone by the flip between the
    spaces. Rotation adds to the rest rotation, position moves the pivot in the
    parent's frame, scale multiplies about the pivot.
    """
    return poses_over(animation, [t])[0]


def poses_over(animation, times) -> list:
    """pose_offsets at each of `times`, every channel sampled once for all of them."""
    stacked = stacked_poses(animation, times)
    return [{name: tuple(v[i] for v in values) for name, values in stacked.items()} for i in range(len(times))]


def stacked_poses(animation, times) -> dict:
    """pose_offsets with one row per time in each array, for cube_matrices to pose all times at once."""
    n, out = len(times), {}
    for animator in animation.animators:
        if animator.type != "bone":
            continue
        values = {"rotation": np.zeros((n, 3)), "position": np.zeros((n, 3)), "scale": np.ones((n, 3))}
        for channel in values:
            ks = [k for k in animator.keyframes if k.channel == channel and k.points]
            if ks:
                values[channel] = channel_values(ks, times)
        out[animator.name] = tuple(values.values())
    return out


def cube_matrices(model, offsets: dict | None = None) -> list:
    """(cube, 4 x 4 matrix) for every cube, in outliner order: the matrix maps the cube's corners at
    rest (cube_quads) to their place through the group hierarchy and the cube's own rotation.

    A group with pivot P maps points by parent . T(P + position) . R . S . T(-P),
    the absolute-coordinate form of the game's translateAndRotate. With offsets from
    stacked_poses, the matrix of a cube they move is a stack, n x 4 x 4.
    """
    offsets = offsets or {}
    found = []

    def walk(items, matrix):
        for item in items:
            if isinstance(item, bbmodel.Cube):
                if item.type == "cube":
                    m = matrix
                    if any(item.rotation):
                        o = np.array(item.origin)
                        m = matrix @ translation(o) @ rotation(*item.rotation) @ translation(-o)
                    found.append((item, m))
                continue
            rot, pos, scl = offsets.get(item.name, (np.zeros(3), np.zeros(3), np.ones(3)))
            p = np.array(item.origin)
            r = np.array(item.rotation) + rot
            m = matrix @ translation(p + pos) @ rotations(r) @ scaling(scl) @ translation(-p)
            walk(item.children, m)

    walk(model.roots, np.eye(4))
    return found


def posed_quads(model, offsets: dict | None = None) -> list:
    """Every cube face transformed through the group hierarchy (cube_matrices)."""
    quads = []
    for cube, m in cube_matrices(model, offsets):
        for q in cube_quads(cube):
            pts = np.c_[q.points, np.ones(4)] @ m.T
            n = m[:3, :3] @ q.normal
            length = np.linalg.norm(n)
            q.points = pts[:, :3]
            q.normal = n / length if length else q.normal
            quads.append(q)
    return quads


def sample_times(animation, frames: int) -> list:
    """N evenly spaced times: a looping animation leaves out its end (it equals the start)."""
    if frames <= 1:
        return [0.0]
    if animation.loop == "loop":
        return [animation.length * i / frames for i in range(frames)]
    return [animation.length * i / (frames - 1) for i in range(frames)]
