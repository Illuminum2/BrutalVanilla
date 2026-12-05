# tail_swish

A gesture: the tail swishes to one side and back, against flies
([vocabulary](../../style/animations.toml),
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

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The bison's is the figures above.

The rhinoceros's (2026-12) is its old `idle`'s swish cut out: 24 degrees,
then 18 to the other side 0.8 s later, in 1.5 s.
