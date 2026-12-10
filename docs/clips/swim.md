# swim

A gait in water, here for a land animal that swims
([vocabulary](../../style/animations.toml)). **Draft**: written from one
mob (tiger, 2026-12).

## What the animal does

- **Swimming mammals** (tigers, bears, deer) paddle: the forelegs reach
  forward and pull down and back in turn, the hind legs kick behind,
  smaller; the body lies level and low, the head held up with the nose out
  of the water; the tail trails back (general knowledge; tigers swim well
  and often).

## Shape

The tiger's, 1.2 s, written as formulas (the game plays it by distance in
water):

```python
curve(anim, "front_leg_right", "rotation", x=15 + wave(35, 1.2, 0.0))
curve(anim, "front_leg_left", "rotation", x=15 + wave(35, 1.2, 0.5))
curve(anim, "hind_leg_right", "rotation", x=-25 + wave(25, 1.2, 0.25))
curve(anim, "hind_leg_left", "rotation", x=-25 + wave(25, 1.2, 0.75))
curve(anim, "body", "rotation", x=3, z=wave(1.5, 1.2, 0.1))     # front a little higher
curve(anim, "head", "rotation", x=10 + wave(1.5, 0.6, -0.05))  # nose up
curve(anim, "tail", "rotation", x=-50, y=wave(6, 1.2, -0.2))   # straight back, swaying
```

## What went wrong before

- tiger: the signs went the wrong way first (head −12, body −3: nose and
  front down). The head lifts the nose with +x and the body lifts the
  front with +x ([vocabulary](../vocabulary.md)).
- tiger: a form with a bigger head for its body (the cub) gets the
  forepaws 1.35 texels into the skull at full reach; a texel of head lift
  in that form clears it (`joints`).

## Examples

None the owner has called good yet.
