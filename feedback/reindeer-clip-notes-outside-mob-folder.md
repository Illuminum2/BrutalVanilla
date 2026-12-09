# The animation skill asks for clip notes in docs/clips, AGENTS.md forbids writing there

- Area: workflow
- Mob: reindeer, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The `mob-animation` skill's "Done when" asks that "every animation you
made has its clip note, `docs/clips/<name>.md`", and `docs/clips/README.md`
says to write the file when a name has none. AGENTS.md's "Never" list
forbids writing files outside `mobs/<id>/` except a new ramp, the backlog
file and `feedback/`. I followed the skill (new `dig.md` and `trot.md`,
a line in `graze.md`), but `ship` does not commit `docs/clips`, so they
went in a commit of their own.

## What would help

Add `docs/clips/<name>.md` to the exceptions in AGENTS.md's "Never" list,
and have `ship` commit changed clip notes with the mob.
