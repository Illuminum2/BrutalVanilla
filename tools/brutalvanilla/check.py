"""Check a mob folder against docs/mobs/layout.md.

Every problem is one line: the file, what is wrong, how to fix it. The model
rules are the subset of Blockbench's Modded Entity format the game code is
made from; a model outside it cannot be taken into the game.
"""
import datetime
import math
import re
import tomllib
from collections import Counter
from pathlib import Path

import numpy as np

from . import bbmodel, build, flight, gait, geometry, modelspace, play, preview, texture
from .texture import read_ramp

SNAKE = re.compile(r"^[a-z][a-z0-9]*(_[a-z0-9]+)*$")
TIERS = ("ambient", "common", "signature")
STAGES = ("concept", "model", "texture", "animated")
SOURCES = ("script", "blockbench")
CHANNELS = ("rotation", "position", "scale")
INTERPOLATIONS = ("linear", "catmullrom")
CARD_FIELDS = {   # field -> (type check, description)
    "id": (lambda v: isinstance(v, str), "a string"),
    "name": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string"),
    "rig": (lambda v: isinstance(v, str), "a string"),
    "tier": (lambda v: v in TIERS, "one of " + ", ".join(TIERS)),
    "real_animal": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string"),
    "habitat": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string"),
    "size": (lambda v: isinstance(v, dict) and set(v) == {"length", "height", "width"}
             and all(isinstance(x, (int, float)) and not isinstance(x, bool) and x > 0 for x in v.values()),
             "{ length = .., height = .., width = .. } in blocks, all above 0"),
    "neighbours": (lambda v: isinstance(v, list) and all(isinstance(x, str) for x in v), "a list of vanilla mob ids"),
    "palettes": (lambda v: isinstance(v, list) and all(isinstance(x, str) for x in v),
                 "a list of ramp names from style/palettes/"),
    "stage": (lambda v: v in STAGES, "one of " + ", ".join(STAGES)),
    "authors": (lambda v: isinstance(v, list) and v != [] and all(isinstance(x, str) for x in v),
                "a non-empty list of names"),
    "tools": (lambda v: isinstance(v, str) and v.strip() != "", "a non-empty string saying how the mob was made"),
}
OPTIONAL_FIELDS = {
    "source": (lambda v: v in SOURCES, "one of " + ", ".join(SOURCES)),
    "ecotype_of": (lambda v: isinstance(v, str) and SNAKE.match(v) is not None, "the id of the mob it comes from"),
}
DISTANCE_TABLES = ("walk", "trot", "run")   # gaits played by distance walked: an optional table with stride and length
OPTIONAL_TABLES = ("approved", "animations", "planned", "play", "hit", "forms", "coats", "variants") + DISTANCE_TABLES
VOCABULARY = Path("style") / "animations.toml"
VARIANT_VOCABULARY = Path("style") / "variants.toml"     # the names of [forms] and [coats]
# Texture warnings, set on the bear before and after the owner asked for more variation
# (docs/mobs/checking.md): a one-colour square this wide, more colours on one face, in all.
FLAT_SQUARE = 6
FACE_COLOURS = 7
TEXTURE_COLOURS = 16


def card_source(card: dict, folder: Path) -> str:
    """Where the model comes from: the card's 'source', else 'script' when there is a build.py."""
    return card.get("source") or ("script" if (folder / "build.py").exists() else "blockbench")


def _is_whole(values) -> bool:
    return all(abs(v - round(v)) < 1e-6 for v in values)


def _fmt(values) -> str:
    return ", ".join(f"{v:g}" for v in values)


class Report:
    def __init__(self, root: Path):
        self.root = root
        self.lines = []

    def add(self, path: Path, what: str, fix: str) -> None:
        self.lines.append(f"{path.relative_to(self.root).as_posix()}: {what}. {fix}")


