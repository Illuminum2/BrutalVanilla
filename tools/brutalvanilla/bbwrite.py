"""Write Blockbench .bbmodel JSON: a Modded Entity project with box UV, format 5.0.

The field set and order are those Blockbench 5 saves (copied from a file it
wrote, mobs/bear/bear.bbmodel), so the file opens as a normal project.
Everything is derived from the arguments: uuids come from names, so the same
model gives the same bytes on every OS. The builder (build.py) calls this;
a script does not.
"""
import base64
import json
import uuid

# Any fixed namespace works; it only has to stay the same so uuids stay the same.
NAMESPACE = uuid.UUID("5d0c7a1e-3b8f-4f61-9a43-2f1e0b6c8d27")


def stable_uuid(*names) -> str:
    return str(uuid.uuid5(NAMESPACE, "/".join(str(n) for n in names)))


def number(value):
    """Whole numbers as int (Blockbench writes 0, not 0.0), others as the shortest float."""
    value = float(value)
    return int(value) if value.is_integer() else value


def _text(value) -> str:
    """A keyframe value as Blockbench stores it: a string such as "-4" or "12.728"."""
    return str(number(value))


def box_faces(uv, size, texture) -> dict:
    """The six faces' UV rectangles as Blockbench stores them for a box-UV cube at offset uv."""
    u, v = uv
    w, h, d = size
    rects = {
        "north": [u + d, v + d, u + d + w, v + d + h],
        "east": [u, v + d, u + d, v + d + h],
        "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
        "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
        "up": [u + d + w, v + d, u + d, v],
        "down": [u + d + 2 * w, v, u + d + w, v + d],
    }
    return {face: {"uv": [number(x) for x in rect], "texture": texture} for face, rect in rects.items()}


def element(model: str, name: str, from_, to, uv, texture, colour: int) -> dict:
    size = [t - f for f, t in zip(from_, to)]
    return {
        "name": name, "box_uv": True, "render_order": "default", "locked": False, "export": True,
        "scope": 0, "allow_mirror_modeling": True,
        "from": [number(x) for x in from_], "to": [number(x) for x in to],
        "autouv": 0, "color": colour, "origin": [number(x) for x in from_],
        "uv_offset": [number(x) for x in uv], "faces": box_faces(uv, size, texture),
        "type": "cube", "uuid": stable_uuid(model, "cube", name),
    }


def group(model: str, name: str, origin, rotation) -> dict:
    return {
        "name": name, "uuid": stable_uuid(model, "group", name), "export": True, "locked": False,
        "scope": 0, "selected": False, "visibility": True,
        "_static": {"properties": {}, "temp_data": {}},
        "origin": [number(x) for x in origin], "rotation": [number(x) for x in rotation],
        "color": 0, "children": [], "reset": False, "shade": True, "mirror_uv": False, "autouv": 0,
        "isOpen": True, "primary_selected": False,
    }


def outliner_node(group_uuid: str, children: list) -> dict:
    """children: element uuids (str) and nested outliner nodes."""
    return {"uuid": group_uuid, "isOpen": True, "children": children}


def texture(model: str, index: int, name: str, png: bytes, width: int, height: int) -> dict:
    return {
        "name": name, "path": "", "folder": "", "namespace": "", "id": str(index), "group": "",
        "scope": 0, "width": width, "height": height, "uv_width": width, "uv_height": height,
        "particle": False, "use_as_default": False, "layers_enabled": False, "sync_to_project": "",
        "file_format": "png", "render_mode": "default", "render_sides": "auto", "wrap_mode": "limited",
        "pbr_channel": "color", "fps": 7, "force_translucent": False, "frame_time": 1,
        "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True,
        "internal": True, "saved": False, "uuid": stable_uuid(model, "texture", name),
        "source": "data:image/png;base64," + base64.b64encode(png).decode("ascii"),
    }


def keyframe(model: str, animation: str, part: str, channel: str, time, value, interpolation: str) -> dict:
    out = {
        "channel": channel,
        "data_points": [dict(zip("xyz", (_text(v) for v in value)))],
        "uuid": stable_uuid(model, "keyframe", animation, part, channel, number(time)),
        "time": number(time), "color": -1,
    }
    if channel == "scale":
        out["uniform"] = len(set(float(v) for v in value)) == 1
    out["interpolation"] = interpolation
    return out


def animation(model: str, name: str, loop: str, length, animators: dict) -> dict:
    """animators: part name -> (group uuid, list of keyframe dicts)."""
    return {
        "uuid": stable_uuid(model, "animation", name), "name": name, "loop": loop, "override": False,
        "length": number(length), "snapping": 24, "selected": False, "group_name": "", "scope": 0,
        "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
        "animators": {
            group_uuid: {"name": part, "type": "bone", "rotation_global": False,
                         "quaternion_interpolation": False, "keyframes": keys}
            for part, (group_uuid, keys) in animators.items()
        },
    }


def document(model: str, resolution, elements: list, groups: list, outliner: list, textures: list,
             animations: list) -> dict:
    return {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": model, "model_identifier": model, "modded_entity_entity_class": "",
        "modded_entity_version": "1.17", "modded_entity_flip_y": True, "visible_box": [1, 1, 0],
        "variable_placeholders": "", "multi_file_ruleset": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": resolution[0], "height": resolution[1]},
        "elements": elements, "groups": groups, "outliner": outliner, "textures": textures,
        "animations": animations,
    }


def dumps(data: dict) -> bytes:
    """Compact UTF-8 JSON in the given key order, as Blockbench saves it; no line endings to differ."""
    return json.dumps(data, ensure_ascii=False, separators=(",", ":"), allow_nan=False).encode("utf-8")
