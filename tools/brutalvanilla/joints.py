"""Where the parts of a model meet, and what happens there when they move. Plain text, stable formatting.

A joint is a pair of cubes in different groups that touch or overlap at rest. For each joint
and each pose (an animation sample, or one part turned alone in the sweep) three figures:

  gap          the distance between the two cubes' surfaces, where cubes that touched at rest no
               longer touch: a visible crack.
  penetration  how deep the deepest surface point of one cube lies inside the other, measured to
               the other's nearest face; "new" is the amount beyond the pair's depth at rest: a
               box pushing through another.
  exposed      the area of the two cubes' faces that lay inside or on the other cube at rest
               (hidden) and now lies outside every other cube by more than EXPOSED_MARGIN: an
               untextured or wrongly textured surface coming into view. It does not ask whether
               a camera sees that surface.

Method: each cube is an oriented box in the pose. Its faces are sampled on a grid of SPACING
texels (corners and edges exactly), and each sample's signed distance to the other box is exact
(negative inside: minus the distance to the nearest face). Gap and penetration are the extremes
over the samples of both cubes, so they are short of the true value by at most half a cell
diagonal (SPACING / sqrt 2, 0.18 texel); a corner or edge being the extreme point, as is usual
between boxes, is sampled exactly. Areas count cell centres, each standing for its cell, so they
are off by up to about half a cell along the edge of the covered region. A scaled part's distances
are close, not exact.

Positions are Blockbench coordinates in texels: x is the mob's right, y up, z back.
"""
import math

import numpy as np

from . import bbmodel, geometry

SPACING = 0.25                 # texels between surface samples
TOUCH = 0.01                   # texels: closer than this counts as touching (a flush joint touches)
EXPOSED_MARGIN = 0.05          # texels a hidden sample must move clear of every other cube to count as exposed
SAMPLES_PER_SECOND = 20
SWEEP_STEP = 5                 # degrees between the sweep's poses
GAP_CHECK = 0.5                # texels; a larger gap is marked CHECK
PENETRATION_CHECK = 1.0        # texels of new penetration

AXIS_WORDS = (                  # name fragment -> words for rotation about x, y, z
    (("leg", "arm", "foot", "paw"), ("swing fore-aft", "twist", "spread sideways")),
    (("head", "neck", "jaw", "snout"), ("nod", "turn", "tilt")),
    (("tail",), ("lift and drop", "wag", "twist")),
    (("ear",), ("fold fore-aft", "turn", "flick out")),
    (("wing", "fin"), ("sweep fore-aft", "twist", "flap")),
)
DEFAULT_WORDS = ("pitch", "yaw", "roll")


def _n(value) -> str:
    return f"{round(float(value), 2) + 0.0:g}"


def _vec(values) -> str:
    return "(" + ", ".join(_n(v) for v in values) + ")"


class Box:
    """One cube's rest box (centre, half sizes, surface samples) and its pose (matrix)."""

    def __init__(self, cube):
        self.cube = cube
        self.part = cube.parent
        g = cube.inflate
        lo, hi = np.array(cube.from_) - g, np.array(cube.to) + g
        self.centre = (lo + hi) / 2
        self.half = np.maximum((hi - lo) / 2, 0.0)
        self.nodes = _surface_nodes(self.half) + self.centre
        self.cells, self.weights = _surface_cells(self.half)
        self.cells = self.cells + self.centre
        corners = np.array([[(-1) ** (i >> k & 1) for k in range(3)] for i in range(8)], dtype=np.float64)
        self.corners = corners * self.half + self.centre
        self.pose(np.eye(4))

    @property
    def label(self) -> str:
        part = self.part.name if self.part else "(no group)"
        return part if self.cube.name == part else f"{part}/{self.cube.name}"

    def pose(self, matrix) -> None:
        self.matrix = matrix
        self.inverse = np.linalg.inv(matrix)
        self.scale = np.linalg.norm(matrix[:3, :3], axis=0)

    def world(self, points) -> np.ndarray:
        return points @ self.matrix[:3, :3].T + self.matrix[:3, 3]

    def signed_distance(self, points) -> np.ndarray:
        """Exact distance of world points to this box; inside, minus the distance to its nearest face."""
        local = points @ self.inverse[:3, :3].T + self.inverse[:3, 3] - self.centre
        excess = np.abs(local) - self.half
        outside = (excess > 0).any(axis=1)
        clamped = np.clip(local, -self.half, self.half)
        dist = np.linalg.norm((local - clamped) @ self.matrix[:3, :3].T, axis=1)
        depth = (-excess * self.scale).min(axis=1)
        return np.where(outside, dist, -depth)


