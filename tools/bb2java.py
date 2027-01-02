#!/usr/bin/env python3
"""Generate vanilla Minecraft (26.3, Mojang names) entity model and animation Java code
from a Blockbench .bbmodel or a GeckoLib/Bedrock .geo.json (+ .animation.json).

    python3 tools/bb2java.py <file.bbmodel|file.geo.json> --package <pkg> --out <dir>
            [--animations <file.animation.json>] [--name <Base>] [--root <dir>] [--skip-molang]
            [--play-package <pkg>] [--play-out <dir>]
    python3 tools/bb2java.py --check <dir>

Generate mode writes <Name>Model.java (part-name constants + createBodyLayer()) and, when the
input has animations, <Name>Animations.java (one AnimationDefinition constant per animation)
into --out. When a <name>.play.json (play data, format 3) lies next to the source, it also writes
<Name>Play.java, plain Java without Minecraft classes, into --play-out (default --out).
--check finds every generated file below <dir>, regenerates it in memory from the
source recorded in its header and exits 1 if any file is stale or missing.

Python 3 stdlib only. The play data class is built on brutalvanilla.anim.PlayData (game/anim); its RIG
is the animation player's rig. See game/README.md for how the game build runs this.
"""

from __future__ import annotations

import argparse
import itertools
import json
import math
import re
import struct
import sys
from dataclasses import dataclass, field
from pathlib import Path

GENERATOR = "tools/bb2java.py"
MARKER = "// bb2java: "
JAVA_KEYWORDS = set("""abstract assert boolean break byte case catch char class const continue default do double
else enum extends final finally float for goto if implements import instanceof int interface long native new
package private protected public return short static strictfp super switch synchronized this throw throws
transient try void volatile while true false null var record yield sealed permits""".split())
ZERO3 = (0.0, 0.0, 0.0)
BEZIER_SAMPLE_STEP = 0.05  # seconds (one game tick)


class ConversionError(Exception):
    """The input uses something that cannot be converted faithfully."""


class Log:
    def __init__(self, quiet: bool = False):
        self.quiet = quiet
        self.warnings: list[str] = []

    def warn(self, msg: str) -> None:
        self.warnings.append(msg)
        if not self.quiet:
            print(f"warning: {msg}", file=sys.stderr)


# --------------------------------------------------------------------------------------------
# Intermediate representation. All geometry is in Blockbench's internal space: absolute pixel
# coordinates, Y up, feet at y = 0, and Blockbench's (three.js) rotation convention in degrees.
# Animation values are Blockbench/Bedrock keyframe values, which vanilla uses unchanged.
# --------------------------------------------------------------------------------------------

@dataclass
class Cube:
    name: str
    frm: tuple
    to: tuple
    uv: tuple
    inflate: float = 0.0
    mirror: bool = False
    origin: tuple = ZERO3
    rotation: tuple = ZERO3


@dataclass
class Group:
    name: str
    origin: tuple = ZERO3
    rotation: tuple = ZERO3
    cubes: list = field(default_factory=list)
    children: list = field(default_factory=list)
    synthetic: bool = False
    uuid: str | None = None


@dataclass
class KF:
    time: float
    pre: tuple
    post: tuple
    interp: str = "linear"
    bezier: dict | None = None


@dataclass
class Channel:
    bone: str
    target: str  # rotation | position | scale
    keyframes: list
    molang: list = field(default_factory=list)  # (time, expression) when skipped


@dataclass
class Animation:
    name: str
    length: float
    loop: str  # loop | once | hold
    channels: list = field(default_factory=list)
    todo: list = field(default_factory=list)


@dataclass
class Model:
    tex_w: int
    tex_h: int
    roots: list
    animations: list = field(default_factory=list)


# --------------------------------------------------------------------------------------------
# Value parsing
# --------------------------------------------------------------------------------------------

class Molang(Exception):
    def __init__(self, expr):
        super().__init__(expr)
        self.expr = expr


def num(value, default=0.0) -> float:
    """A keyframe/geometry number. Strings that are not plain numbers are Molang."""
    if value is None:
        return default
    if isinstance(value, bool):
        raise ConversionError(f"expected a number, got {value!r}")
    if isinstance(value, (int, float)):
        return float(value)
    if isinstance(value, str):
        s = value.strip()
        if s == "":
            return default
        try:
            return float(s)
        except ValueError:
            raise Molang(s) from None
    raise ConversionError(f"expected a number, got {value!r}")


def vec3(value, default=ZERO3) -> tuple:
    if value is None:
        return default
    if isinstance(value, (list, tuple)):
        if len(value) != 3:
            raise ConversionError(f"expected 3 values, got {value!r}")
        return tuple(num(v) for v in value)
    v = num(value)
    return (v, v, v)


def geo_vec3(value, what, default=ZERO3) -> tuple:
    try:
        return vec3(value, default)
    except Molang as m:
        raise ConversionError(f"{what}: Molang expression {m.expr!r} in geometry is not supported") from None


# --------------------------------------------------------------------------------------------
# Blockbench .bbmodel input
# --------------------------------------------------------------------------------------------

def load_bbmodel(path: Path, log: Log) -> Model:
    data = json.loads(path.read_text(encoding="utf-8"))
    meta = data.get("meta", {})
    fmt = meta.get("model_format", "")
    if fmt and fmt not in ("modded_entity", "bedrock", "bedrock_old", "animated_entity_model", "free"):
        log.warn(f"model format {fmt!r} is not an entity format; converting anyway")
    meta_box_uv = meta.get("box_uv", True)
    version = _version(meta.get("format_version") or meta.get("format") or "0")
    if data.get("modded_entity_flip_y") is False:
        log.warn("project setting 'Flip Y Axis' is off; vanilla parts are Y-down, so the model is converted "
                 "as Blockbench shows it (as if the setting were on)")
    res = data.get("resolution", {})
    tex_w, tex_h = int(res.get("width", 64)), int(res.get("height", 64))

    elements = {}
    errors = []
    for el in data.get("elements", []):
        etype = el.get("type", "cube")
        name = el.get("name", "?")
        if etype == "mesh":
            errors.append(f"element {name!r} is a mesh. Vanilla models only have box cubes; "
                          "rebuild it from cubes")
            continue
        if etype in ("locator", "null_object"):
            log.warn(f"{etype} {name!r} ignored (vanilla models have no {etype}s)")
            continue
        if etype != "cube":
            errors.append(f"element {name!r} has unsupported type {etype!r}")
            continue
        if el.get("export") is False:
            continue
        box_uv = el.get("box_uv", meta_box_uv)
        if not box_uv:
            errors.append(f"cube {name!r} uses per-face UV. Vanilla cubes only support box UV: "
                          "switch the cube (or the project) to Box UV in Blockbench and re-map the texture")
            continue
        frm, to = vec3(el.get("from")), vec3(el.get("to"))
        frm, to = tuple(map(min, frm, to)), tuple(map(max, frm, to))
        uv = el.get("uv_offset", [0, 0])
        elements[el.get("uuid")] = Cube(
            name=name, frm=frm, to=to, uv=(num(uv[0]), num(uv[1])),
            inflate=num(el.get("inflate", 0)),
            # files older than 4.5 stored box-UV mirroring as shade: false (bbmodel.js processCompatibility)
            mirror=bool(el.get("mirror_uv", False)) or (version < (4, 5) and el.get("shade") is False),
            origin=vec3(el.get("origin")), rotation=vec3(el.get("rotation")))
    if errors:
        raise ConversionError("; ".join(errors))

    groups_by_uuid = {g.get("uuid"): g for g in data.get("groups", []) if isinstance(g, dict)}
    all_groups: dict = {}

    def make_group(node) -> Group | None:
        info = dict(groups_by_uuid.get(node.get("uuid"), {}))
        info.update({k: v for k, v in node.items() if k != "children"})
        if info.get("export") is False:
            return None
        rot = vec3(info.get("rotation"))
        if version < (3, 2):  # files older than 3.2 stored group Z rotation inverted
            rot = (rot[0], rot[1], -rot[2])
        g = Group(name=info.get("name", "group"), origin=vec3(info.get("origin")),
                  rotation=rot, uuid=info.get("uuid"))
        for child in node.get("children", []):
            add_child(g, child)
        if g.uuid:
            all_groups[g.uuid] = g
        return g

    def add_child(parent: Group, child) -> None:
        if isinstance(child, str):
            if child in elements:
                parent.cubes.append(elements[child])
            elif child in groups_by_uuid:
                sub = make_group(groups_by_uuid[child])
                if sub:
                    parent.children.append(sub)
        elif isinstance(child, dict):
            sub = make_group(child)
            if sub:
                parent.children.append(sub)

    top = Group(name="<top>")
    for node in data.get("outliner", []):
        add_child(top, node)
    roots = list(top.children)
    if top.cubes:
        log.warn(f"{len(top.cubes)} cube(s) are not in any group; they go into a part 'bb_main' "
                 "at the model origin (as Blockbench's own Java export does)")
        roots.append(Group(name="bb_main", cubes=top.cubes))

    model = Model(tex_w, tex_h, roots)
    by_name = {}
    for g in walk(roots):
        by_name.setdefault(g.name, g)
    for anim in data.get("animations", []):
        model.animations.append(parse_bb_animation(anim, all_groups, by_name, log, version >= (5, 0)))
    return model


