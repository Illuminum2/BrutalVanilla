"""Domestic sheep (Ovis aries): a rework of the vanilla sheep, the ewe as the main model.

Part list (texels, width x height x length; x = right, y = up, z = back):

  body              shorn torso 8 x 6 x 12, its pivot in the middle of the torso
    wool_body       the wool over it, 12 x 9 x 14: +2 on the sides, +2 on top, +1 below and in front
    neck            shorn neck 4 x 4 x 4, out of the torso's front, top
      wool_neck     6 x 6 x 6 around it: the woolly shoulders
      head          pivot at the neck's front top
        skull       6 x 5 x 4
        muzzle      4 x 3 x 3, flush with the skull's underside: the long narrow face
        wool_head   8 x 2 x 4, the woolly poll on top behind the eyes
        ear_right/left   3 x 1 x 2, held out sideways below the poll
    wool_scruff     6 x 4 x 4, a hidden filler in the chest's wool behind the neck (animation stage)
    tail            2 x 5 x 1, a short (docked) tail hanging against the rump
    front_leg_right/left, hind_leg_right/left   2 x 8 x 2, thin bare legs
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
    coat_winter_neck      in wool_neck: 8 x 10 x 8, up behind the head and a texel in front of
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
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, pos, rot, scale, twitch, wave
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
    neck_wool=(2, 2, 2),    # the woolly neck beyond the bare neck: width, height, depth
    horns=False,
    # Coat winter: the fleece beyond the wool (sides, top, bottom, front, back); the skirt hanging
    # under it (in from its sides, height); the woolly neck beyond the neck's wool (wider, lower,
    # higher, forward, longer behind); the hood (w, h, d)
    winter=dict(fleece=(2, 3, 1, 3, 2), skirt=(0, 5), neck=(2, 1, 3, 1, 1), hood=(10, 4, 6)),
)

# The ram (form male): the ewe's body (the game scales his larger size), a heavier woolly neck,
# 8 wide instead of 6, and lateral spiral horns curling back, down and forward round the ears.
RAM = dict(EWE, neck_wool=(4, 2, 2), horns=True,
           # in winter the wool covers the back and top of his head as on the ewe, and the horns
           # stick out of it at the sides: the fleece 2 in front of the wool, so the curls' down
           # pieces stand half out of it; the neck's wool 10 wide and the hood 10 wide, so the base
           # and the tip of each curl stick out a texel; fleece, neck and hood each end clear of the
           # horns' faces (fleece top 21 over the base's 20, neck 19, hood 22)
           winter=dict(EWE["winter"], fleece=(2, 5, 1, 2, 2), neck=(2, 1, 2, 1, 1), hood=(10, 5, 6)))

# The lamb (form young): a smaller, shorter body on legs as long as the ewe's, so they look long;
# a larger head against the body; short tight wool, a texel all round and no sleeves on the legs.
LAMB = dict(EWE, torso=(6, 4, 8), wool=(1, 1, 1, 1, 1), neck=(2, 3, 3), skull=(4, 4, 3),
            muzzle=(2, 2, 2), poll=(6, 2, 3), ear=(2, 1, 1), tail=(2, 3, 1), sleeve=0,
            winter=dict(fleece=(1, 1, 0, 1, 1), skirt=(0, 4), neck=(2, 1, 3, 1, 1), hood=(8, 4, 5)))

BODY = {None: EWE, "male": RAM, "young": LAMB}

KNEE = 4    # height of the knee and hock joints, at the wool sleeves' lower edge (#346)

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
    # its pivot deep in the chest, so the muzzle reaches the ground when grazing (about 12 texels)
    neck = body.add(Part("neck", pivot=(0, neck_y, z0 + 2)))
    neck_box = neck.add(Box("neck", m["neck"])).at((-nw // 2, neck_y, z0 - nd + 1))
    wool_neck = neck.add(Part("wool_neck", pivot=neck.pivot))
    # one texel deeper than the neck at the back, so the shorn neck's back face never shares a plane
    # with it when the neck swings down (note 6)
    dw, dh, dd = m["neck_wool"]
    wool_neck.add(Box("wool_neck", (nw + dw, nh + dh, nd + dd))).at((-nw // 2 - dw // 2, neck_y - dh // 2, z0 - nd))
    if m["winter"]["neck"]:
        gw, low, high, fore, aft = m["winter"]["neck"]
        coat = wool_neck.add(Part("coat_winter_neck", pivot=neck.pivot))
        coat.add(Box("coat_winter_neck", (nw + dw + gw, nh + dh + low + high, nd + dd + fore + aft))).at(
            (-nw // 2 - dw // 2 - gw // 2, neck_y - dh // 2 - low, z0 - nd - fore))

    # A hidden filler of wool in the chest's front, behind the woolly neck (docs/mobs/animating.md,
    # clips and gaps): buried at rest, it turns about half as far as the neck when the head goes down
    # (graze, sleep), so the wool runs on from the chest to the lowered neck instead of a step (note 6).
    scruff = body.add(Part("wool_scruff", pivot=(0, neck_y, z0 + 3)))
    # its top a texel below the bare neck's, so the two never share a plane (match_flush gave it the
    # neck's skin there, note 9)
    scruff.add(Box("wool_scruff", (nw + 2, nh, 4))).at((-nw // 2 - 1, neck_y - 1, z0 - front))

    # the head at the neck's front top
    sw, sh, sd = m["skull"]
    head_z = z0 - nd + 1
    head = neck.add(Part("head", pivot=(0, neck_y + nh - 1, head_z)))
    skull = head.add(Box("skull", m["skull"])).at((-sw // 2, neck_y + 1, head_z - sd))
    head.add(Box("muzzle", m["muzzle"])).attach(skull, "front", align=["bottom"])
    wool_head = head.add(Part("wool_head", pivot=head.pivot))
    pw, ph, pd = m["poll"]
    wool_head.add(Box("wool_head", m["poll"])).at((-pw // 2, neck_y + 1 + sh - 1, head_z - sd + 1))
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

    # a short tail hanging against the rump, out of the wool's back
    aw, ah, ad = m["tail"]
    tail = body.add(Part("tail", pivot=(0, lh + th, z1 + back)))
    tail.add(Box("tail", m["tail"])).at((-aw // 2, lh + th - ah + 1, z1 + back))

    # legs: thin columns under the torso's corners, a wool sleeve on each upper part. Each splits at
    # the knee (front) or hock (hind), KNEE texels up, at the sleeve's lower edge, into the leg above
    # and a shin below that bends for lying down and getting up (#346). The shin reaches a texel up
    # into the leg, so the joint shows no gap when it bends.
    inset = m["leg_in"]
    for name, z in (("front", z0 + inset), ("hind", z1 - inset - ld)):
        part = Part(f"{name}_leg_right", pivot=(tw // 2 - lw // 2, lh, z + ld // 2))
        part.add(Box(f"{name}_leg_right", (lw, lh - KNEE, ld))).at((tw // 2 - lw, KNEE, z))
        shin = part.add(Part(f"{name}_shin_right", pivot=(tw // 2 - lw // 2, KNEE, z + ld // 2)))
        shin.add(Box(f"{name}_shin_right", (lw, KNEE + 1, ld))).at((tw // 2 - lw, 0, z))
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

EARS_LATE = {"ear_right": 0.08, "ear_left": 0.08, "tail": 0.12}

# Transverse gallop (behaviour.md, Gait): the hind feet one after the other, then the fore feet.
GALLOP = {"hind_left": (0.0, 0.28), "hind_right": (0.1, 0.28), "fore_left": (0.45, 0.28), "fore_right": (0.55, 0.28)}
RUN = 0.3     # seconds a gallop stride: with swing 34, near the plan's 6.9 blocks/s (#253)


def ears(forward=0.0, up=0.0):
    """Both ears turned: forward > 0 swings the tips forward, up > 0 lifts them."""
    return Pose(ear_right=rot(0, forward, up), ear_left=rot(0, -forward, -up))


# The bent legs (#346): (leg, shin) pitch in degrees, +x swinging the lower end forward; the shin's
# is relative to the leg above it. *_AT moves both legs' pivots (x outward, y, z) in texels.
KNEEL_TIP = 22                  # the body's tip about the hind hips that brings the knees down
# Lying, the folded legs are drawn in under the body, so neither knees nor hocks come through the short
# wool; the tenth of a texel inwards keeps them off the shorn torso's side faces.
LIE_FRONT, LIE_FRONT_AT = (80, -165), (-0.1, 1.7, 2.2)
LIE_HIND, LIE_HIND_AT = (-70, 160), (-0.1, 2.3, -2)
LIE_BARE = (-0.65, -0.9, 0)     # front and hind legs lower without wool sleeves (the lamb)


def legs(front=None, hind=None, front_at=(0, 0, 0), hind_at=(0, 0, 0)):
    """Both legs of a pair, mirrored: each pair (leg, shin) pitches, *_at moves the pivots."""
    pose = Pose()
    for name, angles, (x, y, z) in (("front", front, front_at), ("hind", hind, hind_at)):
        if angles is None:
            continue
        leg, shin = angles
        for side, sign in (("right", 1), ("left", -1)):
            pose = pose | Pose(**{f"{name}_leg_{side}": rot(leg) + pos(sign * x, y, z),
                                  f"{name}_shin_{side}": rot(shin)})
    return pose


def poses(hips=(0, 8, 4), drop=7.0, turn=-55, hood=True, span=8, sleeves=True):
    """The poses for a model with its hind hips at `hips` (the body kneels about them), lying
    `drop` texels lower (the folded legs or their wool sleeves on the ground), the head turned
    `turn` degrees back along the flank asleep; hood: the model has the winter coat's hood and neck
    wool; span: from the front legs' pivots back to the hind legs'; sleeves: the legs have wool
    sleeves. Every form has the ewe's legs, 8 long, so the other offsets fit them all."""
    # Kneeling (#346): the body tips about the hind hips until the knees reach the ground; the
    # forearms stand upright on them and the shins lie back along the ground, the hind legs stay
    # upright. A short body (the lamb's) cannot tip far enough: it sinks the rest of the way, the
    # hocks bending to let it down.
    tip = KNEEL_TIP
    sink = max(0.0, KNEE - 1 - span * np.sin(np.radians(tip)))      # the knee's centre a texel up
    hock = np.degrees(np.arccos((hips[1] - sink) / hips[1]))
    # Bending the knees: the body tips 8 degrees, the forearms 10 forward, and the shins fold back
    # just so far that the hooves stay on the ground (each box 2 thick, so its corner counts).
    room = hips[1] - span * np.sin(np.radians(8)) - (hips[1] - KNEE) * np.cos(np.radians(10))
    fold = np.linspace(0, 90, 901)
    bend = -10 - fold[np.argmin(abs(KNEE * np.cos(np.radians(fold)) + np.sin(np.radians(fold)) - room))]
    kneel = legs(front=(tip, -90), hind=(tip - hock, 2 * hock)) | Pose(
        body=rot(-tip, about=hips) + pos(0, -sink, 0), neck=rot(14), head=rot(4), coat_winter_skirt=pos(0, 5, 0))
    # Lying: the belly's wool on the ground; the forearms lie forward under the chest, the
    # shins folded back beneath them; the hind legs fold at the hock, the cannons lying forward
    # under the flank. All four stay inside the body's wool.
    # Without sleeves the folded legs lie a little lower, on the ground themselves.
    bare = (0, 0, 0) if sleeves else LIE_BARE
    lying = legs(front=LIE_FRONT, hind=LIE_HIND, front_at=np.add(LIE_FRONT_AT, (0, bare[0], 0)),
                 hind_at=np.add(LIE_HIND_AT, (0, bare[1], 0))) | Pose(
        body=pos(0, -drop, 0), neck=rot(6), coat_winter_skirt=pos(0, 6, 0),
        coat_winter_fleece=pos(0, 1, 0))    # the winter fleece pressed up a texel by the ground
    return {
        # Graze: the neck swings down from deep in the chest, the head tips further so the muzzle
        # crops at the ground (behaviour.md); the ears hang a little.
        "grazing": Pose(neck=rot(-55) + pos(0, -2, -1.5), head=rot(-32), wool_scruff=rot(-42) + pos(0, -1, -1)) | ears(0, -12),
        "look_down": Pose(neck=rot(-12), head=rot(-8), wool_scruff=rot(-6)),
        "knees_bend": Pose(neck=rot(-12), head=rot(-8), wool_scruff=rot(-6), body=rot(-8, about=hips), coat_winter_skirt=pos(0, 2.5, 0))
                      | legs(front=(8 + 10, bend), hind=(8, 0)),
        "kneel": kneel,
        # the hind end on the way down: the hocks bend, the body still tipped, a little lower
        "hocks": Pose(body=rot(-12, about=hips) + pos(0, -2.5, 0)) | legs(front=(30, -110), hind=(-30, 75)),
        "lying": lying,
        # Asleep: the head low and turned back along the right flank, the ears drooping. In the
        # winter coat the head goes into the fleece: the neck's wool and the hood shrink into it,
        # so they do not stand out across the back.
        "sleeping": lying | Pose(neck=rot(-10, -70, 0), head=rot(-12, turn, 0), wool_scruff=rot(-5, -35, 0))
                    | (Pose(coat_winter_neck=scale(0.6), coat_winter_hood=scale(0.3)) if hood else Pose())
                    | ears(-10, -25),
        # getting up, the hind end already up: the right foreleg steps forward onto its foot,
        # the left still on its knee
        "front_up": Pose(body=rot(-11, about=hips), neck=rot(8), front_leg_right=rot(16), front_shin_right=rot(-5),
                         front_leg_left=rot(24), front_shin_left=rot(-60), coat_winter_skirt=pos(0, 3, 0)) | legs(hind=(11, 0)),
        # Alert: head high, ears swung forward; the stamp lifts the right forefoot and drops it.
        "alert": Pose(neck=rot(14), head=rot(10)) | ears(35, 8),
        "stamp_up": Pose(neck=rot(14), head=rot(10), front_leg_right=rot(22) + pos(0, 1, 0)) | ears(35, 8),
    }


