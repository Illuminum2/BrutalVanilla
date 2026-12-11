# land

An action: from `fly` onto the ground or a perch ([vocabulary](../../../style/animations.toml)). Draft, 2026-12-11.

## What the animal does

From memory and photos: the body rears up, the tail spreads and goes down
as an air brake, the wings sweep forward in one or two braking strokes,
the feet swing forward to meet the ground; on touchdown the body gives
over the legs and the wings fold.

## Shape

The parrot's 1.5 s: `FLARE` 0.2, `BRAKE` 0.35, `FLARE` 0.5, `BRAKE`
0.62, `TOUCH` 0.75 (feet down from here), `GIVE` 0.9, rest 1.25 and a
settling tail flick.

- A single tail box spreads by scaling its width (`scale(1.8, 1, 1)`),
  which reads as a fanned tail.
- Lift the body and the legs (at the root) by about a texel before the
  touchdown, so the swung-forward feet do not cut the ground.

## What went wrong before

- None yet.

## Examples

None the owner has called good yet. Golden eagle, parrot.
