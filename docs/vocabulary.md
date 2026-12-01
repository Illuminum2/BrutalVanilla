# Reading a reviewer's words

Reviewers describe what they see in their own words. This table turns
common ones into what they mean in this style and what to change. In this
pixel style a gradient is never a smooth blend: it is ramp steps with
dithered, broken borders. When a note is ambiguous, restate it in one line
in your answer ("I read 'softer' as less contrast between the leg bands")
and go ahead on the most likely reading; the reviewer reopens the note if
you read it wrong.

| They say | It means here | Do |
|---|---|---|
| "slight gradient", "fade" | lighter or darker across the area in steps | shade by position (`p.y`, `p.z`) over 2 to 3 steps, wrapped in `break_up` so the borders dither |
| "flat", "bleak", "boring", "plain" | large one-colour areas | `break_up` the coat; a few single texels a step off; darker at joints and towards the belly |
| "more depth", "3D", "pop" | not enough light and shadow | tops a step lighter, undersides and backs darker, joints a step darker; a little more contrast between neighbouring parts |
| "too busy", "noisy", "messy" | too many steps or too much speckle | fewer steps per surface (3 to 4), smaller `shift` and `speckle`, larger noise `scale` |
| "softer", "smoother" | less contrast | narrower range of steps; borders still dithered, never blended |
| "dirty", "muddy", "smudged" | dark speckle or dark clumps where the coat should be clean, or colours of different ramps mixed | less dark speckle, fewer dark clumps; keep one ramp per material |
| "washed out", "pale" | too light or too little contrast | move the range a step darker, widen it a step |
| "too uniform", "too perfect" | symmetric or regular | variation with `mirror=False`; irregular edges (`clear` on a plane's edge) |
| "pixelated", "too sharp" | lone texels of high contrast | speckle only one step off its neighbours, never the darkest next to the lightest |
| "chunky", "bulky" | thick boxes | usually praise; if not, take a texel off the thickest box |
| "blocky", "too boxy" | silhouette reads as a few big boxes | a step in the outline (a narrower box on top, a hump), not more small boxes |
| "too thin", "skinny" | boxes too narrow for the animal | widen the body or legs by 2 texels (keeps pivots whole) |
| "more fluffy", "fluffier" | fur that stands out of the outline | flat planes or small tufts on the outline (ruff, fringe), ragged edges |
| "cuter" | a younger, rounder look | bigger head, shorter snout, lower and wider body, shorter legs |
| "scarier", "meaner" | a threatening look | lower head, heavier shoulders, eyes closer under a darker brow |
| "heavier", "more weight" | the motion lacks mass | slower, smaller swing, more body bob, a settle after each step or landing |
| "snappier", "punchier" | the motion is too even | shorter anticipation and a fast strike, then `settle`; fewer in-between frames |
| "floaty" | parts drift, no contact with the ground | feet planted (slide under 0.3), faster drops, less lag on heavy parts |
| "stiff", "robotic" | everything moves together, evenly | lag and smaller amplitude on passive parts (ears, tail, fur), uneven idle periods |
| "alive", "more life" | nothing happens while standing | idle formulas: breathing, an ear flick, a head turn, blinking, at uneven periods |
| "jittery", "twitchy" | too fast or too many small motions | longer periods, fewer overlapping formulas |
