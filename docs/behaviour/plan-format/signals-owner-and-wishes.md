# Sounds, reactions, interactions, owner and wishes

How a plan deals with other animals and with the player.

## `[sounds]`

`<kind> = { how, clip, signal, loud }`, kinds from `style/sounds.toml`.

| Field | Required | Meaning |
|---|---|---|
| `how` | yes | what it sounds like, for whoever makes the sound |
| `clip` | no | the clip it plays with; its moment is the clip's mark `sound` (none exists yet, so the checker warns and it sounds at the clip's start) |
| `signal` | no | overrides the kind's default signal; `""` sends none |
| `loud` | no | quiet (8 blocks), normal (16), loud (32), far (64); overrides the kind's |

Sounds are named placeholders: no audio is made.

## `[reactions.<signal>]`

`<relation> = "<reaction>"` overrides a signal's default reaction for one
relation. Relations are `about_me`, `it_can_take_me`, `i_can_take_it`,
`eats_it` (food only), `group`, `kin`, `other`. For a signal, a receiver
takes the first relation (in that order) that the plan overrides; if none,
the first that has a default; else it ignores the signal.

## `[[interaction]]`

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

## `[owner]`

What the player can do with the mob as its owner or keeper. Every key is
optional; a mob without `[owner]` is wild. Items are the game's item ids
(`minecraft:wheat`); the checker checks only their form. Slots are
`{ action = "<clip>" }`, checked against the play data like a
behaviour's.

| Key | Type | Meaning | Example |
|---|---|---|---|
| `tame` | table | how it is tamed: `by` (`feed`, `trust`, `ride`, `never`), `items` (for feed and trust), `chance` per item (0 to 1) | `{ by = "feed", items = ["minecraft:bone"], chance = 0.33 }` |
| `refuse` | slot | what it does to a player it does not accept as rider or owner; only with `by = "ride"` or `"never"` | `{ action = "rear" }` |
| `tempt` | items | it follows a player holding these | `["minecraft:wheat"]` |
| `breed` | table | `items` that make two of them breed; `tamed = true` when only tamed ones do | `{ items = ["minecraft:wheat"] }` |
| `lead` | bool | it can be led on a lead | `true` |
| `dye` | bool | its coat can be dyed | `true` |
| `ride` | table | `seats` (1 by default), `saddle` (needs one), `jump` and `sprint` slots played under a rider | `{ saddle = true, jump = { action = "leap" } }` |
| `carry` | list | what it carries besides riders (`chest`); only with `ride` | `["chest"]` |
| `commands` | table | per command of `style/owner.toml`, the slot it holds | `{ sit = { action = "sit" } }` |
| `shoulder` | slot | it sits on its owner's shoulder | `{ action = "perch" }` |
| `greet` | slot | what it does to its owner when near | `{ action = "rub" }` |
| `defends_owner` | bool | it attacks what hurts its owner | `true` |
| `[[owner.yield]]` | list | what the player takes from it: `item`, `by` (the tool), optional `regrows` (`graze`) | `item = "minecraft:milk_bucket"`, `by = "minecraft:bucket"` |

`commands`, `shoulder`, `greet`, `defends_owner` and `breed.tamed` need a
mob that can be tamed: `tame` given and not `never`. A mob tamed by feeding
(`tame.by = "feed"`) follows its owner unless told to sit; one tamed by
`trust` or `ride` does not. A mob ridden without taming (the dromedary) has
`ride` and no `tame`. Of `[owner]` the game runs only `tempt`, for animals on
the ground and in the water, and the owner of a `tame` (following,
`commands.sit`, `shoulder`, `greet` and `defends_owner`), `ride`, the taming by
it and `carry`, for ground animals, and `dye`. Taming by `feed` or `trust` is
the game mod's.

## `[[wish]]` and `[[answer]]`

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
