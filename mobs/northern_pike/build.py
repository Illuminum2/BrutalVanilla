"""The northern pike (the main model).

Size: 28 long, 5 high, 4 wide texels (note 2: longer than vanilla's salmon, about 25),
not counting the fins. The body's belly sits at y 2 so the belly fins stay above y 0.

Part list (texels, w x h x l), front (-z) to back:
  body              trunk 4x5x9, z -5..4
    head            skull 4x5x4, z -8..-4 (1 into the trunk for the turn); bill 4x2x5, z -13..-8, the
                    flat duck bill, two texels below the forehead
      jaw           4x1x6, z -14..-8: the lower jaw, one texel longer than the bill, hinged under the
                    eye; its teeth hidden in the bill until it opens
    fin_right/left  pectorals, planes 3x0x3 behind the gills, low on the side
    pelvic_fin_right/left  planes 2x0x2 under the middle of the belly
    tail            stock 2x4x8, z 3..11, 1 into the trunk for the wag
      fin_top       dorsal, plane 0x3x4 on the stock, set far back
      fin_bottom    anal, plane 0x3x3 under the stock, opposite the dorsal
      tail_fin      plane 0x7x4, z 10..14, forked
  The outlines of the upright fins are cleared texels (texture.py).

Proportion sheet (against the total length 28):
  head 10 (jaw tip to the gill line) = 0.36; real pike about 0.25 to 0.3, vanilla salmon 3/25 = 0.12
  body depth 5 = 0.18; real pike about 0.16
  the back and belly fins start at z 5, 19 texels behind the jaw tip = 0.68 of the length
  tail fin 7 high = 1.4 x the body depth

Signature features: the long flat duck-bill snout with the lower jaw jutting, the
length, and the back and belly fins set far back by the tail.
"""

from brutalvanilla.animate import REST, Pose, Timeline, between, curve, rot, twitch, wave
from brutalvanilla.build import Box, Model, Part, mirror

import texture

BELLY = 2   # y of the belly

# Rotations: +y turns a part's right side forwards, so -y on fin_right sweeps its tip back;
# +x tips a part's top backwards, so -x drops the front of the jaw: the mouth opens.
# The attack: a slow S-bend (head right, tail left), then one hard beat the other way. It keys the
# body, the tail and the head only; the fins are the swim's, and the game carries the burst (travel).
COIL = Pose(body=rot(0, 10, 0), head=rot(0, -4, 0), tail=rot(0, -28, 0))
STRIKE = Pose(body=rot(0, -8, 0), head=rot(8, 3, 0), tail=rot(0, 26, 0), jaw=rot(-28, 0, 0))
# Lurking: the paired fins drawn in half way and held, the tail cocked a little to one side, ready
# to coil; the body stays straight and still.
TENSE = Pose(fin_right=rot(0, -18, 6), fin_left=rot(0, 18, -6),
             pelvic_fin_right=rot(0, -10, 6), pelvic_fin_left=rot(0, 10, -6),
             tail=rot(0, -5, 0))
POSES = {"coil": COIL, "strike": STRIKE, "tense": TENSE}

# Amplitude and phase lag (behaviour.md); the head counters the body.
WAVE = {"body": (4, 0.0), "head": (-3, 0.05), "tail": (15, 0.15), "tail_fin": (22, 0.30)}
LOOP = {"rotation": 0.1, "position": 0.01}   # tolerance for loop sections, tighter than their seam check


def swim(mob):
    """A wave from the middle of the body to the tail, the head held nearly straight. One beat takes
    0.65 s, chosen by eye at the plan's 3.4 blocks/s: 0.36 s looked frantic (#253)."""
    length = 0.65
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
    anim = mob.animation("breathe", 2.0, "loop")
    curve(anim, "head", "scale", x=1.015 + wave(0.015, 2.0))      # 0 to 3 % wider, 0.12 texel
    curve(anim, "jaw", "rotation", x=-1.5 + wave(1.5, 2.0))        # open 3 degrees at 1.5 s, shut at 0.5 s


def sway(mob):
    """Holding its place: one slow scull of the paired fins, out of phase, and one drift of the back,
    belly and tail fins in 3 s. Fins only, so it rests while the fish swims."""
    anim = mob.animation("sway", 3.0, "loop")
    curve(anim, "fin_right", "rotation", y=wave(10, 3.0), z=wave(6, 3.0, 0.25))
    curve(anim, "fin_left", "rotation", y=-wave(10, 3.0, 0.5), z=-wave(6, 3.0, 0.75))
    curve(anim, "pelvic_fin_right", "rotation", y=wave(8, 3.0, 0.25))
    curve(anim, "pelvic_fin_left", "rotation", y=-wave(8, 3.0, 0.75))
    curve(anim, "fin_top", "rotation", y=wave(4, 3.0))
    curve(anim, "fin_bottom", "rotation", y=wave(4, 3.0, 0.3))
    curve(anim, "tail_fin", "rotation", y=wave(3, 3.0))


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
    """Dead still in ambush: the fins draw in and the tail cocks (0 to 1 s), held with only one slow
    drift of the pectorals (the loop section, 1 to 3 s), then back to rest."""
    t = Timeline(mob.animation("lurk", 4.0, "once"), tolerance=LOOP)
    t.at(0, REST).at(0.8, TENSE, lag={"pelvic_fin_right": 0.15, "pelvic_fin_left": 0.15})
    t.hold(until=3.1, lag={})
    t.at(3.9, REST, lag={"tail": 0.1})
    t.add("fin_right", "rotation", y=between(wave(2, 2.0), 0.6, 3.4))
    t.add("fin_left", "rotation", y=between(-wave(2, 2.0, 0.5), 0.6, 3.4))
    return t.write()


def build(variant=None):
    mob = Model("northern_pike")
    body = mob.add(Part("body", pivot=(0, BELLY + 2, -2)))
    body.add(Box("trunk", (4, 5, 9))).at((-2, BELLY, -5))

    head = body.add(Part("head", pivot=(0, BELLY + 2, -5)))
    head.add(Box("skull", (4, 5, 4))).at((-2, BELLY, -8))
    head.add(Box("bill", (4, 2, 5))).at((-2, BELLY + 1, -13))
    jaw = head.add(Part("jaw", pivot=(0, BELLY + 1, -8)))
    jaw.add(Box("jaw", (4, 1, 6))).at((-2, BELLY, -14))
    jaw.add(Box("teeth", (2, 1, 4))).at((-1, BELLY + 1, -12))

    # pectorals behind the gill, angled out and down; pelvics under the middle
    fin = body.add(Part("fin_right", pivot=(2, BELLY + 1, -4), rotation=(0, 20, -30)))
    fin.add(Box("fin_right", (3, 0, 3))).at((2, BELLY + 1, -4))
    body.add(mirror(fin))
    pelvic = body.add(Part("pelvic_fin_right", pivot=(1, BELLY, 1), rotation=(0, 15, -20)))
    pelvic.add(Box("pelvic_fin_right", (2, 0, 2))).at((1, BELLY, 1))
    body.add(mirror(pelvic))

    tail = body.add(Part("tail", pivot=(0, BELLY + 2, 4)))
    tail.add(Box("stock", (2, 4, 8))).at((-1, BELLY + 1, 3))
    top = tail.add(Part("fin_top", pivot=(0, BELLY + 5, 5)))
    top.add(Box("fin_top", (0, 3, 4))).at((0, BELLY + 5, 5))
    bottom = tail.add(Part("fin_bottom", pivot=(0, BELLY + 1, 5)))
    bottom.add(Box("fin_bottom", (0, 3, 3))).at((0, BELLY - 2, 5))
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
