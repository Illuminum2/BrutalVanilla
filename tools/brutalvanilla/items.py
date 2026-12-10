"""An item folder: its card, the build of its sprites and game files, and the check against docs/items/layout.md.

Every problem is one line: the file, what is wrong, how to fix it.
"""
import datetime
import io
import json
import tomllib
from pathlib import Path

import numpy as np
from PIL import Image

from . import build, held, preview, sprite, texture
from .check import SNAKE, Report

FOLDER = "items"
CARD = "item.toml"
SCRIPT = "icon.py"
NAMESPACE = "brutalvanilla"                      # of the game files; the game code may move them to its own
PARTS = ("placed", "icon", "held")               # what an item can have, in stage order
OPEN_PARTS = ("icon", "held")                    # the parts the tools make so far
STAGES = ("concept",) + PARTS
HELD = {"handheld": "minecraft:item/handheld",          # tools and weapons, gripped at the lower left
        "handheld_rod": "minecraft:item/handheld_rod",  # rods, held out in front
        "generated": "minecraft:item/generated"}        # everything else, held flat
HELD_FOLDER = "held"                             # the held models the review page shows; not committed
SHEET_SCALE = 8
SPRITE_COLOURS = 12

_text = lambda v: isinstance(v, str) and v.strip() != ""
_names = lambda v: isinstance(v, list) and all(isinstance(x, str) for x in v)
CARD_FIELDS = {   # field -> (type check, description)
    "id": (lambda v: isinstance(v, str), "a string"),
    "name": (_text, "a non-empty string"),
    "what": (_text, "a non-empty string: what the item is and what it is for, in plain words"),
    "neighbours": (_names, "a list of vanilla item ids"),
    "palettes": (_names, "a list of ramp names from style/palettes/"),
    "parts": (lambda v: _names(v) and v != [] and len(set(v)) == len(v) and all(x in PARTS for x in v),
              "a non-empty list of " + ", ".join(PARTS)),
    "stage": (lambda v: v in STAGES, "one of " + ", ".join(STAGES)),
    "authors": (lambda v: _names(v) and v != [], "a non-empty list of names"),
    "tools": (_text, "a non-empty string saying how the item was made"),
}
OPTIONAL_FIELDS = {"held": (lambda v: v in HELD, "one of " + ", ".join(HELD))}
OPTIONAL_TABLES = ("approved", "roles", "members")


def item_ids(root: Path) -> list:
    folder = Path(root) / FOLDER
    return sorted(p.name for p in folder.iterdir() if p.is_dir()) if folder.is_dir() else []


def stages(card: dict) -> list:
    """The stages this item goes through: the concept, then its parts in order."""
    parts = card.get("parts") if isinstance(card.get("parts"), list) else []
    return ["concept"] + [part for part in PARTS if part in parts]


def reached(card: dict, stage: str) -> bool:
    """Whether the item's work has come to this stage."""
    order = stages(card)
    return stage in order and card.get("stage") in order and order.index(card["stage"]) >= order.index(stage)


def members(card: dict, item_id: str) -> dict:
    """The items the folder makes, {id: {role: ramp name}}: the family's members, or the item alone."""
    roles = dict(card.get("roles", {}))
    family = card.get("members", {})
    return {name: roles | swaps for name, swaps in family.items()} if family else {item_id: roles}


def game_paths(member: str) -> dict:
    """The member's game files, by kind, relative to the item's game/ folder (assets/<namespace>/ in a pack)."""
    return {"definition": Path("items") / f"{member}.json",
            "model": Path("models") / "item" / f"{member}.json",
            "texture": Path("textures") / "item" / f"{member}.png"}


def game_json(card: dict, member: str) -> dict:
    """The member's item definition and its model, as the game reads them: the sprite, held as the card says."""
    name = f"{NAMESPACE}:item/{member}"
    parent = HELD[card["held"]] if "held" in card.get("parts", []) else HELD["generated"]
    return {"definition": {"model": {"type": "minecraft:model", "model": name}},
            "model": {"parent": parent, "textures": {"layer0": name}}}


def dumps(data: dict) -> str:
    return json.dumps(data, indent=2) + "\n"


def run_script(path: Path) -> sprite.Sprite:
    drawn = build.call_script(path, "the Sprite")
    if not isinstance(drawn, sprite.Sprite):
        raise build.BuildError(f"{path.name}: build() returned {type(drawn).__name__}, not a Sprite")
    return drawn