def _grid(half_u, half_v, centres: bool):
    """Points on a 2 x half_u by 2 x half_v rectangle: nodes (with edges), or cell centres and their areas."""
    nu = max(1, math.ceil(2 * half_u / SPACING - 1e-9))
    nv = max(1, math.ceil(2 * half_v / SPACING - 1e-9))
    if centres:
        us = -half_u + (np.arange(nu) + 0.5) * (2 * half_u / nu)
        vs = -half_v + (np.arange(nv) + 0.5) * (2 * half_v / nv)
    else:
        us, vs = np.linspace(-half_u, half_u, nu + 1), np.linspace(-half_v, half_v, nv + 1)
    u, v = np.meshgrid(us, vs, indexing="ij")
    return u.ravel(), v.ravel(), (2 * half_u / nu) * (2 * half_v / nv)


def _faces(half, centres: bool):
    for axis in range(3):
        a, b = [i for i in range(3) if i != axis]
        signs = (1,) if half[axis] == 0 else (1, -1)          # a flat cube's two faces are one
        for sign in signs:
            u, v, area = _grid(half[a], half[b], centres)
            pts = np.zeros((len(u), 3))
            pts[:, axis], pts[:, a], pts[:, b] = sign * half[axis], u, v
            yield pts, area


def _surface_nodes(half) -> np.ndarray:
    return np.unique(np.concatenate([p for p, _ in _faces(half, False)]).round(9), axis=0)


def _surface_cells(half):
    pts, weights = [], []
    for p, area in _faces(half, True):
        if area > 0:
            pts.append(p)
            weights.append(np.full(len(p), area))
    if not pts:
        return np.zeros((0, 3)), np.zeros(0)
    return np.concatenate(pts), np.concatenate(weights)


def boxes(model) -> list:
    return [Box(c) for c in model.cubes if c.type == "cube" and c.parent is not None]


def pose(model, box_list, offsets: dict | None = None) -> None:
    """Set every box's matrix for the offsets, as geometry.posed_quads places the cubes."""
    offsets = offsets or {}
    by_cube = {id(b.cube): b for b in box_list}

    def walk(items, matrix):
        for item in items:
            if isinstance(item, bbmodel.Cube):
                if id(item) in by_cube:
                    m = matrix
                    if any(item.rotation):
                        o = np.array(item.origin)
                        m = matrix @ geometry.translation(o) @ geometry.rotation(*item.rotation) \
                            @ geometry.translation(-o)
                    by_cube[id(item)].pose(m)
                continue
            rot, pos, scl = offsets.get(item.name, (np.zeros(3), np.zeros(3), np.ones(3)))
            p = np.array(item.origin)
            r = np.array(item.rotation) + rot
            m = matrix @ geometry.translation(p + pos) @ geometry.rotation(*r) @ geometry.scaling(scl) \
                @ geometry.translation(-p)
            walk(item.children, m)

    walk(model.roots, np.eye(4))


class Contact:
    """Gap, penetration and where, between two posed boxes."""

    def __init__(self, a: Box, b: Box):
        da = b.signed_distance(a.world(a.nodes))
        db = a.signed_distance(b.world(b.nodes))
        ia, ib = int(np.argmin(da)), int(np.argmin(db))
        least = min(da[ia], db[ib])
        self.gap = max(0.0, least)               # 0 when they touch or overlap
        self.depth = max(0.0, -least)            # 0 when apart or flush
        self.at = a.world(a.nodes[ia]) if da[ia] <= db[ib] else b.world(b.nodes[ib])
        self.touching = least <= TOUCH


