# sleep

An action: settling into the sleep pose, sleeping (the loop section),
and getting up after a night's rest
([vocabulary](../../style/animations.toml)). Draft, 2026-12-05.

## What the animal does

From the mobs' own `behaviour.md` and feedback notes, not checked again
here:

- **Cattle, bison, goats** go down front first: onto the knees, then the
  hind end sinks. They get up hind end first.
- **Bears** fold the forelegs forward and the hind legs back and lie on
  the belly.
- **Herons** and other waders sleep standing on one leg, the neck
  folded and the head tucked back.

Getting up is slower than lying down, and ends in a stretch or a shake.

## Shape

One clip, the bison's times for 18 s:

1. **Way in**, 0 to 3.3 s: a look at the spot, the knees bend, it drops
   onto them (ease in: the weight falls), a short hold, the hocks bend,
   the hind end sinks, then the head and ears settle.
2. **Asleep**, the loop section, 4.0 to 10.0 s: its own slow breath,
   `wave(0.015, 3.0)` on the body's width (one breath in 3 s, two in the
   loop), the head rising 1 degree with it, one ear twitch and one tail
   flick well inside the section.
3. **Waking**, 10.4 to 12.8 s: the head comes up and looks round.
4. **Getting up**, 12.8 to 16.6 s: the way in backwards, about 1.4 times
   as long. This is the hurry stretch.
5. **The shake**, 16.6 to 17.9 s: a wave of period 0.22 s that dies away
   over 1.1 s, starting at the head and reaching each part further back
   a little later (head 0, ears 0.1, mane 0.12, tail 0.22 s).

```toml
[play]
sleep = { loop = [4.0, 10.0], hurry = { from = 12.8, to = 16.6, least = 1.2 }, claims = ["body", "head", "..."] }
```

- `Timeline(anim, ground=True)`: the legs fold through poses whose ends
  would pass below the ground in between.
- Claim every part the pose moves: nothing else may play on a lying
  body, which is why the clip brings its own breath.
- The loop's two ends lie after the last lag has arrived and before the
  waking begins, a whole number of breaths apart.
- A threat while asleep plays the hurry stretch faster, so the stretch
  is the getting up alone: no look round before it, no shake inside it
  ([hurrying an action](../animating.md#hurrying-an-action)).

Poses that worked, each on one-box legs:

- **Bison**: kneeling is the body pitched about the hind hips
  (`rot(-23, about=HIND_HIPS)`), forelegs folded `rot(-80)`, hind legs
  countering with `rot(23)`.
- **Bear**: forelegs about 86 degrees forward with `pos(0, -1.5, 0)`,
  hind legs back at -90, the body 4 texels down. On the way up the
  body's tilt adds to the folded hind legs: key them at -100 so they
  stay at -90 to the ground.
- **Ibex**: forelegs back and hind legs forward by 90 degrees, then slid
  apart along the body so they do not share faces. One kneeling pose
  (body 30 degrees about the hind hips) serves both ways.
- **Heron**: `Timeline(planted=...)` keeps the standing foot on its spot
  while the body shifts and sinks. Resting on one leg needs an ankle: a
  lower shank part of its own, straight at rest.

## What went wrong before

- **Three clips** (`fall_asleep`, `sleep`, `wake_up`; mountain bear,
  ibex, heron, 2026-11): the first ended in a held pose the game had to
  freeze, and the joins between them had to match by hand. It is one
  action now; a mob that still has the three keeps their poses.
- **Leg ends through the ground on the way down** (bison, 2026-12): leg
  rotation and body drop blended in step. `ground=True`.
- **Hanging planes in the ground** (bison): when the body tips nose
  down, beard and mane swing into the ground with it. Fold them in that
  pose (beard `rot(60)`, mane `rot(-75)`).
- **A lag on the last pose runs past the clip's end** (bison): leave
  room after the last pose for the longest lag.
- **A form's longer parts** (ibex): the old form's beard went 1.5 texels
  into the ground in the lying pose. Run `measure --pose` on every form.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`,
`sleep`, `lie_down`, `get_up`) is the first made as one action with a
hurry stretch. In the prototype's run in the game (2026-12-05), hit
while asleep, it got up through the stretch and then attacked, the two
never adding up.

Went wrong on the rhinoceros (2026-12): a part of the body under the
ground lifts the whole mob. Its old sleep pose had the chin 1 texel in
the ground; with `ground=True` the body then floated 1 texel for the
whole sleep, with no warning. Measure the pose first (`measure --pose`:
"lowest point") and raise the part (head 7 -> 12 degrees) until nothing
but the legs is below 0.

The rhinoceros's (`mobs/rhinoceros/build.py`, 2026-12) is its three old
clips end to end, 19.4 s: way in to 3.4 s, loop 3.4 to 11.4 s (two
breaths of 4 s as a rise of the body by 0.24 texel, `1 - cos`, so both
ends of the loop lie at the bottom of a breath with no speed and no fade
is needed), waking to 13.8 s, getting up front first to 17.35 s (the
hurry stretch), the head shake after it. `ground=True` replaced its
hand-made tucks of the legs with nothing else changed.
