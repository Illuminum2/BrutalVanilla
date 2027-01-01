"""Build a mob's .bbmodel from a Python script (docs/mobs/building.md).

    from brutalvanilla.build import Model, Part, Box, mirror

    bear = Model("bear")
    body = bear.add(Part("body", pivot=(0, 11, 7)))
    chest = body.add(Box("chest", (14, 13, 11))).at((-7, 10, -10))
    rump = body.add(Box("rump", (14, 10, 11))).attach(chest, "back", align=["bottom"])
    bear.save("mobs/bear/bear.bbmodel")

Sides are words, the mob's own: left, right, front, back, top, bottom.
Numbers are texels on Blockbench's axes, which the bear shows (its snout at
z = -20, its ear_right at x = +3): x grows towards the mob's right, y up,
z towards its back; feet stand on y = 0. Rotations are Blockbench's degrees
about those axes: +x tips the top backwards, +y turns the right side
forwards, +z lifts the right side.

Nothing is global: a script is an ordinary function that may build several
models (variants) and save each under its own name.
"""
import base64
import importlib.util
import inspect
import io
import math
import re
import shutil
import sys
import tempfile
from pathlib import Path

from PIL import Image

from . import bbmodel, bbwrite, planes

WORDS = {   # side word -> (axis, direction along it)
    "left": (0, -1), "right": (0, 1),
    "bottom": (1, -1), "top": (1, 1),
    "front": (2, -1), "back": (2, 1),
}
AXES = ("x", "y", "z")
SNAKE = re.compile(r"^[a-z][a-z0-9]*(_[a-z0-9]+)*$")
CHANNELS = ("rotation", "position", "scale")
REST_VALUE = {"rotation": 0.0, "position": 0.0, "scale": 1.0}
INTERPOLATIONS = ("linear", "catmullrom")
LOOPS = ("loop", "once", "hold")


class BuildError(ValueError):
    """A call the builder refuses; the message names the call and the fix."""


def _whole(values, call: str, what: str, fix: str) -> tuple:
    out = []
    for v in values:
        if isinstance(v, bool) or not isinstance(v, (int, float)) or not math.isfinite(v) or v != int(v):
            raise BuildError(f"{call}: {what} {tuple(values)} is not whole texels. {fix}")
        out.append(int(v))
    return tuple(out)


def _name(name, call: str) -> str:
    if not isinstance(name, str) or not SNAKE.match(name):
        raise BuildError(f"{call}: the name {name!r} is not snake_case. Use e.g. 'front_leg_right'")
    if name == "root":
        raise BuildError(f"{call}: 'root' is taken by the game. Choose another name")
    return name


def _word(word, call: str) -> tuple:
    if word not in WORDS:
        raise BuildError(f"{call}: {word!r} is not a side. Use one of: {', '.join(WORDS)}")
    return WORDS[word]


def _offset(offset, call: str) -> list:
    """{"left": 1, "top": 2} -> [dx, dy, dz] in Blockbench axes."""
    delta = [0, 0, 0]
    for word, amount in (offset or {}).items():
        axis, sign = _word(word, call)
        (amount,) = _whole([amount], call, f"offset {word}", "Move by whole texels")
        delta[axis] += sign * amount
    return delta


