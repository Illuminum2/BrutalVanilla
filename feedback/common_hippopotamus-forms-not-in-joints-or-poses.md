# joints and measure --pose cannot check a form

**What happened.** The calf (`young`) has its own body and so its own poses (the lying poses'
leg heights differ from the adult's). `joints <id>` has no `--model`, so its sweep and
`--animation` checks run on the main model only; `measure --model <form> --pose <name>` takes the
pose from the module's `POSES`, which `build.py` can only fill for one body. The first
measurements of the calf's poses were the adult's poses on the calf's body (front feet 3.25
texels below the ground) and looked like a fault that was not there.

**Workaround.** `build.py` adds the calf's poses to `POSES` as `young_<name>`
(`POSES = poses(ADULT) | {f"young_{n}": p for n, p in poses(CALF).items()}`) and measures them
with `--model common_hippopotamus_young.bbmodel --pose young_kneel`.

**What would help.**
- `joints <id> --model <form>.bbmodel`, as `measure` and `preview` have.
- `measure --pose` on a form calling a `poses(form)` (or `POSES[form]`) when `build.py` offers one,
  and saying which body the pose was made for.
