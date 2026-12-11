# dance

An action: dancing to music nearby ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

Parrots (footage of cockatoos and macaws bobbing to music, and the game's
own parrot): the head bobs down on the beat, the body sways side to side,
the feet step in place.

## Shape

The parrot's 4.6 s: from rest by 0.3 s, the loop section 0.3 to 4.3 s,
back by 4.6 s. In the loop, with `bob = lambda f: between(f, 0.3, 4.3)`:

```python
beat = lambda t: np.sin(np.pi * (np.asarray(t) - 0.3) / 0.5) ** 2       # 2 bobs a second
t.add("head", "rotation", x=bob(lambda t: -16 * beat(t)))
t.add("body", "rotation", z=bob(wave(7, 1.0, -0.3)))                     # side to side over two beats
t.add("leg_right", "position", y=bob(lambda t: 0.6 * np.maximum(np.sin(2 * np.pi * (np.asarray(t) - 0.3)), 0)))
```

- The loop section holds whole periods of every wave, so its ends match.
- Claims: the body and the head.

## What went wrong before

- None yet.

## Examples

None the owner has called good yet. Parrot.
