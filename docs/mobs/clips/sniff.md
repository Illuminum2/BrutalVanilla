# sniff

A gesture: the nose tests the air ([vocabulary](../../style/animations.toml)).
Draft, 2026-12-09.

## What the animal does

The head lifts a little, the nose working in quick small nods; whiskered
animals move the snout and whiskers with it (from memory).

## Shape

About 1.2 s, rest to rest; `every = [8, 25]` for a large animal.

```python
lift = lambda t: 6 * np.sin(np.pi * t / length) ** 2                  # up and down again, still at both ends
nodding = lambda t: (t >= 0.3) & (t <= 0.9)
nods = lambda t: np.where(nodding(t), 2 * np.sin(2 * np.pi * t / 0.3), 0.0)
curve(anim, "head", "rotation", x=lambda t: lift(t) + nods(t))
curve(anim, "jaw", "rotation", x=lambda t: np.where(nodding(t), -2 * np.sin(2 * np.pi * t / 0.3) ** 2, 0.0))
```

## What went wrong before

- **A Python `if` in a formula** (walrus, 2026-12): formulas are called
  with arrays of times, so `if t > 0.3` raised an error. Use `np.where`,
  and switch a wave on where it is at 0, so nothing jumps.

## Examples

None the owner has called good yet. The walrus's; the badger has one too.