def _place(size, target, face: str, align, inset, offset, call: str) -> tuple:
    """The low corner of a box of `size` put against `face` of `target` (see Box.attach)."""
    if not isinstance(target, Box):
        raise BuildError(f"{call}: attach to a Box (one already placed), not {type(target).__name__}")
    if target.from_ is None:
        raise BuildError(f"{call}: box '{target.name}' is not placed yet. Place it first with .at() or .attach()")
    axis, sign = _word(face, call)
    (inset,) = _whole([inset], call, "inset", "Overlap by whole texels")
    low = [0, 0, 0]
    low[axis] = target.to[axis] - inset if sign > 0 else target.from_[axis] + inset - size[axis]
    aligned = {}
    for word in ([align] if isinstance(align, str) else list(align or ())):
        a, s = _word(word, call)
        if a == axis:
            raise BuildError(f"{call}: align {word!r} is along the face's own axis. Align to a side across it")
        if a in aligned:
            raise BuildError(f"{call}: two align words on the {AXES[a]} axis. Give one per axis")
        aligned[a] = s
    for a in range(3):
        if a == axis:
            continue
        if a in aligned:
            low[a] = target.to[a] - size[a] if aligned[a] > 0 else target.from_[a]
            continue
        start = target.from_[a] + (target.size[a] - size[a]) / 2
        if start != int(start):
            words = [w for w, (wa, _) in WORDS.items() if wa == a]
            raise BuildError(f"{call}: centred on {AXES[a]} the box would start at {start:g}, between texels "
                             f"({target.size[a]} and {size[a]} differ by an odd number). "
                             f"Give align=['{words[0]}'] or ['{words[1]}'], or change a size by one")
        low[a] = int(start)
    return tuple(l + d for l, d in zip(low, _offset(offset, call)))


class Box:
    """A cube of whole-texel size; one size may be 0 for a flat part (a plane)."""

    def __init__(self, name: str, size):
        call = f"Box({name!r}, {size!r})"
        self.name = _name(name, call)
        self.size = _whole(size, call, "size", "Give the size as three whole numbers")
        if any(s < 0 for s in self.size) or sorted(self.size)[1] == 0:
            raise BuildError(f"{call}: a box needs at least two sizes above 0 (one 0 makes a plane)")
        self.from_ = None
        self.parent = None

    def __repr__(self):
        return f"Box({self.name!r}, {self.size}, at={self.from_})"

    @property
    def to(self) -> tuple:
        return tuple(f + s for f, s in zip(self.from_, self.size))

    def at(self, corner) -> "Box":
        """Absolute placement: corner is the box's lowest x, y and z (its left, bottom, front corner)."""
        self.from_ = _whole(corner, f"box '{self.name}'.at({corner!r})", "corner", "Give whole texels")
        return self

    def attach(self, target: "Box", face: str, align=(), inset: int = 0, offset=None) -> "Box":
        """Put this box against `face` of `target`, outside it.

        Across the face it is centred, or flush with each side named in align
        (e.g. align=["bottom", "front"]). inset pushes it that many texels into
        the target (a negative inset leaves a gap); offset moves it afterwards,
        e.g. offset={"left": 1}.
        """
        call = f"box '{self.name}'.attach('{getattr(target, 'name', target)}', {face!r})"
        self.from_ = _place(self.size, target, face, align, inset, offset, call)
        return self

    def point(self, *faces: str, offset=None) -> tuple:
        """A point on the box: on each named face, centred on the other axes.

        point("top") is the middle of the top face, point("top", "back") the
        middle of its back edge; use it for a part's pivot.
        """
        call = f"box '{self.name}'.point{faces!r}"
        if self.from_ is None:
            raise BuildError(f"{call}: the box is not placed yet. Place it first")
        p = [(f + t) / 2 for f, t in zip(self.from_, self.to)]
        for word in faces:
            axis, sign = _word(word, call)
            p[axis] = self.to[axis] if sign > 0 else self.from_[axis]
        p = [c + d for c, d in zip(p, _offset(offset, call))]
        return _whole(p, call, "the point", "Name a face on that axis or give an offset of half the odd size")

    def _move(self, delta) -> None:
        self.from_ = tuple(f + d for f, d in zip(self.from_, delta))


