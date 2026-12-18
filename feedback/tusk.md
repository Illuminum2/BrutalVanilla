# Feedback: tusk

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the first ended while waiting for the concept question)
- Rounds: concept 1 (one question), icon 1 (two questions, then Ship without texel notes)

## What worked well

- The antler's PR was a good pattern: `[axes.source]` with `mob_axis`, `word` for short ids (`boar_tusk`, `elephant_tusk`) and one role swapped per animal.
- Overlays carried four different silhouettes on one shared drawing: the drawing is only the root, each animal's overlay adds its tip. The drops table stays one `tusk` entry.
- Existing ramps covered all four ivories (boar_tusk, crocodile_tooth, squirrel_cream, bear_muzzle); no new ramp was needed.
- `review` picked a port of the item's own, so two item sessions ran their pages side by side without clashing.

## What did not work

- An overlay cannot erase, so "one drawing, shapes differ" only works when the shared part is what every member has. That had to be worked out from icons.md; one sentence in the item-concept skill ("for members of different shapes, draw only the common part and give each its own overlay") would save the detour.
- `notes --wait --timeout` is in minutes; a long wait inside a Bash call that has its own limit was moved to the background and lost when the session ended. The page then needed `review` again.

## Tips and tricks

- Generate the shapes in a throwaway script: a centreline per member, a radius tapering from root to tip, shading from the empty neighbours (lit upper/left, rim outside on lower/right). Then take as the drawing the texels where all members agree, and as each overlay the texels that differ; assert that no member is empty where the drawing has a texel.
- Ask the rim question together with the ramp choice in one `--questions-file` before drawing; the contributor answers both at once.

## Problems found

- None in the tools.
