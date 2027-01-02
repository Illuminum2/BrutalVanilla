"""Read Blockbench .bbmodel files (reading only).

Reads what Blockbench 5 writes (format_version 5.0: groups in a top-level
list, the outliner refers to them by uuid) and the older layout where the
outliner holds the group data itself.
"""
import base64
import io
import json
from dataclasses import dataclass, field, replace
from pathlib import Path

from PIL import Image


class ModelError(Exception):
    """The file cannot be read as a .bbmodel."""


@dataclass
class Cube:
    name: str
    uuid: str
    type: str                      # "cube"; anything else is kept so the checker can report it
    from_: tuple = (0.0, 0.0, 0.0)
    to: tuple = (0.0, 0.0, 0.0)
    inflate: float = 0.0
    origin: tuple = (0.0, 0.0, 0.0)
    rotation: tuple = (0.0, 0.0, 0.0)
    uv_offset: tuple = (0.0, 0.0)
    mirror: bool = False
    box_uv: bool = True
    faces: dict = field(default_factory=dict)   # face name -> texture index, or None
    grown: float = field(default=0.0, compare=False)   # the file's inflate, for the game only (planes.growth)
    parent: "Group | None" = field(default=None, repr=False, compare=False)

    @property
    def size(self) -> tuple:
        return tuple(t - f for f, t in zip(self.from_, self.to))


@dataclass
class Group:
    name: str
    uuid: str
    origin: tuple = (0.0, 0.0, 0.0)
    rotation: tuple = (0.0, 0.0, 0.0)
    children: list = field(default_factory=list)   # Group and Cube, in outliner order
    parent: "Group | None" = field(default=None, repr=False, compare=False)


@dataclass
class Texture:
    name: str
    source: str                    # the data URL, "" when the texture is linked
    width: int
    height: int
    uv_width: int
    uv_height: int

    def image(self) -> Image.Image:
        """The embedded image as RGBA; ModelError if it is not an embedded PNG."""
        prefix = "data:image/png;base64,"
        if not self.source.startswith(prefix):
            raise ModelError(f"texture {self.name!r} is not an embedded PNG")
        try:
            data = base64.b64decode(self.source[len(prefix):], validate=True)
            img = Image.open(io.BytesIO(data))
            if img.format != "PNG":
                raise ValueError("not a PNG")
            return img.convert("RGBA")
        except (ValueError, OSError) as e:
            raise ModelError(f"texture {self.name!r} cannot be decoded: {e}") from e


@dataclass
class Keyframe:
    channel: str                   # rotation, position, scale, or an effect channel
    time: float
    interpolation: str
    points: list                   # one or two (x, y, z); a value is a float, or a str if not a number


@dataclass
class Animator:
    name: str
    uuid: str
    type: str                      # "bone" for groups; "effect" for sound/particle/timeline
    keyframes: list


@dataclass
class Animation:
    name: str
    loop: str                      # loop | once | hold
    length: float
    animators: list


@dataclass
class Model:
    path: Path
    format_version: str
    model_format: str
    box_uv: bool
    resolution: tuple
    roots: list                    # top-level outliner entries: Group and loose Cube
    cubes: list                    # every element, in file order
    textures: list
    animations: list

    def groups(self) -> list:
        """Every group, depth first in outliner order."""
        out = []

        def walk(items):
            for item in items:
                if isinstance(item, Group):
                    out.append(item)
                    walk(item.children)
        walk(self.roots)
        return out


def _vec(value, n=3, default=0.0) -> tuple:
    if not value:
        return (default,) * n
    return tuple(float(v) for v in value)


def _number(value):
    try:
        return float(value)
    except (TypeError, ValueError):
        return str(value).strip()


def _legacy(format_version: str) -> bool:
    try:
        return int(str(format_version).split(".")[0]) < 5
    except ValueError:
        return False


def _cube(e: dict, default_box_uv: bool) -> Cube:
    faces = {}
    for name, face in (e.get("faces") or {}).items():
        faces[name] = face.get("texture") if isinstance(face, dict) else None
    return Cube(
        name=e.get("name", ""), uuid=e.get("uuid", ""), type=e.get("type", "cube"),
        from_=_vec(e.get("from")), to=_vec(e.get("to")), grown=float(e.get("inflate", 0)),
        origin=_vec(e.get("origin")), rotation=_vec(e.get("rotation")),
        uv_offset=_vec(e.get("uv_offset"), 2), mirror=bool(e.get("mirror_uv", False)),
        box_uv=bool(e.get("box_uv", default_box_uv)), faces=faces)


def _keyframe(k: dict, legacy: bool) -> Keyframe:
    channel = k.get("channel", "")
    is_rot = channel == "rotation"
    convert = legacy and (is_rot or channel == "position")
    points = []
    for p in k.get("data_points") or ():
        x = _number(p.get("x", 0))
        y = _number(p.get("y", 0))
        z = _number(p.get("z", 0))
        # Before format 5.0 Blockbench stored Bedrock-style values: position X and
        # rotation X/Y have the opposite sign. Convert to the 5.0 convention.
        if convert:
            if isinstance(x, float):
                x = -x
            if is_rot and isinstance(y, float):
                y = -y
        points.append((x, y, z))
    return Keyframe(channel=channel, time=float(k.get("time", 0)),
                    interpolation=k.get("interpolation", "linear"), points=points)


