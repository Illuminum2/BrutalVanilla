# Feedback: meat_shank

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 0, icon 2 (two questions, no texel notes)

## What worked well

- `claim` printed the next steps, including the reminder about a new
  session, so the turn could go straight on.
- `[axes]` with `ids = "{state}_{source}_shank"` and `"@cooked"` gave all
  18 members from nine lines; the overlay for the cooked browning took
  one extra drawing.
- `preview/icons.png` showed every member with its ramps, enough to
  check the whole family from one image.

## What did not work

- The animal flesh ramps were only on unmerged branches, in two
  different versions ([meat_shank-unmerged-ramps](meat_shank-unmerged-ramps.md)).
- `notes --question` refuses a second question while one is open, so
  two independent questions (ramps, rim) took two rounds of waiting.
  Asking both in one call with `--questions-file` would have avoided it.
- `--question` needs `--header`, and that is only found by the error.

## Tips and tricks

- A cross-section reads best with the bone ring off centre and darker
  seams splitting the flesh into lobes; a one-texel side band under the
  face makes it a slice and not a coin.
- A cooked member runs over 12 colours fast (flesh, fat, bone, crust):
  use the marrow core from the flesh ramp and one browning step.
- Before drawing a meat cut, check which animal ramps are on `main` with
  `ls style/palettes/meat_*` and compare the other cut branches.

## Problems found

- `check` warns that most cooked members of a cut are within dE 10 of
  each other (cooked elephant against cooked rhino: 0.6). The cause is
  the shared cooked ramps, so every cut family will raise the same
  warnings until the meat guide settles them.
