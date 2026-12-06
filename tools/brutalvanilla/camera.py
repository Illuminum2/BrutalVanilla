"""A free camera shot: what the review page shows and `preview --camera` writes, pixel for pixel."""
import math
from dataclasses import asdict, dataclass

from . import geometry, play, preview, render

MAX_SIDE = 2000


def playing_text(animation: str, over: str | None = None, standing: bool = False) -> str:
    """An animation with what it was played over: 'whistle over lookout', 'graze with the ambients'."""
    return animation + (f" over {over}" if over else "") + (" with the ambients" if standing else "")


@dataclass
class Shot:
    yaw: float
    pitch: float
    zoom: float = 1.0
    width: int = render.CAMERA_SIZE[0]
    height: int = render.CAMERA_SIZE[1]
    animation: str | None = None     # short name, e.g. walk
    time: float = 0.0                # seconds into the animation
    part: str | None = None          # frame this group or cube instead of the whole model
    grid: bool = False
    flat: bool = False               # untextured grey
    over: str | None = None          # the clip the animation plays over: a gait, or an action held in its loop section
    standing: bool = False           # the ambients play with it, as while the mob stands
    clock: float = 0.0               # seconds the clip under it and the ambients have run on beyond `time`

    def validate(self) -> None:
        if not all(math.isfinite(v) for v in (self.yaw, self.pitch, self.zoom, self.time, self.clock)):
            raise ValueError("yaw, pitch, zoom, time and clock must be numbers")
        if not (-90 <= self.pitch <= 90):
            raise ValueError("pitch must be between -90 and 90")
        if not (0.05 <= self.zoom <= 50):
            raise ValueError("zoom must be between 0.05 and 50")
        if not (64 <= self.width <= MAX_SIDE and 64 <= self.height <= MAX_SIDE):
            raise ValueError(f"width and height must be between 64 and {MAX_SIDE}")
        if self.time < 0 or self.clock < 0:
            raise ValueError("time and clock must not be negative")
        if (self.over or self.standing) and not self.animation:
            raise ValueError("over and standing go with an animation")

    def render(self, model, mob_id: str, clips: dict | None = None) -> render.Canvas:
        """KeyError for an unknown part or animation. clips: the model's play data, for a shot of an animation
        with what the game adds to it (over, standing)."""
        self.validate()
        offsets, label = None, None
        if self.animation:
            animation = preview.find_animation(model, mob_id, self.animation)
            if animation is None:
                raise KeyError(f"no animation {self.animation!r}")
            if self.over or self.standing:
                offsets = play.layered(model, clips or {}, preview.short_name(animation), [self.time], self.over,
                                       self.standing, self.clock)[0]
            else:
                offsets = geometry.pose_offsets(animation, self.time)
            label = (f"yaw {self.yaw:g} pitch {self.pitch:g} zoom {self.zoom:g} - "
                     f"{playing_text(self.animation, self.over, self.standing)} {self.time:.2f}s"
                     + (f" - {self.part}" if self.part else ""))
        return render.camera_view(model, mob_id, self.yaw, self.pitch, self.zoom, (self.width, self.height),
                                  self.part, offsets, not self.flat, self.grid, label)

    def filename(self) -> str:
        name = f"camera_{self.yaw:g}_{self.pitch:g}_{self.zoom:g}"
        if self.part:
            name += f"_{self.part}"
        if self.animation:
            name += f"_{self.animation}_{self.time:g}"
        if self.over:
            name += f"_over_{self.over}"
        if self.standing:
            name += "_standing"
        if self.clock:
            name += f"_clock_{self.clock:g}"
        return name.replace("-", "m") + ".png"

    def command(self, mob_id: str, model_file: str | None = None) -> str:
        """The preview command that renders this shot."""
        parts = [f"python tools/assets.py preview {mob_id} --camera {self.yaw:g},{self.pitch:g}"]
        if self.zoom != 1:
            parts.append(f"--zoom {self.zoom:g}")
        if (self.width, self.height) != render.CAMERA_SIZE:
            parts.append(f"--size {self.width}x{self.height}")
        if self.part:
            parts.append(f"--part {self.part}")
        if self.animation:
            parts.append(f"--animation {self.animation} --time {self.time:g}")
        if self.over:
            parts.append(f"--over {self.over}")
        if self.standing:
            parts.append("--standing")
        if self.clock:
            parts.append(f"--clock {self.clock:g}")
        if self.grid:
            parts.append("--grid")
        if self.flat:
            parts.append("--flat")
        if model_file and model_file != f"{mob_id}.bbmodel":
            parts.append(f"--model {model_file}")
        return " ".join(parts)

    def to_dict(self) -> dict:
        """Without over, standing and clock where the animation plays alone, as shots were kept before them."""
        data = asdict(self)
        if not (self.over or self.standing):
            for key in ("over", "standing", "clock"):
                del data[key]
        return data

    @classmethod
    def from_dict(cls, data: dict) -> "Shot":
        """From JSON or query values; ValueError on a bad value."""
        def flag(v):
            return v in (True, "1", "true", 1)
        try:
            shot = cls(yaw=float(data["yaw"]), pitch=float(data["pitch"]), zoom=float(data.get("zoom", 1.0)),
                       width=int(data.get("width", render.CAMERA_SIZE[0])),
                       height=int(data.get("height", render.CAMERA_SIZE[1])),
                       animation=data.get("animation") or None, time=float(data.get("time", 0.0) or 0.0),
                       over=data.get("over") or None, standing=flag(data.get("standing")),
                       clock=float(data.get("clock", 0.0) or 0.0),
                       part=data.get("part") or None, grid=flag(data.get("grid")), flat=flag(data.get("flat")))
        except (KeyError, TypeError) as e:
            raise ValueError(f"bad camera: {e}") from e
        shot.validate()
        return shot
