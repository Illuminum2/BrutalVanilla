# land

An action from `fly` down onto the feet ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10, from the European herring gull.

## What the animal does

General knowledge: a gull brakes with the wings forward and the body up, swings the feet forward and touches down, then folds the wings.

From references (Commons, a griffon braking): the body rears up, the
feet swing forward, the wings brake with forward strokes, the tail
fans down; after touching down the body gives over the legs and the
wings fold.

From memory and photos: the body rears up, the tail spreads and goes down
as an air brake, the wings sweep forward in one or two braking strokes,
the feet swing forward to meet the ground; on touchdown the body gives
over the legs and the wings fold.

## Shape

A mark `touch` names the second at which the feet are down. The way there is the
[flight model's](../../behaviour/working/flight.md#take-off-and-landing), with its own
flare; the game plays the clip from the mark on: the feet settling and the wings folding.

The golden eagle's land, shorter (1.8 s) and with one braking stroke for a lighter bird: GLIDE, FLARE 0.3, BACKBEAT 0.5, TOUCH 0.8, GIVE 1.0, UNFOLD 1.25, REST 1.55. The body and legs come down the last texel before the touchdown so the feet swing clear of the ground.

From the glide pose: flare, a braking stroke, flare again, the feet
down at about 1 s and planted from then on, a give, the wings folded
through an opened-out pose. The bird comes down its last 1.5 texels as
a position on the body and the root legs, so the feet clear the ground
while they swing forward.

- Golden eagle: rears up, two braking strokes, feet forward, touches at
  1.0 s, folds the wings, 2.2 s.
- Pipistrelle: wings brake forward, the body rears 30 degrees, touches
  down, the wings fold to the flanks, 1.1 s. A bat landing on a ceiling is
  `roost`, not `land`: land must end at rest.

The parrot's 1.5 s: `FLARE` 0.2, `BRAKE` 0.35, `FLARE` 0.5, `BRAKE`
0.62, `TOUCH` 0.75 (feet down from here), `GIVE` 0.9, rest 1.25 and a
settling tail flick.

- A single tail box spreads by scaling its width (`scale(1.8, 1, 1)`),
  which reads as a fanned tail.
- Lift the body and the legs (at the root) by about a texel before the
  touchdown, so the swung-forward feet do not cut the ground.

## What went wrong before

Nothing yet.

- Pipistrelle: a braking wing raised 100 degrees from its fold cut 1.5
  texels into the torso (`joints`); 60 degrees keeps it under 1.

- None yet.

## Examples

None called good by the owner yet.
