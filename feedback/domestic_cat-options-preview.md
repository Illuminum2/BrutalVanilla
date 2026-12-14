# Options cannot be previewed by the agent, and only two at a time

- Area: tooling, review page
- Mob: domestic_cat, stage texture
- Agent: Claude Code, Claude Opus 5.5
- Cost: rounds (eight rounds of ear options)

## What happened

The contributor asked for ear variations several times in a row. Each
round offered two `options/*.bbmodel` side by side and came back
"neither". `preview domestic_cat --model options/i.bbmodel` refuses
(`'options/i.bbmodel' is not a model file name`), so I could not look at
an option myself before offering it, and when the contributor asked for
"some other variations" I had four ready but could show only two; the
others waited for the next round.

## What would help

- `preview --model` (and `measure`, `ascii`) accepting a model in the
  mob's `options/` folder.
- `notes --options` taking three or four models when the contributor asks
  for variations, or a note in the review guide that a run of "neither"
  answers is the point to ask a plain question about what they have in
  mind (a picture helps: the vanilla cat screenshot settled what they
  meant much faster than the option rounds).
