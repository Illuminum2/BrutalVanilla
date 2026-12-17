"""Check sound-only batches against the existing models without rebuilding art."""
import math
import subprocess
import sys
import tomllib
from pathlib import Path

from brutalvanilla import bbmodel, check, play


def without_sound(card):
    for name, spec in list(card.get("play", {}).items()):
        if "sound" in spec.get("marks", {}):
            del spec["marks"]["sound"]
            if not spec["marks"]:
                del spec["marks"]
            if not spec:
                del card["play"][name]
    return card


def sound_only(mobs):
    paths = subprocess.check_output(["git", "diff", "--no-renames", "--name-only", "-z", "HEAD^1", "HEAD"])
    expected = {f"mobs/{mob}/{file}".encode() for mob in mobs for file in ("mob.toml", f"{mob}.play.json")}
    if not mobs or set(paths.split(b"\0")[:-1]) != expected:
        return False
    for mob in mobs:
        path = Path("mobs") / mob / "mob.toml"
        if not path.is_file():
            return False
        before = subprocess.run(["git", "show", f"HEAD^1:{path}"], capture_output=True)
        if before.returncode:
            return False
        old = tomllib.loads(before.stdout.decode())
        new = tomllib.loads(path.read_text(encoding="utf-8"))
        if new.get("stage") != "animated" or repr(without_sound(old)) != repr(without_sound(new)):
            return False
    return True


def check_sound(root, mob):
    folder = root / "mobs" / mob
    path = folder / "mob.toml"
    report = check.Report(root)
    card = check.check_card(report, path, mob)
    model = bbmodel.load(folder / f"{mob}.bbmodel")
    lengths = {play.short(a): a.length for a in model.animations}
    for name, spec in card["play"].items():
        time = spec.get("marks", {}).get("sound")
        if time is not None and not (math.isfinite(time) and 0 <= time <= lengths.get(name, -1)):
            report.add(path, f"invalid sound mark on {name}", "Place it inside the clip")
    if not play.file_path(folder).is_file():
        report.add(path, "missing play data", f"Run python tools/assets.py play {mob}")
    check.check_play_file(report, folder, card, model, check.load_vocabulary(report), None)
    return report.lines


if __name__ == "__main__":
    mobs = sys.argv[1:]
    if sound_only(mobs):
        problems = [line for mob in mobs for line in check_sound(Path("."), mob)]
        if problems:
            sys.exit("\n".join(problems))
        print("sound=true")
