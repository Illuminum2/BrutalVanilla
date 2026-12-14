# Behaviour plan format

A behaviour plan, `mobs/<id>/behaviour.toml`, says what the game does with a
mob: what it is (profile), what it eats (diet), what it does (behaviours),
what it sounds like (sounds) and what it would like from other mobs
(wishes). It is written against the [design](design.md) (draft 2) and the
vocabularies in `style/`. Nothing in the game reads plans yet; the checker
does.

To write a plan you need this page, the vocabularies and one example plan
(`mobs/red_deer/behaviour.toml` is the fullest). Read the mob's
`behaviour.md`, its card (`mob.toml`) and its play data (`<id>.play.json`)
first: the plan may name only clips the play data has.

## The vocabularies

Every name in a plan comes from one of these files. Each has a header that
says what its entries mean.

| File | Holds |
|---|---|
| `style/profile.toml` | kinds, defences (with their appeal), social forms, active times, sexes, public states, movement modes, catch methods (`how`), sense classes, calendar seasons, and the player's profile |
| `style/places.toml` | zones (where an animal can be) and places (named spots a behaviour goes to) |
| `style/sources.toml` | food that is not another mob: grass, fruit, carrion, water_catch, ... |
| `style/conditions.toml` | the tests in `starts`, `ends` and `until`, and what each takes |
| `style/templates.toml` | behaviour templates, their slots, numbers, names and default state and signal |
| `style/archetypes.toml` | the archetypes: ready sets of behaviours a plan starts from |
| `style/signals.toml` | signals, their default reactions by relation, and the reactions |
| `style/sounds.toml` | sound kinds, their default signal and loudness |

## Sections

A plan has these top-level keys and nothing else.

| Key | Type | Required | Meaning |
|---|---|---|---|
| `archetype` | archetype name | yes | the set of behaviours the plan starts from |
| `[profile]` | table | yes | what the animal is |
| `[[diet]]` | list of tables | yes | what it eats |
| `[seasons]` | table | no | the plan's own season names |
| `[behaviours.<name>]` | tables | no | behaviours added to or changed from the archetype |
| `[sounds]` | table | no | the sounds it makes, by kind |
| `[reactions.<signal>]` | tables | no | reactions that differ from the signal's defaults |
| `[[interaction]]` | list of tables | no | named two-animal sequences (a fight, a greeting) |
| `[[wish]]` | list of tables | no | what it wants from other mobs, for their plans to take up |
| `[[answer]]` | list of tables | no | its answer to another plan's wish |

### `[profile]`

| Field | Type | Required | Meaning | Example |
|---|---|---|---|---|
| `mass` | kilograms | yes | the real animal's mass, of the main form | `190` |
| `sex` | `male`, `female`, `any` | yes | the main form's sex; `any` when the card does not tell sexes apart | `"male"` |
| `kinds` | list of kinds | yes | what predators and diets select on | `["mammal", "hoofed"]` |
| `zones` | list of zones | no | zones it uses beyond those its moves give (each mode gives one: ground, water, air, tree) | `["shallows"]` |
| `moves` | table of modes | yes | per mode (`ground`, `swim`, `fly`, `climb`), each gait of the play data and its speed in blocks a second | `ground = { walk = 1.1, run = 5.6 }` |
| `senses` | table | yes | `sight` (poor..raptor), `eyes` (front, side), `hearing` (poor..keen) | `{ sight = "good", eyes = "side", hearing = "good" }` |
| `social` | table | yes | `form` (alone, pair, family, herd, colony) and, for family, herd and colony, `size = [least, most]` | `{ form = "herd", size = [3, 12] }` |
| `active` | day, night, dusk, any | yes | when it is about | `"dusk"` |
| `bold` | 0 to 1 | yes | 0 runs from everything, 1 stands its ground | `0.2` |
| `defence` | list of defences | yes | what makes it costly to take; each lowers its appeal to hunters; may be `[]` | `["size", "antlers", "group"]` |
| `forms.<form>` | table | one per card form | what a form of the card (`[forms]` in `mob.toml`) differs in: `sex`, `mass`, `defence`, `bold`; `{}` when nothing | `[profile.forms.female]` |
| `young` | table | yes | the young: `mass`, `follows` (`main` or a card form), `months` until grown; optional `defence`, `bold` | `{ mass = 15, follows = "female", months = 12 }` |

The young are described here only. A card may list `young` under its
forms for its looks; it gets no entry under `forms` in the plan. Give
the young's mass at an age it is seen following (a few weeks or months),
not at birth.

### `[[diet]]`

Each entry is either a source or animals.

| Field | Type | Meaning | Example |
|---|---|---|---|
| `source` | source | food that is not a mob | `"grass"` |
| `where` | list of zones | for a source: only there; for animals: where it takes them (required) | `["shallows"]` |
| `takes` | `"animal"` | it takes other mobs | |
| `mass` | `[least, most]` kg | the prey it takes, by mass (required for animals) | `[1, 60]` |
| `how` | catch method | rush, pursuit, ambush, stoop, dig, strike (see `style/profile.toml`) | `"ambush"` |
| `never` | list of selectors | never takes these, though they fit: `{ mob }`, `{ kind }`, `{ defence }`, `{ archetype }` | `[{ kind = "carnivore" }]` |
| `prefers` | list of selectors | takes these first | `[{ kind = "hoofed" }]` |
| `own_species` | bool | takes its own young or kind; off unless set | |

