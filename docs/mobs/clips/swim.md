# swim

A gait: moving through water ([vocabulary](../../../style/animations.toml)).
Draft, 2026-12-10.

## What the animal does

General knowledge: a four-legged swimmer without a driving tail
(capybara, deer, bear, dog) paddles with all four legs in diagonal
pairs, the body level and low, the nose held up. Animals with a strong
tail (beaver, crocodile) drive with the hind feet or the tail instead;
fish bend the body.

## Shape

A loop of formulas, not `gait.walk`: no foot touches the ground.

```python
anim = mob.animation("swim", 1.0, "loop")
for leg, phase in (("front_leg_right", 0.0), ("hind_leg_left", 0.0),
                   ("front_leg_left", 0.5), ("hind_leg_right", 0.5)):
    curve(anim, leg, "rotation", x=wave(30, 1.0, phase))     # diagonal pairs
curve(anim, "body", "rotation", z=wave(1.5, 1.0, 0.1))       # a small roll with the strokes
curve(anim, "head", "rotation", x=8 + wave(1.5, 0.5, -0.1))  # nose up
```

- The game floats the mob; the clip does not move the body down.
- A tail that steers or drives is claimed in `[play]`
  ([what a gait claims](../animating.md#what-a-gait-claims)); a mob
  paddling with its legs alone needs no line.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet. The capybara's (legs only, diagonal
pairs) and the beaver's (hind feet and tail) in `mobs/<id>/build.py`.
