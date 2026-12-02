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
  A texel painted on a face of a sketched solid voxel has voxel: [x, y, z] (that voxel's cell, in the
  cube's coordinates) and model (its middle at rest) in place of texel and sheet.

The page sends single voxels; they are merged here into boxes per kind, cube and face.

A note on the model may also carry the reviewer's selection (clean_selection): what they picked with the
Select tool or in the part list, the parts, cubes and single cells the note is about.

A note written on the texture sheet keeps the clicked texels of the sheet and the faces they lie on
(clean_sheet).
"""
import re

import numpy as np

from . import geometry, render, texture

FACES = ("north", "south", "east", "west", "up", "down")
KINDS = ("solid", "outline")
COLOUR = re.compile(r"^[0-9a-f]{6}$")
MAX_ITEMS = 2000              # voxels plus texels in one sketch
MAX_SIZE = 64                 # texels along one side of one voxel box
MAX_SELECTED = 500            # items in one selection
MAX_EXCEPT = 4096             # cells taken out of one selected cube
MAX_SHEET = 20                # clicked texels of the texture sheet in one note (as review.MAX_POINTS)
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

    def colour_of(item):
        colour = str(item.get("colour") or "").lower().lstrip("#")
        if not COLOUR.match(colour):
            raise ValueError("a texel's colour is RRGGBB")
        ramp, step = item.get("ramp"), item.get("step")
        if ramp is None:
            return {"colour": colour, "ramp": None, "step": None}
        if ramp not in by_name or not isinstance(step, int) or not 0 <= step < len(by_name[ramp]) \
                or by_name[ramp][step] != colour:
            raise ValueError(f"{colour} is not step {step} of a ramp on the card ({ramp})")
        return {"colour": colour, "ramp": ramp, "step": step}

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

    solid = {}                                           # the cells of the solid voxels, per cube
    for (kind, key, _), cells in groups.items():
        if kind == "solid":
            solid.setdefault(key, set()).update(cells)
    painted = {}                                         # a texel painted twice keeps its last colour
    for item in texels:
        key, (cube, matrix) = cube_of(item)
        if item.get("voxel") is not None:                # a face of a sketched voxel
            cell = _ints(item["voxel"], 3, "a painted voxel")
            if tuple(cell) not in solid.get(key, ()):
                raise ValueError(f"{_xyz(cell)} is not a solid voxel of this sketch on {key[1]}")
            middle = (np.array([c + 0.5 for c in cell] + [1.0]) @ matrix.T)[:3]
            painted[(key, item["face"], "voxel", *cell)] = {"part": key[0], "cube": key[1], "face": item["face"],
                                                            "voxel": cell, "model": _rounded(middle),
                                                            **colour_of(item)}
            continue
        rect = next(q.rect for q in geometry.cube_quads(cube) if q.face == item["face"])
        u, v = _ints(item.get("sheet"), 2, "a texel's sheet")
        if not (rect[0] <= u < rect[2] and rect[1] <= v < rect[3]):
            raise ValueError(f"texel ({u}, {v}) is not on face {item['face']} of {key[1]}")
        painted[(key, item["face"], u, v)] = {"part": key[0], "cube": key[1], "face": item["face"],
                        "texel": [u - int(rect[0]), v - int(rect[1])], "sheet": [u, v], **colour_of(item)}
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
    groups, on_voxels = {}, {}
    for p in sketch["texels"]:
        if p.get("voxel") is not None:
            on_voxels.setdefault((p["part"], p["cube"], p["colour"], p["ramp"], p["step"]), []).append(p)
        else:
            groups.setdefault((p["part"], p["cube"], p["face"], p["colour"], p["ramp"], p["step"]), []).append(p)
    source = lambda ramp, step: f"{ramp} step {step}" if ramp else "custom, NOT IN THE CARD'S RAMPS"
    for (part, cube, colour, ramp, step), items in on_voxels.items():
        lines.append(f"      paint {len(items)} face(s) of the sketched voxels {colour} ({source(ramp, step)}) on "
                     f"{part or '(no group)'}/{cube}: " + ", ".join(f"{p['face']} of {_xyz(p['voxel'])}" for p in items)
                     + " (the voxel's cell in the cube's coordinates)")
    for (part, cube, face, colour, ramp, step), items in groups.items():
        origin = [a - b for a, b in zip(items[0]["sheet"], items[0]["texel"])]
        lines.append(f"      paint {len(items)} texel(s) {colour} ({source(ramp, step)}) on {part or '(no group)'}/{cube}, "
                     f"face {face}, at {_runs([p['texel'] for p in items])} (u, v on the face; the face starts "
                     f"at ({origin[0]}, {origin[1]}) on the texture sheet)")
    return lines


def _cell_range(cube, axis: int) -> tuple:
    """The whole cells of a cube along an axis, lo <= c < hi; a flat cube's thin axis has just lo."""
    lo = int(np.floor(cube.from_[axis] - cube.inflate + 1e-6))
    hi = int(np.ceil(cube.to[axis] + cube.inflate - 1e-6))
    return lo, max(hi, lo + 1)


def _cell(value, cube, what: str) -> list:
    cell = _ints(value, 3, what)
    for a in range(3):
        lo, hi = _cell_range(cube, a)
        if not lo <= cell[a] < hi:
            raise ValueError(f"{what} {tuple(cell)} is not inside the cube {cube.name}")
    return cell


def _centre(cube, matrix, cell) -> list:
    """The middle of a cell in model coordinates at rest (a flat cube's cell sits in its plane)."""
    flat = [cube.to[a] - cube.from_[a] == 0 for a in range(3)]
    middle = [cube.from_[a] if flat[a] else cell[a] + 0.5 for a in range(3)]
    return _rounded((np.array(middle + [1.0]) @ matrix.T)[:3])


def clean_selection(raw, model) -> list | None:
    """The reviewer's selection as the page sent it, checked against the model: groups {kind: group, part},
    cubes {kind: cube, part, cube, except: [cells]} and cells {kind: voxel, part, cube, cell, model}.
    None when nothing is selected; ValueError for anything that does not fit."""
    if raw is None or raw == []:
        return None
    if not isinstance(raw, list) or len(raw) > MAX_SELECTED:
        raise ValueError(f"a selection is a list of at most {MAX_SELECTED} items")
    cubes = _cubes(model)
    groups = {"/".join(part.split("/")[:i + 1]) for part, _ in cubes if part for i in range(part.count("/") + 1)}
    out = []
    for item in raw:
        if not isinstance(item, dict) or item.get("kind") not in ("group", "cube", "voxel"):
            raise ValueError("a selected item is a group, a cube or a voxel")
        part = str(item.get("part") or "")
        if item["kind"] == "group":
            if part not in groups:
                raise ValueError(f"the model has no part {part!r}")
            out.append({"kind": "group", "part": part})
            continue
        key = (part, str(item.get("cube") or ""))
        if key not in cubes:
            raise ValueError(f"the model has no cube {key[1]!r} in part {key[0]!r}")
        cube, matrix = cubes[key]
        if item["kind"] == "cube":
            taken = item.get("except") or []
            if not isinstance(taken, list) or len(taken) > MAX_EXCEPT:
                raise ValueError(f"a selected cube leaves out at most {MAX_EXCEPT} cells")
            cells = sorted({tuple(_cell(c, cube, "a cell left out")) for c in taken})
            out.append({"kind": "cube", "part": part, "cube": key[1], "except": [list(c) for c in cells]})
        else:
            cell = _cell(item.get("cell"), cube, "a selected cell")
            out.append({"kind": "voxel", "part": part, "cube": key[1], "cell": cell,
                        "model": _centre(cube, matrix, cell)})
    return out or None


def selection_text(selection: list | None) -> list:
    """The lines `notes` prints for a note's selection, indented as a note's lines."""
    if not selection:
        return []
    lines = ["    selected: (the reviewer selected these; the note is about them)"]
    cells = {}
    for item in selection:
        name = f"{item['part'] or '(no group)'}/{item.get('cube', '')}".rstrip("/")
        if item["kind"] == "group":
            lines.append(f"      part {item['part']}, everything in it")
        elif item["kind"] == "cube":
            taken = item.get("except") or []
            lines.append(f"      cube {name}" + (f", all but {len(taken)} cell(s): " + " ".join(_xyz(c) for c in taken)
                                                   if taken else ", all of it"))
        else:
            cells.setdefault(name, []).append(item)
    for name, items in cells.items():
        lines.append(f"      {len(items)} cell(s) of cube {name}: " + " ".join(
            f"{_xyz(c['cell'])} [model {_xyz(c['model'])}]" for c in items)
            + " (cells in the cube's coordinates, each 1 texel; [model] its middle at rest)")
    return lines


def clean_sheet(raw, model, size) -> list:
    """The texels of the texture sheet (size: width, height) a note was written on, each with the faces it lies
    on: [{sheet: [u, v], faces: [{part, cube, face, texel: [u, v] on the face}]}]. Two faces may share
    texels; a texel no face uses has no faces. ValueError for anything that does not fit."""
    if not isinstance(raw, list) or not 1 <= len(raw) <= MAX_SHEET:
        raise ValueError(f"texels must be a list of 1 to {MAX_SHEET} [u, v]")
    quads = [(cube, q) for cube, _ in geometry.cube_matrices(model) for q in geometry.cube_quads(cube)
             if q.rect[2] > q.rect[0] and q.rect[3] > q.rect[1]]
    out = []
    for item in raw:
        u, v = _ints(item, 2, "a texel of the sheet")
        if not (0 <= u < size[0] and 0 <= v < size[1]):
            raise ValueError(f"texel ({u}, {v}) is outside the {size[0]}x{size[1]} texture")
        if any(p["sheet"] == [u, v] for p in out):
            continue
        faces = [{"part": render.part_path(cube), "cube": cube.name, "face": q.face,
                  "texel": [u - int(q.rect[0]), v - int(q.rect[1])]}
                 for cube, q in quads if q.rect[0] <= u < q.rect[2] and q.rect[1] <= v < q.rect[3]]
        out.append({"sheet": [u, v], "faces": faces})
    return out


def sheet_place(p: dict) -> str:
    """One clicked texel of the texture sheet and the faces it lies on, in words."""
    u, v = p["sheet"]
    faces = " and ".join(f"{f['part'] or '(no group)'}/{f['cube']} face {f['face']} texel "
                         f"({f['texel'][0]}, {f['texel'][1]})" for f in p["faces"]) or "no face uses it"
    return f"texel ({u}, {v}) of the texture sheet: {faces}"


def sheet_text(sheet: list) -> str:
    """Where a note on the texture sheet is, for the note's `at:` line."""
    if len(sheet) == 1:
        return sheet_place(sheet[0])
    return f"{len(sheet)} texels of the texture sheet, all meant together: " + "; ".join(
        f"{i}. {sheet_place(p)}" for i, p in enumerate(sheet, 1))
