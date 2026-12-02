"""Numbers an agent can quote about a model: sizes, ratios and, for an animation,
rotations and feet per frame. Plain text, stable formatting.

All positions are Blockbench coordinates in texels: x is the mob's right, y up,
z back (the mob faces -z); 16 texels are one block.
"""
import numpy as np

from . import bbmodel, gait, geometry, preview, render

BLOCK = 16


def _n(value) -> str:
    """A number rounded to 2 decimals without trailing zeros, never '-0'."""
    return f"{round(float(value), 2) + 0.0:g}"


def _vec(values) -> str:
    return "(" + ", ".join(_n(v) for v in values) + ")"


def _box(points):
    return points.min(axis=0), points.max(axis=0)


def _range(lo, hi, axis) -> str:
    return f"{'xyz'[axis]} {_n(lo[axis])}..{_n(hi[axis])}"


def _own_cubes(group) -> list:
    return [c for c in group.children if isinstance(c, bbmodel.Cube) and c.type == "cube"]


def _subtree_cubes(group) -> list:
    out = []
    for item in group.children:
        if isinstance(item, bbmodel.Group):
            out += _subtree_cubes(item)
        elif item.type == "cube":
            out.append(item)
    return out


def _points(quads, cubes) -> np.ndarray:
    ids = {id(c) for c in cubes}
    pts = [q.points for q in quads if id(q.cube) in ids]
    return np.concatenate(pts) if pts else np.zeros((0, 3))


def legs(model) -> list:
    """Groups with 'leg' in their name, outermost only (a lower leg inside a leg belongs to it)."""
    out = []

    def walk(items):
        for item in items:
            if isinstance(item, bbmodel.Group):
                if "leg" in item.name:
                    out.append(item)
                else:
                    walk(item.children)
    walk(model.roots)
    return out


def _depth(group) -> int:
    d, g = 0, group.parent
    while g is not None:
        d, g = d + 1, g.parent
    return d


def _size_line(lo, hi) -> str:
    s = hi - lo
    return f"{_n(s[0])} x {_n(s[1])} x {_n(s[2])}"


def model_report(model, label: str, card_size: dict | None) -> list:
    quads = geometry.posed_quads(model)
    cubes = [c for c in model.cubes if c.type == "cube"]
    lines = [f"{label} at rest. Texels; 16 texels = 1 block. x = width (+ is the mob's right), y = height, "
             f"z = length (the mob faces -z). Sizes are width x height x length."]
    if not quads:
        return lines + ["no cubes"]
    lo, hi = _box(np.concatenate([q.points for q in quads]))
    size = hi - lo
    lines.append(f"overall: {_size_line(lo, hi)} texels = {_n(size[0] / BLOCK)} x {_n(size[1] / BLOCK)} x "
                 f"{_n(size[2] / BLOCK)} blocks  ({_range(lo, hi, 0)}, {_range(lo, hi, 1)}, {_range(lo, hi, 2)})")
    if card_size:
        card = (card_size.get("width", 0), card_size.get("height", 0), card_size.get("length", 0))
        diff = [size[i] / BLOCK - card[i] for i in range(3)]
        lines.append(f"card size: {_n(card[0])} x {_n(card[1])} x {_n(card[2])} blocks; "
                     f"measured minus card: {', '.join(('+' if d >= 0 else '') + _n(d) for d in diff)} blocks")
    lines.append("height on screen in the game (1080 px high window, 70 deg vertical FOV; preview --distance): "
                 + ", ".join(f"{size[1] / BLOCK * render.pixels_per_block(d):.0f} px at {d} blocks"
                             for d in render.DISTANCES))
    groups = model.groups()
    lines.append(f"cubes: {len(cubes)} in {len(groups)} groups")

    by_name = {g.name: g for g in groups}
    if "head" in by_name and "body" in by_name:
        h_lo, h_hi = _box(_points(quads, _own_cubes(by_name["head"])) if _own_cubes(by_name["head"]) else lo[None])
        b_lo, b_hi = _box(_points(quads, _own_cubes(by_name["body"])) if _own_cubes(by_name["body"]) else lo[None])
        hs, bs = h_hi - h_lo, b_hi - b_lo
        ratios = [f"{name} {_n(hs[i])}/{_n(bs[i])} = {_n(hs[i] / bs[i]) if bs[i] else '-'}"
                  for i, name in ((1, "height"), (0, "width"), (2, "length"))]
        lines.append("head / body (own cubes of the groups 'head' and 'body'): " + ", ".join(ratios))

    leg_groups = legs(model)
    if leg_groups:
        lines.append("legs (all cubes of the group; length = pivot height to the lowest point; "
                     "thickness = width x length of the box):")
        for g in leg_groups:
            l_lo, l_hi = _box(_points(quads, _subtree_cubes(g)))
            lines.append(f"  {g.name:<20} length {_n(g.origin[1] - l_lo[1])} (pivot y {_n(g.origin[1])} to y "
                         f"{_n(l_lo[1])}), thickness {_n(l_hi[0] - l_lo[0])} x {_n(l_hi[2] - l_lo[2])}, "
                         f"box height {_n(l_hi[1] - l_lo[1])}")

    lines.append("parts (box of the group's own cubes at rest; pivot; cubes as from..to, with size):")
    for g in groups:
        own = _own_cubes(g)
        indent = "  " * (_depth(g) + 1)
        head = f"{indent}{g.name}  pivot {_vec(g.origin)}"
        if any(g.rotation):
            head += f"  rotation {_vec(g.rotation)}"
        if own:
            p_lo, p_hi = _box(_points(quads, own))
            head += (f"  box {_size_line(p_lo, p_hi)}  {_range(p_lo, p_hi, 0)}  {_range(p_lo, p_hi, 1)}  "
                     f"{_range(p_lo, p_hi, 2)}")
        lines.append(head)
        for c in own:
            line = f"{indent}  cube {c.name}: {_size_line(np.array(c.from_), np.array(c.to))}  " \
                   f"from {_vec(c.from_)} to {_vec(c.to)}"
            if any(c.rotation):
                line += f"  rotation {_vec(c.rotation)} about {_vec(c.origin)}"
            if c.inflate:
                line += f"  inflate {_n(c.inflate)}"
            lines.append(line)
    loose = [c for c in model.roots if isinstance(c, bbmodel.Cube)]
    for c in loose:
        lines.append(f"  cube {c.name} (in no group): from {_vec(c.from_)} to {_vec(c.to)}")
    return lines


