"""A reviewer's sketch on the model, sent with a note: voxels to add and texels to paint.

A sketch never changes the model. It is a precise drawing for the agent, kept in the note in
notes.json and printed by `notes`. Positions are in the clicked cube's own coordinates: Blockbench
coordinates of the box before any rotation (the numbers of `box.at` in build.py), whole texels. Each
voxel also keeps its corners in model coordinates at rest, the coordinates `notes` prints for a
clicked point, so a rotated part's voxel can be found either way.

- voxels: {kind: solid | outline, part, cube, face, from: [x, y, z], size: [w, h, d],
  model: {from, to}}; face is the side of the cube (or of the voxel under it) it grows out of.
  A solid voxel means exactly these texels; an outline means roughly this shape here.
- texels: {part, cube, face, texel: [u, v] on the face, sheet: [u, v] on the texture,
  colour: RRGGBB, ramp, step} with ramp and step null for a custom colour (not in the card's ramps).

The page sends single voxels; they are merged here into boxes per kind, cube and face.
"""
import re

import numpy as np

from . import geometry, render, texture

FACES = ("north", "south", "east", "west", "up", "down")
KINDS = ("solid", "outline")
COLOUR = re.compile(r"^[0-9a-f]{6}$")
MAX_ITEMS = 2000              # voxels plus texels in one sketch
MAX_SIZE = 64                 # texels along one side of one voxel box
MEANING = ("solid = add exactly these texels of geometry; outline = something about here, roughly this "
           "shape (a schematic); painted = these texels of the texture in these colours")


def palettes(root, card: dict) -> list:
    """The card's ramps with their colours as RRGGBB, darkest first, for the page's colour picker."""
    found = []
    for name in card.get("palettes") or []:
        try:
            colours = texture.ramp(name, root)
        except (OSError, ValueError):
            continue                                     # check reports a missing or broken ramp
        found.append({"name": name, "colours": ["%02x%02x%02x" % tuple(c) for c in colours]})
    return found


def _cubes(model) -> dict:
    """(part path, cube name) -> (cube, rest matrix); the first of two cubes with the same name wins."""
    found = {}
    for cube, matrix in geometry.cube_matrices(model):
        found.setdefault((render.part_path(cube), cube.name), (cube, matrix))
    return found


def _ints(value, n: int, what: str) -> list:
    if not isinstance(value, (list, tuple)) or len(value) != n or not all(
            isinstance(v, (int, float)) and float(v) == int(v) for v in value):
        raise ValueError(f"{what} must be {n} whole numbers")
    return [int(v) for v in value]


def _merge(cells: set) -> list:
    """Unit cells as few boxes (from, size): grow along x, then y, then z while the box stays full."""
    boxes = []
    cells = set(cells)
    while cells:
        x, y, z = min(cells, key=lambda c: (c[2], c[1], c[0]))
        w = 1
        while (x + w, y, z) in cells:
            w += 1
        h = 1
        while all((x + i, y + h, z) in cells for i in range(w)):
            h += 1
        d = 1
        while all((x + i, y + j, z + d) in cells for i in range(w) for j in range(h)):
            d += 1
        for i in range(w):
            for j in range(h):
                for k in range(d):
                    cells.discard((x + i, y + j, z + k))
        boxes.append(([x, y, z], [w, h, d]))
    return boxes


