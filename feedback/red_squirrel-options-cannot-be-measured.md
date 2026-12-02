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

## Later, in the animation stage

3. `ascii` has no `--model` at all, so an option's faces could not be
   read back; I checked option B by building it as the main model and
   building A again afterwards.
4. `measure --pose` shows planted legs below the ground (-0.25 texel)
   that the animation keeps at 0, since only timelines solve planting.
   A note in its output ("planted legs are solved in animations, not
   here") would save a round of doubt.
5. Leg twist and splay signs: the convention in `building.md` ("+y turns
   its right side forwards") led me to twist the legs the wrong way
   twice; a line per leg side ("toes out: +y on a right leg, -y on a
   left one") in `animating.md` would help.
