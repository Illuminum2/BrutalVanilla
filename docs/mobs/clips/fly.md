# fly

Flapping flight ([vocabulary](../../../style/animations.toml)); for a bird
that cannot fly, the rig's `fly` is flapping while it falls. Draft,
2026-12-09.

## What the animal does

A flying bird beats its wings at a rate set by its size (a heron about
two beats a second, from memory). A flightless bird (ostrich, emu) that
falls flaps its spread wings fast and wide and lets the legs dangle.

A chicken cannot fly far: it beats its wings fast and wide to slow a drop
or to jump a few blocks up onto a fence or roost (from memory). A
capercaillie's flight is a heavy whirr up to a low branch.

General knowledge: a herring gull beats about three times a second, easy and even, the hand folding down and back on the upstroke; legs tucked back.

From memory: a quick downstroke with the wing flat and stretched, a
slower upstroke with the hand bent down and back; the body rises on the
downstroke and sinks on the upstroke, the head stays level. Large birds
beat slowly (a vulture or eagle about 2 to 3 a second), small birds
fast.

## Shape

A loop of whole wingbeats on top of a spread pose; claim the wings
(`fly = { claims = ["wing_right", "wing_left"] }`). The common ostrich's:
the wings out to 85 degrees, `wave(25, 0.3)` on their roll, the legs
dangling `wave(6, 0.6)` against each other, the neck and tail following.

A loop of two wing beats; the wings' roll is a formula, `z` on the right
wing and its negative on the left:

- chicken: beat 0.16 s, `50 + 38 * sin(2 pi t / 0.16)`; body pitched up
  `18 + wave(3, 0.16, 0.1)`, head `-14 + wave(2, 0.16, 0.2)` to stay
  level, legs hanging forward -8, tail `12 + wave(4, 0.16, 0.15)`;
- capercaillie: beat 0.3 s, `30 + 25 * sin(...)`, body `4 * sin`, legs
  tucked -35.

`[play]` claims the two wings.

Formulas on a beat angle, the golden eagle's with a faster beat:

```python
beat, length = 0.36, 0.72
stroke = lambda t: np.sin(angle(t) + 0.2 * np.sin(angle(t)))   # quicker downstroke
up = lambda t: (1 - np.cos(angle(t))) / 2                     # 0 at 0 s: so take_off and land join
wing z = s * (-82 - 30 * stroke(t)); wing y = s * (90 - 8 * up(t)); tip z = s * (-8 - 18 * up(t))
```

- Every term must be 0 at t = 0 where the glide pose has none: `90 - 8 * (1 - up)` left the wing 8 degrees off GLIDE and `check` warned on both `take_off` and `land`.

A loop of two beats, written as formulas of the beat's angle: the
stroke with a little skew so it is fastest going down, the wing sweeping
forward at the bottom, the hand folding on the upstroke, the body and
legs rising with the upstroke's opposite. Slowed for big birds so they
read as heavy (eagle 0.6 s a beat, vulture 0.7 s).

```toml
[play]
fly = { claims = ["body", "wing_right", "wing_left"] }
```

## What went wrong before

Nothing recorded yet.

Nothing yet.

- Gull: see the last line of Shape.

## Examples

None the owner has called good yet. The heron's and the golden eagle's
are real flight; the common ostrich's (`mobs/common_ostrich/build.py`)
is the flightless fall.

None called good by the owner yet.
