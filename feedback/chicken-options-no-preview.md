# chicken: the two options cannot be previewed by the agent

After three rounds on the rooster's tail I built two options into
`mobs/chicken/options/a.bbmodel` and `b.bbmodel` with a throwaway script
(patching `BODIES["male"]` and calling `build(form="male").save(...)`).
Before offering them I wanted to look at them once, but `preview --model`
refuses both `options/a.bbmodel` ("not a model file name") and a copy
named `chicken_opta.bbmodel` ("not a model of mobs/chicken/"), and
`measure --model` printed nothing for them. So the options went to the
contributor unchecked.

What would help: `preview` and `measure` accept a `.bbmodel` under the
mob's `options/` folder; and a documented way to build an option from
`build.py` (say `build <id> --form male --out options/a.bbmodel` with a
changed constant), since the workflow asks for two built models but no
tool makes one.
