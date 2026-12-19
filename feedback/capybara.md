# Feedback: capybara

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (the forms and coats question), model 0, texture 3, animated 0, variants 0

## What worked well

- #253 swim: one cycle 1.0 -> 0.42 s with the diagonal dog paddle and its 30-degree swing kept took the swim from 0.54 to 1.29 blocks/s (plan 1.3); `joints` stayed at main's values. The contributor took it at the first look.
- `measure` on the closest mobs (beaver, wild boar, marmot) before the first box gave the size, leg thickness and head to body ratio as numbers; the blockout passed without a note.
- `ascii --cube ... --face ...` showed each face feature (eye, brow, nostrils, morrillo) as indices, so the face could be checked without opening a picture.
- `build --compare` after the reviewer lengthened the rump said exactly which cubes changed (rump, hind legs), so only those needed a look.
- `gait.walk` with a footfall table straight from `behaviour.md` gave clean feet at once (slide at most 0.04, sink at most 0.10 texel) for both walk and gallop.
- `measure --animation <name>` printed the loop split and seam per action. All four loop sections were within the limits on the first build.
- Painting by position in `texture.py` made the forms cheap. Once the face positions came from the form's measures, the pup and the female needed no new texture rules.

Update 1: the issue's selector check gave a clear target in numbers; a small script that rewrote the cycle and swing constants, rebuilt and printed `stride / length` from the play data found a working pair in four builds (walk 0.241 -> 0.636, run 1.148 -> 2.365 blocks/s), and `gait.walk` kept the feet planted (slide at most 0.05, sink at most 0.13 texel). In the second round the same script took the run to the plan's 6.8 blocks/s in three builds: swing 40, duty 0.25, cycle 0.21 s gave 6.93 (factor 1.0).

## What did not work

- Wikimedia Commons answered with HTTP 429 three times during the concept. `refs` still says "is this machine offline?" (added to [alpine_ibex-refs-rate-limit-message.md](alpine_ibex-refs-rate-limit-message.md)).
- `joints` has no `--model`, so the young form's sit, sleep and graze could not be checked for clips and gaps. Only `measure --model ... --animation` (foot heights) could be run on it. The existing note on the ibex covers the same gap.
- `measure --pose` reads `POSES` for the main model only. A form whose poses are computed from its own measures cannot be posed and measured by name.
- `joints --animation` reports every pair of cubes that touch at rest, including ones that only share an edge and are no joint (here the skull's lower back edge and the front legs' tops). Their "gap" values raised CHECK lines in walk, run, swim and alert that had to be read and dismissed by hand.
- The first refactor of `texture.py` through a Python heredoc turned the `"\n"` inside a string into a real newline, which broke the script. That one was mine, but anyone patching scripts from a shell runs into it.

Update 1: after the contributor's first Ship (run still at factor 2.9 against #253) the page kept showing the update as shipped and offered no Ship for the re-timed run; the go-ahead came in the conversation (added to [alpine_marmot-no-ship-after-ship.md](alpine_marmot-no-ship-after-ship.md)). Otherwise nothing blocked. `build` rewrites the textures' PNG bytes with identical pixels, so the bbmodel shows as changed even when only the animations moved; comparing decoded pixels confirmed it.

## Tips and tricks

- On a model with short one-box front legs, the sit angle is fixed by geometry: the body can pitch about the shoulder pivots only until the rump's lower back corner reaches the ground. Compute it, don't guess it: `sit_angle()` in `mobs/capybara/build.py` gives 16 degrees on legs of 4 and 2 texels. Written into the new clip note `docs/mobs/clips/sit.md`.
- Put a form's measures in a dict and derive every place the poses and the face need from it (shoulder pivots, belly height for lying, eye and nostril rows). The same animation functions and texture rules then fit a pup with a 6-wide body.
- A short-necked head that pitches 40 degrees to graze pushes its lower back into the chest. A small forward and down offset in that one pose (`pos(0, -0.3, -0.8)`) cut it from 1.53 to 0.95 texel, with no gap and no neck filler.
- Short legs give a short stride. At swing 18 the walk covers 0.24 blocks a cycle on 4-texel legs, and the game plays it fast. That suits a short-legged animal, but it is worth telling the reviewer.

Update 1: on 4-texel legs the stride is short, so the gait's natural speed has to come from a shorter cycle as well as a larger swing and a shorter gallop duty (0.35 -> 0.30). The gallop sink grows with swing: 32 degrees reached 0.15 texel, 31 stayed at 0.13. To reach the plan speed the stride had to grow before the cycle shrank: at duty 0.25 a swing of 40 kept the sink at 0.13 and gave 1.46 blocks a cycle, so 4.8 bounds/s instead of 7.2. `measure --animation run` sink does not depend on the stride, so forms can be checked with the adult's stride; their slide then reads too high.

## Problems found

- `joints` cannot check forms, and `measure --pose` cannot pose a form (see above).
- `joints` flags pairs that touch only along an edge as if they were joints (see above). A minimum contact area, or leaving out pairs with contact 0, would remove the false CHECK lines.
- The card's `size` came from the idea (1.1 blocks long). After the reviewer's note the model is 1.25. Nothing says whether the card's size should follow the model or stay as the target; I changed it to 1.25.

Update 1: at 4.8 bounds/s the gallop at 6.8 blocks/s may still look quick on short legs; only in-game playback at that speed can tell whether it reads right (#253). Nobody has seen it in the game.