def _foot(points) -> np.ndarray:
    """The middle of a leg's lowest points (the sole when flat, one corner when tilted)."""
    low = points[points[:, 1] <= points[:, 1].min() + 0.01]
    return low.mean(axis=0)


def animation_report(model, animation, frames: int, walk: dict | None = None) -> list:
    """Rotations and foot heights per frame; for the walk with the card's [walk] table
    ({stride, length}), its contacts as gait.contacts() measures them."""
    times = geometry.sample_times(animation, frames)
    dt = times[1] - times[0] if len(times) > 1 else 0.0
    animated = {a.name for a in animation.animators if a.type == "bone"}
    groups = [g for g in model.groups() if g.name in animated]
    leg_groups = legs(model)
    lines = [f"{animation.name}: {_n(animation.length)} s, {animation.loop}; {len(times)} frames every "
             f"{_n(dt)} s",
             "rotation: degrees about x, y, z (rest plus animation) of each animated part; "
             "position: the animation's offset of the pivot in texels, shown when not 0"]
    feet = {g.name: [] for g in leg_groups}
    lines.append(f"{'time':<6} {'part':<20} rotation")
    for t in times:
        offsets = geometry.pose_offsets(animation, t)
        quads = geometry.posed_quads(model, offsets)
        for g in groups:
            rot, pos, _ = offsets.get(g.name, (np.zeros(3), np.zeros(3), np.ones(3)))
            line = f"{t:<6.2f} {g.name:<20} {_vec(np.array(g.rotation) + rot)}"
            if any(abs(v) > 1e-9 for v in pos):
                line += f"  position {_vec(pos)}"
            lines.append(line)
        for g in leg_groups:
            pts = _points(quads, _subtree_cubes(g))
            feet[g.name].append(_foot(pts) if len(pts) else np.zeros(3))
    if not leg_groups:
        return lines + ["no legs (no group with 'leg' in its name)"]
    lines.append("foot height: the lowest point of each leg's cubes above y = 0, texels")
    lines.append(f"{'time':<6} " + " ".join(f"{g.name:>16}" for g in leg_groups))
    for i, t in enumerate(times):
        lines.append(f"{t:<6.2f} " + " ".join(f"{_n(feet[g.name][i][1]):>16}" for g in leg_groups))
    if preview.short_name(animation) != "walk" or walk is None:
        return lines + ["slide (feet moving over the ground while down) is not measured here: it needs the "
                        "walk's stride, from the card's [walk] table for an animation named walk, or "
                        "gait.contacts() in the build script"]
    names = [g.name for g in leg_groups]
    table = gait.measured_gait(model, animation.name, names)
    found = gait.contacts(model, animation.name, table, walk["stride"])
    lines.append(f"contacts as the game plays it, ground moving back {_n(walk['stride'])} blocks per cycle (card "
                 f"[walk]); a foot counts as down while its lowest corner moves backwards under the body. slide: "
                 f"travel over the ground per stance (aim below 0.3); sink: deepest below y = 0 (aim below 0.15); "
                 f"hover: highest while down; all texels")
    lines.append(f"  {'leg':<20} {'down at':>7} {'duty':>5} {'slide':>6} {'sink':>5} {'hover':>5}")
    for name in names:
        r = found[name]
        lines.append(f"  {name:<20} {table[name][0]:>7.3f} {table[name][1]:>5.2f} {r.slide:>6.2f} {r.sink:>5.2f} "
                     f"{r.hover:>5.2f}")
    return lines