def check_card(r: Report, card_path: Path, mob_id: str):
    """The mob card; returns it as a dict (fields may be missing) or None if it cannot be read."""
    if not card_path.exists():
        r.add(card_path, "missing", "Add the mob card as docs/mobs/layout.md shows")
        return None
    try:
        card = tomllib.loads(card_path.read_text(encoding="utf-8"))
    except (tomllib.TOMLDecodeError, UnicodeDecodeError) as e:
        r.add(card_path, f"is not valid TOML ({e})", "Fix the syntax")
        return None
    for key in card:
        if key not in CARD_FIELDS and key not in OPTIONAL_FIELDS and key not in OPTIONAL_TABLES:
            r.add(card_path, f"unknown field '{key}'", "Remove it; docs/mobs/layout.md lists the fields")
    for key, (ok, description) in CARD_FIELDS.items():
        if key not in card:
            r.add(card_path, f"field '{key}' is missing", f"Add it: {description}")
        elif not ok(card[key]):
            r.add(card_path, f"field '{key}' is {card[key]!r}", f"It must be {description}")
    for key, (ok, description) in OPTIONAL_FIELDS.items():
        if key in card and not ok(card[key]):
            r.add(card_path, f"field '{key}' is {card[key]!r}", f"It must be {description}")
    if card.get("ecotype_of") == mob_id:
        r.add(card_path, "ecotype_of names the mob itself", "Name the mob this ecotype comes from")
    for name in sorted(set(card.get("forms", {})) & set(card.get("coats", {})) if isinstance(card.get("forms"), dict)
                       and isinstance(card.get("coats"), dict) else []):
        r.add(card_path, f"'{name}' is in both [forms] and [coats]", "A form is sex or age, a coat is colour")
    if card.get("id") != mob_id:
        r.add(card_path, f"id is {card.get('id')!r} but the folder is '{mob_id}'", "Make them the same")
    if not SNAKE.match(mob_id):
        r.add(card_path.parent, f"mob id '{mob_id}' is not snake_case", "Rename the folder and the files")
    rig = card.get("rig")
    if isinstance(rig, str) and not (r.root / "rigs" / f"{rig}.toml").exists():
        r.add(card_path, f"rig '{rig}' has no file rigs/{rig}.toml", "Use a rig from rigs/")
    for name in card.get("palettes", []) if isinstance(card.get("palettes"), list) else []:
        if isinstance(name, str) and not (r.root / "style" / "palettes" / f"{name}.hex").exists():
            r.add(card_path, f"palette '{name}' has no file style/palettes/{name}.hex", "Use an existing ramp or add it")

    approved = card.get("approved", {})
    if not isinstance(approved, dict):
        r.add(card_path, "[approved] is not a table", "Make it a table of stage = date")
        approved = {}
    for stage, date in approved.items():
        if stage not in STAGES:
            r.add(card_path, f"[approved] has '{stage}'", "Only " + ", ".join(STAGES) + " are approved")
        elif not isinstance(date, datetime.date) or isinstance(date, datetime.datetime):
            r.add(card_path, f"[approved] {stage} is {date!r}, not a date", "Write it as YYYY-MM-DD, unquoted")
    if card.get("stage") in ("texture", "animated") and card.get("palettes") == []:
        r.add(card_path, "palettes is empty", "List the ramps the texture uses")

    for table, what in (("animations", "what it is for"), ("planned", "what it is for"), ("forms", "what differs"),
                        ("coats", "what differs, and where or when it is seen"), ("variants", "what differs")):
        entries = card.get(table, {})
        if not isinstance(entries, dict):
            r.add(card_path, f"[{table}] is not a table", f"Make it a table of name = \"{what}\"")
            card[table] = {}
            continue
        for name, text in entries.items():
            if not SNAKE.match(name):
                r.add(card_path, f"[{table}] name '{name}' is not snake_case", "Rename it")
            if not isinstance(text, str) or not text.strip():
                r.add(card_path, f"[{table}] '{name}' has no description", f"Say {what}")
    for name in sorted(set(card.get("planned", {})) & set(card.get("animations", {}))):
        r.add(card_path, f"'{name}' is in both [animations] and [planned]", "Keep it in [animations] once it is made")
    for table in DISTANCE_TABLES:
        cycle = card.get(table)
        if cycle is not None and not (isinstance(cycle, dict) and set(cycle) == {"stride", "length"} and all(
                isinstance(v, (int, float)) and not isinstance(v, bool) and v > 0 for v in cycle.values())):
            r.add(card_path, f"[{table}] is {cycle!r}", "It must be { stride = <blocks per cycle>, "
                  "length = <seconds> }, both above 0, from the walk tool's result")
            card.pop(table)
    play.check_table(lambda what, fix: r.add(card_path, what, fix), card)
    play.check_hit(lambda what, fix: r.add(card_path, what, fix), card)
    return card


def load_rig(r: Report, card: dict):
    rig = card.get("rig")
    path = r.root / "rigs" / f"{rig}.toml"
    if not isinstance(rig, str) or not path.exists():
        return None
    try:
        data = tomllib.loads(path.read_text(encoding="utf-8"))
    except tomllib.TOMLDecodeError as e:
        r.add(path, f"is not valid TOML ({e})", "Fix the syntax")
        return None
    for key in ("parts", "animations"):
        if not isinstance(data.get(key), list):
            r.add(path, f"'{key}' is missing or not a list", "Add it as docs/mobs/layout.md shows")
            return None
    if not isinstance(data.get("wanted", []), list) or not all(
            isinstance(names, list) for names in data.get("wanted_one_of", [])):
        r.add(path, "'wanted' or 'wanted_one_of' is not a list (of lists)", "Write them as docs/mobs/layout.md shows")
        return None
    return data


def load_vocabulary(r: Report):
    """The animation names of style/animations.toml as {name: table}, or None if it cannot be read."""
    path = r.root / VOCABULARY
    if not path.exists():
        r.add(path, "missing", "Restore the animation vocabulary from main")
        return None
    try:
        return tomllib.loads(path.read_text(encoding="utf-8"))
    except tomllib.TOMLDecodeError as e:
        r.add(path, f"is not valid TOML ({e})", "Fix the syntax")
        return None


def check_vocabulary(r: Report, card_path: Path, card: dict, vocabulary: dict, warnings) -> None:
    """Every animation name in the card is in the vocabulary; an old name is a warning that names the new one."""
    renamed = {old: name for name, entry in vocabulary.items() for old in entry.get("replaces", [])}
    for table in ("animations", "planned"):
        for name in card.get(table, {}):
            if name in vocabulary:
                continue
            if name in renamed:
                if warnings is not None:
                    warnings.append(f"{card_path.relative_to(r.root).as_posix()}: [{table}] '{name}' is called "
                                    f"'{renamed[name]}' in the vocabulary ({VOCABULARY.as_posix()}). Rename it "
                                    "in the card and in build.py")
            elif play.vocabulary_name(name, vocabulary) != name:
                r.add(card_path, f"[{table}] '{name}' is one side of the gesture "
                      f"'{play.vocabulary_name(name, vocabulary)}'", "List the gesture once, under its own name; "
                      "its clips are <name>_right and <name>_left (docs/mobs/animating.md#gestures)")
            else:
                r.add(card_path, f"[{table}] '{name}' is not in the animation vocabulary",
                      f"Use a name from {VOCABULARY.as_posix()}, or add it there with what it means "
                      "(docs/mobs/animating.md#the-vocabulary)")