class Part:
    """A group: a pivot the part turns about, a rest rotation, boxes and child parts."""

    def __init__(self, name: str, pivot=None, rotation=(0, 0, 0)):
        call = f"Part({name!r})"
        self.name = _name(name, call)
        self.parent = None
        self.children = []                       # Part and Box, in the order added
        self._pivot = None
        self.pivot = pivot
        self.rotation = tuple(float(r) for r in rotation)
        if len(self.rotation) != 3 or not all(math.isfinite(r) for r in self.rotation):
            raise BuildError(f"{call}: rotation must be three numbers (degrees about x, y, z)")

    def __repr__(self):
        return f"Part({self.name!r}, pivot={self.pivot})"

    @property
    def pivot(self):
        return self._pivot

    @pivot.setter
    def pivot(self, value) -> None:
        self._pivot = None if value is None else _whole(
            value, f"part '{self.name}' pivot", "pivot", "Put the pivot on whole texels, e.g. box.point('top')")

    def add(self, item):
        """Add a Box or a child Part; returns it."""
        if not isinstance(item, (Box, Part)):
            raise BuildError(f"part '{self.name}'.add: give a Box or a Part, not {type(item).__name__}")
        _join(self, item)
        item.parent = self
        self.children.append(item)
        top = self
        while isinstance(top, Part) and top.parent is not None:
            top = top.parent
        if isinstance(top, Model):
            top._names_cache = None
        return item

    def parts(self) -> list:
        """This part and every part below it, depth first."""
        out = [self]
        for child in self.children:
            if isinstance(child, Part):
                out += child.parts()
        return out

    def boxes(self) -> list:
        """Every box in this part and below it, in outliner order."""
        out = []
        for child in _outliner_order(self):
            out += child.boxes() if isinstance(child, Part) else [child]
        return out

    def attach(self, target: Box, face: str, align=(), inset: int = 0, offset=None) -> "Part":
        """Move the whole part (boxes and pivot) so its bounding box sits against
        `face` of `target`, with the same rules as Box.attach."""
        call = f"part '{self.name}'.attach('{getattr(target, 'name', target)}', {face!r})"
        boxes = self.boxes()
        if not boxes or any(b.from_ is None for b in boxes):
            raise BuildError(f"{call}: place every box of the part first (e.g. .at((0, 0, 0)))")
        low = [min(b.from_[a] for b in boxes) for a in range(3)]
        size = [max(b.to[a] for b in boxes) - low[a] for a in range(3)]
        new = _place(size, target, face, align, inset, offset, call)
        delta = [n - l for n, l in zip(new, low)]
        for part in self.parts():
            if part.pivot is not None:
                part.pivot = tuple(p + d for p, d in zip(part.pivot, delta))
        for box in boxes:
            box._move(delta)
        return self


def _outliner_order(part) -> list:
    """Child parts first, then the part's own boxes, each in the order added (as Blockbench lists them)."""
    return [c for c in part.children if isinstance(c, Part)] + [c for c in part.children if isinstance(c, Box)]


def _join(holder, item) -> None:
    """Refuse an item that is already in a part, or names the model (or loose part) already has."""
    if item.parent is not None:
        raise BuildError(f"'{item.name}' is already in '{item.parent.name}'. Add it once")
    top = holder
    while isinstance(top, Part) and top.parent is not None:
        top = top.parent
    have = _names(top.parts if isinstance(top, Model) else [top])
    new = _names([item])
    for kind in ("part", "box"):
        clash = sorted({n for n in new[kind] if n in have[kind] or new[kind].count(n) > 1})
        if clash:
            raise BuildError(f"adding '{item.name}' to '{holder.name}': {kind} name(s) {', '.join(clash)} "
                             f"already used. Give each {kind} its own name")


def _names(items) -> dict:
    out = {"part": [], "box": []}
    for item in items:
        if isinstance(item, Box):
            out["box"].append(item.name)
            continue
        for part in item.parts():
            out["part"].append(part.name)
            out["box"] += [c.name for c in part.children if isinstance(c, Box)]
    return out


def _swap_side(name: str, call: str) -> str:
    for a, b in (("_right", "_left"), ("_left", "_right")):
        if name.endswith(a):
            return name[: -len(a)] + b
    raise BuildError(f"{call}: '{name}' has no side word at its end. Name it e.g. '{name}_right' so the twin "
                     f"can be '{name}_left'")


