"""The common frog (the main model).

Size: card 0.45 x 0.3 x 0.4 blocks (length x height x width) -> about 7 long, 5 high, 6 wide texels.
Built 8 long (nose to rump), 6 high (to the eye tops) and 10 wide (across the folded hind legs), so the
head and the folded hind legs read at vanilla scale; the real frog (6 to 9 cm) is far smaller, so
the size follows vanilla's frog and our small mobs: the marmot is 6 x 8 x 13 for a 0.3 x 0.3 x 0.6 card.

Part list (texels, w x h x l):
  body                  torso 6x3x5 (note 3: 4 -> 6 wide), the rounded back is painted
    head                skull 6x2x4 (3 showing, 1 inside the torso's front), broad and flat, as wide as the body;
                        eye_right/left 2x1x2 on the skull's top, at its back corners (they bulge up)
      jaw               jaw 4x1x3, the lower jaw, a texel in from the skull's sides, hinged at the back of the head
        tongue          tongue 2x1x2, inside the jaw at rest; it leaves only through the open mouth
    front_leg_right/left  the arm 1x3x2, straight down at the chest's side, its top row in the torso
                          (x 2..3, z -2..0; notes 9, 10, 14, 15), rolled 8 degrees with the hand in
                          front_tilt_right/left, the undersides a little out (note 15)
      front_foot_right/left the hand 2x1x3, flat on the ground beside the head, fingers forward (z -3..0)
    hind_leg_right/left   the thigh, 2x2x4, a texel sunk in the torso's side (note 11), hip at the back,
                          turned 12 degrees out at the hip with the foot, knees to the sides, and rolled
                          15 degrees (in hind_tilt_right/left) so the undersides face a little out (note 12)
      hind_foot_right/left  shank and long foot, 2x1x5 (note 10: 6 -> 5, the toes end at the hands), folded flat on the ground under the thigh,
                            pivot at the heel (the back), so the leg stretches out for the leap;
                            outside the arms, its toes beside the chest as the real frog sits
    tail                no boxes in the adult: the tadpole's tail (the young form)
  14 boxes (the tongue hidden at rest).

Proportion sheet (against the body length 5):
  head 3 long = 0.6 of the body (fox 6/11 = 0.55, marmot 4/7 = 0.57): a big head, as vanilla's
  head 6 wide of the body's 6 = 1.0: as wide as the body, the frog's broad flat head
  head 3 high (skull 2 + jaw 1) of the body's 3 = 1.0, the eyes a texel above that
  front legs 3 high, 2 showing below the jaw: the head held up; the rump sits low on the
  folded hind legs (thigh bottom 1, foot on the ground)
  hind leg stretched: thigh 4 + foot 5 = 9, nearly twice the body: the long jumping leg
  width: head and body 6, across the hind legs 8, the hands 10 (a sitting frog is about as wide as it is long)
  next to the marmot (#22: 11 boxes, legs 2x2, head/body length 0.57): 14 boxes, arms 1 thick (note 8) with flat hands, hind legs 2,
  the head much wider and flatter

Signature features: the broad flat head with the two bulging eyes on top; the long hind legs
folded at the sides; the pale throat (the jaw's underside) under the wide mouth.

Face (front of the head, 6 wide x 4 high, top row first; E eye top, S skull, J jaw):
  E E . . E E   y 5    eyes 2 wide on the outer columns (x -3..-1 and 1..3), seen above the skull
  S S S S S S   y 4    the skull's front: the eyes' fronts painted on it (eye centres x -2 and +2)
  S S S S S S   y 3    nostrils painted on this row, x -1 and 0
  . J J J J .   y 2    the jaw, 4 wide (x -2..2): the mouth line is the seam at y 3
  (no throat box: note 4; the jaw's pale underside is the throat, and breathe and croak swell the jaw down)
"""

import numpy as np

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

# Measures as names, so the tadpole form can change them.
BODY_W, BODY_H, BODY_L = 6, 3, 5   # note 3: 4 -> 6 wide, as wide as the head
HEAD_W, HEAD_L = 6, 3
JAW_W = 4   # note 2: the head tapers down, skull 6, jaw 4
LIFT = 2          # the torso's bottom above the ground
THIGH = (2, 2, 4)
FOOT = (2, 1, 5)   # note 10: a texel shorter at the toes, so they end where the hands begin
ARM_ROLL = 8      # degrees the front legs roll, undersides a little outwards (note 15, round 3; hind legs 15)
HIND_SPLAY = 12   # degrees the folded hind legs turn out at the hip, knees to the sides (note 12: 20 -> 12)
HIND_ROLL = 15    # degrees the hind legs roll, the undersides facing a little outwards (note 12, round 2)


