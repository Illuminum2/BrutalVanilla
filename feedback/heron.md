# Feedback: heron

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (update 1; the first version was shipped without a feedback note)
- Rounds: update 1: no notes, shipped after one handover

## What worked well

- Update 1: `Timeline(planted=...)` kept the standing foot on its spot while the body shifted, sank and breathed, through `fall_asleep`, `sleep` and `wake_up`; starting and ending every one of them in the same pose made the joins exact (0.0 texel).
- Update 1: `measure --pose <name>` listed the beak cutting through the neck in the preening pose before any timing.
- Update 1: comparing `joints` of the new flying animations with those of the approved `fly` showed which wing figures are only the spread wing and which were new (one: a wing opening through the flank).

## What did not work

- Update 1: `build` and `check` take about two to three minutes with eleven animations ([heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)).
- Update 1: `joints` lists every pair of a spread wing as a gap with `CHECK` (up to 18 texels, in the approved flight too), so a real fault is easy to miss among them.

## Tips and tricks

- Update 1: a bird that rests on one leg needs an ankle. Split the shank into two boxes that share one texel, put the lower one with the toes in a part of its own (straight at rest, so `gait.walk` and every old animation keep their keys) and turn it in poses with `rot(..., about=<the shared texel's middle>)`.
- Update 1: with the body's pivot at the hips, legs turned by minus the body's pitch stay upright, so a landing needs no planting: `gait.leg(...)`'s `stance_angle` and `hip_height` give the hips' path over the feet from the touchdown on.
- Update 1: let a wing open upwards first and then go down to a low stretch; turned straight into the low pose it cuts through the flank.
- Update 1: for a beak that must touch the body, search the three neck angles in a throwaway script with `animate.penetration` instead of trying poses by eye.

## Problems found

- Update 1: `fly` does not start in exactly the pose `take_off` ends in (its own heave and beat, 0.9 texel at most), and `land` starts in the same one; it was approved so.
