# measure --pose with --model measures the main model's poses

Mob: cattle (forms male and young), 2026-12-10.

**What happened.** `measure cattle --model cattle_young.bbmodel --pose kneel`
put the `POSES` of `build.py` on the calf's boxes. Those are the module-level
poses, made for the cow's pivots and leg length. The calf's animations use its
own poses, made in `build(form=...)`. So the numbers (hind feet 1.35 texels
under the ground) described a pose the calf never takes. They did not change
when I changed the calf's poses, which is how I noticed. The real sleep had
the feet within 0.06 of the ground.

**What would help.** Either let `POSES` be a function of the form
(`POSES(form)` or a `FORM_POSES = {form: {...}}`) that `--pose` uses with
`--model`, or have `measure --pose --model <form>` print that it shows the
main model's poses. Meanwhile, `building.md` or `animating.md` could tell to
check a form's poses in its animation with `--frames` high enough to land on
them.