def _version(v) -> tuple:
    return tuple(int(x) if x.isdigit() else 0 for x in str(v).split("."))


def parse_bb_animation(anim: dict, groups: dict, by_name: dict, log: Log, internal: bool) -> Animation:
    """Keyframe values end up as the arguments of vanilla's posVec/degreeVec/scaleVec, which are the
    Bedrock/GeckoLib keyframe values. bbmodel files from format 5.0 on store values in Blockbench's
    internal space (position X and rotation X/Y inverted relative to Bedrock); older files store
    Bedrock values. See bbmodel.js processCompatibility and modded_entity.ts in Blockbench."""
    name = anim.get("name", "animation")
    loop = anim.get("loop", "once")
    a = Animation(name=name, length=num(anim.get("length", 0)), loop=loop if loop in ("loop", "once", "hold") else "once")
    for key in ("anim_time_update", "blend_weight", "start_delay", "loop_delay"):
        val = anim.get(key)
        if val not in (None, "", 0, "0", "1", 1) or (key in ("start_delay", "loop_delay") and val not in (None, "", 0, "0")):
            log.warn(f"animation {name!r}: {key} = {val!r} is ignored (no vanilla equivalent)")
    for uuid, animator in (anim.get("animators") or {}).items():
        atype = animator.get("type", "bone")
        if uuid == "effects" or atype == "effect":
            if animator.get("keyframes"):
                log.warn(f"animation {name!r}: sound/particle/timeline keyframes ignored; trigger them in Java")
            continue
        if atype != "bone":
            log.warn(f"animation {name!r}: {atype} animator {animator.get('name')!r} ignored")
            continue
        group = groups.get(uuid) or by_name.get(animator.get("name"))
        if group is None:
            raise ConversionError(f"animation {name!r} animates {animator.get('name')!r}, which is not a group in the model")
        by_channel: dict = {}
        for kf in animator.get("keyframes", []):
            by_channel.setdefault(kf.get("channel"), []).append(kf)
        for target in ("rotation", "position", "scale"):
            kfs = by_channel.pop(target, None)
            if not kfs:
                continue
            ch = Channel(bone=group.name, target=target, keyframes=[])
            flip = {"position": (-1, 1, 1), "rotation": (-1, -1, 1)}.get(target, (1, 1, 1)) if internal else (1, 1, 1)
            fl = lambda v: tuple(a * b for a, b in zip(v, flip))  # noqa: E731
            for kf in kfs:
                t = num(kf.get("time", 0))
                dps = kf.get("data_points") or [{}]
                try:
                    pre = fl(tuple(num(dps[0].get(ax), 0.0) for ax in "xyz"))
                    post = fl(tuple(num(dps[-1].get(ax), 0.0) for ax in "xyz"))
                except Molang as m:
                    ch.molang.append((t, m.expr))
                    continue
                bez = None
                if kf.get("interpolation") == "bezier":
                    bez = {k: vec3(kf.get(k), d) for k, d in (
                        ("bezier_left_time", (-0.1,) * 3), ("bezier_left_value", ZERO3),
                        ("bezier_right_time", (0.1,) * 3), ("bezier_right_value", ZERO3))}
                    bez["bezier_left_value"] = fl(bez["bezier_left_value"])
                    bez["bezier_right_value"] = fl(bez["bezier_right_value"])
                ch.keyframes.append(KF(t, pre, post, kf.get("interpolation", "linear"), bez))
            a.channels.append(ch)
        for other in by_channel:
            log.warn(f"animation {name!r}: {other!r} keyframes on {group.name!r} ignored")
    return a


def walk(groups):
    for g in groups:
        yield g
        yield from walk(g.children)


# --------------------------------------------------------------------------------------------
# GeckoLib / Bedrock input. Bedrock geometry mirrors X relative to Blockbench's internal space
# and stores bone rotations with X and Y negated (Blockbench's own Bedrock codec does this).
# Bedrock animation values are the same numbers Blockbench keyframes hold.
# --------------------------------------------------------------------------------------------

def load_geo(path: Path, log: Log) -> Model:
    data = json.loads(path.read_text(encoding="utf-8"))
    geos = data.get("minecraft:geometry")
    if geos is None:
        geos = [dict(v, description={"identifier": k, "texture_width": v.get("texturewidth", 64),
                                     "texture_height": v.get("textureheight", 64)})
                for k, v in data.items() if k.startswith("geometry.")]
    if not geos:
        raise ConversionError(f"{path}: no geometry found")
    if len(geos) > 1:
        log.warn(f"{path}: {len(geos)} geometries; using the first ({geos[0].get('description', {}).get('identifier')})")
    geo = geos[0]
    desc = geo.get("description", {})
    tex_w, tex_h = int(desc.get("texture_width", 64)), int(desc.get("texture_height", 64))

    groups: dict = {}
    order = []
    errors = []
    for bone in geo.get("bones", []):
        name = bone["name"]
        if name in groups:
            raise ConversionError(f"bone {name!r} is defined twice")
        if bone.get("poly_mesh") or bone.get("texture_meshes"):
            errors.append(f"bone {name!r} has a poly_mesh/texture_mesh; vanilla models only have box cubes")
        if bone.get("locators"):
            log.warn(f"bone {name!r}: locators ignored (vanilla models have no locators)")
        piv = geo_vec3(bone.get("pivot"), f"bone {name!r} pivot")
        rot = geo_vec3(bone.get("rotation"), f"bone {name!r} rotation")
        g = Group(name=name, origin=(-piv[0], piv[1], piv[2]), rotation=(-rot[0], -rot[1], rot[2]))
        for i, c in enumerate(bone.get("cubes", [])):
            cname = f"{name} cube {i}"
            uv = c.get("uv", [0, 0])
            if isinstance(uv, dict):
                errors.append(f"{cname} uses per-face UV. Vanilla cubes only support box UV")
                continue
            o = geo_vec3(c.get("origin"), cname)
            s = geo_vec3(c.get("size"), cname)
            frm = (-(o[0] + s[0]), o[1], o[2])
            to = (-o[0], o[1] + s[1], o[2] + s[2])
            crot = geo_vec3(c.get("rotation"), cname)
            cp = geo_vec3(c.get("pivot"), cname)  # Blockbench's import also defaults it to 0, 0, 0
            if "pivot" not in c and any(crot):
                log.warn(f"{cname} is rotated but has no pivot; using 0, 0, 0 like Blockbench's import")
            corigin = (-cp[0], cp[1], cp[2])
            g.cubes.append(Cube(name=cname, frm=frm, to=to, uv=(num(uv[0]), num(uv[1])),
                                inflate=num(c.get("inflate", bone.get("inflate", 0))),
                                mirror=bool(c.get("mirror", bone.get("mirror", False))),
                                origin=corigin, rotation=(-crot[0], -crot[1], crot[2])))
        groups[name] = (g, bone.get("parent"))
        order.append(name)
    if errors:
        raise ConversionError("; ".join(errors))
    roots = []
    for name in order:
        g, parent = groups[name]
        if parent:
            if parent not in groups:
                raise ConversionError(f"bone {name!r} has unknown parent {parent!r}")
            groups[parent][0].children.append(g)
        else:
            roots.append(g)
    return Model(tex_w, tex_h, roots)


