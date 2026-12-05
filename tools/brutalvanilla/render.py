"""A small software renderer for preview sheets: orthographic, depth buffer,
nearest-neighbour texels, fixed face brightness by orientation.

Every view carries its own direction markers (which way the mob faces, which of
its sides you see, an axis gizmo) and, where the screen axes are world axes, a
texel ruler, so one image alone says what it shows. A view also keeps an id
buffer: for each pixel, the cube face and texel drawn there (`Canvas.pick`).

Output must be identical on every OS, so screen coordinates are snapped to a
fine grid (that hides last-bit differences of sin/cos between C libraries),
axis-aligned views use exact rotations, and text uses the built-in pixel font.
"""
import math

import numpy as np
from PIL import Image

from . import bbmodel, geometry
from .font import draw_text, text_width

SHEET_SCALE = 4               # pixels per model unit (texel) on the committed overview sheets
VIEW_SCALE = 10               # pixels per model unit on single views and close-ups
CAMERA_SIZE = (640, 480)      # pixels of a free camera view
MARGIN = 14
HEADER_HEIGHT = 40            # what you see and the axis gizmo
LABEL_HEIGHT = 10
BACKGROUND = (226, 229, 233)
GROUND = (120, 120, 120)
REFERENCE = (58, 92, 150)
LABEL = (40, 40, 40)
RULER = (70, 70, 70)
UNTEXTURED = (170, 170, 170)
EDGE_DARKEN = 0.72              # flat grey: the brightness of a box's outline, one pixel wide
GIZMO = {"front": (190, 40, 40), "mob's left": (30, 130, 50), "up": (40, 70, 170)}

# Face brightness by orientation, close to the game's flat entity look and kept
# bright enough that texture colours read on every view: top 1, sides between, bottom darkest.
TOP, FRONT_BACK, LEFT_RIGHT, BOTTOM = 1.0, 0.9, 0.8, 0.6

VIEWS = {   # (yaw, pitch) in degrees; yaw 0 looks at the mob's face, 90 at its left side
    "front": (0, 0),
    "back": (180, 0),
    "left": (90, 0),             # the mob's own left side
    "right": (270, 0),
    "top": (180, 90),            # from above, the mob's front at the top of the image
    "three_quarter": (45, 30),
}
VIEW_LABELS = {"front": "front", "back": "back", "left": "left", "right": "right", "top": "top",
               "three_quarter": "three-quarter"}

# The mob's own directions in Blockbench coordinates (it faces -z; +x is its right).
DIRECTIONS = {"front": (0, 0, -1), "back": (0, 0, 1), "mob's left": (-1, 0, 0), "mob's right": (1, 0, 0),
              "top": (0, 1, 0), "underside": (0, -1, 0)}
FACE_SIDES = {"north": "front", "south": "back", "east": "mob's right", "west": "mob's left",
              "up": "top", "down": "underside"}


def _cos_sin(degrees: float):
    """Exact at quarter turns, so the named views are identical on every OS."""
    q = degrees / 90
    if q == int(q):
        return ((1.0, 0.0), (0.0, 1.0), (-1.0, 0.0), (0.0, -1.0))[int(q) % 4]
    a = math.radians(degrees)
    return math.cos(a), math.sin(a)


def camera_basis(yaw: float, pitch: float):
    """(right, up, toward) unit vectors; screen x = p.right, y = p.up, depth = p.toward.

    toward points from the mob to the camera: yaw turns it from the mob's front
    (-z) towards its left (-x), pitch raises it.
    """
    cy, sy = _cos_sin(yaw)
    cp, sp = _cos_sin(pitch)
    toward = np.array([-sy * cp, sp, -cy * cp])
    up = np.array([sy * sp, cp, cy * sp])
    return np.cross(up, toward), up, toward


def view_basis(name: str):
    return camera_basis(*VIEWS[name])


def _snap(a):
    return np.round(np.asarray(a, dtype=np.float64) * 4096) / 4096


def project(points, basis):
    right, up, toward = basis
    p = np.asarray(points, dtype=np.float64)
    return _snap(np.stack([p @ right, p @ up, p @ toward], axis=-1))


def shade(normal) -> float:
    """A convex mix of the face brightnesses by the squared normal components."""
    n = np.asarray(normal, dtype=np.float64)
    light = n[0] ** 2 * LEFT_RIGHT + n[2] ** 2 * FRONT_BACK + n[1] ** 2 * (TOP if n[1] > 0 else BOTTOM)
    return round(min(1.0, light) * 256) / 256


def part_path(cube) -> str:
    """The groups from the root down to the cube, joined by '/'."""
    names = []
    group = cube.parent
    while group is not None:
        names.append(group.name)
        group = group.parent
    return "/".join(reversed(names))


