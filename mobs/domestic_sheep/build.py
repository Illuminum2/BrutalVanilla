"""Domestic sheep (Ovis aries): a rework of the vanilla sheep, the ewe as the main model.

Part list (texels, width x height x length; x = right, y = up, z = back):

  body              shorn torso 8 x 6 x 12, its pivot in the middle of the torso
    wool_body       the wool over it, 12 x 9 x 14: +2 on the sides, +2 on top, +1 below and in front
    neck            turns about a point just under the wool's front top edge, so the neck's top
                    line runs on from the back's in every pose; it leans 12 degrees up
      bare_neck     shorn neck 4 x 3 x 10
      wool_neck     8 x 6 x 12 around it, from the poll down into the chest: its hind half is
                    hidden in the body at rest and slides out as the head goes down to graze
      head          pivot at the nape, under the poll
        skull       6 x 5 x 4
        muzzle      4 x 3 x 3, flush with the skull's underside: the long narrow face
        wool_head   8 x 2 x 4, the woolly poll on top behind the eyes
        wool_nape   6 x 3 x 1 under it behind the skull, in the neck's wool until the head tips down
        ear_right/left   3 x 1 x 2, held out sideways below the poll
    tail            2 x 5 x 1, a short (docked) tail hanging against the rump
    front_leg_right/left, hind_leg_right/left   2 x 8 x 2, thin bare legs, one straight box each
      wool_<leg>    4 x 4 x 4 sleeve on the leg's upper half, 2 texels apart

  The wool is a layer of its own: every wool box is in a group `wool_<part>` inside the part it
  covers, so it moves with that part, and the game hides the `wool_*` groups on a shorn sheep and
  tints them with the dye colour. Under the wool the shorn torso, neck and legs are whole.

  Coat winter, the full fleece of a year's growth before the spring shearing (owner's note and
  reference, 2026-12-11): one big boxy wool volume hanging almost to the ground, so only the hooves
  show, and the wool round the head, so the face is a small patch in it. Four groups, shown only
  with that coat, each inside the wool group it thickens, so it goes with the shearing:
    coat_winter_fleece    in wool_body: 16 x 13 x 19 round the wool (+2 on the sides and behind,
                          +3 on top and in front, +1 below), the body longer, taller and boxier,
                          the face close in front of it
    coat_winter_skirt     in wool_body: the wool hanging from it, 16 x 5 x 19, its sides flush
                          with the fleece's, so the two read as one volume, down to a texel above
                          the ground: only the hooves show. Lying down it is lifted into the
                          fleece (sleep)
    coat_winter_neck      in wool_neck: 10 x 10 x 8, up behind the head and a texel in front of
                          the neck's wool, so no bare neck shows and the ears just come out of it
    coat_winter_hood      in wool_head: 10 x 4 x 6 round the poll, a texel in front of the brow
                          and wider than the skull, just above the eyes and ears
  The heights are chosen so no two of these boxes or the wool's share a face plane. The ram's
  are sized round his horns (RAM): the curls stick out of the wool at the sides.

Proportion sheet (ratios of the wool body's length, 14; vanilla sheep: head 6 x 6 x 8 on a body
16 long, wool 19.5 x 11.5 wide, legs 4 x 12 x 4; ours 2 x 8 x 2 bare, 4 x 4 x 4 with the wool sleeve):

  head length 7 / 14 = 0.50     (vanilla 8/16 = 0.50; ibex 8/14 = 0.57)
  head width 6 / wool width 12 = 0.50
  bare leg below the wool 4 / height of the back 16 = 0.25 (vanilla about 0.35: ours is shorter
    legged, as a real woolly ewe)
  back height 16 = 1.0 block, head top 19 = 1.19 blocks; length without tail 22 = 1.375 blocks

Size: a ewe is 1.2-1.5 m long (head and body) and about 0.7-0.8 m at the withers; the wool adds
about 0.1 m. The ibex (real 1.4 m, model 1.44) and the musk ox (real 2.2 m, model 2.19) are kept
near life, so the sheep is too: 22 texels long, the back at 16.

Closest mobs: alpine_ibex (25 cubes, legs 3 x 3, head/body length 0.57), musk_ox (18 cubes, legs
4 x 4, head/body 0.38). The sheep has 18 cubes, of which 7 are the wool layer over the others.

Face grid, the head from the front (one character a texel; x from the mob's right to its left):

        x:  3 2 1 0 -1 -2 -3
  y 19      W W W W W W W W      wool_head (8 wide, one texel past the skull on each side)
  y 18      W W W W W W W W
  y 17    e . . . . . . e        skull 6 wide; the eyes on the skull's sides, at y 16..17, 1 texel
  y 16      . . . . . .           behind the skull's front (z -11), as a sheep's are: lateral
  y 15      . M M M M .          ears out of the skull's sides at y 15..16, below the poll
  y 14      . M n n M .          muzzle 4 wide; nostrils on its top row's front corners
  y 13      . M m m M .          the mouth line along its bottom
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Curve, Pose, Timeline, curve, pos, rot, scale, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so a form (the ram, the lamb) can change them.
EWE = dict(
    leg=(2, 8, 2),          # bare leg
    torso=(8, 6, 12),       # shorn torso, on top of the legs
    wool=(2, 2, 1, 1, 1),   # wool beyond the torso: sides, top, bottom, front, back
    neck=(4, 4, 4),
    skull=(6, 5, 4),
    muzzle=(4, 3, 3),
    poll=(8, 2, 4),
    ear=(3, 1, 2),
    tail=(2, 5, 1),
    sleeve=4,               # height of the wool sleeve on a leg's upper part (0: none)
    leg_in=1,               # the legs' inset from the torso's front and back
    # the woolly neck: width, texels above and below the pivot, in front of and behind it
    wool_neck=(8, 2, 4, 5, 7),
    bare_neck=(4, 0, 3, 4, 6),
    horns=False,
    # Coat winter: the fleece beyond the wool (sides, top, bottom, front, back); the skirt hanging
    # under it (in from its sides, height); the woolly neck beyond the neck's wool (wider, lower,
    # higher, forward, longer behind); the hood (w, h, d)
    winter=dict(fleece=(2, 3, 1, 3, 2), skirt=(0, 5), neck=(2, 1, 3, 1, 1), hood=(10, 4, 6)),
)

# The ram (form male): the ewe's body (the game scales his larger size), a heavier woolly neck,
# a texel deeper at the throat, and lateral spiral horns curling back, down and forward round the ears.
RAM = dict(EWE, wool_neck=(8, 2, 5, 5, 7), horns=True,
           # in winter the wool covers the back and top of his head as on the ewe, and the horns
           # stick out of it at the sides: the fleece 2 in front of the wool, so the curls' down
           # pieces stand half out of it; the neck's wool 10 wide and the hood 10 wide, so the base
           # and the tip of each curl stick out a texel; fleece, neck and hood each end clear of the
           # horns' faces (fleece top 21 over the base's 20, neck 19, hood 22)
           winter=dict(EWE["winter"], fleece=(2, 5, 1, 2, 2), neck=(2, 1, 2, 1, 1), hood=(10, 5, 6)))

# The lamb (form young): a smaller, shorter body on legs as long as the ewe's, so they look long;
# a larger head against the body; short tight wool, a texel all round and no sleeves on the legs. Its first winter
# coat is short too: a texel thicker all round, no skirt, and the neck's wool ends in front of the back.
LAMB = dict(EWE, torso=(6, 4, 8), wool=(1, 1, 1, 1, 1), neck=(2, 3, 3), skull=(4, 4, 3),
            muzzle=(2, 2, 2), poll=(6, 2, 3), ear=(3, 1, 1), tail=(2, 3, 1), sleeve=0, leg_in=0,
            wool_neck=(6, 2, 3, 3, 5), bare_neck=(2, 1, 2, 2, 5),
            winter=dict(fleece=(1, 1, 1, 1, 1), skirt=None, neck=(2, 1, 0, 1, -3), hood=(8, 4, 5)))

BODY = {None: EWE, "male": RAM, "young": LAMB}

NECK_LEAN = 12    # degrees the neck leans up at rest: its top edge ends just under the poll

# The ram's horn on the right side, a curl of three boxes, each 2 texels thick across its run: out
# and back from the head's top, down behind the ear, forward under it beside the cheek. (size,
# corner) in texels relative to the skull's top back right edge (x the skull's side, y its top, z
# its back). Each box overlaps the one before by a texel and shares no face plane with it or with
# the skull, poll, ear and wool; the ridges are in the texture.
HORN = [((3, 2, 4), (0, 0, -2)),        # the base, on the skull's top over the poll's edge
        ((2, 6, 2), (2, -5, -1)),       # down behind the ear
        ((2, 3, 4), (1, -6, -4))]       # forward under the ear, the tip beside the cheek


COATS = (None, "dark", "winter")


def winter_fleece(wool_body, wool, winter):
    """Coat winter's fleece round the wool box `wool` and the skirt hanging under it."""
    side, top, bottom, front, back = winter["fleece"]
    (x0, y0, z0), (x1, y1, z1) = wool.from_, wool.to
    fleece = wool_body.add(Part("coat_winter_fleece", pivot=wool_body.pivot))
    box = fleece.add(Box("coat_winter_fleece", (x1 - x0 + 2 * side, y1 - y0 + top + bottom, z1 - z0 + front + back))).at(
        (x0 - side, y0 - bottom, z0 - front))
    if not winter["skirt"]:
        return
    inset, height = winter["skirt"]
    (fx0, fy0, fz0), (fx1, _, fz1) = box.from_, box.to
    skirt = wool_body.add(Part("coat_winter_skirt", pivot=(0, fy0, (fz0 + fz1) // 2)))
    skirt.add(Box("coat_winter_skirt", (fx1 - fx0 - 2 * inset, height, fz1 - fz0 - 2 * inset))).at(
        (fx0 + inset, fy0 - height, fz0 + inset))


def build(form=None):
    m = BODY[form]
    mob = Model("domestic_sheep")

    lw, lh, ld = m["leg"]
    tw, th, tl = m["torso"]
    side, top, bottom, front, back = m["wool"]

    # the shorn torso sits on the legs; z runs from the torso's front (-tl/2) to its back
    z0, z1 = -tl // 2, tl // 2
    body = mob.add(Part("body", pivot=(0, lh + th // 2, 0)))
    torso = body.add(Box("torso", m["torso"])).at((-tw // 2, lh, z0))

    wool_body = body.add(Part("wool_body", pivot=body.pivot))
    wool_box = wool_body.add(Box("wool_body", (tw + 2 * side, th + top + bottom, tl + front + back))).at(
        (-tw // 2 - side, lh - bottom, z0 - front))
    winter_fleece(wool_body, wool_box, m["winter"])

    # the neck comes out of the torso's front, at its top
    nw, nh, nd = m["neck"]
    neck_y = lh + th - 2
    pivot = (0, lh + th + top - 2, z0)
    neck = body.add(Part("neck", pivot=pivot))
    for name in ("bare_neck", "wool_neck"):
        w, above, below, before, behind = m[name]
        part = neck.add(Part(name, pivot=pivot, rotation=(NECK_LEAN, 0, 0)))
        part.add(Box(name, (w, above + below, before + behind))).at((-w // 2, pivot[1] - below, z0 - before))
    if m["winter"]["neck"]:
        # upright round the leaning neck
        gw, low, high, fore, aft = m["winter"]["neck"]
        coat = part.add(Part("coat_winter_neck", pivot=pivot, rotation=(-NECK_LEAN, 0, 0)))
        coat.add(Box("coat_winter_neck", (w + gw, nh + 2 + low + high, nd + 2 + fore + aft))).at(
            (-(w + gw) // 2, neck_y - 1 - low, z0 - nd - fore))

    # the head hangs from the neck's top edge, at the poll's underside: tipping down it opens no
    # crack at the nape
    sw, sh, sd = m["skull"]
    head_z = z0 - nd + 1
    head = neck.add(Part("head", pivot=(0, neck_y + sh, head_z)))
    skull = head.add(Box("skull", m["skull"])).at((-sw // 2, neck_y + 1, head_z - sd))
    head.add(Box("muzzle", m["muzzle"])).attach(skull, "front", align=["bottom"])
    wool_head = head.add(Part("wool_head", pivot=head.pivot))
    pw, ph, pd = m["poll"]
    wool_head.add(Box("wool_head", m["poll"])).at((-pw // 2, neck_y + 1 + sh - 1, head_z - sd + 1))
    # wool down the back of the head, under the poll and in the neck at rest: grazing it comes round
    # the skull's back (graze_pose), so between poll and neck there is wool, never the skull's skin
    nape = wool_head.add(Part("wool_nape", pivot=head.pivot))
    nape.add(Box("wool_nape", (sw, 3, 1))).at((-sw // 2, neck_y + sh - 3, head_z))
    # the winter hood: from the poll's underside, a texel in front of the face, so it hangs over
    # the brow just above the eyes
    if m["winter"]["hood"]:
        fw, fh, fd = m["winter"]["hood"]
        coat = wool_head.add(Part("coat_winter_hood", pivot=head.pivot))
        coat.add(Box("coat_winter_hood", (fw, fh, fd))).at((-fw // 2, neck_y + 1 + sh - 1, head_z - sd - 1))

    # ears out of the skull's sides, below the poll, held out sideways
    ew, eh, ed = m["ear"]
    ear = head.add(Part("ear_right"))
    ear.add(Box("ear_right", m["ear"])).at((sw // 2, neck_y + sh - 2, head_z - ed))
    ear.pivot = (sw // 2, neck_y + sh - 2, head_z - ed // 2)
    head.add(mirror(ear))

    if m["horns"]:
        top, back = neck_y + 1 + sh, head_z
        horn = head.add(Part("horn_right", pivot=(sw // 2, top, back - 1)))
        for i, (size, (dx, dy, dz)) in enumerate(HORN):
            horn.add(Box(f"horn_{i + 1}_right", size)).at((sw // 2 + dx, top + dy, back + dz))
        head.add(mirror(horn))

    # a short tail hanging against the rump, out of the wool's back, its top a texel under the wool's
    aw, ah, ad = m["tail"]
    tail = body.add(Part("tail", pivot=(0, lh + th, z1 + back)))
    tail.add(Box("tail", m["tail"])).at((-aw // 2, wool_box.to[1] - 1 - ah, z1 + back))

    # legs: thin columns under the torso's corners, a wool sleeve on each upper part
    inset = m["leg_in"]
    for name, z in (("front", z0 + inset), ("hind", z1 - inset - ld)):
        part = Part(f"{name}_leg_right", pivot=(tw // 2 - lw // 2, lh, z + ld // 2))
        part.add(Box(f"{name}_leg_right", (lw, lh, ld))).at((tw // 2 - lw, 0, z))
        if m["sleeve"]:
            sleeve = part.add(Part(f"wool_{name}_leg_right", pivot=part.pivot))
            sleeve.add(Box(f"wool_{name}_leg_right", (lw + 2, m["sleeve"], ld + 2))).at(
                (tw // 2 - lw - 1, lh - m["sleeve"], z - 1))
        body.add(part)
        body.add(mirror(part))

    walk(mob)
    run(mob)
    breathe(mob)
    sway(mob)
    gestures(mob)
    graze(mob)
    sleep(mob)
    alert(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, form=form, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, form=form, coat=coat))
    return mob


# ---------------------------------------------------------------------------------------------------
# Animations (behaviour.md). Turns: on the head and neck +x lifts the nose; on a part hanging below
# its pivot (legs, tail) +x swings its lower end forward; on an ear held out sideways +y turns the
# right ear's tip forward (the left's back), +z lifts the right ear's tip (lowers the left's).

EARS_LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.1}

# Transverse gallop (behaviour.md, Gait): the hind feet one after the other, then the fore feet.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.3     # seconds a gallop stride: with swing 34, near the plan's 6.9 blocks/s (#253)


def ears(forward=0.0, up=0.0):
    """Both ears turned: forward > 0 swings the tips forward, up > 0 lifts them."""
    return Pose(ear_right=rot(0, forward, up), ear_left=rot(0, -forward, -up))


FEET = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")


def legs(front, hind):
    """Both legs of a pair, mirrored: each is (pitch, (x outward, y, z) of the pivot, scale of the wool sleeve)."""
    pose = Pose()
    for name, (pitch, (x, y, z), sleeve) in (("front", front), ("hind", hind)):
        for side, sign in (("right", 1), ("left", -1)):
            pose = pose | Pose(**{f"{name}_leg_{side}": rot(pitch) + pos(sign * x, y, z),
                                  f"wool_{name}_leg_{side}": scale(sleeve)})
    return pose


def graze_pose(neck, head, chin, slope=46, nose=82, skull=6, sink=1.5):
    """Head down to the grass before the forelegs, one neck from the back to the poll: the neck slopes
    down at `slope` degrees, sinks by `sink` in the chest's front and slides out of it along itself
    until the muzzle is just above the ground, the nose `nose` degrees down. neck, head, chin: their
    pivots and the muzzle's lower front edge at rest, as (y, z); skull: its width, which the nape's
    wool comes round, narrower than the neck so their sides do not flicker."""
    def tipped(point, about, angle):
        a, dy, dz = np.radians(angle), point[0] - about[0], point[1] - about[1]
        return dy * np.cos(a) + dz * np.sin(a)          # its height over `about`, the nose down by angle

    turn = slope + NECK_LEAN
    down = neck[0] + tipped(head, neck, turn) + tipped(chin, head, nose) - 0.4
    slide = (down - sink) / np.tan(np.radians(slope))
    return Pose(neck=rot(-turn) + pos(0, -down, -slide), head=rot(turn - nose),
                wool_nape=scale((skull + 0.6) / skull, 1, 1) + pos(0, 0, -0.6))


def poses(hips=(0, 8, 4), drop=7.0, span=8, sleep=(-20, 2),
          reach=dict(neck=(14, -6), head=(17, -9), chin=(13, -16))):
    """The poses for a model with its hind hips at `hips` (the body kneels about them), lying `drop` texels lower (the
    belly's wool on the ground); span: from the front legs' pivots back to the hind legs'; sleep: the neck's and the
    head's pitch asleep; reach:
    graze_pose's measures."""
    # On the belly, the legs straight forward along the ground: of the forelegs only the hooves look out under the
    # chest (none of the lamb's), the hind legs are under the wool of the flanks, the sleeves pressed flat in it.
    at = 1.2 - hips[1] + drop
    lean = np.degrees(np.arcsin(0.45 * hips[1] / (span + 1)))     # kneeling, the chest this far down
    lying = legs((90, (-0.3, at, 3 if span > 6 else 6.6), 0.45), (90, (0.6, at, 0.5), 0.45)) | Pose(
        body=pos(0, -drop, 0), neck=rot(4), coat_winter_skirt=pos(0, 6, 0),
        coat_winter_fleece=pos(0, 1, 0))    # the winter fleece pressed up a texel by the ground
    neck, head = sleep
    return {
        "grazing": graze_pose(**reach) | ears(0, -12),
        # Front first, as all of them: the forelegs reach forward and the chest sinks, the rump still (or already) high.
        "kneel": legs((55 + lean, (0, 0, 0), 1), (lean, (0, 0, 0), 1)) | Pose(
            body=rot(-lean, about=hips), neck=rot(8), head=rot(lean - 8), coat_winter_skirt=pos(0, 5, 0)),
        "lying": lying,
        # Asleep: the neck stretched low, the chin before the hooves, the ears drooping.
        "sleeping": lying | Pose(neck=rot(neck) + pos(0, -1.5 if span > 6 else -0.5, 0), head=rot(head), coat_winter_neck=pos(0, 1.5 if span > 6 else 0, 0)) | ears(0, -20),
        # Alert: head high, ears swung forward; the stamp lifts the right forefoot and drops it.
        "alert": Pose(neck=rot(14), head=rot(10)) | ears(35, 8),
        "stamp_up": Pose(neck=rot(14), head=rot(10), front_leg_right=rot(22) + pos(0, 1, 0)) | ears(35, 8),
    }


POSES = poses()   # the ewe's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its own hind hips, leg span and belly; the lamb's short neck slopes steeper
    in grazing; asleep the ram's deep throat lies on the ground sooner."""
    _, y, z = mob.part("hind_leg_right").pivot
    span = z - mob.part("front_leg_right").pivot[2]
    names = {p.name for top in mob.parts for p in top.parts()}
    drop = min(c.from_[1] for c in mob.part("wool_body").children if isinstance(c, Box))
    skull, muzzle = (c for c in mob.part("head").children if isinstance(c, Box))
    lamb = "wool_front_leg_right" not in names
    sleep = (-14, 0) if "horn_right" in names else (-22, 2) if lamb else (-20, 2)
    reach = dict(neck=mob.part("neck").pivot[1:], head=mob.part("head").pivot[1:], chin=muzzle.from_[1:],
                 slope=60 if lamb else 46, skull=skull.size[0])
    fitted = poses((0, y, z), drop, span, sleep, reach)
    # the lamb has no wool sleeves and no winter skirt to press flat
    return {name: Pose(**{part: move for part, move in pose.parts.items() if part in names})
            for name, pose in fitted.items()}


def take(anim, part, channel):
    """A part's keyed curves x, y and z, taken out of the clip so that they can be keyed again."""
    keys = sorted((float(t), tuple(v)) for (p, c, t), (v, _) in anim.keys.items() if (p, c) == (part, channel))
    anim.keys = {k: v for k, v in anim.keys.items() if k[:2] != (part, channel)}
    times, values = [t for t, _ in keys], np.array([v for _, v in keys], dtype=float)
    return [Curve(lambda t, a=a: np.interp(t, times, values[:, a])) for a in range(3)]


def calm_body(anim, rounds):
    """gait.walk carries the body on the mean height of the legs, which jerks at every footfall. The body keeps only the
    slow part, `rounds` swings a cycle; the legs take over the rest, so the feet stay where they were."""
    x, y, z = take(anim, "body", "position")
    t = np.linspace(0, anim.length, 241)
    spectrum = np.fft.rfft(y(t)[:-1])
    spectrum[rounds + 1:] = 0
    slow = np.fft.irfft(spectrum, 240)
    level = Curve(lambda s: np.interp(s, t, np.append(slow, slow[0])))
    curve(anim, "body", "position", x=x, y=level, z=z)
    for leg in FEET:
        leg_x, leg_y, leg_z = take(anim, leg, "position")
        curve(anim, leg, "position", x=leg_x, y=leg_y + y - level, z=leg_z)


def walk(mob):
    """Lateral four-beat walk in small quick steps (behaviour.md, Gait): the head nods once a
    stride, the tail swings late and small."""
    anim = mob.animation("walk", 0.8, "loop")
    gait.walk(mob, anim, gait.WALK, swing=20, body=gait.body_motion(roll=1.0, pitch=0.6, heave=0.2, surge=0.2))
    calm_body(anim, 2)
    curve(anim, "head", "rotation", x=wave(1.5, 0.8, -0.1))
    curve(anim, "tail", "rotation", z=wave(5, 0.8, -0.25))


def run(mob):
    """The gallop for fleeing with the flock: head forward and low, ears laid back, the tail a little off the rump."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.2))
    calm_body(anim, 1)
    apart = mob.part("hind_leg_right").pivot[2] - mob.part("front_leg_right").pivot[2]
    aside = 0.4 if apart > 6 else 1.0                   # the lamb's stand closer, so they pass further out
    for side, sign in (("right", 1), ("left", -1)):     # the hind legs pass outside the forelegs, not in one plane
        _, y, z = take(anim, f"hind_leg_{side}", "position")
        # and a texel further forward, so the hooves kick up inside the winter skirt, not through its back
        curve(anim, f"hind_leg_{side}", "position", x=aside * sign, y=y, z=z - 1)
    curve(anim, "neck", "rotation", x=-6 + wave(-1.5, RUN, -0.05))     # one slow nod a stride
    curve(anim, "head", "rotation", x=wave(0.5, RUN, -0.05))
    curve(anim, "ear_right", "rotation", y=-20, z=10)
    curve(anim, "ear_left", "rotation", y=20, z=-10)
    curve(anim, "tail", "rotation", x=-6 + wave(3, RUN, -0.3))


def breathe(mob):
    """Breathing: the torso and the wool over it widen by up to 2.5 %, one breath in 1.5 s (0.3 texel
    on the 12 wide wool); the parts hanging from them keep their size and place."""
    anim = mob.animation("breathe", 1.5, "loop")
    own_scale_with_wool(anim, x=1.0125 + wave(0.0125, 1.5), y=1.004 + wave(0.004, 1.5))


def own_scale_with_wool(anim, x, y):
    """own_scale of the body, but the wool over it swells with it: the body's scale from the
    formulas, and the inverse scale with the position that keeps each pivot in place on every part
    hanging from it except wool_body (as animate.own_scale does for all of them)."""
    body = anim.model.part("body")
    axes = (x, y, lambda t: 1.0)
    call = lambda f, t: f(t) if callable(f) else f
    curve(anim, "body", "scale", *axes)
    for child in (c for c in body.children if isinstance(c, Part) and c.name != "wool_body"):
        arm = np.subtract(child.pivot, body.pivot)
        curve(anim, child.name, "scale", *[lambda t, a=a: 1 / call(a, t) for a in axes])
        curve(anim, child.name, "position", *[lambda t, a=a, d=d: (1 / call(a, t) - 1) * d for a, d in zip(axes, arm)])


def sway(mob):
    """Standing at ease: the head drifts a little to each side and nods."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1.5, 6.0, 0.1), y=wave(4, 6.0))


def flick(at, amount, length):
    """One movement out and back: out in the first third, no rebound."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - at) / length, 0, 1) ** 0.65) ** 2)


def once(span, amount):
    """One slow rise and fall over a loop section, still at both of its ends."""
    return Curve(lambda t: amount * np.sin(np.pi * np.clip((np.asarray(t) - span[0]) / (span[1] - span[0]), 0, 1)) ** 2)


def gestures(mob):
    """An ear flicks up and back once; the short tail swishes to one side and back."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=flick(0.03, -6 * sign, 0.35), z=flick(0.03, 22 * sign, 0.35))
    anim = mob.animation("tail_swish", 0.7, "once")
    curve(anim, "tail", "rotation", z=flick(0.03, 25, 0.64))


CROP = (1.2, 2.6)     # the graze's loop section: one tug at the grass
ASLEEP = (3.4, 6.4)   # the sleep's loop section: one slow breath


def graze(mob):
    """Head down to the grass, one cropping tug (the loop section), up again. Only neck, head and ears move, so it
    plays over the walk."""
    P = fit(mob)
    anim = mob.animation("graze", 3.8, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(1.0, P["grazing"], ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1})
    t.hold(until=CROP[1] + 0.05, lag={})
    t.at(3.7, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=once(CROP, 5))
    t.write()


def sleep(mob):
    """The chest goes down first with the forelegs reaching forward, then the rump, the head last. Asleep on the belly,
    the chin on the ground: one slow breath (the loop section). The head comes up and looks to one side; up again rump
    first, then the front (the card's hurry stretch)."""
    P = fit(mob)
    anim = mob.animation("sleep", 10.2, "once")
    t = Timeline(anim, ground=True, tolerance={"rotation": 0.1, "position": 0.01})
    t.at(0, REST).at(0.9, P["kneel"], lag=EARS_LATE)
    t.at(1.8, P["lying"], lag=EARS_LATE)
    t.hold(until=2.1, lag={})
    t.at(3.1, P["sleeping"], lag=EARS_LATE)
    t.hold(until=ASLEEP[1] + 0.1, lag={})
    t.at(7.5, P["lying"], lag=EARS_LATE)
    t.hold(until=8.4, lag={})
    t.at(9.3, P["kneel"], lag=EARS_LATE)
    t.at(10.1, REST, lag=EARS_LATE)
    t.add("body", "scale", x=once(ASLEEP, 0.02))        # the wool with it
    t.add("head", "rotation", y=flick(7.2, 18, 1.4))
    t.write()


def alert(mob):
    """Freezes at a noise: the head comes up and the ears swing forward, one stamp of the right
    forefoot, then it stands still listening (the loop section, 1.0 to 2.2 s) and relaxes."""
    P = fit(mob)
    anim = mob.animation("alert", 2.9, "once")
    t = Timeline(anim, planted=("hind_leg_right", "hind_leg_left", "front_leg_left"))
    t.at(0, REST).at(0.35, P["alert"], ease="out", lag={"tail": 0.1})
    t.at(0.5, P["stamp_up"], ease="out").at(0.62, P["alert"], ease="in")   # the stamp
    t.hold(until=2.2, lag={})
    t.at(2.8, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05})
    t.write()