def render_members(root: Path, card: dict, item_id: str, drawn: sprite.Sprite) -> dict:
    """{member: image}. The sprite's steps count in the ramps of [roles]; BuildError says what does not fit."""
    roles = card.get("roles", {})
    lengths = {}
    for role, highest in drawn.roles().items():
        if role not in roles:
            raise build.BuildError(f"{SCRIPT}: role '{role}' is not in the card's [roles]. Add it there with its ramp")
        lengths[role] = len(texture.ramp(roles[role], root))
        if highest >= lengths[role]:
            raise build.BuildError(f"{SCRIPT}: role '{role}' uses step {highest}, but its ramp {roles[role]} has "
                                   f"steps 0 to {lengths[role] - 1}. Use a step of the ramp")
    return {member: drawn.render({role: texture.ramp(name, root) for role, name in swaps.items()}, lengths)
            for member, swaps in members(card, item_id).items()}


def sheet(images: dict) -> Image.Image:
    """The members' sprites side by side, enlarged, on the grey of an inventory slot."""
    gap = 2
    out = Image.new("RGBA", ((sprite.SIZE + gap) * len(images) + gap, sprite.SIZE + 2 * gap), (139, 139, 139, 255))
    for i, image in enumerate(images.values()):
        out.alpha_composite(image, (gap + i * (sprite.SIZE + gap), gap))
    return out.resize((out.width * SHEET_SCALE, out.height * SHEET_SCALE), Image.NEAREST)


def build_item(root: Path, item_id: str) -> list:
    """Run the item's icon.py and write the sprites, the game files and the preview sheet.

    Returns (path, written) per file; BuildError says why it cannot."""
    folder = Path(root) / FOLDER / item_id
    try:
        card = tomllib.loads((folder / CARD).read_text(encoding="utf-8"))
    except (OSError, tomllib.TOMLDecodeError) as e:
        raise build.BuildError(f"{FOLDER}/{item_id}/{CARD}: cannot be read ({e})") from e
    try:
        images = render_members(root, card, item_id, run_script(folder / SCRIPT))
    except (KeyError, ValueError, OSError) as e:
        if isinstance(e, build.BuildError):
            raise
        raise build.BuildError(f"{FOLDER}/{item_id}: {e}. Run: python tools/assets.py check {item_id}") from e
    done = []
    for member, image in images.items():
        paths = game_paths(member)
        done.append((folder / "game" / paths["texture"], preview.write(folder / "game" / paths["texture"], image)))
        for kind, data in game_json(card, member).items():
            done.append((folder / "game" / paths[kind], _write_text(folder / "game" / paths[kind], dumps(data))))
    done.append((folder / "preview" / "icons.png", preview.write(folder / "preview" / "icons.png", sheet(images))))
    return done


def write_held(root: Path, item_id: str) -> None:
    """Write held/<member>.bbmodel, each member's sprite as it is held (held.model), for every sprite that is
    there and newer than its model or the card; remove those of members that are gone."""
    folder = Path(root) / FOLDER / item_id
    try:
        card = tomllib.loads((folder / CARD).read_text(encoding="utf-8"))
        wanted = members(card, item_id)
    except (OSError, tomllib.TOMLDecodeError, TypeError, AttributeError):
        return
    preset = card.get("held") if card.get("held") in HELD and "held" in card.get("parts", []) else "generated"
    for member in wanted:
        source, path = folder / "game" / game_paths(member)["texture"], folder / HELD_FOLDER / f"{member}.bbmodel"
        if not source.is_file():
            path.unlink(missing_ok=True)
            continue
        newest = max(source.stat().st_mtime_ns, (folder / CARD).stat().st_mtime_ns)
        if not path.is_file() or path.stat().st_mtime_ns < newest:
            try:
                data = held.model(member, Image.open(source), preset)
            except (OSError, ValueError):
                continue
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    for path in (folder / HELD_FOLDER).glob("*.bbmodel") if (folder / HELD_FOLDER).is_dir() else []:
        if path.stem not in wanted:
            path.unlink()


def _write_text(path: Path, text: str) -> bool:
    if path.exists() and path.read_text(encoding="utf-8") == text:
        return False
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    return True


