"""A review collage of one procedural object definition: a PNG with ages across and seeds down, at one scale.

    python tools/objects_collage.py aoa:fir [--ages 0.25,0.45,0.65,0.85,1.0] [--seeds 3] [--seed-base N]
        [--stand open|sheltered_stand|wind_beaten] [--form standing|fallen|stump|broken] [--out path.png]

The objects come from the library's Java process through tools/objects_bridge.py, as in the objects review page;
this file only draws them. By default the process is the review jar built in this checkout
(game/objects/build/libs/objects-*-review.jar, built with `./gradlew :objects:reviewJar` in game/; nothing here
rebuilds it), and the definition is sent inline from game/objects/src/main/resources/brutalvanilla/objects/definitions,
so an edited definition shows without a rebuild. --java-cmd and --definitions (or $AOA_OBJECTS_JAVA and
$AOA_OBJECTS_DEFINITIONS) point elsewhere.

Each cell is an isometric voxel view coloured by role (tools/review/objects/roles.js, the web review's palette) with
the crown footprint seen from above (north up) under it. Every cell has the same scale and its object's origin on
one ground line per row; a 2-block player and a ruler every 5 blocks give the scale. Objects without an age
(boulders, fallen and broken trees) take one row of seeds.
"""
import argparse
import colorsys
import math
import os
import re
import shlex
import subprocess
import sys
import zlib
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from objects_bridge import BridgeError, ObjectBridge  # noqa: E402
from objects_review import AGED_FAMILIES, Definitions  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
ROLES_JS = ROOT / "tools" / "review" / "objects" / "roles.js"
DEFINITIONS = ROOT / "game" / "objects" / "src" / "main" / "resources" / "brutalvanilla" / "objects" / "definitions"
JARS = ROOT / "game" / "objects" / "build" / "libs"

AZIMUTH, ELEVATION = math.radians(45), math.radians(24)     # camera from +x, +z, above: the south-east diagonal
MAX_WIDTH, MAX_HEIGHT = 4000, 4000      # image cap in pixels
MAX_BLOCK, MIN_BLOCK = 28, 3            # pixels per block edge
TOP_SCALE = 0.55                        # the footprint's block size against the side view's
SHADE = {"top": 1.0, "x": 0.80, "z": 0.62}
FOLIAGE_TOP = 1.12                      # needles a little lighter on top
EDGE = 0.72                             # edge colour against the face
BACKGROUND, INK, FAINT = (250, 250, 248), (40, 40, 40), (214, 214, 210)
PLAYER = (70, 74, 82)
SHADOW = (226, 224, 216)
PLAYER_HEIGHT, PLAYER_WIDTH = 2.0, 0.6
RULER_STEP = 5
PAD = 14                                # pixels between cells and around the sheet
NOTE_H = 22                             # pixels under the side view for the object's measures
NOTE_W = 160                            # least cell width in pixels, for the note under a narrow object
LABEL_COLUMN = 70                       # pixels left of the first cell: seed labels and the player
DEFAULT_SEED = 482917362                # the reference fir seed of the library's replay examples

# The cube's faces seen from the camera: (normal, shade key, corners as offsets from the block's low corner).
FACES = (((0, 1, 0), "top", ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1))),
         ((1, 0, 0), "x", ((1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1))),
         ((0, 0, 1), "z", ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1))))


def role_palette(path: Path = ROLES_JS) -> tuple[dict[str, tuple], tuple]:
    """The web review's role colours and its unknown colour, read from roles.js so both views agree."""
    text = path.read_text(encoding="utf-8")
    roles = {name: _rgb(hex_) for name, hex_ in re.findall(r'(\w+):\s*\{\s*colour:\s*"(#[0-9a-fA-F]{6})"', text)}
    unknown = re.search(r'UNKNOWN\s*=\s*"(#[0-9a-fA-F]{6})"', text)
    return roles, _rgb(unknown.group(1)) if unknown else (160, 160, 160)


def _rgb(hex_: str) -> tuple:
    return tuple(int(hex_[i:i + 2], 16) for i in (1, 3, 5))


def role_colour(role: str, roles: dict) -> tuple:
    """The palette colour, or for a role it does not know a muted colour fixed by the role's name."""
    if role in roles:
        return roles[role]
    hue = zlib.crc32(role.encode()) % 360 / 360
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(hue, 0.35, 0.7))


def _scaled(colour: tuple, factor: float) -> tuple:
    return tuple(max(0, min(255, round(c * factor))) for c in colour)


