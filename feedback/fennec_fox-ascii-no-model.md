# `ascii` has no `--model`, so a form's texture cannot be read as text

- Area: tooling
- Mob: fennec_fox, stage animated (variants step)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

To check where the kit's eyes landed on its taller skull I ran
`ascii fennec_fox --model fennec_fox_young.bbmodel --cube skull --face north` and got
`error: unrecognized arguments: --model`. `measure`, `joints` and `preview --camera` take `--model`; `ascii`
does not, so I rendered a picture instead.

## What would help

`--model` on `ascii` (and `:<coat>`), as the other commands have it.
