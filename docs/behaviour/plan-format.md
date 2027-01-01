# Behaviour plan format

A behaviour plan, `mobs/<id>/behaviour.toml`, says what the game does with a
mob: what it is (profile), what it eats (diet), what it does (behaviours),
what it sounds like (sounds), what the player can do with it as its owner
(owner) and what it would like from other mobs (wishes). It is written against the [design](design.md) (draft 2) and the
vocabularies in `style/`. The checker reads all plans; which of their parts
the game runs is in [what runs today](working.md#what-runs-today).

To write a plan you need this page, the vocabularies and one example plan
(`mobs/red_deer/behaviour.toml` is the fullest). Read the mob's
`behaviour.md`, its card (`mob.toml`) and its play data (`<id>.play.json`)
first: the plan may name only clips the play data has.

## The vocabularies

Every name in a plan comes from one of these files. Each has a header that
says what its entries mean.

| File | Holds |
|---|---|
| `style/profile.toml` | kinds, defences (with their appeal), social forms, active times, sexes, public states, movement modes, catch methods (`how`), sense classes, calendar seasons, the speed rule, and the player's profile |
| `style/places.toml` | zones (where an animal can be) and places (named spots a behaviour goes to) |
| `style/sources.toml` | food that is not another mob: grass, fruit, carrion, water_catch, ... |
| `style/conditions.toml` | the tests in `starts`, `ends` and `until`, and what each takes |
| `style/templates.toml` | behaviour templates, their slots, numbers, names and default state and signal |
| `style/archetypes.toml` | the archetypes: ready sets of behaviours a plan starts from |
| `style/signals.toml` | signals, their default reactions by relation, and the reactions |
| `style/sounds.toml` | sound kinds, their default signal and loudness |
| `style/owner.toml` | how a mob is tamed, the owner's commands, what a ridden mob carries, what brings a yield back |

## Sections

A plan has these top-level keys and nothing else.

| Key | Type | Required | Meaning |
|---|---|---|---|
| `archetype` | archetype name | yes | the set of behaviours the plan starts from |
| `[profile]` | table | yes | what the animal is |
| `[[diet]]` | list of tables | yes | what it eats |
| `[seasons]` | table | no | the plan's own season names |
| `[movement]` | table | no | trial movement of a compiled ground plan |
| `[behaviours.<name>]` | tables | no | behaviours added to or changed from the archetype |
| `[sounds]` | table | no | the sounds it makes, by kind |
| `[reactions.<signal>]` | tables | no | reactions that differ from the signal's defaults |
| `[[interaction]]` | list of tables | no | named two-animal sequences (a fight, a greeting) |
| `[owner]` | table | no | what the player does with it as owner: taming, riding, breeding, commands |
| `[[wish]]` | list of tables | no | what it wants from other mobs, for their plans to take up |
| `[[answer]]` | list of tables | no | its answer to another plan's wish |

### `[profile]`

Mass, zones, moves, senses, social form, forms and young. [`[profile]`, `[[diet]]` and `[seasons]`](plan-format/profile-and-diet.md#profile).

### `[[diet]]`

Prey by kind and mass, or a source. [`[profile]`, `[[diet]]` and `[seasons]`](plan-format/profile-and-diet.md#diet).

### `[seasons]`

Season names of the plan. [`[profile]`, `[[diet]]` and `[seasons]`](plan-format/profile-and-diet.md#seasons).

### `[movement]`

A [ground movement trial](working/movement.md) can opt into measured ground feeds or a short branch leap.
The plan still needs a ground gait and its usual behaviours.

### `[behaviours.<name>]`

Template, slots, starts, ends, steps. [`[behaviours.<name>]`, conditions and archetypes](plan-format/behaviours.md#behavioursname).

### Conditions

How `starts`, `ends` and `until` combine. [`[behaviours.<name>]`, conditions and archetypes](plan-format/behaviours.md#conditions).

### The archetype and the merge

Which keys a plan overrides, adds or drops. [`[behaviours.<name>]`, conditions and archetypes](plan-format/behaviours.md#the-archetype-and-the-merge).

### `[sounds]`

Its sounds by kind. [Sounds, reactions, interactions, owner and wishes](plan-format/signals-owner-and-wishes.md#sounds).

### `[reactions.<signal>]`

Reactions that differ from the default. [Sounds, reactions, interactions, owner and wishes](plan-format/signals-owner-and-wishes.md#reactionssignal).

### `[[interaction]]`

Named sequences of two animals. [Sounds, reactions, interactions, owner and wishes](plan-format/signals-owner-and-wishes.md#interaction).

### `[owner]`

Taming, riding, breeding, commands, yields. [Sounds, reactions, interactions, owner and wishes](plan-format/signals-owner-and-wishes.md#owner).

### `[[wish]]` and `[[answer]]`

What it wants from other plans. [Sounds, reactions, interactions, owner and wishes](plan-format/signals-owner-and-wishes.md#wish-and-answer).

## Choosing numbers

Speeds, distances, drives. [Choosing numbers, and the checker](plan-format/numbers-and-checker.md#choosing-numbers).

## Out of scope

Plans do not say where or how many mobs spawn, nor what hides them
(cover) or what they smell (scent); those come later. Smell is not a
sense yet.

## The checker

`tools/behaviour_check.py` and its commands. [Choosing numbers, and the checker](plan-format/numbers-and-checker.md#the-checker).