def clean(raw, model, ramps: list) -> dict | None:
    """The sketch as the page sent it, checked against the model and the card's ramps, voxels merged.
    None for an empty sketch; ValueError for anything that does not fit."""
    if raw is None:
        return None
    if not isinstance(raw, dict):
        raise ValueError("a sketch must be an object")
    voxels, texels = raw.get("voxels") or [], raw.get("texels") or []
    if not isinstance(voxels, list) or not isinstance(texels, list):
        raise ValueError("a sketch has lists of voxels and texels")
    if len(voxels) + len(texels) > MAX_ITEMS:
        raise ValueError(f"a sketch holds at most {MAX_ITEMS} voxels and texels")
    cubes = _cubes(model)
    by_name = {r["name"]: r["colours"] for r in ramps}

    def cube_of(item):
        if not isinstance(item, dict):
            raise ValueError("each voxel and texel must be an object")
        key = (str(item.get("part") or ""), str(item.get("cube") or ""))
        if key not in cubes:
            raise ValueError(f"the model has no cube {key[1]!r} in part {key[0]!r}")
        if item.get("face") not in FACES:
            raise ValueError(f"face must be one of {', '.join(FACES)}")
        return key, cubes[key]

    groups = {}
    for item in voxels:
        key, _ = cube_of(item)
        if item.get("kind") not in KINDS:
            raise ValueError("a voxel's kind is solid or outline")
        start = _ints(item.get("from"), 3, "a voxel's from")
        size = _ints(item.get("size", [1, 1, 1]), 3, "a voxel's size")
        if not all(1 <= s <= MAX_SIZE for s in size):
            raise ValueError(f"a voxel's size is 1 to {MAX_SIZE} texels per side")
        cells = groups.setdefault((item["kind"], key, item["face"]), set())
        cells.update((start[0] + i, start[1] + j, start[2] + k)
                     for i in range(size[0]) for j in range(size[1]) for k in range(size[2]))
    boxes = []
    for (kind, key, face), cells in groups.items():
        matrix = cubes[key][1]
        for start, size in _merge(cells):
            corners = np.array([start + [1.0], [a + b for a, b in zip(start, size)] + [1.0]]) @ matrix.T
            boxes.append({"kind": kind, "part": key[0], "cube": key[1], "face": face, "from": start, "size": size,
                          "model": {"from": _rounded(corners[0, :3]), "to": _rounded(corners[1, :3])}})

    painted = {}                                         # a texel painted twice keeps its last colour
    for item in texels:
        key, (cube, _) = cube_of(item)
        rect = next(q.rect for q in geometry.cube_quads(cube) if q.face == item["face"])
        u, v = _ints(item.get("sheet"), 2, "a texel's sheet")
        if not (rect[0] <= u < rect[2] and rect[1] <= v < rect[3]):
            raise ValueError(f"texel ({u}, {v}) is not on face {item['face']} of {key[1]}")
        colour = str(item.get("colour") or "").lower().lstrip("#")
        if not COLOUR.match(colour):
            raise ValueError("a texel's colour is RRGGBB")
        ramp, step = item.get("ramp"), item.get("step")
        if ramp is not None:
            if ramp not in by_name or not isinstance(step, int) or not 0 <= step < len(by_name[ramp]) \
                    or by_name[ramp][step] != colour:
                raise ValueError(f"{colour} is not step {step} of a ramp on the card ({ramp})")
        else:
            step = None
        painted[(key, item["face"], u, v)] = {"part": key[0], "cube": key[1], "face": item["face"],
                        "texel": [u - int(rect[0]), v - int(rect[1])], "sheet": [u, v], "colour": colour,
                        "ramp": ramp, "step": step}
    if not boxes and not painted:
        return None
    return {"voxels": boxes, "texels": list(painted.values())}


def _rounded(values) -> list:
    return [round(float(v), 2) + 0.0 for v in values]


def _xyz(values) -> str:
    return f"({', '.join(f'{v:g}' for v in values)})"


def _runs(texels: list) -> str:
    """Face texels as rows of runs: (1..3, 2) (5, 2) ..."""
    rows = {}
    for u, v in texels:
        rows.setdefault(v, []).append(u)
    out = []
    for v in sorted(rows):
        us = sorted(set(rows[v]))
        start = prev = us[0]
        for u in us[1:] + [None]:
            if u is not None and u == prev + 1:
                prev = u
                continue
            out.append(f"({start}, {v})" if start == prev else f"({start}..{prev}, {v})")
            if u is not None:
                start = prev = u
    return " ".join(out)


def counts(sketch: dict) -> str:
    solid = sum(v["size"][0] * v["size"][1] * v["size"][2] for v in sketch["voxels"] if v["kind"] == "solid")
    outline = sum(v["size"][0] * v["size"][1] * v["size"][2] for v in sketch["voxels"] if v["kind"] == "outline")
    return f"{solid} solid voxel(s), {outline} outline voxel(s), {len(sketch['texels'])} painted texel(s)"


def text(sketch: dict | None) -> list:
    """The lines `notes` prints for a note's sketch, indented as a note's lines."""
    if not sketch:
        return []
    lines = [f"    sketch: {counts(sketch)}", f"      ({MEANING})"]
    for v in sketch["voxels"]:
        w, h, d = v["size"]
        end = [a + b for a, b in zip(v["from"], v["size"])]
        lines.append(f"      {v['kind']} {w} x {h} x {d} texels on {v['part'] or '(no group)'}/{v['cube']}, "
                     f"face {v['face']}, from {_xyz(v['from'])} to {_xyz(end)} in the cube's coordinates; "
                     f"model {_xyz(v['model']['from'])} to {_xyz(v['model']['to'])}")
    groups = {}
    for p in sketch["texels"]:
        groups.setdefault((p["part"], p["cube"], p["face"], p["colour"], p["ramp"], p["step"]), []).append(p)
    for (part, cube, face, colour, ramp, step), items in groups.items():
        source = f"{ramp} step {step}" if ramp else "custom, NOT IN THE CARD'S RAMPS"
        origin = [a - b for a, b in zip(items[0]["sheet"], items[0]["texel"])]
        lines.append(f"      paint {len(items)} texel(s) {colour} ({source}) on {part or '(no group)'}/{cube}, "
                     f"face {face}, at {_runs([p['texel'] for p in items])} (u, v on the face; the face starts "
                     f"at ({origin[0]}, {origin[1]}) on the texture sheet)")
    return lines