def load(path) -> Model:
    path = Path(path)
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as e:
        raise ModelError(f"{path.name}: cannot read: {e}") from e
    return parse(data, path)


def parse(data, path: Path) -> Model:
    """A .bbmodel's JSON content as a Model; path names it in errors (a model in memory has no file)."""
    if not isinstance(data, dict) or "meta" not in data:
        raise ModelError(f"{path.name}: not a .bbmodel (no 'meta')")
    meta = data["meta"]
    version = str(meta.get("format_version", ""))
    legacy = _legacy(version)
    box_uv = bool(meta.get("box_uv", False))

    cubes = [_cube(e, box_uv) for e in data.get("elements", [])]
    by_uuid = {c.uuid: c for c in cubes}
    group_data = {g["uuid"]: g for g in data.get("groups", []) if "uuid" in g}

    def build(entry, parent):
        if isinstance(entry, str):
            cube = by_uuid.get(entry)
            if cube is None:
                raise ModelError(f"{path.name}: outliner names element {entry} that does not exist")
            cube.parent = parent
            return cube
        if not isinstance(entry, dict):
            raise ModelError(f"{path.name}: unexpected outliner entry {entry!r}")
        g = entry if "name" in entry else group_data.get(entry.get("uuid"))
        if g is None:
            raise ModelError(f"{path.name}: outliner names group {entry.get('uuid')} that does not exist")
        group = Group(name=g.get("name", ""), uuid=g.get("uuid", ""), origin=_vec(g.get("origin")),
                      rotation=_vec(g.get("rotation")), parent=parent)
        group.children = [build(child, group) for child in entry.get("children", [])]
        return group

    roots = [build(entry, None) for entry in data.get("outliner", [])]

    res = data.get("resolution") or {}
    textures = []
    for t in data.get("textures", []):
        w, h = int(t.get("width", 0) or 0), int(t.get("height", 0) or 0)
        textures.append(Texture(name=t.get("name", ""), source=t.get("source", "") or "", width=w, height=h,
                                uv_width=int(t.get("uv_width", w) or w), uv_height=int(t.get("uv_height", h) or h)))

    animations = []
    for a in data.get("animations", []):
        animators = []
        for uuid, an in (a.get("animators") or {}).items():
            animators.append(Animator(name=an.get("name", ""), uuid=uuid, type=an.get("type", "bone"),
                                      keyframes=[_keyframe(k, legacy) for k in an.get("keyframes", [])]))
        animations.append(Animation(name=a.get("name", ""), loop=a.get("loop", "once"),
                                    length=float(a.get("length", 0)), animators=animators))

    return Model(path=path, format_version=version, model_format=meta.get("model_format", ""),
                 box_uv=box_uv, resolution=(int(res.get("width", 16)), int(res.get("height", 16))),
                 roots=roots, cubes=cubes, textures=textures, animations=animations)


# --- coats: one model, a texture and the parts of each coat (docs/mobs/layout.md#forms-and-coats) -------

def coat_of(group_name: str, coats) -> str | None:
    """The coat a group belongs to: 'coat_<coat>' or 'coat_<coat>_<part>' for a coat of the card (the longest that
    fits), '' for another 'coat_' group, None for a group of every coat."""
    if not group_name.startswith("coat_"):
        return None
    fits = [c for c in coats if group_name == f"coat_{c}" or group_name.startswith(f"coat_{c}_")]
    return max(fits, key=len) if fits else ""


def look(model: Model, stem: str, coat: str | None, coats) -> Model:
    """The model as the game shows it with a coat, or with none (coat None): the parts of other coats left out,
    and with a coat its textures <stem>_<coat> (and _blink) only, so the renderer takes the coat's. ValueError
    if the model has no texture of that coat."""
    def keep(items):
        out = []
        for item in items:
            if isinstance(item, Group):
                owner = coat_of(item.name, coats)
                if owner is None or (coat is not None and owner == coat):
                    out.append(replace(item, children=keep(item.children)))
            else:
                out.append(item)
        return out

    roots = keep(model.roots)
    kept = set()

    def collect(items):
        for item in items:
            if isinstance(item, Group):
                collect(item.children)
            else:
                kept.add(id(item))
    collect(roots)
    textures = model.textures
    if coat is not None:
        textures = [t for t in model.textures if t.name.removesuffix(".png") in (f"{stem}_{coat}", f"{stem}_{coat}_blink")]
        if not textures:
            raise ValueError(f"{model.path.name} has no texture '{stem}_{coat}'")
    return replace(model, roots=roots, cubes=[c for c in model.cubes if id(c) in kept], textures=textures)