def load_bedrock_animations(path: Path, model_bones: set, log: Log) -> list:
    data = json.loads(path.read_text(encoding="utf-8"))
    out = []
    for name, anim in (data.get("animations") or {}).items():
        loop = anim.get("loop", False)
        loop = "loop" if loop is True else "hold" if loop == "hold_on_last_frame" else "once"
        a = Animation(name=name, length=0.0, loop=loop)
        for key in ("anim_time_update", "blend_weight", "start_delay", "loop_delay", "override_previous_animation"):
            if key in anim:
                log.warn(f"animation {name!r}: {key} ignored (no vanilla equivalent)")
        for key in ("sound_effects", "particle_effects", "timeline"):
            if anim.get(key):
                log.warn(f"animation {name!r}: {key} ignored; trigger them in Java")
        last = 0.0
        for bone, chans in (anim.get("bones") or {}).items():
            if bone not in model_bones:
                raise ConversionError(f"animation {name!r} animates {bone!r}, which is not a bone in the model")
            for target in ("rotation", "position", "scale"):
                if target not in chans:
                    continue
                ch = Channel(bone=bone, target=target, keyframes=[])
                raw = chans[target]
                if isinstance(raw, dict) and not any(_is_time(k) for k in raw):
                    raw = {"0": raw}
                elif not isinstance(raw, dict):
                    raw = {"0": raw}
                for tkey, val in raw.items():
                    if not _is_time(tkey):
                        raise ConversionError(f"animation {name!r}: bad keyframe time {tkey!r}")
                    t = float(tkey)
                    last = max(last, t)
                    interp = "linear"
                    try:
                        if isinstance(val, dict):
                            base = val.get("vector")
                            pre = vec3(val.get("pre", base if base is not None else val.get("post")))
                            post = vec3(val.get("post", base if base is not None else val.get("pre")))
                            interp = val.get("lerp_mode", "linear")
                            easing = val.get("easing")
                            if easing and easing != "linear":
                                log.warn(f"animation {name!r}: GeckoLib easing {easing!r} on {bone}.{target} "
                                         f"at {t}s approximated as linear")
                        else:
                            pre = post = vec3(val)
                    except Molang as m:
                        ch.molang.append((t, m.expr))
                        continue
                    if interp not in ("linear", "catmullrom", "step", "bezier"):
                        log.warn(f"animation {name!r}: lerp_mode {interp!r} treated as linear")
                        interp = "linear"
                    ch.keyframes.append(KF(t, pre, post, interp))
                a.channels.append(ch)
        a.length = float(anim.get("animation_length", last))
        out.append(a)
    return out


def _is_time(key) -> bool:
    try:
        float(key)
        return True
    except (TypeError, ValueError):
        return False


# --------------------------------------------------------------------------------------------
# Normalisation shared by both inputs
# --------------------------------------------------------------------------------------------

def normalise(model: Model, log: Log, skip_molang: bool) -> None:
    # Vanilla cubes cannot rotate: a rotated cube becomes a child part pivoting at the cube's
    # origin, one per distinct (origin, rotation), named <group>_r<n>.
    def split(g: Group):
        keep, extra = [], {}
        for c in g.cubes:
            if any(abs(r) > 1e-9 for r in c.rotation):
                key = (c.origin, c.rotation)
                if key not in extra:
                    extra[key] = Group(name=f"{g.name}_r{len(extra) + 1}", origin=c.origin,
                                       rotation=c.rotation, synthetic=True)
                extra[key].cubes.append(c)
            else:
                keep.append(c)
        g.cubes = keep
        for child in g.children:
            split(child)
        g.children.extend(extra.values())
    for r in model.roots:
        split(r)

    seen = {}
    for g in walk(model.roots):
        if g.name in seen:
            raise ConversionError(f"part name {g.name!r} is used twice. Vanilla animations look parts up "
                                  "by name across the whole model, so every group needs a unique name")
        seen[g.name] = g
        if not re.fullmatch(r"[a-z0-9_.-]+", g.name):
            log.warn(f"part name {g.name!r} is not lower_snake_case like vanilla part names")
        for c in g.cubes:
            if any(abs(v - round(v)) > 1e-6 for v in c.uv):
                raise ConversionError(f"cube {c.name!r} has a non-integer UV offset {c.uv}; vanilla texOffs takes ints")
            size = [b - a for a, b in zip(c.frm, c.to)]
            if any(abs(v - round(v)) > 1e-6 for v in size):
                log.warn(f"cube {c.name!r} has a non-integer size {size}; its box UV may not match the Blockbench preview")
    if "root" in seen:
        log.warn("a part is named 'root': KeyframeAnimation's part lookup maps 'root' to the model root, "
                 "so animations targeting 'root' move the whole model, not that part")

    issues = []
    for a in model.animations:
        kept = []
        for ch in a.channels:
            if ch.molang:
                for t, expr in ch.molang:
                    issues.append(f"{a.name}: {ch.bone}.{ch.target} at {t:g}s: {expr}")
                a.todo.append(f"{ch.bone}.{ch.target} uses Molang ({'; '.join(e for _, e in ch.molang)}): "
                              "write it by hand in setupAnim")
                continue
            if ch.keyframes:
                ch.keyframes.sort(key=lambda k: k.time)
                kept.append(ch)
        a.channels = kept
        # Only neighbouring keyframes of one channel interact, so a channel that keeps to one mode is exact.
        mixed = [f"{ch.bone}.{ch.target}" for ch in a.channels
                 if {"catmullrom", "linear"} <= {k.interp for k in ch.keyframes}]
        if mixed:
            log.warn(f"animation {a.name!r} mixes linear and catmullrom keyframes in {', '.join(mixed)}. Vanilla "
                     "interpolates each segment with its end keyframe's mode, Blockbench uses catmullrom if either "
                     "end is; in-game motion can differ slightly from the preview")
        if any(k.interp == "bezier" for ch in a.channels for k in ch.keyframes):
            log.warn(f"animation {a.name!r} uses bezier keyframes; baked into linear keyframes every "
                     f"{BEZIER_SAMPLE_STEP}s (approximation)")
    if issues:
        msg = "Molang expressions in keyframes have no vanilla equivalent:\n  " + "\n  ".join(issues)
        if not skip_molang:
            raise ConversionError(msg + "\nReplace them with plain keyframes, or pass --skip-molang to drop "
                                  "those channels and write that motion by hand in setupAnim")
        log.warn(msg + "\n  (channels dropped; see the TODO comments in the generated file)")


