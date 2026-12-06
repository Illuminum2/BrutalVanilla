"""Shared test setup: the repository root, the tools on sys.path, and temporary copies of the bear."""
import json
import shutil
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

FIXTURE = ROOT / "tests" / "fixture"        # a root holding only mobs/bear: the first bear, kept as test data
BEAR = FIXTURE / "mobs" / "bear" / "bear.bbmodel"

# The bear as committed uses two colours from a ramp its card does not list, has no
# approvals and no behaviour.md. A clean copy fixes those, so each test breaks one rule.
EXTRA_RAMP = "3f342a\n29231c\n"
APPROVED = "[approved]\nmodel = 2026-11-08\ntexture = 2026-11-08\nanimated = 2026-11-14\n"
# The mob's feedback note that ship requires (feedback/<id>.md).
FEEDBACK = ("# Feedback\n\n## What worked well\n\nThe gait tools.\n\n## What did not work\n\nNothing.\n\n"
            "## Tips and tricks\n\n- Measure before looking.\n\n## Problems found\n\nNone.\n")


class BearCopy:
    """A temporary repository with rigs/, style/ and a clean copy of the fixture bear."""

    def __init__(self):
        self._dir = tempfile.TemporaryDirectory()
        self.root = Path(self._dir.name)
        shutil.copytree(ROOT / "rigs", self.root / "rigs")
        shutil.copytree(ROOT / "style" / "palettes", self.root / "style" / "palettes")
        for name in ("animations.toml", "variants.toml"):
            shutil.copy(ROOT / "style" / name, self.root / "style" / name)
        self.folder = self.root / "mobs" / "bear"
        self.folder.mkdir(parents=True)
        shutil.copy(BEAR, self.folder / "bear.bbmodel")
        (self.root / "style" / "palettes" / "bear_dark.hex").write_text(EXTRA_RAMP, encoding="utf-8", newline="\n")
        card = (BEAR.parent / "mob.toml").read_text(encoding="utf-8")
        card = card.replace('"panda_brown"]', '"panda_brown", "bear_dark"]')
        card = card.replace("[approved]\n", APPROVED)
        self.write("mob.toml", card)
        self.write("behaviour.md", "Wanders, rears up when threatened.\n")

    def write(self, name: str, text: str) -> None:
        (self.folder / name).write_text(text, encoding="utf-8", newline="\n")

    def card(self) -> str:
        return (self.folder / "mob.toml").read_text(encoding="utf-8")

    def edit_card(self, old: str, new: str) -> None:
        text = self.card()
        assert old in text, old
        self.write("mob.toml", text.replace(old, new))

    def edit_model(self, change) -> None:
        """Apply change(data) to the model's JSON."""
        path = self.folder / "bear.bbmodel"
        data = json.loads(path.read_text(encoding="utf-8"))
        change(data)
        path.write_text(json.dumps(data), encoding="utf-8", newline="\n")

    def write_feedback(self, text: str = FEEDBACK) -> None:
        (self.root / "feedback").mkdir(exist_ok=True)
        (self.root / "feedback" / "bear.md").write_text(text, encoding="utf-8", newline="\n")

    def listen(self) -> None:
        """As a running `notes --wait` with nothing to hand over: the agent listens, so the page may sign off."""
        path = self.folder / "review" / "waiting"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("", encoding="utf-8")

    def close(self) -> None:
        self._dir.cleanup()


def element(data: dict, name: str) -> dict:
    return next(e for e in data["elements"] if e["name"] == name)


def animation(data: dict, short: str) -> dict:
    return next(a for a in data["animations"] if a["name"].endswith("." + short))


def clip(data: dict, name: str, length: float, keys: dict, loop: str = "once", channel: str = "rotation") -> None:
    """Add animation.bear.<name> to the model's JSON: keys is {part: [(time, x), ...]}, linear, on x of the
    channel (rotation in degrees; for scale the y and z axes stay 1)."""
    uuids = {a["name"]: uuid for uuid, a in animation(data, "walk")["animators"].items()}
    other = "1" if channel == "scale" else "0"
    animators = {}
    for part, points in keys.items():
        animators[uuids[part]] = {"name": part, "type": "bone", "keyframes": [
            {"channel": channel, "data_points": [{"x": str(x), "y": other, "z": other}], "uuid": f"{name}-{part}-{i}",
             "time": t, "color": -1, "interpolation": "linear"} for i, (t, x) in enumerate(points)]}
    data["animations"].append({"uuid": f"clip-{name}", "name": f"animation.bear.{name}", "loop": loop,
                               "override": False, "length": length, "snapping": 24, "selected": False,
                               "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
                               "animators": animators})


LEGS = ["front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]


def layered_bear() -> BearCopy:
    """A bear copy with a clip of every layer beside its walk (the gait): a graze that claims the head and a
    lookout that claims body and legs (actions, each with a loop section), a breathe on body and head (the
    ambient) and a whistle on the head (the gesture)."""
    bear = BearCopy()

    def add(data):
        clip(data, "graze", 4.0, {"head": [(0, 0), (1, 30), (3, 30), (4, 0)]})
        clip(data, "lookout", 4.0, {"body": [(0, 0), (1, 40), (3, 40), (4, 0)],
                                    "head": [(0, 0), (1, -20), (2, -10), (3, -20), (4, 0)]})
        clip(data, "breathe", 2.0, {"body": [(0, 1), (1, 1.04), (2, 1)], "head": [(0, 1), (1, 0.96), (2, 1)]},
             loop="loop", channel="scale")
        clip(data, "whistle", 0.6, {"head": [(0, 0), (0.3, 10), (0.6, 0)]})
    bear.edit_model(add)
    bear.edit_card('rear = "Rising', 'graze = "Head down"\nlookout = "Sitting up"\nbreathe = "Breathing"\n'
                   'whistle = "A jerk of the head"\nrear = "Rising')
    bear.edit_card("[walk]", '[play]\ngraze = { loop = [1.5, 2.5], claims = ["head"] }\n'
                   f'lookout = {{ loop = [1.0, 3.0], claims = {json.dumps(["body"] + LEGS)} }}\n\n[walk]')
    return bear
