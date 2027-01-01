"""The common pipistrelle (the main model).

Size: card 0.3 x 0.3 x 0.3 blocks -> about 5 texels each way. The real bat is 4 cm head and body,
far below one texel; like vanilla's bat (a rework, idea.md) it is made at the card's size: 6 long
(head 2 + torso 4), 4 wide, 5 high without the ears. Spread wings span 2 x 6 + 4 = 16 texels,
1.0 block (idea: about 0.9).

The body is built level, as in flight and in the crawl. At rest the bat is on the ground: the wings
are folded down along the flanks (the forearm is the front leg, the wrist on the ground) and the
hands fold back up against them. Hanging is a pose of the animations (behaviour.md).

Part list (texels, w x h x l):
  body               torso 4x3x4, its bottom 1 above the ground
    head             skull 4x3x2 in front of the torso, 1 above its back, so the head reads apart from the body
      muzzle         2x2x1 on the skull's front, bottom flush, centred (note 1)
      ear_right/left ear 2x3x1, its lowest row in the skull, flush with the skull's back, tipped 20 out
    wing_right/left  arm wing plane 3 span x 4 chord, from the shoulder at the torso's side, 3 above the ground
      wing_tip_right/left  hand wing plane 3 x 4 from the wrist
  leg_right/left     foot 1x1x1 under the torso's back corner
  11 boxes (vanilla's bat about 10: head, 2 ears, body, 2 wings, 2 wing tips, feet).

Proportion sheet (against vanilla's bat, whose head is as wide as its body):
  head 4 wide = torso 4 wide; head 2 long of 6 = 0.33 (a short-faced bat)
  ears stand 2 high and are as wide on a 3-high head: big and broad; higher they read as a rabbit's
  arm wing 3 = height of the shoulder above the ground, so the folded wrist stands on the ground

Signature features: the big ears, the dark face and wings against the brown fur (texture), the
wide skin wings in flight.

Face (front of the skull, 4 wide x 3 high, top row first; E eye, M the muzzle box, N the nose painted
on its front top row, D its chin below):
  E . . E   row 0   eyes at the front corners and round them on the sides, above the muzzle
  . N N .   row 1   muzzle box 2x2x1, columns 1-2, 1 in front of the skull
  . D D .   row 2
"""

import numpy as np

from brutalvanilla import gait
from brutalvanilla.animate import REST, Pose, Timeline, between, curve, own_scale, pos, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

SHOULDER = 3          # height of the wing's shoulder above the ground
ARM, HAND, CHORD = 3, 3, 4
FOLD = (0, 0, -80)    # the right arm wing at rest: hanging down along the flank, 10 out so it clears the torso
HAND_FOLD = (0, 0, 160)   # the hand folded back up against the arm
EAR_TILT = (0, 0, -20)

HIP = (0, 1, 1)       # where the feet meet the body: the point the bat hangs from
DROP = 5              # hanging, the body is lifted this much: the muzzle clears the ground
GRIP = DROP + 1       # and the feet, which stand out above the body's end and grip at y 8
BEAT = 0.25           # s per wing beat: 4 a second (the real 10-15 slowed, behaviour.md)
CRAWL = {"hind_left": (0.0, 0.75), "hind_right": (0.5, 0.75)}          # behaviour.md, Gait: the feet
WRISTS = {"wing_left": (0.25, 0.75), "wing_right": (0.75, 0.75)}        # and the wrists between them
CRAWL_LEGS = {"hind_left": "leg_left", "hind_right": "leg_right"}
CRAWL_SPEED = 0.17    # blocks/s: behaviour.toml's ground walk (#253); the clip must cover it
CRAWL_CYCLE = 0.5     # s per crawl cycle, 2 a second: the feet's swing stays under 30 degrees
CRAWL_STRIDE = CRAWL_SPEED * CRAWL_CYCLE                                 # blocks per cycle
WRIST_SWING = 7       # degrees each way the folded wing twists about its front edge (the forearm): the look
WRIST_OUT = -8        # and about this much out, so that its back edge never cuts into the flank
# The twist leaves the wrist (the wing's front bottom corner, under the shoulder) where it is, so the wing
# also slides along the flank: back over the stance as far as the ground goes, 0.75 of the stride.
WRIST_REACH = 0.75 * CRAWL_STRIDE * 16 / 2                               # texels each way, 0.51