def _covered(a: Box, b: Box) -> np.ndarray:
    """Which of a's cell centres lie inside or on b."""
    return b.signed_distance(a.world(a.cells)) <= TOUCH


def _largest_face_area(a: Box, mask) -> float:
    """The covered area of a's single most covered face (cells are grouped by face in order)."""
    best, start = 0.0, 0
    for p, area in _faces(a.half, True):
        if area <= 0:
            continue
        best = max(best, float(mask[start:start + len(p)].sum() * area))
        start += len(p)
    return best


class Joint:
    """A pair of cubes in different parts that touch at rest, with what it hides at rest."""

    def __init__(self, a: Box, b: Box, rest: Contact):
        self.a, self.b, self.rest = a, b, rest
        self.hidden_a, self.hidden_b = _covered(a, b), _covered(b, a)
        self.contact_area = max(_largest_face_area(a, self.hidden_a), _largest_face_area(b, self.hidden_b))

    @property
    def label(self) -> str:
        return f"{self.a.label} - {self.b.label}"


def _bounds(box: Box):
    pts = box.world(box.corners)
    return pts.min(axis=0), pts.max(axis=0)


def _near(a: Box, b: Box, margin: float) -> bool:
    alo, ahi = _bounds(a)
    blo, bhi = _bounds(b)
    return bool((alo <= bhi + margin).all() and (blo <= ahi + margin).all())


def _exposed(box: Box, hidden, others: list):
    """Area of box's hidden-at-rest cells that are now clear of every other box, and their centre."""
    if not hidden.any():
        return 0.0, None
    pts = box.world(box.cells[hidden])
    clear = np.ones(len(pts), dtype=bool)
    for other in others:
        if other is not box:
            clear &= other.signed_distance(pts) > EXPOSED_MARGIN
    if not clear.any():
        return 0.0, None
    return float(box.weights[hidden][clear].sum()), pts[clear].mean(axis=0)


class Rest:
    """The model at rest: its boxes, joints, floating parts and buried cubes."""

    def __init__(self, model):
        self.model = model
        self.boxes = boxes(model)
        pose(model, self.boxes)
        self.contacts = {}                       # (i, j) -> Contact at rest, for every pair in different parts
        self.joints = []
        for i, a in enumerate(self.boxes):
            for j in range(i + 1, len(self.boxes)):
                b = self.boxes[j]
                if a.part is b.part:
                    continue
                c = Contact(a, b) if _near(a, b, 1.0) else None
                self.contacts[(i, j)] = c
                if c is not None and c.touching:
                    self.joints.append(Joint(a, b, c))
        self.buried = []
        for a in self.boxes:
            for b in self.boxes:
                if a is not b and (b.signed_distance(a.world(a.corners)) <= TOUCH).all():
                    self.buried.append((a, b))
                    break
        parts = {}
        for b in self.boxes:
            parts.setdefault(id(b.part), b.part)
        joined = {id(j.a.part) for j in self.joints} | {id(j.b.part) for j in self.joints}
        self.floating = [p for k, p in parts.items() if k not in joined] if len(parts) > 1 else []

    def rest_depth(self, i, j) -> float:
        c = self.contacts.get((min(i, j), max(i, j)))
        return c.depth if c is not None else 0.0


class Worst:
    """The largest value seen and when and where."""

    def __init__(self):
        self.value, self.when, self.at, self.note = 0.0, None, None, ""

    def see(self, value, when, at, note="") -> None:
        if value > self.value + 1e-9:
            self.value, self.when, self.at, self.note = value, when, at, note


def _relative(a: Box, b: Box):
    return a.inverse @ b.matrix