POSES = poses()   # the ewe's, for preview --pose and measure --pose


def fit(mob):
    """The poses for the model being built: its own hind hips, leg span and belly; the lamb, without
    wool sleeves, folds its bare legs lower; the ram turns his head less far back asleep, so the
    horns rest against the fleece instead of in it, and has no winter hood."""
    _, y, z = mob.part("hind_leg_right").pivot
    span = z - mob.part("front_leg_right").pivot[2]
    names = {p.name for top in mob.parts for p in top.parts()}
    # lying, the belly's wool rests on the ground (#346)
    drop = min(c.from_[1] for c in mob.part("wool_body").children if isinstance(c, Box))
    turn = -15 if "horn_right" in names else -55
    return poses((0, y, z), drop, turn, hood="coat_winter_hood" in names, span=span,
                 sleeves="wool_front_leg_right" in names)


def walk(mob):
    """Lateral four-beat walk in small quick steps (behaviour.md, Gait): the head nods a little after
    each forefoot, the tail swings late and small."""
    anim = mob.animation("walk", 0.8, "loop")
    gait.walk(mob, anim, gait.WALK, swing=20, body=gait.body_motion(roll=1.0, pitch=0.6, heave=0.2, surge=0.2))
    curve(anim, "head", "rotation", x=wave(2.5, 0.4, -0.1))
    curve(anim, "tail", "rotation", z=wave(5, 0.8, -0.25))