def check_card(r: Report, card_path: Path, item_id: str):
    """The item card; returns it as a dict (fields may be missing) or None if it cannot be read."""
    if not card_path.exists():
        r.add(card_path, "missing", "Add the item card as docs/items/layout.md shows")
        return None
    try:
        card = tomllib.loads(card_path.read_text(encoding="utf-8"))
    except (tomllib.TOMLDecodeError, UnicodeDecodeError) as e:
        r.add(card_path, f"is not valid TOML ({e})", "Fix the syntax")
        return None
    for key in card:
        if key not in CARD_FIELDS and key not in OPTIONAL_FIELDS and key not in OPTIONAL_TABLES:
            r.add(card_path, f"unknown field '{key}'", "Remove it; docs/items/layout.md lists the fields")
    for key, (ok, description) in CARD_FIELDS.items():
        if key not in card:
            r.add(card_path, f"field '{key}' is missing", f"Add it: {description}")
        elif not ok(card[key]):
            r.add(card_path, f"field '{key}' is {card[key]!r}", f"It must be {description}")
            card.pop(key)
    for key, (ok, description) in OPTIONAL_FIELDS.items():
        if key in card and not ok(card[key]):
            r.add(card_path, f"field '{key}' is {card[key]!r}", f"It must be {description}")
            card.pop(key)
    if card.get("id") != item_id:
        r.add(card_path, f"id is {card.get('id')!r} but the folder is '{item_id}'", "Make them the same")
    if not SNAKE.match(item_id):
        r.add(card_path.parent, f"item id '{item_id}' is not snake_case", "Rename the folder")
    if (r.root / "mobs" / item_id).is_dir():
        r.add(card_path, f"'{item_id}' is also a mob", "Give the item another id; the commands tell them apart by id")
    parts = card.get("parts", [])
    for part in parts:
        if part not in OPEN_PARTS:
            r.add(card_path, f"parts has '{part}'", "That stage is not open yet; the tools make " + ", ".join(OPEN_PARTS))
    if ("held" in parts) != ("held" in card) and "parts" in card:
        r.add(card_path, "'held' is in parts without the field held" if "held" in parts else
              "the field held is set but 'held' is not in parts",
              "Give both or neither: held = one of " + ", ".join(HELD))
    if "stage" in card and "parts" in card and card["stage"] not in stages(card):
        r.add(card_path, f"stage is '{card['stage']}', which this item does not have",
              "Use one of " + ", ".join(stages(card)) + ", or add the part to parts")
    palettes = card.get("palettes", [])
    for name in palettes:
        if not (r.root / "style" / "palettes" / f"{name}.hex").exists():
            r.add(card_path, f"palette '{name}' has no file style/palettes/{name}.hex", "Use an existing ramp or add it")

    approved = card.get("approved", {})
    if not isinstance(approved, dict):
        r.add(card_path, "[approved] is not a table", "Make it a table of stage = date")
        approved = {}
    for stage, date in approved.items():
        if stage not in stages(card)[1:]:
            r.add(card_path, f"[approved] has '{stage}'", "Only this item's parts are approved")
        elif not isinstance(date, datetime.date) or isinstance(date, datetime.datetime):
            r.add(card_path, f"[approved] {stage} is {date!r}, not a date", "Write it as YYYY-MM-DD, unquoted")

    roles = card.get("roles", {})
    if not (isinstance(roles, dict) and all(isinstance(v, str) for v in roles.values())):
        r.add(card_path, "[roles] is not a table of role = ramp", 'Write each as role = "<ramp name>"')
        roles = card["roles"] = {}
    for role, ramp in roles.items():
        if not SNAKE.match(role):
            r.add(card_path, f"[roles] name '{role}' is not snake_case", "Rename it")
        if ramp not in palettes:
            r.add(card_path, f"[roles] {role} takes '{ramp}', which is not in palettes", "List the ramp in palettes")
    family = card.get("members", {})
    if not (isinstance(family, dict) and all(isinstance(v, dict) for v in family.values())):
        r.add(card_path, "[members] is not a table of tables", "Write each as <item id> = { <role> = \"<ramp>\" }")
        family = card["members"] = {}
    for member, swaps in family.items():
        if not SNAKE.match(member):
            r.add(card_path, f"[members] name '{member}' is not snake_case", "Rename it")
        for role, ramp in swaps.items():
            if role not in roles:
                r.add(card_path, f"[members] {member} swaps '{role}', which is not in [roles]", "Use a role of [roles]")
            elif ramp not in palettes:
                r.add(card_path, f"[members] {member} takes '{ramp}', which is not in palettes",
                      "List the ramp in palettes")
    for other in item_ids(r.root):
        if other != item_id:
            for member in sorted(set(members(card, item_id)) & _members_of(r.root, other)):
                r.add(card_path, f"'{member}' is also made by items/{other}", "An item id is made by one folder only")
    return card