# --------------------------------------------------------------------------------------------
# Coordinate conversion (Blockbench internal -> vanilla model space)
#   vanilla x = -bb x, vanilla y = 24 - bb y, vanilla z = bb z
#   vanilla rotation (rad) = (-rx, -ry, rz) of the Blockbench group rotation (deg)
# Part offsets are relative to the parent pivot; cube corners are relative to their part pivot.
# --------------------------------------------------------------------------------------------

def jabs(p) -> tuple:
    return (-p[0], 24.0 - p[1], p[2])


def jrot(r) -> tuple:
    return (-math.radians(r[0]), -math.radians(r[1]), math.radians(r[2]))


def sub(a, b) -> tuple:
    return tuple(x - y for x, y in zip(a, b))


# --------------------------------------------------------------------------------------------
# Java formatting
# --------------------------------------------------------------------------------------------

def f32(x: float) -> float:
    return struct.unpack("f", struct.pack("f", x))[0]


def jfloat(x: float, digits: int = 6) -> str:
    """Shortest float literal that is the same float32 as x (rounded to `digits` decimals first)."""
    x = round(x, digits)
    if x == 0:
        return "0.0F"
    target = f32(x)
    for p in range(1, 10):
        s = repr(float(f"{target:.{p}g}"))
        if f32(float(s)) == target:
            break
    if s.endswith(".0") and "e" in s:
        s = s[:-2]
    return s + "F"


def jdouble(x: float) -> str:
    x = round(x, 6)
    if x == 0:
        return "0.0"
    s = repr(x)
    return s if ("." in s or "e" in s) else s + ".0"


def const_name(name: str) -> str:
    c = re.sub(r"[^A-Za-z0-9]+", "_", name).strip("_").upper()
    if not c:
        c = "PART"
    if c[0].isdigit():
        c = "_" + c
    return c


def camel(name: str) -> str:
    parts = [p for p in re.split(r"[^A-Za-z0-9]+", name) if p]
    s = (parts[0].lower() + "".join(p[:1].upper() + p[1:] for p in parts[1:])) if parts else "part"
    if s[0].isdigit():
        s = "p" + s
    return s


def jstr(s: str) -> str:
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'


def header(spec: dict) -> str:
    src = spec["source"] + (f" + {spec['animations']}" if spec.get("animations") else "")
    if spec.get("play"):
        src = f"{spec['play']} (checked against {src})"
    return (f"// Generated by {GENERATOR} from {src}. Do not edit:\n"
            f"// change the model in Blockbench and regenerate (see game/README.md).\n"
            f"{MARKER}{json.dumps(spec, sort_keys=True)}\n")


MEETING = 4.0    # texels: boxes nearer than this at rest may come to lie in one plane in a clip


def draw_order(model: Model) -> dict:
    """Part name -> the place of each of its boxes in the drawing order; the lower one wins where two boxes lie in one
    plane (the kit's `DrawOrder`).

    A box that `build` lets grow comes before one that grows less, else the one earlier in the model first: a part's own
    boxes, then those of the parts in it. The places count up only between boxes that are near each other, as every place
    costs depth."""
    boxes = []

    def turned(rotation, p):
        x, y, z = p
        for (a, b), degrees in zip(((1, 2), (2, 0), (0, 1)), rotation):
            q, angle = [x, y, z], math.radians(degrees)
            q[a], q[b] = (q[a] * math.cos(angle) - q[b] * math.sin(angle), q[a] * math.sin(angle) + q[b] * math.cos(angle))
            x, y, z = q
        return x, y, z

    def visit(g: Group, outer: tuple):
        chain = (g, *outer)
        for c in g.cubes:
            corners = []
            for p in itertools.product(*zip(c.frm, c.to)):
                for part in chain:
                    p = tuple(o + v for o, v in zip(part.origin, turned(part.rotation, sub(p, part.origin))))
                corners.append(p)
            axes = [[round(v, 3) for v in axis] for axis in zip(*corners)]
            boxes.append((g.name, c.inflate, [min(axis) for axis in axes], [max(axis) for axis in axes]))
        for child in g.children:
            visit(child, chain)

    for g in model.roots:
        visit(g, ())
    places = {}
    for i in sorted(range(len(boxes)), key=lambda i: -boxes[i][1]):
        _, _, low, high = boxes[i]
        near = [place for j, place in places.items()
                if all(boxes[j][2][k] < high[k] + MEETING and boxes[j][3][k] > low[k] - MEETING for k in range(3))]
        places[i] = max(near, default=-1) + 1
    order = {}
    for i, (name, *_) in enumerate(boxes):
        order.setdefault(name, []).append(places[i])
    return order


def emit_model(model: Model, spec: dict) -> str:
    cls = spec["name"] + "Model"
    consts, cnames = [], {}
    for g in walk(model.roots):
        if g.synthetic:
            continue
        c = const_name(g.name)
        if c in cnames:
            raise ConversionError(f"parts {cnames[c]!r} and {g.name!r} both map to the constant {c}")
        cnames[c] = g.name
        consts.append((c, g.name))
    const_of = {n: c for c, n in consts}

    used_vars = {"mesh", "root"}
    body = []

    def var_for(name):
        v = camel(name)
        if v in JAVA_KEYWORDS or v in used_vars:
            base, i = v + "Part", 2
            v = base
            while v in used_vars:
                v, i = f"{base}{i}", i + 1
        used_vars.add(v)
        return v

    def pose(g: Group, parent_abs) -> str:
        off = sub(jabs(g.origin), parent_abs)
        rot = jrot(g.rotation)
        if all(abs(v) < 1e-9 for v in rot):
            if all(abs(v) < 1e-9 for v in off):
                return "PartPose.ZERO"
            return "PartPose.offset(" + ", ".join(jfloat(v) for v in off) + ")"
        return ("PartPose.offsetAndRotation(" + ", ".join(jfloat(v) for v in off) + ", "
                + ", ".join(jfloat(v, 9) for v in rot) + ")")

    def cubes(g: Group, indent: str) -> str:
        if not g.cubes:
            return "CubeListBuilder.create()"
        piv = jabs(g.origin)
        lines = ["CubeListBuilder.create()"]
        mirror = False
        for c in g.cubes:
            if c.mirror != mirror:
                lines.append(".mirror()" if c.mirror else ".mirror(false)")
                mirror = c.mirror
            mn = sub((-c.to[0], 24.0 - c.to[1], c.frm[2]), piv)
            size = sub(c.to, c.frm)
            args = [jfloat(v) for v in mn] + [jfloat(v) for v in size]
            if abs(c.inflate) > 1e-9:
                args.append(f"new CubeDeformation({jfloat(c.inflate)})")
            lines.append(f".texOffs({int(round(c.uv[0]))}, {int(round(c.uv[1]))}).addBox({', '.join(args)})")
        if mirror:
            lines.append(".mirror(false)")
        return ("\n" + indent + "        ").join(lines)

    def emit(g: Group, parent_var: str, parent_abs, indent: str):
        name_expr = const_of.get(g.name, jstr(g.name))
        call = (f"{parent_var}.addOrReplaceChild(\n{indent}    {name_expr},\n{indent}    {cubes(g, indent)},\n"
                f"{indent}    {pose(g, parent_abs)}\n{indent});")
        if g.children:
            v = var_for(g.name)
            body.append(f"{indent}PartDefinition {v} = {call}")
            for child in g.children:
                emit(child, v, jabs(g.origin), indent)
        else:
            body.append(f"{indent}{call}")

    ind = "        "
    for g in model.roots:
        emit(g, "root", (0.0, 0.0, 0.0), ind)

    out = [header(spec), f"package {spec['package']};\n",
           "import java.util.Map;",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeDeformation;" if any(
               abs(c.inflate) > 1e-9 for g in walk(model.roots) for c in g.cubes) else None,
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;",
           "",
           f"public final class {cls} {{"]
    out = [x for x in out if x is not None]
    for c, n in consts:
        out.append(f"    public static final String {c} = {jstr(n)};")
    out += [f"    public static final int TEXTURE_WIDTH = {model.tex_w};",
            f"    public static final int TEXTURE_HEIGHT = {model.tex_h};",
            "    /** The place of each box of a part in the drawing order. */",
            "    public static final Map<String, int[]> DRAW_ORDER = Map.ofEntries(",
            ",\n".join(f"        Map.entry({const_of.get(name, jstr(name))}, new int[] {{{', '.join(map(str, places))}}})"
                       for name, places in draw_order(model).items()) + ");",
            "",
            f"    private {cls}() {{",
            "    }",
            "",
            "    public static LayerDefinition createBodyLayer() {",
            "        MeshDefinition mesh = new MeshDefinition();",
            "        PartDefinition root = mesh.getRoot();"]
    out += body
    out += ["        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);", "    }", "}", ""]
    return "\n".join(out)


