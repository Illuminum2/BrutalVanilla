"""A block folder: its card, the build of its textures and game files, the views the review page shows, the
vanilla blocks it is seen beside, and the check against docs/blocks/layout.md.

Every problem is one line: the file, what is wrong, how to fix it.
"""
import glob
import io
import json
import os
import re
import tomllib
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

from . import bbwrite, build, preview, sprite, texture
from .check import SNAKE, Report

FOLDER = "blocks"
CARD = "block.toml"
SCRIPT = "texture.py"
NAMESPACE = "brutalvanilla"                      # of the game files, as the items'
STAGES = ("concept", "texture", "placed")
VIEWS_FOLDER = "views"                           # the models the review page shows; not committed
TEXTURE_COLOURS = 16                             # the style guide's colours in a whole texture

# A model kind: the textures it takes (by key), the face each Blockbench face shows, and the vanilla parent model.
# Faces: up, down and the four sides (Blockbench's east is +x, as the game's).
SIDES = ("north", "east", "south", "west")
FACES = ("up", "down") + SIDES
KINDS = {
    "cube_all": {"keys": ("all",), "faces": {f: "all" for f in FACES}, "parent": "cube_all"},
    "cube_column": {"keys": ("side", "end"), "faces": {"up": "end", "down": "end", **{f: "side" for f in SIDES}},
                    "parent": "cube_column"},
    "cube": {"keys": FACES, "faces": {f: f for f in FACES}, "parent": "cube"},
    "leaves": {"keys": ("all",), "faces": {f: "all" for f in FACES}, "parent": "leaves"},
    "layer": {"keys": ("all",), "faces": {f: "all" for f in FACES}, "parent": "carpet"},
    "cross": {"keys": ("cross",), "faces": {"north": "cross", "south": "cross"}, "parent": "cross"},
}
CUTOUT = ("leaves", "cross")                     # the kinds whose texels may be empty
TINTED = ("leaves", "cross")                     # the kinds the game can tint (their vanilla parents carry tintindex)
LAYER_HEIGHT = 1                                 # a layer is a carpet: one texel high

CARD_FIELDS = {   # field -> (type check, description)
    "id": (lambda v: isinstance(v, str), "a string"),
    "name": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string"),
    "what": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string: what the block is, in plain words"),
    "model": (lambda v: v in KINDS, "one of " + ", ".join(KINDS)),
    "palettes": (lambda v: isinstance(v, list) and all(isinstance(x, str) for x in v), "a list of ramp names from style/palettes/"),
    "stage": (lambda v: v in STAGES, "one of " + ", ".join(STAGES)),
    "authors": (lambda v: isinstance(v, list) and v != [] and all(isinstance(x, str) for x in v), "a non-empty list of names"),
    "tools": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string saying how the block was made"),
}
HEX = re.compile(r"^[0-9a-fA-F]{6}$")
OPTIONAL_FIELDS = {
    "tint": (lambda v: isinstance(v, str) and bool(HEX.match(v)), 'a colour "RRGGBB": the one the page tints with'),
    "neighbours": (lambda v: isinstance(v, list) and all(isinstance(x, str) and SNAKE.match(x) for x in v),
                   "a list of vanilla block ids"),
}
OPTIONAL_TABLES = ("roles",)

# The views of the review page, each a model of the block placed in the world: name -> (x, y, z) of each block.
VIEW_BLOCKS = {
    "block": [(0, 0, 0)],
    "wall": [(x, y, 0) for y in range(3) for x in range(4)],
    "floor": [(x, 0, z) for z in range(5) for x in range(5)],
    "cube": [(x, y, z) for y in range(3) for z in range(3) for x in range(3)],
    "column": [(0, y, 0) for y in range(4)],
    "cluster": [(x, y, z) for y in range(3) for z in range(-1, 2) for x in range(-1, 2)
                if abs(x) + abs(z) + abs(y - 1) <= 2 + (y == 1)],
}
KIND_VIEWS = {
    "cube_all": ("block", "wall", "floor", "cube"),
    "cube_column": ("block", "column", "wall", "floor", "cube"),
    "cube": ("block", "wall", "floor", "cube"),
    "leaves": ("block", "cluster", "wall", "cube"),
    "layer": ("block", "floor"),
    "cross": ("block", "floor"),
}
BESIDE = "beside"                                # our block beside each neighbour, two by two

