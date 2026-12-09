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

## What did not work

- The bird rig wants `take_off` and `land`, which a flightless bird cannot do: two permanent warnings ([problem file](common_ostrich-flightless-bird-rig-wants.md)).
- `measure`'s stance detection counts a foot as down while its lowest corner moves backwards. A shank folding back at the ankle in the swing (the bird's reversed "knee") moved the toes back and read as slide 1.8 and duty 0.69, while `gait.walk` itself said 0.03. A sin-squared fold fixed it, but it took a parameter sweep to find.
- Clamping a rule's value to a few ramp steps (to stay under 16 colours) did nothing inside the rule: `break_up` adds its noise afterwards. The clamp has to wrap the broken-up rule.
- `joints` has no `--model`, so the forms' animations could not be checked for gaps and clips (as `alpine_ibex-joints-no-variants.md` already says); I checked the chick's far poses by posed box corners instead.
- `preview --model <form> --camera ...` writes the same `camera_<yaw>_<pitch>_<zoom>.png` for every model, so a second form's render overwrites the first; I had to copy each away before the next.
- `joints --animation` flags a CHECK for the thigh's top swinging deeper into the torso, though it is inside the body and never seen.

## Tips and tricks

- A bird's ankle fold in walk and run: rotate the `foot_*` part (shank and toes from the ankle) by `-degrees * sin(pi * u) ** 2` while `u` runs over the swing, 0 while the foot is down. Walk 30, run 75 degrees kept slide under 0.12 texel; the chick needed the fold scaled by its hip height (0.41) or its long toes dipped 0.84 texel.
- Hang a bird's legs from the root, not the body: then the body can tip forward about the hips to graze, lean back for a kick or sink to sit without moving the feet, and no `planted` is needed.
- For a long-necked grazer, compute the reach first: the neck alone (14 texels from a base 22 up) cannot reach the ground, so the body must tip (35 degrees here) as the real bird's does.
- Sitting on folded legs: with a 4-deep thigh box, the box's corner sweeps a texel below the pivot's path; find the drop and the two angles with the posed corners, not by eye.
- Keep the loop section's start after every lagged part has arrived (a head lag of 0.08 s made the seam miss by 0.84 degrees).

## Problems found

- `measure`'s foot contact rule misreads a leg whose lower part rotates in the swing (above), and the play data reads the stride from the same feet; a two-part bird leg is not covered by the walk tool's docs either ("a leg of two parts (a knee) is not covered").
- `preview --model ... --camera` file names do not include the model, so renders of different forms overwrite each other.
- `joints` cannot check a form's animations.
