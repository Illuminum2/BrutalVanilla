# Feedback: parrot

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 1, texture 1 (one question), animated 2 (one choice of two bills), variants 0

## What worked well

- Starting from the golden eagle's `build.py`: the level-built body tipped up by `PERCH`, the wings modelled spread and folded by `FOLD`, the legs at the root, and its pose names carried straight over to a small bird. Fly, take-off, land and sleep were written in one pass.
- `measure --pose` and `joints --animation ... | grep CHECK` found every clip worth fixing (wing through the torso in `fly`, the bill in the back in `sleep`) before the contributor looked.
- `build --compare` after adding the grey coat's crest (a new cube): it reported all 9 old cubes' texture unchanged, so the approved main texture was proven untouched without comparing images.
- `notes --options` for the bill: two built models side by side settled a vague note ("make his bill better") in one round.
- `check` named the missing ramps in the card for each coat texture by colour and texel.

## What did not work

- `sway` went into the card in the concept stage, though the ambients section says a bird gets none; I found it only in the animation stage. The concept skill could point at the rig table of the ambients when the card's `[animations]` are written.
- The idea's coat `blue` is a name the vocabulary maps to `grey` (`replaces = ["blue"]`), so `check` warned on the owner's own idea; it took a question on the page to rename it (`indigo`).
- After `notes --options`, the note the choice answers stays open, so `notes --wait` returns at once; `--resolve` then refuses because the model is unchanged, and only `--force` gets the wait going. The review guide could say to resolve the note with `--force` when offering options for it.
- Commons rate-limited `refs --add` after four searches (HTTP 429); waiting a minute and adding with pauses worked.

## Tips and tricks

- A perching bird on the ground: with the body tipped 45 degrees, a long tail and folded wings reach the ground. Hold the tail a little above level (`TAIL` against the body line, as a macaw does on the ground) and shorten the folded wing until `measure` shows its lowest point at or above 0.
- On a wing built spread and folded by `FOLD`, the outer face when folded is `down`, and its `fx` runs from the tip to the shoulder and `fy` from the trailing to the leading edge; paint bands by flipped coordinates on that face. Print `p.fx, p.fy, p.y, p.z` for one face in a throwaway script to see it.
- Keep a texture under 16 colours with several bright ramps by clipping each region outside `break_up` (`np.clip(break_up(rule)(p), lo, hi)`), two to four steps per ramp.
- Coats as a table of region to (ramp, step offset), with the main coat's entries giving exactly the old calls, keeps the main texture unchanged and makes a coat a few lines.

## Problems found

- The rework has no line under the style guide's Exceptions yet ([parrot-rework-exception.md](parrot-rework-exception.md)); only the owner can add it.
- `preview --model` takes `<id>.bbmodel` or `<id>.bbmodel:<coat>` only; a file in `options/` is refused ("is not a model file name"), so an option cannot be previewed before it is offered.
- `docs/mobs/clips/` had no notes for `fly`, `take_off`, `land`, `eat_held` or `preen`, though the golden eagle and others made them; this pull request adds drafts for them and for the new `dance` and `perch`.
