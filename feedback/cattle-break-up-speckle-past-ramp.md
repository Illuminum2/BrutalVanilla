# `break_up` speckle and dither reach past the steps a rule keeps to

- Area: tooling
- Mob: cattle, stage texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor (three rounds of changes before showing the texture)

## What happened

Five ramps, each rule clipped inside a few steps (the coat 1.6..4.6, the white 1.6..3.6), still
gave 20 to 23 colours, and `check` warned above 16. Counting the texels per ramp step showed a
handful at the far ends (bear_fur 0 and 6, two texels each): `break_up` adds noise up to
shift / 2, then a grain of 0..1 before flooring, then speckle of ±1, so a value of 1.6 can land
on step 0. Clipping the rule's value cannot stop that.

## What would help

An option on `break_up` (or `Sheet.shade`) to keep the result within given steps, `lo`/`hi`, as
the cattle's `within()` wrapper in `mobs/cattle/texture.py` does with `np.clip` after
`break_up`; and a line in `docs/mobs/texturing.md` that the colour count is set by the steps
after break_up, not by the rule's range.
