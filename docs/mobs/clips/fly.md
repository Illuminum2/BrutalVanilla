# fly

A gait: flapping flight
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory: a quick downstroke with the wing flat and stretched, a
slower upstroke with the hand bent down and back; the body rises on the
downstroke and sinks on the upstroke, the head stays level. Large birds
beat slowly (a vulture or eagle about 2 to 3 a second), small birds
fast.

## Shape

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

Nothing yet.

## Examples

None the owner has called good yet. The golden eagle's and the griffon
vulture's (`build.py`, `fly`).
