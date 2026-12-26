# climb

A gait: clinging to a tree trunk and moving along it, up or head first down
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the
bear, the red squirrel, the brown-throated sloth and the cats.

## What the animal does

- **Squirrels** cling head up, body flat to the bark, and grip in short
  bursts.
- **Bears** hug the trunk, the forelegs reaching up in turn. From danger
  they go up in bounds, both forelegs and then both hind legs
  ([scramble](scramble.md)).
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

- Over the edge of a top the clip plays on. The game lays the body on the edge and
  turns the legs in reach of the wood, whole parts at the shoulder and hip
  ([climbers](../../behaviour/working/climbers.md#along-undersides)), so the clip
  needs nothing for it.

## Made with the library

`brutalvanilla.climb` keys these clips:

- `climb.write_clips(mob, ease, haste)` gives an animal with the body of a cat its
  `climb` and `scramble`, at those two speeds of its plan. Cling pose, reach and cycle follow
  from the length of its legs, so the same line fits its young (`mobs/ocelot/build.py`).
- `climb.clinging(mob, name, pose, touch_down, cycle, duty, speed, sweep, lift)` sets
  the paws of four legs on the bark in any cling pose and returns the timeline, for
  a head or a tail of its own on top (`mobs/bear/build.py`).

## What went wrong before

- **The bear hung in the air over the edge of a top** (2026-12-25). It turned
  round the edge on the length of its legs, half a block off it, with all paws
  free. The underside lies on the edge now and the legs reach for the wood.

- **The clip pitched the body upright itself.** Coming down, the animal
  went tail first with its head up, and the paws missed the bark by as much
  as the collision box is wider than the animal: a gap on the squirrel, paws
  inside the log on the bear.

- **It was far too slow** (the owner, 2026-12-24): the bear at 0.43 and the
  squirrel at 1.7 blocks a second. They climb at 1.3 and 3.5 now, and 2 for the
  bear in danger. A faster climb is a shorter cycle and a wider swing of the
  legs; a longer grip alone slides the paws out from under the body.

## Examples

None the owner has called good yet.
