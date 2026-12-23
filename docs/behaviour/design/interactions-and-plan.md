# Named interactions and the plan

Sequences of two animals, and what a plan file holds.

## 9. Named interactions

For two or more mobs acting together. An interaction has roles, a
condition for each role, and steps in the step form of section 7. It is
started by a behaviour of one mob (`template = "interact"`), so the
selector chooses it like any other; the other mob joins if its own
selector agrees, and while it runs it holds both.

```toml
[behaviours.fight_rival]
template = "interact"
interaction = "clash"
starts = { all = [{ season = "rut" }, { urge_above = 0.7 }] }

[[interaction]]
name = "clash"
other = { same_species = true, sex = "male", mass_within = 0.3 }
steps = [
  { both = { gait = "walk" }, until = { within = 2 } },
  { both = { action = "clash" }, until = { time = [4, 10] } },
  { lighter = { gait = "run" }, until = { distance = 16 } },
]
```

## 10. The behaviour plan

`mobs/<id>/behaviour.toml`. Sections: `[profile]`, `[[diet]]`,
`archetype`, `[seasons]`, `[behaviours.<name>]`, `[sounds]`,
`[reactions]` (to signals, where they differ from the default),
`[[interaction]]`, `[[wish]]`, and later `[[scenario]]`.

**Wishes** are how mobs made at different times fit together. A plan may
describe what it wants with a mob that has no plan yet, by name, kind or
archetype:

```toml
[[wish]]
with = { archetype = "pursuit_pack_hunter" }
what = "The herd bunches and runs together; the hunters single out the slowest"
```

`check` collects every wish into one ledger. Whoever plans a mob later
gets every wish that fits it, and answers each: taken up, or not and why.

`check` also reports: an action a behaviour names that the card lacks;
an action or gesture of the card no behaviour plays (gaits count as played
when `moves` lists them, ambients are exempt); a name not in a
vocabulary; a gap in the profile.
