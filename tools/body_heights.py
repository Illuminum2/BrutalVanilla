"""How deep an animal floats, wades and feeds, how far it strikes, where its mouth is as it eats and how it lies on the bark,
measured on its model so that no number is typed in per mob.

The box of an animal says nothing about its body: half of an otter's box is legs. So the heights are taken from the
cubes of its `swim` clip's mean pose, or as it stands without one.
"""
import json
import math
from pathlib import Path
from typing import NamedTuple

import bb2java as java
import behaviour_check as bc

PIXELS = 16
# Bones that are no part of the body itself.
LIMBS = ("leg", "head", "neck", "tail", "wing", "flipper", "foot", "fin", "arm")
# The nostrils are at the very front of the head: the muzzle is what begins within this many pixels of it.
MUZZLE = 0.5
# Pixels that stay above the water: of the muzzle, for the nostrils, and of the back.
NOSTRILS, BACK = 1, 1
# Pixels of the muzzle a land animal holds out of the water, or its upper half and one more where that is less, and how
# many degrees it raises its head for that at most.
CLEAR, RAISE = 4, 40
# Parts of a head that eat nothing.
CROWN = ("ear", "horn", "antler", "tusk", "crest", "comb", "mane")
# Seconds between the poses a feeding clip is measured at.
STEP = 0.05
# A clip holds the values the game gets, mirrored against the model's own in these (bb2java).
MIRRORED = {"rotation": (-1, -1, 1), "position": (-1, 1, 1)}
# The share of a bird's body under water: its plumage carries it high.
BIRD = 1 / 3
# Pixels a cube of the body may be higher than its lowest one and still be part of its underside.
UNDERSIDE = 1
# How many poses of a clip's loop are looked at for the lowest its mouth comes.
LOOP_POSES = 16


class Box(NamedTuple):
    """One cube in a pose: the bones it hangs from, its own volume and its lowest and highest corner in pixels."""
    bones: list[str]
    volume: float
    low: tuple[float, float, float]
    high: tuple[float, float, float]


def turned(point, origin, rotation):
    """A point turned about an origin by degrees round x, then y, then z, as the game's models are."""
    x, y, z = (p - o for p, o in zip(point, origin))
    rx, ry, rz = map(math.radians, rotation)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return x + origin[0], y + origin[1], z + origin[2]


def placed(point, joints):
    """A point of a bone in the model, by the joints it hangs from, the nearest first."""
    for origin, rotation, moved in joints:
        point = tuple(a + b for a, b in zip(turned(point, origin, rotation), moved))
    return point


def joint(group, pose):
    """Where a bone turns, how far and how far it is moved."""
    still = (0, 0, 0)
    return (group.origin, tuple(a + b for a, b in zip(group.rotation, pose.get((group.name, "rotation"), still))),
            pose.get((group.name, "position"), still))


def mean_pose(clip):
    """The mean of each channel's keyframes, by bone and target, turned as the model's own values are."""
    pose = {}
    for channel in clip.channels:
        values = [key.pre for key in channel.keyframes]
        pose[channel.bone, channel.target] = mirrored(channel, (sum(axis) / len(values) for axis in zip(*values)))
    return pose


def pose_at(clip, time):
    """The clip's pose at that second, turned as the model's own values are."""
    return {(c.bone, c.target): mirrored(c, java.channel_value(c, time)) for c in clip.channels}


def mirrored(channel, value):
    return tuple(v * s for v, s in zip(value, MIRRORED.get(channel.target, (1, 1, 1))))


def boxes(model, pose):
    """Every cube of the model in that pose."""
    found = []

    def walk(group, joints, bones):
        bones = [*bones, group.name]
        joints = [joint(group, pose), *joints]
        for cube in group.cubes:
            corners = []
            for corner in ((x, y, z) for x in (cube.frm[0], cube.to[0]) for y in (cube.frm[1], cube.to[1])
                           for z in (cube.frm[2], cube.to[2])):
                corners.append(placed(turned(corner, cube.origin, cube.rotation), joints))
            found.append(Box(bones, math.prod(b - a for a, b in zip(cube.frm, cube.to)),
                             tuple(map(min, zip(*corners))), tuple(map(max, zip(*corners)))))
        for child in group.children:
            walk(child, joints, bones)

    for root in model.roots:
        walk(root, [], [])
    return found


def torso(cubes):
    """The largest cube of the body without its limbs, head and tail."""
    return max((c for c in cubes if not any(limb in bone for bone in c.bones for limb in LIMBS)),
               key=lambda c: c.volume)


def waterline(cubes, bird):
    """Pixels from its feet up to the water when it floats.

    Its nostrils and the top of its back stay out, but at least half its body is under where the head hangs low (a
    turtle, a platypus). A bird floats high.
    """
    body = torso(cubes)
    under, back = body.low[1], body.high[1]
    if bird:
        return under + BIRD * (back - under)
    head = [c for c in cubes if "head" in c.bones]
    front = min((c.low[2] for c in head), default=0)
    muzzle = max((c.high[1] for c in head if c.low[2] < front + MUZZLE), default=back)
    return max(min(muzzle - NOSTRILS, back - BACK), (under + back) / 2)