class Canvas:
    """An RGB image with a depth buffer and an id buffer (quad index and texel per pixel)."""

    def __init__(self, width: int, height: int, ppu: float, basis, origin):
        self.ppu = ppu
        self.basis = basis
        self.origin = origin            # the pixel of screen (0, 0)
        self.rgb = np.empty((height, width, 3), dtype=np.uint8)
        self.rgb[:] = BACKGROUND
        self.depth = np.full((height, width), -np.inf)
        self.ids = np.full((height, width), -1, dtype=np.int32)
        self.texels = np.zeros((height, width, 2), dtype=np.int32)
        self.quads = []                 # ids index into this

    def to_px(self, screen):
        """Screen units -> pixel coordinates (x, y, depth)."""
        s = np.asarray(screen)
        return np.stack([self.origin[0] + s[..., 0] * self.ppu, self.origin[1] - s[..., 1] * self.ppu, s[..., 2]],
                        axis=-1)

    def triangle(self, p, uv, texture, rect, base_shade, index):
        """Fill one triangle: p is 3 x (px, py, depth), uv 3 x 2 texel coordinates."""
        h, w = self.depth.shape
        x0, x1 = max(int(math.floor(p[:, 0].min())), 0), min(int(math.ceil(p[:, 0].max())), w)
        y0, y1 = max(int(math.floor(p[:, 1].min())), 0), min(int(math.ceil(p[:, 1].max())), h)
        if x0 >= x1 or y0 >= y1:
            return
        area = (p[1, 0] - p[0, 0]) * (p[2, 1] - p[0, 1]) - (p[2, 0] - p[0, 0]) * (p[1, 1] - p[0, 1])
        if abs(area) < 1e-9:
            return
        xs, ys = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        w0 = ((p[1, 0] - xs) * (p[2, 1] - ys) - (p[2, 0] - xs) * (p[1, 1] - ys)) / area
        w1 = ((p[2, 0] - xs) * (p[0, 1] - ys) - (p[0, 0] - xs) * (p[2, 1] - ys)) / area
        w2 = 1.0 - w0 - w1
        inside = (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
        z = w0 * p[0, 2] + w1 * p[1, 2] + w2 * p[2, 2]
        region = self.depth[y0:y1, x0:x1]
        inside &= z > region
        if not inside.any():
            return
        u = w0 * uv[0, 0] + w1 * uv[1, 0] + w2 * uv[2, 0]
        v = w0 * uv[0, 1] + w1 * uv[1, 1] + w2 * uv[2, 1]
        # Nearest texel, kept inside the face's own rectangle so edges never bleed.
        tu = np.clip(np.floor(u), rect[0], rect[2] - 1).astype(np.int32)
        tv = np.clip(np.floor(v), rect[1], rect[3] - 1).astype(np.int32)
        if texture is None:
            color = np.broadcast_to(np.array(UNTEXTURED, dtype=np.float64), inside.shape + (3,))
            color = np.where(self._face_edge(p, uv, u, v, rect, area)[..., None], color * EDGE_DARKEN, color)
        else:
            th, tw = texture.shape[:2]
            valid = (tu >= 0) & (tu < tw) & (tv >= 0) & (tv < th)
            texel = texture[np.clip(tv, 0, th - 1), np.clip(tu, 0, tw - 1)]
            inside &= valid & (texel[..., 3] >= 26)      # the game's cutout threshold, alpha 0.1
            color = texel[..., :3].astype(np.float64)
        out = np.floor(color * base_shade + 0.5).clip(0, 255).astype(np.uint8)
        self.rgb[y0:y1, x0:x1][inside] = out[inside]
        region[inside] = z[inside]
        self.ids[y0:y1, x0:x1][inside] = index
        self.texels[y0:y1, x0:x1][inside] = np.stack([tu, tv], axis=-1)[inside]

    @staticmethod
    def _face_edge(p, uv, u, v, rect, area):
        """Pixels within one pixel of the face's own rectangle edge: in flat grey the boxes' outlines, so a
        box in front of another of the same grey still reads (the review page's viewer draws the same)."""
        # the change of the texel coordinates per pixel step, from the barycentric weights (affine per triangle)
        dx = np.array([p[1, 1] - p[2, 1], p[2, 1] - p[0, 1], p[0, 1] - p[1, 1]]) / area
        dy = np.array([p[2, 0] - p[1, 0], p[0, 0] - p[2, 0], p[1, 0] - p[0, 0]]) / area
        reach_u = abs(dx @ uv[:, 0]) + abs(dy @ uv[:, 0])
        reach_v = abs(dx @ uv[:, 1]) + abs(dy @ uv[:, 1])
        return ((np.minimum(u - rect[0], rect[2] - u) < reach_u)
                | (np.minimum(v - rect[1], rect[3] - v) < reach_v))

    def line(self, a, b, color, depth_test=True):
        """A one-pixel line between two pixel-space points; hidden behind the model when depth_test."""
        h, w = self.depth.shape
        steps = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 2) + 1
        for i in range(steps + 1):
            t = i / steps
            x = int(math.floor(a[0] + (b[0] - a[0]) * t))
            y = int(math.floor(a[1] + (b[1] - a[1]) * t))
            z = a[2] + (b[2] - a[2]) * t
            if 0 <= x < w and 0 <= y < h and (not depth_test or z >= self.depth[y, x] - 0.05):
                self.rgb[y, x] = color

    def pick(self, x: int, y: int):
        """What is drawn at pixel (x, y): part path, cube, face, texel, the point in model units and the part's
        pivot at rest (what it turns about); or None."""
        h, w = self.ids.shape
        if not (0 <= x < w and 0 <= y < h) or self.ids[y, x] < 0:
            return None
        q = self.quads[self.ids[y, x]]
        right, up, toward = self.basis
        sx = (x + 0.5 - self.origin[0]) / self.ppu
        sy = (self.origin[1] - (y + 0.5)) / self.ppu
        point = right * sx + up * sy + toward * self.depth[y, x]
        return {
            "pixel": [int(x), int(y)],
            "part": part_path(q.cube),
            "cube": q.cube.name,
            "face": q.face,
            "side": FACE_SIDES[q.face],
            "texel": [int(t) for t in self.texels[y, x]],
            "position": [round(float(c), 2) + 0.0 for c in point],
            "pivot": None if q.cube.parent is None else [float(c) + 0.0 for c in q.cube.parent.origin],
        }


