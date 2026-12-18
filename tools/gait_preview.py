"""Render each planned gait at its target speed: python tools/gait_preview.py <mob> <output>."""
import sys
from pathlib import Path

from PIL import Image

import behaviour_check as bc
from brutalvanilla import preview, render, review


def generate(mob, out):
    folder = bc.ROOT / "mobs" / mob
    moves = bc.load_toml(folder / "behaviour.toml")["profile"]["moves"]
    card = bc.Card(folder)
    model = review.load_look(folder, mob + ".bbmodel")
    out.mkdir(parents=True, exist_ok=True)
    for mode, targets in moves.items():
        for gait, speed in targets.items():
            animation = preview.find_animation(model, mob, gait)
            seconds = card.clips[gait].get("stride", animation.length * speed) / speed
            count = max(3, round(seconds * 24))
            _, views = render.animation_frames(model, mob, animation, count, 3)
            frames = [Image.fromarray(cell) for cell in views["left"]]
            selected = card.gait_for(targets, speed)
            print(f"{mob} {mode} {gait} at {speed:g} blocks/s selects {selected}")
            path = out / f"{mode}-{gait}-{speed:g}bps-selects-{selected}.webp"
            frames[0].save(path, save_all=True, append_images=frames[1:], loop=0,
                           duration=round(1000 * seconds / count), lossless=True)


if __name__ == "__main__":
    generate(sys.argv[1], Path(sys.argv[2]))
