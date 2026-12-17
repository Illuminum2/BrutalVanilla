# Feedback: three_banded_armadillo

- Agent: Claude Code (Claude Opus 5.5), as a subagent of an orchestrating session
- Sessions: 1, update 1: 1
- Rounds: concept 2 (forms question, size question), model 4 (plus one change request relayed through the conversation), texture 1, animated 4, variants 0

## What worked well

- `measure --pose <name>` with its "lowest point" line: it found every pose of the ball that went into the ground (1 to 2 texels) before the owner saw it, and let me tune the ball by numbers with a small script instead of pictures.
- `joints` (and `--sweep`): it showed the first model's tail barely attached (contact 0.5) and the skull sitting in the front legs, both fixed before the hand-over.
- Asking the size as a `--question` with the numbers (card 2.8 times life against the style guide's 2 times) settled it in one answer before any box was built.
- `check`'s loop-section seam test caught three loop sections that did not close (dig, sleep), each with the part and the size of the jump.
- The marmot (`mobs/alpine_marmot/build.py`) was a good template for a small quadruped: breathe, sleep and the gait tables carried over almost directly.
- Update 1: `speeds` reads the rebuilt play.json at once and `gait.walk` reads the legs again, so a longer swing kept the feet planted with no other change; the contributor shipped at the first hand-over.

## What did not work

- The first model domed the shell with full-size shields rotated 15 degrees at rest; the owner found it "cursed" (skewed faces across the bands, legs flush with the shell). The style guide's "shape a curve with a few boxes set at an angle" read to me as permission; for a box resting against another box it is not. A line in `mob-model` that an angled box must not share or cross the faces of its neighbour would have prevented it.
- Two notes on the underside (note 4, note 5) asked for opposite things within one texel; a question with the only two whole-texel options settled it. Notes asking for a half step are worth answering with that question at once.
- `roll_up`: turning the shields 75 to 90 degrees about their top hinges folds them into the bands instead of round the belly; the ball took four rounds (notes 8 to 11). A box shell cannot close; the ball has to be designed as "shell on the ground with plugs" from the start (now in `docs/mobs/clips/roll_up.md`).
- The main checkout's first `git pull` failed while other agents fetched at the same time ([three_banded_armadillo-parallel-pull.md](three_banded_armadillo-parallel-pull.md)).
- Long `notes --wait` loops in one shell call get moved to the background by the harness after about 3 minutes; single 90-second waits per call avoid that.
- Update 1: the run's stride is not in any file for the pup, and `measure` has no `--form`; `--model three_banded_armadillo_young.bbmodel` measured it, with the adult's ground speed.

## Tips and tricks

- For an armoured small animal: legs 1x2x1, a texel in from the shell's sides and ends, 1 texel showing; no leg face in a plane of the shell. The owner wanted the shell's underside level and the dome as a one-texel step on top.
- Draw a head back into the shell (`pos(0, 0.5, 3)` with a 25 degree tuck) rather than turning it far; a 90 degree turn swings it out through the way out.
- Keep the shields of a ball tipped in only about 10 degrees on a 6-texel shell; 25 and 15 read as too much.
- A peek or similar event belongs in the way out, not in the hold: the owner wants the loop section still.
- To keep a texture at 16 colours, clip each rule into a few steps of its ramp (`np.clip(rule(p), low, high - 0.01)`) and count the steps used with `ascii` before reducing anything else.
- A form with other measures: a `MEASURES` dict per form in `build.py`, and a smaller nose template where the form's snout is shorter (`feature` refuses a template that does not fit).
- Update 1: speed scales with stride over cycle, so one estimate (stride by the swing's sine, then cycle = stride / plan speed) landed the run in one try: 40 degrees at 0.22 s gave 1.74, 0.225 s gave 1.70.

## Problems found

- `preview --camera 35,20` fails ("not enough values to unpack"); `--camera=35,20` works. The notes' re-render lines print the first form.
- `joints --model <form>.bbmodel` printed nothing for the young form (no joints listed), so the form's joints were not checked by the tool; I checked them with `measure --model ... --pose`.
- `preview --scale 3` on a `--part` close-up made the image smaller, not larger; `--zoom` on `--camera` works.
- The idea calls the mob a rework of vanilla's armadillo; the style guide says a rework needs the owner's approval listed under Exceptions, and that table is empty. Not mine to add; the owner may want to list it.
- Update 1: the run was 2.1 times too slow for its plan (#253): swing 30 -> 40 degrees and cycle 0.36 -> 0.225 s made the stride 0.29 -> 0.38 blocks, 1.70 blocks/s; feet slide 0.06 and sink 0.03 texel in both forms, no new joint CHECK. Not seen in game.
