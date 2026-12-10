# bask

An action: settling into a pose held for a long time in the sun
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From references (Commons, griffon vultures on a ledge) and memory: a
vulture, cormorant or stork stands up a little and holds its wings open
wide to each side, the primaries spread, the tail fanned, for minutes,
to dry and warm the feathers. Reptiles lie flat with the mouth open.

## Shape

1. **Way in**, about 1.4 s: the wings go up and out first (a raised
   pose: `wings(rot(0, 90, -20))` on the folded eagle-type wing), then
   spread wide; the hands and tail a little late.
2. **The hold**, the loop section: the spread pose with slow shifts of
   the wings, two waves of 3 degrees in 6 s, mirrored with a phase
   offset so they do not move as one.
3. **Way out**, about 1 s: back through the raised pose, then folded.

```toml
[play]
bask = { loop = [1.4, 7.4], claims = ["body", "tail", "wing_right", "wing_left"] }
```

## What went wrong before

- **Wings through the body** (griffon_vulture, 2026-12): from the spread
  pose straight to `UNFOLD` (opened 45 degrees from the flank) the
  wings passed 2.5 texels through the torso (`joints --animation`).
  Going through the raised pose on both ways brought it to the
  shoulder's own 1-texel overlap.

## Examples

None the owner has called good yet. The griffon vulture's
(`mobs/griffon_vulture/build.py`, `bask`).
