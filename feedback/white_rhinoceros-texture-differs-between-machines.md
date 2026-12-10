# A texture rule gave two other texels on another machine

- Area: tooling (`check`, the texture library), texturing guide
- Mob: white_rhinoceros, shipped (found while moving its animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: major (CI red on the pull request since the ship, three days, cause unknown)

## What happened

`check` in CI (Linux, x86-64) reported both models as "differs from what
build.py builds (textures)" on every run since the ship, while `check` on
the machine that built them (macOS, arm64) was clean. Same Python
packages, same commit.

The cause, in the mob's own `texture.py`: the skin fold behind the
shoulder is drawn where a texel's centre is less than 0.6 texel from a
line given by `np.interp`. One texel on each side of the chest
(y 20.5, z -2.5) lies 0.6 from it to the last bit. numpy's `np.interp`
computes `slope * (x - x0) + y0`; on arm64 the compiler fuses the multiply
and the add into one rounding, on x86-64 it rounds twice. Here the two
differ by one bit (-1.9000000000000001 against -1.9), so the texel is in
the crease on one machine and outside on the other. These are the "two
texels on one body box" of the owner's pass in `white_rhinoceros.md`.

Shown without a second machine: building with `np.interp` replaced by a
plain multiply-then-add in numpy changes exactly those two texels per
texture and nothing else.

Fixed in the mob by measuring 0.01 off the crease, so no centre lies on
a threshold; the committed textures stay as they were, texel for texel,
with either rounding.

## What would help

- `docs/mobs/texturing.md`: a rule must not compare a position with a
  threshold that texel centres can hit exactly (centres sit at halves;
  a slope of 1/5 puts them on tenths). Keep thresholds off those values,
  or round the measure first (`np.round(off, 6)`).
- The texture library promises the same numbers on every platform for
  positions and noise; `np.interp` (and `np.sin`, `np.cos`, `np.exp`)
  in a mob's rule are outside that promise. A small `texture.interp`
  that multiplies and adds in separate steps would keep it.
- When `check` finds the textures differ, name the texels (cube, face,
  position), as it does for other findings: "two texels on the chest at
  y 20.5" would have pointed at the fold at once.