def project(x: float, y: float, z: float) -> tuple[float, float]:
    """Screen position in block units (y down) of a world point under the orthographic camera, relative to the
    foot of the x = z = 0 column's centre (the trunk or boulder centre at the ground)."""
    x, z = x - 0.5, z - 0.5
    sx = (x - z) * math.cos(AZIMUTH)
    sy = (x + z) * math.sin(AZIMUTH) * math.sin(ELEVATION) - y * math.cos(ELEVATION)
    return sx, sy


def depth(x: float, y: float, z: float) -> float:
    """Distance toward the camera: blocks are drawn in rising order."""
    return (x + z) * math.sin(AZIMUTH) * math.cos(ELEVATION) + y * math.sin(ELEVATION)


def extents(objects: list[dict]) -> dict:
    """The shared bounds of all objects: projected (side view, block units) and in x and z (footprint)."""
    sxs, sys_, xs, zs = [0.0], [0.0], [0], [0]
    for obj in objects:
        for x, y, z, *_ in obj["blocks"]:
            for dx, dy, dz in ((0, 0, 1), (1, 0, 0), (0, 1, 0), (1, 1, 1), (0, 0, 0), (1, 0, 1)):
                sx, sy = project(x + dx, y + dy, z + dz)
                sxs.append(sx)
                sys_.append(sy)
            xs.append(x)
            zs.append(z)
    sys_.append(-max(PLAYER_HEIGHT, RULER_STEP) * math.cos(ELEVATION))
    return {"sx": (min(sxs), max(sxs)), "sy": (min(sys_), max(sys_)), "x": (min(xs), max(xs) + 1),
            "z": (min(zs), max(zs) + 1)}


def draw_side(draw: ImageDraw.ImageDraw, obj: dict, origin: tuple[float, float], s: float, roles: dict):
    """The isometric voxel view, the foot of its centre column at `origin`; faces hidden by a neighbour are skipped."""
    filled = {(b[0], b[1], b[2]) for b in obj["blocks"]}
    edge_width = max(1, round(s / 14))
    for x, y, z, role, *_ in sorted(obj["blocks"], key=lambda b: (depth(b[0], b[1], b[2]), b[1], b[0], b[2])):
        base = role_colour(role, roles)
        for normal, key, corners in FACES:
            if (x + normal[0], y + normal[1], z + normal[2]) in filled:
                continue
            shade = SHADE[key] * (FOLIAGE_TOP if key == "top" and role == "foliage" else 1)
            colour = _scaled(base, shade)
            points = []
            for cx, cy, cz in corners:
                sx, sy = project(x + cx, y + cy, z + cz)
                points.append((origin[0] + sx * s, origin[1] + sy * s))
            draw.polygon(points, fill=colour, outline=_scaled(colour, EDGE), width=edge_width)


def draw_shadow(draw: ImageDraw.ImageDraw, obj: dict, foot: tuple[float, float], s: float):
    """The object's footprint on the ground, faint at y = 0, so it reads as standing there."""
    for x, z in sorted({(b[0], b[2]) for b in obj["blocks"]}):
        points = [project(x + dx, 0, z + dz) for dx, dz in ((0, 0), (1, 0), (1, 1), (0, 1))]
        draw.polygon([(foot[0] + sx * s, foot[1] + sy * s) for sx, sy in points], fill=SHADOW)


def draw_top(draw: ImageDraw.ImageDraw, obj: dict, corner: tuple[float, float], bounds: dict, t: float,
             roles: dict, height: int):
    """The footprint from above, north up: each column in its highest block's colour, lighter with height."""
    top = {}
    for x, y, z, role, *_ in obj["blocks"]:
        if (x, z) not in top or y > top[(x, z)][0]:
            top[(x, z)] = (y, role)
    x0, z0 = bounds["x"][0], bounds["z"][0]
    for (x, z), (y, role) in sorted(top.items()):
        factor = 0.75 + 0.4 * (y + 1) / max(height, 1)
        colour = _scaled(role_colour(role, roles), factor)
        left, upper = corner[0] + (x - x0) * t, corner[1] + (z - z0) * t
        draw.rectangle((left, upper, left + t - 1, upper + t - 1), fill=colour)
    cx, cz = corner[0] + (0.5 - x0) * t, corner[1] + (0.5 - z0) * t
    r = max(1, t / 5)
    draw.ellipse((cx - r, cz - r, cx + r, cz + r), outline=INK)       # the trunk or boulder centre


