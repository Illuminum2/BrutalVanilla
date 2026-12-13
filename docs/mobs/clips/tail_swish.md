# tail_swish

A gesture: the tail swishes to one side and back, against flies
([vocabulary](../../../style/animations.toml),
[gestures](../animating.md#gestures)). Draft, 2026-12-05.

## What the animal does

From memory, not yet checked against references: cattle, horses and deer
swing the tail to one flank and back, often once to each side, the tuft
arriving after the root.

## Shape

One clip of about 1.4 s, the tail only:

```python
anim = mob.animation("tail_swish", 1.4, "once")
curve(anim, "tail", "rotation", z=twitch(0.05, 25, length=0.6) + twitch(0.75, -15, length=0.5))
```

- A first swing of about 25 degrees, then a smaller one of 15 to the
  other side. A short tail (a bear's, a deer's scut) flicks instead:
  one twitch of 0.3 s.
- A tail of two parts: the tip gets the same formula a little later and
  larger.
- `every = [4, 12]`. An action that holds the tail (up stiff in `warn`)
  claims it.
- **A short tail that points back** (marmot, 2026-12) flicks about y,
  not z, and faster: 0.7 s,
  `y=twitch(0.05, 12) + twitch(0.35, -10)`, `every = [6, 20]`. These are
  the two flicks of its old idle, joined into one clip.
- **A far pose that props the tail** claims it: the marmot's `lookout`
  lays the tail back along the ground, 95 degrees off rest under a body
  reared 80 degrees, and a flick added there swings it about the reared
  body's axis, up off the ground.

## What went wrong before

- **A tail flush with the rump** (cattle, 2026-12): a swish about z
  is fine while the tail hangs clear, but any forward pitch drives it
  into the barrel's back face. `joints` does not name it, because the
  boxes touch at rest. Keep the gaits' tail pitch backwards
  ([walk](walk.md)).

## Examples

None the owner has called good yet. The bison's is the figures above.

The rhinoceros's (2026-12) is its old `idle`'s swish cut out: 24 degrees,
then 18 to the other side 0.8 s later, in 1.5 s.

The domestic sheep's (2026-12): a short tail, 25 degrees to one side,
then 15 to the other 0.7 s later, in 1.4 s.
