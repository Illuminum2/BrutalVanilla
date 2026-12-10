# joints cannot check a form

**What happened.** After building the walrus's forms (`walrus_female`,
`walrus_young`), `joints walrus --model walrus_female.bbmodel` failed:
`joints` has no `--model`, although `measure` and `preview --camera` do.
`check` checks each form but not its joints in motion. The forms had
real faults that only showed this way. In `swim`, the calf's hind legs
opened a 1.65-texel gap from the rump and the cow's hind flipper went
1 texel into the leg. I found them with a throwaway script that calls
`review.load_look(folder, "walrus_young.bbmodel")` and
`joints.report(...)` for each animation.

**What would help.** `joints <id> --model <file>` like `measure`, or
`joints <id> --form <name>`. The variants step in the workflow could
then say to run it on every form, since the poses and gaits are
written for the main model's sizes.