# Vanilla: the client jar is read at run time and never committed; what is read is kept in .cache/vanilla/.
JAR_ENV = "AOA_MINECRAFT_JAR"
JAR_GLOBS = ("~/.gradle/caches/fabric-loom/*/minecraft-client.jar",
             "~/.minecraft/versions/*/*.jar",
             "~/Library/Application Support/minecraft/versions/*/*.jar")
CACHE = Path(".cache") / "vanilla"
VANILLA_TINT = {"spruce_leaves": "619961", "birch_leaves": "80a755"}   # the game's fixed leaf colours
FOLIAGE = "77ab2f"                               # plains foliage and grass, for other tinted vanilla faces
MISSING = ((248, 0, 248, 255), (0, 0, 0, 255))   # the game's missing-texture checker


def block_ids(root: Path) -> list:
    folder = Path(root) / FOLDER
    return sorted(p.name for p in folder.iterdir() if (p / CARD).is_file()) if folder.is_dir() else []


def read_card(root: Path, block_id: str) -> dict:
    """The card, or {} if it is missing or cannot be read."""
    try:
        return tomllib.loads((Path(root) / FOLDER / block_id / CARD).read_text(encoding="utf-8"))
    except (OSError, tomllib.TOMLDecodeError):
        return {}


def views(card: dict) -> list:
    """The view names of the block's kind, and beside when the card names neighbours."""
    names = list(KIND_VIEWS.get(card.get("model"), ("block",)))
    return names + [BESIDE] if card.get("neighbours") else names


def texture_name(block_id: str, kind: str, key: str) -> str:
    """The texture file's name (no .png), the game's way: <id>, <id>_top for a column's end, <id>_<face>."""
    if len(KINDS[kind]["keys"]) == 1 or key == "side":
        return block_id
    return f"{block_id}_top" if key == "end" else f"{block_id}_{key}"


def game_paths(block_id: str, kind: str) -> dict:
    """The game files, by kind of file (texture keys for the textures), relative to the block's game/ folder."""
    paths = {key: Path("textures") / "block" / f"{texture_name(block_id, kind, key)}.png" for key in KINDS[kind]["keys"]}
    paths.update({"blockstate": Path("blockstates") / f"{block_id}.json",
                  "model": Path("models") / "block" / f"{block_id}.json",
                  "item": Path("items") / f"{block_id}.json"})
    return paths


def game_json(card: dict, block_id: str) -> dict:
    """The blockstate, the block model and the item definition, as the game reads them."""
    kind = card["model"]
    model = f"{NAMESPACE}:block/{block_id}"
    textures = {key: f"{NAMESPACE}:block/{texture_name(block_id, kind, key)}" for key in KINDS[kind]["keys"]}
    parent = KINDS[kind]["parent"]
    if kind == "cube":
        textures["particle"] = textures["north"]
    elif kind == "layer":
        textures = {"wool": textures["all"]}
    elif kind == "cross" and card.get("tint"):
        parent = "tinted_cross"
    if kind == "cube_column":                    # a log: it lies along the axis it was placed on
        states = {"axis=x": {"model": model, "x": 90, "y": 90}, "axis=y": {"model": model},
                  "axis=z": {"model": model, "x": 90}}
    else:
        states = {"": {"model": model}}
    return {"blockstate": {"variants": states},
            "model": {"parent": f"minecraft:block/{parent}", "textures": textures},
            "item": {"model": {"type": "minecraft:model", "model": model}}}


def dumps(data: dict) -> str:
    return json.dumps(data, indent=2) + "\n"


def run_script(path: Path) -> dict:
    drawn = build.call_script(path, "the textures")
    if not isinstance(drawn, dict) or not all(isinstance(s, sprite.Sprite) for s in drawn.values()):
        raise build.BuildError(f"{path.name}: build() must return {{texture key: Sprite}}")
    return drawn


