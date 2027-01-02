"""Faces of two boxes in one plane, at rest and in motion, and the hair's breadth that keeps them apart.

The game draws both faces at the same depth and flickers between them (z-fighting): a leg flush with the
body's side stays in its plane while it swings. growth() says by how much `Model.save` lets each such box
grow in the game so that one of the two always lies in front (the kit's `DrawOrder` agrees with it); checks, measures and previews go by the whole-texel box.
"""
import numpy as np

from . import geometry

COPLANAR = 0.03      # texels: faces nearer than this fight for the same depth
STEP = 0.05          # texels one of two boxes in a plane lies in front of the other
MOST = 0.16          # texels: the longest lead a box is given
REACH = 0.35         # texels: the most a box grows, and so how near two faces may be and still meet
SAMPLES = 9          # moments of a clip that are looked at


def shared(quads, texture=None) -> dict:
    """(cube name, cube name) -> square texels where faces of two boxes lie in one plane, look the same way and
    are not covered by a third box. With a texture, only where their colours differ: what shows as flicker."""
    corner = np.array([q.points[1] for q in quads])
    along = np.array([q.points[0] - q.points[1] for q in quads])       # u grows from corner 1 to 0, v from 1 to 2
    down = np.array([q.points[2] - q.points[1] for q in quads])
    normal = np.array([q.normal for q in quads])
    boxes, owner = {}, []
    for q in quads:
        owner.append(boxes.setdefault(id(q.cube), len(boxes)))
    owner = np.array(owner)
    middles = np.array([q.points.mean(axis=0) for q in quads])
    alike = (normal @ normal.T > 0.9999) & (owner[:, None] < owner[None, :])
    apart = np.abs(np.einsum("ijk,ik->ij", middles[None] - middles[:, None], normal))
    reach = np.linalg.norm(along, axis=1) / 2 + np.linalg.norm(down, axis=1) / 2
    close = np.linalg.norm(middles[None] - middles[:, None], axis=2) < reach[:, None] + reach[None]
    found = {}

    def inside(points, k):
        """The points' (u, v) on face k as shares of it, and which of them lie on it."""
        shares = np.stack([(points - corner[k]) @ axis[k] / max(axis[k] @ axis[k], 1e-9) for axis in (along, down)], axis=1)
        return shares, ((shares > 0.02) & (shares < 0.98)).all(axis=1)

    def colours(k, shares):
        u0, v0, u1, v1 = quads[k].rect
        (ua, va), (ub, _), (_, vb) = quads[k].uvs[1], quads[k].uvs[0], quads[k].uvs[2]
        u = np.clip(np.floor(ua + (ub - ua) * shares[:, 0]), u0, u1 - 1).astype(int)
        v = np.clip(np.floor(va + (vb - va) * shares[:, 1]), v0, v1 - 1).astype(int)
        return texture[v, u]

    for i, j in np.argwhere(alike & (apart < COPLANAR) & close):
        wide, high = np.linalg.norm(along[i]), np.linalg.norm(down[i])
        if min(wide, high, np.linalg.norm(along[j]), np.linalg.norm(down[j])) < 0.01:
            continue                                                   # the edge of a flat plane
        a, b = np.meshgrid((np.arange(0.25, wide, 0.5)) / wide, (np.arange(0.25, high, 0.5)) / high)
        shares = np.stack([a.ravel(), b.ravel()], axis=1)
        points = corner[i] + shares[:, :1] * along[i] + shares[:, 1:] * down[i]
        on_other, hit = inside(points, j)
        if not hit.any():
            continue
        points, shown = points[hit], np.ones(hit.sum(), dtype=bool)
        if texture is not None:
            one, two = colours(i, shares[hit]), colours(j, on_other[hit])
            shown = (one[:, 3] > 0) & (two[:, 3] > 0) & (one[:, :3] != two[:, :3]).any(axis=1)
        front = points + 0.05 * normal[i]
        for box in set(range(len(boxes))) - {owner[i], owner[j]}:
            if not shown.any():
                break
            faces = np.flatnonzero(owner == box)
            shown &= ~(((front[:, None] - middles[faces]) * normal[faces]).sum(axis=2) < 0).all(axis=1)
        if shown.any():
            pair = tuple(sorted((quads[i].cube.name, quads[j].cube.name)))
            found[pair] = found.get(pair, 0) + shown.sum() * 0.25
    return found