def load_variant_vocabulary(r: Report):
    """style/variants.toml as {"forms": {...}, "coats": {...}, "later": {...}}, or None if it cannot be read."""
    path = r.root / VARIANT_VOCABULARY
    if not path.exists():
        r.add(path, "missing", "Restore the variant vocabulary from main")
        return None
    try:
        data = tomllib.loads(path.read_text(encoding="utf-8"))
    except tomllib.TOMLDecodeError as e:
        r.add(path, f"is not valid TOML ({e})", "Fix the syntax")
        return None
    return {key: data.get(key, {}) for key in ("forms", "coats", "later")}


def check_variant_names(r: Report, card_path: Path, card: dict, vocabulary: dict, warnings) -> None:
    """[forms] and [coats] use names of the variant vocabulary (an old name is a warning that names the new one);
    the old [variants] is a warning per line that says where it goes now."""
    where = VARIANT_VOCABULARY.as_posix()
    label = card_path.relative_to(r.root).as_posix()
    renamed = {kind: {old: name for name, entry in vocabulary[kind].items() for old in entry.get("replaces", [])}
               for kind in vocabulary}
    for kind, other in (("forms", "coats"), ("coats", "forms")):
        for name in card.get(kind, {}):
            if name in vocabulary[kind]:
                continue
            if name in renamed[kind]:
                if warnings is not None:
                    warnings.append(f"{label}: [{kind}] '{name}' is called '{renamed[kind][name]}' in the vocabulary "
                                    f"({where}). Rename it in the card and in build.py")
            elif name in vocabulary[other] or name in renamed[other]:
                r.add(card_path, f"[{kind}] '{name}' is one of the {other} in the vocabulary", f"Move it to [{other}]")
            elif kind == "forms":
                r.add(card_path, f"[forms] '{name}' is not a form of the vocabulary",
                      f"Use one of {', '.join(vocabulary['forms'])} ({where}); a colour is a coat, a body that "
                      "differs by place is an ecotype, a mob of its own (docs/mobs/layout.md#forms-and-coats)")
            else:
                r.add(card_path, f"[coats] '{name}' is not in the variant vocabulary",
                      f"Use a coat from {where}, or add it there with what it means (docs/mobs/layout.md#forms-and-coats)")
    if warnings is None:
        return
    for name in card.get("variants", {}):
        if name in vocabulary["forms"] or name in renamed["forms"]:
            advice = f"make it the form '{renamed['forms'].get(name, name)}' in [forms] and build it with --form"
        elif name in vocabulary["coats"] or name in renamed["coats"]:
            advice = f"make it the coat '{renamed['coats'].get(name, name)}' in [coats], a texture in every model"
        elif name in renamed["later"]:
            advice = ("it is not made for now (" + renamed["later"][name] + "): take the line out of the card; "
                      "the built file may stay")
        else:
            advice = ("a colour is a coat (add the name to the vocabulary), a body that differs is a form (sex, age) "
                      "or an ecotype, a mob of its own with ecotype_of")
        warnings.append(f"{label}: [variants] '{name}' is split into [forms] and [coats] now ({where}, "
                        f"docs/mobs/layout.md#forms-and-coats): {advice}")
    base = card.get("ecotype_of")
    if isinstance(base, str) and SNAKE.match(base) and not (r.root / "mobs" / base).is_dir():
        warnings.append(f"{label}: ecotype_of names '{base}', which is not in mobs/. Fine while that mob is in a "
                        "pull request; check the id")


def wanted_warnings(card_path: Path, rig: dict, card_animations, vocabulary) -> list:
    """The rig's wanted animations the card does not list, under their name or an old one (which check_vocabulary
    warns about): warnings now, required later."""
    label = card_path.as_posix()
    renamed = {old: name for name, entry in (vocabulary or {}).items() for old in entry.get("replaces", [])}
    card_animations = {renamed.get(name, name) for name in card_animations}
    lines = [f"{label}: the rig wants '{name}' in [animations]. Add it and make it; it will be required"
             for name in rig.get("wanted", []) if name not in card_animations]
    lines += [f"{label}: the rig wants one of {', '.join(names)} in [animations]. Add the one this mob eats "
              "with and make it; it will be required"
              for names in rig.get("wanted_one_of", []) if not set(names) & set(card_animations)]
    return lines


def load_ramps(r: Report, card: dict) -> set:
    colours = set()
    for name in card.get("palettes", []) if isinstance(card.get("palettes"), list) else []:
        path = r.root / "style" / "palettes" / f"{name}.hex"
        if isinstance(name, str) and path.exists():
            try:
                colours.update(read_ramp(path))
            except ValueError as e:
                r.add(path, str(e), "Write one RRGGBB per line")
    return colours


