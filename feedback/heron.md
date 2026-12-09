# Feedback: heron

- Agent: Claude Code, Claude Opus 5.5; update 3: Claude Code, Claude Fable 5.2 (a subagent of the owner's orchestrating session)
- Sessions: 3 (update 1, and the owner's change request on it; update 2, the move to layered animations, in one session; update 3, the resize, in one session; the first version was shipped without a feedback note)
- Rounds: update 1: no notes, shipped after one handover; the owner's request for a blockier model: two handovers (the model with a choice of two heads, then everything), no notes; update 2: made without the review page, not yet handed over; update 3: two handovers, one remark from the owner (the neck's bend), relayed by the orchestrator, then Ship

## What worked well

- Update 1: `Timeline(planted=...)` kept the standing foot on its spot while the body shifted, sank and breathed, through `fall_asleep`, `sleep` and `wake_up`; starting and ending every one of them in the same pose made the joins exact (0.0 texel).
- Update 1: `measure --pose <name>` listed the beak cutting through the neck in the preening pose before any timing.
- Update 1: comparing `joints` of the new flying animations with those of the approved `fly` showed which wing figures are only the spread wing and which were new (one: a wing opening through the flank).
- Update 1: in the blockier rebuild, the owner's comment gave box counts of the neighbours and named the one to copy from, so the target was a number (44 boxes to 18, tiny boxes to the 2 plume planes) and not a matter of taste.
- Update 1: in the blockier rebuild, offering two heads side by side with `--options` settled the silhouette in one answer.
- Update 2: `check`'s warnings were the whole checklist of the move (eight: three old names, the loop mode, the card table, the play file, idle, the join to `fly`), and `measure --animation` printed each loop section's seam jump and kink directly.
- Update 2: `build` takes about 5 seconds now (two to three minutes in update 1), and `joints` on a 22-second clip under a minute.
- Update 3: recording `measure --pose`, `measure --animation` and `joints --animation` of the model on `main` for every pose and clip before the first edit, then diffing the same output after the resize, showed in minutes which poses broke (the pick-up's bill 0.28 texel in the ground, the sleeping neck through the folded leg, the trailing legs through the lower tail) and which `CHECK` lines were the old ones.
- Update 3: the walk needed nothing: `gait.walk` took the 7-texel leg and the 3-texel foot and gave the stride (0.60 to 0.53 blocks) and a slide of 0.02 texel by itself; every `Timeline(planted=...)` clip kept its feet on the ground unchanged.
- Update 3: `build --compare` named the cubes whose size changed, and `ascii --cube ... --face ...` showed the shoulder patch and the face on the smaller boxes without opening a picture.

## What did not work

- Update 1: `build` and `check` take about two to three minutes with eleven animations ([heron-planted-timelines-build-slowly.md](heron-planted-timelines-build-slowly.md)).
- Update 1: `joints` lists every pair of a spread wing as a gap with `CHECK` (up to 18 texels, in the approved flight too), so a real fault is easy to miss among them.
- Update 1: in the blockier rebuild, `measure` prints no head to body ratio when the body's box hangs in a child part of `body` (the tilted torso); the ratio had to be worked out by hand.
- Update 1: in the blockier rebuild, after the owner's change request the page still carries the old Ship and `notes --wait` says no second Ship is needed, also when the whole model is new. The contributor's word had to be asked for with a `--question`.
- Update 2: `check` asked to run `preview` for the old committed animation strips, which `preview` no longer makes; they had to be deleted by hand ([heron-stale-animation-strips.md](heron-stale-animation-strips.md)).
- Update 2: `own_scale` cannot breathe a body group that has no box of its own (the heron's `body` only carries the tilted torso): on the torso the anchor is a part no gait claims, so the breath was written by hand on `body`.
- Update 3: my resize handed over a kink in the neck that no tool flagged. I shortened the lower neck box from 5 to 4 and kept the upper box's pivot 2 texels in front of it, as on `main`; the leaning lower box then reaches 1.4 texels forward, not 1.9, so the upper box's front stood 0.95 texel ahead of the lower one's at the bend (0.48 on `main`) and the lower box's back corner 0.8 texel out behind. `joints` showed the pair as touching (overlap 0.67, was 0.86), no gap, no `CHECK`, and I looked at the side view and took it for the S. The owner saw it at once. What would have caught it: comparing, for every joint between two boxes at an angle, how far the outer corners of the two boxes stand apart on each side of the bend with the same figure on `main`, before the handover; I did that only after the remark.
- Update 3: `joints` at rest gives overlap and contact of a joint but not the step between the two boxes' surfaces on the outside of a bend, which is what the eye reads as a kink.
- Update 3: the run was made by a subagent that must not block on `notes --wait`. The orchestrator reported that the review page offers no approval or Ship while no agent waits, so a second process had to wait on the page for the owner while the page was otherwise ready.
- Update 3: a pose that touches the body (`CHEST`, `PICK`, `SLEEPING`) holds absolute angles and texel offsets tuned to one body; each had to be found again by trial (three to four tries each) after the resize and again after the neck moved.

## Tips and tricks

- Update 1: a bird that rests on one leg needs an ankle. Split the shank into two boxes that share one texel, put the lower one with the toes in a part of its own (straight at rest, so `gait.walk` and every old animation keep their keys) and turn it in poses with `rot(..., about=<the shared texel's middle>)`.
- Update 1: with the body's pivot at the hips, legs turned by minus the body's pitch stay upright, so a landing needs no planting: `gait.leg(...)`'s `stance_angle` and `hip_height` give the hips' path over the feet from the touchdown on.
- Update 1: let a wing open upwards first and then go down to a low stretch; turned straight into the low pose it cuts through the flank.
- Update 1: for a beak that must touch the body, search the three neck angles in a throwaway script with `animate.penetration` instead of trying poses by eye.
- Update 1: in the blockier rebuild, to rebuild a body under finished animations, keep the animated parts, their pivots and their level rest, and hang the angled boxes in child parts of their own. Every bill position of the old poses came out the same to 0.01 texel, and only the poses that touch the body needed new angles.
- Update 1: in the blockier rebuild, a throwaway script that renders the old and the new `POSES` in one sheet shows at once which poses broke.
- Update 2: to end a take-off in `fly`'s first pose and moving as it moves there, keep fly's formulas in one module-level table and add them to the take-off as `ramp(t) * f(t - length)` (and to the landing as `(1 - ramp(t)) * f(t)`); the 13.3-degree miss on the wing tips went to 0 and the wing crosses the join at the same speed.
- Update 2: to merge `fall_asleep`, `sleep` and `wake_up`, shift each old formula by its new start (`wave(a, p, phase - shift / p)`, `twitch(at + shift, ...)`); run `joints` on the old clips in a scratch copy of `main` and compare the worst figures, which came out the same.
- Update 3: to resize a finished mob, keep every part's pivot in the same place relative to its boxes and resize box by box, then go through the constants in texels (heave, flare, dip, shifts, `pos(...)` in poses) and scale those; angles mostly stay. Rebuild after each group and diff against the recorded baseline.
- Update 3: when a leaning box gets shorter, its far end moves sideways as well as down (length x sin of the lean): move the next part's pivot by that, not only by the height. For the heron: 1 texel shorter at 28 degrees is 0.47 texel less reach, so the upper neck went 1 texel back.
- Update 3: a throwaway script that imports a `build.py` and prints each cube's world bounds in a pose (`geometry.cube_matrices(model, pose.offsets(model))`) answers "where is the bill's tip" for the old and the new model side by side; `measure --pose` gives only the lowest point and the clashes.

## Problems found

- Update 1: `fly` does not start in exactly the pose `take_off` ends in (its own heave and beat, 0.9 texel at most), and `land` starts in the same one; it was approved so.
- Update 2: the problem of update 1 above is gone: `take_off` ends in and `land` starts from `fly`'s first frame (within 0.2 degree, `check`).
- Update 3: `behaviour.md` still says the spread wing is stretched by 1.3; `build.py` has used 1.2 since note 18. Not changed here: outside what the update is for.
- Update 3: the card's `length` had no stated meaning for a bird whose bill and wing tips reach far beyond the body (0.9 on the card, 1.18 or 1.46 measured, depending on what is counted); it is now the bill's tip to the torso's end, and the script's header says so.
