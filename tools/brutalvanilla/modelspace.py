"""Every texel of a model's faces in model space, and noise sampled there (docs/mobs/texturing.md).

texel_field(model) gives, for each texel of each face of each cube in the rest pose, where
its centre sits (texels, Blockbench's axes: x the mob's right, y up with the feet at 0, z
back), the face's outward normal, which cube, part and face it belongs to, where it is on
the face and on the sheet, whether another cube hides it and how far it is from a joint.
texture.Sheet.shade hands these arrays to a rule, so a texture is painted on the animal
rather than on the unfolded rectangles.

Positions are computed with exact integer numerators and one division, then rounded to
1/65536 texel: a box and its mirrored twin give exactly mirrored positions (x negated, bit
for bit), and rotated parts give the same numbers on every platform.
"""
from collections import OrderedDict
from dataclasses import dataclass, fields
from itertools import product
import threading

import numpy as np

from . import geometry

SNAP = 65536        # positions and normals are rounded to 1/SNAP texel
EPS = 1e-6          # on a face's plane, for the hidden test
STEP = 1e-3         # how far past a face's edge the joint test looks
REACH = 0.5         # how far from a face a box may be and still meet an edge: far above STEP and EPS


def hash_noise(*keys) -> np.ndarray:
    """texel_noise for arrays of integer keys: the same value in [0, 1) per key tuple
    (FNV-1a and a mix on 32 bits), on every platform."""
    arrays = np.broadcast_arrays(*[np.asarray(k, dtype=np.int64) for k in keys])
    mask = np.uint64(0xFFFFFFFF)
    h = np.full(arrays[0].shape, 2166136261, dtype=np.uint64)
    for k in arrays:
        h = ((h ^ (k.astype(np.uint64) & mask)) * np.uint64(16777619)) & mask
    h ^= h >> np.uint64(13)
    h = (h * np.uint64(1274126177)) & mask
    return (h & np.uint64(0xFFFF)).astype(np.float64) / 65536


def value_noise(x, y, z, scale: float, seed: int = 0) -> np.ndarray:
    """Smooth noise in [0, 1) at 3D positions: random values on a lattice `scale` texels
    apart, blended between neighbours (smoothstep). Clumps about `scale` texels across
    continue around edges and across boxes, since only the position counts."""
    q = [np.asarray(c, dtype=np.float64) / scale for c in (x, y, z)]
    cell = [np.floor(c) for c in q]
    t = [c - i for c, i in zip(q, cell)]
    s = [f * f * (3 - 2 * f) for f in t]
    lattice = [i.astype(np.int64) for i in cell]
    total = np.zeros(np.broadcast(*q).shape)
    for corner in product((0, 1), repeat=3):
        weight = np.ones_like(total)
        for axis, step in enumerate(corner):
            weight = weight * (s[axis] if step else 1 - s[axis])
        total = total + weight * hash_noise(seed, *(lattice[a] + corner[a] for a in range(3)))
    return total


@dataclass
class Texels:
    """Parallel arrays, one entry per texel; p[mask] selects some. A rule gets one of these."""
    x: np.ndarray           # centre in model space, texels
    y: np.ndarray
    z: np.ndarray
    normal: np.ndarray      # n x 3, the face's outward unit normal
    cube: np.ndarray        # cube name
    part: np.ndarray        # the groups from the root down to the cube, joined by '/'
    face: np.ndarray        # face name, as Sheet.faces names the rectangles
    fx: np.ndarray          # texel on the face, column 0 at the left, row 0 at the top
    fy: np.ndarray
    fw: np.ndarray          # the face's width and height in texels
    fh: np.ndarray
    u: np.ndarray           # texel on the sheet
    v: np.ndarray
    hidden: np.ndarray      # True where another cube covers the texel in the rest pose
    joint: np.ndarray       # distance along the face to the nearest joint (inf if none)

    def __len__(self) -> int:
        return len(self.x)

    def __getitem__(self, mask) -> "Texels":
        return Texels(**{f.name: getattr(self, f.name)[mask] for f in fields(self)})

    @property
    def nx(self) -> np.ndarray:
        return self.normal[:, 0]

    @property
    def ny(self) -> np.ndarray:
        return self.normal[:, 1]

    @property
    def nz(self) -> np.ndarray:
        return self.normal[:, 2]

    def noise(self, scale: float, seed: int = 0, mirror: bool = False) -> np.ndarray:
        """value_noise at the texels' centres; mirror=True samples at |x|, so both sides match."""
        return value_noise(np.abs(self.x) if mirror else self.x, self.y, self.z, scale, seed)

    def grain(self, seed: int = 0, mirror: bool = False) -> np.ndarray:
        """A value in [0, 1) per texel, keyed by its position and normal (not by the face
        layout); mirror=True gives a texel and its mirror image the same value."""
        x, nx = self.x, self.nx
        if mirror:
            side = np.where(x < 0, -1.0, 1.0)
            x, nx = np.abs(x), np.where(x == 0, np.abs(nx), nx * side)
        keys = [np.rint(c * SNAP) for c in (x, self.y, self.z)]
        return hash_noise(seed, *keys, *(np.rint(c * 4) for c in (nx, self.ny, self.nz)))


