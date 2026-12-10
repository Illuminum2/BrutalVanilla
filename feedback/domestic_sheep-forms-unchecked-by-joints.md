# Forms cannot be checked by joints, and measure --pose uses the main model's poses

While making the ram and the lamb (domestic_sheep, 2026-12-10), `joints`
had no `--model` option: it checks only `<id>.bbmodel`, so the forms'
clips and gaps in graze, sleep and alert could not be found the way the
main model's were. `measure --model ... --pose <name>` takes the pose from
`POSES`, the main model's, even where `build.py` fits the poses to each
form (here the hips and the lying height), so its "lowest point" and
"through each other" lines for a form describe a pose the form never
plays. I checked the forms with `measure --model ... --animation <name>`
(foot heights per frame) and two camera stills instead.

What would help: `joints --model <id>_<form>.bbmodel`, and `measure
--pose` on a form using a `poses_for(form)` hook (or `fit`) when
`build.py` has one.

Small, on `preview --camera`: a negative yaw needs `--camera=-50,25`
(argparse takes `-50,25` for an option), and `--size` wants `WxH`, not
one number; the error for both was "bad camera: not enough values to
unpack". A usage line with an example would have saved two tries.
