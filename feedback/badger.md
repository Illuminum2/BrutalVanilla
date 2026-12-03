# Feedback: badger

- Agent: Claude Code (Claude Opus 5.5 in the last session)
- Sessions: 2 (concept to first Ship; then the owner's change request). The second wrote this note, and
  knows the first only from its notes, scripts and card
- Rounds: concept 0, model 4, texture 9, animated 3 (three questions)

## What worked well

- `gait.walk` with a gallop table and `body_motion` gave a run without warnings on the first try
  (slide at most 0.11 texel), and its lines go straight into the card's `[run]` table.
- `check`'s vocabulary warnings were a complete checklist for the owner's request, apart from `attack`.
- A `--question` with options got an answer within seconds, three times.
- `joints` and `build --compare` proved that a box added late changed nothing already approved.

## What did not work

- `status` and `notes --wait` treat an old Ship as covering new work
  ([badger-status-next-after-change-request](badger-status-next-after-change-request.md)). In a new clone
  `--wait` also replays every old event and then says "commit and push the update now; no second Ship is
  needed", before the contributor has seen the changes.
- After a Ship the page offers no Ship for the owner's change requests, so the contributor's approval of
  six new animations had to be a question.
- Building took 1.5 to 4.5 minutes with ten animations while other builds ran on the same computer.
  `build` keys every animation again even when one pose changed. `build --animation <name>` would help.
- `Timeline(planted=...)` on all four legs of a 7 second animation was too slow to use here.

## Tips and tricks

- Instead of `planted`, solve the feet once per pose with `gait.stand` (`stood()` in `build.py`) and let
  the timeline blend: on 3-texel legs the feet stayed within 0.12 texel of the ground while getting up.
- A one-box body can still curl up: head yaw 115 degrees, moved 3 to the side and 5.5 forward so its cheek
  lies on the chest, and the tail 75 degrees to the same side. The tapered head then fits the chest.
- A neck box that turns only while the head turns (a half sine) fills the bend, and is hidden before and after.
- Keep a hidden box's faces out of the planes of the boxes around it: `match_flush` gave the skull's back
  the neck's colours until the box moved a texel.
- In `sleep`, write every formula so it is 0 at 0 s; then the three sleep animations join exactly.
- Time one animation by replacing the others in `build.py` with empty functions from a throwaway script.

## Problems found

- `measure --animation run` prints no slide, though the card has a `[run]` table: it reads only `[walk]`.
- `preview --animation` leaves an untracked strip in `preview/`, which `git add mobs/<id>` picks up.
- `measure --pose` shows a pose without the feet that `build.py` solves later, so it reports feet below
  the ground that the animation does not have.
