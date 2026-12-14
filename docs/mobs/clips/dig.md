# dig

An action: scraping the ground with the front paws in turn, nose down
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From general knowledge: a cat or a fox digging stands on its hind legs'
spot, the front low over the hole, and scrapes fast with the forepaws in
turn, each reaching forward and pulling back under the chest; the head
looks into the hole. The sand cat digs prey out of the sand and its day
burrow this way.

General knowledge, not measured: a reindeer craters through snow to
reach lichen with one front hoof, several strokes back and down, the
head lowered to watch the spot, then the muzzle goes into the hole. A
burrowing animal (badger, marmot) uses both front paws in turn and keeps
going for longer.

From general knowledge, not measured: foxes, badgers and other diggers
keep the hind legs planted, tip the front down and scrape with the
forepaws in turn, fast (several strokes a second for a small fox), the
earth thrown back under the belly. The tail is held up out of the way.

- **Sea turtles** nest in two phases: the front flippers sweep out a
  body pit, then the hind flippers scoop the egg chamber, one after the
  other, and finally push sand back (memory, Commons photos).

## Shape

1. **Way in**, about 0.4 s: the front goes down (the body turned about
   10 degrees nose down about the hind hips), the head down about 30
   degrees and turned a little, the ears back against the sand.
2. **The hold**, the loop section: the strokes. Per forepaw a sine on its
   pitch, half a period apart:
   `x = between(wave(30, 0.4, phase), start, end, fade=0.1)`, phases 0
   and 0.5; the head bobs at twice the rate (`wave(3, 0.2)`), the body
   rolls a little with the strokes (`z = wave(2, 0.4)`). At least three
   strokes of each paw.
3. **Way out**, about 0.5 s: up again.

```toml
[play]
dig = { loop = [0.6, 2.2], claims = ["head", "front_leg_right", "front_leg_left"] }
```

- Plant the hind legs (`planted=HIND`) and give `ground=True`, so the
  lowered front's legs are drawn up instead of sinking.

1. **Way in**, 0 to 1.2 s: the neck and head down to look at the spot
   (`LOOK`), and the first stroke.
2. **Strokes**, the loop section: the hoof reaches forward and up
   (`PAW_REACH`, ease `out`), then scrapes back along the ground
   (`PAW_SCRAPE`, ease `in`), one stroke in 0.6 s.
3. **Way out**: back to `LOOK`, the muzzle into the hole (the graze
   pose), a short hold, back to rest.

```python
t = Timeline(anim, planted=("front_leg_left", "hind_leg_right", "hind_leg_left"))
t.at(0, REST).at(0.6, LOOK, ease="in_out", lag=LATE)
for start in (0.6, 1.2, 1.8, 2.4):
    t.at(start + 0.25, PAW_REACH, ease="out").at(start + 0.6, PAW_SCRAPE, ease="in")
```

```toml
[play]
dig = { loop = [1.2, 3.0], claims = ["head", "front_leg_right"] }   # three strokes
```

- Plant the other three legs on the timeline; the pawing leg is claimed,
  so the clip does not play over the walk.
- The loop section's ends sit on the scrape's end, where the hoof turns
  round: `measure` reports a large kink there (about 450 degrees per
  second on the reindeer), which is the stroke's own reversal, the same
  at every stroke, not a fault.
- `PAW_SCRAPE` keeps the hoof 0.4 texel up (`pos(0, 0.4, 0)`), so it
  brushes the ground instead of sinking into it.

The fennec's, 2.6 s:

1. **Way in**, 0.35 s: `body=rot(-10, about=HIND_HIPS)`, head down,
   tail up, the front legs `pos(0, 1, 0)` so the lowered front does not
   push them into the ground.
2. **Hold**, the loop section 0.5 to 2.0 s: each forepaw
   `-6 + 24 sin(2 pi (t / 0.3 + phase))` degrees, the two half a period
   apart, with a lift `0.6 max(0, sin(... + 0.25))` texel as the paw
   comes forward; a small nod of the head at the same rate. Five strokes
   of each paw: the section is a whole number of periods.
3. **Way out**, 0.45 s: back to rest.

```toml
[play]
dig = { loop = [0.5, 2.0] }
```

- `Timeline(..., planted=("hind_leg_right", "hind_leg_left"))` keeps
  the hind feet on their spot under the tipped body.
- Fade the strokes in and out with `between(..., fade=0.1)` inside the
  way in and out, so the section's ends lie on the steady part.

The green sea turtle's, 7.2 s, poses on a timeline:

1. **Way in**, 0 to 1.6 s: one sweep of the front flippers (yaw 30
   forward, 15 back), the body tipping 4 degrees nose down.
2. **Scooping**, the loop section, 1.6 to 4.0 s: hind right then hind
   left, each `rot(-25, -20, 10)` (lifted, turned in, rolled) and back,
   0.6 s each way.
3. **Way out**, 4.0 to 7.2 s: one more scoop, both hind flippers push
   sand back together, rest.

`dig = { loop = [1.6, 4.0], claims = ["body", "front_leg_right", ...] }`

## What went wrong before

- **Ground lift with `ground=True`** (platypus, 2026-12-11): tipping the body 10 degrees nose-down took the long bill below the ground, so the whole mob was lifted and the planted hind legs left their sockets (`joints`: gap 1.1 texel). Naming the head in `loose` (the bill is pushed into the earth) and 8 degrees fixed it.

Nothing yet from a reviewer.

## Examples

None called good by the owner yet.