def draw_quads(canvas, quads, texture):
    toward = canvas.basis[2]
    for q in quads:
        if float(q.normal @ toward) <= 1e-9:          # back faces are culled, as in the game
            continue
        if q.rect[2] <= q.rect[0] or q.rect[3] <= q.rect[1]:
            continue                                  # a zero-size face of a flat cube
        p = canvas.to_px(project(q.points, canvas.basis))
        s = shade(q.normal)
        canvas.quads.append(q)
        for tri in ((0, 1, 2), (0, 2, 3)):
            canvas.triangle(p[list(tri)], q.uvs[list(tri)], texture, q.rect, s, len(canvas.quads) - 1)


def _box_edges(lo, hi):
    lo, hi = np.asarray(lo, float), np.asarray(hi, float)
    corners = [np.array([(lo, hi)[i >> 2 & 1][0], (lo, hi)[i >> 1 & 1][1], (lo, hi)[i & 1][2]]) for i in range(8)]
    return [(corners[a], corners[b]) for a in range(8) for b in range(a + 1, 8)
            if bin(a ^ b).count("1") == 1]


def reference_edges(quads, basis):
    """World-space edges of the scale references and the ground, beside the mob on its right on screen.

    A one-block cube (16 units) and a 1.8-block figure (28.8 units, player proportions)
    stand on y = 0 next to the mob; the ground is a rectangle on y = 0 under all of it.
    """
    right = basis[0].copy()
    right[1] = 0.0
    right /= np.linalg.norm(right)
    pts = np.concatenate([q.points for q in quads]) if quads else np.zeros((1, 3))
    centre = (pts.min(axis=0) + pts.max(axis=0)) / 2
    centre[1] = 0.0
    reach = float((pts @ right).max() - centre @ right)
    cube_at = centre + right * (reach + 6 + 8)
    figure_at = centre + right * (reach + 6 + 16 + 6 + 7.2)
    edges = []
    edges += _box_edges(cube_at + (-8, 0, -8), cube_at + (8, 16, 8))
    f = figure_at
    edges += _box_edges(f + (-3.6, 0, -1.8), f + (3.6, 10.8, 1.8))           # legs
    edges += _box_edges(f + (-7.2, 10.8, -1.8), f + (7.2, 21.6, 1.8))        # body and arms
    edges += _box_edges(f + (-3.6, 21.6, -3.6), f + (3.6, 28.8, 3.6))        # head
    ends = np.array([e for pair in edges for e in pair] + list(pts))
    return edges, _ground(ends)


def _ground(points):
    """The edges of a rectangle on y = 0 around the points, 4 units wider on each side."""
    lo, hi = points.min(axis=0) - 4, points.max(axis=0) + 4
    c = [(lo[0], lo[2]), (hi[0], lo[2]), (hi[0], hi[2]), (lo[0], hi[2])]
    return [(np.array([c[i][0], 0, c[i][1]]), np.array([c[(i + 1) % 4][0], 0, c[(i + 1) % 4][1]]))
            for i in range(4)]


def _bounds(points, basis):
    s = project(points, basis)
    return s[:, 0].min(), s[:, 0].max(), s[:, 1].min(), s[:, 1].max()


def _union(a, b):
    return (min(a[0], b[0]), max(a[1], b[1]), min(a[2], b[2]), max(a[3], b[3]))


