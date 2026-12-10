# Which side column 0 of a front face is was not written down; the inner ear went on the wrong edge

- Area: texture
- Mob: fennec_fox, stage texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

I wrote the inner-ear template for `ear_right`'s `north` face assuming column 0 was the ear's inner edge. It
is the mob's right side (+x), the outer edge of the right ear, so the pale hairs sat on the inner edge and the
sandy rim on the wrong side. Nothing flagged it; I noticed while working on a later note and confirmed with a
throwaway script printing `p.fx` against `p.x`.

## What would help

A line in `docs/mobs/texturing.md` (features from a template): on a `north` face column 0 is the mob's right,
on `south` its left, on `east` the back, on `west` the front, as the viewer sees each face. Painting such
parts by a rule on `p.x` avoids the question.
