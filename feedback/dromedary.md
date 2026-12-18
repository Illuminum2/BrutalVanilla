# Feedback: dromedary

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 0, texture 0, animated 3 (an overlap question, the neck bend and browse, a follow-up question), variants 3 (calf eye, calf feet, calf muzzle)

## What worked well

- Gait update (#253): only the cycle changed, 0.75 -> 0.397 s, taking the run from 3.68 to 6.90 blocks/s (plan 6.9); stride 2.74 blocks (2.76 before the pads went), 2.5 strides a second; swing, duty and body motion unchanged.
- `claim` followed by `review` and the `mob-concept` skill: the mob was claimed, the page up and the concept started in one turn with nothing to decide twice.
- `notes --questions-file`: the run gait, the dash and the forms and coats were settled in one round of three questions.
- `gait.PACE` was already in the gait tool, so the camel's real fast gait needed no table of my own; the walk's own pace-like table (fore foot 0.12 after the hind) went straight into `gait.walk`, and `measure --animation` showed slide under 0.1 texel on the first try.
- The moose's shin parts below the knee were the pattern for a kneeling animal; reading its `sleep` poses saved working the fold out from scratch.
- `measure --pose` printed per leg how far a foot floats or sinks: three poses (front-kneeling, kneeling, the dash's crouch) were put on the ground in two rounds without looking at a picture.
- A note's `re-render:` line reproduced the reviewer's exact view.

## What did not work

- `refs` hit Wikimedia's rate limit after two calls and called it "is this machine offline?"; some searches crashed on Windows on a title's characters ([refs crash](dromedary-refs-search-unicode-crash.md), and a line added to the ibex's rate-limit file).
- `joints --animation` took about two minutes per long clip, so a loop over six clips ran into the agent's command limit ([slow joints](dromedary-joints-animation-slow.md)).
- My first fix of the gap at the neck's bend (note 3) moved the boxes without checking the bend from below first: it opened a new gap and the contributor had me revert it. An angled two-box joint wants `joints` and a close-up of that joint before the answer, not after.
- `measure --pose <name> --model <form>.bbmodel` lays the main model's `POSES` on the form: the calf's numbers came out 5 texels under the ground, which meant nothing. I measured the calf's clip instead (`--animation kneel`, foot heights).
- `ascii` has no `--model`, so a form's or a coat's face cannot be printed as text.

## Tips and tricks

- Gait update (#253): a longer stride from a lower duty opened the neck - front leg gap that `joints` already flags (0.55 texel at duty 0.45, 0.91 at 0.4, 1.28 at 0.3; swing 28 at duty 0.35 gave 1.53), so the pace kept its table and only the cycle changed.
- For a form with a body of its own, put every box, pivot and leg of each form in one table (`SHAPES[form]`) and compute the poses from it (`poses(shape)`): the front-kneeling tilt from the knee height and the hip-to-shoulder distance (`asin((knee - 1.5) / distance)`), the kneeling drop from the chest's bottom, texel offsets scaled by the leg length. One set of animation functions then fits the adult and the calf.
- A function default like `p=POSES` is evaluated at definition time; with the poses computed below the functions, use `p=None` and pass the poses in from `build()`.
- A chewing loop: the chew's period must divide the loop section, and the `between()` window must reach 0.3 s beyond both ends of the section, or the seam jumps or fades.
- A camel kneels front first and gets up hind end first, so both ways pass the same front-kneeling pose: one pose, used twice.
- A 2 x 2 eye plus a brow is too big on a 4-texel skull (the calf, note 5): one texel at the skull's front corner, shown on the side and the front face, reads as a young animal's eye.

## Problems found

- `measure --pose` with `--model` uses the main model's `POSES`, not the form's own (see above): it should take the poses of the form, or say that it cannot.
- `joints` reports CHECK for pairs of cubes that only meet inside a third one (the neck and the front legs, both inside the chest); these can never show.
- `refs --search` crashes with `UnicodeEncodeError` on the Windows console ([refs crash](dromedary-refs-search-unicode-crash.md)).
