# lookout

An action: sitting up on the hind legs as a sentry, forepaws at the
chest, the head turning in jerks (the loop section), and dropping back
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-06, from the
marmot alone.

## What the animal does

General knowledge, not checked against references here: a marmot or
ground squirrel on watch sits back on its haunches and straightens to
full height, the forepaws hanging at the chest, the tail on the ground
behind as a prop. The body holds still; only the head moves, in short
turns with pauses between.

## Shape

The marmot's 4.7 s:

1. **Rearing**, 0 to 0.5 s: the body turns about the seat, not its own
   pivot (`body=rot(80, about=SEAT)`, a point under the rump), with the
   hind legs planted (`Timeline(anim, planted=HIND)`); an `overshoot`
   of 0.06, forepaws and tail arriving 0.05 s late.
2. **Still**, to 0.7 s: a `hold`. The loop section starts inside it.
3. **The watch**, the loop section, 0.6 to 4.3 s: the head turns left
   40 degrees, right 40, a glance back left 15, then ahead; each turn
   takes 0.3 s or less and is held about 0.6 s. It ends ahead and still.
4. **Dropping**, the way out, 4.3 to 4.6 s; the last lag arrives at
   4.66 s and the clip ends at 4.7 s.

```toml
[play]
lookout = { loop = [0.6, 4.3], claims = ["body", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left", "tail"] }
```

- **Claim the body, the legs and the propped tail, not the head.** The
  alarm [whistle](whistle.md) is a gesture on the head and must play
  over the watch.
- **The whole watch is the hold**, 3.7 s, one round of looks: held
  for a minute, the mob should be seen looking round, so all of it is in
  the hold. The game leaves it wherever it stands when it must.
- **The head's turns are keyed** here, though no other clip looks
  around: on watch the turning is the action.
- **Turn the head about the world's up axis.** On a body reared 80
  degrees the head's own yaw points forward, so a plain yaw tips the
  head from shoulder to shoulder. Build the turn as
  `Rx(-body) . Ry(turn) . Rx(body + head pitch)` and take its angles
  (`look()` in `mobs/alpine_marmot/build.py`): for 40 degrees that is
  (-62.3, 6.4, -39.5).
- **Draw the head out of the reared body** (`pos(0, 0, -1)` on the
  head): the skull otherwise sinks 0.66 texel into the torso.

## What went wrong before

- **A yaw that tilted** (marmot, 2026-12-03): the first version turned
  the head with its own yaw; the owner saw it tip sideways.
- **A loop section without a still start** (marmot, 2026-12-06): the
  timeline went from the upright pose straight into the first turn, so
  no moment early in the watch had the pose it ends in ("'head'
  rotation by 26.8 degrees between its two ends"). An `at` right after
  an `at` starts blending at once: put a `hold` after the rearing and
  start the loop section inside it.
- **Open: the game's looking on the unclaimed head.** The game adds its
  own turn of the head while the head is not claimed. On the reared
  body that turn is the tilting yaw again. Not seen in the game yet.
- **Sit up about the hip on a long-footed animal** (European rabbit,
  2026-12-11): rearing about a point under the heels moved the hips
  3.5 texels back and pushed the long hind feet 1 texel into the ground.
  With the hip as the point (`SEAT` at the hind legs' pivot) and the hind
  legs turned back by the body's tilt, the feet stay flat where they were.

## Examples

None the owner has called good yet. The marmot's
(`mobs/alpine_marmot/build.py`, `lookout`, `look`) is the only one.

The otter (2026-12-09): reared 70 degrees about a seat a texel in from the rump's back, the head
`-60`, the forepaws `-55`, the tail `-80` with `pos(0, 0.5, 0)` as a prop. With the watch's first
turn starting right at the loop's start the seam kinked 157 degrees per second on the head: hold
still from the loop's start (0.8 s) to 1.0 s before the first turn.