def _snap(a: np.ndarray) -> np.ndarray:
    return np.round(a * SNAP) / SNAP


def _part_path(cube) -> str:
    names, group = [], cube.parent
    while group is not None:
        names.append(group.name)
        group = group.parent
    return "/".join(reversed(names))


def _frame(quad):
    """(origin, ex, ey): face coordinates (fx, fy) in texels map to origin + fx * ex + fy * ey,
    with (0, 0) the top left corner of the face's rectangle."""
    (a1, b0), (a0, _), (_, b1) = quad.uvs[0], quad.uvs[1], quad.uvs[2]
    p1 = quad.points[1]
    ex = (quad.points[0] - p1) / (a1 - a0)
    ey = (quad.points[2] - p1) / (b1 - b0)
    u0, v0 = quad.rect[:2]
    return p1 + (u0 - a0) * ex + (v0 - b0) * ey, ex, ey


def _centres(quad, fx: np.ndarray, fy: np.ndarray) -> np.ndarray:
    """Texel centres as (p1 ds dt + ns dt eu + nt ds ev) / (ds dt): integer numerators for
    unrotated boxes, so mirrored boxes give exactly negated x."""
    (a1, b0), (a0, _), (_, b1) = quad.uvs[0], quad.uvs[1], quad.uvs[2]
    p1 = quad.points[1]
    eu, ev = quad.points[0] - p1, quad.points[2] - p1
    ds, dt = 2 * (a1 - a0), 2 * (b1 - b0)
    ns = (2 * (quad.rect[0] + fx) + 1 - 2 * a0)[:, None]
    nt = (2 * (quad.rect[1] + fy) + 1 - 2 * b0)[:, None]
    return _snap((p1 * (ds * dt) + ns * dt * eu + nt * ds * ev) / (ds * dt))


def _inside(points: np.ndarray, quads: list, normals: np.ndarray = None) -> np.ndarray:
    """Which points lie in the closed box the six quads bound. With `normals` (the points'
    own faces), a point on one of the box's faces that looks the same way is not inside:
    two coplanar faces facing alike both show."""
    s = np.stack([(points - q.points[0]) @ q.normal for q in quads], axis=1)
    inside = (s <= EPS).all(axis=1)
    if normals is not None:
        alike = np.stack([normals @ q.normal > 0.99 for q in quads], axis=1)
        inside &= ~((np.abs(s) <= EPS) & alike).any(axis=1)
    return inside


def _joint_distance(hidden: np.ndarray, edges: dict) -> np.ndarray:
    """Distance from each texel's centre to the nearest joint square: a hidden texel of the
    face, or a square just past an edge where another cube meets it. edges maps 'left',
    'right', 'top', 'bottom' to a bool per texel along that edge."""
    h, w = hidden.shape
    squares = [(i, j) for j, i in zip(*np.nonzero(hidden))]
    squares += [(-1, j) for j in np.nonzero(edges["left"])[0]] + [(w, j) for j in np.nonzero(edges["right"])[0]]
    squares += [(i, -1) for i in np.nonzero(edges["top"])[0]] + [(i, h) for i in np.nonzero(edges["bottom"])[0]]
    if not squares:
        return np.full((h, w), np.inf)
    sq = np.array(squares, dtype=np.float64)
    py, px = np.mgrid[0:h, 0:w] + 0.5
    dx = np.maximum(np.maximum(sq[:, 0] - px[..., None], 0), px[..., None] - sq[:, 0] - 1)
    dy = np.maximum(np.maximum(sq[:, 1] - py[..., None], 0), py[..., None] - sq[:, 1] - 1)
    return np.hypot(dx, dy).min(axis=-1)


_CACHE_LOCK = threading.Lock()
_TEXEL_CACHE: OrderedDict = OrderedDict()
_TEXEL_CACHE_MAX = 64
_FLUSH_CACHE: OrderedDict = OrderedDict()
_FLUSH_CACHE_MAX = 64


