"""The northern pike (the main model).

Size: 28 long, 5 high, 4 wide texels (note 2: longer than vanilla's salmon, about 25),
not counting the fins. The body's belly sits at y 1 so the belly fins stay above y 0.

Part list (texels, w x h x l), front (-z) to back:
  body              trunk 4x5x12, z -7..5
    head            skull 4x4x3, z -10..-7; bill 4x1x3 (upper, flat), z -13..-10
      jaw           4x1x4, z -14..-10: the lower jaw, one texel longer than the bill
    fin_right/left  pectorals, planes 2x0x3 behind the head, low on the side
    pelvic_fin_right/left  planes 2x0x2 under the middle of the belly
    tail            peduncle 2x3x6, z 4..10, sunk 1 into the trunk for the wag
      fin_top       dorsal, plane 0x3x4 on the tail, set far back
      fin_bottom    anal, plane 0x2x3 under the tail, opposite the dorsal
      tail_fin      plane 0x7x4, z 10..14
  12 boxes.

Proportion sheet (against the total length 28):
  head 7 (jaw tip to gill) = 0.25; real pike about 0.25, vanilla salmon 3/25 = 0.12
  body depth 5 = 0.18; real pike about 0.16
  the back and belly fins start at z 5, 19 texels behind the jaw tip = 0.68 of the length
  tail fin 7 high = 1.4 x the body depth

Signature features: the long flat duck-bill snout with the lower jaw jutting, the
length, and the back and belly fins set far back by the tail.

Face (front of the head, 4 wide; B bill, J jaw, S skull behind, E eye on the skull's side):
  S S S S   y 5   skull top, flush with the back
  E S S E   y 4   eyes at the skull's top front corners, x -2 and +1, on the sides
  B B B B   y 3   bill, z -13..-10
  J J J J   y 2   jaw, z -14..-10
"""

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 1   # y of the belly

# Rotations: +y turns a part's right side forwards, so -y on fin_right sweeps its tip back;
# +x tips a part's top backwards, so -x drops the front of the jaw: the mouth opens.
# The attack: a slow S-bend (head right, tail left), then one hard beat the other way. It keys the
# body, the tail and the head only; the fins are the swim's, and the game carries the burst (travel).
COIL = Pose(body=rot(0, 10, 0), head=rot(0, -4, 0), tail=rot(0, -28, 0))
STRIKE = Pose(body=rot(0, -8, 0), tail=rot(0, 26, 0), jaw=rot(-28, 0, 0))
# Lurking: the paired fins drawn in half way and held, the tail cocked a little to one side, ready
# to coil; the body stays straight and still.
TENSE = Pose(fin_right=rot(0, -18, 6), fin_left=rot(0, 18, -6),
             pelvic_fin_right=rot(0, -10, 6), pelvic_fin_left=rot(0, 10, -6),
             tail=rot(0, -5, 0))
POSES = {"coil": COIL, "strike": STRIKE, "tense": TENSE}

WAVE = {"body": (3, 0.0), "tail": (12, 0.15), "tail_fin": (18, 0.30)}   # amplitude, phase lag (behaviour.md)
LOOP = {"rotation": 0.1, "position": 0.01}   # tolerance for loop sections, tighter than their seam check


def swim(mob):
    """A wave from the middle of the body to the tail. One beat covers 0.7 of the 1.75-block body:
    0.7 x 1.75 / 3.4 blocks/s (the plan) = 0.36 s (#253)."""
    length = 0.36
    anim = mob.animation("swim", length, "loop")
    for part, (amount, lag) in WAVE.items():
        curve(anim, part, "rotation", y=wave(amount, length, -lag))
    curve(anim, "fin_right", "rotation", y=-25 + wave(4, length, -0.2), z=8)
    curve(anim, "fin_left", "rotation", y=25 - wave(4, length, -0.2), z=-8)
    curve(anim, "pelvic_fin_right", "rotation", y=-15)
    curve(anim, "pelvic_fin_left", "rotation", y=15)
    curve(anim, "fin_top", "rotation", y=wave(6, length, -0.35))
    curve(anim, "fin_bottom", "rotation", y=wave(6, length, -0.35))


def breathe(mob):
    """The gill beat, one in 2 s: the jaw drops a hair and closes, and the head (gill covers and jaw
    together) is widest as the mouth shuts and the water is pressed out over the gills."""
    anim = mob.animation("breathe", 4.0, "loop")
    curve(anim, "head", "scale", x=1.015 + wave(0.015, 2.0))      # 0 to 3 % wider, 0.12 texel
    curve(anim, "jaw", "rotation", x=-1.5 + wave(1.5, 2.0))        # open 3 degrees at 1.5 s, shut at 0.5 s


