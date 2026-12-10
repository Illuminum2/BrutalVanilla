# `measure --pose` with `--model <form>` measures the main model's poses

- Area: tooling
- Mob: cattle, stage animated (forms)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor (one wrong line in a clip note, caught before the hand-over)

## What happened

`measure cattle --model cattle_young.bbmodel --pose kneel` put the module-level `POSES` of
`build.py` on the calf's boxes. Those poses are made for the cow's pivots and leg length. The
calf's animations use poses made for the calf in `build(form=...)`. So the numbers (hind feet
1.35 texels under the ground) described a pose the calf never takes. They stayed the same
after I changed the calf's poses, which is how I noticed. Sampled in its own sleep
(`--animation sleep --frames 73`), the calf's feet stayed within 0.06 of the ground.

## What would help

Let `POSES` depend on the form (for example `FORM_POSES = {form: {...}}`), and have `--pose`
use it when given `--model`. Or have `measure --pose --model <form>` say that it shows the main
model's poses. Until then, `animating.md` could say to check a form's poses in its animation,
with `--frames` high enough to land on them.