def _geom_sig(model) -> tuple:
    """Immutable signature of everything texel_field() and flush_pairs() read from a model."""
    def walk(node):
        if isinstance(node, tuple):
            return tuple(walk(x) for x in node)
        if hasattr(node, "children"):
            return ("G", node.name, tuple(node.origin), tuple(node.rotation),
                    tuple(walk(c) for c in node.children))
        return ("C", node.name, node.type, tuple(node.from_), tuple(node.to), float(node.inflate),
                tuple(node.origin), tuple(node.rotation), tuple(node.uv_offset), bool(node.mirror),
                bool(node.box_uv))
    return (tuple(walk(r) for r in model.roots),
            tuple((c.name, c.type, tuple(c.from_), tuple(c.to), float(c.inflate), tuple(c.origin),
                   tuple(c.rotation), tuple(c.uv_offset), bool(c.mirror), bool(c.box_uv))
                  for c in model.cubes))


def _copy_texels(t: Texels) -> Texels:
    return Texels(**{f.name: getattr(t, f.name).copy() for f in fields(t)})


def texel_field(model) -> Texels:
    """Every texel of every face of every cube of a bbmodel.Model, in the rest pose."""
    sig = _geom_sig(model)
    with _CACHE_LOCK:
        cached = _TEXEL_CACHE.get(sig)
        if cached is not None:
            _TEXEL_CACHE.move_to_end(sig)
            return _copy_texels(cached)
    result = _compute_texel_field(model)
    with _CACHE_LOCK:
        _TEXEL_CACHE[sig] = _copy_texels(result)
        _TEXEL_CACHE.move_to_end(sig)
        while len(_TEXEL_CACHE) > _TEXEL_CACHE_MAX:
            _TEXEL_CACHE.popitem(last=False)
    return result


def _compute_texel_field(model) -> Texels:
    every = geometry.posed_quads(model)
    quads = [q for q in every if (q.rect[2] - q.rect[0]) * (q.rect[3] - q.rect[1]) > 0]
    by_cube = {}
    for q in every:
        by_cube.setdefault(id(q.cube), []).append(q)
    corners = [np.concatenate([q.points for q in box]) for box in by_cube.values()]
    low, high = (np.array([f(c, axis=0) for c in corners]) for f in (np.min, np.max)) if corners else (None, None)
    names = {}                                      # (cube id, rect) -> Sheet.faces name
    for q in quads:
        for face, rect in geometry.face_rects(q.cube).items():
            names[id(q.cube), tuple(int(round(r)) for r in rect)] = face
    parts, faces = [], []
    for q in quads:
        u0, v0, u1, v1 = (int(round(r)) for r in q.rect)
        fy, fx = (a.ravel() for a in np.mgrid[0:v1 - v0, 0:u1 - u0])
        n = len(fx)
        parts.append(dict(pos=_centres(q, fx, fy), normal=np.tile(_snap(q.normal), (n, 1)),
                          cube=[q.cube.name] * n, part=[_part_path(q.cube)] * n,
                          face=[names[id(q.cube), (u0, v0, u1, v1)]] * n, fx=fx, fy=fy,
                          fw=np.full(n, u1 - u0), fh=np.full(n, v1 - v0), u=u0 + fx, v=v0 + fy))
        faces.append((q, (u1 - u0, v1 - v0)))
    if not parts:
        empty = np.zeros(0)
        return Texels(empty, empty, empty, np.zeros((0, 3)), *([np.zeros(0, dtype=str)] * 3),
                      *([np.zeros(0, dtype=int)] * 6), np.zeros(0, dtype=bool), empty)
    pos = np.concatenate([p["pos"] for p in parts])
    normal = np.concatenate([p["normal"] for p in parts])
    owner = np.concatenate([[id(q.cube)] * len(p["fx"]) for (q, _), p in zip(faces, parts)])
    hidden = np.zeros(len(pos), dtype=bool)
    pad = 4 * EPS
    for (cube_id, box), lo, hi in zip(by_cube.items(), low - pad, high + pad):
        cand = ((owner != cube_id) & ~hidden
                & (pos[:, 0] >= lo[0]) & (pos[:, 0] <= hi[0])
                & (pos[:, 1] >= lo[1]) & (pos[:, 1] <= hi[1])
                & (pos[:, 2] >= lo[2]) & (pos[:, 2] <= hi[2]))
        if cand.any():
            hidden[cand] |= _inside(pos[cand], box, normal[cand])
    joint = np.empty(len(pos))
    start = 0
    for q, (w, h) in faces:
        count = w * h
        joint[start:start + count] = _face_joints(q, w, h, hidden[start:start + count].reshape(h, w),
                                                  [b for c, b in _near(q, by_cube, low, high) if c != id(q.cube)]).ravel()
        start += count
    cat = lambda key, dtype=None: np.concatenate([np.asarray(p[key], dtype=dtype) for p in parts])
    return Texels(pos[:, 0], pos[:, 1], pos[:, 2], normal, cat("cube", str), cat("part", str), cat("face", str),
                  cat("fx"), cat("fy"), cat("fw"), cat("fh"), cat("u"), cat("v"), hidden, joint)


