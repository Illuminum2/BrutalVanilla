# eat_ground

An action: eating food on the ground ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a gull snatches a scrap with a quick peck, tugs and shakes it, then throws the head up to gulp it down whole.

## Shape

Peck at 0.25 s, two tugs (TUG, PECK every 0.3 s) as the loop section 0.25 to 1.45 s, then GULP with head jerks and back to rest.

- Key the tugs without `lag`: a lagged tail is still moving at the loop's start and the seam does not close (`check`: tail 1.7 degrees).
- A hold of one tug (0.6 s) is too short: `check` wants at least 1 s and a third of the longer way.
- Fit the peck's body angle to the legs per form (gull adult -46, chick -28) so the bill reaches the ground and not through it.

## What went wrong before

- Gull: first peck put the bill 0.6 texel into the ground; found with `measure --pose peck` (lowest point).

## Examples

None called good by the owner yet.
