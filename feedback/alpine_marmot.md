# Feedback: alpine_marmot

This note covers the owner's pass of 3 December 2026 (the first ship had no feedback note): merging `main`, the owner's notes from the 3D review, and turning the variants into coats; and, in the lines that start with **Layers:**, the move to the layered animations of 6 December 2026, one of the first two mobs moved.

- Agent: Claude Code, Claude Opus 5.5; the move to layers: Claude Code, Claude Fable 5.2
- Sessions: 1 for the owner's pass, 1 for the move to layers
- Rounds: animated 2 (note 7: the head sinking into the body when reared; note 8: ship); the move to layers: 1 (note 9, four questions, all answered as recommended)

## What worked well

- Update 1: duty 0.3 -> 0.25, swing 22 -> 24 and cycle 0.4 -> 0.19 s took the run from 1.25 to 3.44 blocks/s (#253, plan 3.4); stride 0.5 -> 0.65 blocks, about 5 bounds a second; body motion unchanged.
- `check` after `git merge origin/main` named exactly what each `[variants]` line becomes (coat `pale`, `dark`, `autumn`), and `docs/mobs/building.md#coats` with `bbmodel.coat_of` made the coat-only part `coat_autumn_belly` a few lines in `build.py`.
- `build --compare` listed which cubes changed size, so the texture needed only the renamed cubes (`torso`, `belly`) and one shifted tail fade, no retuning.
- `joints --animation lookout` gave the numbers for note 7 (skull 0.66, muzzle 0.57 texels into the torso) and confirmed the fix (0, no gap at the neck) without opening more images.
- `measure --model marmot.bbmodel:autumn` and `preview --camera ... --model marmot.bbmodel:autumn` showed the coat-only belly, which the plain `preview` and `measure` leave out.
- **Layers:** `check marmot` was the checklist: one problem and four warnings before (whistle off rest, `run`, `sleep`, a way to eat, `idle`), none after, and each message named the fix. The message for a loop section that does not close names the part and the size of the jump.
- **Layers:** `gait.walk` took a table of its own (a half-bound) and a `wave` for pitch and heave without any trouble, and its result lines were enough to tune the run in three tries, with no picture opened.
- **Layers:** `docs/mobs/animating.md` read whole is enough to cut the clips; the tables (ambients by size, gestures, what a gait claims) answered most questions before they came up. The bison's `build.py` and card were the worked example for `sleep` and `[play]`.
- **Layers:** `measure --pose` and `joints --animation` on the new sleep pose: one six-view picture and the numbers settled it, and the contributor took it as built.

## What did not work

- The old `lookout` turned the head with a yaw in its own axes while the body was reared 80 degrees, which tips the head sideways; the contributor approved it and only the owner's 3D review caught it ([alpine_marmot-yaw-on-a-reared-body.md](alpine_marmot-yaw-on-a-reared-body.md)).
- Comparing with the beaver (#20, not merged) meant reading its `build.py` and turnaround from its branch: `measure` takes only models in the mob's own folder, so the neighbour could not be measured side by side (the same limit as [golden_eagle-measure-model-only-in-mob-folder.md](golden_eagle-measure-model-only-in-mob-folder.md)).
- After merging `main`, the review page running from the worktree still served the pre-merge code and stayed empty for the owner until it was restarted. `notes --ask` and `--wait` gave no sign of it.
- A long `for` loop of `notes --wait` in one shell call was moved to the background by the harness after 3 minutes, so the page briefly did not show the agent as waiting; one `--wait` per call is safer.
- **Layers:** marking `lookout`'s watch as a loop section needed a still moment the old clip did not have ([alpine_marmot-loop-section-needs-a-hold.md](alpine_marmot-loop-section-needs-a-hold.md)).
- **Layers:** `own_scale` holds a coat-only part still, which hides the breath on the autumn coat ([alpine_marmot-own-scale-and-coat-parts.md](alpine_marmot-own-scale-and-coat-parts.md)).
- **Layers:** a shipped but unmerged mob has no Ship to press for the move; I asked for the go-ahead as a question ([alpine_marmot-no-ship-after-ship.md](alpine_marmot-no-ship-after-ship.md)).
- **Layers:** the seam of `graze`'s loop section depended on the key tolerance by chance ([alpine_marmot-loop-seam-and-tolerance.md](alpine_marmot-loop-seam-and-tolerance.md)).
- **Layers:** the conversion notes said nothing on the old idle's tail flicks or on the tail in `lookout`, and `status` still pointed at a change request the merged guides had overtaken ([alpine_marmot-conversion-notes-gaps.md](alpine_marmot-conversion-notes-gaps.md)).
- **Layers:** I passed `--timeout 570` to `notes --wait` meaning seconds; it counts minutes ([alpine_marmot-wait-timeout-unit.md](alpine_marmot-wait-timeout-unit.md)).
- **Layers:** `preview --animation <name>` writes its strip into the tracked `preview/` folder (`anim_run_8.png`), not into `preview/work/`; the guides do not say whether strips are committed (the bison's are, the marmot's never were). I deleted mine.

## Tips and tricks

- Update 1: duty 0.22 makes the short legs swing back in the air (`measure` read a stride of 0.04, hover up to 1.26 texels); 0.25 is the floor for this run.
- For a turn about the world's vertical on a part whose parent is pitched (a reared body), build the rotation as `Rx(-body) . Ry(turn) . Rx(body + head pitch)` with `geometry.rotation` and decompose it into ZYX Euler angles; `look(turn)` in `mobs/alpine_marmot/build.py` is ten lines.
- When the body is reared, draw the head out along the body's length (`pos(0, 0, -1)` on the head) rather than changing the neck's boxes: it removed all sinking without touching the model.
- Filling a neck notch the beaver's way, with one narrow back box that starts inside the skull, replaces a staircase of withers and nape boxes and also covers the neck when the head lifts.
- **Layers:** for a bound, give `pitch` and `heave` to `gait.body_motion` as a `wave` of the cycle's length (pitch phase 0.05, heave -0.125 for hind feet at 0.0 and fore feet at 0.45 and 0.55): a plain number is phased for a walk, twice a cycle. With that, 2.5 degrees of pitch sank no foot more than 0.04 texel.
- **Layers:** on legs 2 and 3 texels long, set two texels apart, start the run's swing at 22: 26 and 24 warn that the legs of one side overlap.
- **Layers:** a gesture that must play over a far pose (the whistle over the watch) keys pitch only: it is the innermost angle, so it nods the head in its own frame whatever the turn below it.
- **Layers:** keep the waking pose close to the sleeping one (the head still turned, the tail still wrapped) and put the uncurling inside the hurry stretch, so the game's 0.1 s crossfade into the stretch is small.
- **Layers:** start a loop section inside a `hold`, and after a `between` has faded in (0.15 s).

## Problems found

- The review server does not notice that its own code changed (a merge of `main` into the worktree it runs from); the page then 404s on new static files and shows nothing.
- The first `notes --wait` in a checkout replays every past approval and Ship as new events (documented), which on a shipped mob reads at first like a fresh Ship.
- **Layers:** the game's own looking is added to every unclaimed head. `lookout` must leave the head unclaimed for the whistle, so on the reared body the game's yaw will tip the head sideways, the fault the owner found in the first `lookout` ([alpine_marmot-look-on-a-reared-head.md](alpine_marmot-look-on-a-reared-head.md)). Not seen in the game; to check there.
- **Layers:** `graze` gets `with = ["walk", "run"]` in the play data because it keys only the head, so the data lets a marmot nibble at a full run. Whether an action may play over `run` looks like something the card should be able to say.
- **Layers:** the vocabulary's `tail_swish` means "against flies"; a marmot's flick is not that, and there is no plainer name for a short tail's flick.
