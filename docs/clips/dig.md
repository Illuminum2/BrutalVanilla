# dig

An action: scraping the ground with a front foot (or the front paws in
turn), nose down
([vocabulary](../../style/animations.toml),
[actions and loop sections](../animating.md#actions-and-loop-sections)).
Draft, 2026-12-09, from one mob (the reindeer).

## What the animal does

General knowledge, not measured: a reindeer craters through snow to
reach lichen with one front hoof, several strokes back and down, the
head lowered to watch the spot, then the muzzle goes into the hole. A
burrowing animal (badger, marmot) uses both front paws in turn and keeps
going for longer.

## Shape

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

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The reindeer's
(`mobs/reindeer/build.py`) is the first.