def render_textures(root: Path, card: dict, drawn: dict) -> dict:
    """{key: image} of the kind's texture keys, in the ramps of the card's [roles]; BuildError says what does not fit."""
    keys = KINDS[card["model"]]["keys"]
    if set(drawn) != set(keys):
        raise build.BuildError(f"{SCRIPT}: build() returns {', '.join(sorted(drawn)) or 'nothing'}; a "
                               f"{card['model']} block takes {', '.join(keys)}")
    roles = card.get("roles", {})
    ramps = {}
    for key, drawing in drawn.items():
        for role, highest in drawing.roles().items():
            if role not in roles:
                raise build.BuildError(f"{SCRIPT}: role '{role}' is not in the card's [roles]. Add it there with its ramp")
            ramps[role] = texture.ramp(roles[role], root)
            if highest >= len(ramps[role]):
                raise build.BuildError(f"{SCRIPT}: role '{role}' uses step {highest}, but its ramp {roles[role]} has "
                                       f"{len(ramps[role])} steps")
    return {key: drawn[key].render(ramps) for key in keys}


def build_block(root: Path, block_id: str) -> list:
    """Run the block's texture.py and write its textures and game files. Returns (path, written) per file."""
    folder = Path(root) / FOLDER / block_id
    try:
        card = tomllib.loads((folder / CARD).read_text(encoding="utf-8"))
    except (OSError, tomllib.TOMLDecodeError) as e:
        raise build.BuildError(f"{FOLDER}/{block_id}/{CARD}: cannot be read ({e})") from e
    try:
        images = render_textures(root, card, run_script(folder / SCRIPT))
        paths = game_paths(block_id, card["model"])
    except (KeyError, ValueError, OSError) as e:
        if isinstance(e, build.BuildError):
            raise
        raise build.BuildError(f"{FOLDER}/{block_id}: {e}. Run: python tools/assets.py check {block_id}") from e
    done = [(folder / "game" / paths[key], preview.write(folder / "game" / paths[key], image))
            for key, image in images.items()]
    for kind, data in game_json(card, block_id).items():
        done.append((folder / "game" / paths[kind], _write_text(folder / "game" / paths[kind], dumps(data))))
    return done


def _write_text(path: Path, text: str) -> bool:
    if path.exists() and path.read_text(encoding="utf-8") == text:
        return False
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    return True


# ---- vanilla blocks, read from the local client jar


def vanilla_jar() -> Path | None:
    """The Minecraft client jar to read vanilla textures from: $AOA_MINECRAFT_JAR, else the newest one of the usual
    places (Loom's cache, the launcher's versions); None if there is none."""
    named = os.environ.get(JAR_ENV)
    if named:
        return Path(named) if Path(named).is_file() else None
    found = [Path(p) for pattern in JAR_GLOBS for p in glob.glob(os.path.expanduser(pattern)) if Path(p).is_file()]
    return max(found, key=lambda p: p.stat().st_mtime) if found else None