def check_geometry(r: Report, path: Path, model) -> None:
    if model.model_format != "modded_entity":
        r.add(path, f"format is '{model.model_format}', not Modded Entity",
              "Make a new Modded Entity project in Blockbench and copy the model into it")
    for cube in model.cubes:
        label = f"cube '{cube.name}'"
        if cube.type != "cube":
            r.add(path, f"{label} is a {cube.type}", "Build it from cubes; meshes and other elements cannot be used")
            continue
        if not cube.box_uv:
            r.add(path, f"{label} uses per-face UV", "Switch the cube to box UV")
        if not _is_whole(cube.uv_offset):
            r.add(path, f"{label} has UV offset {_fmt(cube.uv_offset)}", "Use a whole-number UV offset")
        if not _is_whole(cube.from_ + cube.to):
            r.add(path, f"{label} spans {_fmt(cube.from_)} to {_fmt(cube.to)}", "Put its corners on whole texels")
        if any(s < 0 for s in cube.size):
            r.add(path, f"{label} has a negative size", "Swap its from and to")
        if any(cube.rotation) and not _is_whole(cube.origin):
            r.add(path, f"{label} is rotated about {_fmt(cube.origin)}", "Put its pivot on whole texels")
        if cube.parent is None:
            r.add(path, f"{label} is not in a group", "Move it into the group of the part it belongs to")
        for face, index in cube.faces.items():
            if index is not None and not (isinstance(index, int) and 0 <= index < len(model.textures)):
                r.add(path, f"{label} face {face} uses texture {index!r}, which does not exist",
                      "Apply one of the model's textures to the cube")
    for group in model.groups():
        if not _is_whole(group.origin):
            r.add(path, f"group '{group.name}' has its pivot at {_fmt(group.origin)}", "Put the pivot on whole texels")
    quads = geometry.posed_quads(model)
    if quads:
        low = float(np.concatenate([q.points for q in quads])[:, 1].min())
        if abs(low) > 1e-6:
            r.add(path, f"the lowest point is at y = {low:g}", "Move the model so its feet stand on y = 0")


def check_parts(r: Report, path: Path, model, rig) -> set:
    names = Counter(g.name for g in model.groups())
    for name, count in sorted(names.items()):
        if count > 1:
            r.add(path, f"{count} groups are named '{name}'", "Give each part its own name")
        if name == "root":
            r.add(path, "a group is named 'root'", "Rename it; 'root' is taken by the game")
        elif not SNAKE.match(name):
            r.add(path, f"group '{name}' is not snake_case", "Rename it, e.g. front_leg_left")
    if rig:
        for part in rig["parts"]:
            if part not in names:
                r.add(path, f"the rig's part '{part}' is missing", f"Add a group named '{part}'")
    return set(names)


def check_textures(r: Report, path: Path, model, mob_id: str, stage, ramps: set, palettes: list) -> None:
    names = [t.name.removesuffix(".png") for t in model.textures]
    if stage in ("texture", "animated") and mob_id not in names:
        r.add(path, f"no texture named '{mob_id}'", f"Name the main texture '{mob_id}'")
    for texture, name in zip(model.textures, names):
        label = f"texture '{texture.name}'"
        if name != mob_id and not re.match(rf"^{re.escape(mob_id)}_[a-z0-9]+(_[a-z0-9]+)*$", name):
            r.add(path, f"{label} is not named '{mob_id}' or '{mob_id}_<variant>'", f"Rename it, e.g. '{mob_id}_blink'")
        try:
            image = texture.image()
        except bbmodel.ModelError:
            r.add(path, f"{label} is not an embedded PNG",
                  "Embed it (Blockbench: Settings > Export > Embed Textures) and save as PNG")
            continue
        if image.size != model.resolution or (texture.uv_width, texture.uv_height) != model.resolution:
            r.add(path, f"{label} is {image.size[0]}x{image.size[1]} (UV size {texture.uv_width}x{texture.uv_height}) "
                        f"but the model's texture size is {model.resolution[0]}x{model.resolution[1]}",
                  "Use one texel per model unit: the same size everywhere")
        if ramps:
            check_colours(r, path, model, label, np.array(image), ramps, palettes)


def _first_texture(model):
    """The pixels of the texture the cubes use (RGBA array), or None if there is none to read."""
    try:
        return np.array(model.textures[0].image().convert("RGBA")) if model.textures else None
    except bbmodel.ModelError:
        return None


def check_flush(r: Report, path: Path, model, p) -> None:
    """Faces of two cubes in one plane, looking the same way and overlapping, painted differently where
    both are drawn. Legs flush with the body's sides are the usual build and fine while the two faces
    carry the same colours there; an unpainted model is not judged."""
    pixels = _first_texture(model)
    if pixels is None or pixels.shape[:2] != (model.resolution[1], model.resolution[0]):
        return
    found = {}
    for i, j in modelspace.flush_pairs(model, p):
        a, b = pixels[p.v[i], p.u[i]], pixels[p.v[j], p.u[j]]
        if p.hidden[i] or p.hidden[j] or a[3] == 0 or b[3] == 0 or (a[:3] == b[:3]).all():
            continue
        found.setdefault(tuple(sorted((str(p.cube[i]), str(p.cube[j])))), []).append(i)
    for (a, b), hits in sorted(found.items()):
        i = hits[0]
        r.add(path, f"cubes '{a}' and '{b}' have faces in one plane looking the same way, painted differently on "
                    f"{len(hits)} texels (first: {p.cube[i]} {p.face[i]} {p.fx[i]},{p.fy[i]}); they flicker in "
                    f"the game (z-fighting)",
              "Paint them alike there (sheet.match_flush() at the end of texture.py), or move one a texel so "
              "they no longer overlap")


