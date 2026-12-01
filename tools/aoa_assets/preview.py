"""The images in mobs/<id>/preview/ and how to tell whether they are current.

Committed, small overview sheets:
  turnaround.png             the six views with the scale references
  anim_<name>_<frames>.png   the poses of one animation
Not committed (preview/work/, ignored by git), larger single images:
  <view>.png, <view>_<part>.png, anim_<name>_<i>_<view>.png, uvmap.png
"""
import re
from pathlib import Path

import numpy as np
from PIL import Image, PngImagePlugin

from . import render

WORK = "work"
ANIM_FILE = re.compile(r"^anim_([a-z0-9_]+?)_(\d+)\.png$")


def find_animation(model, mob_id: str, name: str):
    for a in model.animations:
        if a.name in (name, f"animation.{mob_id}.{name}"):
            return a
    return None


def short_name(animation) -> str:
    return animation.name.rsplit(".", 1)[-1]


def make(model, mob_id: str, filename: str, scale: int):
    """The image a committed preview file should hold, or None if the tool makes no such file."""
    if filename == "turnaround.png":
        return render.turnaround(model, mob_id, scale)
    m = ANIM_FILE.match(filename)
    if m:
        animation = find_animation(model, mob_id, m.group(1))
        if animation is not None and int(m.group(2)) > 0:
            return render.animation_strip(model, mob_id, animation, int(m.group(2)), scale)
    return None


def recorded_scale(path: Path) -> int:
    """The scale a sheet was made at (kept in a PNG text field), else the default."""
    try:
        with Image.open(path) as image:
            return int(image.info.get("scale", render.SHEET_SCALE))
    except (OSError, ValueError):
        return render.SHEET_SCALE


def same_pixels(path: Path, image: Image.Image) -> bool:
    """Compare decoded pixels, not bytes, so a different zlib cannot make a file look stale."""
    try:
        with Image.open(path) as old:
            return old.size == image.size and np.array_equal(np.array(old.convert("RGB")),
                                                             np.array(image.convert("RGB")))
    except OSError:
        return False


def write(path: Path, image: Image.Image, scale: int | None = None) -> bool:
    """Write the image unless the file already shows it at that scale; True if written."""
    if path.exists() and same_pixels(path, image) and (scale is None or recorded_scale(path) == scale):
        return False
    path.parent.mkdir(parents=True, exist_ok=True)
    info = PngImagePlugin.PngInfo()
    if scale is not None:
        info.add_text("scale", str(scale))
    image.save(path, format="PNG", pnginfo=info)
    return True
