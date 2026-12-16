"""The sand cat (the main model, an adult): started from the domestic cat's build script (branch
mob/domestic_cat, its SIZES table) and changed where the sand cat differs: lower on shorter legs, a
flat broad head, large ears set low and wide, a shorter tail carried low. Every measure is a name in
SIZES, so the kitten (the form young) changes numbers, not code.

Size (concept, note 1: about twice life, as the domestic cat, and a little smaller than it): a real
sand cat is 39 to 52 cm nose to rump and 24 to 36 cm at the shoulder, a domestic cat 46 and 25; here
the back is at 7 texels (0.44 block) against the domestic cat's 8, nose to rump 12 (0.75 block)
against 13, the body 4 wide as the domestic cat's.
The closest mobs: the domestic cat (back 8, chest and rump 4x4x5, 13 boxes) and our lynx (back 13).

Part list (texels, w x h x l):
  body                    pivot at the waist
    chest       4x4x5     y 3..7; the front legs and the head hang from it
    head                  pivot at the neck, inside the chest's front
      skull     6x3x4     y 5..8, 1 into the chest; as wide as the domestic cat's but a texel lower:
                          the flat, broad skull
      muzzle    2x2x1     the short nose and mouth, at the bottom middle of the face, between the eyes
      ruff_right/left 2x2x0 a flat cheek tuft standing out from each side of the skull near the
                          front, angled 40 deg back (texture, note 7: a cuter, broader face)
      ear_right/left 3x3x1 on the skull's top, reaching 1 past its side, tipped 25 deg outwards
                          about their bottom inner edge, so the outer corner of the base comes down
                          beside the skull: the large, broad ears set low and wide (10 across the tips)
        tuft_right/left 1x1x0 a flat tuft on the ear's outer top corner, sharpening the ear (the
                          contributor's decision: real sand cats have none; behaviour.md)
    rump                  pivot at the waist
      rump      4x4x4     y 3..7, 1 into the chest
      hind_leg_right/left 2x4x2, flush with the rump's sides and back
      tail                1x1x3 from the rump's top back edge, hanging 50 deg
        tail_mid  1x1x2   10 deg back up
          tail_tip 1x1x2  10 deg further up: carried low, nearly straight
    front_leg_right/left  2x4x2, flush with the chest's sides and front
  17 boxes: the domestic cat's 13, the two ear tufts and the two cheek ruffs.

Proportion sheet (against the body length 8, chest and rump with their 1 overlap):
  head 4 + muzzle 1 = 5 long = 0.63 of the body (domestic cat 0.56); 6 wide on the 4-wide body
  (1.5), 3 high against the domestic cat's 4: wider than high, 2.0 against 1.5
  legs 3 below the body = 0.38 of it (domestic cat 0.44): the belly near the ground
  tail 7 long = 0.88 of the body (a real sand cat's tail is 0.6 of its head and body; domestic 1.0)
  back 7, head top 8, ear tips 10.7; 17 long with the tail, 10 wide across the ears

Signature features: the flat head wider than high with the ears sticking out low to the sides, the
low body on short legs, the tail held low; the pale fur, faint leg bands, ringed tail and furred
soles are painted.

Face (front of the skull, 6 wide x 3 high, top row first; E eye, M muzzle in front of the face):
      . . . . . .     y 7   the ears' bases at the top corners, outside this face
      . E M M E .     y 6   eyes 1 wide, 2 apart, x -2..-1 and 1..2 (texture, note 8)
      . . M M . .     y 5   muzzle 2 wide, centred, rows y 5..6, sticking out 1; the cheeks beside it
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


SIZES = {
    "chest": (4, 4, 5),       # w, h, l
    "rump": (4, 4, 4),
    "belly": 3,               # height of the body's underside: the legs show this much
    "skull": (6, 3, 4),
    "head_raise": 2,          # the skull's bottom sits this far above the body's bottom
    "muzzle": (2, 2, 1),
    "ruff": (2, 2, 0),        # the cheek tufts' plane (texture, note 7)
    "ruff_back": 40,          # degrees the cheek tufts are swept back
    "ear": (3, 3, 1),
    "tuft": (1, 1, 0),       # a flat tuft on each ear's outer top corner (texture, notes 4 and 5)
    "ear_back": 1,            # the ears stand this far behind the face
    "ear_out": 25,            # degrees the ears tip outwards at rest
    "ear_over": 1,            # texels each ear's base reaches out past the side of the skull
    "front_leg": (2, 2),      # w, l; the height follows from the belly
    "hind_leg": (2, 2),
    "tail": (("tail", 3, 50), ("tail_mid", 2, -10), ("tail_tip", 2, -10)),   # name, length, bend
    # the angles of the poses that depend on the proportions (poses()): sitting, the chest up and the
    # rump back so its end rests on the ground; the sitting tail round the right side, per section;
    # the head's tilt down to the food
    "sit": (40, -15),
    "sit_tail": ((-20, 120, 0), (20, 30, 0), (20, 60, 0)),
    "feed_head": -40,
}
# The kitten of about two months (the form young): about half the adult's size, the back 4 high against
# 7 and the body 5 long against 8, 2 wide on legs 1 wide; a large head for it (4 wide, twice the body's
# width against 1.5, and 3 high, rounder than the adult's flat one), large ears (2x2 on the 4-wide
# head), short legs (2 below the body) and a short tail (4 against 7). Its darker, clearer markings are
# painted (texture.paint(young=True)).
KITTEN = {**SIZES, **dict(chest=(2, 2, 3), rump=(2, 2, 3), belly=2, skull=(4, 3, 3), head_raise=1,
                          muzzle=(2, 1, 1), ruff=(1, 1, 0), ear=(2, 2, 1), front_leg=(1, 1), hind_leg=(1, 1),
                          tail=(("tail", 2, 50), ("tail_mid", 1, -10), ("tail_tip", 1, -10)),
                          # its short legs: sits less upright with the tail straighter, dips its head less
                          sit=(35, -15), sit_tail=((-20, 120, 0), (0, 0, 0), (0, 60, 0)), feed_head=-25)}
FORMS = {None: SIZES, "young": KITTEN}


# The walk (behaviour.md, Gait): lateral sequence, each foot down 62 % of the cycle.
SAND_WALK = {"hind_left": (0.0, 0.62), "fore_left": (0.25, 0.62), "hind_right": (0.5, 0.62), "fore_right": (0.75, 0.62)}
# The run, a half-bound gallop as the domestic cat's: the hind feet land close together and push off,
# a flight, then the fore feet one after the other; it begins with the left hind foot like the walk.
# Swing, duty and cycle set for the plan speed of 7.3 blocks/s (#253): the stride over the cycle.
GALLOP = {"hind_left": (0.0, 0.22), "hind_right": (0.06, 0.22), "fore_left": (0.45, 0.22), "fore_right": (0.55, 0.22)}
WALK = 0.8         # seconds per walk cycle: quicker steps than the domestic cat's 1.0
RUN = 0.186        # seconds per gallop cycle
RUN_SWING = 34     # hip angle each way in the gallop
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
HIND = ("hind_leg_right", "hind_leg_left")
STILL = {"rotation": 0.1, "position": 0.01}   # tighter key fits for the far poses, so planted feet stay put
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08, "tail_mid": 0.13, "tail_tip": 0.18}   # passive parts arrive later
TAKEOFF, TOUCHDOWN = 1.9, 2.3   # the pounce's flight, seconds


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


# The ears laid back and out (the ears rest tipped 25 deg outwards; these turn them further): flat
# against the threat in the attack and the run, flatter still when hiding.
EARS_BACK = {"ear_right": rot(30, 0, -10), "ear_left": rot(30, 0, 10)}
EARS_FLAT = {"ear_right": rot(35, 0, -35), "ear_left": rot(35, 0, 35)}
EARS_FORWARD = {"ear_right": rot(-15, -10, 0), "ear_left": rot(-15, 10, 0)}


def scale_of(mob):
    """The form's size against the adult's, by the legs: offsets in texels are multiplied by it."""
    return mob.part("front_leg_right").pivot[1] / (SIZES["belly"] + 1)


def poses(mob, s):
    """Every pose of the animations, from the form's own measures: the points they turn about are the
    form's hips and waist, the offsets in texels are scaled by its size (scale_of), the angles are the
    same for every form."""
    k = scale_of(mob)
    belly = mob.part("front_leg_right").pivot[1] - 1
    front = (0, *mob.part("front_leg_right").pivot[1:])     # the front hips
    hind = (0, *mob.part("hind_leg_right").pivot[1:])       # the hind hips
    waist = mob.part("rump").pivot

    # The tail's carriage, by section from the rest (hanging 50 degrees, nearly straight): low and level
    # behind, walking and stalking; streaming out behind, running; flat on the ground, hiding.
    TAIL_LOW = Pose(tail=rot(-25), tail_mid=rot(5), tail_tip=rot(5))
    TAIL_OUT = Pose(tail=rot(-45), tail_mid=rot(5), tail_tip=rot(10))
    TAIL_FLAT = Pose(tail=rot(-25), tail_mid=rot(5), tail_tip=rot(5))

    # Listening (animated, note 10): crouched low on drawn-up legs, the head low and stretched forward,
    # level rather than nose down, the ears pricked forward; then the head turns and tilts towards a sound
    # on one side, the ears' openings turned to it ahead of the head, and to the other side.
    low = Pose(body=pos(0, -1.2 * k, 0.3 * k)) | TAIL_LOW | legs(pos(0, 1.2 * k, 0), pos(0, 1.2 * k, 0))
    LISTENING = low | Pose(head=rot(-6) + pos(0, -0.6 * k, -0.4 * k), **EARS_FORWARD)
    LISTEN_RIGHT = low | Pose(head=rot(-6, -20, 10) + pos(0, -0.6 * k, -0.4 * k),
                              ear_right=rot(-15, -30, 0), ear_left=rot(-15, -10, 0))
    LISTEN_LEFT = LISTEN_RIGHT.mirrored()

    # Digging: the front low over the hole, the head down and turned a little to watch it, the ears a
    # little back against the sand; the forepaws scrape in turn (a formula in dig()).
    DIGGING = (Pose(body=rot(-10, about=hind) + pos(0, -0.5 * k, 0), head=rot(-30, 8, 0) + pos(0, -0.4 * k, -0.2 * k),
                    ear_right=rot(15, 0, -5), ear_left=rot(15, 0, 5)) | TAIL_LOW | legs(rot(20)))

    # Hiding: pressed flat on the belly, the legs folded under out of sight, the chin on the ground, the
    # ears flat out to the sides, the tail flat along the ground.
    HIDING = (Pose(body=pos(0, -belly, 0), head=rot(-6) + pos(0, -1.0 * k, -0.2 * k), **EARS_FLAT)
              | TAIL_FLAT | legs(rot(-90), rot(90)))

    # Sitting (for grooming): the chest tips up about the front hips (the front legs counter it and stay
    # upright), the rump bends back a little at the waist so its back end rests on the ground, the hind
    # legs fold forward under the haunch, the head comes back level; the tail curls round to the right.
    sit_body, sit_rump = s["sit"]
    tail, tail_mid, tail_tip = (rot(*angles) for angles in s["sit_tail"])
    SITTING = (Pose(body=rot(sit_body, about=front), rump=rot(sit_rump), head=rot(-sit_body),
                    tail=tail, tail_mid=tail_mid, tail_tip=tail_tip)
               | legs(rot(-sit_body), rot(90 - sit_body - sit_rump)))

    # Grooming, sitting: the right forepaw comes up to the mouth and the head bends to lick it, then the
    # paw wipes up over the cheek and ear with the head turned into it.
    LICK = SITTING | Pose(front_leg_right=rot(65, 0, 10), head=rot(-20, 10, 0) + pos(0, -0.5 * k, 0))
    WIPE = SITTING | Pose(front_leg_right=rot(100, 0, -10), head=rot(-15, 30, -20) + pos(0, -0.5 * k, 0),
                          ear_right=rot(20, 0, -10))

    # Sleep: lies down through the sit into a loaf, then curls up: the rump bends round at the waist, the
    # head turns back to meet it, the tail wraps round the outside to the nose.
    LOOK_DOWN = Pose(head=rot(-14))
    LOAF = (Pose(body=pos(0, -belly, 0), head=rot(-4)) | TAIL_FLAT | legs(rot(-90), rot(90)))
    CURLED = LOAF | Pose(rump=rot(0, 55, 0), head=rot(-20, -70, 0), ear_right=rot(15, 0, -8),
                         ear_left=rot(15, 0, 8), tail=rot(-30, 90, 0), tail_mid=rot(10, 20, 0), tail_tip=rot(10, 40, 0))
    STRETCH = (Pose(body=rot(-14, about=hind), head=rot(10)) | TAIL_LOW | legs(rot(78), rot(14)))
    YAWN = Pose(head=rot(25), ear_right=rot(25, 0, -10), ear_left=rot(25, 0, 10))

    # Crouch: the body sinks on the legs (the rigid legs drawn up into it read as bent knees), the head low
    # and level, the ears forward, the tail low behind. The start of the pounce.
    CROUCH = (Pose(body=pos(0, -1.5 * k, 0.5 * k), head=rot(4) + pos(0, -0.6 * k, -0.3 * k), **EARS_FORWARD)
              | TAIL_LOW | legs(pos(0, 1.5 * k, 0), pos(0, 1.5 * k, 0)))
    # The pounce: push off with the hind legs straight back and the forelegs reaching, fly, land on the
    # forepaws nose down. The game moves the mob; the clip only lifts it in the arc.
    LEAP = Pose(body=rot(18, about=hind), head=rot(-14), **EARS_BACK) | TAIL_OUT | legs(rot(55), rot(-35))
    AIR = Pose(body=rot(4, about=waist), head=rot(-6)) | TAIL_OUT | legs(rot(50), rot(-40))
    REACH = Pose(body=rot(-10, about=waist), head=rot(6)) | TAIL_LOW | legs(rot(35), rot(-30))
    LAND = Pose(body=rot(-10, about=front), head=rot(-6)) | TAIL_LOW | legs(rot(10), rot(-12))

    # Attack: the front rises a little as the right forepaw lifts, then dips as it swats down and the head
    # bites; the ears laid back.
    RAISE = Pose(body=rot(6, about=hind), front_leg_right=rot(75, 0, -10), head=rot(6) + pos(0, 0.3 * k, 0.4 * k),
                 **EARS_BACK)
    SWAT = Pose(body=rot(-6, about=hind), front_leg_right=rot(32, 0, 5), head=rot(-16) + pos(0, -0.4 * k, -0.8 * k),
                **EARS_BACK)

    # Eating, crouched over the prey: the front low, the head down at it, the ears a little back.
    FEEDING = (Pose(body=pos(0, -1.0 * k, 0) + rot(-6, about=hind), head=rot(s["feed_head"]) + pos(0, -0.6 * k, -0.6 * k),
                    ear_right=rot(8), ear_left=rot(8)) | legs(pos(0, 1.0 * k, 0), pos(0, 1.0 * k, 0)))

    return {"listening": LISTENING, "listen_right": LISTEN_RIGHT, "listen_left": LISTEN_LEFT, "digging": DIGGING, "hiding": HIDING, "sitting": SITTING, "lick": LICK,
            "wipe": WIPE, "loaf": LOAF, "curled": CURLED, "stretch": STRETCH, "yawn": YAWN, "crouch": CROUCH,
            "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND, "raise": RAISE, "swat": SWAT,
            "feeding": FEEDING, "look_down": LOOK_DOWN, "tail_low": TAIL_LOW, "tail_out": TAIL_OUT}


def _hip(box):
    """The middle of a leg's top; where the leg is an odd number of texels wide or long, half a texel
    towards the mob's middle and the front, as pivots are whole texels."""
    return (box.from_[0] + box.size[0] // 2, box.to[1], box.from_[2] + box.size[2] // 2)


def body(s):
    """The form's parts and boxes, from its sizes; no animations or textures."""
    mob = Model("sand_cat")

    chest_w, chest_h, chest_l = s["chest"]
    belly = s["belly"]
    back = belly + chest_h
    body = mob.add(Part("body", pivot=(0, belly + chest_h // 2, 0)))
    chest = body.add(Box("chest", s["chest"])).at((-chest_w // 2, belly, -chest_l + 1))

    head = body.add(Part("head"))
    skull = head.add(Box("skull", s["skull"])).attach(chest, "front", align=["bottom"], inset=1,
                                                      offset={"top": s["head_raise"]})
    head.pivot = (0, back - 1, chest.from_[2])   # the neck: at the chest's front face, a texel below the back
    head.add(Box("muzzle", s["muzzle"])).attach(skull, "front", align=["bottom"])
    # The cheek tuft stands out from the skull's side a texel behind the face, its outer edge swept
    # back about its inner edge (+y turns the right side forwards, so the right tuft takes a negative yaw).
    ruff = head.add(Part("ruff_right", rotation=(0, -s["ruff_back"], 0)))
    ruff_box = ruff.add(Box("ruff_right", s["ruff"])).attach(skull, "right", align=["bottom", "front"],
                                                             offset={"back": 1})
    ruff.pivot = (ruff_box.from_[0], ruff_box.from_[1], ruff_box.from_[2])
    head.add(mirror(ruff))
    # The ear tips outwards about its bottom inner edge (+z lifts the right side, so the right ear
    # takes a negative roll); its outer bottom corner sinks into the side of the skull.
    ear = head.add(Part("ear_right", rotation=(0, 0, -s["ear_out"])))
    ear_box = ear.add(Box("ear_right", s["ear"])).attach(skull, "top", align=["right", "front"],
                                                         offset={"back": s["ear_back"], "right": s["ear_over"]})
    ear.pivot = (ear_box.from_[0], ear_box.from_[1], ear_box.to[2])   # its bottom inner back corner
    ear.add(Box("tuft_right", s["tuft"])).attach(ear_box, "top", align=["right", "back"])
    head.add(mirror(ear))

    front = Part("front_leg_right")
    column = front.add(Box("front_leg_right", (s["front_leg"][0], belly + 1, s["front_leg"][1])))
    column.attach(chest, "bottom", align=["right", "front"], inset=1)
    front.pivot = _hip(column)
    body.add(front)
    body.add(mirror(front))

    rump = body.add(Part("rump"))
    rump_box = rump.add(Box("rump", s["rump"])).attach(chest, "back", align=["bottom"], inset=1)
    rump.pivot = (0, belly + chest_h // 2, rump_box.from_[2])   # the waist, in the middle of the overlap's front

    hind = Part("hind_leg_right")
    column = hind.add(Box("hind_leg_right", (s["hind_leg"][0], belly + 1, s["hind_leg"][1])))
    column.attach(rump_box, "bottom", align=["right", "back"], inset=1)
    hind.pivot = _hip(column)
    rump.add(hind)
    rump.add(mirror(hind))

    parent, start = rump, rump_box.to[2]
    for i, (name, length, bend) in enumerate(s["tail"]):
        section = parent.add(Part(name, rotation=(bend, 0, 0)))
        box = section.add(Box(name, (1, 1, length))).at((0, rump_box.to[1] - 1, start))
        # Each turns about the edge on the outside of its bend, so the sections stay joined there and
        # the inside of the bend sinks into the section before: the root hangs down about its top
        # front edge on the rump, the others bend up about their bottom front edge.
        section.pivot = box.point("top", "front", "left") if i == 0 else box.point("bottom", "front", "left")
        parent, start = section, start + length
    return mob


def build(form=None):
    """The main model (form None) or a form, with its texture and the blink texture."""
    mob = body(FORMS[form])
    p, k = poses(mob, FORMS[form]), scale_of(mob)
    for animate in (walk, run, stalk, breathe, sway, gestures, listen, dig, hide, sleep, eat_ground, pounce,
                    attack, groom):
        animate(mob, p, k)
    name, young = (mob.name if form is None else f"{mob.name}_{form}"), form == "young"
    mob.add_texture(name, texture.paint(mob, young=young))
    mob.add_texture(f"{name}_blink", texture.paint(mob, blink=True, young=young))
    return mob


POSES = poses(body(SIZES), SIZES)   # the main model's, for preview and measure


def walk(mob, p, k):
    """The low, quick walk: lateral sequence, short fast steps on the short legs, the belly near the
    ground; the shoulder blades roll a little, the head stays level and steady and a little forward;
    the tail held low behind, swaying slowly, the tip following late."""
    anim = mob.animation("walk", WALK, "loop")
    result = gait.walk(mob, anim, SAND_WALK, swing=24,
                       body=gait.body_motion(roll=1.0, pitch=0.5, heave=0.12 * k, surge=0.12 * k, sway=0.1 * k))
    curve(anim, "head", "rotation", x=-3 + wave(-0.5, WALK / 2, -0.05), y=wave(2, WALK, -0.1), z=wave(-1, WALK, -0.05))
    curve(anim, "tail", "rotation", x=-25 + wave(2, WALK / 2, -0.2), y=wave(5, WALK, -0.2))
    curve(anim, "tail_mid", "rotation", x=5 + wave(2, WALK / 2, -0.25), y=wave(5, WALK, -0.28))
    curve(anim, "tail_tip", "rotation", x=5 + wave(3, WALK / 2, -0.3), y=wave(7, WALK, -0.35))
    return result


def run(mob, p, k):
    """The low half-bound gallop: the back rocks once a stride, the head low and level, the ears back,
    the tail streaming out behind and rocking with the bounds."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.05), heave=wave(0.25 * k, RUN, -0.125)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.0))
    for ear, sign in zip(EARS, (-1, 1)):
        curve(anim, ear, "rotation", x=30 + wave(4, RUN, -0.1), z=10 * sign)
    curve(anim, "tail", "rotation", x=-45 + wave(8, RUN, -0.15))
    curve(anim, "tail_mid", "rotation", x=5 + wave(8, RUN, -0.2))
    curve(anim, "tail_tip", "rotation", x=10 + wave(10, RUN, -0.25))
    return result


def stalk(mob, p, k):
    """Very low and slow: short placed steps with the belly almost on the ground, nose forward; the head
    low and forward, the ears forward; the tail low and still, only its tip twitching."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, SAND_WALK, swing=14,
                       body=gait.body_motion(roll=0.5, pitch=lambda t: -1.0, heave=lambda t: -1.2 * k))
    curve(anim, "head", "position", y=-0.6 * k, z=-0.5 * k)
    curve(anim, "head", "rotation", x=1.0 + wave(-0.3, 1.0, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-12)
    curve(anim, "tail", "rotation", x=-25)
    curve(anim, "tail_mid", "rotation", x=5)
    curve(anim, "tail_tip", "rotation", x=5, y=wave(14, 1.0) + wave(6, 0.5, 0.2))
    return result


def breathe(mob, p, k):
    """Breathing while it stands: the ribcage, the chest box, widens 0 to 3.5 % and rises a third as
    much, one breath a second; the rump keeps its size."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "body", x=1.0175 + wave(0.0175, 1.0), y=1.006 + wave(0.006, 1.0))


def sway(mob, p, k):
    """At ease: the head drifts very little to each side and nods; a cat holds its head still."""
    anim = mob.animation("sway", 6.0, "loop")
    curve(anim, "head", "rotation", x=wave(1, 3.0, 0.1), y=wave(2.5, 6.0) + wave(0.8, 1.5, 0.3), z=wave(1, 6.0, 0.05))


def gestures(mob, p, k):
    """Short flicks from rest to rest, played by the game at random: an ear swivels its opening out and
    back with a smaller second twitch after; the tail's tip flicks to one side."""
    for side, sign in (("right", -1), ("left", 1)):     # a cat swivels the ear: its opening turns out and back
        anim = mob.animation(f"ear_flick_{side}", 0.45, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.03, 6, length=0.25),
              y=twitch(0.03, 30 * sign, length=0.25) + twitch(0.24, 10 * sign, length=0.18),
              z=twitch(0.03, 4 * sign, length=0.25))
    anim = mob.animation("tail_swish", 0.6, "once")
    curve(anim, "tail_tip", "rotation", y=twitch(0.05, 20, length=0.5))


def listen(mob, p, k):
    """Stops and sinks into a low crouch, the head stretched forward and the ears pricked (the way in);
    holds still, then the ears swing to a sound on the right with the head turning and tilting after
    them, stays, swings to the left, stays, and comes back to the front (the loop section); rises."""
    anim = mob.animation("listen", 5.0, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    ears_first = {"ear_right": -0.1, "ear_left": -0.1}         # the ears lead the head onto the sound
    t.at(0, REST).at(0.5, p["listening"], lag=LATE)
    t.hold(until=1.0, lag={})
    t.at(1.4, p["listen_right"], lag=ears_first)
    t.hold(until=2.2, lag={})
    t.at(2.7, p["listen_left"], lag=ears_first)
    t.hold(until=3.5, lag={})
    t.at(3.9, p["listening"], lag=ears_first)
    t.hold(until=4.2, lag={})
    t.at(4.8, REST, lag=LATE)
    t.add("ear_left", "rotation", y=twitch(2.0, 12, length=0.25))     # a quick flick at a second rustle
    return t.write()


def dig(mob, p, k):
    """The front goes down over the spot (the way in); the forepaws scrape in turn, fast, each reaching
    forward and pulling back under the chest, the head bobbing a little (the loop section, three
    scrapes of each paw); up again."""
    anim = mob.animation("dig", 2.9, "once")
    t = Timeline(anim, planted=HIND, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.4, p["digging"], lag=LATE)
    t.hold(until=2.2, lag={})
    t.at(2.7, REST, lag=LATE)
    scrape = 0.4                                   # seconds per stroke of one paw
    for leg, phase in (("front_leg_right", 0.0), ("front_leg_left", 0.5)):
        t.add(leg, "rotation", x=between(wave(30, scrape, phase), 0.6, 2.0, fade=0.1))
    t.add("head", "rotation", x=between(wave(3, scrape / 2, 0.1), 0.6, 2.0, fade=0.1))
    t.add("body", "rotation", z=between(wave(2, scrape, 0.1), 0.6, 2.0, fade=0.1))
    return t.write()


def hide(mob, p, k):
    """Drops flat on the belly, fast, the chin and ears down and the tail flat (the way in); dead still,
    only a shallow quick breath (the loop section); gets up (the card's hurry stretch: the game may cut
    into the run from anywhere, the bolt)."""
    anim = mob.animation("hide", 3.2, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.35, p["hiding"], ease="out", lag={"tail": 0.05, "tail_mid": 0.08, "tail_tip": 0.1})
    t.hold(until=2.35, lag={})
    t.at(3.0, REST, ease="in_out", lag={"tail": 0.08, "tail_mid": 0.1, "tail_tip": 0.12})
    t.add("body", "scale", x=between(wave(0.015, 0.5), 0.35, 2.35, fade=0.1))   # a shallow quick breath
    return t.write()


def sleep(mob, p, k):
    """Lies down (the way in): a look at the spot, sits, the front slides down into a loaf, then it
    curls up nose to tail. Asleep (the loop section): slow breathing, one breath in 1.5 s, an ear
    twitch and a twitch of the tail's tip. The way out: uncurls, lifts the head and looks round; gets
    up front first through the sit (the card's hurry stretch); stretches, forelegs out and rump high;
    and yawns."""
    anim = mob.animation("sleep", 15.9, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.4, p["look_down"])
    t.at(1.1, p["sitting"], lag=LATE)                                   # the hind end down
    t.at(1.9, p["loaf"], ease="in", lag=LATE)                           # the front slides down
    t.at(2.7, p["curled"], lag=LATE)                                    # curls up
    t.hold(until=9.2, lag={})                                      # asleep
    t.at(9.8, p["loaf"], ease="out", lag=LATE)                          # uncurls, the head comes up
    t.hold(until=10.6, lag={})                                     # and looks round
    t.at(11.4, p["sitting"], ease="in_out", lag=LATE)                   # up front first
    t.at(12.2, REST, ease="in_out", lag=LATE)                      # then the hind end: stands at 12.4
    t.hold(until=12.5, lag={})
    t.at(13.2, p["stretch"], lag=LATE)                                  # the stretch
    t.hold(until=13.8, lag={})
    t.at(14.4, p["yawn"], lag=LATE)                                     # the yawn, the head up
    t.hold(until=14.9, lag={})
    t.at(15.6, REST, lag=LATE)
    t.add("body", "scale", x=between(wave(0.03, 1.5, 0.125), 3.2, 9.2))   # slow breathing, 1.5 s a breath
    t.add("head", "rotation", x=between(wave(1, 1.5, 0.15), 3.2, 9.2), y=between(wave(15, 0.8), 9.8, 10.6))
    t.add("ear_left", "rotation", x=twitch(5.1, 14))
    t.add("tail_tip", "rotation", y=twitch(7.0, -15))
    return t.write()


def eat_ground(mob, p, k):
    """Crouched over the prey: the head down at it, chewing with the head tilted to shear with the side
    teeth, tilting to the other side now and then (the loop section, four bites), then up again."""
    anim = mob.animation("eat_ground", 4.4, "once")
    t = Timeline(anim, planted=LEGS, tolerance=STILL)
    t.at(0, REST).at(0.6, p["feeding"], lag=LATE)
    t.hold(until=3.7, lag={})
    t.at(4.3, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(4, 0.4, -0.25) + 4, 0.7, 3.5, fade=0.2),
          z=between(wave(14, 1.6), 0.7, 3.5, fade=0.2))
    return t.write()


def arc(height):
    """The body's height in the pounce: a thrown body's curve between take-off and touchdown."""
    half = (TOUCHDOWN - TAKEOFF) / 2
    return lambda t: np.maximum(0.0, height * (1 - ((t - TAKEOFF - half) / half) ** 2))


def pounce(mob, p, k):
    """A hop on the spot: gather low, the hind-end wiggle with the hind feet treading (the loop section,
    four wiggles), push off, fly with the forelegs reaching, land on the forepaws, settle to rest."""
    anim = mob.animation("pounce", 3.0, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.4, p["crouch"], lag=LATE)
    t.hold(until=1.7, lag={})
    t.at(TAKEOFF, p["leap"], ease="in", lag=LATE)                       # the push: fast out of the crouch
    t.at(2.06, p["air"], lag=LATE).at(2.2, p["reach"], lag=LATE)
    t.at(TOUCHDOWN, p["land"], ease="in", lag=LATE)                     # comes down onto the forepaws
    t.at(2.8, REST, ease="settle", amount=0.08, lag=LATE)
    t.add("body", "position", y=arc(5 * k))   # 5 texels high, as the domestic cat's
    t.add("rump", "rotation", y=between(wave(5, 0.25), 0.45, 1.75, fade=0.1))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(6, 0.25, -0.1), 0.45, 1.75, fade=0.1))
    t.add("tail_mid", "rotation", y=between(wave(8, 0.25, -0.15), 0.45, 1.75, fade=0.1))
    t.add("tail_tip", "rotation", y=between(wave(12, 0.5, -0.2), 0.45, 1.75, fade=0.1))
    return t.write()


def attack(mob, p, k):
    """The swat and bite: the front rises as the right forepaw lifts, ears flat, then it dips as the paw
    swats down and the head bites (the hit), and comes back. It stands for it, the other feet planted."""
    anim = mob.animation("attack", 0.8, "once")
    t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"), tolerance=STILL)
    t.at(0, REST).at(0.15, p["raise"], ease="out")
    t.at(0.3, p["swat"], ease="in")                                     # speeds up into the hit
    t.hold(until=0.4, lag={})
    t.at(0.75, REST, ease="in_out", lag={"ear_right": 0.04, "ear_left": 0.04, "tail": 0.04})
    return t.write()


def groom(mob, p, k):
    """Sits, lifts the right forepaw to the mouth and licks it (quick nods of the head), wipes it up over
    the cheek and ear, licks again (the loop section); puts the paw down and stands up."""
    anim = mob.animation("groom", 6.4, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.8, p["sitting"], lag=LATE)
    t.at(1.3, p["lick"], lag={"head": 0.1})
    t.hold(until=2.6, lag={})
    t.at(3.0, p["wipe"], lag={"ear_right": 0.05})
    t.at(3.4, p["lick"], lag={"ear_right": 0.05})
    t.hold(until=4.9, lag={})
    t.at(5.3, p["sitting"])
    t.at(6.2, REST, lag=LATE)
    licks = wave(-5, 0.3, -0.25) - 5            # the tongue's strokes: the head nods down at the paw
    t.add("head", "rotation", x=between(licks, 1.4, 2.6, fade=0.1) + between(licks, 3.4, 4.9, fade=0.1))
    return t.write()
