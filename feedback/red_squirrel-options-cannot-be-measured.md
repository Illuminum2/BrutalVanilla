# Option models cannot be measured, and a note waiting on a question blocks the wait

- Area: tooling
- Mob: red_squirrel, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: several rounds or a workaround

## What happened

1. To offer two tails I wrote `options/a.bbmodel` and `options/b.bbmodel`
   (a throwaway script calling `build(tail_style=...)` and `save`, since
   nothing builds options). `measure red_squirrel --model
   options/a.bbmodel` refused: "'mobs/red_squirrel/options/a.bbmodel' is
   not a model file name"; `--model` takes only a file in the mob's own
   folder. The same for `joints` and `preview --camera`. The workaround
   was to copy each option into the mob's folder, measure and render it,
   and delete it again.
2. A note that needs the contributor's answer to a question first
   (here: the tail taper had to step by 2 texels) stays open, and
   `notes --wait` then returns at once with it every time, so the agent
   cannot wait for the answer. The workaround was to `--resolve --force`
   the note with "not changed yet, depends on the question", as an
   earlier mob did.

## What would help

1. Let `--model` take a path under the mob's folder, `options/` included;
   and a `build <id> --option a --arg tail_style=plume` that writes
   `options/a.bbmodel` from `build()` with keyword arguments.
2. A way to mark a note as waiting on the open questions (or have
   `--question` take `--for-note <n>`), so `--wait` blocks until the
   answers come.
