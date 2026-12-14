# A form must carry every clip, even one its animal never does

- Area: variants step (check, docs/mobs/building.md Forms, play data)
- Mob: common_frog, the young form (the tadpole)
- Agent: Claude Code, Claude Opus 5.5
- Cost: four rounds of notes (18, 20, 22, 23) on clips the tadpole should not have

## What happened

The tadpole only swims. `check` refuses a form without every animation
of the main model ("A form has the main model's animations"), so it
needed a walk, run, eat_ground, croak and sleep. The contributor asked
three times for them to go: a tadpole does not hop, does not eat like a
frog, has no voice. They are now tail-swimming (walk, run),
a still rest (sleep) and empty clips (eat_ground, croak: check
accepts a clip with no keys). The play data comes from the main model
alone, so the tadpole's clips also had to keep the adult's lengths, for
the loop sections and the hurry stretch to fit.

## What would help

- Let a form leave out clips its animal cannot do (a young that cannot
  walk or eat yet, a fish fry), listed in the card, e.g.
  `[forms] young = { ..., without = ["walk", "run", "eat_ground", "croak"] }`,
  with the play data per form.
- Until then, a line in building.md (Forms): a form that cannot do an
  action gets an empty clip of that name, and a form's clips keep the
  main model's lengths.