def run(mob):
    """The gallop for fleeing with the flock: head forward and low, ears laid back, the tail up."""
    anim = mob.animation("run", RUN, "loop")
    gait.walk(mob, anim, GALLOP, swing=34, body=gait.body_motion(heave=0.2))
    curve(anim, "neck", "rotation", x=-6 + wave(-3, RUN / 2, -0.05))
    curve(anim, "head", "rotation", x=wave(-2, RUN / 2, -0.1))
    curve(anim, "ear_right", "rotation", y=-35 + wave(4, RUN / 2, -0.2), z=10)
    curve(anim, "ear_left", "rotation", y=35 - wave(4, RUN / 2, -0.22), z=-10)
    curve(anim, "tail", "rotation", x=-25 + wave(6, RUN / 2, -0.3))


def breathe(mob):
    """Breathing: the torso and the wool over it widen by up to 2.5 %, one breath in 1.5 s (0.3 texel
    on the 12 wide wool); the parts hanging from them keep their size and place."""
    anim = mob.animation("breathe", 3.0, "loop")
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
    curve(anim, "head", "rotation", x=wave(1.5, 3.0, 0.1), y=wave(4, 6.0) + wave(1.2, 1.5, 0.3))


def gestures(mob):
    """An ear flicks back and out; the short tail swishes to one side, back, and a little to the other."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", y=twitch(0.05, -20 * sign), z=twitch(0.05, 10 * sign))
    anim = mob.animation("tail_swish", 1.4, "once")
    curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))


def graze(mob):
    """Head down to the grass, quick cropping tugs and chewing (the loop section, 0.95 to 2.95 s:
    four tugs), up again. Only neck, head and ears move, so it plays over the walk."""
    P = fit(mob)
    anim = mob.animation("graze", 3.7, "once")
    t = Timeline(anim, tolerance={"rotation": 0.15})
    t.at(0, REST).at(0.8, P["grazing"], ease="in_out", lag={"ear_right": 0.1, "ear_left": 0.1, "wool_scruff": 0.05})
    t.hold(until=3.0, lag={})
    t.at(3.6, REST, ease="in_out", lag={"ear_right": 0.05, "ear_left": 0.05})
    cropping = (0.8, 3.1)
    t.add("head", "rotation", x=between(wave(3, 0.5), *cropping))       # a tug at the grass and a chew
    t.write()


def lie_down(t, start, P):
    """Lying down as cattle do: a look at the spot, down onto the knees, then the hind end."""
    t.at(start + 0.3, P["look_down"], lag={})
    t.at(start + 0.6, P["knees_bend"], lag={})
    t.at(start + 1.1, P["kneel"], ease="in", lag=EARS_LATE)     # drops onto the knees
    t.hold(until=start + 1.3, lag={})
    t.at(start + 1.5, P["kneel"] | P["hocks"], lag={})
    t.at(start + 2.0, P["lying"], ease="in", lag=EARS_LATE)     # the hind end sinks
    return start + 2.0


def get_up(t, start, P):
    """Getting up hind end first, then the forelegs one after the other; returns when it stands."""
    t.at(start + 0.8, P["kneel"] | P["hocks"], ease="in_out", lag=EARS_LATE)
    t.at(start + 1.2, P["kneel"], ease="in_out")
    t.hold(until=start + 1.4, lag={})
    t.at(start + 2.1, P["front_up"], ease="in_out", lag={**EARS_LATE, "front_leg_right": 0.15, "front_leg_left": 0.2})
    t.at(start + 2.6, REST, ease="in_out", lag={"front_leg_left": 0.15})
    return start + 2.8


def sleep(mob):
    """Lies down forelegs first, sleeps on its folded legs with the head turned back along the flank
    (the loop section, 3.2 to 9.2 s: two slow breaths), wakes and lifts the head, gets up hind end
    first (the hurry stretch) and shakes its head and ears."""
    P = fit(mob)
    anim = mob.animation("sleep", 15.0, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST)
    lying = lie_down(t, 0, P)
    t.at(lying + 0.8, P["sleeping"], lag=EARS_LATE)
    t.hold(until=9.6, lag={})                                            # asleep
    t.at(10.4, P["lying"] | Pose(head=rot(6)), lag=EARS_LATE)       # wakes, the head comes round and up
    t.hold(until=11.0, lag={})
    up = get_up(t, 11.0, P)                                                  # stands at 13.8
    t.hold(until=15.0, lag={})
    t.add("body", "scale", x=between(wave(0.015, 3.0), 3.05, 9.35))   # slow breathing, 3 s a breath; the wool with it
    decay = lambda s: np.clip(1 - (s - up) / 0.9, 0, 1)
    for part, amount, delay in (("head", 14, 0.0), ("ear_right", 18, 0.06), ("ear_left", 18, 0.06)):
        shake = wave(amount, 0.2, -delay / 0.2)
        t.add(part, "rotation", z=between(lambda s, f=shake: f(s) * decay(s), up, up + 1.1, fade=0.1))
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
