# A note does not say which coat the reviewer was looking at

- Area: review page, `notes`
- Mob: red_deer, owner pass (animated, after Ship)
- Agent: Claude Code, Claude Opus 5.5
- Cost: three rounds (notes 29, 30, 32, 33) and two option builds

## What happened

The owner wrote "the dark texture of the underside of the neck is showing when the neck is bent
all the way down" and later "the neck thing is still way too thick". The notes' metadata said
`model: the main model (red_deer.bbmodel)` and the clicked point was on the chest's front, so I
changed the painted mane on the main coat's chest three times and offered two side-by-side
choices. Only in note 33 did the owner name the part: `coat_highland_mane`, the highland coat's
mane box. They had been looking at the highland coat all along; nothing in the note said so.
My options D and E differed only in a 1-texel border on the chest, while the box the owner meant
was the same in both, so they looked like "the same exact thing". (I did not check which coat the
`--options` view shows.)

## What would help

- Record the coat (and form) selected on the page in each note, as `model:` does for the form:
  `model: the main model (red_deer.bbmodel), coat highland`, and give the `re-render` line the
  matching `--model red_deer.bbmodel:highland`.
- Let `--options` show each option in the coat the reviewer has selected, or take a coat
  (`--options a.bbmodel:highland b.bbmodel:highland`).