INTERP = {"linear": "LINEAR", "catmullrom": "CATMULLROM"}
TARGET = {"rotation": ("ROTATION", "degreeVec"), "position": ("POSITION", "posVec"), "scale": ("SCALE", "scaleVec")}


def bake_channel(ch: Channel) -> list:
    """Blockbench keyframes -> vanilla keyframes (time, pre, post, interpolation).

    Vanilla interpolates the segment prev -> next with next's interpolation, from prev.postTarget
    to next.preTarget (LINEAR) or through the postTargets (CATMULLROM). Keyframe interpolations
    map 1:1 (like Blockbench's and Mojang's exporters); step and bezier are rewritten.
    """
    kfs = ch.keyframes
    out = []
    for i, k in enumerate(kfs):
        interp = INTERP.get(k.interp, "LINEAR")
        pre = k.pre
        if i > 0:
            a = kfs[i - 1]
            if a.interp == "step":
                # Hold a's value until k: exact, through k's preTarget.
                pre, interp = a.post, "LINEAR"
            elif (a.interp == "bezier" or k.interp == "bezier") and "catmullrom" not in (a.interp, k.interp):
                for t, v in bezier_samples(a, k):
                    out.append((t, v, v, "LINEAR"))
                interp = "LINEAR"
        out.append((k.time, pre, k.post, interp))
    return out


DEFAULT_BEZIER = {"bezier_left_time": (-0.1,) * 3, "bezier_left_value": ZERO3,
                  "bezier_right_time": (0.1,) * 3, "bezier_right_value": ZERO3}


def bezier_samples(a: KF, b: KF) -> list:
    span = b.time - a.time
    if span <= 0:
        return []
    n = max(2, math.ceil(span / BEZIER_SAMPLE_STEP - 1e-9))
    samples = []
    for j in range(1, n):
        t = a.time + span * j / n
        v = []
        for ax in range(3):
            p0, p3 = a.post[ax], b.pre[ax]
            # Like Blockbench's Keyframe.getBezierLerp: a non-bezier end uses the default handle
            # (0.1 s, value offset 0); handle times are clamped into the segment.
            ab, bb = a.bezier or DEFAULT_BEZIER, b.bezier or DEFAULT_BEZIER
            t1 = a.time + min(max(ab["bezier_right_time"][ax], 0.0), span)
            v1 = p0 + ab["bezier_right_value"][ax]
            t2 = b.time + max(min(bb["bezier_left_time"][ax], 0.0), -span)
            v2 = p3 + bb["bezier_left_value"][ax]
            lo, hi = 0.0, 1.0
            for _ in range(50):
                s = (lo + hi) / 2
                x = _cubic(a.time, t1, t2, b.time, s)
                if x < t:
                    lo = s
                else:
                    hi = s
            v.append(_cubic(p0, v1, v2, p3, (lo + hi) / 2))
        samples.append((round(t, 4), tuple(v)))
    return samples


def _cubic(p0, p1, p2, p3, s):
    u = 1 - s
    return u * u * u * p0 + 3 * u * u * s * p1 + 3 * u * s * s * p2 + s * s * s * p3


def anim_const(name: str) -> str:
    return const_name(name.split(".")[-1] if "." in name else name)


def emit_animations(model: Model, spec: dict) -> str:
    cls = spec["name"] + "Animations"
    mcls = spec["name"] + "Model"
    names = {}
    channels = []
    out = [header(spec), f"package {spec['package']};\n",
           "import net.minecraft.client.animation.AnimationChannel;",
           "import net.minecraft.client.animation.AnimationDefinition;",
           "import net.minecraft.client.animation.Keyframe;",
           "import net.minecraft.client.animation.KeyframeAnimations;",
           "import java.util.Map;",
           "",
           f"public final class {cls} {{"]
    for a in model.animations:
        c = anim_const(a.name)
        if c in names or c == "BY_NAME":
            raise ConversionError(f"animations {names.get(c, 'BY_NAME')!r} and {a.name!r} both map to the constant {c}")
        names[c] = a.name
        out.append(f"    /** {a.name!r} ({a.loop}). */".replace("'", '"'))
        for todo in a.todo:
            out.append(f"    // TODO(bb2java): {todo}")
        out.append(f"    public static final AnimationDefinition {c} = AnimationDefinition.Builder.withLength({jfloat(a.length)})")
        if a.loop == "loop":
            out.append("        .looping()")
        prefix = camel(c)
        for i, ch in enumerate(a.channels):
            out.append(f"        .addAnimation({mcls}.{const_name(ch.bone)}, {prefix}{i}())")
            channels.append(emit_channel(f"{prefix}{i}", ch))
        out.append("        .build();")
        out.append("")
    entries = ",\n".join(f"        Map.entry({jstr(clip_name(n))}, {c})" for c, n in names.items())
    out += ["    /** Every animation by its short name (the last {@code .}-segment), as play data names clips. */",
            f"    public static final Map<String, AnimationDefinition> BY_NAME = Map.ofEntries(\n{entries});",
            "",
            f"    private {cls}() {{", "    }"]
    for channel in channels:
        out += ["", channel]
    out += ["}", ""]
    return "\n".join(out)


def camel(constant: str) -> str:
    """WALK_FAST -> walkFast."""
    head, *rest = constant.lower().split("_")
    return head + "".join(w.capitalize() for w in rest)


