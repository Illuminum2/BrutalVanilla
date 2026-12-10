"""Paint a box-UV texture from colour ramps, as a PNG.

A mob's texture.py uses it like this:

    from brutalvanilla.texture import Sheet, ramp
    fur = ramp("bear_fur")                       # colours, dark to light
    sheet = Sheet.for_mob("bear")
    for cube in ("chest", "rump", "skull"):
        sheet.fill(cube, fur, base=3, seed=1, noise=0.2)
    sheet.pixel("skull", "north", 1, 2, fur[0])  # an eye
    sheet.save("bear.png")

Face coordinates (x, y) count from the top-left texel of the face's rectangle
on the texture, the rectangles `tools/assets.py uvmap` draws. Side faces are
seen from outside, row 0 at the top. The PNG is not put into the .bbmodel;
import it in Blockbench. A model built from a script paints on the model in
memory and embeds the sheet itself:

    sheet = Sheet(model.read())                  # model: an brutalvanilla.build.Model
    ...
    model.add_texture("bear", sheet.image)

Rules can also paint in model space, on the animal rather than on the rectangles
(docs/mobs/texturing.md): a rule gets every texel's position, normal, cube, face, whether it is
hidden and how far it is from a joint, and returns ramp indices:

    sheet.shade(fur, lambda p: 3 + (p.y > 14) - (p.joint < 1) - (p.noise(4, seed=2) < 0.3))
    sheet.shade(fur, break_up(lambda p: 3 + p.y / 9))    # neighbouring steps mixed in, sides differ
    sheet.clear(cubes="ruff", where=lambda p: p.noise(0.7, 5) < 0.3)    # transparent; both sides of a plane alike
    sheet.feature("skull", "north", "c0 ..\nb2 b2", {"b": fur, "c": dark}, at=(1, 1), mirror=True)
"""
import textwrap
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image

from . import bbmodel, geometry, modelspace

ROOT = Path(__file__).resolve().parents[2]
SIDES = ("north", "east", "south", "west")
FACE_SHIFT = {"up": 1, "down": -1, "north": 0, "east": 0, "south": 0, "west": 0}


def read_ramp(path: Path) -> list:
    """The colours of a .hex file, dark to light; ValueError names a bad line."""
    colours = []
    for n, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        text = line.strip()
        if not text:
            continue
        if len(text) != 6 or any(c not in "0123456789abcdefABCDEF" for c in text):
            raise ValueError(f"line {n} is {text!r}, not RRGGBB")
        colours.append(tuple(int(text[i:i + 2], 16) for i in (0, 2, 4)))
    return colours


def ramp(name: str, root: Path = ROOT) -> list:
    return read_ramp(root / "style" / "palettes" / f"{name}.hex")


