# Feedback: sabre_toothed_tiger

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (a question), model 1, texture 2, animated 3, variants 0

## What worked well

- Starting from a close relative's script (the tiger's `build.py` and `texture.py` on `mob/tiger`, PR #124) as `layout.md` allows: the gait tables, poses, timelines and the form machinery (`FIT`, `P()`) carried over; only the tail (one bob instead of three segments), the grapple attack and `warn` were new.
- `measure --animation walk|run` gave the walk's feet in numbers right away (slide at most 0.08, sink 0.03 texel), and kept them when the front legs went from 6 to 4 deep.
- `check`'s loop-seam test caught the `warn` loop not closing three times, each with the part and the size of the jump.
- `joints --animation` found the head and the sabres sinking into the forepaws in `eat_ground` and `sleep` before the contributor saw them.
- Comparing the main model's JSON with the last commit after adding forms and coats showed that a changed `break_up` default (`shift`) had changed the approved texture; caught and undone before the hand-over.

## What did not work

- Two ideas from `next` (dire_wolf, capybara) were claimed by others within minutes of the list; `claim` refused cleanly, but the contributor had to choose twice.
- `notes --question` takes at most 4 options, so the five forms and coats of the card could not be offered one by one; I offered three combinations instead.
- A leg of odd width has no whole-texel pivot for `point("top")` ([sabre_toothed_tiger-odd-leg-pivot.md](sabre_toothed_tiger-odd-leg-pivot.md)).
- `joints` has no `--model`, so the forms' joints were checked with a script around `joints.report(review.load_look(...))` (as alpine_ibex-joints-no-variants.md says).
- `--resolve` refused the note "make him thinner" because the clicked point lay mid-chest and did not change; `--force` was needed for a change that showed only at the sides.

## Tips and tricks

- Sabre teeth: give them parts of their own (for a rest tilt and for a form that breaks one), hang them under the muzzle's outer columns, and make the jaw narrower (2 wide) between them so it opens without moving them. A jaw that reaches below the skull reads as a tongue from the front (note 5): keep its underside flush with the skull's.
- Teeth need a background: the cream jaw, chin and throat made ivory sabres vanish (note 3); tawny behind them and a dark mouth corner above each fixed it. A full-width dark mouth line read as a bar (note 4).
- Paint the faces a wide-opening jaw uncovers (the jaw's top, the muzzle's underside) dark as the inside of the mouth.
- A lying pose with forelegs laid forward: the head must rise by the paws' depth, and a form with a scaled pose needs one fixed head height of its own (`head_floor` in `P()`), not the adult's lift scaled or added to.
- A loop section's seam that keeps a tiny jump: a finer `Timeline(tolerance=...)` closes it.

## Problems found

- `break_up`'s default `shift` is 1.5; passing `shift=1.0` "to keep the default" silently changed the approved texture. Nothing warns that the main model's texture changed when forms and coats are added; `build --compare` would show it, but the variants step does not ask for it.
