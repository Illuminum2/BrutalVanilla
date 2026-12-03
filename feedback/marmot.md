# Feedback: marmot

This note covers only the owner's pass of 3 December 2026 (the first ship had no feedback note): merging `main`, the owner's notes from the 3D review, and turning the variants into coats.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 for this pass
- Rounds: animated 2 (note 7: the head sinking into the body when reared; note 8: ship)

## What worked well

- `check` after `git merge origin/main` named exactly what each `[variants]` line becomes (coat `pale`, `dark`, `autumn`), and `docs/building.md#coats` with `bbmodel.coat_of` made the coat-only part `coat_autumn_belly` a few lines in `build.py`.
- `build --compare` listed which cubes changed size, so the texture needed only the renamed cubes (`torso`, `belly`) and one shifted tail fade, no retuning.
- `joints --animation lookout` gave the numbers for note 7 (skull 0.66, muzzle 0.57 texels into the torso) and confirmed the fix (0, no gap at the neck) without opening more images.
- `measure --model marmot.bbmodel:autumn` and `preview --camera ... --model marmot.bbmodel:autumn` showed the coat-only belly, which the plain `preview` and `measure` leave out.

## What did not work

- The old `lookout` turned the head with a yaw in its own axes while the body was reared 80 degrees, which tips the head sideways; the contributor approved it and only the owner's 3D review caught it ([marmot-yaw-on-a-reared-body.md](marmot-yaw-on-a-reared-body.md)).
- Comparing with the beaver (#20, not merged) meant reading its `build.py` and turnaround from its branch: `measure` takes only models in the mob's own folder, so the neighbour could not be measured side by side (the same limit as [golden_eagle-measure-model-only-in-mob-folder.md](golden_eagle-measure-model-only-in-mob-folder.md)).
- After merging `main`, the review page running from the worktree still served the pre-merge code and stayed empty for the owner until it was restarted. `notes --ask` and `--wait` gave no sign of it.
- A long `for` loop of `notes --wait` in one shell call was moved to the background by the harness after 3 minutes, so the page briefly did not show the agent as waiting; one `--wait` per call is safer.

## Tips and tricks

- For a turn about the world's vertical on a part whose parent is pitched (a reared body), build the rotation as `Rx(-body) . Ry(turn) . Rx(body + head pitch)` with `geometry.rotation` and decompose it into ZYX Euler angles; `look(turn)` in `mobs/marmot/build.py` is ten lines.
- When the body is reared, draw the head out along the body's length (`pos(0, 0, -1)` on the head) rather than changing the neck's boxes: it removed all sinking without touching the model.
- Filling a neck notch the beaver's way, with one narrow back box that starts inside the skull, replaces a staircase of withers and nape boxes and also covers the neck when the head lifts.

## Problems found

- The review server does not notice that its own code changed (a merge of `main` into the worktree it runs from); the page then 404s on new static files and shows nothing.
- The first `notes --wait` in a checkout replays every past approval and Ship as new events (documented), which on a shipped mob reads at first like a fresh Ship.