def mirror(part: Part) -> Part:
    """The other side's twin of a part: reflected left to right, every part and box
    name with its side word swapped (ear_right -> ear_left). Not yet added anywhere.

    The twin's boxes get their own place on the texture (not Blockbench's mirrored
    UV), so the two sides can be painted differently.
    """
    call = f"mirror(part '{part.name}')"
    if not isinstance(part, Part):
        raise BuildError(f"{call}: give a Part")
    if any(b.from_ is None for b in part.boxes()):
        raise BuildError(f"{call}: place every box of the part first")

    def copy_part(p: Part) -> Part:
        pivot = None if p.pivot is None else (-p.pivot[0], p.pivot[1], p.pivot[2])
        rx, ry, rz = p.rotation
        twin = Part(_swap_side(p.name, call), pivot=pivot, rotation=(rx, -ry if ry else 0, -rz if rz else 0))
        for child in p.children:
            if isinstance(child, Part):
                twin.add(copy_part(child))
            else:
                box = Box(_swap_side(child.name, call), child.size)
                box.from_ = (-child.to[0], child.from_[1], child.from_[2])
                twin.add(box)
        return twin

    return copy_part(part)


class Animation:
    def __init__(self, model: "Model", name: str, length, loop: str):
        call = f"animation({name!r})"
        self.model = model
        self.name = _name(name, call)
        if loop not in LOOPS:
            raise BuildError(f"{call}: loop is {loop!r}. Use one of: {', '.join(LOOPS)}")
        if not isinstance(length, (int, float)) or not length > 0:
            raise BuildError(f"{call}: length {length!r} must be a number of seconds above 0")
        self.length, self.loop = float(length), loop
        self.keys = {}                            # (part, channel, time) -> (value, interpolation)

    def key(self, part, channel: str, time, value, interpolation: str = "linear") -> "Animation":
        """One keyframe: part (name or Part), channel rotation|position|scale, time in seconds,
        value (x, y, z) in Blockbench's convention, interpolation linear|catmullrom."""
        name = part.name if isinstance(part, Part) else part
        call = f"animation '{self.name}'.key({name!r}, {channel!r}, {time!r})"
        if name not in self.model._names()["part"]:
            raise BuildError(f"{call}: the model has no part '{name}'. Add the part first or fix the name")
        if channel not in CHANNELS:
            raise BuildError(f"{call}: channel must be one of {', '.join(CHANNELS)}")
        if interpolation not in INTERPOLATIONS:
            raise BuildError(f"{call}: interpolation must be one of {', '.join(INTERPOLATIONS)}")
        if not isinstance(time, (int, float)) or not 0 <= time <= self.length:
            raise BuildError(f"{call}: time must be between 0 and the length {self.length:g}")
        value = tuple(value)
        if len(value) != 3 or not all(isinstance(v, (int, float)) and math.isfinite(v) for v in value):
            raise BuildError(f"{call}: value must be three plain numbers (x, y, z)")
        k = (name, channel, bbwrite.number(time))
        if k in self.keys:
            raise BuildError(f"{call}: there is already a keyframe at this time. Give each time once")
        self.keys[k] = (value, interpolation)
        return self


