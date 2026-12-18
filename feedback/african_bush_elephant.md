# Feedback: african_bush_elephant

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (the same session also pulled, claimed and released the woolly rhinoceros before this mob)
- Rounds: concept 1 (four questions in one set), model 1, texture 2, animated 0 (approved at once; forms approved with Ship)

## What worked well

- Gait update: swing 22 -> 24 and cycle 0.66 -> 0.63 s took the run from 4.56 to 5.20 blocks/s (#253, plan 5.2); stride 3.01 -> 3.28 blocks; duty kept at 0.45, so a foot is always down; slide 0.17, sink 0.08 texel at most in all forms.
- Asking the concept's open points as one `--questions-file` set
  (feeding name, a new gesture, extras now or later, forms) settled the
  whole concept in one round, with the recommended options marked.
- The white rhinoceros as a template: its `build.py` (BODY tables, poses
  with `about=`, the wallow's roll onto the side) and `texture.py` (folds,
  spots by position) carried straight over to a much larger animal. The
  rhino's wallow became the elephant's lying sleep with new numbers.
- `measure --pose` before timing: every lying and feeding pose was fixed
  in numbers (lowest point, boxes through each other) before any clip
  was written; the contributor approved the animations without a note.
- `ascii --stats` and `check`'s colour-per-face warning caught a 10-colour
  skull side before the contributor saw it.
- `gait.walk` with a table of my own (the fast amble) gave clean feet at
  the first try: slide 0.07 / 0.15, sink 0.02 / 0.14 texel.

## What did not work

- `--resolve` on the untextured model refused a real change (ears 3
  texels up) because the clicked point lies mid-face; `--force` was needed
  ([african_bush_elephant-resolve-untextured-move.md](african_bush_elephant-resolve-untextured-move.md)).
- Wikimedia rate-limited `refs --add` after four downloads with the
  misleading "is this machine offline?" (added to
  [alpine_ibex-refs-rate-limit-message.md](alpine_ibex-refs-rate-limit-message.md)).
- `joints --animation` on the 19.8 s sleep took over ten minutes (1256
  poses); a loop over all clips ran past the shell's 600 s timeout.
- "Less noisy" (note 4) and the flat-block warning pull against each
  other: calming `break_up` made 6x6 and 8x8 one-colour blocks on the
  back and belly at once. What helped was putting tops and belly between
  two ramp steps so the dither mixes them, not a smaller shift.
- A trunk curling to the mouth swept through the chest in every simple
  timing (lags positive, negative, none); only an in-between pose with
  the trunk swung forward kept it out (4.3 -> 1.5 texels).

## Tips and tricks

- A segmented trunk (or any chain that curls back on itself): compute
  the cumulative angles of the chain by hand on paper (end points per
  segment) before writing the pose; the mouth sits only 2-3 texels in
  front of the chest on a short-necked head, so the curl needs the top
  segment swung forward and a forward pose on the way.
- Ears that are thin plates beside the body: put the pivot one texel
  inside the chest's side so `joints` does not call them floating, and
  make them read with a lighter smooth outer face and a dark rim on the
  back and lower edges (outer face about 1.5 steps above the flank).
- A lying sleep on one-box pillar legs: hind end down with the hind legs
  stretched back (no knee), then forelegs folded back under the chest,
  then the rhino's roll over the lower left edge. Raise the head when
  lying sternal so long tusks (the old form) stay clear of the ground.
- Long `joints --animation` runs: run one clip at a time, the long ones
  in the background, and work on the next clip meanwhile.
- Forms that keep the body, legs and ears of the main model and differ
  only in head, trunk and tusks let every pose and the walk serve all
  four models without form-dependent numbers.

## Problems found

- `measure --animation` and `joints` report the walk's legs pushing 1.5
  to 2 texels into the body at their tops as `CHECK`: that happens inside
  the body on every pillar leg that swings; the CHECK line cannot be
  told apart from a visible fault without looking at the point.
- `ascii` has no `--model`, so a form's or coat's faces (the old form's
  torn ears) cannot be read back as text; only `preview --model` shows
  them.
- `preview --model <form> --camera ...` writes the same
  `camera_<yaw>_<pitch>_<zoom>.png` for every model, so previews of
  several forms overwrite each other.
