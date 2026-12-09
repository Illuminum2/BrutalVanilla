# eat_ground

Biting, tearing at or swallowing food lying on the ground
([vocabulary](../../style/animations.toml)). Draft, 2026-12-09, from the badger and the otter.

## What the animal does

General knowledge: an otter carries a large fish to the bank, pins it with the front paws and
eats it head first, chewing with the head turned to the side (the back teeth). A badger snuffles
along the ground and bites at what it finds.

## Shape

The otter's 3.6 s, only head and tail keyed (the paws stay planted, so nothing slides):

1. **Way in**, 0 to 0.5 s: the muzzle down, `head=rot(-28) + pos(0, -0.3, -0.3)`.
2. **Hold**, 0.7 to 2.9 s: a bite and a tug, `between(wave(-5, 0.6, 0.25) - 5, 0.7, 1.5,
   fade=0.15)`, then chewing nods `between(wave(3, 0.3), 1.6, 2.9, fade=0.25)` with the head
   rolled 16 and turned -8 degrees to the side (`between(16, 1.5, 2.9, fade=0.3)`).
3. **Way out** to 3.4 s, still to 3.6.

```toml
[play]
eat_ground = { loop = [0.7, 2.9], claims = ["head"] }
```

`Timeline(..., tolerance={"rotation": 0.05, "position": 0.01})` closes the loop section; the
seam kink is 10 degrees per second.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet: `mobs/badger/build.py` and `mobs/eurasian_otter/build.py`.