def emit_channel(method: str, ch) -> str:
    """One channel as its own method: a long animation's keyframes inline would exceed a class initialiser's 64 KB."""
    tgt, fn = TARGET[ch.target]
    vec = (lambda v: f"KeyframeAnimations.scaleVec({', '.join(jdouble(x) for x in v)})") if ch.target == "scale" \
        else (lambda v: f"KeyframeAnimations.{fn}({', '.join(jfloat(x) for x in v)})")
    out = [f"    private static AnimationChannel {method}() {{",
           f"        return new AnimationChannel(AnimationChannel.Targets.{tgt},"]
    frames = bake_channel(ch)
    for i, (t, pre, post, interp) in enumerate(frames):
        sep = "," if i < len(frames) - 1 else ");"
        vals = vec(post) if pre == post else f"{vec(pre)}, {vec(post)}"
        out.append(f"            new Keyframe({jfloat(t, 4)}, {vals}, AnimationChannel.Interpolations.{interp}){sep}")
    out.append("    }")
    return "\n".join(out)


def clip_name(animation: str) -> str:
    """Short name of an animation: its last .-segment (animation.frog.walk -> walk)."""
    return animation.split(".")[-1]


# --------------------------------------------------------------------------------------------
# Play data (<name>.play.json, format 3): how a layered player plays each clip. Written by the
# asset tool next to the model; emitted as plain Java so server and client code can both read it.
# --------------------------------------------------------------------------------------------

PLAY_FORMAT = 3
PLAY_KINDS = ("gait", "action", "gesture", "ambient", "trim")
PLAY_KEYS = {"of", "play", "length", "loops", "parts", "claims", "anchor", "stride", "loop", "with", "marks",
             "travel", "every", "hurry", "height", "from", "to", "hit"}
PLAY_REQUIRED = {"gait": set(), "action": {"with"}, "gesture": {"claims", "anchor"}, "ambient": {"anchor"},
                 "trim": set()}
PLAY_ONLY = {"stride": "gait", "loop": "action", "with": "action", "travel": "action", "every": "gesture",
             "hurry": "action", "height": "action", "from": "action", "to": "action", "hit": "action"}
SIZE_KEYS = ("length", "height", "width")  # blocks, standing, from the card
HIT_KEYS = ("along", "bottom", "top", "width", "length")  # blocks, a hit part's, from the card's [hit]
HIT_PARTS = 2
LENGTH_TOLERANCE = 1e-4  # seconds; keyframe times are written with four decimals
# How close to rest the pose at the end of an action's hurry stretch must be: the action's weight fades out over
# its last moments, so what is left there must be small (degrees, model units (texels), scale factor).
HURRY_REST_TOLERANCE = {"rotation": 5.0, "position": 0.5, "scale": 0.05}


def play_path(source: Path) -> Path:
    """The play data next to a model source: critter.bbmodel or critter.geo.json -> critter.play.json."""
    return source.with_name(default_stem(source) + ".play.json")


def load_play(path: Path, model: Model) -> dict:
    """Reads a play file and checks it against the model: every clip is one of its animations, with the
    same length and looping, and every part it names is a part of the model."""
    data = json.loads(path.read_text(encoding="utf-8"))
    where = path.name
    if data.get("format") != PLAY_FORMAT:
        raise ConversionError(f"{where}: format must be {PLAY_FORMAT}, is {data.get('format')!r}")
    if not isinstance(data.get("id"), str) or not isinstance(data.get("clips"), dict) or not data["clips"]:
        raise ConversionError(f"{where}: needs a string 'id' and a non-empty object 'clips'")
    size = data.get("size")
    if not (isinstance(size, dict) and set(size) == set(SIZE_KEYS) and all(
            isinstance(size[k], (int, float)) and not isinstance(size[k], bool) and size[k] > 0 for k in SIZE_KEYS)):
        raise ConversionError(f"{where}: size must be {{length, height, width}} in blocks, all above 0, is {size!r}")
    _check_hit(where, data.get("hit", {}))
    parts = {g.name for g in walk(model.roots)}
    animations = {clip_name(a.name): a for a in model.animations}
    gaits = {n for n, c in data["clips"].items() if isinstance(c, dict) and c.get("play") == "gait"}
    plan = path.with_name("behaviour.toml")
    if plan.is_file():
        import tomllib
        data["moves"] = tomllib.loads(plan.read_text())["profile"]["moves"]
    for name, clip in data["clips"].items():
        _check_play_clip(f"{where}: clip {name!r}", name, clip, parts, animations, gaits)
        if "hit" in clip:  # the place of a part of hit while the action holds
            _check_hit(f"{where}: clip {name!r}", clip["hit"])
            if not set(clip["hit"]) <= set(data.get("hit", {})) or "loop" not in clip:
                raise ConversionError(f"{where}: clip {name!r}: hit must name parts of the play file's hit, "
                                      f"and the clip needs a loop, is {clip['hit']!r}")
    return data


def _check_hit(where: str, hit) -> None:
    """The hit parts of a play file: at most two, each a box placed along the body (the asset tool checks them
    against the mob's size)."""
    if not isinstance(hit, dict) or len(hit) > HIT_PARTS:
        raise ConversionError(f"{where}: hit must be an object of at most {HIT_PARTS} parts, is {hit!r}")
    for name, part in hit.items():
        if not (isinstance(part, dict) and set(part) == set(HIT_KEYS) and all(
                isinstance(v, (int, float)) and not isinstance(v, bool) for v in part.values())
                and 0 <= part["bottom"] < part["top"] and part["width"] > 0 and part["length"] > 0):
            raise ConversionError(f"{where}: hit part {name!r} must be {{{', '.join(HIT_KEYS)}}} in blocks, "
                                  f"0 <= bottom < top, width and length above 0, is {part!r}")