def scan(rest: Rest, poses, moving=None) -> tuple:
    """Run through poses: an iterable of (label, offsets). moving: indices of boxes that may move
    relative to the rest (None: all). Returns per-joint (gap, new penetration, exposed) Worsts and
    the new contacts between pairs that did not touch at rest: {(i, j): Worst}."""
    index = {id(b): i for i, b in enumerate(rest.boxes)}
    pose(rest.model, rest.boxes)
    rest_rel = {k: _relative(rest.boxes[k[0]], rest.boxes[k[1]]) for k in rest.contacts}
    worst = {id(j): (Worst(), Worst(), Worst()) for j in rest.joints}
    joint_keys = {(index[id(j.a)], index[id(j.b)]): j for j in rest.joints}
    others = {}
    for when, offsets in poses:
        pose(rest.model, rest.boxes, offsets)
        for key in rest.contacts:
            i, j = key
            if moving is not None and (i in moving) == (j in moving):
                continue
            a, b = rest.boxes[i], rest.boxes[j]
            if np.allclose(_relative(a, b), rest_rel[key], atol=1e-9):
                continue
            joint = joint_keys.get(key)
            if joint is None and not _near(a, b, TOUCH):
                continue
            c = Contact(a, b)
            new = c.depth - rest.rest_depth(i, j)
            if joint is None:
                if c.depth > TOUCH:
                    others.setdefault(key, Worst()).see(c.depth, when, c.at)
                continue
            gap, pen, exp = worst[id(joint)]
            if not c.touching:
                gap.see(c.gap, when, c.at)
            pen.see(new, when, c.at)
            ea, ca = _exposed(a, joint.hidden_a, rest.boxes)
            eb, cb = _exposed(b, joint.hidden_b, rest.boxes)
            if ea + eb > 0:
                at = ca if ea >= eb else cb
                exp.see(ea + eb, when, at)
    pose(rest.model, rest.boxes)
    return worst, others


def animation_poses(animation) -> list:
    """SAMPLES_PER_SECOND evenly, plus every keyframe time, from 0 to the length."""
    n = max(1, math.ceil(animation.length * SAMPLES_PER_SECOND - 1e-9))
    times = {round(animation.length * k / n, 6) for k in range(n + 1)}
    for animator in animation.animators:
        times |= {round(k.time, 6) for k in animator.keyframes if 0 <= k.time <= animation.length}
    times = sorted(times)
    return [(_n(t), offsets) for t, offsets in zip(times, geometry.poses_over(animation, times))]


def _mark(gap, pen, exp) -> str:
    return "  CHECK" if gap > GAP_CHECK or pen > PENETRATION_CHECK else ""


def _at(worst: Worst, unit: str) -> str:
    if worst.value <= 0:
        return "0"
    return f"{_n(worst.value)} at {worst.when}{unit}{worst.note} {_vec(worst.at)}"


def rest_report(rest: Rest, label: str) -> list:
    lines = [f"{label}: joints. Texels; Blockbench coordinates (x the mob's right, y up, z back). Surfaces "
             f"sampled every {_n(SPACING)} texel: distances within {_n(SPACING / math.sqrt(2))} texel, areas "
             f"within about half a cell along an edge.",
             "at rest: cube pairs in different parts that touch (within "
             f"{_n(TOUCH)}) or overlap. overlap: depth of the deepest surface point of one cube inside the other, "
             "to the other's nearest face (0: flush). contact: the covered area of the most covered single face "
             "of either cube, square texels (for a straight joint, its cross-section)."]
    for j in rest.joints:
        lines.append(f"  {j.label:<40} overlap {_n(j.rest.depth):<5} contact {_n(j.contact_area)}")
    if not rest.joints:
        lines.append("  none")
    lines.append("floating parts (no cube touches another part's cube): "
                 + (", ".join(p.name for p in rest.floating) or "none"))
    lines.append("buried cubes (entirely inside another cube): "
                 + (", ".join(f"{a.label} in {b.label}" for a, b in rest.buried) or "none"))
    return lines


def _joint_lines(rest, worst, others, unit) -> list:
    lines = []
    for j in rest.joints:
        gap, pen, exp = worst[id(j)]
        lines.append(f"  {j.label}: gap {_at(gap, unit)}; new penetration {_at(pen, unit)}; exposed "
                     f"{_at(exp, unit)}{_mark(gap.value, pen.value, exp.value)}")
    for (i, k), w in sorted(others.items()):
        a, b = rest.boxes[i], rest.boxes[k]
        lines.append(f"  {a.label} - {b.label} (apart at rest): penetration {_at(w, unit)}"
                     f"{_mark(0, w.value, 0)}")
    return lines


