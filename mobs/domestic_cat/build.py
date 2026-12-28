"""The domestic cat (the main model, a brown tabby tom-sized adult): the rework of vanilla's cat and
the base the small wild cats (the sand cat first) and the kitten are derived from. Every measure is
a name in SIZES, so a derived cat changes numbers, not code.

Size (concept, about twice life): a real cat is 46 cm nose to rump and 25 cm at the shoulder;
here the back is at 8 texels (0.5 block), nose to rump 13 (0.81 block), the body 4 wide.
The closest mobs: our lynx (back 13, body 8x7x12, 13 boxes) and the skunk (back 6, 14 boxes).

Part list (texels, w x h x l):
  body                    pivot at the waist
    chest       4x4x5     y 4..8; the front legs and the head hang from it
    head                  pivot at the neck, inside the chest's front
      skull     6x4x4     y 6..10, 1 into the chest; wider than the body, as a cat's round head
      muzzle    2x2x1     the nose and mouth, at the bottom middle of the face
      ear_right/left 2x2x1 on the skull's top outer corners, 1 behind its front
    rump                  pivot at the waist: bends for sitting, curling up and the gallop
      rump      4x4x5     y 4..8, 1 into the chest
      hind_leg_right/left 2x5x2, flush with the rump's sides and back
      tail                1x1x4 from the rump's top back edge, hanging 55 deg
        tail_mid  1x1x3   15 deg back up from the tail
          tail_tip 1x1x2  25 deg further up: the J of a tail at rest
    front_leg_right/left  2x5x2, flush with the chest's sides and front
  13 boxes. Each tail section bends about the edge on the outside of its bend (the bottom, for
  the J and the raised tail), so the outside stays closed and the inside sinks into the section
  before; bends to the side go to the mob's right, where the pivots' left edge is the outside
  (animated stage, notes 20 and 22).

The tail is 1 wide and so sits half a texel right of the middle (sizes and corners are whole
texels): a 2x2 tail would be half the body's width, a lynx's stub rather than a cat's whip.

Proportion sheet (against the body length 9, chest and rump with their 1 overlap):
  head 4 + muzzle 1 = 5 long = 0.56 of the body; 6 wide on the 4-wide body (1.5; vanilla heads are large)
  legs 4 below the body = 0.44 of it, 2x2 = half the body's width each, the pair fills it
  tail 9 long = 1.0 of the body (a real cat's tail is 0.65 of its head and body)
  back 8, head top 10, ear tips 12

Signature features: the round head wider than the body with the two upright ears, the long thin
tail, the slim body on straight legs; the tabby stripes are painted.

Face (front of the skull, 6 wide x 4 high, top row first; E eye, M muzzle in front of the face):
      . . . . . .     y 9
      . E . . E .     y 8   eyes 1 wide, 2 apart, x -2..-1 and 1..2
      . . M M . .     y 7   muzzle 2 wide, centred, rows y 6..7, sticking out 1; whisker pads painted beside it
      . . M M . .     y 6
"""

import numpy as np

from brutalvanilla import climb, gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture


