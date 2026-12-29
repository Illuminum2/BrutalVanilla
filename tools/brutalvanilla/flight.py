"""The clips of a flight, blended as the game blends them (docs/behaviour/working/flight.md#the-clips-of-a-flight).

In flight the game shows the gaits `glide`, `fly`, `brake` and `dive` at once, by weights that sum to 1, and runs the
beating ones on one phase. That holds only if the clips are made for it: this samples the weights and the phase on a
grid and names every blend that breaks a wing.
"""
import itertools

import numpy as np

from . import geometry, joints, play

GAITS = ("glide", "fly", "brake", "dive")
BEATING = ("fly", "brake")
PHASES = 24                 # samples of one beat
PARTS_OF_WEIGHT = 4         # a weight goes in steps of a quarter
# What may change between two neighbouring samples, in degrees of a part's own rotation.
PHASE_STEP, WEIGHT_STEP = 30.0, 45.0
HALF_BEAT = (0.35, 0.65)    # the share of a full beat's depth that half of `fly` and half of `glide` show
GLIDE_BEAT = 0.15           # of the depth of `fly`: what the wing tips may move in `glide`
BODY_LIFT = 0.5             # texels the body may go up and down in a beat
MIRROR = 0.35               # texels between a wing's points and the other's, mirrored
INSIDE = 1.25               # texels a wing may reach into the body
OUTER = 0.4                 # the share of the wing next to the shoulder that may lie in the body


def problems(model) -> list:
    """What is wrong with the flight clips of a model, one line each; none for a model without `fly`."""
    clips = {play.short(a): a for a in model.animations}
    if "fly" not in clips or not _wings(model):
        return []
    return _Flier(model, {name: clips[name] for name in GAITS if name in clips}).problems()


def _wings(model) -> dict:
    """{side: the outermost group of that wing}."""
    out = {}
    for group in model.groups():
        side = group.name.rsplit("_", 1)[-1]
        if "wing" in group.name and side in play.SIDES:
            out.setdefault(side, group)
    return out if len(out) == 2 else {}