class Model:
    """A mob model: top-level parts, textures and animations. Build it, then read() or save()."""

    def __init__(self, name: str, texture_size=None):
        call = f"Model({name!r})"
        self.name = _name(name, call)
        self.parts = []
        self._names_cache = None
        self.textures = []                        # (name, PNG bytes)
        self.animations = []
        self.texture_size = None if texture_size is None else _whole(
            texture_size, call, "texture_size", "Give the texture's width and height in texels")

    def add(self, part: Part) -> Part:
        """Add a top-level part (every box sits in a part); returns it."""
        if not isinstance(part, Part):
            raise BuildError(f"model '{self.name}'.add: give a Part; boxes go into parts")
        _join(self, part)
        part.parent = self
        self.parts.append(part)
        self._names_cache = None
        return part

    def _names(self) -> dict:
        if self._names_cache is None:
            raw = _names(self.parts)
            self._names_cache = {"part": frozenset(raw["part"]), "box": frozenset(raw["box"])}
        return self._names_cache

    def part(self, name: str) -> Part:
        for top in self.parts:
            for p in top.parts():
                if p.name == name:
                    return p
        raise KeyError(f"model '{self.name}' has no part '{name}'")

    def boxes(self) -> list:
        return [b for p in self.parts for b in p.boxes()]

    def animation(self, name: str, length, loop: str = "loop") -> Animation:
        """A new animation, saved as animation.<model>.<name>; add keyframes with .key()."""
        if any(a.name == name for a in self.animations):
            raise BuildError(f"animation({name!r}): the model already has it. Give each animation its own name")
        anim = Animation(self, name, length, loop)
        self.animations.append(anim)
        return anim

    def layout(self) -> tuple:
        """The box-UV layout: ({box name: (u, v)}, (width, height)).

        Shelf packing: boxes sorted by the height of their UV rectangle (tallest
        first, ties in outliner order), placed left to right in rows. Without a
        texture_size, the width is the smallest power of two that keeps the
        sheet no taller than wide.
        """
        boxes = self.boxes()
        rects = [(b.name, 2 * (b.size[0] + b.size[2]), b.size[2] + b.size[1]) for b in boxes]
        rects.sort(key=lambda r: -r[2])

        def pack(width):
            out, x, y, row = {}, 0, 0, 0
            for name, w, h in rects:
                if x + w > width and x > 0:
                    x, y, row = 0, y + row, 0
                out[name] = (x, y)
                x, row = x + w, max(row, h)
            return out, y + row

        widest = max((w for _, w, _ in rects), default=1)
        if self.texture_size:
            width, height = self.texture_size
            uv, used = pack(width)
            if widest > width or used > height:
                raise BuildError(f"model '{self.name}': the boxes need {max(widest, width)}x{used} texels of "
                                 f"texture but texture_size is {width}x{height}. Make it larger or leave it out")
            return uv, (width, height)
        width = 16
        while True:
            if width >= widest:
                uv, used = pack(width)
                height = 16
                while height < used:
                    height *= 2
                if height <= width:
                    return uv, (width, height)
            width *= 2

    def add_texture(self, name: str, image) -> None:
        """Embed a texture: a Pillow image or PNG bytes, the size of layout()'s sheet.
        The first one is the one the cubes use; name the others <model>_blink, <model>_<coat> (docs/mobs/building.md#coats)."""
        call = f"model '{self.name}'.add_texture({name!r})"
        png = image if isinstance(image, bytes) else _png(image)
        size = Image.open(io.BytesIO(png)).size
        if size != self.layout()[1]:
            raise BuildError(f"{call}: the image is {size[0]}x{size[1]} but the layout needs "
                             f"{self.layout()[1][0]}x{self.layout()[1][1]}. Paint on Sheet(model.read())")
        if any(n == name for n, _ in self.textures):
            raise BuildError(f"{call}: the model already has it. Give each texture its own name")
        self.textures.append((name, png))

    def data(self, include_animations: bool = True) -> dict:
        """The .bbmodel content as JSON-ready data."""
        if not self.parts:
            raise BuildError(f"model '{self.name}': it has no parts. Add one with model.add(Part(...))")
        uv, size = self.layout()
        for part in (p for top in self.parts for p in top.parts()):
            if part.pivot is None:
                raise BuildError(f"part '{part.name}' has no pivot. Give pivot=... or set part.pivot")
        for box in self.boxes():
            if box.from_ is None:
                raise BuildError(f"box '{box.name}' is not placed. Use .at(...) or .attach(...)")
        texture = 0 if self.textures else None
        elements, groups = [], []

        def node(part: Part) -> dict:
            group = bbwrite.group(self.name, part.name, part.pivot, part.rotation)
            groups.append(group)
            children = []
            for child in _outliner_order(part):
                if isinstance(child, Part):
                    children.append(node(child))
                else:
                    e = bbwrite.element(self.name, child.name, child.from_, child.to, uv[child.name], texture,
                                        len(elements) % 8)
                    elements.append(e)
                    children.append(e["uuid"])
            return bbwrite.outliner_node(group["uuid"], children)

        outliner = [node(p) for p in self.parts]
        grown = planes.growth(self.read()) if include_animations else {}
        for e in elements:
            if e["name"] in grown:
                e["inflate"] = grown[e["name"]]
        group_uuid = {g["name"]: g["uuid"] for g in groups}
        textures = []
        for i, (name, png) in enumerate(self.textures):
            w, h = Image.open(io.BytesIO(png)).size
            if (w, h) != size:
                raise BuildError(f"texture '{name}' is {w}x{h} but the layout is now {size[0]}x{size[1]}. "
                                 "Add textures after the last change to the boxes")
            textures.append(bbwrite.texture(self.name, i, name, png, w, h))
        animations = []
        if include_animations:
            full_name = {a: f"animation.{self.name}.{a.name}" for a in self.animations}
            order = {c: i for i, c in enumerate(CHANNELS)}
            for anim in self.animations:
                animators = {}
                # a channel that never leaves rest moves nothing: it is not written
                moving = {(part, channel) for (part, channel, _), (value, _) in anim.keys.items()
                          if any(v != REST_VALUE[channel] for v in value)}
                for (part, channel, time), (value, interp) in sorted(
                        ((k, v) for k, v in anim.keys.items() if k[:2] in moving),
                        key=lambda kv: (order[kv[0][1]], kv[0][2])):
                    animators.setdefault(part, (group_uuid[part], []))[1].append(
                        bbwrite.keyframe(self.name, anim.name, part, channel, time, value, interp))
                ordered = {p: animators[p] for p in group_uuid if p in animators}   # outliner order
                animations.append(bbwrite.animation(self.name, full_name[anim], anim.loop, anim.length, ordered))
        return bbwrite.document(self.name, size, elements, groups, outliner, textures, animations)

    def read(self, include_animations: bool = True) -> bbmodel.Model:
        """The model as the reader sees it, without a file: for texture.Sheet, render and check."""
        if not self.parts:
            raise BuildError(f"model '{self.name}': it has no parts. Add one with model.add(Part(...))")
        uv, size = self.layout()
        for part in (p for top in self.parts for p in top.parts()):
            if part.pivot is None:
                raise BuildError(f"part '{part.name}' has no pivot. Give pivot=... or set part.pivot")
        for box in self.boxes():
            if box.from_ is None:
                raise BuildError(f"box '{box.name}' is not placed. Use .at(...) or .attach(...)")
        tex_idx = 0 if self.textures else None
        cubes = []
        group_uuid = {}
        face_names = ("north", "east", "south", "west", "up", "down")

        def build_group(part: Part, parent) -> bbmodel.Group:
            uuid = bbwrite.stable_uuid(self.name, "group", part.name)
            group_uuid[part.name] = uuid
            group = bbmodel.Group(
                name=part.name, uuid=uuid,
                origin=(float(part.pivot[0]), float(part.pivot[1]), float(part.pivot[2])),
                rotation=(float(part.rotation[0]), float(part.rotation[1]), float(part.rotation[2])),
                parent=parent,
            )
            children = []
            for child in _outliner_order(part):
                if isinstance(child, Part):
                    children.append(build_group(child, group))
                else:
                    origin = (float(child.from_[0]), float(child.from_[1]), float(child.from_[2]))
                    to = (float(child.to[0]), float(child.to[1]), float(child.to[2]))
                    off = uv[child.name]
                    cube = bbmodel.Cube(
                        name=child.name, uuid=bbwrite.stable_uuid(self.name, "cube", child.name), type="cube",
                        from_=origin, to=to, inflate=0.0, origin=origin, rotation=(0.0, 0.0, 0.0),
                        uv_offset=(float(off[0]), float(off[1])), mirror=False, box_uv=True,
                        faces={f: tex_idx for f in face_names}, parent=group,
                    )
                    cubes.append(cube)
                    children.append(cube)
            group.children = children
            return group

        roots = [build_group(p, None) for p in self.parts]
        textures = []
        for name, png in self.textures:
            w, h = Image.open(io.BytesIO(png)).size
            if (w, h) != size:
                raise BuildError(f"texture '{name}' is {w}x{h} but the layout is now {size[0]}x{size[1]}. "
                                 "Add textures after the last change to the boxes")
            source = "data:image/png;base64," + base64.b64encode(png).decode("ascii")
            textures.append(bbmodel.Texture(name=name, source=source, width=w, height=h, uv_width=w, uv_height=h))
        animations = []
        if include_animations:
            order = {c: i for i, c in enumerate(CHANNELS)}
            for anim in self.animations:
                moving = {(part, channel) for (part, channel, _), (value, _) in anim.keys.items()
                          if any(v != REST_VALUE[channel] for v in value)}
                by_part = {}
                for (part, channel, time), (value, interp) in sorted(
                        ((k, v) for k, v in anim.keys.items() if k[:2] in moving),
                        key=lambda kv: (order[kv[0][1]], kv[0][2])):
                    kf = bbmodel.Keyframe(
                        channel=channel, time=float(time), interpolation=interp,
                        points=[(float(value[0]), float(value[1]), float(value[2]))],
                    )
                    by_part.setdefault(part, []).append(kf)
                animators = [bbmodel.Animator(name=p, uuid=group_uuid[p], type="bone", keyframes=by_part[p])
                             for p in group_uuid if p in by_part]
                animations.append(bbmodel.Animation(
                    name=f"animation.{self.name}.{anim.name}", loop=anim.loop,
                    length=float(anim.length), animators=animators,
                ))
        return bbmodel.Model(
            path=Path(f"{self.name}.bbmodel"), format_version="5.0", model_format="modded_entity",
            box_uv=True, resolution=(int(size[0]), int(size[1])), roots=roots, cubes=cubes,
            textures=textures, animations=animations,
        )

    def save(self, path) -> Path:
        """Write the .bbmodel; the same model always gives the same bytes."""
        path = Path(path)
        path.write_bytes(bbwrite.dumps(self.data()))
        return path