def both(**right):
    """A pose for the right side's parts, the left side mirrored."""
    pose = Pose(**right)
    return pose | pose.mirrored()


# Poses (offsets from rest). The arm wing's rest is FOLD (hanging down), so rot(0, 0, 80) spreads it
# level; the hand's rest is HAND_FOLD, so rot(0, 0, -160) straightens it.
SPREAD = both(wing_right=rot(0, 0, 80), wing_tip_right=rot(0, 0, -160), leg_right=rot(-80), ear_right=rot(35))
# Hanging: the body turned head down about the hip, the feet up to the ceiling, all lifted by DROP;
# the folded wings wrapped a little round the chest, the head bent back so the face looks out.
# asleep each wing goes under the belly like a cloak, the arm across the flank, the hand over the belly.
HANG = (Pose(body=rot(-90, about=HIP) + pos(0, DROP, 0), head=rot(35))
        | both(leg_right=rot(-180, about=HIP) + pos(0, GRIP, 0), wing_right=pos(0, 0.6, 0),
                wing_tip_right=rot(0, 0, -150)))
WRAPPED = (HANG | Pose(head=rot(10)) | both(ear_right=rot(30))
           | Pose(wing_right=rot(0, 0, -6) + pos(0, 0.6, 0), wing_tip_right=rot(0, 0, -246),
                  wing_left=rot(0, 0, 2) + pos(0, 0.6, 0), wing_tip_left=rot(0, 0, 254)))
BRAKE = Pose(body=rot(30) + pos(0, 1, 0)) | both(wing_right=rot(0, -35, 60), wing_tip_right=rot(0, 0, -150),
                                                  leg_right=rot(40) + pos(0, 1, 0), ear_right=rot(35))
SWING = (Pose(body=rot(-110, about=HIP) + pos(0, DROP + 0.5, 0), head=rot(20))
         | both(leg_right=rot(-200, about=HIP) + pos(0, GRIP + 0.5, 0), wing_right=rot(0, 0, 60),
                wing_tip_right=rot(0, 0, -110)))
FALL = (Pose(body=rot(-50, about=HIP) + pos(0, DROP - 2, 0))
        | both(leg_right=rot(-120, about=HIP) + pos(0, GRIP - 2, 0), wing_right=rot(0, 0, 50),
               wing_tip_right=rot(0, 0, -90), ear_right=rot(35)))
# The chest sinks between the wrists, about the rump; the wings slide up by as much and stay on the ground.
CROUCH = Pose(body=rot(-8, about=(0, 1, 2))) | both(wing_right=rot(-15, 0, 10) + pos(0, 0.7, 0))
HOP = Pose(body=pos(0, 2, 0)) | both(wing_right=rot(0, 0, 120), wing_tip_right=rot(0, 0, -150),
                                     leg_right=rot(-60) + pos(0, 2, 0), ear_right=rot(35))
TOUCH = Pose(body=rot(10)) | both(wing_right=rot(0, 0, 45), wing_tip_right=rot(0, 0, -90))
POSES = {"crouch": CROUCH, "hop": HOP, "touch": TOUCH, "spread": SPREAD, "hang": HANG, "wrapped": WRAPPED, "brake": BRAKE, "swing": SWING, "fall": FALL}


