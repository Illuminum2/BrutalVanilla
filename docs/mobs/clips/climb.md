# climb

A gait: clinging to a tree trunk and moving up it
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the
bear, the red squirrel and the brown-throated sloth.

## What the animal does

- **Squirrels** cling head up, body flat to the bark, and grip in short
  bursts.
- **Bears** hug the trunk upright, the forelegs reaching up in turn.
- **Sloths** move one limb at a time, very slowly; three limbs always
  hold.

## Shape

A cling pose held for the whole loop, with the limbs' reaching keyed on
top as formulas:

- The body pitched nose up about its back end (`rot(80, about=(0, 0, 4))`
  on the sloth) and lifted off the ground a little.
- Per limb a reach in its own phase. For a one-limb-at-a-time climber use
  the walk's footfall table and a duty of 0.75: the limb only moves in the
  last quarter of its cycle (`sin(pi q)` over that quarter), so three
  hold while one reaches. The sloth's cycle is 3 s.
- The body heaves a little twice per cycle, the head turns a little.

## What went wrong before

Nothing yet.

## Examples

None the owner has called good yet.
