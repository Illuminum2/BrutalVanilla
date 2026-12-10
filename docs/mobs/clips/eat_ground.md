# eat_ground

An action: eating something on the ground, here a kill
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

From memory of big cats: it lies on its belly over the kill like a
sphinx, the forepaws round it, and tears with tugs up and back, the head
tilted to shear with the side teeth.

## Shape

The sabre-toothed tiger's, 6.0 s (after the tiger's in PR #124):

1. **Lie down**, to 1.3 s: the body down onto the ground, forelegs
   straight forward, hind legs folded forward along the flanks.
2. **Tearing**, the loop section 1.8 to 3.8 s: head pitch
   `between(wave(7, 1.0, -0.25) + 7, 1.6, 4.6, fade=0.2)`, roll
   `wave(10, 2.0)`, the jaw `wave(-10, 0.5) - 10`.
3. **Get up**, 4.6 to 5.8 s.

```toml
[play]
eat_ground = { loop = [1.8, 3.8], claims = ["body", "head", "jaw", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"] }
```

## What went wrong before

- **The head in the forepaws** (sabre-toothed tiger): forelegs laid
  forward stand as high as they are deep, so a head carried low sinks
  into them. Lift the head by the paws' height (4 texels on 4-deep
  legs) and spread the forepaws a texel when long teeth hang between
  them; check `joints --animation eat_ground` for "apart at rest".
- **The cub's head at the adult's lift** floated off the chest: in a
  form with a scaled pose, give the lying head one fixed height of its
  own instead of the adult's lift scaled or added to.

## Examples

None the owner has called good yet.