def walk(mob):
    """The crawl (behaviour.md, Gait): a lateral sequence on the wrists and the feet, each down 75 %."""
    anim = mob.animation("walk", CRAWL_CYCLE, "loop")
    result = gait.walk(mob, anim, CRAWL, stride=CRAWL_STRIDE, legs=CRAWL_LEGS, lift=0.5, body=gait.body_motion(roll=3, heave=0.1))
    # The wrists are the folded wings, which rest turned, so the gait tool cannot key them: each goes
    # from forward to back while down (linear, at the ground's speed) and swings forward lifted.
    for part, (touchdown, duty) in WRISTS.items():
        sign = 1 if part.endswith("right") else -1

        def phase(t, td=touchdown):
            return (np.asarray(t) / anim.length - td) % 1

        def shape(t, d=duty):
            f = phase(t)
            down = 1 - 2 * f / d                     # +1 forward at touchdown to -1 back at lift-off, linear
            back = -1 + (1 - np.cos(np.pi * (f - d) / (1 - d)))
            return np.where(f < d, down, back)

        def lift(t, d=duty, s=sign):
            f = phase(t)
            return np.where(f < d, 0.0, s * 12 * np.sin(np.pi * (f - d) / (1 - d)))

        curve(anim, part, "rotation", x=lambda t: WRIST_OUT + WRIST_SWING * shape(t), z=lift)
        curve(anim, part, "position", z=lambda t: -WRIST_REACH * shape(t))
    gait.follow(anim, "head", "body", lag=0.08, scale=(0, 0, -0.6))
    return result


def breathe(mob):
    """One breath in 0.6 s, 0 to 3.5 % wider: 0.14 texel on the 4-wide torso, a small animal's quick breath."""
    anim = mob.animation("breathe", 0.6, "loop")
    own_scale(anim, "body", x=1.0175 + wave(0.0175, 0.6))


def fly(mob):
    """Four deep beats a second, the hand bent down on the upstroke; at 0 s every
    part is in SPREAD. One beat, the body still: the flight itself is the game's."""
    length = BEAT
    anim = mob.animation("fly", length, "loop")
    angle = lambda t: 2 * np.pi * np.asarray(t) / BEAT
    stroke = lambda t: -np.sin(angle(t))                       # +1 top, -1 bottom; down first
    up = lambda t: np.sin(angle(t)) ** 2 * (np.sin(angle(t)) < 0)   # the upstroke's half
    for side, sign in (("right", 1), ("left", -1)):
        curve(anim, f"wing_{side}", "rotation", z=lambda t, s=sign: s * (80 + 50 * stroke(t)))
        curve(anim, f"wing_tip_{side}", "rotation", z=lambda t, s=sign: s * (-160 - 30 * up(t)))
        curve(anim, f"leg_{side}", "rotation", x=-80)
        curve(anim, f"ear_{side}", "rotation", x=35)


def take_off(mob):
    """From the crawl: a crouch on the wrists, a hop up as the wings open, one beat, into fly's first pose."""
    anim = mob.animation("take_off", 0.85, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05}
    t.at(0, REST).at(0.25, CROUCH, ease="in").at(0.5, HOP, ease="out", lag=tips)
    t.at(0.78, SPREAD, lag=tips)
    beat = lambda size: between(wave(size, 0.35, -0.5 / 0.35), 0.5, 0.85, fade=0.05)
    t.add("wing_right", "rotation", z=beat(40))
    t.add("wing_left", "rotation", z=beat(-40))
    t.write()


def land(mob):
    """Onto the ground, from fly's first pose: the wings brake forward, the body rears with the feet
    forward, touches down, gives, and the wings fold to the flanks."""
    anim = mob.animation("land", 1.1, "once")
    t = Timeline(anim)
    tips = {"wing_tip_right": 0.06, "wing_tip_left": 0.06}
    t.at(0, SPREAD).at(0.3, BRAKE, ease="out", lag=tips).at(0.6, TOUCH, ease="in", lag=tips)
    t.at(1.0, REST, ease="out", lag=tips).hold(until=1.1, lag={})
    t.write()


