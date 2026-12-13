# sniff

A gesture: the nose lifts and works the air in quick small nods
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-09.

## What the animal does

General knowledge: an otter lifts its nose and sniffs the air often; a badger sniffs with the
nose dipped towards the ground. Up or down follows where the animal finds what it smells for.

The head lifts a little, the nose working in quick small nods; whiskered
animals move the snout and whiskers with it (from memory).

## Shape

- The otter's 1.2 s: `curve(anim, "head", "rotation", x=between(7 + wave(2, 0.2), 0.0, 1.2,
  fade=0.35))`: up 7 degrees, three nods of 2.
- The badger's 1.4 s, down: `x=between(-9 + wave(2.5, 0.2), 0.0, 1.4, fade=0.4)`.
- `sniff = { every = [6, 20] }`.

About 1.2 s, rest to rest; `every = [8, 25]` for a large animal.

```python
lift = lambda t: 6 * np.sin(np.pi * t / length) ** 2                  # up and down again, still at both ends
nodding = lambda t: (t >= 0.3) & (t <= 0.9)
nods = lambda t: np.where(nodding(t), 2 * np.sin(2 * np.pi * t / 0.3), 0.0)
curve(anim, "head", "rotation", x=lambda t: lift(t) + nods(t))
curve(anim, "jaw", "rotation", x=lambda t: np.where(nodding(t), -2 * np.sin(2 * np.pi * t / 0.3) ** 2, 0.0))
```

## What went wrong before

Nothing yet.

- **A Python `if` in a formula** (walrus, 2026-12): formulas are called
  with arrays of times, so `if t > 0.3` raised an error. Use `np.where`,
  and switch a wave on where it is at 0, so nothing jumps.

## Examples

None the owner has called good yet.
