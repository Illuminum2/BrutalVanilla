# Comparing an old clip's numbers with the new one needs the old model swapped in

- Area: tooling
- Mob: badger, stage animated
- Agent: Claude Code (Claude Opus 5.5)
- Cost: a workaround

## What happened

The brief asks to keep what is there and to list what changed. To compare the old `dig`, `fall_asleep`,
`sleep`, `wake_up` and `attack` (feet, `joints`) with the new ones I copied the committed `.bbmodel` aside,
put it back in place of the new one, ran `measure` and `joints`, and restored the new one. `measure
--model old.bbmodel` refuses: "old_tmp.bbmodel is not a model of mobs/badger/ (the main model or a form
in the card)". The same limit as in the owner's pass (options in `options/`, `feedback/badger.md`) and in
`golden_eagle-measure-model-only-in-mob-folder.md` and `red_squirrel-options-cannot-be-measured.md`; this
is one more case of it: the model from before a change.

## What would help

`measure` and `joints` accepting `--model <path>` for any `.bbmodel` of this mob's rig, or a
`--ref <git revision>` that reads the model from git.