def _png(image: Image.Image) -> bytes:
    out = io.BytesIO()
    image.convert("RGBA").save(out, format="PNG")
    return out.getvalue()


def _takes(function, params) -> bool:
    """Whether the function accepts these keyword parameters."""
    try:
        inspect.signature(function).bind(**params)
    except TypeError:
        return False
    return True


def run_script(path, **params) -> Model:
    """Import a mob's build script and call its build(**params); returns the Model."""
    model = call_script(path, "the Model", **params)
    if not isinstance(model, Model):
        raise BuildError(f"{Path(path).name}: build() returned {type(model).__name__}, not a Model")
    return model


def call_script(path, returns: str, **params):
    """Import a build script and call its build(**params); returns what that returns (`returns` names it).

    The script may `import texture` (any sibling module of its folder). Those modules are
    loaded fresh for this run and dropped afterwards, so one folder's texture.py never
    stands in for another's. They are compiled into a cache of this run only: Python's
    own __pycache__ would take an edit of the same size within the same second for the
    unchanged file.
    """
    path = Path(path).resolve()
    folder = path.parent
    local = {p.stem for p in folder.glob("*.py")} | {p.parent.name for p in folder.glob("*/__init__.py")}
    ours = lambda name: name.split(".")[0] in local
    saved = {name: sys.modules.pop(name) for name in list(sys.modules) if ours(name)}
    sys.path.insert(0, str(folder))
    prefix, sys.pycache_prefix = sys.pycache_prefix, tempfile.mkdtemp(prefix="brutalvanilla-build-")
    try:
        spec = importlib.util.spec_from_file_location(f"_build_{folder.name}", path)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        if not callable(getattr(module, "build", None)):
            raise BuildError(f"{path.name}: it has no build() function. Define build() returning {returns}")
        try:
            model = module.build(**params)
        except TypeError as e:
            if params and not _takes(module.build, params):
                raise BuildError(f"{path.name}: build() takes no parameter {', '.join(params)}. Give it one with "
                                 "the main model as default (docs/mobs/building.md#forms)") from e
            raise
    finally:
        shutil.rmtree(sys.pycache_prefix, ignore_errors=True)
        sys.pycache_prefix = prefix
        sys.path.remove(str(folder))
        for name in [n for n in sys.modules if ours(n)]:
            del sys.modules[name]
        sys.modules.update(saved)
    return model
