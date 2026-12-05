# Reading a reviewer's words

Reviewers describe what they see in their own words. The table under
[Words](#words) turns common ones into what they mean in this style and
what to change; [Turns](#turns-pitch-yaw-roll) is the notation for
rotations. In this
pixel style a gradient is never a smooth blend: it is ramp steps with
dithered, broken borders. When a note is ambiguous, restate it in one line
in your answer ("I read 'softer' as less contrast between the leg bands")
and go ahead on the most likely reading; the reviewer reopens the note if
you read it wrong.

## Turns: pitch, yaw, roll

One notation for which way a part turns, shared by the reviewer, the page
and the scripts. A part turns about its pivot; a signed number of degrees
means exactly what it means in `rot(x, y, z)` in `build.py`.

| Word | Is | Positive turns | Positive is counter-clockwise seen from |
|---|---|---|---|
| pitch | rotation x, about the left-right axis | the nose up, the top of the part back | the mob's right |
| yaw | rotation y, about the up axis | the nose to the mob's left, its right side forward | above |
| roll | rotation z, about the front-back axis | the right side up, the left side down | behind |

So "head pitch -10" is `rot(-10, 0, 0)` on the head: nose 10 degrees
down. "Clockwise" always needs its side: a reviewer who says only
"clockwise" means it as they saw it, so take the side from the note's
camera (`notes` prints it), and when that leaves it open, restate it in
your answer in the mob's words ("I read it as nose down, pitch -10").
Left and right are the mob's own. `gait.body_motion`'s roll, pitch and
yaw turn the same way, but there the number is an amplitude and a
negative one turns the phase over.

The page shows it: **Rotation** on the viewer draws the three rings with
an arrowhead in the positive direction, at the pivot of the part the
note's point is on ([review](review.md#the-review-page)). For a note on a
point, `notes` prints that part's pivot. Answer a note about a turn in
this notation, with the part and the numbers ("head pitch -55 -> -45").

## Words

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
| "stiff", "robotic" | everything moves together, evenly | lag and smaller amplitude on passive parts (ears, tail, fur), two or three periods with shifted phases in an ambient |
| "alive", "more life" | nothing happens while standing | the ambients (`breathe`, a larger `sway`), a gesture more or more often (`every`), blinking |
| "jittery", "twitchy" | too fast or too many small motions | longer periods, fewer overlapping formulas |