class _Flier:
    def __init__(self, model, clips: dict):
        self.model, self.clips = model, clips
        self.rest = {g.name: np.array(g.rotation, dtype=float) for g in model.groups()}
        self.boxes = joints.boxes(model)
        wings = _wings(model)
        names = {side: {g.name for g in [wing] + play.inside(wing)} for side, wing in wings.items()}
        self.wing = {side: [b for b in self.boxes if b.part.name in names[side]] for side in wings}
        self.body = [b for b in self.boxes if b.part.name not in names["right"] | names["left"] and b.half.min() > 0]
        self.outer = {side: self._outer(wing, self.wing[side]) for side, wing in wings.items()}
        self.phases = np.arange(PHASES) / PHASES
        self.poses = {name: self._sampled(name) for name in clips}

    @staticmethod
    def _outer(wing, boxes) -> dict:
        """The points of a wing past the part of it that sits in the shoulder, by box."""
        away = [np.linalg.norm(b.nodes - np.array(wing.origin), axis=1) for b in boxes]
        furthest = max(a.max() for a in away)
        return {id(b): b.nodes[a > OUTER * furthest] for b, a in zip(boxes, away)}

    def _sampled(self, name: str) -> dict:
        clip = self.clips[name]
        return geometry.stacked_poses(clip, self.phases * clip.length)

    def blend(self, weights: dict) -> dict:
        """The stacked pose of the gaits at these weights over one beat; what does not beat stands at its start."""
        out = {}
        for name, weight in weights.items():
            for part, channels in self.poses[name].items():
                if name not in BEATING:
                    channels = tuple(np.repeat(c[:1], PHASES, axis=0) for c in channels)
                turn, move, size = out.get(part, (0.0, 0.0, 1.0))
                out[part] = (turn + weight * channels[0], move + weight * channels[1], size + weight * (channels[2] - 1))
        return out

    def points(self, offsets: dict, boxes, chosen=None) -> np.ndarray:
        """Points of these boxes in the pose, a row per phase: phases x points x 3."""
        matrix = {id(cube): m for cube, m in geometry.cube_matrices(self.model, offsets)}
        out = []
        for box in boxes:
            points = box.corners if chosen is None else chosen[id(box)]
            m = matrix[id(box.cube)]
            m = m if m.ndim == 3 else np.repeat(m[None], PHASES, axis=0)
            out.append(np.einsum("pij,nj->pni", m[:, :3, :3], points) + m[:, None, :3, 3])
        return np.concatenate(out, axis=1)

    def tip(self, weights: dict) -> np.ndarray:
        """The height of the right wing's outermost point over the beat."""
        points = self.points(self.blend(weights), self.wing["right"])
        return points[:, np.abs(points[..., 0]).max(axis=0).argmax(), 1]

    def problems(self) -> list:
        return [line for rule in (self._beats, self._still, self._mirrored, self._deeper, self._steps, self._inside)
                for line in rule()]

    def _beats(self):
        for name in BEATING:
            if name not in self.clips:
                continue
            height = self.tip({name: 1.0})
            speed = np.roll(height, -1) - np.roll(height, 1)
            turns = int(np.count_nonzero(np.sign(speed) != np.sign(np.roll(speed, 1))))
            if turns != 2:
                yield f"'{name}' has {turns // 2} beats in its loop: make it one, or the gaits beat against each other"
            elif speed[0] > 0.6 * speed.min():
                yield (f"'{name}' is not in its downstroke at 0 s (the middle of it is near "
                       f"{speed.argmin() / PHASES * self.clips[name].length:.2f} s): start it there")

    def _still(self):
        full = np.ptp(self.tip({"fly": 1.0}))
        if "glide" in self.clips:
            points = self.points(self.poses["glide"], self.wing["right"])
            range_ = np.ptp(points[..., 1], axis=0).max()
            if range_ > GLIDE_BEAT * full:
                yield (f"the wing tips move {range_:.1f} texels in 'glide', a beat of 'fly' {full:.1f}: glide holds the "
                       "wings still, its beats come from 'fly'")
        for name in self.clips:
            centre = self.points(self.poses[name], self.body).mean(axis=1)
            lift = np.ptp(centre[:, 1])
            if lift > BODY_LIFT:
                yield (f"the body goes up and down {lift:.1f} texels in '{name}': the way it flies is the game's, keep "
                       "the body where it is")

    def _mirrored(self):
        for name in self.clips:
            right = self.points(self.poses[name], self.wing["right"])
            left = self.points(self.poses[name], self.wing["left"]) * np.array([-1, 1, 1])
            off = np.linalg.norm(right[:, :, None] - left[:, None], axis=3).min(axis=2).max()
            if off > MIRROR:
                yield (f"the wings of '{name}' differ by {off:.1f} texels: keep the gaits even, the game banks the "
                       "bird and trims are for one side")

    def _deeper(self):
        if "glide" not in self.clips:
            return
        shares = np.arange(PARTS_OF_WEIGHT + 1) / PARTS_OF_WEIGHT
        depth = [np.ptp(self.tip({"fly": s, "glide": 1 - s})) for s in shares]
        if any(b <= a for a, b in zip(depth, depth[1:])):
            yield "the beat does not grow deeper with the weight of 'fly' over 'glide': " + _numbers(depth)
        elif not HALF_BEAT[0] <= depth[len(depth) // 2] / depth[-1] <= HALF_BEAT[1]:
            yield "half of 'fly' over 'glide' is not about half a beat: " + _numbers(depth)

    def _grid(self):
        """Every way to share the weight in steps."""
        names = list(self.clips)
        for parts in itertools.product(range(PARTS_OF_WEIGHT + 1), repeat=len(names)):
            if sum(parts) == PARTS_OF_WEIGHT:
                yield dict(zip(names, parts))

    def _turns(self, parts: dict) -> dict:
        """The rotation of each part over the beat, phases x 3 x 3."""
        offsets = self.blend({n: k / PARTS_OF_WEIGHT for n, k in parts.items()})
        return {part: geometry.rotations(self.rest[part] + channels[0]) for part, channels in offsets.items()}

    def _steps(self):
        grid = {tuple(parts.values()): self._turns(parts) for parts in self._grid()}
        names = list(self.clips)
        worst = {}
        for key, turns in grid.items():
            for part, m in turns.items():
                _worst(worst, "phase", _angle(m, np.roll(m, 1, axis=0)), part, key)
            for a, b in itertools.permutations(range(len(names)), 2):
                other = list(key)
                other[a], other[b] = other[a] - 1, other[b] + 1
                if tuple(other) in grid:
                    for part, m in turns.items():
                        _worst(worst, "weight", _angle(m, grid[tuple(other)][part]), part, key)
        for kind, most, what in (("phase", PHASE_STEP, f"in a {PHASES}th of a beat"),
                                 ("weight", WEIGHT_STEP, "for a quarter of a weight")):
            angle, part, key = worst.get(kind, (0, None, None))
            if angle > most:
                yield f"'{part}' turns {angle:.0f} degrees {what} at {self._named(key)}, at most {most:g}"

    def _inside(self):
        deepest = (0.0, None, None)
        for parts in self._grid():
            offsets = self.blend({n: k / PARTS_OF_WEIGHT for n, k in parts.items()})
            wing = self.points(offsets, self.wing["right"], self.outer["right"])
            for phase in range(0, PHASES, 2):
                at = {part: tuple(c[phase] for c in channels) for part, channels in offsets.items()}
                joints.pose(self.model, self.body, at)
                for box in self.body:
                    depth = -box.signed_distance(wing[phase]).min()
                    if depth > deepest[0]:
                        deepest = (depth, box.label, tuple(parts.values()))
        if deepest[0] > INSIDE:
            yield f"the wing goes {deepest[0]:.1f} texels into '{deepest[1]}' at {self._named(deepest[2])}"

    def _named(self, key) -> str:
        return " + ".join(f"{k / PARTS_OF_WEIGHT:g} {n}" for n, k in zip(self.clips, key) if k)


def _angle(a: np.ndarray, b: np.ndarray) -> float:
    """The largest angle between rotations of the same row, in degrees."""
    trace = np.einsum("pij,pij->p", a, b)
    return float(np.degrees(np.arccos(np.clip((trace - 1) / 2, -1, 1))).max())


def _worst(worst: dict, kind: str, angle: float, part: str, key: tuple) -> None:
    if angle > worst.get(kind, (0.0,))[0]:
        worst[kind] = (angle, part, key)


def _numbers(values) -> str:
    return ", ".join(f"{v:.1f}" for v in values) + " texels"