def flush(model, p: Texels) -> np.ndarray:
    """Per texel of p (texel_field(model)), the name of another cube with a face in the same plane
    looking the same way that covers the texel's centre, '' where none: the two faces flicker in
    the game (z-fighting). Faces that meet face to face look opposite ways and do not count."""
    out = np.full(len(p), "", dtype=object)
    pos = np.stack([p.x, p.y, p.z], axis=1)
    by_cube = {}
    for q in geometry.posed_quads(model):
        by_cube.setdefault(q.cube.name, []).append(q)
    pad = 4 * EPS
    for name, box in by_cube.items():
        pts = np.concatenate([q.points for q in box])
        lo, hi = pts.min(axis=0) - pad, pts.max(axis=0) + pad
        cand = ((p.cube != name)
                & (pos[:, 0] >= lo[0]) & (pos[:, 0] <= hi[0])
                & (pos[:, 1] >= lo[1]) & (pos[:, 1] <= hi[1])
                & (pos[:, 2] >= lo[2]) & (pos[:, 2] <= hi[2]))
        if not cand.any():
            continue
        p_cand = pos[cand]
        n_cand = p.normal[cand]
        s = np.stack([(p_cand - q.points[0]) @ q.normal for q in box], axis=1)
        alike = np.stack([n_cand @ q.normal > 0.99 for q in box], axis=1)
        hit = (s <= EPS).all(axis=1) & ((np.abs(s) <= EPS) & alike).any(axis=1)
        if hit.any():
            out[np.nonzero(cand)[0][hit]] = name
    return out


def flush_pairs(model, p: Texels) -> list:
    """(i, j) for every texel i that flush() finds: j is the other cube's texel at the same place
    looking the same way. The pair flickers in the game where the two are painted differently."""
    key_cache = (_geom_sig(model), len(p), p.x.tobytes(), p.y.tobytes(), p.z.tobytes(),
                 p.normal.tobytes(), p.cube.tobytes())
    with _CACHE_LOCK:
        cached = _FLUSH_CACHE.get(key_cache)
        if cached is not None:
            _FLUSH_CACHE.move_to_end(key_cache)
            return list(cached)
    covered = flush(model, p)
    def key(cube, i):
        return (cube, round(float(p.x[i]) * 4), round(float(p.y[i]) * 4), round(float(p.z[i]) * 4),
                tuple(np.round(p.normal[i]).astype(int).tolist()))
    index = {key(p.cube[i], i): i for i in range(len(p))}
    pairs = []
    for i in np.nonzero(covered != "")[0]:
        j = index.get(key(covered[i], i))
        if j is not None:
            pairs.append((int(i), j))
    frozen = tuple(pairs)
    with _CACHE_LOCK:
        _FLUSH_CACHE[key_cache] = frozen
        _FLUSH_CACHE.move_to_end(key_cache)
        while len(_FLUSH_CACHE) > _FLUSH_CACHE_MAX:
            _FLUSH_CACHE.popitem(last=False)
    return pairs


def _near(quad, by_cube: dict, low: np.ndarray, high: np.ndarray) -> list:
    """by_cube's items whose bounds (low, high) come within REACH of the face: no other box can meet its edges."""
    near = ((low <= quad.points.max(axis=0) + REACH) & (high >= quad.points.min(axis=0) - REACH)).all(axis=1)
    return [item for item, close in zip(by_cube.items(), near) if close]


def _face_joints(quad, w: int, h: int, hidden: np.ndarray, others: list) -> np.ndarray:
    """Joint distances on one face. An edge meets another cube where a point just past the
    edge and just off the face lies inside that cube: a wall rising from the edge or a box
    the face stands on, not a coplanar neighbour."""
    origin, ex, ey = _frame(quad)
    lift = quad.normal * STEP
    along = {"left": [(-STEP, j + 0.5) for j in range(h)], "right": [(w + STEP, j + 0.5) for j in range(h)],
             "top": [(i + 0.5, -STEP) for i in range(w)], "bottom": [(i + 0.5, h + STEP) for i in range(w)]}
    edges = {}
    for side, coords in along.items():
        c = np.array(coords)
        points = origin + c[:, :1] * ex + c[:, 1:] * ey + lift
        met = np.zeros(len(c), dtype=bool)
        for box in others:
            met |= _inside(points, box)
        edges[side] = met
    return _joint_distance(hidden, edges)