SIZES = {
    "chest": (4, 4, 5),       # w, h, l
    "rump": (4, 4, 5),
    "belly": 4,               # height of the body's underside: the legs show this much
    "skull": (6, 4, 4),
    "head_raise": 2,          # the skull's bottom sits this far above the body's bottom
    "muzzle": (2, 2, 1),
    "ear": (2, 2, 1),
    "ear_back": 1,            # the ears stand this far behind the face
    "front_leg": (2, 2),      # w, l; the height follows from the belly
    "hind_leg": (2, 2),
    "tail": (("tail", 4, 55), ("tail_mid", 3, -15), ("tail_tip", 2, -25)),   # name, length, bend
    # the angles of the poses that depend on the proportions (poses()): sitting, the chest up and the
    # rump back so its end rests on the ground; the sitting tail round the right side, per section;
    # the head's tilt down to the food
    "sit": (40, -15),
    "sit_tail": ((-20, 120, 0), (20, 0, 0), (20, 60, 0)),
    "feed_head": -45,
}
# The kitten of two to three months (the form young): about half the adult's size, the back 4 high
# against 8 and the body 5 long against 9, 2 wide on legs 1 wide; a large head for it (4 wide, 2
# times the body's width against 1.5), its ears 1x1x1 nubs (notes 25 and 26: taller ones read as a
# wall across the small head), short legs (2 below the body, as much as the body is deep) and a short
# thin tail (5 against 9).
KITTEN = {**SIZES, **dict(chest=(2, 2, 3), rump=(2, 2, 3), belly=2, skull=(4, 3, 3), head_raise=1,
                          muzzle=(2, 1, 1), ear=(1, 1, 1), front_leg=(1, 1), hind_leg=(1, 1),
                          tail=(("tail", 2, 55), ("tail_mid", 2, -15), ("tail_tip", 1, -25)),
                          # its short legs: sits less upright with the tail straighter, dips its head less
                          sit=(35, -15), sit_tail=((-20, 120, 0), (0, 0, 0), (0, 60, 0)), feed_head=-25)}
FORMS = {None: SIZES, "young": KITTEN}


# The walk (behaviour.md, Gait): lateral sequence, each foot down 65 % of the cycle.
CAT_WALK = {"hind_left": (0.0, 0.65), "fore_left": (0.25, 0.65), "hind_right": (0.5, 0.65), "fore_right": (0.75, 0.65)}
# The run, a half-bound gallop: the hind feet land close together and push off, a flight, then the
# fore feet one after the other; it begins with the left hind foot like the walk.
# Swing, duty and cycle set for the plan speed of 7.9 blocks/s (#253): the stride over the cycle.
GALLOP = {"hind_left": (0.0, 0.22), "hind_right": (0.06, 0.22), "fore_left": (0.45, 0.22), "fore_right": (0.55, 0.22)}
RUN = 0.215        # seconds per gallop cycle
RUN_SWING = 34     # hip angle each way in the gallop
EARS = ("ear_right", "ear_left")
LEGS = ("front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left")
STILL = {"rotation": 0.1, "position": 0.01}   # tighter key fits for the far poses, so planted feet stay put
LATE = {"ear_right": 0.05, "ear_left": 0.05, "tail": 0.08, "tail_mid": 0.13, "tail_tip": 0.18}   # passive parts arrive later


def legs(front=None, hind=None):
    """The same offset on both front legs and/or both hind legs."""
    out = {}
    for side in ("right", "left"):
        if front is not None:
            out[f"front_leg_{side}"] = front
        if hind is not None:
            out[f"hind_leg_{side}"] = hind
    return Pose(**out)


