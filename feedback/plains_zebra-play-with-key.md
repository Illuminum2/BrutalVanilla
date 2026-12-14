# `with` looks like a `[play]` key but is not one

- Area: concept
- Mob: plains_zebra, stage concept
- Agent: Buffy (DeepSeek V4.1 Flash Fast)
- Cost: minor

## What happened

`docs/mobs/layout.md` describes `with` in the prose after the `[play]`
table ("Only on an action that plays over a gait (its `with` is not
empty)"), and the play-data example carries `"with": ["walk"]` on `graze`
beside the keys that do come from `[play]`. I wrote
`graze = { loop = [1.5, 3.5], with = ["walk"], claims = ["head"] }` in the
card for a graze that lets `walk` carry the legs. `check` refused it:
"`[play]` 'graze' has an unknown key 'with'. Use loop, claims, base,
marks, every, travel, hurry".

## What would help

One sentence in the `[play]` table's note, or a row of its own: `with` is
not written in the card, the builder derives it from the parts the clip
keys, and the play-data file shows the result.