def _members_of(root: Path, item_id: str) -> set:
    try:
        card = tomllib.loads((root / FOLDER / item_id / CARD).read_text(encoding="utf-8"))
        return set(members(card, item_id))
    except (OSError, tomllib.TOMLDecodeError, TypeError, AttributeError):
        return {item_id}


def _png(image: Image.Image) -> bytes:
    out = io.BytesIO()
    image.save(out, format="PNG")
    return out.getvalue()


def check_sprite(r: Report, path: Path, colours: set, warnings) -> None:
    """A sprite file: its size, hard edges and that every colour comes from the card's ramps."""
    try:
        pixels = np.array(Image.open(path).convert("RGBA"))
    except (OSError, ValueError) as e:
        r.add(path, f"is not an image ({e})", "Build it again")
        return
    if pixels.shape[:2] != (sprite.SIZE, sprite.SIZE):
        r.add(path, f"is {pixels.shape[1]}x{pixels.shape[0]}", f"A sprite is {sprite.SIZE}x{sprite.SIZE}")
        return
    alpha = pixels[..., 3]
    if ((alpha != 0) & (alpha != 255)).any():
        r.add(path, "has half-transparent texels", "A texel is there or not: alpha 0 or 255")
    drawn = pixels[alpha == 255][:, :3]
    if len(drawn) == 0:
        r.add(path, "is empty", "Draw the item")
        return
    used = {tuple(int(v) for v in c) for c in np.unique(drawn, axis=0)}
    for colour in sorted(used - colours):
        r.add(path, "uses #%02x%02x%02x, which is in none of the card's ramps" % colour,
              "Use a ramp colour, or list the ramp in palettes")
    if warnings is not None and len(used) > SPRITE_COLOURS:
        warnings.append(f"{path.relative_to(r.root).as_posix()}: {len(used)} colours; a sprite reads best with "
                        f"{SPRITE_COLOURS} or fewer")


def check_item(root: Path, item_id: str, warnings: list = None) -> list:
    """The problems, one line each. Given a list, `warnings` gets the lines that do not fail the check."""
    root = Path(root)
    folder = root / FOLDER / item_id
    r = Report(root)
    if not folder.is_dir():
        r.add(root / FOLDER, f"there is no item '{item_id}'", "Check the id")
        return r.lines
    card = check_card(r, folder / CARD, item_id)
    if card is None or r.lines:
        return r.lines
    if card["stage"] == "concept":
        return r.lines
    concept = folder / "concept.md"
    if not concept.exists() or not concept.read_text(encoding="utf-8").strip():
        r.add(concept, "missing or empty", "Write what the item is, what it does and how it should look")
    if not reached(card, "icon"):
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
            built = render_members(root, card, item_id, run_script(folder / SCRIPT))
        except (build.BuildError, sprite.SpriteError, KeyError, ValueError) as e:
            r.add(folder / SCRIPT, f"does not build ({e})", "Fix the script")
            return r.lines
    run = f"Run: python tools/assets.py build {item_id}"
    images = {}
    for member in members(card, item_id):
        paths = {kind: folder / "game" / path for kind, path in game_paths(member).items()}
        if not paths["texture"].exists():
            r.add(paths["texture"], "missing", run if built else "Paint the sprite, or write icon.py")
            continue
        check_sprite(r, paths["texture"], colours, warnings)
        if built and not preview.same_pixels(paths["texture"], built[member]):
            r.add(paths["texture"], "is not what icon.py builds", run)
        images[member] = Image.open(paths["texture"]).convert("RGBA")
        for kind, data in game_json(card, member).items():
            if not paths[kind].exists() or paths[kind].read_text(encoding="utf-8") != dumps(data):
                r.add(paths[kind], "missing or out of date", run if built else "Write it as docs/items/layout.md shows")
    expected = {game_paths(m)[kind] for m in members(card, item_id) for kind in ("definition", "model", "texture")}
    game = folder / "game"
    for path in sorted(p for p in game.rglob("*") if p.is_file()) if game.is_dir() else []:
        if path.relative_to(game) not in expected:
            r.add(path, "belongs to no member of the item", "Remove it")
    sheet_path = folder / "preview" / "icons.png"
    if len(images) == len(members(card, item_id)) and not (
            sheet_path.exists() and preview.same_pixels(sheet_path, sheet(images))):
        r.add(sheet_path, "missing or out of date", run)
    return r.lines