def texture_warnings(model, label: str, p) -> list:
    """Lines (not problems) for a texture that reads flat or uses too many colours; see docs/mobs/checking.md."""
    pixels = _first_texture(model)
    if pixels is None or pixels.shape[:2] != (model.resolution[1], model.resolution[0]):
        return []
    sheet = texture.Sheet(model)
    sheet.pixels = pixels
    stats = texture.face_stats(sheet, p)
    label = f"{label}: texture '{model.textures[0].name}'"
    lines = []
    flat = sorted((s for s in stats if s.square >= FLAT_SQUARE), key=lambda s: -s.square)
    if flat:
        lines.append(f"{label}: {len(flat)} face(s) have a one-colour block of {FLAT_SQUARE}x{FLAT_SQUARE} texels "
                     f"or more: " + ", ".join(f"{s.cube} {s.face} {s.square}x{s.square}" for s in flat)
                     + ". Break them up (texture.break_up), or say in texture.py why the area is uniform")
    busy = [s for s in stats if s.colours > FACE_COLOURS]
    if busy:
        lines.append(f"{label}: {len(busy)} face(s) use more than {FACE_COLOURS} colours: "
                     + ", ".join(f"{s.cube} {s.face} {s.colours}" for s in busy)
                     + ". Keep a surface to 3 to 5 steps of one ramp, plus a feature's colours")
    total = texture.colour_count(pixels)
    if total > TEXTURE_COLOURS:
        lines.append(f"{label}: {total} colours in all, more than {TEXTURE_COLOURS}. Use fewer steps per material")
    return lines


def _face_owners(model, shape) -> tuple:
    """An array giving each texel's face (index into the list), -1 where no face uses it."""
    owners = np.full(shape, -1)
    names = []
    for cube in model.cubes:
        if cube.type != "cube":
            continue
        for face, rect in geometry.face_rects(cube).items():
            u0, v0, u1, v1 = (max(0, int(x)) for x in rect)
            names.append((cube.name, face, u0, v0))
            owners[v0:v1, u0:u1] = len(names) - 1
    return owners, names


def check_colours(r: Report, path: Path, model, label: str, pixels, ramps: set, palettes: list) -> None:
    visible = pixels[..., 3] > 0          # fully transparent texels do not count
    rgb = pixels[..., :3].astype(np.int64)
    packed = (rgb[..., 0] << 16) | (rgb[..., 1] << 8) | rgb[..., 2]
    allowed = np.array(sorted((a << 16) | (b << 8) | c for a, b, c in ramps), dtype=np.int64)
    bad = visible & ~np.isin(packed, allowed)
    if not bad.any():
        return
    colours, counts = np.unique(packed[bad], return_counts=True)
    owners, names = _face_owners(model, packed.shape)
    parts = []
    for colour, count in sorted(zip(colours.tolist(), counts.tolist()), key=lambda c: (-c[1], c[0]))[:6]:
        here = bad & (packed == colour)
        on_face = here & (owners >= 0)
        ys, xs = np.nonzero(on_face if on_face.any() else here)
        y, x = int(ys[0]), int(xs[0])
        if owners[y, x] >= 0:
            cube, face, u0, v0 = names[owners[y, x]]
            where = f"{cube} {face} {x - u0},{y - v0}"
        else:
            where = f"texel {x},{y}, on no face"
        parts.append(f"#{colour:06x} ({count} texels, e.g. {where})")
    more = f" and {len(colours) - 6} more" if len(colours) > 6 else ""
    r.add(path, f"{label} has {len(colours)} colours not in the card's ramps ({', '.join(palettes)}): "
                f"{', '.join(parts)}{more}",
          "Repaint those texels with ramp colours, or add the ramp they come from to 'palettes'")


def check_animations(r: Report, path: Path, model, mob_id: str, parts: set) -> set:
    """Returns the short names of the model's animations."""
    found = set()
    for animation in model.animations:
        m = re.match(rf"^animation\.{re.escape(mob_id)}\.([a-z][a-z0-9_]*)$", animation.name)
        if not m:
            r.add(path, f"animation '{animation.name}' is not named animation.{mob_id}.<name>",
                  f"Rename it, e.g. animation.{mob_id}.walk")
        else:
            found.add(m.group(1))
        label = f"animation '{animation.name}'"
        for animator in animation.animators:
            if animator.type != "bone":
                if animator.keyframes:
                    r.add(path, f"{label} has {animator.type} keyframes ({animator.name or 'effects'})",
                          "Remove sound, particle and timeline keyframes; the game code plays effects")
                continue
            if animator.name not in parts and animator.keyframes:
                r.add(path, f"{label} moves '{animator.name}', which is not a part of the model",
                      "Delete those keyframes or rename the part back")
            channels, interpolations, molang = set(), set(), False
            for k in animator.keyframes:
                if k.channel not in CHANNELS:
                    channels.add(k.channel)
                if k.interpolation not in INTERPOLATIONS:
                    interpolations.add(k.interpolation)
                molang |= any(not isinstance(v, float) for p in k.points for v in p)
            for channel in sorted(channels):
                r.add(path, f"{label} has {channel} keyframes on '{animator.name}'",
                      "Use rotation, position and scale only")
            for interpolation in sorted(interpolations):
                r.add(path, f"{label} uses {interpolation} keyframes on '{animator.name}'",
                      "Set them to linear or catmull-rom")
            if molang:
                r.add(path, f"{label} has Molang on '{animator.name}'", "Use plain numbers")
    return found


def flies(folder: Path) -> bool:
    """Whether the mob's plan has a gait in the air; one that only flaps as it falls, an ostrich, has none."""
    plan = folder / "behaviour.toml"
    if not plan.exists():
        return False
    return "fly" in tomllib.loads(plan.read_text(encoding="utf-8")).get("profile", {}).get("moves", {})