def growth(model) -> dict:
    """Box name -> texels it grows on every side in the game, so that of two boxes in one plane one always lies in
    front, whatever a clip or the breath (a body 2 % wider) does to them.

    Per pair the box whose lead serves the most poses comes to lie in front, on a tie the one that needs the smaller
    lead, then the earlier one in the model (the body before its legs, a leg before its shin). A flat box never grows:
    it would get an edge. Poses that would need more than MOST stay as they are; a clip mostly passes through them."""
    cubes = [c for c in model.cubes if any(c.size)]
    order = {id(c): i for i, c in enumerate(cubes)}
    flat = {i for i, c in enumerate(cubes) if 0 in c.size}
    leads = {}
    poses = [{}] + [offsets for a in model.animations
                    for offsets in geometry.poses_over(a, np.linspace(0, a.length, SAMPLES)[1:-1])]
    for offsets in poses:
        for pair, found in _leads(geometry.posed_quads(model, offsets), order).items():
            leads.setdefault(pair, []).append(found)
    twin = _twins(cubes)
    wanted = []
    for (a, b, touching), found in leads.items():
        if touching and (a, b, False) in leads:
            continue
        c, d = twin[a], twin[b]                               # left and right grow alike
        found = found + leads.get((c, d, touching), []) + [(-high, -low) for low, high in leads.get((d, c, touching), [])]
        ways = [_way([STEP - low for low, _ in found], a, b)] if a not in flat else []
        ways += [_way([STEP + high for _, high in found], b, a)] if b not in flat else []
        wanted += [(touching, sorted(ways))] if ways else []
    grown, kept = [0.0] * len(cubes), []
    for _, ways in sorted(wanted, key=lambda pair: (pair[0], pair[1][0][1], pair[1])):
        for _, lead, front, back in ways:
            tried = _solved(kept + [(lead, front, back)], len(cubes), flat) if lead <= MOST else None
            if tried is not None:
                grown, kept = tried, kept + [(lead, front, back)]
                break
    return {cubes[i].name: round(float(g), 3) for i, g in enumerate(grown) if g}


def _way(needs, front, back) -> tuple:
    """(poses it does not serve, lead, front, back): the least lead that keeps `front` before `back` in every pose
    that MOST allows."""
    served = [need for need in needs if need <= MOST]
    return len(needs) - len(served), round(max(served, default=2 * MOST), 3), front, back


def _twins(cubes) -> list:
    """Per box the index of the same box on the other side of the body, or its own."""
    index = {c.name: i for i, c in enumerate(cubes)}
    swap = {"left": "right", "right": "left"}
    return [index.get("_".join(swap.get(word, word) for word in c.name.split("_")), i) for i, c in enumerate(cubes)]


def _leads(quads, order) -> dict:
    """(box, box, touching) by index -> (least, most) texels the first one's faces lie in front of the second's, of faces
    that look the same way and are nearly in one plane. They overlap, or (touching) would once both boxes have grown."""
    quads = [q for q in quads if id(q.cube) in order]
    points = np.array([q.points for q in quads])
    owner = np.array([order[id(q.cube)] for q in quads])
    normal = np.array([q.normal for q in quads])
    middle = points.mean(axis=1)
    lead = ((middle[:, None] - middle[None]) * normal[:, None]).sum(axis=2)
    rows, columns = np.nonzero((normal @ normal.T > 0.9999) & (owner[:, None] < owner[None]) & (np.abs(lead) < REACH))
    found = {}
    for i, j in zip(rows, columns):
        along, down = points[i][0] - points[i][1], points[i][2] - points[i][1]
        wide, high = np.linalg.norm(along), np.linalg.norm(down)
        if min(wide, high) < 0.01:
            continue
        flat = np.stack([(points[j] - points[i][1]) @ along / wide, (points[j] - points[i][1]) @ down / high])
        overlap = min(flat[0].max(), flat[1].max(), wide - flat[0].min(), high - flat[1].min())
        if overlap < -REACH:
            continue
        pair = int(owner[i]), int(owner[j]), bool(overlap < 0.1)
        least, most = found.get(pair, (lead[i, j], lead[i, j]))
        found[pair] = min(least, lead[i, j]), max(most, lead[i, j])
    return found


def _solved(wanted, count, flat):
    """The smallest growth per box that gives every front box its lead, or None if that cannot be."""
    grown = [0.0] * count
    for _ in range(count + 1):
        changed = False
        for lead, front, back in wanted:
            if grown[front] < grown[back] + lead - 1e-9:
                grown[front], changed = grown[back] + lead, True
        if max(grown) > REACH or any(grown[i] for i in flat):
            return None
        if not changed:
            return grown
    return None
