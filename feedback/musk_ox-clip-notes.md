# Clip notes from the musk ox (2026-12-09)

What the musk ox taught (`mobs/musk_ox/build.py`, quadruped, 2.2 blocks long, a low boxy body
with a hair skirt on short 4x9 legs), one heading per animation name, for `docs/mobs/clips/`. All
numbers are `measure`'s and `joints`'; bull, cow and calf share the clips (the calf at 7/9).

## walk

- The bison's walk on shorter legs: `gait.WALK`, swing 16, `body_motion(roll=1.5, pitch=1.0,
  heave=0.3, surge=0.3)`: slide 0.01, sink 0.01 texel, no warning, on all three models.

## run

- The bison's gallop table, swing 18, `heave=0.25` only: slide up to 0.03, sink up to 0.12 texel.
- Side hair planes (the skirts) cannot stream back: rotating a long plane about x lifts its ends.
  They flare out instead, `z=12 + wave(8, 0.3, ...)`.

## breathe, sway

- `own_scale(anim, "body", x=1.01 + wave(0.01, 2.0))`: 0.28 texel on the 14 wide body. The sway is
  the bison's at 5 degrees of yaw.

## graze

- A head pivot in the middle of the skull swings the skull's lower back corner back into the
  forelegs (2 texels). With the pivot on the skull's lower back edge, a texel inside the chest, the
  corner stays put and the head and a neck filler turn about the same edge: head -40, neck -36,
  both moved `(0, -2, -0.5)`; gap between them 0.73 texel at the outer edge only.

## warn

- A way-in lag on a passive part (the beard) breaks the loop section's seam when the section starts
  where the way in ends (1.12 degrees). Key the way in without lag, or start the section later.
- The musk ox's own threat: the face rubbed down a foreleg (head `rot(-28, -24, 0)`, three rubs of
  `wave(6, 0.4)` on its pitch), then the other forefoot paws; the beard needs `rot(50)` to stay out
  of the leg.

## attack

- The bison's butt and hook; the neck filler must move as far forward as the head (3 texels), or a
  texel's gap opens behind the skull.

## sleep

- Hanging side planes go through the ground when the body kneels or lies: flare them out 60
  degrees kneeling and 75 lying, where they read as hair spread on the ground.
- The kneel angle is the steepest that keeps the chest's lower front edge above the ground,
  worked out per model (`kneel_angle`): 16 degrees for the bull and the cow, 20 for the calf.