def check_mob(root: Path, mob_id: str, warnings: list = None) -> list:
    """The problems, one line each. Given a list, `warnings` gets the lines that do not fail
    the check (a texture that reads flat or uses many colours)."""
    root = Path(root)
    folder = root / "mobs" / mob_id
    r = Report(root)
    if not folder.is_dir():
        r.add(root / "mobs", f"there is no mob '{mob_id}'", "Check the id")
        return r.lines
    card = check_card(r, folder / "mob.toml", mob_id)
    if card is None:
        return r.lines
    stage = card.get("stage")
    rig = load_rig(r, card)
    ramps = load_ramps(r, card)
    card_animations = card.get("animations", {})
    vocabulary = load_vocabulary(r)
    if vocabulary is not None:
        check_vocabulary(r, folder / "mob.toml", card, vocabulary, warnings)
    variant_vocabulary = load_variant_vocabulary(r)
    if variant_vocabulary is not None:
        check_variant_names(r, folder / "mob.toml", card, variant_vocabulary, warnings)
    if rig is not None and warnings is not None:
        warnings += wanted_warnings((folder / "mob.toml").relative_to(root), rig, card_animations, vocabulary)

    model_path = folder / f"{mob_id}.bbmodel"
    model = None
    if not model_path.exists():
        if stage in STAGES[1:]:
            r.add(model_path, "missing", f"Save the Blockbench model as mobs/{mob_id}/{mob_id}.bbmodel")
    else:
        try:
            model = bbmodel.load(model_path)
        except bbmodel.ModelError as e:
            r.add(model_path, f"cannot be read ({e})", "Open and save it again in Blockbench")
    # A model hand-edited in Blockbench no longer matches its script: only a scripted one is compared.
    if model is not None and card_source(card, folder) == "script":
        if (folder / "build.py").exists():
            check_built(r, folder / "build.py", model_path, model)
        else:
            r.add(folder / "build.py", "missing, but the card says source = \"script\"",
                  "Add the build script, or set source = \"blockbench\" if the model is edited by hand")
    if model is not None:
        check_geometry(r, model_path, model)
        if all(c.type == "cube" for c in model.cubes):
            p = modelspace.texel_field(model)
            check_flush(r, model_path, model, p)
            if warnings is not None and stage in ("texture", "animated"):
                warnings += texture_warnings(model, model_path.relative_to(root).as_posix(), p)
        parts = check_parts(r, model_path, model, rig)
        check_textures(r, model_path, model, mob_id, stage, ramps, card.get("palettes") or [])
        animations = check_animations(r, model_path, model, mob_id, parts)
        # a gesture with two sides is one name in the card and two clips in the model
        named = {name: play.vocabulary_name(name, vocabulary or {}) for name in animations}
        for name in sorted(name for name in animations if named[name] not in card_animations):
            r.add(folder / "mob.toml", f"the model's animation '{name}' is not in [animations]",
                  "Add it with what it is for" if named[name] == name else f"Add '{named[name]}' with what it is for")
        for animation in model.animations:
            name = animation.name.rsplit(".", 1)[-1]
            if name not in DISTANCE_TABLES or name not in card:
                continue
            if abs(animation.length - card[name]["length"]) > 1e-6:
                r.add(folder / "mob.toml", f"[{name}] length is {card[name]['length']:g} s but the {name} "
                      f"animation is {animation.length:g} s",
                      f"Remove [{name}]: the play data reads stride and length from the model")
            elif warnings is not None and play.legs(model):
                read = gait.read_stride(model, animation.name, play.legs(model))
                if abs(card[name]["stride"] - read) > play.STRIDE_SPREAD * read:
                    warnings.append(f"mobs/{mob_id}/mob.toml: [{name}] stride is {card[name]['stride']:g}, but the "
                                    f"{name} animation's feet travel {read:g} blocks per cycle. Remove [{name}]: the "
                                    "play data reads the stride from the animation")
        if vocabulary is not None:
            play.check_clips(r, folder / "mob.toml", model_path, card, model, vocabulary, parts, warnings)
            check_play_file(r, folder, card, model, vocabulary, warnings)
        if flies(folder):
            for problem in flight.problems(model):
                r.add(model_path, problem, "See docs/behaviour/working/flight.md#the-clips-of-a-flight")
        if stage == "animated":
            made = set(named.values()) | {n for n in card_animations if play.vocabulary_name(n, vocabulary or {}) != n}
            for name in sorted(set(card_animations) - made):
                r.add(model_path, f"animation '{name}' from the card is missing",
                      f"Add animation.{mob_id}.{name} or remove it from the card")
    if stage in STAGES[1:] and not (folder / "behaviour.md").exists():
        r.add(folder / "behaviour.md", "missing", "Write what the mob does in the concept stage, before modelling")
    if stage == "animated":
        for name in rig["animations"] if rig else []:
            if name not in card_animations and not (name == "breathe" and "idle" in card_animations):
                r.add(folder / "mob.toml", f"the rig's animation '{name}' is not in [animations]",
                      "Add it and make it in the model")
        if "idle" in card_animations and warnings is not None:   # a mob from before the ambients
            warnings.append(f"mobs/{mob_id}/mob.toml: 'idle' is the old way to stand, one clip for all of it. When "
                            "the mob's animations are next updated, make the ambients instead ('breathe', and "
                            "'sway' where it suits the animal) and remove it (docs/mobs/animating.md#ambients)")
    if model is not None and (folder / "preview").is_dir():
        check_previews(r, folder / "preview", bbmodel.look(model, mob_id, None, list(card.get("coats", {}))), mob_id)
    if model is not None:
        check_variants(r, folder, card, rig, ramps, model, warnings)
    return r.lines


