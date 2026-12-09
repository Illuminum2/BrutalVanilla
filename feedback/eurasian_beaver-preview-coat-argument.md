# preview --model's help does not show how to name a coat

- Area: tooling
- Mob: eurasian_beaver, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`preview --help` says `--model MODEL  with --camera: another .bbmodel in the mob's folder, :<coat> for a coat
(default <id>.bbmodel)`. I read it as `--model :dark` and got "':dark' is not a model file name".
`--model beaver.bbmodel:dark` works.

## What would help

Give the example in the help text: `beaver.bbmodel:dark`, or accept `:dark` as the main model's coat.
