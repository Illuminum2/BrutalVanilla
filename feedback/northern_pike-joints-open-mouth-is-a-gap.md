# `joints` flags an opening mouth as a gap to fix

- Area: tooling
- Mob: northern_pike, stage animated (move to the layers)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

`joints pike --animation attack` ends with

    jaw - head/bill: gap 0.97 at 0.6 s (0.83, 2.06, -9.73); new penetration 0; exposed 24 at 0.5 s (-0.05, 2.18, -11.4)  CHECK

The jaw opens 28 degrees for the bite, so the lower jaw leaves the bill: that
gap is the open mouth, the point of the clip, not a crack. The animating guide
says a gap over half a texel "is yours to fix before the reviewer sees it", and
the Done-when of the animation skill repeats it, so every mob with a mouth that
opens either argues with the rule or gets a "contributor accepted it" it did not
ask for. Here nobody was on the page to accept it.

## What would help

A way to mark a joint as a mouth (a part named `jaw`, or a card key), for which
`joints` reports the gap without CHECK; or a line in *Clips and gaps* that a
jaw opening is not a gap to fix.