# Poses (offsets from rest). On a part reaching forward from its pivot, -x turns its front down; on a leg
# hanging down, +x swings its foot forward.
HIND = ("hind_leg_right", "hind_leg_left")
FRONT = ("front_leg_right", "front_leg_left")
# In the air: the hind legs swing from folded forward to stretched out behind (the whole leg turned about the hip,
# the foot opened at the heel), the front legs reach forward for the landing.
STRETCHED = Pose(hind_leg_right=rot(-160), hind_leg_left=rot(-160),
                 hind_foot_right=rot(-15), hind_foot_left=rot(-15),
                 front_leg_right=rot(55), front_leg_left=rot(55))
PUSH = Pose(hind_leg_right=rot(-60), hind_leg_left=rot(-60), front_leg_right=rot(-20), front_leg_left=rot(-20))
KICKED = Pose(hind_leg_right=rot(-165), hind_leg_left=rot(-165), hind_foot_right=rot(-12), hind_foot_left=rot(-12))
DRAWN = Pose(hind_leg_right=rot(-75), hind_leg_left=rot(-75), hind_foot_right=rot(20), hind_foot_left=rot(20))   # swim: drawn up
ARMS_BACK = Pose(front_leg_right=rot(-50), front_leg_left=rot(-50))   # swimming: the arms swept back (the stroke's end)
ARMS_FORWARD = Pose(front_leg_right=rot(25), front_leg_left=rot(25))  # the arms reaching forward as the legs draw up
KICK = 0.47   # seconds the swim's kick: the plan's 0.86 blocks/s (#253)
OPEN = Pose(jaw=rot(-35))                                           # the mouth open, the jaw dropped at the front
TONGUE_UP = OPEN | Pose(tongue=pos(0, 1, 0))                        # the tongue lifted into the open mouth
# Note 17: the tongue turned up 30 degrees against the open jaw and the dipped head, so it shoots out long but
# nearly level instead of down into the ground.
TONGUE_OUT = OPEN | Pose(tongue=rot(30) + pos(0, 1, 0) + scale(1, 1, 4), head=rot(-8) + pos(0, 0, -0.5))
FLAT = Pose(body=pos(0, -1, 0), head=rot(-5))                       # asleep: pressed flat, the chin down
POSES = {"stretched": STRETCHED, "push": PUSH, "kicked": KICKED | ARMS_BACK, "drawn": DRAWN | ARMS_FORWARD,
         "tongue_out": TONGUE_OUT, "flat": FLAT}


COATS = (None, "warm", "cold")
RUN = 0.88   # seconds a long leap: 1.5 blocks at the plan's 1.7 blocks per second (#253)


def build(form=None):
    """The adult (form None) or the tadpole (form "young"), with the same animations and a texture per coat."""
    mob = Model("common_frog")
    if form == "young":
        tadpole(mob)
    else:
        adult(mob)

    if form == "young":
        # Note 18: the tadpole only swims. A form carries the main model's clips (docs/mobs/building.md, Forms), so
        # its walk and run are swimming too: the tail beats, nothing hops (they are never played on land).
        # Same lengths as the adult's clips, since the play data (loop sections, hurry) is read from the main model.
        for name, length, period in (("walk", 0.6, 0.6), ("run", RUN, RUN / 2)):
            curve(mob.animation(name, length, "loop"), "tail", "rotation", y=wave(25, period))
        # Notes 22 and 23: a tadpole neither eats as the frog does nor croaks. check wants every clip of the main
        # model on a form, so those two are empty clips of the adult's lengths: nothing moves.
        mob.animation("eat_ground", EAT_LENGTH, "once")
        mob.animation("croak", 1.6, "once")
        makes = (swim, breathe, tadpole_sleep)
    else:
        makes = (walk, run, swim, breathe, eat_ground, croak, sleep)
    for make in makes:
        make(mob)

    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat in COATS:
        coat_name = name if coat is None else f"{name}_{coat}"
        if form == "young":
            mob.add_texture(coat_name, texture.paint_tadpole(mob, coat=coat))
        else:
            mob.add_texture(coat_name, texture.paint(mob, coat=coat))
            mob.add_texture(f"{coat_name}_blink", texture.paint(mob, blink=True, coat=coat))
    return mob