def _check_play_clip(where: str, name: str, clip, parts: set, animations: dict, gaits: set) -> None:
    def fail(msg):
        raise ConversionError(f"{where}: {msg}")

    def number(key, value, lo=0.0, hi=math.inf):
        if isinstance(value, bool) or not isinstance(value, (int, float)) or not lo <= value <= hi:
            fail(f"{key} must be a number in {lo:g}..{hi:g}, is {value!r}")
        return float(value)

    def names(key, known, what):
        value = clip.get(key, [])
        if not isinstance(value, list) or not all(isinstance(v, str) for v in value):
            fail(f"{key} must be a list of names")
        unknown = [v for v in value if v not in known]
        if unknown:
            fail(f"{key} names {', '.join(map(repr, unknown))}, which {'is' if len(unknown) == 1 else 'are'} "
                 f"not {what}")

    if not isinstance(clip, dict):
        fail("must be an object")
    play = clip.get("play")
    if play not in PLAY_KINDS:
        fail(f"play must be one of {', '.join(PLAY_KINDS)}, is {play!r}")
    unknown = set(clip) - PLAY_KEYS
    if unknown:
        fail(f"unknown key(s) {', '.join(sorted(unknown))}")
    missing = ({"length", "loops", "parts"} | PLAY_REQUIRED[play]) - set(clip)
    if play == "gait" and name in ("walk", "trot", "run") and "stride" not in clip:
        missing.add("stride")
    for key in ("from", "to"):
        if key in clip and clip[key] not in gaits:
            fail(f"{key} must name a gait")
    if missing:
        fail(f"a {play} needs {', '.join(sorted(missing))}")
    for key, only in PLAY_ONLY.items():
        if key in clip and play != only:
            fail(f"{key} is for a {only}, not a {play}")
    length = number("length", clip["length"])
    if length <= 0:
        fail("length must be positive")
    if not isinstance(clip["loops"], bool):
        fail("loops must be true or false")
    names("parts", parts, "parts of the model")
    names("claims", parts, "parts of the model")
    names("with", gaits, "gaits of this play file")
    if "anchor" in clip and clip["anchor"] not in clip["parts"]:
        fail(f"anchor {clip['anchor']!r} is not one of its parts")
    if "stride" in clip and number("stride", clip["stride"]) <= 0:
        fail("stride must be positive")
    if "loop" in clip:
        loop = clip["loop"]
        if not (isinstance(loop, list) and len(loop) == 2) or not number("loop", loop[0], 0, length) < number(
                "loop", loop[1], 0, length):
            fail(f"loop must be [start, end] with 0 <= start < end <= length, is {loop!r}")
    if "every" in clip:
        every = clip["every"]
        if not (isinstance(every, list) and len(every) == 2) or number("every", every[0]) > number("every", every[1]):
            fail(f"every must be [min, max] seconds with min <= max, is {every!r}")
    marks = clip.get("marks", {})
    if not isinstance(marks, dict):
        fail("marks must be an object of name: seconds")
    for mark, t in marks.items():
        number(f"marks.{mark}", t, 0, length)
    if "travel" in clip:
        travel = clip["travel"]
        if not isinstance(travel, dict) or set(travel) != {"forward", "from", "to"}:
            fail("travel must be {forward, from, to}")
        number("travel.forward", travel["forward"], -math.inf)
        if number("travel.from", travel["from"], 0, length) >= number("travel.to", travel["to"], 0, length):
            fail("travel.from must be before travel.to")
        if not clip.get("with"):
            fail("travel needs a gait in with: the legs under the travel are that gait's")
    if "hurry" in clip:
        hurry = clip["hurry"]
        if not isinstance(hurry, dict) or set(hurry) != {"from", "to", "least"}:
            fail("hurry must be {from, to, least}")
        loop_end = clip["loop"][1] if "loop" in clip else 0.0
        if not loop_end <= number("hurry.from", hurry["from"], 0, length) < number("hurry.to", hurry["to"], 0,
                                                                                   length):
            fail(f"hurry must have loop end ({loop_end:g}) <= from < to <= length")
        if number("hurry.least", hurry["least"]) <= 0:
            fail("hurry.least must be positive")
    if "height" in clip and number("height", clip["height"]) <= 0:
        fail("height must be positive")
    if "of" in clip and not isinstance(clip["of"], str):
        fail("of must be a name")

    animation = animations.get(name)
    if animation is None:
        fail("the model has no animation of that name")
    if abs(animation.length - length) > LENGTH_TOLERANCE:
        fail(f"length is {length:g} s but the model's animation is {animation.length:g} s")
    if clip["loops"] != (animation.loop == "loop"):
        fail(f"loops is {str(clip['loops']).lower()} but the model's animation is {animation.loop!r}")
    keyed = {ch.bone for ch in animation.channels}
    if keyed != set(clip["parts"]):
        fail(f"parts {sorted(clip['parts'])} differ from the parts its animation keys {sorted(keyed)}")
    if "hurry" in clip:
        to = float(clip["hurry"]["to"])
        for ch in animation.channels:
            rest = 1.0 if ch.target == "scale" else 0.0
            off = max(abs(v - rest) for v in channel_value(ch, to))
            if off > HURRY_REST_TOLERANCE[ch.target]:
                fail(f"hurry.to {to:g} s: {ch.bone} {ch.target} is {off:g} from rest (at most "
                     f"{HURRY_REST_TOLERANCE[ch.target]:g})")


def channel_value(ch: Channel, t: float) -> tuple:
    """A channel's value at time t, linear between its baked keyframes (exact at keyframes, an estimate between
    smooth ones)."""
    baked = bake_channel(ch)
    if t <= baked[0][0]:
        return baked[0][1]
    for (t0, _, post, _), (t1, pre, _, _) in zip(baked, baked[1:]):
        if t <= t1:
            s = 0.0 if t1 <= t0 else (t - t0) / (t1 - t0)
            return tuple(a + (b - a) * s for a, b in zip(post, pre))
    return baked[-1][2]


def emit_play(play: dict, spec: dict) -> str:
    cls = spec["name"] + "Play"
    consts = {}
    out = [header(spec), f"package {spec['package']};\n",
           "import brutalvanilla.anim.AnimRig;",
           "import brutalvanilla.anim.PlayData;",
           "import brutalvanilla.anim.PlayData.Clip;",
           "import java.util.List;",
           "import java.util.Map;",
           "",
           f"/** Play data of {jstr(play['id'])} (format {PLAY_FORMAT}): how a layered player plays each clip. */",
           f"public final class {cls} {{",
           f"    public static final String ID = {jstr(play['id'])};",
           "    /** The play data format these classes were written from. */",
           f"    public static final int FORMAT = {PLAY_FORMAT};",
           "    /** The mob's size standing, from its card (blocks). */",
           "    public static final PlayData.Size SIZE = new PlayData.Size("
           + ", ".join(_jnum(play["size"][k]) for k in SIZE_KEYS) + ");",
           "    /** The hit parts the card shapes ([hit]); empty where the game derives them from the size. */",
           "    public static final List<PlayData.HitPart> HIT = " + _jhit(play.get("hit", {})) + ";"]
    for name, clip in play["clips"].items():
        c = const_name(name)
        if c in consts or c in ("ID", "FORMAT", "SIZE", "HIT", "CLIPS", "RIG"):
            raise ConversionError(f"clips {consts.get(c, c)!r} and {name!r} both map to the constant {c}")
        consts[c] = name
        loop = clip.get("loop", [math.nan, math.nan])
        every = clip.get("every", [math.nan, math.nan])
        travel = clip.get("travel")
        hurry = clip.get("hurry")
        lines = [  # one line per group of record components
            [jstr(name), jstr(clip["play"]), jfloat(clip["length"], 4), str(clip["loops"]).lower()],
            [_jlist(clip["parts"])],
            [_jlist(clip.get("claims", []))],
            [jstr(clip["anchor"]) if "anchor" in clip else "null", _jnum(clip.get("stride", math.nan)),
             _jnum(loop[0]), _jnum(loop[1])],
            [_jlist(clip.get("with", [])), _jmap(clip.get("marks", {}))],
            [f"new PlayData.Travel({_jnum(travel['forward'])}, {_jnum(travel['from'])}, {_jnum(travel['to'])})"
             if travel else "null", _jnum(every[0]), _jnum(every[1]), jstr(clip["of"]) if "of" in clip else "null"],
            [f"new PlayData.Hurry({_jnum(hurry['from'])}, {_jnum(hurry['to'])}, {_jnum(hurry['least'])})"
             if hurry else "null", _jnum(clip.get("height", math.nan))],
            [_jhit(clip.get("hit", {}))]]
        out.append(f"    /** {jstr(name)} ({clip['play']}). */")
        out.append(f"    public static final Clip {c} = new Clip("
                   + ",\n            ".join(", ".join(line) for line in lines) + ");")
    modes = play.get("moves", {})
    rigs = []
    default = "PlayData.rig(CLIPS)"
    if modes:
        for mode, names in modes.items():
            items = ", ".join(f"{jstr(k)}, {_jnum(v)}" for k, v in names.items())
            rigs.append(f"    public static final AnimRig {mode.upper()}_RIG = PlayData.rig(CLIPS).forGaits(Map.of({items}));")
        default = ("ground" if "ground" in modes else next(iter(modes))).upper() + "_RIG"
    out += ["    /** Every clip, in the play file's order. */",
            f"    public static final List<Clip> CLIPS = List.of({', '.join(consts)});",
            "    /** The animation player's rig of these clips. */",
            *rigs, f"    public static final AnimRig RIG = {default};",
            "",
            f"    private {cls}() {{",
            "    }",
            "}", ""]
    return "\n".join(out)


