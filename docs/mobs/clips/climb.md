# climb

A gait: clinging to a tree trunk and moving along it, up or head first down
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the
bear, the red squirrel and the brown-throated sloth.

## What the animal does

- **Squirrels** cling head up, body flat to the bark, and grip in short
  bursts.
- **Bears** hug the trunk, the forelegs reaching up in turn.
- **Sloths** move one limb at a time, very slowly; three limbs always
  hold.

## Shape

**Flat, as a gait of the ground**: the game turns the whole animal so that
its ground lies on the bark, head up or head down
([climbers](../../behaviour/working/climbers.md#on-the-bark)). A cling
pose held for the whole loop, with the limbs' reaching keyed on top as
formulas:

- The body level and low, belly to the ground. No pitch and no lift. A
  hug is legs splayed out from the low body (the bear), not a body reared up.
- A gripping paw stands at y 0, as on the ground, and moves back at the
  plan's climb speed. Nothing goes below y 0, that is into the bark.
  `tests/test_climb_clip.py` checks both.
- The tail and the head must look right with the nose up and with the
  nose down: a tail straight out behind does, one that hangs does not.
- Per limb a reach in its own phase. For a one-limb-at-a-time climber use
  the walk's footfall table and a duty of 0.75: the limb only moves in the
  last quarter of its cycle (`sin(pi q)` over that quarter), so three
  hold while one reaches. The sloth's cycle is 1.28 s.
- The body heaves a little twice per cycle, the head turns a little.

## What went wrong before

- **The clip pitched the body upright itself.** Coming down, the animal
  went tail first with its head up, and the paws missed the bark by as much
  as the collision box is wider than the animal: a gap on the squirrel, paws
  inside the log on the bear.

## Examples

None the owner has called good yet.