def tadpole(mob):
    """The young form: the tadpole, a round body with a flat tail and no legs, swimming only (behaviour.md, Forms
    and coats; the contributor chose no leg buds). The rig's parts are all there, the legs, jaw and tongue empty,
    so the adult's animations play on it; only swim and breathe are ever played (the tail waves in swim).
    Part list: torso 4x3x3; eye_right/left 1x1x1 on the head's top corners; the fin, a plane 0x3x5 on the tail.
    7 texels long (body 3, tail 5, the eyes on top), 4 wide, 4 high."""
    body = mob.add(Part("body", pivot=(0, 1, 0)))
    body.add(Box("torso", (4, 3, 3))).at((-2, 0, -2))
    head = body.add(Part("head", pivot=(0, 2, -1)))
    head.add(Box("eye_right", (1, 1, 1))).at((1, 3, -2))
    head.add(Box("eye_left", (1, 1, 1))).at((-2, 3, -2))
    jaw = head.add(Part("jaw", pivot=(0, 1, -1)))
    jaw.add(Part("tongue", pivot=(0, 1, -1)))
    for name, pivot in (("front_leg_right", (1, 1, -1)), ("hind_leg_right", (1, 1, 1))):
        leg = Part(name, pivot=pivot)
        inner = leg.add(Part(name.replace("leg", "tilt"), pivot=pivot))
        inner.add(Part(name.replace("leg", "foot"), pivot=pivot))
        body.add(leg)
        body.add(mirror(leg))
    tail = body.add(Part("tail", pivot=(0, 1, 1)))
    tail.add(Box("fin", (0, 3, 5))).at((0, 0, 1))


