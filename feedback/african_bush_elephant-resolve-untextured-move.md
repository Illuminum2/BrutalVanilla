# `--resolve` refuses a moved part on the untextured model when the click was mid-face

- Area: review page
- Mob: african_bush_elephant, stage model
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

Note 2 ("move the ears a bit up") was clicked in the middle of the ear's
outer face. I raised the ears 3 texels and rebuilt; `notes --resolve 2`
refused: `the view did not change around the clicked point: 0/4096 px
changed in the 64x64 region ... 3153/920664 px in the whole view`. The
model has no texture yet, so the ear's face is one flat grey and shifting
it 3 texels changes nothing inside the 64 px window; the change showed at
the ear's edges. `--force` was needed for a change that was real.

## What would help

When the model is untextured, or when the moved part's outline changed,
count the part's own silhouette change (or widen the window to the clicked
part's screen box) before refusing.
