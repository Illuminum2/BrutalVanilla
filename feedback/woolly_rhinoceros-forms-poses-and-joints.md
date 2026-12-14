# `measure --pose` on a form's model measures the main model's poses

- Area: tooling
- Mob: woolly_rhinoceros, stage animated (variants step)
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

The calf (form `young`) has its own body, so its poses differ from the
adult's (legs folded to other offsets, the head lifted more when
lying). `measure --model woolly_rhinoceros_young.bbmodel --pose kneel`
measured the adult's `kneel` on the calf's model: it imports `POSES`
from `build.py` without calling `build(form=...)`, so it never sees the
poses fitted to the form. I first "fixed" the calf's offsets from those
numbers, which were the adult pose's; nothing changed and the error
showed only on a second look. Workaround: `POSES` also holds the calf's
poses as `young_<name>`, measured with `--model ..._young.bbmodel`.

(`joints` has no `--model` either: a line added to
`crocodile-joints-no-model.md`.)

## What would help

`measure --pose` and `preview --pose` calling `build(form=...)` for a
form's model (or reading a `poses(form)` function), or at least a
warning that the poses are the main model's.
