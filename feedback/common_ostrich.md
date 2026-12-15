# Feedback: common_ostrich

- Agent: Claude Code, Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a set of three questions), model 0, texture 1, animated 0, variants 0

## What worked well

- `notes --questions-file`: the three concept decisions (graze or eat_ground, the neck colour, leaving out take_off and land) were settled in one round on the page.
- `measure --pose` plus the posed box corners (`geometry.posed_quads`) found every far pose in numbers before timing it: the beak's height in the peck, the thigh a texel under the ground in the sitting pose, the chick's shorter reach.
- `gait.walk` with `body=gait.body_motion(...)` worked unchanged for a biped whose legs hang from the root, not the body, and its own figures (slide 0.03) were right from the first try.
- `check`'s texture warnings (19 colours, a 6x6 one-colour block on the belly, then 7x7 on the back) pointed straight at the rule to change.
- The Timeline's refusal of a lag that arrives after the clip's end, and the loop-seam check in `check` (0.84 degrees on the head), each caught a mistake in seconds.
- The bison's `BODY` dict per form showed how to give a form a body of its own; with the poses made by a function of that body (`poses(g)`), the chick got every animation from the same code.
- Update 1: `behaviour_check.py speeds` gave the target (run 6.70 -> 9.68 blocks/s, factor 1.4 -> 1.0); one trial build with the new swing (36) and duty (0.30) gave the stride (4.36 blocks), and the cycle followed as stride / plan speed (0.45 s); the contributor shipped at the first hand-over.

## What did not work

- The bird rig wants `take_off` and `land`, which a flightless bird cannot do: two permanent warnings ([problem file](common_ostrich-flightless-bird-rig-wants.md)).
- `measure`'s stance detection counts a foot as down while its lowest corner moves backwards. A shank folding back at the ankle in the swing (the bird's reversed "knee") moved the toes back and read as slide 1.8 and duty 0.69, while `gait.walk` itself said 0.03. A sin-squared fold fixed it, but it took a parameter sweep to find.
- Clamping a rule's value to a few ramp steps (to stay under 16 colours) did nothing inside the rule: `break_up` adds its noise afterwards. The clamp has to wrap the broken-up rule.
- `joints` has no `--model`, so the forms' animations could not be checked for gaps and clips (as `alpine_ibex-joints-no-variants.md` already says); I checked the chick's far poses by posed box corners instead.
- `preview --model <form> --camera ...` writes the same `camera_<yaw>_<pitch>_<zoom>.png` for every model, so a second form's render overwrites the first; I had to copy each away before the next.
- `joints --animation` flags a CHECK for the thigh's top swinging deeper into the torso, though it is inside the body and never seen.
- Update 1: the larger swing and shorter duty pushed the folding toes 0.28 texel into the ground just after lift-off and before touchdown (sink was 0.11), because `gait.walk`'s swing lift does not know about the ankle fold drawn on top of it; `measure --frames 36` showed where, and lift 2 -> 3 brought it to 0.09.

## Tips and tricks

- A bird's ankle fold in walk and run: rotate the `foot_*` part (shank and toes from the ankle) by `-degrees * sin(pi * u) ** 2` while `u` runs over the swing, 0 while the foot is down. Walk 30, run 75 degrees kept slide under 0.12 texel; the chick needed the fold scaled by its hip height (0.41) or its long toes dipped 0.84 texel.
- Hang a bird's legs from the root, not the body: then the body can tip forward about the hips to graze, lean back for a kick or sink to sit without moving the feet, and no `planted` is needed.
- For a long-necked grazer, compute the reach first: the neck alone (14 texels from a base 22 up) cannot reach the ground, so the body must tip (35 degrees here) as the real bird's does.
- Sitting on folded legs: with a 4-deep thigh box, the box's corner sweeps a texel below the pivot's path; find the drop and the two angles with the posed corners, not by eye.
- Keep the loop section's start after every lagged part has arrived (a head lag of 0.08 s made the seam miss by 0.84 degrees).
- Update 1: when a bird's run gets a shorter swing phase, raise `lift` in `gait.walk` with it: the sin-squared fold and the lift's (1 - cos) rise both start slowly, so their ratio decides whether the toes clear the ground in the first and last frames of the swing. Scale the lift with the form's leg length (`max(2, 3 * size)` here), as the fold already is, or a small form's leg swings into its body.

## Problems found

- `measure`'s foot contact rule misreads a leg whose lower part rotates in the swing (above), and the play data reads the stride from the same feet; a two-part bird leg is not covered by the walk tool's docs either ("a leg of two parts (a knee) is not covered").
- `preview --model ... --camera` file names do not include the model, so renders of different forms overwrite each other.
- `joints` cannot check a form's animations.
- Update 1: `joints` still cannot check a form's animations; a script with `joints.report()` found that lift 3 (a full-size number) swung the chick's shank 1.11 texels into its torso (main 0.19). I found it after the contributor had pressed Ship, so the chick change had to be handed over again. `joints --form` would have caught it before the hand-over.