def plan_profile(mob):
    return bc.load_toml(bc.ROOT / "mobs" / mob / "behaviour.toml")["profile"]


def load(mob, form="main"):
    """A mob's model of a form, the main one of a form without."""
    folder = bc.ROOT / "mobs" / mob
    own = folder / f"{mob}_{form}.bbmodel"
    return java.load_bbmodel(own if own.is_file() else folder / f"{mob}.bbmodel", java.Log(quiet=True))


def is_bird(profile):
    return "bird" in profile.get("kinds", [])


def swim_pose(model):
    """The mean pose of its `swim` clip, the rest pose without one."""
    swim = next((clip for clip in model.animations if clip.name.split(".")[-1] == "swim"), None)
    return mean_pose(swim) if swim else {}


def afloat(mob, form="main"):
    """Blocks from the feet of a grown one, or of a form's model as it is made, up to the water when it floats."""
    model = load(mob, form)
    return waterline(boxes(model, swim_pose(model)), is_bird(plan_profile(mob))) / PIXELS


def head_raise(model, line):
    """The whole degrees by which a land animal raises its head as it swims with the water `line` pixels above its feet.

    The fewest that hold its muzzle clear (`CLEAR`), at most `RAISE`. A trunk is no muzzle.
    """
    pose = swim_pose(model)
    cubes = boxes(model, pose)
    head = [i for i, c in enumerate(cubes)
            if "head" in c.bones and not any(part in bone for bone in c.bones for part in (*CROWN, "trunk"))]
    if not head:
        return 0
    front = min(cubes[i].low[2] for i in head)
    muzzle = max((i for i in head if cubes[i].low[2] < front + MUZZLE), key=lambda i: cubes[i].high[1])
    clear = min(CLEAR, (cubes[muzzle].high[1] - cubes[muzzle].low[1]) / 2 + 1)
    return next((angle for angle in range(RAISE)
                 if boxes(model, raised(pose, angle))[muzzle].high[1] >= line + clear), RAISE)


def raised(pose, angle):
    """A pose with the head turned up by `angle` degrees."""
    pitch, yaw, roll = pose.get(("head", "rotation"), (0, 0, 0))
    return {**pose, ("head", "rotation"): (pitch + angle, yaw, roll)}


def belly(mob):
    """Blocks from the feet of a grown wader up to its belly, which it keeps dry: a bird that lives in the shallows.

    None for any other animal: a bear or a moose goes in deeper.
    """
    profile = plan_profile(mob)
    if not is_bird(profile) or "shallows" not in profile.get("zones", []):
        return None
    return torso(boxes(load(mob), {})).low[1] / PIXELS


def strikes_behind(mob):
    """The clips with which its plan strikes behind it."""
    plan = bc.load_toml(bc.ROOT / "mobs" / mob / "behaviour.toml")
    return {b["strike"]["action"] for b in bc.merged_behaviours(plan, bc.Vocab(bc.ROOT)).values() if b.get("behind")}


def hit_cubes(mob, behind):
    """Per clip that strikes behind it, or per clip that strikes forward, its play data and the cubes at its `hit` mark."""
    model = load(mob)
    play = json.loads(java.play_path(bc.ROOT / "mobs" / mob / f"{mob}.bbmodel").read_text())["clips"]
    clips = {clip.name.split(".")[-1]: clip for clip in model.animations}
    kicks = strikes_behind(mob)
    return [(clip, boxes(model, pose_at(clips[name], clip["marks"]["hit"]))) for name, clip in play.items()
            if "hit" in clip.get("marks", {}) and (name in kicks) == behind]


def kick(mob):
    """Blocks from the middle of a grown one back to what its strike behind it meets, None for one without."""
    return max((max(cube.high[2] for cube in cubes) / PIXELS for _, cubes in hit_cubes(mob, behind=True)), default=None)


def grub(mob):
    """Blocks from the feet of a grown swimmer down to its mouth as it feeds off the bed; negative above them.

    The lowest its head comes while the clip of its `feed` loops. None for one that takes its food in open water: it waits
    and strikes, or snaps in a clip without a loop.
    """
    folder = bc.ROOT / "mobs" / mob
    feeds = [b["feed"]["action"] for b in bc.merged_behaviours(bc.load_toml(folder / "behaviour.toml"), bc.Vocab(bc.ROOT)).values()
             if b.get("template") == "feed"]
    play = json.loads(java.play_path(folder / f"{mob}.bbmodel").read_text())["clips"]
    looping = [name for name in feeds if "loop" in play[name]]
    if not looping:
        return None
    model = load(mob)
    clip = next(clip for clip in model.animations if clip.name.split(".")[-1] == looping[0])
    start, end = play[looping[0]]["loop"]
    poses = (pose_at(clip, start + (end - start) * i / LOOP_POSES) for i in range(LOOP_POSES))
    return -min(cube.low[1] for pose in poses for cube in boxes(model, pose) if "head" in cube.bones) / PIXELS