def texel_noise(*key: int) -> float:
    """A fixed value in [0, 1) per key (FNV-1a and a mix), so repainting gives the same sheet."""
    h = 2166136261
    for k in key:
        h = ((h ^ (k & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    h ^= h >> 13
    h = (h * 1274126177) & 0xFFFFFFFF
    return (h & 0xFFFF) / 65536


def _rgb(colour) -> tuple:
    if isinstance(colour, str):
        c = colour.lstrip("#")
        return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
    return tuple(colour)


class Sheet:
    def __init__(self, model: bbmodel.Model):
        self.model = model
        w, h = model.resolution
        self.pixels = np.zeros((h, w, 4), dtype=np.uint8)
        self.warnings = []                       # texels set by pixel() or feature() that no one sees
        self._texels = None

    @classmethod
    def for_mob(cls, mob_id: str, root: Path = ROOT) -> "Sheet":
        return cls(bbmodel.load(root / "mobs" / mob_id / f"{mob_id}.bbmodel"))

    def cube(self, name: str):
        """The cube named `name` (its .size, .from_, .to), for rules that depend on where it sits."""
        found = [c for c in self.model.cubes if c.name == name]
        if len(found) != 1:
            raise KeyError(f"{len(found)} cubes are named {name!r}; name each cube once")
        return found[0]

    def faces(self, cube: str) -> dict:
        """Face name -> (u0, v0, u1, v1), the face's rectangle in texels."""
        return {f: tuple(int(round(x)) for x in r) for f, r in geometry.face_rects(self.cube(cube)).items()}

    def fill(self, cube: str, colours: list, base: int, faces=geometry.FACES, seed: int = 0,
             noise: float = 0.0) -> None:
        """Paint faces with ramp colour `base`, shaded by the rules below.

        up one shade lighter, down one darker; on side faces the top row one
        lighter and the bottom row one darker; with noise > 0 that share
        of texels moves one shade, lighter towards the top left of the face
        (the light comes from there) and darker towards the bottom right.
        """
        rects = self.faces(cube)
        index = self.model.cubes.index(self.cube(cube))
        for face in faces:
            u0, v0, u1, v1 = rects[face]
            w, h = u1 - u0, v1 - v0
            for y in range(h):
                for x in range(w):
                    shade = base + FACE_SHIFT[face]
                    if face in SIDES and h > 2:
                        shade += 1 if y == 0 else -1 if y == h - 1 else 0
                    if noise and texel_noise(seed, index, geometry.FACES.index(face), x, y) < noise:
                        shade += 1 if (x + 0.5) / w + (y + 0.5) / h < 1 else -1
                    colour = colours[max(0, min(len(colours) - 1, shade))]
                    self.pixels[v0 + y, u0 + x] = (*colour, 255)

    def paint(self, cube: str, face: str, shades, colours: list) -> None:
        """Paint a face from a grid of ramp indices, rows top to bottom as `faces` counts them;
        indices outside the ramp clamp to its ends. ValueError if the grid is not the face's size."""
        u0, v0, u1, v1 = self.faces(cube)[face]
        grid = np.asarray(shades)
        if grid.shape != (v1 - v0, u1 - u0):
            raise ValueError(f"{cube} {face} is {u1 - u0}x{v1 - v0} (w x h); the grid has shape {grid.shape} (rows, columns)")
        self.pixels[v0:v1, u0:u1, :3] = np.array(colours, dtype=np.uint8)[np.clip(grid, 0, len(colours) - 1)]
        self.pixels[v0:v1, u0:u1, 3] = 255

    def shades(self, cube: str, face: str, colours: list) -> np.ndarray:
        """A face read back as ramp indices, rows top to bottom; -1 where a texel is not in the ramp."""
        u0, v0, u1, v1 = self.faces(cube)[face]
        block = self.pixels[v0:v1, u0:u1]
        out = np.full(block.shape[:2], -1)
        for i, colour in enumerate(colours):
            out[(block[..., :3] == colour).all(-1) & (block[..., 3] > 0)] = i
        return out

    def pixel(self, cube: str, face: str, x: int, y: int, colour) -> None:
        """Set one texel on a face; IndexError if (x, y) is outside it."""
        u0, v0, u1, v1 = self.faces(cube)[face]
        if not (0 <= x < u1 - u0 and 0 <= y < v1 - v0):
            raise IndexError(f"{cube} {face} is {u1 - u0}x{v1 - v0}; ({x}, {y}) is outside")
        self.pixels[v0 + y, u0 + x] = (*_rgb(colour), 255)
        self._warn_hidden(cube, face, [(x, y)])

    @property
    def texels(self) -> modelspace.Texels:
        """Every texel of the model in model space (modelspace.Texels), computed once."""
        if self._texels is None:
            self._texels = modelspace.texel_field(self.model)
            self._index = {uv: i for i, uv in enumerate(zip(self._texels.u.tolist(), self._texels.v.tolist()))}
        return self._texels

    def shade(self, colours: list, rule, cubes=None, faces=None, where=None) -> None:
        """Paint texels from a rule in model space: rule(p) gets the selected texels as
        arrays (p.x, p.y, p.z, p.normal, p.cube, p.face, p.hidden, p.joint, p.noise(...),
        see modelspace.Texels) and returns a ramp index per texel, or one for all. Indices
        are rounded down and clamped to the ramp; NaN leaves a texel as it is. `cubes` and
        `faces` (a name or a list) limit which texels the rule sees; so does `where`, a rule
        that returns True for the texels to paint (a stripe or spot mask for a second ramp)."""
        p = self._select(cubes, faces, where)
        value = np.broadcast_to(np.asarray(rule(p) if callable(rule) else rule, dtype=np.float64), (len(p),))
        keep = ~np.isnan(value)
        index = np.clip(np.floor(value[keep]), 0, len(colours) - 1).astype(int)
        self.pixels[p.v[keep], p.u[keep], :3] = np.array(colours, dtype=np.uint8)[index]
        self.pixels[p.v[keep], p.u[keep], 3] = 255

    def clear(self, where=None, cubes=None, faces=None) -> None:
        """Make texels transparent (a ragged edge on a plane, a gap in a fringe): the texels that
        `cubes`, `faces` and `where` (a rule returning True per texel) select, as in shade()."""
        p = self._select(cubes, faces, where)
        self.pixels[p.v, p.u] = 0

    def _select(self, cubes, faces, where) -> modelspace.Texels:
        p = self.texels
        mask = np.ones(len(p), dtype=bool)
        for names, column, known in ((cubes, p.cube, {c.name for c in self.model.cubes}),
                                     (faces, p.face, set(geometry.FACES))):
            if names is None:
                continue
            names = [names] if isinstance(names, str) else list(names)
            unknown = [n for n in names if n not in known]
            if unknown:
                raise KeyError(f"no such cube or face: {', '.join(unknown)}")
            mask &= np.isin(column, names)
        p = p[mask]
        if where is not None:
            p = p[np.broadcast_to(np.asarray(where(p), dtype=bool), (len(p),))]
        return p

    def match_flush(self) -> int:
        """Where faces of two cubes lie in one plane and overlap (a leg's top row on the body's side), give
        both the colours of the cube that comes first in the model, so they cannot flicker in the game.
        Call it last in texture.py. Returns how many texels changed."""
        p = self.texels
        order = {c.name: n for n, c in enumerate(self.model.cubes)}
        changed = 0
        for i, j in modelspace.flush_pairs(self.model, p):
            if order[str(p.cube[j])] < order[str(p.cube[i])]:
                source, target = self.pixels[p.v[j], p.u[j]], (p.v[i], p.u[i])
                if source[3] and self.pixels[target][3] and (self.pixels[target] != source).any():
                    self.pixels[target] = source
                    changed += 1
        return changed

    def hidden(self) -> dict:
        """Cube name -> how many of its texels another cube covers in the rest pose."""
        p = self.texels
        return {c.name: int(p.hidden[p.cube == c.name].sum()) for c in self.model.cubes}

    def feature(self, cube: str, face: str, template: str, ramps: dict, at=(0, 0), mirror: bool = False) -> None:
        """Paint a small grid written as ascii_face prints it (b2 c0 .. a3; '..' leaves the
        texel alone; `ramps` maps the letters) on a face, its top left cell at `at`. With
        mirror=True it is also painted at its mirror image across the mob's middle (x = 0):
        the other half of a face that straddles the middle, or the twin cube's face."""
        rows = [line.split() for line in textwrap.dedent(template).strip("\n").splitlines() if line.strip()]
        u0, v0, u1, v1 = self.faces(cube)[face]
        x0, y0 = at
        if len({len(r) for r in rows}) > 1:
            raise ValueError(f"feature on {cube} {face}: the template's rows differ in length")
        if not (0 <= x0 and 0 <= y0 and x0 + len(rows[0]) <= u1 - u0 and y0 + len(rows) <= v1 - v0):
            raise IndexError(f"{cube} {face} is {u1 - u0}x{v1 - v0}; a {len(rows[0])}x{len(rows)} template "
                             f"at {tuple(at)} does not fit")
        cells = []
        for y, row in enumerate(rows):
            for x, cell in enumerate(row):
                if cell == "..":
                    continue
                colours = ramps.get(cell[:1])
                if colours is None or not cell[1:].isdigit() or int(cell[1:]) >= len(colours):
                    raise ValueError(f"feature on {cube} {face}: cell {cell!r} (row {y}, column {x}) is not "
                                     f"a letter of {sorted(ramps)} and an index in that ramp, or '..'")
                cells.append((u0 + x0 + x, v0 + y0 + y, colours[int(cell[1:])]))
        if mirror:
            cells += [(u, v, colour) for (u, v), colour in zip(self._mirrored([(u, v) for u, v, _ in cells]),
                                                               [c for _, _, c in cells])]
        p = self.texels
        for u, v, colour in cells:
            self.pixels[v, u] = (*colour, 255)
            i = self._index[u, v]
            self._warn_hidden(str(p.cube[i]), str(p.face[i]), [(int(p.fx[i]), int(p.fy[i]))])

    def _mirrored(self, sheet_texels: list) -> list:
        """The sheet texel at the mirror image (x negated, normal's x negated) of each one."""
        p = self.texels
        key = lambda i, s: (s * p.x[i], p.y[i], p.z[i], s * p.nx[i], p.ny[i], p.nz[i])
        at = {key(i, 1): i for i in range(len(p))}
        out = []
        for u, v in sheet_texels:
            j = at.get(key(self._index[u, v], -1))
            if j is None:
                raise ValueError(f"texel ({u}, {v}) on the sheet has no mirror image: the model is not "
                                 "symmetric there")
            out.append((int(p.u[j]), int(p.v[j])))
        return out

    def _warn_hidden(self, cube: str, face: str, spots: list) -> None:
        p = self.texels
        on_face = p[(p.cube == cube) & (p.face == face) & p.hidden]
        hidden = set(zip(on_face.fx.tolist(), on_face.fy.tolist()))
        for x, y in spots:
            if (x, y) in hidden:
                self.warnings.append(f"{cube} {face} ({x}, {y}) is hidden inside another cube")

    @property
    def image(self) -> Image.Image:
        return Image.fromarray(self.pixels)

    def save(self, path) -> None:
        self.image.save(Path(path), format="PNG")


def break_up(rule, shift: float = 1.5, scale: float = 3.0, speckle: float = 0.06, seed: int = 0,
             mirror: bool = False):
    """A rule for Sheet.shade that paints `rule` (a rule or a number) broken up the vanilla way:
    shifted by clumped noise `scale` texels across (up to shift / 2 a step each way), then dithered,
    so the step is on average the value (3.3 is step 4 on 30% of its texels, scattered) and every
    border between steps is broken; plus a share `speckle` of single texels a step lighter or darker.
    A flat 3 so keeps step 3 on about two thirds of its texels, with 2 and 4 mixed in in small clumps.
    NaN stays NaN; values beyond the ramp still clamp to its ends, flat. Deterministic; the two
    sides differ unless mirror=True."""
    def broken(p):
        value = np.asarray(rule(p) if callable(rule) else rule, dtype=np.float64)
        value = value + shift * (p.noise(scale, seed, mirror) - 0.5) + p.grain(seed, mirror)
        dots = p.grain(seed + 1, mirror)
        return np.floor(value) + (dots > 1 - speckle / 2) - (dots < speckle / 2)
    return broken


def _runs(grid: np.ndarray, drawn: np.ndarray) -> tuple:
    """The largest 4-connected one-colour patch (texels) and one-colour square (side) of a face."""
    h, w = grid.shape
    seen, patch = ~drawn, 0
    for y0, x0 in zip(*np.nonzero(drawn)):
        if seen[y0, x0]:
            continue
        seen[y0, x0], stack, size = True, [(y0, x0)], 0
        while stack:
            y, x = stack.pop()
            size += 1
            for v, u in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
                if 0 <= v < h and 0 <= u < w and not seen[v, u] and grid[v, u] == grid[y, x]:
                    seen[v, u] = True
                    stack.append((v, u))
        patch = max(patch, size)
    side = np.where(drawn, 1, 0)
    for y in range(1, h):
        for x in range(1, w):
            if drawn[y, x] and grid[y, x] == grid[y - 1, x] == grid[y, x - 1] == grid[y - 1, x - 1]:
                side[y, x] += min(side[y - 1, x], side[y, x - 1], side[y - 1, x - 1])
    return patch, int(side.max(initial=0))


def _packed(pixels: np.ndarray) -> np.ndarray:
    rgb = pixels[..., :3].astype(np.int64)
    return (rgb[..., 0] << 16) | (rgb[..., 1] << 8) | rgb[..., 2]


def colour_count(pixels: np.ndarray) -> int:
    """How many colours the non-transparent texels of an RGBA array use."""
    return len(np.unique(_packed(pixels)[pixels[..., 3] > 0]))


@dataclass
class FaceStats:
    cube: str
    face: str
    drawn: int          # texels seen in the rest pose (not hidden, not transparent)
    patch: int          # the largest 4-connected patch of one colour, texels
    square: int         # the side of the largest square of one colour, texels
    colours: int        # distinct colours on the drawn texels

    def line(self) -> str:
        share = round(100 * self.patch / self.drawn) if self.drawn else 0
        return (f"{self.drawn} texels seen: largest one-colour patch {self.patch} ({share}%), "
                f"square {self.square}x{self.square}; {self.colours} colours")


def face_stats(sheet: Sheet, p: modelspace.Texels = None) -> list:
    """FaceStats for every face with texels seen, from the sheet's pixels: how flat each one reads.
    `p` is the sheet's texel field if already computed."""
    p = sheet.texels if p is None else p
    colour = _packed(sheet.pixels)
    out = []
    for cube in sheet.model.cubes:
        for face, (u0, v0, u1, v1) in sheet.faces(cube.name).items():
            on = p[(p.cube == cube.name) & (p.face == face)]
            if len(on) == 0:
                continue
            drawn = np.zeros((v1 - v0, u1 - u0), dtype=bool)
            drawn[on.fy, on.fx] = ~on.hidden
            drawn &= sheet.pixels[v0:v1, u0:u1, 3] > 0
            if drawn.any():
                grid = colour[v0:v1, u0:u1]
                out.append(FaceStats(cube.name, face, int(drawn.sum()), *_runs(grid, drawn),
                                     len(np.unique(grid[drawn]))))
    return out


def compare(old: bbmodel.Model, new: bbmodel.Model) -> list:
    """How the first texture changed between two builds, per cube: for a cube of the same size,
    the share of its texels left as they were; cubes whose size changed, added or removed."""
    images = [np.array(m.textures[0].image().convert("RGBA")) if m.textures else None for m in (old, new)]
    if any(i is None for i in images):
        return ["texture: not in both builds; nothing to compare"]
    before, after = ({c.name: c for c in m.cubes} for m in (old, new))
    kept, changed, resized = [], [], []
    for name, cube in after.items():
        if name not in before:
            resized.append(f"{name} added")
            continue
        a, b = before[name], cube
        if tuple(a.size) != tuple(b.size):
            resized.append(f"{name} {'x'.join(f'{s:g}' for s in a.size)} -> {'x'.join(f'{s:g}' for s in b.size)}")
            continue
        same = total = 0
        for (face, ra), rb in zip(geometry.face_rects(a).items(), geometry.face_rects(b).values()):
            u0, v0, u1, v1 = (int(round(x)) for x in ra)
            s0, t0, s1, t1 = (int(round(x)) for x in rb)
            block_a, block_b = images[0][v0:v1, u0:u1], images[1][t0:t1, s0:s1]
            same += int((block_a == block_b).all(-1).sum())
            total += block_a.shape[0] * block_a.shape[1]
        (kept if same == total else changed).append((name, same / total if total else 1.0))
    resized += [f"{name} removed" for name in before if name not in after]
    lines = [f"texture: {len(kept)} of {len(kept) + len(changed)} cubes of the same size unchanged"
             + (f"; changed: " + ", ".join(f"{n} {round(100 * s)}% unchanged" for n, s in changed) if changed else "")]
    if resized:
        lines.append("size changed: " + ", ".join(resized))
    return lines


# Short diagonal strokes, offsets (dx, dy) from a stroke's corner.
STROKES = (
    ((0, 0), (0, 1), (1, 1), (1, 2)),                      # steps down to the right
    ((0, 1), (0, 2), (1, 0), (1, 1)),                      # steps up to the right
    ((0, 0), (0, 1), (1, 1), (1, 2), (2, 2), (2, 3)),      # a longer three-step stroke
)


def strokes(grid: np.ndarray, key: tuple, share: float = 0.55, light: int = None, lighten: float = 0.25,
            lo: int = 0, hi: int = 255) -> None:
    """Clumped variation, in place on a face's grid of ramp indices: one stroke from STROKES in
    `share` of the face's 4x4 cells, one shade darker than what lies under it. Where a stroke
    starts on a shade of at least `light`, a share `lighten` of the cells gets a lighter stroke
    instead. Shades stay within lo..hi. `key` (say (seed, face number)) fixes the pattern."""
    h, w = grid.shape
    for cy in range(0, h, 4):
        for cx in range(0, w, 4):
            n = texel_noise(*key, cx, cy, 11)
            if n > share:
                continue
            shape = STROKES[int(texel_noise(*key, cx, cy, 12) * len(STROKES))]
            ox = cx + int(texel_noise(*key, cx, cy, 13) * 3)
            oy = cy + int(texel_noise(*key, cx, cy, 14) * 3) - 1
            anchor = grid[max(0, min(oy, h - 1)), min(ox, w - 1)]
            delta = 1 if light is not None and anchor >= light and n < lighten else -1
            for dx, dy in shape:
                if 0 <= ox + dx < w and 0 <= oy + dy < h:
                    grid[oy + dy, ox + dx] = max(lo, min(hi, grid[oy + dy, ox + dx] + delta))


def ascii_face(sheet: Sheet, cube: str, face: str, ramps: dict) -> str:
    """A face as text, one cell per texel: the ramp's letter and the index in it (b3), '..' for
    transparent and '??' for a colour in none of the ramps. `ramps` maps a letter to a ramp."""
    u0, v0, u1, v1 = sheet.faces(cube)[face]
    cells = np.where(sheet.pixels[v0:v1, u0:u1, 3] > 0, "??", "..").astype(object)
    for letter, colours in reversed(list(ramps.items())):     # the first ramp wins a shared colour
        found = sheet.shades(cube, face, colours)
        cells[found >= 0] = np.char.add(letter, found[found >= 0].astype(str))
    return "\n".join(" ".join(row) for row in cells)