EARS_FLAT = {"ear_right": rot(30, 0, -10), "ear_left": rot(30, 0, 10)}
TAKEOFF, TOUCHDOWN = 1.9, 2.3   # the pounce's flight, seconds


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

    # The tail's carriage, by section from the rest J (hanging 55 degrees, the tip curving up): up like a
    # flag, the friendly cat's, the base leaning back a little and the tip hooked forward; low and level
    # behind, stalking and crouching; streaming out behind, running.
    TAIL_UP = Pose(tail=rot(-130), tail_mid=rot(0), tail_tip=rot(-5))
    TAIL_LOW = Pose(tail=rot(-40), tail_mid=rot(10), tail_tip=rot(15))
    TAIL_OUT = Pose(tail=rot(-60), tail_mid=rot(10), tail_tip=rot(20))

    # Sitting: the chest tips up about the front hips (the front legs counter it and stay upright), the
    # rump bends back a little at the waist so its back end rests on the ground, the hind legs fold
    # forward and lie flat along the ground under the haunch, the head comes back level; the tail lies
    # on the ground and curls round to the right forefoot.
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

    # Sleep: lies down through the sit into a loaf (the belly on the ground, the legs folded under it out
    # of sight), then curls up: the rump bends round at the waist, the head turns back to meet it, the
    # tail wraps round the outside to the nose.
    LOOK_DOWN = Pose(head=rot(-14))
    LOAF = (Pose(body=pos(0, -belly, 0), head=rot(-4), tail=rot(-50), tail_mid=rot(15), tail_tip=rot(25))
            | legs(rot(-90), rot(90)))   # the tail straight out behind, just off the ground
    CURLED = LOAF | Pose(rump=rot(0, 55, 0), head=rot(-20, -70, 0), ear_right=rot(15, 0, -8),
                         ear_left=rot(15, 0, 8), tail=rot(-40, 90, 0), tail_mid=rot(20, 0, 0), tail_tip=rot(20, 60, 0))
    STRETCH = (Pose(body=rot(-14, about=hind), head=rot(10), tail=rot(-55), tail_mid=rot(-5), tail_tip=rot(-5))
               | legs(rot(78), rot(14)))
    YAWN = Pose(head=rot(25), ear_right=rot(25, 0, -10), ear_left=rot(25, 0, 10))

    # Crouch: the body sinks on the legs (the rigid legs drawn up into it read as bent knees), the head low
    # and level, the ears forward, the tail low behind. The start of the pounce and of eating.
    CROUCH = (Pose(body=pos(0, -2 * k, 0.5 * k), head=rot(4) + pos(0, -0.8 * k, -0.3 * k), ear_right=rot(-12),
                    ear_left=rot(-12)) | TAIL_LOW | legs(pos(0, 2 * k, 0), pos(0, 2 * k, 0)))
    # The pounce: push off with the hind legs straight back and the forelegs reaching, fly, land on the
    # forepaws nose down. The game moves the mob; the clip only lifts it in the arc.
    LEAP = Pose(body=rot(18, about=hind), head=rot(-14), **EARS_FLAT) | TAIL_OUT | legs(rot(55), rot(-35))
    AIR = (Pose(body=rot(4, about=waist), head=rot(-6), tail=rot(-65), tail_mid=rot(10), tail_tip=rot(20))
           | legs(rot(50), rot(-40)))
    REACH = (Pose(body=rot(-10, about=waist), head=rot(6), tail=rot(-50), tail_mid=rot(15), tail_tip=rot(25))
             | legs(rot(35), rot(-30)))
    LAND = (Pose(body=rot(-10, about=front), head=rot(-6), tail=rot(-30), tail_mid=rot(10), tail_tip=rot(10))
            | legs(rot(10), rot(-12)))

    # Attack: the front rises a little as the right forepaw lifts, then dips as it swats down and the head
    # bites; the ears laid back.
    RAISE = Pose(body=rot(6, about=hind), front_leg_right=rot(75, 0, -10), head=rot(6) + pos(0, 0.3 * k, 0.4 * k),
                 **EARS_FLAT)
    SWAT = Pose(body=rot(-6, about=hind), front_leg_right=rot(32, 0, 5), head=rot(-16) + pos(0, -0.4 * k, -0.8 * k),
                **EARS_FLAT)

    # Eating, crouched over the food: the front low, the head down at it, the ears a little back.
    FEEDING = (Pose(body=pos(0, -1.5 * k, 0) + rot(-6, about=hind), head=rot(s["feed_head"]) + pos(0, -k, -0.6 * k),
                    ear_right=rot(8), ear_left=rot(8)) | legs(pos(0, 1.5 * k, 0), pos(0, 1.5 * k, 0)))

    # The rub: the cheek pushed against a post at the right side, the head tilted into it, then the flank
    # leaning on it as the cat slides past; the tail up all the while.
    CHEEK = TAIL_UP | Pose(head=rot(-5, 25, 25), ear_right=rot(20, 0, -10))
    LEAN = TAIL_UP | Pose(body=rot(0, 0, 8), rump=rot(0, 0, 4), head=rot(0, 10, 15), tail=rot(-130, 0, -10))

    return {"sitting": SITTING, "lick": LICK, "wipe": WIPE, "loaf": LOAF, "curled": CURLED, "stretch": STRETCH,
            "yawn": YAWN, "crouch": CROUCH, "leap": LEAP, "air": AIR, "reach": REACH, "land": LAND,
            "raise": RAISE, "swat": SWAT, "feeding": FEEDING, "cheek": CHEEK, "lean": LEAN,
            "look_down": LOOK_DOWN, "tail_up": TAIL_UP, "tail_low": TAIL_LOW, "tail_out": TAIL_OUT}