def _jhit(hit: dict) -> str:
    return "List.of(" + ", ".join(f"new PlayData.HitPart({jstr(name)}, " + ", ".join(_jnum(part[k]) for k in HIT_KEYS)
                                  + ")" for name, part in hit.items()) + ")"


def _jnum(x: float) -> str:
    return "Float.NaN" if math.isnan(x) else jfloat(x, 4)


def _jlist(items: list) -> str:
    return f"List.of({', '.join(jstr(i) for i in items)})"


def _jmap(marks: dict) -> str:
    return f"Map.ofEntries({', '.join(f'Map.entry({jstr(k)}, {_jnum(v)})' for k, v in marks.items())})"


# --------------------------------------------------------------------------------------------
# Driver
# --------------------------------------------------------------------------------------------

def find_root(start: Path) -> Path:
    for p in [start, *start.parents]:
        if (p / ".git").exists():
            return p
    return start


def load(source: Path, animations: Path | None, log: Log, skip_molang: bool) -> Model:
    if source.name.endswith(".bbmodel"):
        model = load_bbmodel(source, log)
    elif source.name.endswith(".json"):
        model = load_geo(source, log)
    else:
        raise ConversionError(f"{source}: expected a .bbmodel or a .geo.json file")
    if animations:
        bones = {g.name for g in walk(model.roots)}
        model.animations += load_bedrock_animations(animations, bones, log)
    normalise(model, log, skip_molang)
    return model


def generate(spec: dict, root: Path, log: Log) -> dict:
    """Return {file name: content} for one spec: the model and animation classes, or with a "play" path the
    play data class (checked against the model)."""
    source = root / spec["source"]
    anims = root / spec["animations"] if spec.get("animations") else None
    model = load(source, anims, log, spec.get("skip_molang", False))
    if spec.get("play"):
        return {spec["name"] + "Play.java": emit_play(load_play(root / spec["play"], model), spec)}
    files = {spec["name"] + "Model.java": emit_model(model, spec)}
    if model.animations:
        files[spec["name"] + "Animations.java"] = emit_animations(model, spec)
    return files


def default_stem(source: Path) -> str:
    stem = source.name
    for suf in (".bbmodel", ".geo.json", ".json"):
        if stem.endswith(suf):
            return stem[: -len(suf)]
    return stem


def default_name(source: Path) -> str:
    return "".join(p[:1].upper() + p[1:] for p in re.split(r"[^A-Za-z0-9]+", default_stem(source)) if p) or "Entity"


def rel(path: Path, root: Path) -> str:
    try:
        return path.resolve().relative_to(root.resolve()).as_posix()
    except ValueError:
        raise ConversionError(f"{path} is not inside the root {root}; pass --root") from None


def cmd_generate(args) -> int:
    source = Path(args.source)
    root = Path(args.root) if args.root else find_root(source.resolve().parent)
    if not re.fullmatch(r"[a-zA-Z_][\w]*(\.[a-zA-Z_][\w]*)*", args.package or ""):
        raise ConversionError(f"invalid --package {args.package!r}")
    name = args.name or default_name(source)
    if not re.fullmatch(r"[A-Z][A-Za-z0-9_]*", name):
        raise ConversionError(f"invalid --name {name!r} (must be a Java class name prefix)")
    spec = {"source": rel(source, root), "animations": rel(Path(args.animations), root) if args.animations else None,
            "package": args.package, "name": name}
    if args.skip_molang:
        spec["skip_molang"] = True
    outputs = [(Path(args.out), generate(spec, root, Log()))]
    play = play_path(source)
    if play.is_file():
        play_package = args.play_package or args.package
        if not re.fullmatch(r"[a-zA-Z_][\w]*(\.[a-zA-Z_][\w]*)*", play_package):
            raise ConversionError(f"invalid --play-package {play_package!r}")
        play_spec = dict(spec, play=rel(play, root), package=play_package)
        outputs.append((Path(args.play_out or args.out), generate(play_spec, root, Log(quiet=True))))
    for out, files in outputs:  # everything generated before anything is written
        out.mkdir(parents=True, exist_ok=True)
        for fname, content in files.items():
            p = out / fname
            if not p.exists() or p.read_text(encoding="utf-8") != content:
                p.write_text(content, encoding="utf-8")
                print(f"wrote {p}")
            else:
                print(f"unchanged {p}")
    return 0


def read_spec(path: Path) -> dict | None:
    try:
        with path.open(encoding="utf-8") as f:
            for _ in range(5):
                line = f.readline()
                if line.startswith(MARKER):
                    return json.loads(line[len(MARKER):])
    except (OSError, UnicodeDecodeError, json.JSONDecodeError):
        return None
    return None


def cmd_check(target: Path) -> int:
    problems, checked = [], 0
    jobs: dict = {}
    for p in sorted(target.rglob("*.java")):
        spec = read_spec(p)
        if spec is None:
            continue
        key = (json.dumps(spec, sort_keys=True), str(p.parent))
        jobs.setdefault(key, (spec, p.parent, []))[2].append(p)
    plays = {spec["play"] for spec, _, _ in jobs.values() if spec.get("play")}
    for spec, folder, existing in jobs.values():
        root = next((a for a in [folder, *folder.parents] if (a / spec["source"]).exists()), None)
        if root is None:
            problems.append(f"{existing[0]}: source {spec['source']} not found")
            continue
        play = play_path(root / spec["source"])
        if not spec.get("play") and play.is_file() and rel(play, root) not in plays:
            problems.append(f"{existing[0]}: the play data {rel(play, root)} has no generated "
                            f"{spec['name']}Play.java (regenerate from {spec['source']})")
        try:
            files = generate(spec, root, Log(quiet=True))
        except (ConversionError, OSError, json.JSONDecodeError) as e:
            problems.append(f"{existing[0]}: cannot regenerate from {spec['source']}: {e}")
            continue
        for fname, content in files.items():
            p = folder / fname
            checked += 1
            if not p.exists():
                problems.append(f"{p}: missing (regenerate from {spec['source']})")
            elif p.read_text(encoding="utf-8") != content:
                problems.append(f"{p}: stale (regenerate from {spec['source']})")
        for p in existing:
            if p.name not in files:
                problems.append(f"{p}: no longer generated from {spec['source']}; delete it")
    for msg in problems:
        print(msg)
    print(f"bb2java --check: {checked} generated file(s), {len(problems)} problem(s)")
    return 1 if problems else 0


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("source", nargs="?", help=".bbmodel or .geo.json file")
    ap.add_argument("--package", help="Java package of the generated classes")
    ap.add_argument("--out", help="directory the .java files are written to")
    ap.add_argument("--animations", help="Bedrock/GeckoLib .animation.json")
    ap.add_argument("--name", help="class name prefix (default: from the file name)")
    ap.add_argument("--root", help="paths in the header are relative to this (default: the git root)")
    ap.add_argument("--skip-molang", action="store_true",
                    help="drop channels with Molang keyframes (with a warning) instead of failing")
    ap.add_argument("--play-package", help="Java package of the play data class (default: --package)")
    ap.add_argument("--play-out", help="directory the play data class is written to (default: --out)")
    ap.add_argument("--check", metavar="DIR", help="exit 1 if any generated file below DIR is stale")
    args = ap.parse_args(argv)
    try:
        if args.check:
            return cmd_check(Path(args.check))
        if not (args.source and args.package and args.out):
            ap.error("source, --package and --out are required (or use --check DIR)")
        return cmd_generate(args)
    except ConversionError as e:
        print(f"error: {e}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