def check_play_file(r: Report, folder: Path, card: dict, model, vocabulary: dict, warnings) -> None:
    """mobs/<id>/<id>.play.json says what the card, the vocabulary and the model say: it is what the game side
    reads. A mob from before the file gets a warning until it has one."""
    path = play.file_path(folder)
    if card.get("stage") != "animated":
        return
    run = f"Run: python tools/assets.py play {folder.name}"
    if not path.exists():
        if warnings is not None:
            warnings.append(f"{path.relative_to(r.root).as_posix()}: missing. {run}; it will be required")
        return
    if path.read_text(encoding="utf-8") != play.dumps(play.play_data(folder.name, card, model, vocabulary)):
        r.add(path, "differs from what the card, the vocabulary and the model say", run)


def _own_boxes(group) -> list:
    """A part's own cubes (not those of its child parts) as sorted (from, to) pairs."""
    return sorted((tuple(c.from_), tuple(c.to)) for c in group.children if not isinstance(c, bbmodel.Group))


def check_variants(r: Report, folder: Path, card: dict, rig, ramps: set, main, warnings) -> None:
    """Each form of the card that exists, <id>_<form>.bbmodel, and each variant of the old [variants], by the main
    model's rules, with the rig's parts and the main model's animations; then the coats in every model. A form has
    a body of its own (antlers left out, longer horns); an old variant changes the texture and small parts (tufts),
    so a rig part whose own boxes or pivot differ from the main model's is a warning there (docs/mobs/layout.md)."""
    mob_id = folder.name
    main_animations = {a.name for a in main.animations}
    main_parts = {g.name: g for g in main.groups()}
    models = [(folder / f"{mob_id}.bbmodel", mob_id, main)]
    kinds = [("form", name) for name in card.get("forms", {})] + [("variant", name) for name in card.get("variants", {})]
    for kind, name in kinds:
        if not SNAKE.match(name):
            continue
        path = folder / f"{mob_id}_{name}.bbmodel"
        if not path.exists():
            continue
        try:
            model = bbmodel.load(path)
        except bbmodel.ModelError as e:
            r.add(path, f"cannot be read ({e})", "Build it again")
            continue
        if card_source(card, folder) == "script" and (folder / "build.py").exists():
            check_built(r, folder / "build.py", path, model, **{kind: name})
        check_geometry(r, path, model)
        if all(c.type == "cube" for c in model.cubes):
            check_flush(r, path, model, modelspace.texel_field(model))
        parts = check_parts(r, path, model, rig)
        check_textures(r, path, model, mob_id, None, ramps, card.get("palettes") or [])
        if card.get("stage") in ("texture", "animated") and f"{mob_id}_{name}" not in [
                t.name.removesuffix(".png") for t in model.textures]:
            r.add(path, f"no texture named '{mob_id}_{name}'", f"Name the {kind}'s texture '{mob_id}_{name}'")
        check_animations(r, path, model, mob_id, parts)
        have = {a.name for a in model.animations}
        for animation in sorted(main_animations - have):
            r.add(path, f"the main model's animation '{animation}' is missing",
                  f"A {kind} has the main model's animations; build it from the same build.py")
        for animation in sorted(have - main_animations):
            r.add(path, f"animation '{animation}' is not in the main model",
                  f"A {kind} has the main model's animations only")
        if kind == "form":
            models.append((path, f"{mob_id}_{name}", model))
        if warnings is None or kind == "form":
            continue
        for part in rig["parts"] if rig else []:
            mine = next((g for g in model.groups() if g.name == part), None)
            theirs = main_parts.get(part)
            if mine is None or theirs is None:
                continue
            if _own_boxes(mine) != _own_boxes(theirs) or tuple(mine.origin) != tuple(theirs.origin):
                warnings.append(f"{path.relative_to(r.root).as_posix()}: the rig's part '{part}' has other boxes or "
                                "another pivot than in the main model. A variant changes the texture and adds or "
                                "removes small parts of their own (tufts); a different body is a form or an "
                                "ecotype (docs/mobs/layout.md#forms-and-coats)")
    check_coats(r, card, models)


def check_coats(r: Report, card: dict, models: list) -> None:
    """The coats of the card in the models (path, texture stem, model): a coat's parts are groups named
    coat_<coat>_<part>; once one model has a coat's texture, every model has every coat, <stem>_<coat>, and
    <stem>_<coat>_blink beside a <stem>_blink (docs/mobs/layout.md#forms-and-coats)."""
    coats = [c for c in card.get("coats", {}) if SNAKE.match(c)]
    for path, _, model in models:
        for group in model.groups():
            if bbmodel.coat_of(group.name, coats) == "":
                r.add(path, f"group '{group.name}' belongs to no coat of the card",
                      "Name a coat's parts coat_<coat>_<part> with a coat from [coats], or rename the group")
    textures = {path: {t.name.removesuffix(".png") for t in model.textures} for path, _, model in models}
    if not any(f"{stem}_{coat}" in textures[path] for path, stem, _ in models for coat in coats):
        return                                       # the coats are not made yet
    for path, stem, _ in models:
        for coat in coats:
            if f"{stem}_{coat}" not in textures[path]:
                r.add(path, f"no texture '{stem}_{coat}' of the coat '{coat}'",
                      "Every model has every coat: add it in build.py (docs/mobs/building.md#coats) and build again")
            elif f"{stem}_blink" in textures[path] and f"{stem}_{coat}_blink" not in textures[path]:
                r.add(path, f"no texture '{stem}_{coat}_blink' beside '{stem}_blink'",
                      "Give each coat its blink texture as the main one has")


