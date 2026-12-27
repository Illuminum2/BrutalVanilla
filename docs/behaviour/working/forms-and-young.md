# Forms and young

Which form an animal is, how the young follow, are born and grow up.

## Forms

A mob knows which form of its card it is (`AnimatedMob.form()`: `main`,
`young` or another), saved with it; `/summon brutalvanilla-lab:cattle ~ ~ ~
{Form:"young"}` makes a calf. The young live by the same plan at their
own size, from the plan's two masses. With `care = "follow"` one walks
after its parent once that is 6 blocks
off, until it is within 3 (provisional), also where the grown live alone.
Hungry, it goes to food up to 16 blocks from its parent and eats its fill there
before it goes back, unless its parent is more than 20 blocks off by then
(`GroundRoutine.foraging`); the 16 are provisional. One that is already left behind when
it gets hungry goes to its parent first and looks for food from there.
The parent is the one named at its [birth](#birth), else the nearest grown one it sees
of the form the plan's `follows` names (a piglet takes a sow before a boar), else the
nearest grown one of any form (`GroundPlan.Young.adopt`).
With none in sight it keeps to its group. `AnimatedMob.withYoung()` is
the source of `with_young`, and `sex_is` is a matter of forms
(`behaviour_check.forms_of_sex`). `care = "carried"` runs for animals of the
crowns (see [the sloth](climbers.md#carried-young)); the other compilers still defer it. Also
deferred: following a parent in the crowns. A young swimmer has its size and
follows by the same rule, in the water only, at its wander's speed.

What only one sex does follows from the form: a behaviour's `sex_is` names the
forms that may start it, and the seasonal urge rises only in an animal whose form
has a use for it (`RutRoutineGameTest.hindsTakeNoPartInTheRut`). The lab gives an
animal the main form or the one it is summoned with; a game with sexes picks the
form by `AnimalSpecies.grownForm(female)`.

## Young hunters

A young hunter hunts by its plan's own diet with the limits of its weight (`HuntRoutine.forYoung`): both limits of each
`[[diet]]` shrink by its mass over the grown one's, and it takes nothing heavier than itself. So a wolf pup or a lion cub
leaves deer and zebra, joins no hunt of its group on them, and still catches a marmot, with or without parents. It holds on
the ground, in the water and for a stoop from the air.

It lives off its group's kills: hungry enough to hunt, it first goes to a carcass in sight, no farther than its hunt looks
for prey, that another of its species has killed and keeps (`Remains.shares`), and eats there with it. One it did not
reach it tries again after half a minute. This is for hunters on the ground; in the water only a plan with `comes`
[shares a kill](carrion-and-fishing.md), and young fliers share none. `YoungHunterGameTest` runs a wolf pup and a lion cub.

## Young that only swim

Young whose plan names a `stay_in` (the tadpole) swim until they are grown
(`WaterYoung`): they are driven as a fish is, with gills. They wander in those
zones as far as the grown do, rest when the grown do, flee by swimming, and go
back to the water when they are out of it. They follow nobody. Grown, one gets the
routine of its plan and keeps its needs. What they eat is not in the plan, so
they get hungry and never feed.

## How a form looks

An animal is drawn with the model, textures and blink pair of its form,
`<mob>_<form>.bbmodel`. `tools/lab_species.py` writes them for each form of the
plan (`FormModels.java`, `FormModel`) and only those clips that differ from the
main model's. A form without a model is drawn as the main one, a young one as the
form it `follows` (the red deer's calf as a hind). The play data, so gaits, hit
shapes and the times of a clip, is always the main model's: `BakedRig` skips the
keys of parts a form lacks, such as antlers. A young model is first drawn as
bulky as the main one, then the kit's scale by mass makes it small, so it is not
shrunk twice. A carried animal is still drawn in its main form.

## Young fliers

A young flier follows by the same rule through the air (`AirFollow`). A
threat, a hunt, a rest that is due and food in reach come first. A young
soaring bird goes at its soar's gait: left behind it takes off, and it stays
up behind its parent as long as that flies. Once its parent is down it lands
on a free place within 3 blocks of it, never on it, and stays there. While it
sees its parent it does not soar or fly to its ledge without need. A young bat
flies to its parent at its flying gait, also up from the ground, and goes on
flitting about it; hungry, it feeds on the way. A young flier keeps its parent as
far off as it sees or hears it, whichever is further (48 blocks for the bat,
which sees 16); further off than that it is lost to it. Far off, or
where the parent hardly moves, both fly to 2.5 blocks from it, no nearer, and
aim at where it will be in 1.5 seconds. One that has fallen behind over the
ground hurries, up to 1.35 times its cruise; below its parent it keeps to its
cruise, at which it climbs best. Within 4 of its own turning circles of a
parent on its way it flies along with it (`Wings.along`): in a place two of the
parent's wing spans behind, which drifts from side to side, at its speed and
round its curves. That place lies 0.75 wing spans lower, so that their wings do
not meet, and level where the parent goes down, so that the young one does not
come down before it. As long as it moves it does not give up. One that finds no place to land by its parent, or that
something in its way holds up (for 2 to 8 seconds), lives for 30 seconds as
with none in sight. These numbers are provisional. The young rest at their own
ledge or roost (`YoungFliersGameTest`).

## Birth

A game that lets young be born names each one's parent with
`young.setBornTo(parent)`, before or after it is in the world. Whom of a pair that is
`AnimalSpecies.keepsTo(mother, father)` says: the mother, but the father where only he has the
form the plan `follows` (the ostrich's cock), and nobody with `care = "none"`. The young one
then keeps to that one, also when another grown one is nearer, and is saved with it.
With that one dead or out of range (its sight; a flier also hears it) it follows another grown one,
as one never told does (`YoungGameTest`).

## Groups in the wild

`GroupMakeup` (`AnimalSpecies.group`) says who is in a group of the size the game asks
for. `GroupMakeup.draw` lists the members with each young one after its mother, so that
a game can name her at its [birth](#birth). The shares are estimates.

| The plan says | The group |
|---|---|
| `form = "alone"` | One grown animal of either sex; of two or more a mother, her young and other single ones |
| `form = "pair"` | A female and a male, with a young one from three on |
| `form = "family"` | One male, the others mothers and their young |
| `form = "herd"` or `"colony"` | Mothers and their young with one male to three mothers |
| `males = "apart"` | Mothers and their young without a male. One herd in three is of males only; one family in four is instead a male alone, half of them of the `old` form if the species has it |
| `young.months` | The share of mothers with a young one: `months` of the twelve, all of them from a year on; outside a family half of that |
| `young.care = "none"` | No young |

A plan gives no size of a litter, so each mother has one young.

## Growing up

The young grow up after the plan's `months` by the game's calendar, a year of
64 days, so 5 1/3 days a month and never more than the 64
(`AnimalSpecies.childhood`, in ticks). `AnimatedMob.growUp()` is the step: it
gives one its grown form (`AnimatedMob.grownForm`, the main one unless the game
tells the sexes apart) and its full size at once, keeps its drives and ends
its following. Without room for the grown body it returns false and is tried
again later. The class that owns the entity counts and saves the age: the
lab's does on live time only, not in a scene.
