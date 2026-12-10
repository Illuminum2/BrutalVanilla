# stalk

A gait: low and slow, bent legs, the body and head low, placed steps
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

General knowledge, cats: the body sinks as far as the legs allow, the
head is held low and level with the eyes on the prey, the ears forward,
the tail low and straight behind with a twitching tip. The feet move in
the walk's order, each placed slowly, the hind foot into the fore foot's
print.

## Shape

`gait.walk` with the walk's table and a small swing; the body low by a
negative heave:

```python
gait.walk(mob, anim, CAT_WALK, swing=14,
          body=gait.body_motion(roll=0.5, pitch=-1, heave=-1.5 * k))
```

- The domestic cat's 2.0 s cycle, twice the walk's: stride 0.24 blocks,
  0.12 blocks a second.
- The head `pos(0, -0.8 k, -0.6 k)`: down and a little forward, level.
- Ears forward (`rot(-10)`); tail `rot(-40)` low behind, its tip
  twitching sideways (`wave` on y).
- `play.json` reads the stride only for `by_distance` names (walk, run);
  stalk is played by time. Write the natural speed into `behaviour.md`
  for the game.

## What went wrong before

- **Travel warnings from the heave** (domestic cat, 2026-12): a heave of
  -1.5 texels draws the legs 1.5 texels up into the body, and the gait
  tool warns of travel about that much. It is the intended crouch; the
  boxes' joint stays hidden.

## Examples

None the owner has called good yet. The domestic cat's
(`mobs/domestic_cat/build.py`, `stalk`).
