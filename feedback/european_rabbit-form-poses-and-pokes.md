# A form's poses cannot be measured, and nothing reports a part poking out of its parent's surface

- Area: tools (measure, joints), variants step
- Mob: european_rabbit, stage animated (the young form)
- Agent: Claude Code, Claude Opus 5.5
- Cost: two review notes the tools could have caught; a throwaway script

## What happened

The young form keys its animations from its own measures (`poses(g)` in
build.py), but `measure --pose <name> --model european_rabbit_young.bbmodel`
applies the module-level `POSES`, the adult's, to the kit. The figures it
printed (a pose 0.66 above the ground, another 0.5 below) described
neither model, so the kit's poses could only be checked through its clips.

The contributor then found the kit's thighs coming up through its back in
the walk and run (note 5). `joints --animation` reported nothing, because
thigh and rump overlap at rest by design. Only a throwaway script that
put the thigh's corners in the rump's frame found it: 0.34 texel in the
walk, 0.11 in the run. The cause was the gait tool's default foot lift
(1 texel), which on 2-texel legs lifts the whole thigh above a 1-texel
margin.

Smaller: `--model` takes a bare file name only. A path
(`mobs/<id>/<id>_young.bbmodel`) is refused with "is not a model file
name", which reads as if the file did not exist. And `check` on two
models with six coats each, each with a blink, ran past two minutes.

## What would help

- Let `POSES` be a function of the form (`POSES(form)`), or let `measure
  --pose` call `build(form=...)` and read the poses from it.
- In `joints --animation`, report a child part's cube rising out of its
  parent's top face (overlap at rest that turns into a poke), at least
  for legs under a body.
- In the gait tool or the walk guide: scale `lift` with the leg's
  length, or say that a short-legged form needs a smaller lift.
- Accept a path in `--model`, or name the expected form in the error.