def sway(mob):
    """Holding its place: the paired fins scull slowly out of phase, the back and belly fins tremble,
    the tail fin drifts a few degrees. Fins only, so it rests while the fish swims."""
    anim = mob.animation("sway", 4.0, "loop")
    curve(anim, "fin_right", "rotation", y=wave(10, 1.0), z=wave(6, 1.0, 0.25))
    curve(anim, "fin_left", "rotation", y=-wave(10, 1.0, 0.5), z=-wave(6, 1.0, 0.75))
    curve(anim, "pelvic_fin_right", "rotation", y=wave(8, 1.0, 0.25))
    curve(anim, "pelvic_fin_left", "rotation", y=-wave(8, 1.0, 0.75))
    curve(anim, "fin_top", "rotation", y=wave(4, 0.5))
    curve(anim, "fin_bottom", "rotation", y=wave(4, 0.5, 0.3))
    curve(anim, "tail_fin", "rotation", y=wave(3, 2.0))


def fin_flick(mob):
    """A gesture: one pectoral fin flicks out 25 degrees and back, with a small rebound."""
    for side, sign in (("right", 1), ("left", -1)):
        anim = mob.animation(f"fin_flick_{side}", 0.5, "once")
        curve(anim, f"fin_{side}", "rotation", y=twitch(0.05, 25 * sign, length=0.4))


def attack(mob):
    """The strike: coil slowly, one hard beat forward with the jaw open, snap shut, settle."""
    t = Timeline(mob.animation("attack", 1.2, "once"))
    t.at(0, REST).at(0.45, COIL)
    t.at(0.6, STRIKE, ease="out")
    t.at(0.72, STRIKE | Pose(jaw=rot(0, 0, 0)), ease="in")
    t.at(1.2, REST, ease="settle", amount=0.08, lag={})
    return t.write()


def lurk(mob):
    """Dead still in ambush: the fins draw in and the tail cocks (0 to 1 s), held with only a tremble
    of the paired fins (the loop section, 1 to 3 s), then back to rest."""
    t = Timeline(mob.animation("lurk", 4.0, "once"), tolerance=LOOP)
    t.at(0, REST).at(0.8, TENSE, lag={"pelvic_fin_right": 0.15, "pelvic_fin_left": 0.15})
    t.hold(until=3.1, lag={})
    t.at(3.9, REST, lag={"tail": 0.1})
    t.add("fin_right", "rotation", y=between(wave(2, 0.5), 0.6, 3.4))
    t.add("fin_left", "rotation", y=between(-wave(2, 0.5, 0.5), 0.6, 3.4))
    return t.write()


def build(variant=None):
    mob = Model("northern_pike")
    body = mob.add(Part("body", pivot=(0, BELLY + 2, -2)))
    trunk = body.add(Box("trunk", (4, 5, 12))).at((-2, BELLY, -7))

    head = body.add(Part("head", pivot=(0, BELLY + 2, -7)))
    head.add(Box("skull", (4, 4, 3))).at((-2, BELLY + 1, -10))
    head.add(Box("bill", (4, 1, 3))).at((-2, BELLY + 2, -13))
    jaw = head.add(Part("jaw", pivot=(0, BELLY + 2, -8)))
    jaw.add(Box("jaw", (4, 1, 4))).at((-2, BELLY + 1, -14))

    # pectorals behind the gill, angled out and down; pelvics under the middle
    fin = body.add(Part("fin_right", pivot=(2, BELLY + 1, -6), rotation=(0, 20, -30)))
    fin.add(Box("fin_right", (2, 0, 3))).at((2, BELLY + 1, -6))
    body.add(mirror(fin))
    pelvic = body.add(Part("pelvic_fin_right", pivot=(1, BELLY, 1), rotation=(0, 15, -20)))
    pelvic.add(Box("pelvic_fin_right", (2, 0, 2))).at((1, BELLY, 1))
    body.add(mirror(pelvic))

    tail = body.add(Part("tail", pivot=(0, BELLY + 2, 5)))
    tail.add(Box("peduncle", (2, 3, 6))).at((-1, BELLY + 1, 4))
    top = tail.add(Part("fin_top", pivot=(0, BELLY + 4, 5)))
    top.add(Box("fin_top", (0, 3, 4))).at((0, BELLY + 4, 5))
    bottom = tail.add(Part("fin_bottom", pivot=(0, BELLY + 1, 6)))
    bottom.add(Box("fin_bottom", (0, 2, 3))).at((0, BELLY - 1, 6))
    tail_fin = tail.add(Part("tail_fin", pivot=(0, BELLY + 2, 10)))
    tail_fin.add(Box("tail_fin", (0, 7, 4))).at((0, BELLY - 1, 10))
    mob.add_texture("northern_pike", texture.paint(mob))
    swim(mob)
    breathe(mob)
    sway(mob)
    fin_flick(mob)
    attack(mob)
    lurk(mob)
    return mob
