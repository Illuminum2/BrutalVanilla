# Feedback: fang

- Agent: Claude Code (Claude Opus 5.5)
- Sessions: 1
- Rounds: concept 1 (two questions on the family), icon 2 (the rim question, one note)

## What worked well

- `next`, `claim` and `review` ran without a hitch; `claim` set the issue to `status: concept`,
  assigned it and opened the draft pull request in one go.
- `notes --questions-file` with two choices settled the family (one shared `fang` plus
  `shark_tooth` and `sabre_tooth`) and the overlay approach in one round, before anything was drawn.
- One axis `source` with a non-mob value (`predator = { word = "fang" }`) and `[combinations]` for
  `shark_tooth` and `sabre_tooth` expressed a three-member family with overlays cleanly; `check`
  accepted it at once.
- `preview/icons.png` showed all three members with their ramps after each build: one image per
  round was enough to judge the drawing.

## What did not work

- A member with an outline of its own cannot be drawn: overlays cannot erase, so the sabre and the
  shark tooth had to be grown out of the fang ([fang-member-own-drawing.md](fang-member-own-drawing.md)).
- The close warning (`fang` and `sabre_tooth`, dE 7.6) fires for two members that share their
  ramps on purpose and differ only in shape; it cannot tell "same colour, other outline" from
  "can't tell apart". I told the contributor rather than change a ramp.
- `notes --resolve` printed a `mobs/` path for an item's diff
  ([fang-notes-prints-mobs-path.md](fang-notes-prints-mobs-path.md)).
- The guides say to make an item in `.worktrees/<id>/`; this session was started in a Claude Code
  worktree under `.claude/worktrees/` and claimed there. It worked, but the guide does not say
  whether that is fine.

## Tips and tricks

- The note "make it more realistic, it looks off" on the neck was about the root's colour and the
  join: a brown root (`bear_muzzle`) read as a handle. A tooth reads as a tooth with a pale enamel
  crown (`crocodile_tooth`) on a darker, duller ivory root (`boar_tusk`), the neck a straight line
  across the tooth (constant `x - y` for a diagonal item), and the root tapering to a point.
- For a diagonal sprite, plan the two edges row by row (leftmost and rightmost x per row): steps of
  2 per row on the upper edge near the tip and 1 lower down give a gentle curve.
- For overlays that broaden a shape, repaint the old rim texels as the middle step and put the new
  rim one or two texels further out, tapering the broadening to nothing at the neck so no lip forms.

## Problems found

- `notes --resolve` names the change diff under `mobs/<id>/` for an item (see the problem file
  above).
- The fang idea (`backlog/items/fang.md`) lists members "with a drawing of their own", which the
  pipeline cannot make.
