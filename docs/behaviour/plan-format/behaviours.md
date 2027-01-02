# `[behaviours.<name>]`, conditions and archetypes

What the animal does, when it starts and ends, and what it takes over from its archetype.

## `[behaviours.<name>]`

A behaviour is a template with its slots filled, or `steps` for something
no template does. Keys every behaviour may have:

| Key | Type | Meaning |
|---|---|---|
| `template` | template name | the template; required unless `steps` is given |
| `steps` | list of slots | a custom sequence: each `{ action }`, `{ gesture }` or `{ gait }`, with `until` |
| `starts` | condition | when it may start (the drive that is highest among those whose `starts` holds runs) |
| `ends` | condition | when it stops early |
| `state` | state, or table by slot or phase | the public state others see; the template gives a default |
| `sends` | signal or `""` | the signal it sends when it starts; the template gives a default, `""` sends none |
| `wake` | `release`, `hurry` | for rest: how it gets up when disturbed |
| `wake_above` | 0 to 1 | for rest: the fear above which it wakes |

Then the template's own keys, listed in `style/templates.toml`:

- **slots**: `<slot> = { action = "<clip>" }`, `{ gesture = ... }` or
  `{ gait = ... }`, as the slot `takes`. An action may add the gait it is
  played on, `{ action = "graze", gait = "walk" }`, if the clip's `with`
  allows that gait. A slot may have `until` (a condition). Slots marked
  `required` must be filled, by the plan or the archetype. A slot with a
  `mark` (the `hit` of a `defend`'s strike) needs it on its clip.
- **numbers**: a number or `[least, most]`, overriding the template's
  default (distances in blocks, times in seconds).
- **names**: a source, place, zone or interaction, as the template says.
  `needs` lists those that must be given.
- **flags**: `true` or `false`, false unless given (a `chase` with
  `together = true` is hunted by its group as one; a `defend` with
  `behind = true` kicks out behind, one with `harmless = true` does no
  damage; a `rest` with an `at` and `or_ground = true` makes do with the
  ground when it gets to no such place).

A `defend` with `sweep = true` opts into the
[forward strike trial](../working/threats.md#forward-strike-trial).
It requires a forward strike with a `hit` mark and no clip travel. The
compiler measures the main adult form's horn or tusks beneath the head
one tick before the mark and at the mark. It measures the other adult
forms with these bones too. Forms with no measurement keep their usual
strike. The move gait also selects the visible gait during the approach.

Clip names come from the play data: `play` says whether a clip is a gait,
an action, a gesture or an ambient. Ambients (breathe, sway) and random
gestures (those with `every`) play by themselves; never name them. A
gesture with left and right clips is named by its base name (`ear_flick`).

## Conditions

A condition is a table of tests from `style/conditions.toml`; several keys
in one table must all hold. `any`, `all` (lists) and `not` (one
condition) combine them.

```toml
starts = { all = [{ season = "rut" }, { sex_is = "male" }, { urge_above = 0.5 }] }
ends = { any = [{ threat_gone = 10 }, { threat_within = 12 }] }
```

Each test `takes` one kind of argument: a fraction (0 to 1), blocks,
seconds, a `[least, most]` range of seconds, minutes, `true`, or a name
(signal, zone, place, state, season, behaviour, form, sex, alarm kind,
time of day, phase).

## The archetype and the merge

The plan starts from its archetype's behaviours. Then, name by name:

- a behaviour the plan does not name is kept as the archetype has it;
- a plan behaviour with the same name and the same template (or no
  `template` key) is merged key by key: each key the plan gives replaces
  the archetype's whole;
- a plan behaviour with the same name but a different template replaces
  the archetype's entirely;
- `<name> = false` drops it (write `behaviours.<name> = false` above the
  first table, or `<name> = false` under a `[behaviours]` table);
- a new name adds a behaviour.

The archetype's `fill` lists the slots and names each plan must fill,
because the archetype cannot know the mob's clips. An archetype behaviour
that names a gait the mob lacks (a heron has no `run`) must be overridden
or dropped.
