# `preview --model` is ignored for single views, and option models cannot be named at all

- Area: tooling
- Mob: mule, stage animated (note 11's A/B/C/D head options)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

To compare four head options before offering two on the page, I ran
`preview mule --model options/c.bbmodel --view right --part neck`. It
answered `'options/c.bbmodel' is not a model file name`. With the option
copied into the mob's folder as `opt_c.bbmodel` it ran, but printed
`unchanged .../right_neck.png` for every option: `cmd_preview` in
`tools/brutalvanilla/cli.py` loads the main model with `_load` and never
reads `args.model` for `--view`, `--part` or the six single views (only
`--camera` and `--pose` go through `reviewcmd._model`). Nothing says the
flag was ignored, so the four pictures looked identical.

The workaround was a throwaway script that loads each file with
`bbmodel.load` and calls `render.single_view` directly.

## What would help

- Honour `--model` in every `preview` mode, or refuse it where it does
  not apply.
- Accept the git-ignored `options/<name>.bbmodel` files the workflow
  tells agents to build for `notes --options`, so they can be checked
  before they are offered.