class Vanilla:
    """The vanilla assets of one jar, each file read once and kept in <root>/.cache/vanilla/<jar>/."""

    def __init__(self, root: Path, jar: Path | None):
        self.jar = jar
        self.cache = Path(root) / CACHE / (f"{jar.parent.name}-{jar.stem}" if jar else "none")

    def read(self, name: str) -> bytes | None:
        """assets/minecraft/<name> from the cache or the jar; None if there is no jar or no such file."""
        cached = self.cache / name
        if cached.is_file():
            return cached.read_bytes()
        if self.jar is None:
            return None
        try:
            with zipfile.ZipFile(self.jar) as jar:
                data = jar.read(f"assets/minecraft/{name}")
        except (KeyError, OSError, zipfile.BadZipFile):
            return None
        cached.parent.mkdir(parents=True, exist_ok=True)
        cached.write_bytes(data)
        return data

    def model(self, block_id: str) -> dict | None:
        """The block's model with its parents merged: the textures (variables resolved) and the elements of the
        nearest model that has them. None if the jar has no such block."""
        name, textures, elements = f"block/{block_id}", {}, None
        for _ in range(8):                        # vanilla chains are short; a loop would be a broken jar
            data = self.read(f"models/{name}.json")
            if data is None:
                return None if not textures and elements is None else {"textures": textures, "elements": elements or []}
            model = json.loads(data)
            for key, value in model.get("textures", {}).items():
                textures.setdefault(key, value)
            if elements is None and "elements" in model:
                elements = model["elements"]
            parent = model.get("parent")
            if not parent:
                break
            name = parent.removeprefix("minecraft:")
        return {"textures": textures, "elements": elements or []}

    def faces(self, block_id: str) -> dict | None:
        """{Blockbench face: RGBA image} of a full-cube vanilla block, tinted as the game shows it in a plains
        biome; None if the jar has no such block or its first element is not a full cube."""
        model = self.model(block_id)
        if not model or not model["elements"]:
            return None
        element = model["elements"][0]
        if element.get("from") != [0, 0, 0] or element.get("to") != [16, 16, 16]:
            return None
        out = {}
        for face, spec in element.get("faces", {}).items():
            ref = spec.get("texture", "")
            for _ in range(8):
                if not ref.startswith("#"):
                    break
                ref = model["textures"].get(ref[1:], "")
            data = self.read(f"textures/{ref.removeprefix('minecraft:')}.png") if ref else None
            if data is None:
                return None
            image = Image.open(io.BytesIO(data)).convert("RGBA").crop((0, 0, 16, 16))     # an animation's first frame
            if "tintindex" in spec:
                image = tint(image, VANILLA_TINT.get(block_id, FOLIAGE))
            out[face] = image
        return out if set(out) == set(FACES) else None


def tint(image: Image.Image, colour: str) -> Image.Image:
    """The image multiplied by RRGGBB, as the game tints a face."""
    pixels = np.array(image.convert("RGBA")).astype(np.uint16)
    rgb = np.array([int(colour[i:i + 2], 16) for i in (0, 2, 4)], np.uint16)
    pixels[..., :3] = pixels[..., :3] * rgb // 255
    return Image.fromarray(pixels.astype(np.uint8))


