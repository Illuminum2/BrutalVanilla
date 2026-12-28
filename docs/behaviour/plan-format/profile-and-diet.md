# `[profile]`, `[[diet]]` and `[seasons]`

What the animal is, what it eats, and the plan's own seasons.

## `[profile]`

| Field | Type | Required | Meaning | Example |
|---|---|---|---|---|
| `mass` | kilograms | yes | the real animal's mass, of the main form | `190` |
| `sex` | `male`, `female`, `any` | yes | the main form's sex; `any` when the card does not tell sexes apart | `"male"` |
| `kinds` | list of kinds | yes | what predators and diets select on | `["mammal", "hoofed"]` |
| `zones` | list of zones | no | zones it uses beyond those its moves give (each mode gives one: ground, water, air, tree) | `["shallows"]` |
| `moves` | table of modes | yes | per mode (`ground`, `swim`, `fly`, `climb`), each gait of the play data and its speed in blocks a second; the fastest gait of a mode is its `top` scaled ([speeds](numbers-and-checker.md#choosing-numbers)) | `ground = { walk = 1.1, trot = 2.7, run = 8.2 }` |
| `top` | table of modes | yes | per mode of `moves`, the real animal's top speed in m/s, with a comment giving the source (`behaviour.md`, the card) or `# estimate` | `[profile.top]` `ground = 14   # estimate` |
| `cruise` | table | no | `swim`: the real swimmer's speed in m/s when nothing hurries it, below its `top`, with its source or `# estimate`; it wanders and goes to its food and rest at it, and keeps its `moves.swim` for flight, charge and hunt |
| `dive` | seconds | no | how long the real animal's ordinary feeding dive lasts, with its source or `# estimate`; the game's follows by the [dive rule](numbers-and-checker.md#choosing-numbers); only with a `surface` that starts on `air_below`; without it an animal has the game's 15 s of air | `dive = 35` |
| `wings` | table | with `moves.fly` | what its flight is worked out from ([flight](../working/flight.md)): `span` in m and `area` in m2 (both wings and the body between) of the real animal, `burst`, the seconds it can fly at full power, and `stamina`, how many times the power of level flight it can hold, each with its source or `# estimate`; and `style`, `flapper` (beats steadily), `soarer` (a few beats, then a glide) or `burster` (whirs up, then glides) | `[profile.wings]` `span = 2.04` `area = 0.6` `burst = 30` `stamina = 2.7` `style = "soarer"` |
| `escape` | list of modes | no | modes of `moves` it uses only for a short escape, such as a chicken's flapping hop: in the food web they neither put it out of a chasing hunter's reach, nor count as a refuge, nor take it after prey; a `rush` or `pursuit` takes it one appeal grade lower, an `ambush` as usual | `["fly"]` |
| `endurance` | table | no | for an animal that `run`s on the ground, how long it holds that where [the usual figures](../working/ground-and-water.md#running-tires) do not fit: `burst`, seconds at its top speed, and `stamina`, the share of it that it holds after; and `drop`, whole blocks it drops unhurt and without losing pace as it [runs down a slope](../working/ground-and-water.md); each with its source or `# estimate` | `[profile.endurance]` `burst = 25` `stamina = 0.8` |
| `senses` | table | yes | `sight` (poor..raptor), `eyes` (front, side), `hearing` (poor..keen) | `{ sight = "good", eyes = "side", hearing = "good" }` |
| `social` | table | yes | `form` (alone, pair, family, herd, colony) and, for family, herd and colony, `size = [least, most]`; a species of these whose grown males live apart from the mothers says `males = "apart"` | `{ form = "herd", size = [3, 12] }` |
| `active` | day, night, dusk, any | yes | when it is about | `"dusk"` |
| `bold` | 0 to 1 | yes | 0 runs from everything, 1 stands its ground | `0.2` |
| `defence` | list of defences | yes | what makes it costly to take; each lowers its appeal to hunters, and `armour` also [weakens blows](../working/threat-answers.md#armour); may be `[]` | `["size", "antlers", "group"]` |
| `forms.<form>` | table | one per card form | what a form of the card (`[forms]` in `mob.toml`) differs in: `sex`, `mass`, `defence`, `bold`; `{}` when nothing | `[profile.forms.female]` |
| `young` | table | yes | the young: `mass`, `months` until grown, `care` (`follow`, the default, `carried` or `none`), `follows` (`main` or a card form, the parent that cares for it; not with `care = "none"`); optional `defence`, `bold`, `stay_in` (the water they live in until grown) | `{ mass = 15, follows = "female", months = 12 }` |

`social`, the young's `months` and an `old` form also decide who is in a
[natural group](../working/forms-and-young.md#groups-in-the-wild).

What the young's `defence` and `bold` say of a threat: with `defence = []`, or `bold` of 0.1 and less,
one never warns or defends; with `defence = ["group"]` it does so only with a grown one of its kind in
sight; with any other it does as the grown. A plan that says nothing means `defence = []` and `bold = 0.1`,
here and in the food web, so state the defence of young that do fight back (a skunk kit sprays). See [what the game reads](../working/threat-answers.md#boldness-and-defence).

The young are described here only. A card may list `young` under its
forms for its looks; it gets no entry under `forms` in the plan. Give
the young's mass at an age it is seen following (a few weeks or months),
not at birth.

`care` says how a parent of its own species looks after the young at
that age: `follow` walks or swims after the `follows` form (a bison calf),
`carried` rides on it (a sloth's young on its mother's belly) and `none`
lives on its own (fish fry, tadpoles, a weaned seal pup). Young with
`care = "none"` have no `follows`, and their plan may not use the
condition `with_young`. A player who tames, rides or breeds a mob is its
owner, not its parent, and is never named here but in
[`[owner]`](signals-owner-and-wishes.md#owner).

`stay_in = ["shallows", "water"]` says the young of a land animal only swim
until they are grown (tadpoles): one or both of these zones, only with
`care = "none"`, a `swim` in `profile.moves` and a `cross_water` whose gait
they swim in. See [what the game does](../working/forms-and-young.md#young-that-only-swim).

## `[[diet]]`

Each entry is either a source or animals.

| Field | Type | Meaning | Example |
|---|---|---|---|
| `source` | source | food that is not a mob | `"grass"` |
| `where` | list of zones | for a source: only there; for animals: where it takes them (required); `ground`, `shallows` and `cliff` (prey on ledges) only for a hunter with a ground mode | `["shallows"]` |
| `takes` | `"animal"` | it takes other mobs | |
| `mass` | `[least, most]` kg | the prey it takes, by mass (required for animals) | `[1, 60]` |
| `how` | catch method | rush, pursuit, ambush, stoop, dig, strike (see `style/profile.toml`) | `"ambush"` |
| `never` | list of selectors | never takes these, though they fit: `{ mob }` (a mob, or `"player"`), `{ kind }`, `{ defence }`, `{ archetype }` | `[{ kind = "carnivore" }]` |
| `prefers` | list of selectors | takes these first | `[{ kind = "hoofed" }]` |
| `own_species` | bool | takes its own young or kind; off unless set | |

The food web is not written: the checker derives it from the diets and
profiles (the `web` command of [the checker](numbers-and-checker.md#the-checker)).

## `[seasons]`

`name = "<calendar season>"` or a list of them. A condition
`{ season = "rut" }` then means autumn. Calendar seasons (spring, summer,
autumn, winter) can be named directly too.