def _size(bounds, ppu):
    return (int(math.ceil((bounds[1] - bounds[0]) * ppu)) + 2 * MARGIN,
            int(math.ceil((bounds[3] - bounds[2]) * ppu)) + 2 * MARGIN + HEADER_HEIGHT + LABEL_HEIGHT)


def _fit_origin(size, bounds, ppu):
    """Whole-pixel origin that centres the bounds; it keeps texel edges on pixel edges in the straight views."""
    cw, ch = size
    return (round((cw - (bounds[1] - bounds[0]) * ppu) / 2 - bounds[0] * ppu),
            HEADER_HEIGHT + round((ch - HEADER_HEIGHT - LABEL_HEIGHT - (bounds[3] - bounds[2]) * ppu) / 2
                                  + bounds[3] * ppu))


# --- direction markers -------------------------------------------------------------------------

def visible_sides(basis) -> list:
    """The mob's sides facing the camera, most directly facing first."""
    toward = basis[2]
    facing = [(float(np.dot(d, toward)), name) for name, d in DIRECTIONS.items()]
    return [name for dot, name in sorted(facing, key=lambda f: -f[0]) if dot > 0.3]


def edge_labels(basis) -> dict:
    """Screen edge (left, right, up, down) -> the mob's direction pointing there, among its front, back
    and two sides that are not turned away from the camera."""
    right, up, toward = basis
    found = {}
    for edge, axis, sign in (("left", right, -1), ("right", right, 1), ("up", up, 1), ("down", up, -1)):
        best = None
        for name in ("front", "back", "mob's left", "mob's right"):
            d = np.array(DIRECTIONS[name])
            along = sign * float(d @ axis)
            if along >= 0.5 and float(d @ toward) >= -0.1 and (best is None or along > best[0] + 1e-9):
                best = (along, name)
        found[edge] = best[1] if best else None
    return found


def _header_text(basis) -> str:
    return "you see: " + (", ".join(visible_sides(basis)) or "an edge")


def _row_texts(basis, label):
    edges = edge_labels(basis)
    left = f"< {edges['left']}" if edges["left"] else ""
    right = f"{edges['right']} >" if edges["right"] else ""
    centre = label + (f"   v {edges['down']}" if edges["down"] else "")
    return left, centre, right


def min_width(basis, label) -> int:
    """The narrowest cell that fits the markers and the label row."""
    left, centre, right = _row_texts(basis, label)
    row = text_width(left) + text_width(centre) + text_width(right) + 24
    return max(row, text_width(_header_text(basis)) + 8, 120)