def _hip(box):
    """The middle of a leg's top; where the leg is an odd number of texels wide or long (the kitten's
    1 x 1), half a texel towards the mob's middle and the front, as pivots are whole texels."""
    return (box.from_[0] + box.size[0] // 2, box.to[1], box.from_[2] + box.size[2] // 2)


def body(s):
    """The form's parts and boxes, from its sizes (SIZES, KITTEN); no animations or textures."""
    mob = Model("domestic_cat")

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
    ear = head.add(Part("ear_right"))
    ear_box = ear.add(Box("ear_right", s["ear"])).attach(skull, "top", align=["right", "front"],
                                                         offset={"back": s["ear_back"]})
    ear.pivot = (ear_box.from_[0] + ear_box.size[0] // 2, ear_box.from_[1], ear_box.to[2])   # its bottom back edge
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
    """The main model (form None) or a form: the body, every animation keyed from the form's own
    measures, a texture per coat."""
    mob = body(FORMS[form])
    p, k = poses(mob, FORMS[form]), scale_of(mob)
    for animate in (walk, run, stalk, breathe, sway, gestures, sit, groom, sleep, eat_ground, attack, pounce, rub):
        animate(mob, p, k)
    climb.write_clips(mob, ease=1.4, haste=2.8)     # the plan's speeds

    name, young = (mob.name if form is None else f"{mob.name}_{form}"), form == "young"
    for coat in texture.COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, coat=coat, young=young))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat, young=young))
    return mob


POSES = poses(body(SIZES), SIZES)   # the main model's, for preview and measure


def walk(mob, p, k):
    """The calm cat walk: lateral sequence, short placed steps; the shoulder blades roll a little,
    the head stays level and steady; the tail held up with the tip curled forward, swaying slowly
    and the tip following late."""
    anim = mob.animation("walk", 1.0, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=22,
                       body=gait.body_motion(roll=1.0, pitch=0.5, heave=0.15 * k, surge=0.15 * k, sway=0.1 * k))
    curve(anim, "head", "rotation", x=wave(-0.5, 0.5, -0.05), y=wave(2, 1.0, -0.1), z=wave(-1, 1.0, -0.05))
    curve(anim, "tail", "rotation", x=-130 + wave(3, 0.5, -0.2), y=wave(6, 1.0, -0.2))
    curve(anim, "tail_mid", "rotation", x=wave(3, 0.5, -0.25), y=wave(6, 1.0, -0.28))
    curve(anim, "tail_tip", "rotation", x=-5 + wave(4, 0.5, -0.3), y=wave(8, 1.0, -0.35))
    return result


def run(mob, p, k):
    """The half-bound gallop: the back rocks once a stride, the head low and level, the ears back,
    the tail streaming out behind and rocking with the bounds."""
    anim = mob.animation("run", RUN, "loop")
    result = gait.walk(mob, anim, GALLOP, swing=RUN_SWING,
                       body=gait.body_motion(pitch=wave(2.5, RUN, 0.05), heave=wave(0.3 * k, RUN, -0.125)))
    curve(anim, "head", "rotation", x=-6 + wave(-2.5, RUN, 0.0))
    for ear in EARS:
        curve(anim, ear, "rotation", x=25 + wave(4, RUN, -0.1))
    curve(anim, "tail", "rotation", x=-60 + wave(8, RUN, -0.15))
    curve(anim, "tail_mid", "rotation", x=10 + wave(8, RUN, -0.2))
    curve(anim, "tail_tip", "rotation", x=20 + wave(10, RUN, -0.25))
    return result


