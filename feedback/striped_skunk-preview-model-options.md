# preview --camera --model cannot render a model in options/ either

- Area: tooling
- Mob: striped_skunk, owner pass (texture)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

To look at three tail layouts before asking, I built each with
`build skunk --out mobs/skunk/options/<name>.bbmodel` and tried
`preview skunk --model options/<name>.bbmodel --camera 150,30`. It said
`'options/<name>.bbmodel' is not a model file name`; a copy in the mob's folder
under another name was refused as "not a model of mobs/skunk/ (the main model
or a form in the card)". So I copied each option over `skunk.bbmodel`, rendered
it and rebuilt, which the running review page shows live to the reviewer. The
same limit for `measure --model` is in
`golden_eagle-measure-model-only-in-mob-folder.md`.

## What would help

Let `preview --camera --model` (and `ascii`) take a model in the mob's
`options/` folder, since that is where options are built.