def draw_player(draw: ImageDraw.ImageDraw, foot_x: float, ground: float, s: float):
    """A flat 2-block player standing on the ground line: head, body and legs."""
    unit = PLAYER_HEIGHT * math.cos(ELEVATION) * s / 32       # the player is 32 pixels of skin tall
    w = PLAYER_WIDTH * s * math.cos(AZIMUTH) * 2 / 2
    parts = ((-4, 24, 4, 32), (-4, 12, 4, 24), (-8, 12, -4, 24), (4, 12, 8, 24), (-4, 0, 4, 12))
    scale_x = w / 8
    for left, low, right, high in parts:
        draw.rectangle((foot_x + left * scale_x, ground - high * unit, foot_x + right * scale_x, ground - low * unit),
                       fill=PLAYER)


def font(size: int):
    try:
        return ImageFont.load_default(size=size)
    except TypeError:       # Pillow without FreeType: the fixed bitmap font
        return ImageFont.load_default()


def commit_label() -> str:
    """The checkout's short commit, with * when the library has uncommitted changes."""
    try:
        head = subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=ROOT, capture_output=True, text=True,
                              check=True).stdout.strip()
        dirty = subprocess.run(["git", "status", "--porcelain", "--", "game/objects"], cwd=ROOT,
                               capture_output=True, text=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return "unknown"
    return head + ("*" if dirty else "")


def render(definition: str, results: list[list[dict]], columns: list[str], rows: list[str], subtitle: str,
           roles: dict) -> Image.Image:
    """The collage of a grid of bridge results (rows of cells, each {"ok", "object"} or an error)."""
    objects = [r["object"] for row in results for r in row if r.get("ok")]
    bounds = extents(objects)
    height = max((max((b[1] for b in o["blocks"]), default=0) + 1 for o in objects), default=1)
    span_x = bounds["sx"][1] - bounds["sx"][0]
    span_y = bounds["sy"][1] - bounds["sy"][0]
    foot_w, foot_h = bounds["x"][1] - bounds["x"][0], bounds["z"][1] - bounds["z"][0]
    n_cols, n_rows = len(columns), len(rows)
    title_h, label_h = 64, 24
    fixed_w = LABEL_COLUMN + PAD * (n_cols + 1)
    fixed_h = title_h + n_rows * (label_h + 3 * PAD)
    per_block_w = n_cols * max(span_x, foot_w * TOP_SCALE)
    per_block_h = n_rows * (span_y + foot_h * TOP_SCALE)
    s = min(MAX_BLOCK, (MAX_WIDTH - fixed_w) / per_block_w, (MAX_HEIGHT - fixed_h) / per_block_h)
    s = max(MIN_BLOCK, math.floor(s))
    t = max(2, round(s * TOP_SCALE))
    cell_w = math.ceil(max(span_x * s, foot_w * t, NOTE_W))
    side_h, top_h = math.ceil(span_y * s), foot_h * t
    row_h = label_h + side_h + NOTE_H + top_h + 2 * PAD
    width = LABEL_COLUMN + n_cols * (cell_w + PAD) + PAD
    image = Image.new("RGB", (width, title_h + n_rows * row_h + PAD), BACKGROUND)
    draw = ImageDraw.Draw(image)
    big, small = font(22), font(14)
    draw.text((PAD, 12), definition, fill=INK, font=big)
    draw.text((PAD, 40), subtitle, fill=INK, font=small)
    for c, label in enumerate(columns):
        draw.text((LABEL_COLUMN + c * (cell_w + PAD) + cell_w / 2, title_h + 2), label, fill=INK, font=small,
                  anchor="mt")
    for r, (label, row) in enumerate(zip(rows, results)):
        top_y = title_h + r * row_h + label_h
        ground = top_y - bounds["sy"][0] * s
        note_y = ground + bounds["sy"][1] * s + 4
        top_view_y = top_y + side_h + NOTE_H
        ruler_end = LABEL_COLUMN + n_cols * (cell_w + PAD) - PAD
        for level in range(RULER_STEP, int(-bounds["sy"][0] / math.cos(ELEVATION)) + 1, RULER_STEP):
            y = ground - level * math.cos(ELEVATION) * s
            draw.line((LABEL_COLUMN - 22, y, ruler_end, y), fill=FAINT)
            draw.text((LABEL_COLUMN - 24, y), str(level), fill=INK, font=small, anchor="rm")
        draw.line((PAD, ground, ruler_end, ground), fill=(150, 150, 146))
        draw_player(draw, LABEL_COLUMN - 10, ground, s)
        draw.text((PAD, top_view_y), label, fill=INK, font=small)
        for c, result in enumerate(row):
            cell_x = LABEL_COLUMN + c * (cell_w + PAD)
            if not result.get("ok"):
                error = result.get("error") or {}
                draw.text((cell_x, ground - 20), f"{error.get('code')}: {error.get('message', '')}"[:60],
                          fill=(170, 40, 30), font=small)
                continue
            obj = result["object"]
            foot = (cell_x - bounds["sx"][0] * s, ground)      # the same offset in every cell
            draw_shadow(draw, obj, foot, s)
            draw_side(draw, obj, foot, s, roles)
            measures = (obj.get("meta") or {}).get("measures") or {}
            note = f"{measures['height']} high, {measures['width']} wide" if "height" in measures else ""
            condition = (obj.get("meta") or {}).get("condition")
            note += f" ({condition})" if condition else ""
            draw.text((cell_x + cell_w / 2, note_y), note, fill=INK, font=small, anchor="mt")
            top_x = cell_x + (cell_w - foot_w * t) / 2
            draw_top(draw, obj, (top_x, top_view_y), bounds, t, roles, height)
    return image


def collage(bridge: ObjectBridge, definitions: Definitions, definition: str, ages: list[float], seeds: list[str],
            stand: str, form: str) -> Image.Image:
    """Generate the grid through the bridge and draw it."""
    known = definitions.all()
    if definition not in known:
        raise SystemExit(f"no definition {definition} in {definitions.folder}")
    aged = known[definition].get("family") in AGED_FAMILIES and form == "standing"
    environment = {"stand": stand} if aged else {}

    def item(seed, age=None):
        request = {"definition": definition, "seed": seed, "environment": environment, "form": form}
        if aged:
            request["age"] = age
        return request

    grid = [[item(seed, age) for age in ages] for seed in seeds] if aged else [[item(seed) for seed in seeds]]
    flat = bridge.generate([i for row in grid for i in row], {definition: known[definition]})
    width = len(grid[0])
    results = [flat[k * width:(k + 1) * width] for k in range(len(grid))]
    revisions = sorted({str(r["object"]["meta"].get("revision")) for r in flat if r.get("ok")})
    subtitle = f"revision {', '.join(revisions) or '?'}  ·  commit {commit_label()}"
    subtitle += f"  ·  {form}" if form != "standing" else ""
    if aged:
        subtitle += f"  ·  stand {stand}"
        return render(definition, results, [f"age {a:g}" for a in ages], [f"seed {s}" for s in seeds], subtitle,
                      role_palette()[0])
    return render(definition, results, [f"seed {s}" for s in seeds], [""], subtitle, role_palette()[0])


def default_java() -> str | None:
    jars = sorted(JARS.glob("objects-*-review.jar"))
    if not jars:
        return None
    home = os.environ.get("JAVA_HOME")
    java = str(Path(home) / "bin" / "java") if home else "java"
    return shlex.join([java, "-jar", str(jars[-1])])


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("definition", help="definition ID, e.g. aoa:fir")
    parser.add_argument("--ages", default="0.25,0.45,0.65,0.85,1.0", help="comma-separated ages, young to old")
    parser.add_argument("--seeds", type=int, default=3, help="number of seeds (rows, or columns without age)")
    parser.add_argument("--seed-base", type=int, default=DEFAULT_SEED, help="first seed; the others follow it")
    parser.add_argument("--stand", default="open", help="a stand the tree offers")
    parser.add_argument("--form", default="standing", choices=("standing", "fallen", "stump", "broken"))
    parser.add_argument("--out", type=Path, help="PNG to write (default: <definition path>-collage.png here)")
    parser.add_argument("--java-cmd", default=os.environ.get("AOA_OBJECTS_JAVA") or default_java(),
                        help="the library's process (default: java -jar the review jar under game/objects/build)")
    parser.add_argument("--definitions", type=Path, default=Path(os.environ.get("AOA_OBJECTS_DEFINITIONS")
                                                                  or DEFINITIONS),
                        help="folder of definition JSON, sent inline (default: the library's bundled ones)")
    parser.add_argument("--timeout", type=float, default=60.0)
    args = parser.parse_args(argv)
    if not args.java_cmd:
        parser.error(f"no review jar in {JARS}: run ./gradlew :objects:reviewJar in game/, or pass --java-cmd")
    ages = [float(a) for a in args.ages.split(",")]
    seeds = [str(args.seed_base + k) for k in range(args.seeds)]
    out = args.out or Path(f"{args.definition.split(':')[-1]}-{args.form}-collage.png")
    bridge = ObjectBridge(shlex.split(args.java_cmd), args.timeout)
    try:
        image = collage(bridge, Definitions(args.definitions), args.definition, ages, seeds, args.stand, args.form)
    except BridgeError as e:
        raise SystemExit(f"bridge: {e}") from None
    finally:
        bridge.close()
    out.parent.mkdir(parents=True, exist_ok=True)
    image.save(out, optimize=False)
    print(f"{out}  {image.width}x{image.height}")


if __name__ == "__main__":
    main()