def stalk(mob, p, k):
    """Low and slow: short placed steps with the body sunk on the legs, nose down; the head low and
    forward, the ears forward; the tail low and still, only its tip twitching."""
    anim = mob.animation("stalk", 2.0, "loop")
    result = gait.walk(mob, anim, CAT_WALK, swing=14,
                       body=gait.body_motion(roll=0.5, pitch=lambda t: -1.0, heave=lambda t: -1.5 * k))
    curve(anim, "head", "position", y=-0.8 * k, z=-0.6 * k)
    curve(anim, "head", "rotation", x=1.0 + wave(-0.3, 1.0, -0.05))
    for ear in EARS:
        curve(anim, ear, "rotation", x=-10)
    curve(anim, "tail", "rotation", x=-40)
    curve(anim, "tail_mid", "rotation", x=10)
    curve(anim, "tail_tip", "rotation", x=15, y=wave(14, 1.0) + wave(6, 0.5, 0.2))
    return result


def breathe(mob, p, k):
    """Breathing while it stands (the small row): the ribcage, the chest box, widens 0 to 3.5 % (0.14
    texel) and rises a third as much, one breath a second; the rump keeps its size."""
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


def sit(mob, p, k):
    """Sits down hind end first, the tail curling round to the forefoot; sits (the loop section) with
    its own quick breath and an ear turning to a sound; stands up front first."""
    anim = mob.animation("sit", 6.0, "once")
    t = Timeline(anim, ground=True, tolerance=STILL)
    t.at(0, REST).at(0.8, p["sitting"], lag=LATE)
    t.hold(until=5.0, lag={})
    t.at(5.8, REST, lag=LATE)
    t.add("body", "scale", x=between(wave(0.03, 1.0), 1.0, 5.0))           # one breath a second
    t.add("ear_left", "rotation", x=twitch(2.6, 15), z=twitch(2.6, 8))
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
    """Crouched over the food: the head down at it, chewing with the head tilted to shear with the side
    teeth, tilting to the other side now and then (the loop section, four bites), then up again."""
    anim = mob.animation("eat_ground", 4.4, "once")
    t = Timeline(anim, planted=LEGS, tolerance=STILL)
    t.at(0, REST).at(0.6, p["feeding"], lag=LATE)
    t.hold(until=3.7, lag={})
    t.at(4.3, REST, lag={"ear_right": 0.05, "ear_left": 0.05})
    t.add("head", "rotation", x=between(wave(4, 0.4, -0.25) + 4, 0.7, 3.5, fade=0.2),
          z=between(wave(14, 1.6), 0.7, 3.5, fade=0.2))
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
    t.add("body", "position", y=arc(5 * k))   # 5 texels high on the adult: g = 8 h / T^2 = 250, a quick light cat
    t.add("rump", "rotation", y=between(wave(5, 0.25), 0.45, 1.75, fade=0.1))   # the hind-end wiggle
    t.add("tail", "rotation", y=between(wave(6, 0.25, -0.1), 0.45, 1.75, fade=0.1))
    t.add("tail_mid", "rotation", y=between(wave(8, 0.25, -0.15), 0.45, 1.75, fade=0.1))
    t.add("tail_tip", "rotation", y=between(wave(12, 0.5, -0.2), 0.45, 1.75, fade=0.1))
    return t.write()


def rub(mob, p, k):
    """The greeting rub against a leg or a post at its right: the cheek pushed into it with the head
    tilted and rubbing, then the flank leaning on it as it slides by, back to the cheek (the loop
    section); the tail up all the while."""
    anim = mob.animation("rub", 4.7, "once")
    t = Timeline(anim, planted=LEGS, tolerance=STILL)
    t.at(0, REST).at(0.5, p["cheek"], lag=LATE)
    t.hold(until=1.7, lag={})
    t.at(2.3, p["lean"], lag=LATE)
    t.hold(until=2.8, lag={})
    t.at(3.5, p["cheek"], lag=LATE)
    t.hold(until=3.9, lag={})
    t.at(4.5, REST, lag=LATE)
    t.add("head", "rotation", z=between(wave(6, 0.4), 0.8, 1.6, fade=0.1), x=between(wave(3, 0.4, 0.25), 0.8, 1.6, fade=0.1))
    return t.write()
