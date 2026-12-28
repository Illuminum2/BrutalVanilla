# scramble

A gait: climbing a tree trunk as fast as it can, from danger
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-24, from the
bear and the cats.

Only for a climber whose flight looks different from its climb at its ease; the
squirrel races up in its one [climb](climb.md). The game plays the fastest gait
of `profile.moves.climb` while it climbs from a threat
([climbers](../../behaviour/working/climbers.md#ground-animals-that-climb)).

## Shape

As [climb](climb.md): flat, the cling pose held, gripping paws at y 0 and moving
back at the plan's speed for this gait, checked by `tests/test_climb_clip.py`.
What differs is the footfall: bounds, both forelegs nearly together and then
both hind legs, half a cycle apart, so that a pair always holds. The bear's
cycle is 0.4 s, each leg gripping for 0.55 of it. The cats' comes from
[the library](climb.md#made-with-the-library).

## Examples

None the owner has called good yet.