def _draw_gizmo(rgb, basis, cx, cy, length=10):
    """Arrows for the mob's front, its left and up; an arrow at or away from the camera becomes a dot."""
    right, up, toward = basis
    for name, d in (("up", (0, 1, 0)), ("mob's left", (-1, 0, 0)), ("front", (0, 0, -1))):
        d = np.array(d, dtype=np.float64)
        dx, dy = float(d @ right) * length, -float(d @ up) * length
        color = GIZMO[name]
        if math.hypot(dx, dy) < 0.35 * length:
            note = " (at you)" if float(d @ toward) > 0 else " (away)"
            rgb[cy - 1:cy + 2, cx - 1:cx + 2] = color
            text = name + note
            draw_text(rgb, cx - text_width(text) // 2, cy + 6, text, color)
            continue
        steps = int(max(abs(dx), abs(dy)) * 2) + 1
        for i in range(steps + 1):
            x, y = int(round(cx + dx * i / steps)), int(round(cy + dy * i / steps))
            if 0 <= y < rgb.shape[0] and 0 <= x < rgb.shape[1]:
                rgb[y, x] = color
        tx, ty = int(round(cx + dx)), int(round(cy + dy))
        rgb[max(ty - 1, 0):ty + 2, max(tx - 1, 0):tx + 2] = color
        x = tx + 3 if dx >= 0 else tx - 3 - text_width(name)
        y = ty - 2 + (3 if dy > 0.5 * length else -3 if dy < -0.5 * length else 0)
        draw_text(rgb, x, y, name, color)


def _draw_markers(canvas, label):
    rgb = canvas.rgb
    h, w = rgb.shape[:2]
    draw_text(rgb, 4, 3, _header_text(canvas.basis), LABEL)
    _draw_gizmo(rgb, canvas.basis, 52, 24)
    up = edge_labels(canvas.basis)["up"]
    if up:
        text = f"^ {up}"
        draw_text(rgb, max((w - text_width(text)) // 2, 110), HEADER_HEIGHT - 8, text, LABEL)
    left, centre, right = _row_texts(canvas.basis, label)
    y = h - LABEL_HEIGHT
    draw_text(rgb, 4, y, left, LABEL)
    draw_text(rgb, w - 4 - text_width(right), y, right, LABEL)
    draw_text(rgb, (w - text_width(centre)) // 2, y, centre, LABEL)


# --- ruler and grid ----------------------------------------------------------------------------

def _is_axis(v) -> bool:
    return bool(np.isclose(np.abs(v).max(), 1.0, atol=1e-12))


def _draw_ruler(canvas, span):
    """Texel ticks along the bottom and the left of the span's box, where the screen axes are world axes.

    Values count texels from the box's left and bottom edge (on the side views: from the ground).
    """
    right, up, _ = canvas.basis
    s = project(span, canvas.basis)
    lo_x, hi_x, lo_y, hi_y = s[:, 0].min(), s[:, 0].max(), s[:, 1].min(), s[:, 1].max()
    ppu = canvas.ppu
    step = 1 if ppu >= 3 else 2 if ppu >= 1.5 else 4
    every = next((n for n in (4, 8, 16, 32) if n * ppu >= 16), 64)
    rgb = canvas.rgb
    h, w = rgb.shape[:2]

    def put(x, y):
        if 0 <= x < w and 0 <= y < h:
            rgb[y, x] = RULER

    if _is_axis(right):
        x0 = int(math.floor(canvas.to_px(np.array([lo_x, lo_y, 0]))[0]))
        y = int(math.floor(canvas.to_px(np.array([lo_x, lo_y, 0]))[1])) + 2
        for k in range(0, int(math.floor(hi_x - lo_x + 1e-6)) + 1, step):
            x = min(x0 + int(round(k * ppu)), w - 1)
            major = k % every == 0
            for dy in range(4 if major else 2):
                put(x, y + dy)
            if major:
                draw_text(rgb, x - text_width(str(k)) // 2, y + 5, str(k), RULER)
    if _is_axis(up):
        y0 = int(math.floor(canvas.to_px(np.array([lo_x, lo_y, 0]))[1]))
        x = int(math.floor(canvas.to_px(np.array([lo_x, lo_y, 0]))[0])) - 3
        for k in range(0, int(math.floor(hi_y - lo_y + 1e-6)) + 1, step):
            y = max(y0 - int(round(k * ppu)), 0)
            major = k % every == 0
            for dx in range(4 if major else 2):
                put(x - dx, y)
            if major:
                draw_text(rgb, x - 6 - text_width(str(k)), y - 2, str(k), RULER)


def _draw_grid(canvas):
    """Darken the pixels where the texel (or the face) changes: the texel grid on the model's surface."""
    ids, tex = canvas.ids, canvas.texels
    edge = np.zeros(ids.shape, dtype=bool)
    on = ids >= 0
    edge[:, 1:] |= ((ids[:, 1:] != ids[:, :-1]) | (tex[:, 1:] != tex[:, :-1]).any(-1)) & on[:, 1:] & on[:, :-1]
    edge[1:, :] |= ((ids[1:] != ids[:-1]) | (tex[1:] != tex[:-1]).any(-1)) & on[1:] & on[:-1]
    canvas.rgb[edge] = (canvas.rgb[edge] * 0.6).astype(np.uint8)


def draw_view(size, basis, origin, quads, texture, lines, label, ppu, span=None, grid=False) -> Canvas:
    """One view with its markers; span (points) gets the texel ruler."""
    cw, ch = size
    canvas = Canvas(cw, ch, ppu, basis, origin)
    draw_quads(canvas, quads, texture)
    for (a, b), color in lines:
        pa, pb = canvas.to_px(project(np.array([a, b]), basis))
        canvas.line(pa, pb, color)
    if grid:
        _draw_grid(canvas)
    # A close-up's cut-off parts stop below the header and above the label.
    for rows in (slice(0, HEADER_HEIGHT), slice(ch - LABEL_HEIGHT - 2, ch)):
        canvas.rgb[rows] = BACKGROUND
        canvas.ids[rows] = -1
    if span is not None and len(span):
        _draw_ruler(canvas, span)
    _draw_markers(canvas, label)
    return canvas


def _compose(cells, columns, title) -> Image.Image:
    ch, cw = cells[0].shape[:2]
    rows = (len(cells) + columns - 1) // columns
    sheet = np.empty((rows * ch + 16, columns * cw, 3), dtype=np.uint8)
    sheet[:] = BACKGROUND
    draw_text(sheet, 6, 5, title, LABEL)
    for i, cell in enumerate(cells):
        x, y = (i % columns) * cw, 16 + (i // columns) * ch
        sheet[y:y + ch, x:x + cw] = cell
    return Image.fromarray(sheet)


def texture_array(model, mob_id: str):
    """The texture named after the mob (else the first) as an H x W x 4 array, or None (grey)."""
    textures = sorted(model.textures, key=lambda t: t.name.removesuffix(".png") != mob_id)
    if not textures:
        return None
    try:
        return np.array(textures[0].image())
    except Exception:
        return None


def _points(quads):
    return np.concatenate([q.points for q in quads]) if quads else np.zeros((1, 3))


def _turnaround_plans(quads) -> dict:
    """View name -> (basis, bounds, lines) with the scale references and the ground."""
    plans = {}
    for name in VIEWS:
        basis = view_basis(name)
        refs, ground = reference_edges(quads, basis)
        lines = [(e, REFERENCE) for e in refs] + [(e, GROUND) for e in ground]
        pts = np.concatenate([q.points for q in quads] + [np.array(e) for e, _ in lines])
        plans[name] = (basis, _bounds(pts, basis), lines)
    return plans


def turnaround(model, mob_id: str, ppu: int = SHEET_SCALE) -> Image.Image:
    texture = texture_array(model, mob_id)
    quads = geometry.posed_quads(model)
    plans = _turnaround_plans(quads)
    order = ("front", "back", "three_quarter", "left", "right", "top")
    sizes = [_size(plans[n][1], ppu) for n in order]
    cell = (max([s[0] for s in sizes] + [min_width(plans[n][0], VIEW_LABELS[n]) for n in order]),
            max(s[1] for s in sizes))
    span = _points(quads)
    cells = [draw_view(cell, plans[n][0], _fit_origin(cell, plans[n][1], ppu), quads, texture, plans[n][2],
                       VIEW_LABELS[n], ppu, span).rgb
             for n in order]
    title = f"{mob_id}  -  scale: 1 block cube, 1.8 block figure" + ("" if texture is not None else "  -  untextured")
    return _compose(cells, 3, title)


def part_cubes(model, part: str) -> set:
    """The cubes of a group and the groups inside it, or the cube of that name."""
    found = set()

    def walk(items, inside):
        for item in items:
            if isinstance(item, bbmodel.Group):
                walk(item.children, inside or item.name == part)
            elif inside or item.name == part:
                found.add(id(item))
    walk(model.roots, False)
    return found


def _part_points(model, quads, part):
    cubes = part_cubes(model, part)
    if not cubes:
        raise KeyError(f"no group or cube named {part!r}")
    return np.concatenate([q.points for q in quads if id(q.cube) in cubes])


def single_view(model, mob_id: str, name: str, ppu: int = VIEW_SCALE, part: str | None = None,
                margin: float = 4, grid: bool = False) -> Image.Image:
    """One view at rest; with a part, a close-up of it (the whole model is drawn, cropped to the part)."""
    texture = texture_array(model, mob_id)
    quads = geometry.posed_quads(model)
    basis, bounds, lines = _turnaround_plans(quads)[name]
    label = VIEW_LABELS[name]
    span = _points(quads)
    if part is not None:
        span = _part_points(model, quads, part)
        b = _bounds(span, basis)
        bounds = (b[0] - margin, b[1] + margin, b[2] - margin, b[3] + margin)
        lines = [line for line in lines if line[1] == GROUND]
        label = f"{label} - {part}"
    width, height = _size(bounds, ppu)
    size = (max(width, min_width(basis, label)), height)
    return Image.fromarray(draw_view(size, basis, _fit_origin(size, bounds, ppu), quads, texture, lines, label,
                                     ppu, span, grid).rgb)


def framing(rest_quads, model=None, part: str | None = None):
    """(centre, radius) of the bounding sphere a camera view frames: the model at rest, or a part."""
    frame = _points(rest_quads) if part is None else _part_points(model, rest_quads, part)
    centre = (frame.min(axis=0) + frame.max(axis=0)) / 2
    return centre, float(np.sqrt(((frame - centre) ** 2).sum(axis=1)).max()) + 2


def camera_scale(width: int, height: int, zoom: float, radius: float):
    """(pixels per unit, the pixel row of the framed centre) of a camera view of that size; the row
    leaves room for the header and the label row."""
    avail = min(width - 2 * MARGIN, height - HEADER_HEIGHT - LABEL_HEIGHT - 2 * MARGIN)
    return zoom * avail / (2 * radius), HEADER_HEIGHT + (height - HEADER_HEIGHT - LABEL_HEIGHT) / 2


def camera_view(model, mob_id: str, yaw: float, pitch: float, zoom: float = 1.0, size=CAMERA_SIZE,
                part: str | None = None, offsets: dict | None = None, textured: bool = True,
                grid: bool = False, label: str | None = None) -> Canvas:
    """A free orthographic camera of a fixed image size, framed on the model at rest (or on a part).

    Framing uses the bounding sphere of the rest pose, so orbiting and animating keep the scale;
    zoom multiplies it. The id buffer of the returned canvas answers `pick`.
    """
    rest = geometry.posed_quads(model)
    quads = rest if offsets is None else geometry.posed_quads(model, offsets)
    centre, radius = framing(rest, model, part)
    w, h = size
    ppu, origin_y = camera_scale(w, h, zoom, radius)
    basis = camera_basis(yaw, pitch)
    c = project(centre[None], basis)[0]
    origin = (w / 2 - c[0] * ppu, origin_y + c[1] * ppu)
    lines = [(e, GROUND) for e in _ground(_points(rest))]
    span = _points(quads) if part is None else _part_points(model, quads, part)
    if label is None:
        label = f"yaw {yaw:g} pitch {pitch:g} zoom {zoom:g}" + (f" - {part}" if part else "")
    texture = texture_array(model, mob_id) if textured else None
    return draw_view(size, basis, origin, quads, texture, lines, label, ppu, span, grid)


STRIP_VIEWS = ("left", "three_quarter")


def animation_frames(model, mob_id: str, animation, frames: int, ppu: int):
    """The poses of an animation: (times, {view: [one array per time]}), framed alike in every pose."""
    texture = texture_array(model, mob_id)
    times = geometry.sample_times(animation, frames)
    posed = [geometry.posed_quads(model, offsets) for offsets in geometry.poses_over(animation, times)]
    ground = _ground(np.concatenate([q.points for q in geometry.posed_quads(model)]))
    lines = [(e, GROUND) for e in ground]
    out = {}
    for name in STRIP_VIEWS:
        basis = view_basis(name)
        bounds = None
        for quads in posed:
            b = _bounds(np.concatenate([q.points for q in quads] + [np.array(e) for e in ground]), basis)
            bounds = b if bounds is None else _union(bounds, b)
        width, height = _size(bounds, ppu)
        size = (max(width, min_width(basis, "0.00s")), height)
        origin = _fit_origin(size, bounds, ppu)
        out[name] = [draw_view(size, basis, origin, quads, texture, lines, f"{t:.2f}s", ppu, _points(quads)).rgb
                     for t, quads in zip(times, posed)]
    return times, out


def animation_strip(model, mob_id: str, animation, frames: int, ppu: int = SHEET_SCALE) -> Image.Image:
    """One row per view in STRIP_VIEWS, one column per pose."""
    times, cells = animation_frames(model, mob_id, animation, frames, ppu)
    width = max(c[0].shape[1] for c in cells.values())
    height = max(c[0].shape[0] for c in cells.values())
    padded = []
    for name in STRIP_VIEWS:
        for cell in cells[name]:
            pad = np.empty((height, width, 3), dtype=np.uint8)
            pad[:] = BACKGROUND
            pad[:cell.shape[0], (width - cell.shape[1]) // 2:(width - cell.shape[1]) // 2 + cell.shape[1]] = cell
            padded.append(pad)
    title = f"{animation.name}  -  {len(times)} frames of {animation.length:g}s, {animation.loop}"
    return _compose(padded, len(times), title)


def mark_point(image: Image.Image, x: int, y: int) -> Image.Image:
    """A copy of the image with a crosshair at pixel (x, y), for a reviewer's note."""
    rgb = np.array(image.convert("RGB"))
    h, w = rgb.shape[:2]
    for d in range(-14, 15):
        if abs(d) < 3:
            continue
        for t in (0, 1):
            for px, py in ((x + d, y + t), (x + t, y + d)):
                if 0 <= px < w and 0 <= py < h:
                    rgb[py, px] = (230, 20, 160)
    return Image.fromarray(rgb)


def uv_map(model) -> Image.Image:
    """The texture (or a blank sheet) enlarged with every cube's face rectangles outlined and labelled.

    Labels are <cube number><face letter> (n e s w u d); the legend below names the cubes.
    """
    tw, th = model.resolution
    k = max(4, 1024 // max(tw, 1))
    base = np.full((th, tw, 4), 255, dtype=np.uint8)
    if model.textures:
        try:
            img = np.array(model.textures[0].image().resize((tw, th), Image.NEAREST))
            base = img
        except Exception:
            pass
    alpha = base[..., 3:4].astype(np.float64) / 255
    rgb = base[..., :3] * alpha + 255 * (1 - alpha)
    rgb = (rgb * 0.55 + 255 * 0.45).astype(np.uint8)                 # dimmed so outlines read
    big = np.repeat(np.repeat(rgb, k, axis=0), k, axis=1)
    cubes = [c for c in model.cubes if c.type == "cube"]
    legend_h = 14 * len(cubes) + 8
    img = np.empty((big.shape[0] + legend_h, big.shape[1], 3), dtype=np.uint8)
    img[:] = 255
    img[:big.shape[0]] = big
    palette = [(200, 40, 40), (30, 110, 200), (20, 140, 60), (170, 90, 10), (130, 50, 170), (0, 130, 130)]
    for n, cube in enumerate(cubes, 1):
        color = palette[(n - 1) % len(palette)]
        for face, (u0, v0, u1, v1) in geometry.face_rects(cube).items():
            if u1 <= u0 or v1 <= v0:
                continue
            x0, y0, x1, y1 = int(u0 * k), int(v0 * k), int(u1 * k) - 1, int(v1 * k) - 1
            img[y0, x0:x1 + 1] = img[y1, x0:x1 + 1] = color
            img[y0:y1 + 1, x0] = img[y0:y1 + 1, x1] = color
            label = f"{n}{face[0]}"
            if text_width(label) + 3 <= x1 - x0 and 8 <= y1 - y0:
                img[y0 + 1:y0 + 8, x0 + 1:x0 + text_width(label) + 3] = 255
                draw_text(img, x0 + 2, y0 + 2, label, color)
        u, v = cube.uv_offset
        w, h, d = cube.size
        line = f"{n} {cube.name}  offset {u:g},{v:g}  size {w:g}x{h:g}x{d:g}" + ("  mirrored" if cube.mirror else "")
        draw_text(img, 4, big.shape[0] + 4 + 14 * (n - 1), line, color, scale=2)
    return Image.fromarray(img)


# --- in-game distance ----------------------------------------------------------------------------

# The game's default field of view, 70 degrees, is the vertical angle of its perspective projection.
# On a window H pixels high a block (16 texels) at distance d blocks spans H / (2 d tan(35 deg)) pixels:
# 771 / d on 1080 pixels. It holds near the middle of the screen; the default window and other FOV
# settings, sprinting and the mob's own depth change it a little.
GAME_FOV = 70.0
GAME_HEIGHT = 1080
DISTANCES = (4, 8, 16, 32)
DISTANCE_VIEWS = ("three_quarter", "front")
GRASS = (98, 140, 62)        # a mid grass green
SUPERSAMPLE_PPU = 24          # rendered pixels per texel before averaging down


def pixels_per_block(distance: float) -> float:
    """Screen pixels one block spans at this distance on a GAME_HEIGHT window at GAME_FOV."""
    return GAME_HEIGHT / (2 * distance * math.tan(math.radians(GAME_FOV / 2)))


def _distance_cell(quads, texture, basis, ppt: float) -> np.ndarray:
    """The mob at ppt screen pixels per texel, by area averaging a render SUPERSAMPLE_PPU or finer.
    The background is BACKGROUND on the cell's left half and GRASS on its right half."""
    k = max(1, math.ceil(SUPERSAMPLE_PPU / ppt))
    b = _bounds(_points(quads), basis)
    w = int(math.ceil((b[1] - b[0]) * ppt)) + 2
    h = int(math.ceil((b[3] - b[2]) * ppt)) + 2
    hi = ppt * k
    canvas = Canvas(w * k, h * k, hi, basis, (k - b[0] * hi, k + b[3] * hi))
    draw_quads(canvas, quads, texture)
    background = np.empty_like(canvas.rgb)
    background[:, :w // 2 * k] = BACKGROUND
    background[:, w // 2 * k:] = GRASS
    rgb = np.where((canvas.ids >= 0)[..., None], canvas.rgb, background).astype(np.float64)
    return np.floor(rgb.reshape(h, k, w, k, 3).mean(axis=(1, 3)) + 0.5).astype(np.uint8)


def distance_sheet(model, mob_id: str) -> Image.Image:
    """The mob as large as it shows in the game at each of DISTANCES: a row per view, a column per
    distance; each cell half on a neutral, half on a grass background."""
    texture = texture_array(model, mob_id)
    quads = geometry.posed_quads(model)
    rows = [[_distance_cell(quads, texture, view_basis(name), pixels_per_block(d) / 16) for d in DISTANCES]
            for name in DISTANCE_VIEWS]
    gap, label_h = 6, 9
    widths = [max(max(r[i].shape[1] for r in rows), text_width(f"{d} blocks")) for i, d in enumerate(DISTANCES)]
    heights = [max(c.shape[0] for c in r) for r in rows]
    title = [f"{mob_id} at its size in the game: 1080 px high window, 70 deg vertical fov, "
             "left half neutral, right half grass",
             "px per block = 1080 / (2 d tan 35 deg) = " + ", ".join(
                 f"{pixels_per_block(d):.1f} at {d}" for d in DISTANCES)]
    top = 4 + 8 * len(title)
    width = max(gap + sum(w + gap for w in widths), max(text_width(t) for t in title) + 8)
    height = top + sum(label_h + h + gap for h in heights)
    sheet = np.empty((height, width, 3), dtype=np.uint8)
    sheet[:] = BACKGROUND
    for i, t in enumerate(title):
        draw_text(sheet, 4, 3 + 8 * i, t, LABEL)
    y = top
    for name, cells, h in zip(DISTANCE_VIEWS, rows, heights):
        x = gap
        for d, cell, w in zip(DISTANCES, cells, widths):
            ch, cw = cell.shape[:2]
            x0 = x + (w - cw) // 2
            sheet[y + label_h + h - ch:y + label_h + h, x0:x0 + cw] = cell
            draw_text(sheet, x, y + 1, f"{d} blocks" + (f" - {VIEW_LABELS[name]}" if d == DISTANCES[0] else ""),
                      LABEL)
            x += w + gap
        y += label_h + h + gap
    return Image.fromarray(sheet)