def animation_report(rest: Rest, animation) -> list:
    poses = animation_poses(animation)
    worst, others = scan(rest, poses)
    lines = [f"{animation.name}: {_n(animation.length)} s, {animation.loop}; {len(poses)} poses "
             f"({SAMPLES_PER_SECOND} per second and every keyframe time). Per joint, the worst pose: "
             f"gap where the cubes no longer touch, at the point of one cube nearest the other; new penetration "
             f"beyond the rest overlap, at the deepest point; exposed: square texels of face hidden at rest now "
             f"clear of every cube, at their centre (not a fault: paint those texels). Times in s. CHECK: gap > "
             f"{_n(GAP_CHECK)}, new penetration > {_n(PENETRATION_CHECK)}."]
    return lines + _joint_lines(rest, worst, others, " s")


def _subtree(group) -> list:
    out = [group]
    for item in group.children:
        if isinstance(item, bbmodel.Group):
            out += _subtree(item)
    return out


def _axis_words(name: str) -> tuple:
    for fragments, words in AXIS_WORDS:
        if any(f in name for f in fragments):
            return words
    return DEFAULT_WORDS


def sweep_report(rest: Rest, degrees: float) -> list:
    steps = max(1, round(degrees / SWEEP_STEP))
    angles = [degrees * k / steps for k in range(-steps, steps + 1) if k != 0]
    lines = [f"range of motion: each part turned alone (with the parts inside it) about its pivot, "
             f"-{_n(degrees)} to +{_n(degrees)} degrees in {len(angles)} steps, about each rotation channel's "
             f"axis. Per axis the worst angle for any joint between the part and the rest of the model: gap, new "
             f"penetration, exposed (as for animations), and penetration of cubes apart at rest. These are extremes the "
             f"mob may never reach: fix what shows within the angles its animations use, and a gap at small angles "
             f"(a pivot off the joint)."]
    index = {id(b): i for i, b in enumerate(rest.boxes)}
    for group in rest.model.groups():
        inside = {id(g) for g in _subtree(group)}
        moving = {index[id(b)] for b in rest.boxes if id(b.part) in inside}
        if not moving or len(moving) == len(rest.boxes):
            continue
        lines.append(f"  {group.name}  pivot {_vec(group.origin)}")
        lines.append(f"    {'axis':<20} {'gap':<28} {'new penetration':<28} {'exposed':<28} apart at rest")
        words = _axis_words(group.name)
        for axis in range(3):
            def offsets(angle):
                rot = np.zeros(3)
                rot[axis] = angle
                return {group.name: (rot, np.zeros(3), np.ones(3))}
            worst, others = scan(rest, [(f"{a:+g}", offsets(a)) for a in angles], moving)
            g, p, e = Worst(), Worst(), Worst()
            for j in rest.joints:
                jg, jp, je = worst[id(j)]
                g.see(jg.value, jg.when, jg.at, f" {j.b.label if id(j.a.part) in inside else j.a.label}")
                p.see(jp.value, jp.when, jp.at, f" {j.b.label if id(j.a.part) in inside else j.a.label}")
                e.see(je.value, je.when, je.at, f" {j.b.label if id(j.a.part) in inside else j.a.label}")
            o = Worst()
            for (i, k), w in others.items():
                other = rest.boxes[k] if i in moving else rest.boxes[i]
                o.see(w.value, w.when, w.at, f" {other.label}")
            cells = [_sweep_cell(w) for w in (g, p, e, o)]
            lines.append(f"    {'xyz'[axis] + ' ' + words[axis]:<20} {cells[0]:<28} {cells[1]:<28} {cells[2]:<28} "
                         f"{cells[3]}{_mark(g.value, max(p.value, o.value), e.value)}")
    return lines


def _sweep_cell(w: Worst) -> str:
    return "0" if w.value <= 0 else f"{_n(w.value)} at {w.when},{w.note}"


def report(model, label: str, animations: list, sweep: float | None) -> list:
    rest = Rest(model)
    lines = rest_report(rest, label)
    for animation in animations:
        lines += [""] + animation_report(rest, animation)
    if sweep is not None:
        lines += [""] + sweep_report(rest, sweep)
    return lines