ROOST_LOOP = (2.5, 4.5)   # the card's [play]: one sleeping breath of 2 s


def roost(mob):
    """From fly's first pose: the wings brake, the body and feet swing head down about the hip as the
    feet reach the ceiling, a little past and back; the wings wrap round the chest and the head tucks.
    Asleep (the loop section): one slow breath. Then the head looks round, the feet let go,
    it falls head first and turns level as the wings open, into fly's first pose."""
    anim = mob.animation("roost", 7.0, "once")
    t = Timeline(anim, tolerance={"rotation": 0.1, "position": 0.01, "scale": 0.001})
    tips = {"wing_tip_right": 0.05, "wing_tip_left": 0.05, "head": 0.05}
    t.at(0, SPREAD).at(0.25, BRAKE, ease="out", lag=tips).at(0.55, SWING, ease="in", lag=tips)
    t.at(0.9, HANG, ease="out", lag=tips).at(2.1, WRAPPED, lag={"head": 0.2}).hold(until=5.0, lag={})
    t.at(5.9, HANG).hold(until=6.2)
    t.at(6.5, FALL, ease="in", lag={"wing_tip_right": 0.05, "wing_tip_left": 0.05})
    t.at(7.0, SPREAD)
    t.add("body", "scale", x=between(wave(0.02, 2.0, -2.5 / 2.0), 2.3, 4.7, fade=0.2))
    t.add("head", "rotation", y=between(wave(15, 1.0), 5.0, 6.0, fade=0.2))   # looks round as it wakes
    t.write()


def ear_flick(mob):
    for side, sign in (("right", -1), ("left", 1)):
        anim = mob.animation(f"ear_flick_{side}", 0.4, "once")
        curve(anim, f"ear_{side}", "rotation", x=twitch(0.05, 18), z=twitch(0.05, 10 * sign))


def build(form=None):
    mob = Model("common_pipistrelle")
    body = mob.add(Part("body", pivot=(0, 2, 0)))
    torso = body.add(Box("torso", (4, 3, 4))).at((-2, 1, -2))

    head = body.add(Part("head", pivot=(0, 3, -2)))
    skull = head.add(Box("skull", (4, 3, 2))).attach(torso, "front", align=["top"], offset={"top": 1})
    head.add(Box("muzzle", (2, 2, 1))).attach(skull, "front", align=["bottom"])   # note 1: the face reads with a snout
    ear = head.add(Part("ear_right", rotation=EAR_TILT))
    shell = ear.add(Box("ear_right", (2, 3, 1)))   # its lowest row stands in the skull, so the tilt opens no gap
    shell.attach(skull, "top", align=["right", "front"], offset={"back": 1, "bottom": 1})
    ear.pivot = (1, 5, -3)   # on the skull's top, the middle of the ear's foot
    head.add(mirror(ear))

    wing = body.add(Part("wing_right", pivot=(2, SHOULDER, -2), rotation=FOLD))
    wing.add(Box("wing_right", (ARM, 0, CHORD))).at((2, SHOULDER, -2))
    tip = wing.add(Part("wing_tip_right", pivot=(2 + ARM, SHOULDER, -2), rotation=HAND_FOLD))
    tip.add(Box("wing_tip_right", (HAND, 0, CHORD))).at((2 + ARM, SHOULDER, -2))
    body.add(mirror(wing))

    leg = mob.add(Part("leg_right"))
    foot = leg.add(Box("leg_right", (1, 1, 1))).attach(torso, "bottom", align=["right", "back"])
    leg.pivot = (2, 1, 1)   # the foot's top outer front edge, under the hip
    mob.add(mirror(leg))
    walk(mob)
    breathe(mob)
    fly(mob)
    take_off(mob)
    land(mob)
    roost(mob)
    ear_flick(mob)
    mob.add_texture(mob.name, texture.paint(mob))
    mob.add_texture(f"{mob.name}_blink", texture.paint(mob, blink=True))
    return mob
