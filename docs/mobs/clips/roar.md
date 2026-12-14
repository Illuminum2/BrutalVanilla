# roar

An action: a loud call with the mouth open
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

A roaring animal raises the head and stretches the neck, opens the mouth
and calls in pulses (a red deer's roar, a lion's, a bull walrus's bellow).
The walrus bull also makes knocks and bell-like sounds under water, with
its throat pouches; the clip is the bellow in air (Wikipedia, from memory
for the pulses).

- **Big cats** take a breath with the head up a little, then roar with
  the head pushed forward and down, the mouth wide, the ears flattened,
  the body heaving the sound out in pulses; the roar lasts 1 to 2 s
  (general knowledge).

From memory, not checked against footage: a lion roars standing or
lying, the head lowered a little and pushed forward, the belly pumping;
the roar is a series of grunts, the mouth opening wide on each, getting
shorter towards the end.

From memory of big cats: a breath in with the head a little up, then the
call with the jaw wide and the ears back while the flanks push the air
out in a few heaves; the head lowers through the call in a tiger, lifts
in the sabre-toothed tiger as made here.

General knowledge, not checked against footage:

- **Red deer stag**: neck stretched forward and up, jaw open, two or
  three bellows, the neck pumping with each.
- **Donkey**: the bray, a "hee" on the in-breath and a "haw" on the
  out-breath, several in a row; head and neck forward and a little up,
  the jaw wide, the upper lip curled, the ears laid back. The head pumps
  with each breath; then it settles.

## Shape

1. **Way in**, about 0.6 s, ease `out`: the head up (walrus 26 degrees),
   the body a little up in front, the jaw open (16 degrees).
2. **The loop section**: the pulses of the call, each a further opening
   of the jaw (4 degrees) and a small push of the head (2), 0.6 s each;
   three pulses, `loop = [1.0, 2.8]`.
3. **Way out**, about 0.6 s.

Claim the head and the jaw: their pose is the point.

The tiger's, 2.6 s, `Timeline(planted=LEGS)`:

1. **Breath in**, 0 to 0.4 s: `INHALE`, the head up 6 and back, the body
   0.4 back.
2. **The roar**, 0.65 to 1.75 s: `ROARING`, the jaw open 38 degrees, the
   head down 6 and forward, the ears back 26; two heaves:
   `head x = between(wave(2, 0.55), 0.7, 1.75, fade=0.1)` and the body's
   z `wave(-0.3, 0.55, 0.1)`.
3. **Settling**, to rest by 2.4 s, the ears 0.08 s late.

The lion's (`mobs/lion/build.py`, `roar`), 3.6 s, legs planted:

1. **Way in**, 0 to 0.42 s: the head 12 degrees down and 0.8 texel
   forward, the jaw a little open, ears back 12, the body 0.3 texel down.
   Every lagged part arrives by 0.48, before the loop.
2. **Hold** (the loop section, 0.5 to 3.0 s): five grunts of 0.5 s, all
   formulas of that period: the jaw `-12 + wave(-12, 0.5)` (0 to 24
   degrees open), the head nodding with it 3 degrees, the body's scale x
   pumping 2 %, the mane 2 degrees later.
3. **Way out**, to 3.5 s: jaw shut, head up.

```toml
[play]
roar = { loop = [0.5, 3.0], claims = ["head", "jaw"] }
```

- The jaw must be a part visible at rest (a box or a plane under the
  muzzle), so nothing pops out of the face when it opens.
- Claim the head: the game's look-turn would otherwise turn it away
  mid-roar.

The sabre-toothed tiger's, 2.6 s, feet planted:

1. **Inhale**, to 0.4 s: head up 4 degrees, body back 0.4.
2. **The call**, 0.65 to 1.75 s: jaw open 50 degrees, ears back 22; the
   head nods `between(wave(2, 0.55), 0.7, 1.75, fade=0.1)` and the body
   heaves forward and back with the same period.
3. **Close and settle**, to 2.4 s, the ears 0.08 s late.

```toml
[play]
roar = { claims = ["head", "jaw", "ear_right", "ear_left"] }
```

1. **Way in**, about 0.6 s: into the pose, ears and tail late.
2. **The calls**, the loop section: the pose held, with head, neck and
   jaw pumping in one period per call, each with a later phase.
3. **Way out**, about 0.7 s: back to rest.

```python
t = Timeline(anim, planted=ALL_LEGS, tolerance={"rotation": 0.05})
t.at(0, REST).at(0.6, BRAY, ease="in_out", lag=LATE)    # BRAY = neck rot(8), head rot(38), jaw rot(-20), ears back
t.hold(until=4.9, lag={})
t.at(5.6, REST, ease="in_out", lag=LATE)
pump = lambda f: between(f, 0.7, 4.9, fade=0.2)
t.add("jaw", "rotation", x=pump(wave(10, 1.2, 0.25)))
t.add("head", "rotation", x=pump(wave(6, 1.2)))
t.add("neck", "rotation", x=pump(wave(3, 1.2, 0.1)))
```

| Mob | Call | Loop section |
|---|---|---|
| Red deer | 0.9 s | 0.9 to 3.6, three bellows |
| Donkey | 1.2 s, one hee-haw | 1.0 to 4.6, three hee-haws |

- Start the loop section after the pump's fade-in is over, not at its
  end: at 0.9 s, where the fade had just finished, the donkey's head
  kinked by 5.8 degrees a second across the seam; at 1.0 s, 3.2.
- Claim the head and the ears: the stretched head and the laid-back ears
  are the point.

## Examples

None the owner has called good yet. The walrus's (`mobs/walrus/build.py`, `roar`).

## What went wrong before

- tiger: a body offset downwards in the poses (y −0.2, +0.3) sank the
  feet into the ground; move the body only along z and plant the legs.

- **A fade that ends at the loop's edge kinks the seam** (lion): with
  `between(f, 0.5, 3.0, fade=0.1)` the jaw sped up 63 degrees per second
  across the seam. Start the formula 0.1 s before the loop and end it
  0.1 s after (`between(f, 0.4, 3.1)`), so it is at full strength at
  both ends: kink 8 degrees per second.
- **The jaw as a box looked like a beard** (lion, note 9): the
  contributor asked for a flat plane under the muzzle (4x3, the inside of
  the mouth painted dark on its upper side). It opens as well as the box.

- A jaw that opens wide shows its top face and the muzzle's underside,
  hidden at rest (sabre-toothed tiger): paint them as the inside of the
  mouth (dark), or they show in the coat's colour.
