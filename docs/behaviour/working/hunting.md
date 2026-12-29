# Hunting on the ground

How a ground hunter chooses, stalks, chases and kills prey, alone or in a group, and what it does with the kill.

## Choosing prey

A lone ground hunter (#450) has `HuntRoutine` and `HuntDriver`. Hungry, it
takes prey its `[[diet]]` allows (mass, `where`, `never`, `prefers`, its
own species, and the speed its `how` needs, by the food web's rule). How
hungry it must be depends on the pair's appeal (`HuntRoutine.grade`, the
rule of `behaviour_check.take`: defences, group, heavier than the hunter,
`prefers`, a short escape from a chase). Grade `yes` starts at the hunt's
`hunger_above`, `low` a third of the way from there to 1 and `hungry only`
two thirds (0.6, 0.73, 0.87; the thirds are provisional). Of what it is
hungry enough for it takes preferred prey first, then the better grade,
then the nearest. This gates only the start: a hunt under way goes on, and
a mate joins one whatever the grade. Prey at a marked place is in that
place's zone if its plan lists the zone or goes to such a place (a zebra on
a burrow is simply on the ground, for a dig too): one in its burrow, on a ledge or on its roost is left by a
hunter whose `where` does not name the zone, and a chase that ends there is
given up. So is one that ends up a tree: prey on a trunk, or on leaves or logs
two high, is in the `tree` zone (`TreeClimb.up`). Only a hunter that climbs
[goes up after it](climbers.md#a-hunt-up-a-tree). No hunt starts on prey in
the air, but a chase runs on under prey that takes off, until it lands or no
path leads to it. The reason of a hungry hunter without prey names the nearest animal it leaves, never one of its own
species. What a young one may hunt is [less](forms-and-young.md#young-hunters). Beside its prey and still too far off to strike, as below one over the edge of a step, a hunter
goes on right up to it.

## Ambush, pursuit and kill

An ambush stalks, pounces from `strike_within` and runs after what it missed. It tells its prey in the tick it takes
off, or its stalk or crouch turns into a run at it (`AnimatedMob.rushedBy`). The prey takes that in for a quarter to
half a second (`Reaction`: 5 to 10 ticks by chance, its weight and whether its head is up) and only then starts; one
that runs already is not held up. The `pounce` clips leap on the spot, so the game carries the animal to its prey while
the body is in the air, 0.2 to 0.7 seconds after the crouch (the clip's loop). In the air it steers to where prey that
runs off will be when it lands, as fast as its leap goes: `strike_within` in those half seconds. A leap that lands
within reach of prey it may still take hurts it once, as the finish's hit does (the owner on #385), and the hunter holds
on for 5 seconds to prey of up to three times its weight, which then hardly gets away from under its bites (both
provisional). Prey that is knocked or carried off, farther than its reach and a block, is free of that at once. A blow
by the prey it holds does not make the hunter let go or run; one by anyone else does, and so does being badly hurt
(`beaten`). A strike without a crouch has no leap and no such hit. The rest of the clip is then hurried out, so the
finish or the chase follows at once.

A hunter that has not leapt yet in its hunt also leaps out of its run, with no crouch and as fast as it runs, when that
would land on the prey: from within `strike_within`, with the prey no more than a block above or below it (provisional)
and not on leaves. This is how a rush at prey
that has noticed it may still kill. A finish is carried on by the run as well until its `hit` mark, as a hunter that
stopped to strike would hit where its prey was. Both make for where the prey will be when they land (`Grab`).

A pursuit runs from the start. The finish lands at its `hit` mark as the game's own
melee hit, so the animal needs `ATTACK_DAMAGE`, and it strikes until the prey is dead. Out of a full stoop, from 12
blocks a second, a bird's hit on prey up to 1.5 times its weight, never a player, says so (`AnimatedMob.strikesDown`),
so that a game can let that one hit kill. The kill is a place, where the prey fell (`HuntDriver.kill`), and
`PredatorFeedDriver` eats it by `eat_kill`; what is seen there is [its carcass](#the-carcass). It gives up when the prey
is gone, out of reach, [closed in its armour](threat-answers.md#armour), past `chase_max` (blocks run, up and down a slope included, a climb not) or its time, and then leaves
that animal alone for 30 seconds; a hit ends the hunt too, but not a blow by the prey it holds. The 30 seconds are
provisional. Once its prey has spotted it and it has taken that in (`Reaction`), a stalk is over: from up to twice its
strike range (`HuntRoutine.RUSHES`, provisional) the hunter runs at the prey, and from farther a plan that `ends` by
`spotted` gives up. Prey that [fights back](#the-ground-on-its-way) it leaves alone from any distance. Within strike
range it strikes at any other, spotted or not. Prey has spotted a hunter while it looks at it in its alert or runs from
it, or still answers an alarm whose caller's ears are on the hunter (`AnimatedMob.hasSpotted`, ground animals and
swimmers; fliers and vanilla animals never spot).

A hunter on land that stalks waits for prey that got away into the water: it goes up to the edge, not into the water, and stays
there in its creeping pose for 20 to 60 s (`EdgeWait`, provisional). Prey that comes out again within 8 blocks of it is hunted anew.
Prey it gave up on dry land, though right at the water, it does not wait for: it leaves that alone for 30 s as anywhere.

## How much a bite takes

`Bite` (`:kit`) is the rule for a game whose hunts should not go by its health figures. A hunter's hit takes half of its
prey's full health, whatever its attack, and lames what survives it for 5 seconds: two bites kill. Prey of more than 5
times the hunter's mass loses less, down to a tenth from 10 times on (`Bite.share`): a stag (4.75 times a wolf) dies of
two bites, a bison cow or a moose of eight or nine, so that it has time to defend itself and falls to a pack only. The
hit of a full stoop takes all. A player takes the animal's ordinary hit, a wolf's 4, and is not lamed. `Strength` gives
health and attack by mass. AOA uses both, the lab only where a test asks (`LabAnimal.asInGame`), as the hunt statistics
do. All figures are provisional.

## The ground on its way

A hunter uses the ground through `HuntWay` (`:kit`); on the flat with nothing in the way all of this comes out as a run
straight at its prey.

**From which side.** A hunter goes at its prey straight from where it is; it does not go round to a better side. It
did for a while, to strike from below, from behind or from between the prey and its refuge. That lost hunts: of 480
played on slopes from the same starts it killed 281 with the choice and 314 without, as the way round gave the prey
longer to notice it. What the ground does for a hunter is to hide it on the way it goes (`HuntWay.hiddenFrom`) and to
bear its straight run and its leap, which never go over an edge it would fall from.

**Prey that fights back** is not met face to face: prey bold by 0.5 or more, of a third of the hunter's weight or more
and armed with more than its group (`Profile.fightsBack`). Within `strike_within` it does not crouch to leap while the
prey faces it, head up and within 60 degrees; it waits there for the prey to look away or lower its head, and breaks
its crouch off if the prey turns to it before the leap.

**Steep rock.** Prey of the zone `cliff` is hunted like any other: steep rock saves it where a hunter cannot follow, not
by a rule of the food web.

**A straight run.** Once a think it follows the ground (`Footway`) under all its width to where running prey will be,
else to the prey itself. Where that carries it, over steps of a block and slopes too, it runs straight and jumps each
step just before it; the game searches a path only where not. A rush always keeps to paths.

**The leap** goes up or down a slope and off a ledge onto the prey, in a bow, and never out over a drop of more than 3
blocks, at prey on its own level too. A strike on the run and a leap on the level carry it on only as far as it still comes to
rest unhurt (`Downhill.rests`), so on a rim it stops short of a narrow ledge or on it. `strike_within` is the true distance, down a slope too; only what falls away steeper than 45 degrees costs
nothing, so off a ledge it leaps at prey far below. No stalk pounces across a gap it would fall into.

**No health for depth.** The game lets a mob with a target take paths down a drop that hurts it, the deeper the more
health it has. Ours do not (`AnimatedMob.getMaxFallDistance`): with a prey, a path, a straight run and a flight lead
down no deeper than without one, 3 blocks for most. A hunter above its prey takes the way round, or finds no path and
gives that prey up (`LedgeHuntGameTest`).

All its weights are provisional.

## A badly hurt hunter

A ground hunter hit in its hunt or at its kill, or within 30 seconds after it, with a third of its health or less left has
lost (`HuntDriver.beaten`): it gives up the prey and the kill, runs in its plan's flight where the plan would have it
[defend itself](threat-answers.md), and for 3 minutes from the last hit neither hunts nor goes to a carcass, nor follows its
group to within 32 blocks of where it was last hit (all provisional). It
counts time and not health, as nothing gives an animal its health back and it would starve. After that it hunts as
before, and the next hit sends it off again. One with its young beside it, or driving a hunter off a young one, stands its
ground, as does a tame one for its owner. One with no way out fights what is within 4 blocks, and looks for a way again
after 3 seconds; one on its way does not turn. It digs no prey out either. A plan with no `flee` (bears, the small cats) has no flight
to run in: it only leaves prey and kills alone. A reload ends the rest. Water hunters and birds do not have this rule yet.

## How far a strike goes

Every strike, a hunter's finish, a defender's blow and a swimmer's or climber's, is made
from where the jaws, horns or paws meet the other's side, whichever way
the two stand (`AnimatedMob.reach`). Two lengths make it up, centre to
centre:

- **The hunter's own:** how far ahead of its middle its foremost part is
  at the strike clip's `hit` mark, the clip's `travel` included.
  `tools/body_heights.py` (`strike`) measures it on the model for the
  generator (`BodyShape.striking`), so no plan and no card names a number.
  A mob without a clip with a `hit` mark has half its length. A strike
  behind it (`behind` in the plan) is measured the other way, to its
  hindmost part (`kick`, `BodyShape.kicking`).
- **The other's body in that direction:** half its width from the side,
  half its length from the front or behind, between the two at an angle.
  A vanilla animal is as long as it is wide.

It goes 0.1 blocks into the side, never needs the two nearer than a
quarter of a block between their boxes, and meets what stands up to a
block higher or lower. All three are provisional. The `hit` mark still
lands on one that has moved up to a block on, and a climber in its tree,
which cannot come nearer, strikes at all that its hit would land on.

## Stalking and being seen

A game may have a hunting cat in the
`threats` tag. One that takes an animal is still no threat to it by the tag
(`GroundRoutine.isThreat`, `HitRecovery.isThreat` for a swimmer; a flier does
not go by this yet). While one stalks, every animal its diet takes counts it
as a threat it sees only from near (`HuntRoutine.stalkSeen`, the owner on
#385): a third of the distance it senses other threats at, and not at all
with its head down, eating or asleep. The third is provisional.

A stalk has three paces (`StalkPace` in `:anim`, `HuntDriver`). It walks, in the plan's `walk`, while its prey cannot
see it: something solid stands between them, the prey's head is down, or it looks more than 100 degrees away. In the
open it creeps, in its `approach` gait, and so it does over the last 8 blocks even unseen, as a head comes up any moment.
Within 12 blocks it holds still, and nobody sees it then, once it has taken in that its prey could see it: that takes it
as long as any animal takes to react (`Reaction`), and till then it can be spotted. It holds still for 8 s on end at
most, as long as a head stays up, and longer while its prey comes nearer: the 8 s begin anew with every half block. Every
other change of pace waits until the pace is a second old. Down a slope it goes no faster over the ground than on the
flat, so it gets on less across (`HuntWay.downTo`): its prey has as long to notice it. All these figures are
provisional. It strikes at once if the prey comes within 4 blocks, unless that
[fights back](#the-ground-on-its-way). Frozen, it stays in
the pose of its creeping clip and does not stand up (`AnimatedMob.holdGait`; any gait can be held so). An animal that rests its head in no work and minds
nothing looks about and lowers its head in turns (`HeadTurns`: up 4 to 8 s, down 8 to 20 s, estimates after
hauled-out seals), so the stalk gets on in steps; what makes it start or flee puts the head up at once. An animal
shut in its shell or ball looks at nothing.
A stalk does not count toward the hunt's time, so a slow creeper gets to its prey over a long or steep way too; but once a stalk has come no block nearer for 25 s, as at prey that walks on faster than the hunter creeps, the hunter runs at the
prey from where it is. Prey farther off than its chase goes it gives up and leaves alone for 30 s. The whole stalk ends after 3 minutes
(all provisional). Its prey and every other animal see a creeping hunter by the same rule: with the head up, within 100
degrees to each side of where the head points, a zebra or deer (alert at 24) from 8 blocks, a rabbit (32) from 10. A
swimmer ashore that lies for a minute and more in a clip that holds its head, such as the seal's basking, dozes in its
sleep's clip for the turns its head is down. One that lifts its head from its sleep to look round has its head up like
any other (`AnimatedMob.headUp`). Fliers and vanilla
animals never spot, so nothing holds still for them. The crouch before a pounce
is still the stalk, and unseen as it holds still, until its feet leave the ground.
Once a ground hunter leaps or runs, it is a threat like any other to every animal its diet takes, not
only to the one it runs at (`AnimatedMob.charges`). So is a hunter in the water
that swims at its prey, silent or not. A lurker is none: not while it lurks, nor
as it strikes, and it is seen by the stalk's rule only as it glides up.
A calm ground hunter, awake, with no hunt on and not eating, counts as a threat to what its diet takes by the stalk's
rule, from a third of the distance and not with its head down (`GroundRoutine.wary`, the owner on #385); fliers do not mind it yet. A possible later step is the full
distance: the owner wants to look at it again once hunts succeed more often, as prey would then keep clear of every
hunter in sight. A
`group_beyond` in its `starts` stays a gate, so a goblin alone does not
hunt.

## Who wins a chase

[Running tires](ground-and-water.md#running-tires) both. One that hunts by
pursuit keeps up with prey as fast as itself and wins if that prey is spent
before `chase_max`: a weak, young or wounded one, or one with little
strength by nature. Rested prey with a good start gets away. One that hunts
by ambush has only its first seconds, so its leap decides: a lion that lands on a zebra or a deer mostly has it.
Of 48 hunts each from different starts, a pack of three wolves took a deer in 19 on the flat and 29 in a wood, and three
hyenas a zebra in 10 and 29. In an earlier round, three wolves took an ibex in 24 on the flat, 13 below them on a mountain
and none above them. A kill on the flat comes once the prey is spent. In a wood the prey loses its lead where trunks and
low crowns hold it up. The aim is 30 to 45 in a hundred for a pack and up to 55 in a wood, 50 for ibex on the flat and 10
to 20 on a mountain; the hyenas on the flat lie below it and both packs in a wood above it.

## Giving way to a warning

A warning (`warn`, sent as `threat` within 12 blocks) drives the one it is aimed at off, by `give_way_or_answer`: the
lighter one walks away unless it is as bold with a defence besides its group (`HuntRoutine.Profile.givesWayTo`). It ends a
stalk, not a chase, a meal or the hunt of one with its pack in sight, and that prey is left alone for 30 seconds. Only an
awake animal with nothing else to do gives way. A soaring bird does so too: idle on the ground it walks off, and it ends a
hunt it has not yet dived in; soaring it takes no notice. A swimmer does so too, in the water and on land: one moving
about, stalking or lurking breaks off and swims or walks away, while one that chases, feeds, rests, calls, plays a
pastime, comes up for air, answers a threat or has its pod in sight stays. The bat does not give way yet.

## Group hunts

A `chase` with `together = true` (the `pack_hunter` archetype's: grey
wolf, spotted hyena, goblin; and the orca's) is hunted as a group (#450):
`GroupHunt` has a member join the prey that a mate in sight already hunts,
when it may take that prey itself, else choose as a lone hunter does, so a
lone member simply hunts alone. A member shows its prey as its target, which
the others read; the lowest id of several mates is followed, and a hunt
already under way is not changed. The one that lands the blow makes the kill;
the mates that were on that prey eat from the same carcass, and so do [the young](forms-and-young.md#young-hunters). Each runs to a
place of its own (`PackChase` in `:anim`): the one nearest to the prey drives it straight from behind, the others fan out to both
sides and ahead of it, by up to 8 blocks and less the nearer they are. When the prey turns, the one on the inside of the bend is
the nearest and goes in. At the prey they stand one and a half bodies' widths apart. Where the ground does not
carry one to its place, it takes one half as wide. No plan names a
role, a smallest group or prey that needs a group, so there are none.

## Strike at prey beside a feed

A `wait_and_strike` without a `source` (the heron's) is a hunt too: it takes
prey by `how = "strike"` within its `prey_within` at once, also from the
shallows or the bank, before it starts to fish or flies to the water, follows it no further than that, and
its `finish` is the meal. Prey that comes near during its fishing wait is
left alone until that wait is over.

## Compiler and lab

`tools/hunt_plan.py` compiles the hunt (`, true` ends a group's `Hunt`), names
what is deferred (group roles and the lion's pride, signals, `dig_out`) and writes
what each mob is as prey.

`tools/ground_plan.py` adds the hunt to a plan that compiles one. Beside a
feed or carrion (bear, boar, hyena) it must start at a higher hunger than
those, so it comes first once prey is in sight (#375). `GroundPlan`
takes it last, and `GroundRoutine` runs it after threat responses and
after a due rest that is stronger than its hunger; deep water ends it. The
lab writes `PreyProfiles` for its mobs, so vanilla animals are nobody's
prey there. The scene step `prey <mob>` puts one 8 blocks ahead, and a
hunter's `routine` scene picks the one the food web grades highest.
`HunterGameTest` feeds each of these species. `GroundHuntersGameTest` runs
whole hunts on live prey with provisional health and damage. A pastime's `after` may name
the hunt or `eat_kill`, as the cats' grooming does.

## Carry a kill and return to it

A hunter's kill (#450) has two more plan keys, `KillCarry` and `HuntDriver`.
A `carry` (cats, lynx, lion, tiger, sabre-toothed tiger) takes the kill, once
the finishing clip is over, to the nearest marked `to` place within the hunt's
reach (16 blocks at most), in the carry's gait, sets it down and eats there;
the kill is the hunter's own position while it carries. It does not carry
when it already stands at that place, when the plan has a `threat_within` and
none is near (the lion eats where it kills unless pressed; the check is made
once, at the kill), or when no place is in reach with a path: then it eats
where it killed. A `stop` on the way drops the kill where it stands and it
eats there. `eat_kill.returns = n` keeps the kill where it lies after each
finished meal, and after one that a ground hunter's rest time cut short: `active()` is false while away, `kill()` shows it with its
hunter away, and when the hunter is above the hunt's `hunger_above` again
(provisional: `eat_kill` names no level) within the hunt's reach it goes back
to it, up to n more meals. The kill and the meals eaten from it are saved with
the animal, a water hunter's too; a carried kill then lies where it was saved.
The otter's swim carry is [`WaterHuntDriver`'s](water-hunters.md#carry-a-kill-and-return-to-it). While a hunter carries, it has the carcass in its jaws. `KillCarryGameTest` runs all four cases with a bear.

## The carcass

Prey that a hunter kills lies there on its side until it is eaten up: the
entity `brutalvanilla-kit:carcass` (`Carcass`) takes the dead animal's place
in the tick it dies, so the game's red fall and puff do not show. It has
that animal's species, form, size and wool, and lies turned as it fell. It
is only what is seen: whose kill it is, who shares it, how many meals it is
good for and what is saved stay with the hunter's driver, which keeps its
carcass through `Remains`. A driver without one (an old save, prey that was
a player) has a kill all the same.

- **Eaten:** it gets evenly smaller over all meals of the kill, down to 0.4
  of its size, and shrinks away within a second after the last bite.
- **Eaten from its edge** (`KillStand`): a hunter on land stands so far off
  that its mouth, as its eating clip has it, is at the edge of the carcass on
  the side it is on, by the length and width of both. It eats from there as
  it comes, and steps back first from a kill it stands over. Where it gets no
  nearer in three tries it eats from where it is within `AT_FOOD`. A swimmer
  has a rule of its own (`WaterHuntDriver.atKill`), and an eater of carrion
  goes by the distance to the middle only (`AT_FOOD`).
- **Left:** it lies while the hunter that owns it lives within 64 blocks,
  or an animal within 8 blocks goes for it as carrion. Such a comer eats it
  up in 60 seconds. One that nobody keeps for 60 seconds shrinks away. All
  these numbers are provisional.
- **In the jaws** of a hunter that carries or rolls it (`Carcass.hold`), the
  hunter's renderer draws it across the `head` part, no longer than the
  hunter is tall. Set down, it lies before the mouth, or
  nearer where a bank or a wall leaves no room. A long hunter in water stops
  where its mouth is at the kill, not over it (`WaterHuntDriver.atKill`).
- **In water** it sinks for a second as the game's dead do and then hangs,
  so its hunter finds it no deeper than the prey died.
- **Drops:** vanilla prey drops what it always drops. What a player, a
  defender or a rival kills falls and puffs away as in vanilla.

To another animal the kill is a `FoodSignal.Seen` with the carcass's entity
id. An animal that answers `goesFor(id)` truthfully keeps the carcass lying;
it draws nothing itself.
