# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-09, from the common hippopotamus.

## What the animal does

Each swimmer moves its own way; take it from `behaviour.md`:

- **Fish** bend the body and beat the tail fin; the paired fins steer
  ([animating](../animating.md#what-a-gait-claims)).
- **Swimmers on legs whose tail drives them** (beaver, crocodile) beat
  the tail; the legs fold or paddle.
- **The hippopotamus** does not swim: it walks and bounces along the
  bottom, slow pushes with long floating phases between them
  (Wikipedia "Common hippopotamus": "walk or bounce along the bottom").

## Shape

The hippopotamus's, 1.8 s, a loop, played by time (no stride):

- `gait.walk` with the walk's footfall order but a duty factor of 0.35
  (the feet are off the bottom most of the cycle) and a wide swing, 22
  degrees on 12-texel legs;
- `body=gait.body_motion(pitch=2, heave=1.2, surge=0.4)`: the body rises
  after each push and sinks again, more than in any walk;
- the head level with a small nod (`wave(3, 0.9, 0.15)`), the ears laid
  back 20 degrees, the tail swinging slowly.

Keep its cycle starting with the left hind foot like the walk's, so the
fade from walk to swim at the water's edge keeps the legs in step.

## What went wrong before

Nothing recorded yet.

## Examples

None the owner has called good yet. The hippopotamus's
(`mobs/common_hippopotamus/build.py`, `swim`).
