# The concept stage put `sway` on a small mob that the ambients table gives none

- Area: concept
- Mob: fennec_fox, stage animated
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

In the concept stage I listed `sway` in the card's `[animations]`, following the lynx's card and the skill's
"an idea's idle is the ambients `breathe` and `sway`". The contributor approved it. Only in the animation stage
did `docs/mobs/animating.md#ambients` say that a small animal (under 1 block) gets no sway. The fennec is 0.98
blocks, so I dropped `sway` and had to explain the change to an approved concept.

## What would help

One sentence in the `mob-concept` skill, where it says what an idea's "idle" becomes: "`sway` only for a mob of
1 block or more (animating, ambients)". Perhaps a `check` warning for `sway` on a card under 1 block long.