def missing_faces() -> dict:
    """The game's magenta and black checker on every face: what a vanilla block looks like without the jar."""
    pixels = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            pixels[y, x] = MISSING[(x // 8 + y // 8) % 2]
    return {face: Image.fromarray(pixels) for face in FACES}


# ---- the views: models of the block placed, for the review page


def block_size(kind: str) -> tuple:
    return {"layer": (16, LAYER_HEIGHT, 16), "cross": (16, 16, 0)}.get(kind, (16, 16, 16))


def box_rects(size: tuple) -> dict:
    """Each Blockbench face's rectangle (u0, v0, u1, v1) in a box-UV region at (0, 0), as geometry.cube_quads
    reads it: the sides in a row under up and down."""
    w, h, d = size
    return {"up": (d, 0, d + w, d), "down": (d + w, 0, d + 2 * w, d),
            "east": (0, d, d, d + h), "north": (d, d, d + w, d + h),
            "west": (d + w, d, 2 * d + w, d + h), "south": (2 * d + w, d, 2 * d + 2 * w, d + h)}


def box_region(size: tuple, faces: dict) -> Image.Image:
    """The unfolded box of one block: each face's 16x16 texture in its rectangle. A side lower than 16 shows
    the texture's bottom rows (a carpet's edge); up and down are turned a half turn, so that north is at the
    top of the texture as the game shows them."""
    w, h, d = size
    region = Image.new("RGBA", (2 * d + 2 * w, d + h))
    for face, (u0, v0, u1, v1) in box_rects(size).items():
        if face not in faces or u1 <= u0 or v1 <= v0:
            continue
        image = faces[face]
        if face in ("up", "down"):
            image = image.rotate(180)
        region.paste(image.crop((0, 16 - (v1 - v0), u1 - u0, 16)), (u0, v0))
    return region


def own_faces(card: dict, images: dict) -> dict:
    """{Blockbench face: image} of our block from its textures by key, tinted as the card says."""
    kind = card["model"]
    colour = card.get("tint") if kind in TINTED else None
    faces = {face: images[key] for face, key in KINDS[kind]["faces"].items()}
    return {face: tint(image, colour) if colour else image for face, image in faces.items()}


def view_model(card: dict, block_id: str, view: str, images: dict, neighbours: dict) -> bytes:
    """The .bbmodel of a view: our block's cubes all on its box region at the top of the sheet, so a texel
    painted there is the same texel on every face that shows it; each neighbour's cubes on its own region below.
    neighbours: {vanilla id: faces}, used by the beside view."""
    kind = card["model"]
    size = block_size(kind)
    own = box_region(size, own_faces(card, images))
    regions = [(block_id, own, size)]
    if view == BESIDE:
        regions += [(name, box_region((16, 16, 16), faces), (16, 16, 16)) for name, faces in neighbours.items()]
    width = max(region.width for _, region, _ in regions)
    sheet = Image.new("RGBA", (width, sum(region.height for _, region, _ in regions)))
    places, v = [], 0
    for i, (name, region, box) in enumerate(regions):
        sheet.paste(region, (0, v))
        cells = VIEW_BLOCKS[view] if view != BESIDE else [(2 * i + x, y, 0) for y in range(2) for x in range(2)]
        places.append((name, box, v, cells))
        v += region.height
    elements, groups, outliner = [], [], []
    for name, (w, h, d), v, cells in places:
        group = bbwrite.group(view, name, (0, 0, 0), (0, 0, 0))
        children = []
        for x, y, z in cells:
            if kind == "cross" and name == block_id:          # two planes across the block's diagonals
                for turn in (45, -45):
                    centre = (16 * x, 16 * y, 16 * z)
                    e = bbwrite.element(view, f"{name}_{x}_{y}_{z}_{turn}", (centre[0] - 8, centre[1], centre[2]),
                                        (centre[0] + 8, centre[1] + 16, centre[2]), (0, v), 0, len(elements) % 8)
                    e.update(origin=list(centre), rotation=[0, turn, 0])
                    elements.append(e)
                    children.append(e["uuid"])
                continue
            lo = (16 * x - 8, 16 * y, 16 * z - 8)
            e = bbwrite.element(view, f"{name}_{x}_{y}_{z}", lo, (lo[0] + w, lo[1] + h, lo[2] + 16), (0, v), 0,
                                len(elements) % 8)
            elements.append(e)
            children.append(e["uuid"])
        groups.append(group)
        outliner.append(bbwrite.outliner_node(group["uuid"], children))
    out = io.BytesIO()
    sheet.save(out, format="PNG")
    textures = [bbwrite.texture(view, 0, block_id, out.getvalue(), sheet.width, sheet.height)]
    return bbwrite.dumps(bbwrite.document(view, (sheet.width, sheet.height), elements, groups, outliner, textures, []))


def sheet_regions(card: dict, block_id: str, vanilla_ids: list) -> list:
    """What each part of a view's texture sheet is: [{name, face, texture, rect}] for our block's faces (and the
    neighbours' below it in the beside view), so a note's texel can be told as a texel of a texture file."""
    size = block_size(card["model"])
    keys = KINDS[card["model"]]["faces"]
    out = [{"block": block_id, "face": face, "texture": texture_name(block_id, card["model"], keys[face]),
            "rect": list(rect)} for face, rect in box_rects(size).items() if face in keys and rect[2] > rect[0] and rect[3] > rect[1]]
    v = size[2] + size[1]
    for name in vanilla_ids:
        out += [{"block": name, "face": face, "texture": None, "rect": [r[0], r[1] + v, r[2], r[3] + v]}
                for face, r in box_rects((16, 16, 16)).items()]
        v += 32
    return out


def built_textures(root: Path, block_id: str, card: dict) -> dict | None:
    """{key: image} of the built textures, or None while one is missing."""
    folder = Path(root) / FOLDER / block_id / "game"
    paths = game_paths(block_id, card["model"])
    images = {}
    for key in KINDS[card["model"]]["keys"]:
        try:
            images[key] = Image.open(folder / paths[key]).convert("RGBA")
        except (OSError, ValueError):
            return None
    return images


def neighbour_faces(root: Path, card: dict) -> tuple:
    """({vanilla id: faces}, the jar or None): each neighbour as the jar shows it, the missing-texture checker for
    one it does not have or when there is no jar."""
    jar = vanilla_jar()
    source = Vanilla(root, jar)
    return {name: source.faces(name) or missing_faces() for name in card.get("neighbours", [])}, jar


def write_views(root: Path, block_id: str) -> None:
    """Write views/<view>.bbmodel for every view of the card once the textures are built, again when a texture or
    the card is newer; remove views the card no longer has, and all of them while a texture is missing."""
    folder = Path(root) / FOLDER / block_id
    card = read_card(root, block_id)
    out = folder / VIEWS_FOLDER
    if card.get("model") not in KINDS:
        return
    images = built_textures(root, block_id, card)
    wanted = views(card) if images else []
    for stale in out.glob("*.bbmodel") if out.is_dir() else []:
        if stale.stem not in wanted:
            stale.unlink()
    if not wanted:
        return
    sources = [folder / CARD] + [folder / "game" / p for k, p in game_paths(block_id, card["model"]).items()
                                 if k in KINDS[card["model"]]["keys"]]
    newest = max(p.stat().st_mtime_ns for p in sources)
    todo = [v for v in wanted if not (out / f"{v}.bbmodel").is_file() or (out / f"{v}.bbmodel").stat().st_mtime_ns < newest]
    if not todo:
        return
    neighbours = neighbour_faces(root, card)[0] if BESIDE in todo else {}
    out.mkdir(exist_ok=True)
    for view in todo:
        (out / f"{view}.bbmodel").write_bytes(view_model(card, block_id, view, images, neighbours))


# ---- the check


def check_card(r: Report, card_path: Path, block_id: str):
    """The block card; returns it as a dict (fields may be missing) or None if it cannot be read."""
    if not card_path.exists():
        r.add(card_path, "missing", "Add the block card as docs/blocks/layout.md shows")
        return None
    try:
        card = tomllib.loads(card_path.read_text(encoding="utf-8"))
    except (tomllib.TOMLDecodeError, UnicodeDecodeError) as e:
        r.add(card_path, f"is not valid TOML ({e})", "Fix the syntax")
        return None
    for key in card:
        if key not in CARD_FIELDS and key not in OPTIONAL_FIELDS and key not in OPTIONAL_TABLES:
            r.add(card_path, f"unknown field '{key}'", "Remove it; docs/blocks/layout.md lists the fields")
    for fields, required in ((CARD_FIELDS, True), (OPTIONAL_FIELDS, False)):
        for key, (ok, description) in fields.items():
            if key not in card:
                if required:
                    r.add(card_path, f"field '{key}' is missing", f"Add it: {description}")
            elif not ok(card[key]):
                r.add(card_path, f"field '{key}' is {card[key]!r}", f"It must be {description}")
                card.pop(key)
    if card.get("id") != block_id:
        r.add(card_path, f"id is {card.get('id')!r} but the folder is '{block_id}'", "Make them the same")
    if not SNAKE.match(block_id):
        r.add(card_path.parent, f"block id '{block_id}' is not snake_case", "Rename the folder")
    if "tint" in card and card.get("model") not in TINTED:
        r.add(card_path, f"tint is set on a {card.get('model')} block", "Only " + " and ".join(TINTED) + " blocks are tinted")
    for name in card.get("palettes", []):
        if not (r.root / "style" / "palettes" / f"{name}.hex").exists():
            r.add(card_path, f"palette '{name}' has no file style/palettes/{name}.hex", "Use an existing ramp or add it")
    roles = card.get("roles", {})
    if not (isinstance(roles, dict) and all(isinstance(v, str) for v in roles.values())):
        r.add(card_path, "[roles] is not a table of role = ramp", 'Write each as role = "<ramp name>"')
        card["roles"] = {}
    for role, ramp in card.get("roles", {}).items():
        if ramp not in card.get("palettes", []):
            r.add(card_path, f"role '{role}' uses ramp '{ramp}', which is not in palettes", "Add it to palettes")
    return card


def check_texture(r: Report, path: Path, image: Image.Image, colours: set, cutout: bool, warnings) -> None:
    """A texture: 16x16, every colour from the card's ramps, opaque unless the kind is cut out."""
    pixels = np.array(image.convert("RGBA"))
    if pixels.shape[:2] != (sprite.SIZE, sprite.SIZE):
        r.add(path, f"is {pixels.shape[1]}x{pixels.shape[0]}", f"A block texture is {sprite.SIZE}x{sprite.SIZE}")
        return
    alpha = pixels[..., 3]
    if ((alpha != 0) & (alpha != 255)).any():
        r.add(path, "has half-transparent texels", "A texel is there or not: alpha 0 or 255")
    if not cutout and (alpha == 0).any():
        r.add(path, "has empty texels", "Fill every texel; only leaves and cross plants are cut out")
    drawn = pixels[alpha == 255][:, :3]
    used = {tuple(int(v) for v in c) for c in np.unique(drawn, axis=0)} if len(drawn) else set()
    for colour in sorted(used - colours):
        r.add(path, "uses #%02x%02x%02x, which is in none of the card's ramps" % colour,
              "Use a ramp colour, or list the ramp in palettes")
    if warnings is not None and len(used) > TEXTURE_COLOURS:
        warnings.append(f"{path.relative_to(r.root).as_posix()}: {len(used)} colours; the style guide asks for "
                        f"{TEXTURE_COLOURS} or fewer")


def check_block(root: Path, block_id: str, warnings: list = None) -> list:
    """The problems, one line each. Given a list, `warnings` gets the lines that do not fail the check."""
    root = Path(root)
    folder = root / FOLDER / block_id
    r = Report(root)
    if not folder.is_dir():
        r.add(root / FOLDER, f"there is no block '{block_id}'", "Check the id")
        return r.lines
    card = check_card(r, folder / CARD, block_id)
    if card is None or r.lines:
        return r.lines
    concept = folder / "concept.md"
    if not concept.exists() or not concept.read_text(encoding="utf-8").strip():
        r.add(concept, "missing or empty", "Write what the block is, where it is found and how it should look")
    if card["stage"] == "concept":
        return r.lines
    colours = set()
    for name in card["palettes"]:
        try:
            colours.update(texture.read_ramp(root / "style" / "palettes" / f"{name}.hex"))
        except ValueError as e:
            r.add(root / "style" / "palettes" / f"{name}.hex", str(e), "Write one RRGGBB per line")
    built = None
    if (folder / SCRIPT).exists():
        try:
            built = render_textures(root, card, run_script(folder / SCRIPT))
        except (build.BuildError, sprite.SpriteError, KeyError, ValueError) as e:
            r.add(folder / SCRIPT, f"does not build ({e})", "Fix the script")
            return r.lines
    run = f"Run: python tools/assets.py build {block_id}"
    paths = {kind: folder / "game" / path for kind, path in game_paths(block_id, card["model"]).items()}
    for key in KINDS[card["model"]]["keys"]:
        if not paths[key].exists():
            r.add(paths[key], "missing", run if built else "Paint the texture, or write texture.py")
            continue
        image = Image.open(paths[key])
        check_texture(r, paths[key], image, colours, card["model"] in CUTOUT, warnings)
        if built and not preview.same_pixels(paths[key], built[key]):
            r.add(paths[key], "is not what texture.py builds", run)
    for kind, data in game_json(card, block_id).items():
        if not paths[kind].exists() or paths[kind].read_text(encoding="utf-8") != dumps(data):
            r.add(paths[kind], "missing or out of date", run if built else "Write it as docs/blocks/layout.md shows")
    expected = set(paths.values())
    game = folder / "game"
    for path in sorted(p for p in game.rglob("*") if p.is_file()) if game.is_dir() else []:
        if path not in expected:
            r.add(path, "belongs to none of the block's game files", "Remove it")
    return r.lines