def check_previews(r: Report, folder: Path, model, mob_id: str) -> None:
    """The committed sheets; preview/work/ is not committed and not checked."""
    if not (folder / "turnaround.png").exists():
        r.add(folder / "turnaround.png", "missing", f"Run: python tools/assets.py preview {mob_id}")
    for path in sorted(p for p in folder.iterdir() if p.is_file()):
        image = preview.make(model, mob_id, path.name, preview.recorded_scale(path))
        if image is None:
            r.add(path, "is not an image the preview tool makes",
                  f"Remove it; single views and close-ups belong in preview/{preview.WORK}/")
        elif not preview.same_pixels(path, image):
            r.add(path, "is out of date", f"Run: python tools/assets.py preview {mob_id}")


def mob_ids(root: Path) -> list:
    mobs = Path(root) / "mobs"
    return sorted(p.name for p in mobs.iterdir() if p.is_dir()) if mobs.is_dir() else []


def model_content(model) -> dict:
    """What the game is made from, without Blockbench's uuids, colours and UI state: the
    outliner tree with pivots, rotations and cubes, the texture pixels, the keyframes."""
    def tree(items):
        out = []
        for item in items:
            if isinstance(item, bbmodel.Group):
                out.append(("part", item.name, item.origin, item.rotation, tree(item.children)))
            else:
                out.append(("cube", item.name, item.type, item.from_, item.to, item.inflate, item.origin,
                            item.rotation, item.uv_offset, item.mirror, item.box_uv))
        return out
    textures = []
    for t in model.textures:
        try:
            textures.append((t.name, t.image().size, t.image().tobytes()))
        except bbmodel.ModelError:
            textures.append((t.name, t.source))
    animations = [(a.name, a.loop, a.length, sorted(
        ((an.name, an.type, k.channel, k.time, k.interpolation, tuple(k.points))
         for an in a.animators for k in an.keyframes), key=repr)) for a in model.animations]
    return {"model format": model.model_format, "texture size": model.resolution, "parts and cubes": tree(model.roots),
            "textures": textures, "animations": animations}


PLAYS_ALIKE = {"rotation": 1.5, "position": 0.15, "scale": 0.01}     # degrees, texels, factor


def _animations_alike(have, want) -> bool:
    """Whether two models' animations play the same: the same animations, parts and channels, and at
    64 moments of each the same values within PLAYS_ALIKE. Keys are fitted to a tolerance and the fit
    chooses its key times from floating-point results that differ in the last digit between systems,
    so the keyframes themselves are not compared; a channel that never leaves rest counts as absent
    (the builder no longer writes one)."""
    if [(a.name, a.loop, a.length) for a in have.animations] != [(a.name, a.loop, a.length) for a in want.animations]:
        return False
    for a, b in zip(have.animations, want.animations):
        def channels(animation):
            out = {}
            for animator in animation.animators:
                moved = play.moved_channels(animator)
                for k in animator.keyframes:
                    if k.points and (k.channel in moved or k.channel not in play.CHANNELS):
                        out.setdefault((animator.name, animator.type, k.channel), []).append(k)
            return out
        ca, cb = channels(a), channels(b)
        if set(ca) != set(cb):
            return False
        for key, keys in ca.items():
            if {k.interpolation for k in keys} - {"linear", "catmullrom"} or \
                    {k.interpolation for k in cb[key]} - {"linear", "catmullrom"}:
                if [(k.time, k.interpolation, tuple(k.points)) for k in keys] != \
                        [(k.time, k.interpolation, tuple(k.points)) for k in cb[key]]:
                    return False
                continue
            limit = PLAYS_ALIKE.get(key[2], 0.0)
            times = [a.length * n / 64 for n in range(65)]
            apart = np.abs(geometry.channel_values(keys, times) - geometry.channel_values(cb[key], times))
            if (apart.max(axis=1) > limit).any():
                return False
    return True


def _parts_alike(have, want) -> bool:
    """Compare the outliner exactly, except for numerical noise in rest rotations."""
    if len(have) != len(want):
        return False
    for a, b in zip(have, want):
        if a[:2] != b[:2]:
            return False
        # Both entries have the same kind; only their rotation gets a tolerance.
        angle = 3 if a[0] == "part" else 7
        if a[:angle] != b[:angle] or any(
                not math.isclose(x, y, rel_tol=0.0, abs_tol=1e-8)
                for x, y in zip(a[angle], b[angle], strict=True)):
            return False
        if a[0] == "part":
            if not _parts_alike(a[4], b[4]):
                return False
        elif a[angle + 1:] != b[angle + 1:]:
            return False
    return True


def content_differences(have, want) -> list:
    """Which parts of model_content differ between two models; animations count as the same when they
    play the same (_animations_alike)."""
    a, b = model_content(have), model_content(want)
    differ = []
    for key in b:
        if key == "parts and cubes":
            same = _parts_alike(a[key], b[key])
        elif key == "animations":
            continue
        else:
            same = a[key] == b[key]
        if not same:
            differ.append(key)
    return differ if _animations_alike(have, want) else differ + ["animations"]


def check_built(r: Report, script: Path, model_path: Path, model, **params) -> None:
    """A mob with a build script: the committed model must be what the script builds (compared as
    content, so PNG encoders and uuids do not matter; animations by how they play)."""
    try:
        built = build.run_script(script, **params).read()
    except Exception as e:   # the script is the contributor's code: any error is a finding
        r.add(script, f"fails: {type(e).__name__}: {e}", "Fix the script so it builds")
        return
    differ = content_differences(model, built)
    if differ:
        r.add(model_path, f"differs from what build.py builds ({', '.join(differ)})",
              f"Run: python tools/assets.py build {script.parent.name}"
              + "".join(f" --{k} {v}" for k, v in params.items()) + ", or change build.py to match")