The food web is not written: the checker derives it from the diets and
profiles (`web` below).

### `[seasons]`

`name = "<calendar season>"` or a list of them. A condition
`{ season = "rut" }` then means autumn. Calendar seasons (spring, summer,
autumn, winter) can be named directly too.

### `[behaviours.<name>]`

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
  `required` must be filled, by the plan or the archetype.
- **numbers**: a number or `[least, most]`, overriding the template's
  default (distances in blocks, times in seconds).
- **names**: a source, place, zone or interaction, as the template says.
  `needs` lists those that must be given.

Clip names come from the play data: `play` says whether a clip is a gait,
an action, a gesture or an ambient. Ambients (breathe, sway) and random
gestures (those with `every`) play by themselves; never name them. A
gesture with left and right clips is named by its base name (`ear_flick`).

### Conditions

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

### The archetype and the merge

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

### `[sounds]`

`<kind> = { how, clip, signal, loud }`, kinds from `style/sounds.toml`.

| Field | Required | Meaning |
|---|---|---|
| `how` | yes | what it sounds like, for whoever makes the sound |
| `clip` | no | the clip it plays with; its moment is the clip's mark `sound` (none exists yet, so the checker warns and it sounds at the clip's start) |
| `signal` | no | overrides the kind's default signal; `""` sends none |
| `loud` | no | quiet (8 blocks), normal (16), loud (32), far (64); overrides the kind's |

Sounds are named placeholders: no audio is made.

### `[reactions.<signal>]`

`<relation> = "<reaction>"` overrides a signal's default reaction for one
relation. Relations are `about_me`, `it_can_take_me`, `i_can_take_it`,
`eats_it` (food only), `group`, `kin`, `other`. For a signal, a receiver
takes the first relation (in that order) that the plan overrides; if none,
the first that has a default; else it ignores the signal.

### `[[interaction]]`

A named sequence between two animals, started by a behaviour with
`template = "interact"` and `interaction = "<name>"`.

| Field | Meaning |
|---|---|
| `name` | the name |
| `other` | who the other is: `same_species`, `mob`, `kind`, `sex`, `state`, `mass_within` (fraction), `same_group` |
| `state` | the public state of both meanwhile |
| `steps` | each `{ <role> = <slot>, until = <condition> }`; roles `self`, `other`, `both`, `lighter`, `heavier` |

Clips for `other` (and `both`, `lighter`, `heavier`) are checked against
this mob's play data only when `other.same_species = true`.

### `[[wish]]` and `[[answer]]`

A wish asks another mob's plan for something this plan cannot do alone:

```toml
[[wish]]
name = "bunch_and_run"
with = { archetype = "pack_hunter" }     # or { mob = "..." } or { kind = "..." }
what = "The herd bunches and runs together; the hunters single out the slowest"
```

A plan that takes it up, or declines, answers:

```toml
[[answer]]
wish = "red_deer.bunch_and_run"
taken = true
how = "The hunt starts on the slowest row of the herd"
```

A wish is also where something goes that needs a clip the mob lacks.

## Choosing numbers

- **Mass**: the real animal's, in kilograms, adult and of the main form.
  Mark it `# estimate` unless `behaviour.md` or the card gives it.
- **Speeds**: start from the gait's natural speed in the play data: its
  `stride` divided by its `length`, rounded to 0.1. The checker warns
  when a speed is more than 1.5 times off it (a faster speed makes the
  feet slide). Gaits without a stride (fly, swim, climb, glide, stalk,
  charge) need an estimate. A gait's natural speed may be far below the
  real animal's; keep it and write a wish rather than invent a speed.
- **Senses**: pick classes, not ranges. Eyes `side` for prey with eyes on
  the side of the head, `front` for hunters and owls.
- **Bold**: about 0.1 for animals that always run, 0.5 for those that hold
  ground when cornered, 0.8 and above for those that come at a threat.
- **Times and distances** in behaviours: leave the template's defaults
  unless the animal clearly differs; numbers are tuned in play.

## Out of scope

Plans do not say where or how many mobs spawn, nor what hides them
(cover) or what they smell (scent); those come later. Smell is not a
sense yet.

## The checker

```sh
python3 tools/behaviour_check.py check [<id> ...]   # all plans, or the named ones
python3 tools/behaviour_check.py web                # the derived food web
python3 tools/behaviour_check.py wishes             # the wish ledger
python3 tools/behaviour_check.py signals            # who reacts to which signal
```

`check` prints one line per problem (`error:` or `warning:`, the file and
the key) and a summary; it exits non-zero when there is an error. A plan
is done when it has no errors. Warnings are for a person to read: a clip
no behaviour plays, a speed far off the clip's, a sound clip without its
mark.

`check` checks that every key and name is in a vocabulary, required
profile fields and template slots are filled after the merge, every clip
exists with the right `play`, an action's gait is allowed by its `with`,
conditions take the right arguments, every card form is in the profile,
and a wish answered exists. It does not check whether the behaviours make
sense together (two behaviours that start on the same condition, a
behaviour that can never start), whether the numbers are realistic, or
whether `how` text matches the clip.
