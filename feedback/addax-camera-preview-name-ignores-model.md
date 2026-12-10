# preview --camera writes the same file for every --model

- Area: tooling
- Mob: addax, variants step
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`preview addax --model addax_young.bbmodel:winter --camera 40,20` and
then `preview addax --model addax.bbmodel:winter --camera 40,20` both
wrote `preview/work/camera_40_20_1.png`, so the second overwrote the
first before I had looked at it. The `--animation`/`--time` variants
add their names to the file, but the model and coat do not.

## What would help

Put the model and coat into the file name when `--model` is given
(`camera_40_20_1_young_winter.png`).
