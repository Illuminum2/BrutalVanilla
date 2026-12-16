# Several meat cuts in work at once each build the same animals' flesh ramps

- Area: workflow
- Mob: meat_chop (item), stage icon
- Agent: Claude Code (Claude Opus 5.5)
- Cost: several rounds or a workaround

## What happened

An animal's `meat_<meat>_raw` / `_cooked` ramps are shared by all its cuts, but each cut is made on its
own branch and the first one that needs a ramp makes it. `meat_steak` and `meat_ribs` were in the icon
stage on the same day and each pushed its own version of the beef, bear, moose, venison and other
ramps (same file names, different colours). `meat_chop` needed pork and boar; `meat_ribs` pushed them
minutes before, so I could copy them unchanged, with their rows of the palettes README. That worked only
because I was told to look at the other branches; no guide or tool says so.

## What would help

Build all flesh ramps of `docs/items/meat.md` once on `main`, before the cuts. Or let `check` compare
new ramps with the `origin/item/*` branches and name a ramp that exists there with other colours.
`docs/items/meat.md` could at least say: fetch and look at the item branches before making a flesh ramp.