def adult(mob):
    """The adult common frog (the main model): the part list at the top of this file."""
    body = mob.add(Part("body", pivot=(0, LIFT + 1, 1)))
    torso = body.add(Box("torso", (BODY_W, BODY_H, BODY_L))).at((-BODY_W // 2, LIFT, -1))

    head = body.add(Part("head", pivot=(0, LIFT + 2, -1)))   # the neck, at the torso's front
    # The skull reaches a texel into the torso (z -1..0), so no gap opens at the neck when the head nods; the
    # jaw stops at the torso's front, as wide as the torso it would lie flush with its sides (and flicker).
    skull = head.add(Box("skull", (HEAD_W, 2, HEAD_L + 1))).at((-HEAD_W // 2, LIFT + 1, -1 - HEAD_L))
    eye = head.add(Box("eye_right", (2, 1, 2))).attach(skull, "top", align=["right", "back"])
    head.add(Box("eye_left", (2, 1, 2))).attach(skull, "top", align=["left", "back"])

    jaw = head.add(Part("jaw", pivot=(0, LIFT + 1, -1)))       # hinged at the back of the mouth
    jaw_box = jaw.add(Box("jaw", (JAW_W, 1, HEAD_L))).attach(skull, "bottom", align=["front"])   # note 2: a texel in on each side
    tongue = jaw.add(Part("tongue", pivot=(0, LIFT + 1, -1)))
    tongue.add(Box("tongue", (2, 1, 2))).at((-1, LIFT, -3))   # inside the jaw, its root at the back

    # Notes 9 to 15: the arm stands at the chest's side (its top texel row inside the torso) on the hand lying flat,
    # fingers forward. Like the hind legs, arm and hand roll ARM_ROLL degrees (less than the hind legs) about their
    # inner bottom edge, in a part of their own, so the undersides face a little out and nothing sinks into the
    # ground; the leg's own part turns at the shoulder for the animations.
    front = Part("front_leg_right", pivot=(BODY_W // 2 - 1, LIFT + 1, -1))                    # the shoulder
    tilt = front.add(Part("front_tilt_right", pivot=(BODY_W // 2 - 1, 0, -1), rotation=(0, 0, ARM_ROLL)))
    tilt.add(Box("front_leg_right", (1, 3, 2))).at((BODY_W // 2 - 1, 0, -2))   # note 15: a texel in (x 2..3)
    hand = tilt.add(Part("front_foot_right", pivot=(BODY_W // 2 - 1, 0, -1)))
    hand.add(Box("front_foot_right", (2, 1, 3))).at((BODY_W // 2 - 1, 0, -3))
    body.add(front)
    body.add(mirror(front))

    hind = Part("hind_leg_right", rotation=(0, -HIND_SPLAY, 0))   # note 12: the knee turned out, as a real frog sits
    # Note 9: a texel further back than first built, so the front legs show in front of the hind toes.
    hind.pivot = (BODY_W // 2, LIFT, BODY_L - 1)               # the hip, at the rump's side
    # Note 12, round 2: the leg rolls HIND_ROLL degrees so its underside faces a little outwards. The roll turns
    # about the leg's inner bottom edge, in a part of its own, so the foot's inner edge stays on the ground; the
    # hip (hind_leg) and the heel (hind_foot) keep their pivots for the animations.
    tilt = hind.add(Part("hind_tilt_right", pivot=(BODY_W // 2 - 1, 0, BODY_L - 1), rotation=(0, 0, HIND_ROLL)))
    thigh = tilt.add(Box("hind_leg_right", THIGH)).at((BODY_W // 2 - 1, 1, 1))   # note 11: a texel in, sunk in the torso
    foot = tilt.add(Part("hind_foot_right"))
    foot_box = foot.add(Box("hind_foot_right", FOOT)).at((BODY_W // 2 - 1, 0, BODY_L - FOOT[2]))
    foot.pivot = foot_box.point("back", "top")                 # the heel, under the hip
    body.add(hind)
    body.add(mirror(hind))

    body.add(Part("tail", pivot=(0, LIFT + 1, BODY_L - 1)))    # empty in the adult


def hop(mob, name, length, duty, stride, height, pitch, push, reach):
    """One hop a cycle (walk and run, behaviour.md, Gait). The cycle starts as the feet land. While the frog sits
    (0 to duty) all four feet are down and the body slides back under them exactly as fast as the ground goes by
    (stride texels a cycle), so the feet stay planted; in the air it travels forward again in a sine arc height
    texels high: nose up as the hind legs push off (push: hip and heel degrees), the hind legs stretched out behind
    (reach: hip and heel degrees; the short hop keeps the foot level, so its toes clear the ground),
    folded again at the top of the arc where there is room under them, the arms reaching forward and back under
    the chest before it comes down. The gait tool cannot key this (its legs hang straight down, one box each), so
    it is a timeline; read_stride and measure read the stride back from the planted feet."""
    anim = mob.animation(name, length, "loop")
    back = stride * duty / 2                     # the body's travel each way in the mob's frame
    off = duty * length                          # the push-off
    air = length - off
    legs = lambda hind, foot, front: Pose(hind_leg_right=rot(hind), hind_leg_left=rot(hind), hind_foot_right=rot(foot),
                                         hind_foot_left=rot(foot), front_leg_right=rot(front), front_leg_left=rot(front))
    t = Timeline(anim)
    t.at(0, Pose(body=pos(0, 0, -back)))
    t.at(off, Pose(body=pos(0, 0, back)), ease="linear")
    t.at(off + 0.2 * air, legs(*push, -20) | Pose(body=pos(0, 0, back * 0.6) + rot(pitch)), ease="out")
    t.at(off + 0.42 * air, legs(*reach, 40) | Pose(body=pos(0, 0, 0) + rot(0.3 * pitch)), ease="linear")
    t.at(off + 0.78 * air, legs(-15, 0, 15) | Pose(body=pos(0, 0, -back * 0.75) + rot(-0.4 * pitch)))
    t.at(off + 0.92 * air, Pose(body=pos(0, 0, -back * 0.95)), ease="out")
    t.at(length, Pose(body=pos(0, 0, -back)), ease="linear")
    t.add("body", "position", y=lambda s: height * np.sin(np.pi * np.clip((np.asarray(s) - off) / air, 0, 1)))
    t.write()


def walk(mob):
    """The short hop: about 0.5 blocks a hop, sitting 60 % of the cycle."""
    hop(mob, "walk", 0.6, 0.6, 8, 2.5, 6, push=(-20, 20), reach=(-55, 55))


def run(mob):
    """The long leap away into water: about 1.5 blocks a leap, 0.39 s of it in the air, higher and steeper, then a
    sit of 0.49 s."""
    hop(mob, "run", RUN, 0.56, 24, 4.5, 18, push=(-25, 0), reach=(-160, -15))


def swim(mob):
    """Frog kicks: from the glide, legs stretched out behind and arms swept back, the hind legs draw up while the
    arms reach forward, then the legs kick back as the arms paddle back (note 16: both strokes unhurried). The kick
    takes KICK, so the feet push back past the body as fast as the game moves it (#253). The tadpole's tail (the
    young form) waves; the adult has none."""
    anim = mob.animation("swim", 1.4, "loop")
    t = Timeline(anim)
    t.at(0, KICKED | ARMS_BACK).hold(until=0.35)
    t.at(0.85, DRAWN | ARMS_FORWARD, lag={"front_leg_right": -0.05, "front_leg_left": -0.05})   # drawn up
    t.at(0.85 + KICK, KICKED | ARMS_BACK, ease="in_out")   # the kick and the paddle
    t.at(1.4, KICKED | ARMS_BACK)
    t.write()
    curve(anim, "tail", "rotation", y=wave(25, 0.7))


def breathe(mob):
    """Buccal pumping: the throat (the jaw's pale underside) flutters down and back four times in 2 s; the flanks
    swell slowly once."""
    anim = mob.animation("breathe", 2.0, "loop")
    own_scale(anim, "jaw", y=1.25 + wave(0.25, 0.5))
    own_scale(anim, "body", x=1.03 + wave(0.03, 2.0), y=1.01 + wave(0.01, 2.0))


EAT_LENGTH = 2.8                                     # the young form's empty clip has the same length
EAT_LOOP = (0.3, 2.5)                                 # card [play]: one watch, strike and gulp per round


def eat_ground(mob):
    """Sit and wait, then the tongue shot (owner's decision on #447: a looping hold). The way in: the head dips a
    little to watch the ground. The loop: it sits still watching, then the jaw drops, the tongue rises into the open
    mouth and flicks out four texels and back, the mouth shuts, the throat gulps and the head settles to watch
    again. The way out: the head up to rest. The strike is the earlier 1.2 s one-shot's, unchanged."""
    anim = mob.animation("eat_ground", EAT_LENGTH, "once")
    start, end = EAT_LOOP
    watch = Pose(head=rot(-4))
    strike = 1.2                                       # after 0.9 s of watching
    t = Timeline(anim)
    t.at(0, REST).at(start, watch)
    t.hold(until=strike)
    t.at(strike + 0.25, OPEN | Pose(head=rot(-6)))
    t.at(strike + 0.32, TONGUE_UP | Pose(head=rot(-8) + pos(0, 0, -0.5)))
    t.at(strike + 0.4, TONGUE_OUT, ease="out")
    t.at(strike + 0.52, TONGUE_UP | Pose(head=rot(-6)), ease="in")
    t.at(strike + 0.62, watch)
    t.hold(until=end)
    t.at(EAT_LENGTH, REST)
    t.add("jaw", "scale", y=between(twitch(0.0, 0.35, length=0.35), strike + 0.7, strike + 1.15, fade=0.05))   # gulp
    t.write()


def croak(mob):
    """The call, a gesture over sitting or floating: the head tilts up a little and the throat swells and empties
    three times. The common frog's vocal sacs are inside the throat, so it swells little."""
    anim = mob.animation("croak", 1.6, "once")
    curve(anim, "head", "rotation", x=between(lambda s: 5.0, 0.0, 1.6, fade=0.25))
    swell = lambda s: 0.25 - 0.25 * np.cos(2 * np.pi * (s - 0.25) / 0.4)   # three swells of 0.4 s from 0.25 s
    own_scale(anim, "jaw", y=lambda s: 1 + between(swell, 0.25, 1.45, fade=0.1)(s))


def sleep(mob):
    """Presses flat (the way in), asleep with slow shallow breaths of the throat (the loop section), then lifts the
    head, rises onto its legs and gives a gulp (the way out)."""
    anim = mob.animation("sleep", 6.2, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.8, FLAT, ease="in_out")
    t.hold(until=4.4)
    t.at(4.8, Pose(body=pos(0, -1, 0), head=rot(2)))     # wakes, the head up
    t.at(5.6, REST, ease="in_out")                        # rises (the hurry stretch)
    t.hold(until=6.2)
    t.add("jaw", "scale", y=between(0.1 + wave(0.1, 1.6, -0.25), 0.8, 4.4, fade=0.2))   # added to the rest scale 1
    t.write()


def tadpole_sleep(mob):
    """Resting on the bottom: the head settles a little and it lies still, the tail now and then stirring (the
    loop), then swims up again. The adult's timing (6.2 s, loop 1.0 to 4.2, getting up 4.8 to 5.6), as the card's
    [play] holds for both."""
    anim = mob.animation("sleep", 6.2, "once")
    t = Timeline(anim, ground=True)
    t.at(0, REST).at(0.8, Pose(head=rot(-4)))
    t.hold(until=4.8)
    t.at(5.6, REST)
    t.hold(until=6.2)
    t.add("tail", "rotation", y=between(wave(6, 1.6), 0.8, 4.4, fade=0.2))
    t.write()