def strike(mob):
    """Blocks from where a grown one starts its forward strike to what that strike meets, None for one without.

    The jaws, horns, tusks or paws are what is foremost in the clip's pose at its `hit` mark, and its travel up to then
    carries them on.
    """
    return max((clip.get("travel", {}).get("forward", 0) - min(cube.low[2] for cube in cubes) / PIXELS
                for clip, cubes in hit_cubes(mob, behind=False)), default=None)


def strike_sweep(folder: Path, action: str, hit: float) -> dict[str, list[tuple[float, ...]]]:
    """The paired tusks or horn in the last server interval before the mark, in blocks from the feet.

    A pair is one striking front. Forms without the striking bones have no sweep. The animal's turn
    and travel are applied by the server, once. Clips with travel are not supported here.
    """
    result = {}
    for path in sorted(folder.glob(f"{folder.name}*.bbmodel")):
        form = path.stem[len(folder.name):].removeprefix("_") or "main"
        if form == "young":
            continue
        model = java.load_bbmodel(path, java.Log(quiet=True))
        clip = next((c for c in model.animations if c.name.split(".")[-1] == action), None)
        if clip is None:
            continue
        poses = []
        for time in (max(0, hit - STEP), hit):
            front = [c for c in boxes(model, pose_at(clip, time))
                     if "head" in c.bones and any(name.startswith(("tusk", "horn")) for name in c.bones)]
            if not front:
                break
            dimensions = (min(-c.high[2] for c in front), max(-c.low[2] for c in front),
                          max(max(-c.low[0], c.high[0]) for c in front),
                          min(c.low[1] for c in front), max(c.high[1] for c in front))
            poses.append(tuple(v / PIXELS for v in dimensions))
        if len(poses) == 2:
            result[form] = poses
    return result


class Leg(NamedTuple):
    """A leg on the bark, in blocks: its joint ahead of the middle of the body and above the paws, and its length."""
    ahead: float
    height: float
    length: float


class Grip(NamedTuple):
    """A body on the bark, in blocks: its underside above the paws, its chest ahead of its middle and its hips behind it."""
    underside: float
    chest: float
    hips: float
    front: Leg
    hind: Leg


def grip(mob):
    """How a grown climber lies on the bark, in the mean pose of its gait there; None for one that does not climb."""
    gaits = plan_profile(mob).get("moves", {}).get("climb")
    if not gaits:
        return None
    model = load(mob)
    slowest = min(gaits, key=gaits.get)
    pose = mean_pose(next(clip for clip in model.animations if clip.name.split(".")[-1] == slowest))
    cubes = [c for c in boxes(model, pose) if not any(limb in bone for bone in c.bones for limb in LIMBS)]
    underside = torso(cubes).low[1]
    low = [c for c in cubes if c.low[1] <= underside + UNDERSIDE]
    return Grip(underside / PIXELS, -min(c.low[2] for c in low) / PIXELS, max(c.high[2] for c in low) / PIXELS,
                leg(model, pose, "front_leg"), leg(model, pose, "hind_leg"))


def leg(model, pose, name):
    """The first leg of that name. Its length is that of its cubes from the joint on, as the model stands."""
    def find(groups, joints):
        for group in groups:
            if group.name.startswith(name):
                return group, joints
            found = find(group.children, [joint(group, pose), *joints])
            if found:
                return found
        return None

    group, joints = find(model.roots, [])
    _, height, back = placed(group.origin, joints)
    length = max(abs(end[axis] - group.origin[axis]) for cube in group.cubes for end in (cube.frm, cube.to) for axis in (1, 2))
    return Leg(-back / PIXELS, height / PIXELS, length / PIXELS)


class Mouthful(NamedTuple):
    """Where the mouth is at one moment of a feeding clip: blocks ahead of the middle and above the feet."""
    ahead: float
    height: float


def mouth(cubes):
    """The index of the cube it takes its food with: the end of a trunk, else the foremost of its head."""
    trunk = [i for i, c in enumerate(cubes) if any("trunk" in bone for bone in c.bones)]
    if trunk:
        return trunk[-1]
    head = [i for i, c in enumerate(cubes) if "head" in c.bones and not any(part in bone for bone in c.bones for part in CROWN)]
    return min(head, key=lambda i: (cubes[i].low[2], cubes[i].low[1]), default=None)


def eating(mob, actions):
    """Per clip of these its mouth at its lowest and at its highest while the clip holds."""
    model = load(mob)
    at = mouth(boxes(model, {}))
    if at is None:
        return {}
    play = json.loads(java.play_path(bc.ROOT / "mobs" / mob / f"{mob}.bbmodel").read_text())["clips"]
    clips = {clip.name.split(".")[-1]: clip for clip in model.animations}
    found = {}
    for action in actions:
        start, end = play[action].get("loop") or (0, clips[action].length)
        cubes = [boxes(model, pose_at(clips[action], start + i * STEP))[at] for i in range(int((end - start) / STEP) + 1)]
        low, high = min(cubes, key=lambda c: c.low[1]), max(cubes, key=lambda c: c.high[1])
        found[action] = (Mouthful(-low.low[2] / PIXELS, max(0, low.low[1] / PIXELS)),
                         Mouthful(-high.low[2] / PIXELS, high.high[1] / PIXELS))
    return found
