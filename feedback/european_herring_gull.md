# Feedback: european_herring_gull

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1, update 1: 1
- Rounds: concept 1, model 0, texture 4, animated 2 (one of them a two-options choice)

## What worked well

- #253 swim: only the clip length changed, 0.9 -> 0.47 s, and `gait.read_stride` on both legs divided by the length gave 0.86 blocks/s at once; `joints` on the swim matches main in both forms.
- Starting from the golden eagle: legs at the root, the wing modelled spread and folded by `FOLD`, and the `wings()`/`legs()` pose helpers carried straight over to a bird with a very different stance (15 degrees instead of 45). The whole flight set (take_off, fly, glide, land) came out of the eagle's structure with new numbers.
- `gait.walk` reading the legs from the model: the same walk keys fit the chick form with shorter legs, slide 0.02 texel on both.
- `check`'s warning that `take_off` ends and `land` starts off `fly`'s first pose, with the degrees: it found a term in the fly formula that was not 0 at t = 0.
- `check`'s loop-section messages (seam jump per part, hold too short against the ways in and out) said exactly what to move.
- `ascii --cube ... --face ...` to confirm the eye and the red bill spot sat in the front column before looking at any image.
- The note sketch on the texture (painted texels with colours and face coordinates) was easy to carry out exactly, and the two-options window settled the feet question in one round.
- Update 1: `speeds` reads the rebuilt play.json at once, so each try was one build; `gait.walk` reads the legs again, so the longer swing kept the adult's feet planted (slide 0.04, sink 0.02 texel) without any other change.

## What did not work

- `claim` could not open the draft pull request: `gh pr create` got an HTTP 502 from GitHub. Retrying the same command by hand a moment later worked; `claim` could retry once by itself.
- Commons answered HTTP 429 after five `refs --add` calls in a row; the tool's message asks "is this machine offline?", which points the wrong way.
- `measure --model` wants the file name (`european_herring_gull_young.bbmodel`); a path from the repository root is refused as "not a model file name". Saying "a file name inside mobs/<id>/" in the message would help.
- `measure --pose <name>` reads the script's `POSES`, built for the main model, so it cannot check a form's poses; and `measure --animation` prints foot heights but no lowest point of the whole model. To see whether the chick's bill went into the ground in `eat_ground` I had to render a frame.
- Keeping the texture at 16 colours took several rebuilds: `break_up` spreads a value a step each way at its edges, so a stray texel of a fifth step appears; I wrapped rules in a small `within(rule, low, high)` clamp in `texture.py`. A helper like that in the texture library, or the colour count per ramp in `check`'s warning, would save the loop.
- Update 1: `measure` has no `--form`, so the chick's feet needed a throwaway `gait.contacts` script on `european_herring_gull_young.bbmodel`; and the chick's play stride is not in any file, so I guessed it at 0.7 of the adult's (its legs' ratio) to read its slide.

## Tips and tricks

- #253 swim: a swim has no stride in `play.json`, so `speeds` shows `-`; compare old and new models' animations as JSON to show that only the swim changed.
- For a bird that stands nearly level (gull, duck), build the body level and tip it a few degrees at rest (`PERCH = 15`); the eagle's 45 is for upright perchers.
- Folded wings outside a 4-wide torso make the model 6 wide; say so with the card's width when handing over the model.
- To key animations once for a smaller form, put the depths that depend on leg length (how far the bill goes down, how far the body sinks to sit) in the form's size table and build the poses from it (`peck(d)`, `asleep_pose(d)`).
- An action's loop section closes only if no lagged part is still moving at its ends: key the looping part of the timeline without `lag`.
- A hinged lower bill (`bill`, pivot at its back top edge, negative pitch opens) is one box and enough for calls and gulps.
- Two options for a geometry question: a module flag in `build.py` and a throwaway script that imports `build`, saves `options/a.bbmodel`, flips the flag and saves `options/b.bbmodel`; remove the flag after the answer.
- Update 1: a tiny shell script that sets the swing and cycle with `sed`, builds and prints the `speeds` row and `measure`'s contact table found the walk in two tries (32 degrees at 0.45 s gave 0.84, at 0.44 s 0.86).

## Problems found

- #253 swim: the chick shares the adult's timing, so its shorter legs paddle at 0.56 blocks/s, as its walk is slower too; not seen in game (the swim is not in the lab).
- The animation vocabulary had no name for a display call of the head and neck; I added `call` (motion, action). `whistle` is a gesture and `roar` is neck-forward, neither fits a gull's long call.
- `docs/mobs/clips/` had no notes for `walk`, `fly`, `glide`, `take_off`, `land`, `eat_ground` or `swim` although merged mobs use them; I wrote drafts from this mob.
- `notes --resolve` without `--reply` fails with "--resolve needs --reply"; the help text names `--text` for other uses, which made `--text` the first guess.
- Update 1: the walk was 2.7 times too slow for its plan (#253): swing 22 -> 32 degrees and cycle 0.8 -> 0.44 s made the stride 0.26 -> 0.38 blocks, 0.86 blocks/s; feet sink 0.02 texel in both forms, no new joint fault. Not seen in game.
