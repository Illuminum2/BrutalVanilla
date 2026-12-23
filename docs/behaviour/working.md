# Working on a behaviour issue

Start from the issue's observable result. A behaviour plan belongs in
`mobs/<id>/behaviour.toml`. A plan issue does not need an art claim or
approval files. Work on a branch from current main. Leave unrelated mob
files alone and follow the repository's review rules.

1. Read the mob's relevant plan rows and the matching entry in
   `style/archetypes.toml`. The plan overrides individual keys. Use the
   [format](plan-format.md) for the field you need. Check the existing
   clips in `mobs/<id>/<id>.play.json` before naming an action.
2. Run `python3 tools/behaviour_check.py check <id>` before and after the
   change. For a solitary ground routine, `python3 tools/ground_plan.py <id>`
   shows what compiles and what is deferred. If the checker passes but
   the compiler rejects a field, report the missing runtime support.
   Keep the intended behaviour in the plan.
3. With Java 25 and Python 3.11+ on PATH, run the behaviour scenes on the
   mob from the repo root, without opening the game:

   ```sh
   python3 tools/lab.py run --kind behaviour --mob <id> --verbose
   ```

   It prints what the animal chose, when and why, and whether each
   scene's expectations held. Write a [scene](#reproduce-a-decision) for
   your change and run it with `python3 tools/lab.py run <file>`. Once it
   is right, keep it as a GameTest in `ReviewGameTest`.
4. While editing, run only the [GameTests you touch](#run-chosen-gametests).
   Before review run `(cd game && ./gradlew :lab:test :lab:runGameTest)`,
   or let CI do it, which splits them over three machines. The build
   generates the plan from TOML. Never edit generated classes. Report
   the changed decision, the scenario, checks and what remains untested.
5. Ask a person only what they alone can judge: whether it looks natural,
   reads clearly and feels right to play with. Never ask them to confirm
   what a test or the decision log already shows, such as whether a hit
   lands, a box has the right size or a response starts at its distance.
   Show them [the scenes](../../game/README.md#review) of that kind only:
   `python3 tools/lab.py scenes --kind behaviour --mob <id>`.

### Run chosen GameTests

A class with a `@GameTest` runs by itself; no list needs an entry. A test's
id is its class and method in snake case, and `*` and `?` are wildcards:

```sh
(cd game && ./gradlew :lab:runGameTest -PgtFilter='*otter*')
gh workflow run check --ref <branch> -f filter='*otter*' -f repeat=10
```

The second runs them on CI, ten times over, and nothing else. Its summary
says how many runs passed and what failed in the others. Use it for anything
that depends on chance, and to compare two branches. Never commit a filter,
and never start the full check to see one test. A filter that matches no
test fails.

## What runs today

The lab automatically registers plans that compile with the solitary ground
templates. Summon one with `/summon brutalvanilla-lab:cattle` on grass.
Additional animals start automatically and answer threats where their plan
compiles them (the musk ox and the donkey). The review, its scenes and `/lab` work on
every one of them. A plan the ground templates refuse is tried as a
swimmer (`tools/swim_plan.py`), a soaring bird (`tools/flight_plan.py`),
a flier (`tools/flit_plan.py`) and an animal of the crowns
(`tools/climb_plan.py`), and registered with that driver; see below. On the ground the server chooses between
its feeds, wander, rest and any number of pastimes. It reads the ground
speeds, walking radius, hunger and tiredness thresholds, the times of day
each feed, wander and rest may start, hold ranges in seconds and pastime
interval in minutes.
A step while grazing must be allowed by the clip. Timings for entering and
leaving poses come from play data. Drive rates are provisional.

A plan's `[owner] tempt` draws a ground animal after a player within 10
blocks, in sight, who holds one of its items in either hand (`Tempt`). It
walks up at its wander's speed, stops about 2.5 blocks short and looks at
them, out of a feed or a pastime but not out of its sleep; threats, alarms
and water come first. A player holding its food is no threat to it, however
far off, unless they hit it in the last 5 seconds. A swimmer follows in
the water, up the bank and on land, but ends a meal or a rest first.

A ground animal whose `[owner] tame` is not `never` can have an owner
(`Owned`). One tamed by riding gets it from its rider (below); for the others the game
mod does the feeding and then calls, on the server,

```java
void AnimatedMob.setOwner(@Nullable Player owner)   // null sets it free; a new owner gets it standing
@Nullable UUID AnimatedMob.ownerId()
void AnimatedMob.setSitting(boolean sit)            // ignored without an owner
boolean AnimatedMob.isSitting()

cat.setOwner(player);
cat.setSitting(true);
```

Both are saved with the animal. The owner is no threat to it, except while
the game remembers a hit from them. More than 10 blocks from its owner it
sets out after them, as fast as 4.5 blocks a second or its flight's speed if
that is lower (at its wander's
speed with no flight in its plan, as the parrot), until 2 blocks short (`follow_owner`); only one tamed by `feed`
follows: a ridden mount has no command to stay, and `trust` is no following. That breaks off a walk or a pastime, not a sleep, a meal, a
hunt or a fishing under way, and it starts no new one until it has arrived.
Told to sit, with `commands.sit` in its plan, it holds that clip and starts
nothing else, so it may go hungry; a sleep under way ends first. Threats,
a hit and water get it up, after which it sits down again. Where it stops
following or stands up is its home from then on. It does not teleport: one
with no way on to its owner gives up for 10 seconds, lives as usual and then
tries again. An alarm another sends about its owner is ignored, but it still
joins its group's flight, and one that defends its own may still turn on an
owner who hits another of its group.

With `shoulder` in its plan (the parrot's perch) it gets onto its owner's
shoulder once they have stood still within 3 blocks of it for a second while
it is idle and not told to sit (`perch`; an order to sit keeps it off also
without a `commands.sit` clip, which the parrot's plan has none of). It rides there as the player's
passenger (`ShoulderRideMixin`; the game refuses that otherwise), holds the
clip and starts nothing else, one parrot at a time. As vanilla's it gets off
when its owner falls more than half a block (a jump), is hurt, is in water,
flies or sleeps, and also when it is hurt itself or told to sit, then waits
10 seconds. An owner who dies, leaves the game or changes dimension leaves it
where they were. In a nether portal that is inside the portal, so it goes
through after them. While there the crosshair, melee pick and
projectiles pass it, its owner's blows do not hurt it, and its owner does not
see it in first person. A parrot takes no fall damage.

With `greet` in its plan (the cat's rub) it greets its owner once each time
they are together again, idle and within 3 blocks. With `defends_owner` (the
wolf) it turns on what hurt its owner within 16 blocks as on what hurt one of
its pack, also where it would run for its own sake, but not while told to sit.

A plan's `[owner] ride` makes a grown ground animal a mount (`Ride`). A
player puts a saddle on by using it (if `saddle = true`), then mounts with an
empty hand; `seats` limits who else gets on. It drops the saddle when it dies
and, once saddled, does not despawn. While a player rides it, its routine
starts nothing, only its drives count. It moves by the rider's input at its
walk's speed, at its run's while sprinting, and floats in water. The jump key
plays the plan's `jump` or `sprint` clip, which carries it about 6 blocks.
One with `tame = { by = "ride" }` (horse, donkey) is wild until it has an
owner: it takes no saddle, lets a player up bareback, stands there unsteered
and throws them after 2 to 3 seconds on average, with its `refuse` clip. Each throw adds 5 to
its patience of 100, the chance in percent that the next ride makes that
player its owner; it is saved with it. As with the game's horses any player may ride a tame one.
There is no saddle model yet. Seat heights and the jump's reach are provisional.

With `carry = ["chest"]` (the donkey) a grown one with an owner takes a chest
from any player's hand. Its owner alone opens it by sneaking and using the
animal, within reach: the game's two-row chest menu, 18 slots (provisional).
The chest is its body equipment; it and its contents are saved with it and drop
when it dies, and one with a chest does not despawn. It can still be saddled
and ridden. There is no chest model yet, so the chest cannot be seen.

With `[owner] dye = true` (the domestic sheep) a player dyes it with a dye, one
per use, and the parts of its model named `wool_*`, with all in them, take the
game's sheep tint of that colour. It is saved with the animal; with none it is
as painted. Lambs' colours, shearing and coloured wool drops are the game
mod's, which reads and sets the colour:

```java
@Nullable DyeColor AnimatedMob.dyeColor()           // null: not dyed
void AnimatedMob.setDyeColor(@Nullable DyeColor c)  // null takes the dye off

lamb.setDyeColor(ewe.dyeColor());
```

A feed eats its plan's `source` (`GroundFood`), and a rest with `at`
starts only at that place (`GroundRestPlace`). Both judge what
`GroundSite` reports at the animal's feet. The kit knows the grass block
only. The lab adds marks: a green carpet stands for browse, a red one
for fruit, a yellow one for roots, a black one for insects, an orange
one for seeds, a gray one for a ledge, a blue one for cover, a brown one
for a burrow, a white one for a den and a purple one, on logs one block
above the grass, for a roost, and a light gray one for the foot of a tree. They are stand-ins and settle
nothing about the game's blocks. A marked place also gives its zone, so
an ibex on a ledge is in the cliff zone and finds no grass there. A
burrow or den is only its entrance: the animal sleeps visibly on the
mark, which reports the burrow zone (#375). When the food or place it
needs is not under it, the animal walks to the nearest, within its
`wander.range` of its spawn point and at most 16 blocks away: "hungry,
going to its fruit". Food where another animal already stands comes last,
as two at one spot push each other off it. No path leads over powder snow,
which an animal would sink into, unless it can walk on it.
With both due, a rest in its sleep time comes first,
otherwise the stronger drive (#385). With none in reach, or no whole path
to the nearest, it wanders on and its `reason` says what it lacks.
A plan's `wander.home` names a home place. Its home is the nearest such
place it has found, searched within `wander.range` of where it started
and at most 16 blocks away, and kept while the place lasts; with none, its
home is where it started (the spawn point, or after a reload where it
then stands). Beyond `wander.range` of its home, or hungry beyond its
`feed.range`, it walks back; once six walks (provisional) bring it no
nearer, it settles where it is. Its
searches for food and a rest place are bounded by that range round it.
With no way to the nearest of them it looks for one to the others, up to
the hundred nearest, and then to the food of the next feed it would take.
After no way was found, the same nearest block is not searched for again for 5 s.
A `feed.range` keeps the feed, and the walk to its food, within that many
blocks of home; a feed without one has no limit of its own. A `feed.home`
other than the wander's is deferred by its key. Going inside a burrow or
den still waits. A plan without a home place only picks wander targets
within `wander.range` of where it started. Driven off beyond it, it
strolls back or settles by the same rule of six walks; a walk refused for
its drop (`strollHeight`, below) is none of them.
A ledge lost before the sleep starts gets the animal up.
Lost later it sleeps on, as no plan says otherwise. An animal that falls
or is pushed more than a step below where it lay down gets up as its
plan's `wake` says, so `hurry` cuts the sleep clip short (#385). A
bird starts on its roost and sleeps there off the ground; it never flies
to one. A rest starts tired at the plan's time of day or, when the plan
says `any`, tired or at that time; it then ends when neither holds (#385).
Such a plan may ask for less tiredness at that time than at others (the
lion and tiger: above 0.6 at any time, above 0.3 by day).
While that time lasts, a rest it wants comes before hunger, even on its food.
A meal under way is not cut short for it; that takes being as tired as
hungry. A rest with no time of day always goes by the stronger drive.
The time of day is one of four phases of the dimension's clock: dawn from
23000, day from 1000, dusk from 12000 and night from 13000 (`GroundTime`,
#447). A day sleeper gets up at dusk and a night sleeper at dawn; rain no
longer makes it night. A feed or wander with a time of day only starts
then. Outside it the animal stands where it is and its `reason` says
`not its time to <behaviour>`. One already under way is finished. The
compiler writes a rest's day or night (`Time.DAY`, `Time.NIGHT`), and the
hours of a feed or of the one wander it walks as their `Gate`
(`tools/ground_time.py`, #474). A wander kept to zones the routine never
walks, as the hippo's `day_in_water`, does not count as that wander.
Beside a `cross_water`, such a second wander with `stay_in` water and shallows
swims (`GroundWaterWander`): at its hours the animal walks to water in reach
and swims about there, else its reason says none is near; outside them, or
when rest with a place in reach or a due feed comes first, it swims to land.
One that also starts `in_zone` water, as the gull's `float`, never goes to
water for it, but swims about in water it got into. A plan without a
`cross_water` swims to land in that wander's gait.
In the lab a walk keeps to grass at the animal's own height. Only one that
stands off the grass, as on a roost, may step one block down to it. A mod
whose land has slopes says in its `GroundSite` which ground is `walkable` and
how many blocks up or down a walk may lead (`strollHeight`). Food and places
are then found twice as far up and down as that. Its animals then
walk up as readily as down, and take a drop they could not climb back only
once nothing else is left for a while. One driven beyond its range walks back
towards it.
A source or place only in a zone the routine never goes to (`tree`,
`water`) is refused, and so is food in a burrow or a place outside the
mob's own zones. Food only in the shallows runs for a mob with `shallows`
in its zones: it wades in, eats on the bottom and does not rest there; it
walks out from shallows only. For such a feed water over its eyes is no
shallows: it swims out of that. For a mob with `cross_water`, a feed that
starts `in_zone` water (the capybara's `feed_in_water`) runs: it goes to the
food in the water and eats it floating (`GroundPlan.Feed.afloat`), from the
top block of the water or the one below; deeper plants do not draw it. So
does one that starts `in_zone` shallows (the gull's `forage_shore`), also with
a wander that floats instead of `cross_water`: a block of water is deeper than
the gull is tall, so for a feed eaten afloat water one block deep is shallows.
Of several feeds the routine takes, among those whose
hunger threshold is passed and whose source is here, the one with the
highest threshold, the first in plan order among equals; with none it
does not feed (#375). Only the food of the feed it chose ends its bout.
The compiler emits every basic feed in plan order and refuses the plan
by the key of one that cannot run. A feed with a `season` starts only then
(`GroundSeason`, `tools/ground_season.py`): the routine asks for the season
at the animal's place, and while that is unknown such a feed stays off, so
a plan needs another feed too (#385). One whose food the routine never
reaches, a feed that waits for more than `after`, or a second rest or wander that waits for
`season`, `after` or `time_is`, is
deferred by its key while a basic one runs; with only such ones the plan
is refused. A feed alone may also wait for `place_within`, or `in_zone`
water or shallows, and for no other zone (#385); a second rest or wander
that does is refused. One second rest runs as a nap (`GroundPlan.Nap`, the
addax's `shade`): `starts` all of `time_is` day or night and `hunger_below`,
at that time and while less hungry, without being tired; the basic rest's
starts come first. A second wander that waits only for its season (and
idle) runs: while the season is open it is walked instead of the basic one,
keeping its `range` of where it set out, and where it got to is home after.
A feed whose `starts` is `hunger_above` and `place_within` runs: it starts
only with that place near the animal (`GroundPlan.Feed.near`). A feed whose
`starts` is `after` a feed or rest that runs comes right after it, hungry or
not, where its food is (`GroundPlan.Then`); after anything else it is deferred. A feed whose `starts` is
`hunger_above` and `now_and_then` runs: it comes up on average once in
that many minutes, then stays due until it is eaten, and competes with the
others by its threshold. One that cannot run is deferred by its name. On
carrion `now_and_then` still waits.
A ground plan's `cross_water` (gait with a `profile.moves.swim` speed, `starts`
absent or `path_through = "water"`) lets that animal, and only that one, path
through water (#375): every walk may lead through it. While its body is in
water `GroundCrossing` carries it at that speed, afloat at the surface and up
the far bank, then it walks on to the goal it kept; `behaviour()` is the
crossing and `gait()` the swim gait meanwhile, and it starts no feed, rest or
pastime there. In water with no walk (pushed in) it swims to the nearest dry
land within 16 blocks that its body can get straight to, so not at a wall or a
trunk (blocked all round, to the nearest); with none, to land it sees along 16 bearings up to 64
blocks off (provisional), else straight on. The wolf paddles in its trot,
provisional until it has a swim clip. A gait with no swim speed or a second
`cross_water` is deferred by name. In a flight it swims to the nearest land that
is no nearer to the threat and runs on from there, with none straight away from
the threat; one whose refuge is that water stays in it. Without a `cross_water` no walk leads through water,
but an animal that got into some swims to the nearest land the same way, in
its wander's gait (provisional). It gets up a bank one block above the water, also
one that waded in (the moose) and finds no walk out. The pad's
`CrossWaterGameTest` and `HighBankGameTest` cover it.
A ground plan's `change_mode` runs in the routine (`ChangeMode`, right
after the threats and a rut fight): one into a zone its path goes through
(`path_through`, the ibex and chamois onto a ledge) leaps there with its
`act` clip, and one into the `ground` `after` its `cross_water` (the polar
bear) shakes once it stands on dry ground. The walk goes on afterwards, and
any other `change_mode` is deferred by name (`tools/mode_plan.py`).
A pastime that cannot run is deferred by its key and does not hold back
the rest of the plan.

Pastimes (`GroundPastimes`, #375): a plan may have several. A pastime's
`starts` may combine `idle`, `now_and_then`, `time_is`, `hunger_above`,
`hunger_below`, `tired_above`, `after` and `place_within` with `any` and `all`; `after`
names a feed or rest that runs (or an earlier pastime) and holds at the
first decision after it ended. `sex_is` holds for the forms of that sex
(`profile.sex`, or a form's own) and `form_is` for the one named, by the
animal's form (`FormIs`): the chicken lays only as a hen. A swimmer's
pastime still waits for both by name. With `at` it walks to the nearest such
place as to a rest place, then plays. A pastime with `now_and_then` or
`after` is due on its own (one due flag each); one without, such as `idle`
alone or only gates, shares the walk: when it would next start an idle
walk it picks evenly at random between the walk and the pastimes open
then, and never while a need waits. Threats, feeding and rest come first;
a rest still ends a pastime. `place_within` looks only as far as the
routine looks for a place (its wander's range, 16 blocks at most). To run a new source or place in the lab, add its
mark to `Marks`, `Stage` and `tools/lab.py`; `tests/test_lab.py` fails
for a compiled plan without one.
A pastime whose clip has no hold loop plays it once, as a swimmer's does,
whatever its `hold` (the moose shakes after its `wade_feed`). In an `any`,
an `after` whose behaviour does not run is left out and deferred by name
while another test can still hold. A `cross_water` has ended at the first
decision on land: the wolf shakes after its sleep and after its `swim`.
A pastime may also be one `steps` entry that holds an action until a `time`
or a `prey_within` (the sand cat's `listen`): it holds the clip for that
time and ends early when the hunt's own senses find prey that near. Its
`starts` may then hold `not = { prey_within }`. Both need a hunt that runs.
Like any pastime without pacing it waits while a need does, so a cat
hungry enough to hunt or dig walks instead.
A `sentry` runs as a pastime with its `watch` for the action (#385):
`none_running` holds while no member of its group in sight runs that
behaviour, so one at a time keeps the lookout, and `group_state` takes only
`feeding`. An animal alone keeps the lookout for itself unless its plan
asks for a feeding group.

A plan's `follow_group` regroups it. Once idle, before choosing a new
feed, rest or wander, it walks in the `move` gait towards the nearest
member it can see when that one is further than `group_beyond`, until a
member is within `keep_within`. It sees as far as its
`profile.senses.sight` range; with no member in sight it counts as alone
and stays. When a path brings it no nearer, as across a cliff or a river,
it gives up and sees to its other needs for 30 seconds before it tries
again. A member is, for now, any other animal of its species: the
format does not say how a group forms, so kin from another herd count
too. Once its group is further than 20 blocks, it goes in the plan's
`hurry` gait instead, and keeps to it until it is back. 20 is the owner's
number for every species. One that sees no further than that (the white
rhino) hurries only if its group can call it from there; else the compiler
names the `hurry` as deferred. A swimmer never hurries. A plan whose
`social.form` is `alone` keeps an inherited `follow_group` deferred. With `keep_within`
equal to `group_beyond` (cattle, sheep), a wander step out again starts
another regrouping at once, so the `herd-regroup` scene shows a second,
short one ([#327](https://github.com/Illuminum2/BrutalVanilla/issues/327)).

A `call` runs on the ground (`GroundCalls`), started `now_and_then`, by
`company_above` (the donkey's bray) or by `urge_above` with its season and
sex (the red deer's roar, the capercaillie's display), each at a time of
day if it names one. An idle animal plays it once, and at the clip's
`sound` mark its signal goes out through `SignalDelivery`, as far as the
`loud` class of the sound that carries it. A member of its group that is
free walks up to a `contact` call until within its `keep_within`, also
from further than it can see; one that has a `courting` call of its own
and may make it answers once. A sleeping or busy one lets a call pass.
In an alert, a donkey brays once its freeze (the alert's `hold`) is over
with the threat within 16, and a beaver in water slaps at a threat or an
alarm, once for a danger, also counting the slap of its flight. A call with
a `gesture` (the marmot's and the chamois' whistle) plays over its alert or
its flight alike: at a threat, at an alarm (marmot) or while a member of its
group in sight flees (chamois), each animal once for a danger, so an alarm
answered by an alarm runs through a colony once and ends.
A gull gives its long call now and then and, once for a danger, at a neighbour's
alarm; it has no `sends`, so it is only heard and no animal reacts
(`Sends.NOTHING`).
Provisional: a call that a drive asks for repeats after 60 s at the
soonest, and the wish for company fills in 10 min away from the group.
Deferred by name: a gesture outside an alert, other starts, and the `gait` and
`state` of a call.

A `hibernate` sleeps through its season at its place (marmot, bear). It
comes before any other choice: the animal walks to the nearest such
place in its wander's range, lies down and stays until the season has
passed, whatever its hunger. Only a hit wakes it, and once it has
recovered it goes back. With no place in reach it lives on as in any
season. As in its rest it is seen at the entrance, and an unknown season
starts nothing.

A mob knows which form of its card it is (`AnimatedMob.form()`: `main`,
`young` or another), saved with it; `/summon brutalvanilla-lab:cattle ~ ~ ~
{Form:"young"}` makes a calf. The young live by the same plan at their
own size, from the plan's two masses. With `care = "follow"` one walks
after the nearest grown one of its species it sees once that is 6 blocks
off, until it is within 3 (provisional), also where the grown live alone.
With none in sight it keeps to its group. `AnimatedMob.withYoung()` is
the source of `with_young`, and `sex_is` is a matter of forms
(`behaviour_check.forms_of_sex`). `care = "carried"` runs for animals of the
crowns (see the sloth below); the other compilers still defer it. Also
deferred: the `follows` form of young that follow, following a parent in the
crowns and the young's own model (#385). A young swimmer has its size and
follows by the same rule, in the water only, at its wander's speed.

A young flier follows by the same rule through the air (`AirFollow`). A
threat, a hunt, a rest that is due and food in reach come first. A young
soaring bird goes at its soar's gait: left behind it takes off, and it stays
up behind its parent as long as that flies. Once its parent is down it lands
on a free place within 3 blocks of it, never on it, and stays there. While it
sees its parent it does not soar or fly to its ledge without need. A young bat
flies to its parent at its flying gait, also up from the ground, and goes on
flitting there; hungry, it feeds on the way. A young flier keeps its parent as
far off as it sees or hears it, whichever is further (48 blocks for the bat,
which sees 16); further off than that it is lost to it. Both fly to 2.5 blocks from the
parent, no nearer. One that finds no place to land by its parent, or that
something in its way holds up (for 2 to 8 seconds), lives for 30 seconds as
with none in sight. These numbers are provisional. The young rest at their own
ledge or roost (`YoungFliersGameTest`).

A game that lets young be born names each one's parent with
`young.setBornTo(mother)`, before or after it is in the world. The young one
then keeps to that one, also when another grown one is nearer, and is saved with it.
With that one dead or out of range (its sight; a flier also hears it) it follows the nearest grown one,
as one never told does (`YoungGameTest`).

The young grow up after the plan's `months` by the game's calendar, a year of
64 days, so 5 1/3 days a month and never more than the 64
(`AnimalSpecies.childhood`, in ticks). `AnimatedMob.growUp()` is the step: it
gives one the main form and its full size at once, keeps its drives and ends
its following. Without room for the grown body it returns false and is tried
again later. The class that owns the entity counts and saves the age: the
lab's does on live time only, not in a scene.

Threats come before the routine. Every 10 ticks one sensing pass finds
the nearest threat in sight within the alert distance. A threat is a
player who can be hurt, or an entity type in the kit's tag
`brutalvanilla-kit:threats` (the wolf, as a stand-in until the food web
says who can take whom). The responses are the plan's `alert`, `warn`,
`defend` and `flee`. The alert watches a threat within `threat_within`, or answers a
neighbour's alarm, until it has been gone for `threat_gone`. A threat that has
come no nearer for that long ends it too (`Vigil`, #385): the animal goes about
its day, and watches again once the threat is 2 blocks nearer (provisional) or
an alarm is heard. It sends one
alarm when it first senses a threat itself and never answers its own. A
heard alarm gives fear 0.75 and is not passed on. With `alarm.group = "flee"`
in its plan's `[reactions]` (sheep, marmot, walrus) an animal runs at once
from what the caller watches, with fear 1, and the rabbit, whose flee starts
on an `alarm`, from any animal's. With `alarm.group = "look"` (the badger) a
ground animal only glances at a caller of its kind. Other reactions to an
alarm are deferred by name. The
warning faces the threat first, then holds for `hold`. Once a warning has
run its hold, it is not repeated while the threat stays within its
distance. After `threat_stays` there, or within `hurt` of a hit, the mob
charges at the `defend` gait and strikes once. A `strike` that names the
same gait (the woolly rhinoceros's) is made on the run: it starts early
enough that its `hit` falls as the animal arrives, and there it stops. The
hit lands at the strike's `hit` mark, and another warning comes before the next charge.
A charge that something stops goes on by a path round it, also while the threat is
out of sight. So does one with a deep drop, lava or the like on its straight way; with
no way round, the animal stays on its side and warns again. A swimmer charging on land
does not look for a way round. A ground hunter looks likewise before it pounces, bites or
takes its last steps to prey or a kill. On land a swimmer goes straight to its water, but by a
path round such ground; with no way round it stays ashore. The animal
gives up beyond `beyond`. Fear rises with nearness (1 on a hit) and fades
in 10 seconds. A sleeper gets up by its `wake` once fear passes
`wake_above`, or when it is hit, and it does not lie down again while its
fear would wake it, even if it answers with nothing; without a
`wake_above` it sleeps on and only a hit counts. Woken by a hit, it does not choose rest
again until no threat was sensed for its alert's own `threat_gone`
within the alert's `threat_within`. Its attacker counts as a threat,
whatever it is. It may still feed and walk meanwhile (#385).
A tied animal flees within the 5 blocks round its lead's holder that the
game leaves it (`TiedGameTest`).
`behaviour` and `reason` in the review
state say which response runs and why. A mob whose plan has a threat
behaviour the routine cannot run keeps all of them deferred, and
`tools/ground_plan.py` names the keys they wait for: also a condition it
cannot test, such as `in_zone`. A hit still gets it
up from its sleep by its `wake` (#385), but it answers the hit with
nothing else. It lies down again while it is tired, at once until
`tools/ground_plan.py` passes such a plan its alert's recovery
(`GroundPlan.Recovery`). A plan without an alert, such as the bear's,
has none. Its other responses still run (wolf, lion, cat): it senses
threats as far as the furthest of them reaches and goes on with its day
when none is due. A warning whose clip has no hold loop (the tiger's
roar) counts once it has played out. Between a warning and the `defend` after it, it goes on
facing the threat.

A plan may hold a `flee` beside a `warn` or `defend`. `tools/threat_start.py`
compiles their `starts` into the kit's `ThreatStart`. Of several responses
whose starts hold, the one with the more specific start runs, and on a tie
the animal flees (the owner on #385). Each condition counts one, `hurt` and
`threat_stays` two, and of an `any` the best alternative that holds counts.
So a horse runs from a wolf, but one that is bitten from within 3 blocks
rears first. Of two flees the faster runs once its start holds, also in the
middle of the slower one (cattle trot off, then gallop). `threat_heavier`
goes by the threat's plan (`AnimatedMob.kilograms`; in the lab each
form's own, so a calf weighs what a calf does, for others and for itself), and for a player or a vanilla animal by an estimate from its
box. `with_young` holds while a
young one follows it. A plan's `bluff` is the share of charges that stop
short of the threat without a strike.

A response hurries out the action it interrupts. An alert gives it 0.6 s,
so a grazer that only starts to watch does not snap its head up. This
number is provisional: no plan sets it. `warn`, `defend` and `flee` give
it 0.25 s, and so does a sleeper's wake, whose clip has its own longer
`least`. A hurry once given stands, so a response that follows an alert
waits for the rest of the 0.6 s.

A solitary `flee` (the donkey) starts with a threat within
`threat_within` or within `hurt` of a hit, one flight per hit. An action
is hurried out first, so a sleeper gets up before it runs. It runs away in
the `move` gait until the threat is `distance` off or `time` has run,
whichever comes first, sends its signal as it starts, and then watches as
the alert does. Deferred on foot are a flight to a tree by an animal
that does not climb, an `arrive` action without a refuge, and a start by any `signal` but `alarm`. An alert's `hold`
is checked but not played: watching ends with `ends.threat_gone`, and a
nearer threat is answered at once, however short the alert was. A flight is
not saved; after a reload the animal senses the threat afresh.

With `group_state = "fleeing"` in its starts (red deer, zebra) an animal
also flees when it sees a member of its group flee a threat that member
sensed itself (`HerdEscape`, the owner on #381). It runs from where the
member last sensed the danger, however far off it is itself, unless that
is already beyond its own `distance`. Such a flight sends no alarm and
starts no other. A threat or hit of its own replaces it. A sleeper sees
nothing: the alarm wakes it first. A member that runs within 8 blocks
is heard, seen or not. The group runs as one (#385): each aims straight on
from the danger through the middle of the members within its sight and
closes up a little on the way. An animal with the danger between it and its
group, or with no way through there, runs its own way, and a refuge in
reach comes first.

With a refuge (`to` a burrow, den or cover, or `into` the cliff zone:
marmot, fennec, ibex, chamois) it runs to the nearest such place within
16 blocks that a whole path leads to and that is nearer to it than to the
danger (`GroundRefuge`). A `leave` action comes first, an `arrive` action
as it gets there (the beaver's `tail_slap`). It hides there for
its `stay`, whatever goes on outside, and its group no longer sees it
flee. If the threat is still close then, it hides again. A hit in the
refuge drives it out, and that flight goes to no refuge. With none in
reach it runs away as above and looks again every second. In the lab it
stays visible on the mark.

An animal that also crosses water (`cross_water`: the hippo, capybara,
beaver and frog) may flee `into = "water"`: its refuge is then any water
deeper than it stands (one block for an animal lower than the water in it),
which the game shows without a mark. It swims there and stays afloat for
its `stay`; a `then` must name the gait of its `cross_water`. Of the zones
a threat response's `starts` tests only `in_zone = "water"`, so the hippo
runs for the water only while on land.
A flight into water by an animal that does not swim stays deferred.

`place_within` and `place_beyond` in those `starts` ask whether a marked
place of that kind lies within the blocks given, at most 16. So the badger
goes to a den that is near and else holds its ground, and the armadillo
runs to cover within 6 blocks and else rolls up.

Two answers written as `steps` run beside these. An action to its end and
then a gait for some blocks, in the state `fleeing`, is a second flight
that opens with that action (the saiga's `spring_up`, `after` its alert):
its blocks run as the time they take. One action until `threat_gone`, in
the state `hiding`, holds that action where the animal stands (the
armadillo's `roll_up`) and comes before every other response. Any other
`steps` at a threat is deferred by its key (#385).

A ground animal may also take short flights (`AirEscape`,
`tools/air_escape_plan.py`): a `flee` whose gait is a `fly` move (parrot, gull,
capercaillie) and a `fly_to` that starts within `threat_within` (the
chicken's `flutter_up`, before its run), `now_and_then` (`fly_about`) or
hungry outside a zone (the heron's `fly_to_water`): that one lands in the
zone, as near as it lies (provisional: no plan names the place).
A `soar` that starts `hunger_above` with a `time_is` is a patrol (the gull's
`patrol_shore`): where it would only walk about, it takes off, glides a ring
of 16 blocks round its spawn point, `height` over the ground or water, for
its `time`, then lands on ground within 16 blocks. A flight a threat starts
takes over from it. It is not for a young one, and no patrol starts within
2 minutes of a flight (the ring, landing distance and pause are provisional).
The ring does not follow the shore.
It plays `leave`, flies without gravity up, across and down to a point
`distance` off and further from the threat, plays `arrive`, and watches as
after a run. A flight `into` a tree takes a treetop or a roost in reach,
else ground. It starts only when the whole way is clear. With no such point
`distance` off (a small island, a clearing, below a closed canopy) it takes
the farthest one it can reach short of that, at least 4 blocks off and also
on the ground below the canopy (provisional); with none of those it stays
and says there is no landing point. Once calm, a bird left in a tree (not
on a roost) flies back down, and so does one on a rock or another small
height that it cannot walk or swim off, with none of its marked places on
it; no plan says so yet. A flight by air comes
before every other response, so a plan with a `warn` or `defend` beside it,
or a refuge on foot, is deferred. Of a flee's `distance` range on foot it
runs to the most.

The profile's `bold` and `defence` do not change the response yet (design
§14 leaves `bold` open). Sight angles, hearing, dulled senses while asleep,
and the `threat` signal are not modelled either. A plan's `hurt`
may be at most 5 seconds, because the game forgets the attacker then.

An animal that dies stops where it is: its action is cut and its routine ends
(`DeathGameTest`).

Every animal hit by another species sends `distress`, heard 16 blocks
around (`AnimatedMob.hurtServer`). A member of its group whose `defend`
starts on it (wolf, hyena, lion) takes the attacker as its own threat for
5 seconds, unless it is hunting that one. Any other animal that hears
alarms (but not one about itself or its own kind, so a hunter goes on when its
prey warns of it) is alarmed when one of its species is hurt, or anyone by something
in `brutalvanilla-kit:threats`; one whose flee has a `group_state` runs from
the attacker of its own kind at once.

A ground hunter comes to the call of a hurt animal its diet takes and that
cannot take it, when it is hungry and has nothing to do (`come`): it walks
there in its wander's gait, stops 3 blocks short, and gives up after 15 s
(provisional). Its hunt starts as it always does. A water hunter does the same
in its water, at its wander's speed: the crocodile hears 16 blocks and notices
prey only within 8. Carrion eaters, diggers and fliers do not come.

A hunt that `sends = "noise"` is heard 8 blocks around while it chases
(`HuntDriver`). It starts an alert that has `{ signal = "noise" }` among
its starts (ocelot, otter), but raises no fear, so it wakes no sleeper. What
the animal hunts itself, unless a threat, starts none: it only looks. A
plan's own `[reactions.noise]` alarms it as a neighbour's alarm does: any
noise the rhinos (`other`), only a threat's the red deer (`it_can_take_me`).
A dig (`DigOutDriver`) is heard the same way while it digs, unless its plan
`sends` `""`. Any other ground animal only looks (`look`) at the noise of a
threat or of what it hunts: its head turns for 2 s (provisional) and it gets
a little fear, which wakes no sleeper and breaks off nothing. Swimmers and
fliers look the same way (`Glance`, without the fear) as they swim or fly on;
a flier only at a threat. Any animal that goes into water at more than 4
blocks a second (provisional: at a run, or falling in) or takes off (its
`take_off`) is heard the same way, whatever its plan says.

A swimmer (#448) has its own tick, `SwimDriver`, beside the ground
routine. It tells `SwimRoutine` the zone the animal is in, the food at
its feet, whether water of its `stay_in` zones lies within its wander's
`range`, whether its rest's time of day holds (#447's `Gate`) and, when
rest is due, where its rest place on land (`at`) lies in that range. It
swims to its wander targets at its `profile.moves.swim` speed and keeps
afloat, half its height below the surface. Out of its zones it walks
back to the nearest water in reach, or stays and says there is none.
Hungry with none of its food under it, it swims to the nearest within
that range at its own level, and leaves food it cannot get to for 30
seconds. A plan with a `surface` dives: it wanders below the surface too
and finds food down to 8 blocks under it. Below its `air_below` it comes
up until it has all its breath back; the breath is the game's own air
supply, as no plan gives one. Under ice, a ledge or a waterfall it swims
straight to the nearest open water, first where its body has room, and leaves
a place it does not get on to for 2 seconds (provisional) for another one.
With `surface = false` it is a fish: it
swims at any depth with its whole body under water and needs no air. A meal it breaks off for that has fed it
for its share. A feed whose clip has no loop (the orca's and the great
white shark's `attack`) is played again for each bite; one that carries
it out of its food ends the meal the same way. Neither plan has a rest,
so they never sleep. The northern pike's `wait_and_strike` on a source is
a feed too: its `wait` is held for the `hold` among the fish and ended by
its `strike`, whatever `strike_within` says. To sleep at a bank, den or burrow it swims towards the place, climbs out
where the shore stops it, walks on at its ground `walk` and sleeps there
(a burrow or den is only its entrance); rested, it returns. It goes
straight, and on land walks round what stops it, both ways. Water it gets to but not into, as a
stream narrower than itself, it leaves for other water. When it does not
get on for 5 seconds on its way there, it leaves that place alone for 30
seconds and takes another one. A place may lie one block above the water: it
gets up such a bank, also with a kill or to one. When something
in the water stops it as it wanders, follows, or swims to its food or to a hurt
animal, it first looks for a way round (`WaterWay`, up to 24 blocks off), a
diver also over or under; not on its way ashore, in a flight or in a chase. A rest
that only asks to be out of the water (the walrus) takes the nearest
ground with room for its body. Its `change_mode` into the `ground` plays
at the shore while the body goes up and over the edge, and starts at that
behaviour's own `tired_above`; until it is tired enough to sleep it waits
on land. A hit wakes a sleeping swimmer by its `wake`, and it then keeps
to its alert's recovery as a ground animal does (`HitRecovery`): asleep on
land, it goes back into the water. An alert and a flee `into` the water
run together (`SwimThreats`), or wait together with the keys they wait
for. A `warn` and a `defend` follow the ground routine's choice above. The
display plays on land, or in the water for one that never walks (the great
white shark); the charge goes at its `move` gait, a walrus's in the water at
its wander's. One that never walks leaves off a threat out of the water.
Within the alert's `threat_within` the swimmer stops and faces the
threat until it has been gone for `threat_gone`; the alert's `watch` clip
plays on land only, but in the water for one without a gait on land (the
orca's `spyhop`). An alert that also ends after a `time` starts again only
once the threat was gone for `threat_gone`. A plan without an alert (the
pike) only flees. Within the flee's `threat_within`, or within `hurt` of
a hit, it goes to the nearest water at its `move` gait and then swims from
point to point away from the threat, at its `then` gait or without one at
its wander's, for the flee's `distance` or `time`. Cornered, it stays. A
threat or an alarm wakes a sleeper by its rest's `wake_above`, as on the
ground, while its threat responses run. With a `group_state` of `fleeing`
(the grey seal) it also flees what another of its species in sight fled
first-hand, from where that was last seen (`HerdEscape`, #381).
Zones follow style/places.toml: `shallows` where the water is no deeper
than the animal is tall, `deep` more than 8 blocks below the surface
(a provisional number), otherwise `water`. To a water hunter, prey in a hop
with water right under it is still in that water, unless it flies
(`HoppingPreyGameTest`).
A `surface` with a `breathe` clip (the orca's) plays it once, up there. A
`follow_group` runs as on the ground, before any other choice: in the
water at the wander's speed, after members in the water. One that goes
ashore also walks after its group at its ground `walk` (the walrus, beyond
a provisional 12 of the 16 blocks it sees); with none in sight it stays. Its pastimes follow the ground
routine's rule (`GroundPastimes`) in place of an idle wander: the
platypus chews after a meal, the orca breaches now and then, the grey seal
basks by day. In the water it comes up first, as those clips play at the
surface. One with a place on land (the platypus digs at a `bank`) takes it
there, if its rest takes it ashore too; otherwise it waits by name. One with
an `urge_above` (the green sea turtle's `nest`) needs no such rest: its urge
fills over half a day in its season, as the rut's, and then comes before rest
and food. The female swims to a `bank` in reach at night, walks up at her
ground `walk`, digs for the hold and goes back; only then is the urge gone.
She lays no eggs. Her urge is saved with her. One that
is `not` in the zone `water` (the walrus's `scratch`) may start once as it
gets up on land, before it heads back. A clip with no loop plays once,
whatever its `hold`.
A second wander that starts `idle` and `not in_zone water` (the otter's
`walk_bank`) runs on land, such as after a rest or a meal at the bank: each time
it would head back to the water with no hunger, it walks to a spot within the
wander's `range` of its `home` as often as it goes back (even odds, provisional).
Nothing takes it ashore for that walk alone.
A `call` (`SwimCalls`, `tools/call_plan.py`) runs with the ground's pacing and signals: `now_and_then` in place of an
idle wander (the orca's tail slap), or at once in answer to its own kind, to the signal that starts it (`threat`, which
a swimmer's `warn` sends its own kind within 12 blocks as its display begins)
or to the signal it sends (`courting`, not answered back). `sex_is` keeps it to those forms. In the
water it comes up first; a threat, its breath, food and rest come before it. A `noise` reaches every animal in range,
whose own plan says what it makes of it, never its own kind. A `cross_water` with its wander's gait and no `starts` is
covered by the driver itself: in the water it swims, and a way ashore or a charge at a threat climbs out.
One that waits for a season and an `urge_above` (the bull walrus's `bellow` in the rut) is due while its urge is above that,
at most once a minute as on the ground; an answer needs neither. Deferred: any other `change_mode`. The green sea
turtle, grey seal, Eurasian otter, platypus, walrus, orca, great white shark and northern pike run it in the lab.
Their food is marked
by wool on the floor of a pool, as water washes a carpet away: lime for
seagrass, light blue for water catch, magenta for shellfish, green for
water plants and black for insects. The capybara and the moose, whose ground
routine feeds in water, have a `water-feed` scene of their own. `water_catch` counts in all the water above it, as fish swim, the
others only in the block above the floor, so an animal dives for them.

A soaring bird (#449) has its own tick too, `FlightDriver`. It tells
`FlightRoutine` whether the bird is in the air, on the ground or at its
rest place, its drives, whether its soar, rest and `fly_to` times of day
hold (#447's `Gate`), and the distance to the nearest carcass. A
`fly_to` that also starts `now_and_then` (the golden eagle's) counts as
due once in that many minutes on average while the bird is away from its
rest place, and stays due until it stands there. In the air
it has no gravity. To soar it climbs straight up to its soar's `height`
and circles there at its soar gait's speed. To land at its rest place or
a carcass it climbs to just above the place, crosses at that height and
comes straight down, so a ledge's side never stops it. Stopped from above
on its way up, as under a tree's crown, it first flies level to the nearest
place within 8 blocks with open air over it (`OpenAir`), and stays below
with none. It plays
`take_off` and `land` where its body has them. It is given its rest
place, as finding one is deferred. A bird that starts there rests there,
and one elsewhere flies there first. A flier saved in the air flies on after
the load and chooses afresh, with its home searched round the ground under it;
a ground bird comes straight down and lands. Hungry, a soaring bird also comes
down to a kill its hunter has left (`eat_kill.returns`, #450) within its feed's
`carcass_within`, in the zones of its carrion diet; once the hunter is back at
it, the bird leaves it (`LeftKillGameTest`). To a kill another is still at it
comes by the `food` signal below, as a ground animal does. What it eats from
draws others by the same signal, and a heavier one drives it off. Birds of its
own kind, which it has a `squabble` with, share a carcass and leave it to each
other only by that (`FlierSignalsGameTest`). The signal reaches 16 blocks in
sight, so it draws a bird on the ground, on its ledge or low over the kill, not
one that soars at the vulture's 40. Deferred: wing timing (#253). `tools/flight_plan.py` compiles a
soaring plan (the griffon vulture and the golden eagle) to a
`FlightDriver.Plan` and `write_plan` writes it as a class's `PLAN`; its
`home()` is the place its `fly_to` goes to. The golden eagle and griffon
vulture run it in the lab. Their home is the nearest `ledge` mark within
16 blocks and 8 up or down when the routine starts, else where they stand.
A `carrion` carpet is their carcass, seen at most 24 blocks across.

A soaring bird with a `stoop` (the golden eagle) hunts from the air
(`StoopDriver`, #385). With prey its diet takes within its `prey_within`
and in a clear line, a hunt takes the place of soaring; a due rest and
carrion in reach come first. It gets about 20 blocks above the prey,
circles there while no line down is clear and wide enough for its body,
and dives with its `dive` clip,
following prey that runs, so that it is there at the clip's `hit` mark
(2.05 s in the eagle's `stoop`, when its feet have swung forward). It
breaks a dive off when the prey is gone, gets where its diet does not take
it (water, a burrow, a tree), is under cover or too fast, or when something is in
its way, and then climbs straight out. So it does after a hit that did not
kill, to stoop again. It gives the prey up for 30 seconds when its time is up (30 to 60
seconds since it began or last hit) or when the prey is as far as its
`prey_within` from where the hunt began. It lands on its kill as on a
carcass, plays its `finish` (`mantle`) once and eats by its `eat_kill`. It
leaves the kill when it flies from a threat, when its rest is due, or when
it cannot get to it or it lies in water. The kill is saved with it, and is
shown as `food` and left to a heavier comer. The dive's speed (the plan's
`profile.top.fly`), height and time are provisional, as no plan gives them.
`tools/stoop_plan.py` compiles it. `StoopGameTest` shows it on a marmot.

A flier of either kind answers threats by air (`FlightThreats`), over
whatever it was doing. With an alert, it watches a threat within its
`threat_within` from its perch or the ground until none was sensed for its
`threat_gone`. Within its flee's `threat_within`, or after a `hurt`, it
takes off, flies away until the threat is as far as a draw from its
`distance` (or its `time` is up), lands where the plan has an `arrive` and
no water is below, and goes on with its routine. In the air it only turns away. An alert that
starts on an `alarm` (the bat's) watches at a neighbour's too, or when one
that `GroundRoutine.hears` minds is hurt, for its `threat_gone`; in the air
that changes nothing. A sleeper senses and hears nothing; a hit wakes it. `threat_heavier` compares kilograms: the plan's
for itself and the player's; other animals' is the ground routine's, their
plan's or else an estimate from their box (a vanilla wolf is about 35 kg, so
the raptors flee it). `tools/air_threats_plan.py` compiles it.
A `warn` at food is its guard (`FlightThreats.Guard`): the eagle's at its
own kill (`has_food`), the vulture's at a carcass (`carcass_within`). It
plays the display for its `hold`, once while the threat stays that near,
which warns an animal as a ground animal's `warn` does (below),
and then watches as its alert does. It displays only at what counts as a
threat to it, not yet at an animal that merely comes for its food. The owner's rule for several responses
holds: the more specific start runs, and on a tie it flees. So the eagle
mantles at a threat no heavier than itself and flies from a heavier one.
The vultures' `squabble` (`Squabble`, fought by a `RutDriver`) is between two
of a kind within `carcass_within` of a carcass, both hungry enough: the
heavier displays (`warn`), then the lighter walks off (3 blocks), breaking off
its meal. It happens at most once per encounter, one time the two are at the
same carcass (provisionally: until one takes off or has no carcass within
8 blocks). The owner's rule (#385): the heavier starts; two of the very same
weight squabble only by a small chance, rolled once per encounter
(`Squabble.CHANCE`, provisionally 0.2), and then one picked at random starts.

Idle on its rest place a soaring bird now and then plays its plan's
pastime (`PerchPastime`: the eagle's `preen`, the vulture's `bask` at dawn
and by day), about once a minute (provisional, no plan gives it). The bat
also follows `FlitGround`: idle on the ground it crawls within its crawl's
`range` of where it set out, and worn out (`come_down`'s `tired_above`)
farther than its `place_beyond` from its roost it flies down and lands.

A hit wakes a resting flier of either kind by its rest's `wake`, and it
then keeps to its alert's recovery as a swimmer does (`HitRecovery`),
feeding and flying meanwhile. A plan without an alert only wakes, and its
compiler names the recovery as deferred.

An animal that lives on the wing without soaring, the common pipistrelle
(#449), has `FlitDriver` with `FlitRoutine`. In the air it flits between
points 2 to 6 blocks up (provisional, no plan gives a height) within its
wander's `range` of its roost. Hungry, it does the same as its
`hawk_insects`, plain `steps` with the state `feeding`, and its hunger
falls evenly meanwhile. Tired or at its rest's time of day it flies to
its roost, hangs there just below the ceiling and lets go into flight. On
the ground only its `fly_to` that starts there runs. It flies straight: a
point it cannot get to is dropped. Blocked on its way to its roost, it goes
round by straight legs, so it can get under a ceiling from above or beside;
a roost with no such way is left alone for a minute. In water it takes off
at once, a threat to watch or not. It is given its roost and keeps it over a
save and load; one that is gone by then gives way to another marked near where
it was loaded. `tools/flit_plan.py` compiles the plan and names what is deferred.
The common pipistrelle runs it in the lab, with the nearest `roost` mark as
its roost, found as a bird's ledge is.

An animal that lives in the crowns of trees, the brown-throated sloth, has
`ClimbDriver` with `ClimbRoutine`. `TreeClimb` moves it, from block to
block at its `profile.moves.climb` speed and without gravity. A trunk is a
column of logs, two or more high, with free blocks or leaves beside it. The
animal goes straight up beside it, through the leaves, until it stands on
them or on the top of a bare trunk. Under something solid it holds on.
There it has gravity again, feeds with leaves in reach as its `browse`,
sleeps, and `now_and_then` climbs to another place of the crown within its
wander's `range`. It is in the `tree` zone on a trunk, on leaves and on
logs. With no log or leaf left round it, it falls. On the ground it climbs
a trunk right beside it, and crawls (its other wander) to the nearest one
within that wander's `range`, or to any place there when it finds none or
no way to it. In water it swims there, or to the nearest land, as a
ground animal with `cross_water` does. It answers no threats but a hit, which
starts its `defend`, one strike at who hit it, on a trunk and in the crown
only from where it is. After a hit in its sleep, and awake with a threat within 8
blocks, it stays awake until 10 seconds pass with no threat that near (its `alert`, the
owner on #385); it does nothing else about the threat. Idle in its tree, it hangs (`hang`): the clip grips the
underside of the block above the animal, so it climbs to a free block right
under leaves or a log, in the crown or just under it one block out from the
trunk, hangs there for the pastime's `hold` and climbs back up. Finding no
such place, it looks again after a minute (provisional). `tools/climb_plan.py`
names what is deferred. A reloaded animal that hung or was on a trunk
holds on there and climbs back to its crown. One pushed half over the edge of
its crown is still in the tree and steps back. To see it, summon it on or beside a tree.

A young sloth (`care = "carried"`) rides on its parent (`CarriedYoung`), as the
game's own passenger, so the game moves, syncs and saves the two together. It
gets onto the nearest grown one of the form its plan `follows` that carries
nobody, from 2 blocks, and climbs over the crown to one within its wander's
`range`. One parent carries one young. On it the young has no will of its own:
it plays the feed and the sleep of its parent along with it, and either one stills its
own drive. It sits in the middle of its parent, half its height into the
parent's box: on its back while that lies or crawls, before its belly on a
trunk. While the parent hangs, belly up, it lies on the belly. The parent acts as it
does without a young. With the parent dead or gone, the young holds
on to the tree where it is, climbs back to the crown and lives there by the
plan's own rules, until another parent is free. With no tree beside it, it
falls. One that grows up on its parent gets off in the same way. No plan gives the 2 blocks, the one young, the place or how it is fed:
all four are provisional. To see it, summon a sloth on a tree and one with
`{Form:"young"}` beside it. How it looks nobody has seen yet, least of all the
step onto the belly when a hang begins.

A ground animal climbs by `GroundClimb`, compiled by
`tools/ground_climb.py`, and moved by the same `TreeClimb`. A climb starts
`after` its flee, from a threat within `threat_within`, `tired_above` or
`now_and_then`, each alone or with `place_within` a tree, `form_is` young,
idle and not `in_zone` tree. Any other start waits by its key. It goes to
the foot of the nearest trunk within 16 blocks, from danger at its fastest
ground gait. A flee `to` a tree runs to the nearest trunk that is nearer
to it than to the threat, and away as any other flee without one. Up
there it watches as its alert does, but neither flees, warns nor
defends, and rests where it stands. The format has no word for coming
down. Provisionally it climbs down the nearest trunk when it is hungry,
its rest place is on the ground, its season to sleep has come or its
parent is far off, and up again from a threat below. The red squirrel
flees up a tree this way and climbs one when tired. With nothing to do up
there it goes about the crown (`scamper`, a wander in the climb's gait that
stays in the tree) within its `range`. The bear climbs one
now and then; its young do so from a threat. One loaded on a trunk holds on
and climbs up to the crown. So does one that a branch over it stops on its
way up: it climbs round it, and round it again where no side of a trunk is
free to come down by. With no way to the crown it holds on, and comes
down once it senses no threat, hungry or not. The climb clip plays while
the animal has no gravity, and starts without a fade.

A ground plan may also have a carrion feed (`GroundPlan.Carrion`, #450):
a `feed` whose source is `carrion`, with its `hunger_above`,
`carcass_within` (without one, only a carcass where it stands) and zones.
It counts as one more feed after the others in plan order, and may be a
plan's only feed, as the spotted hyena's is. Its site reports the
carcasses in reach (`GroundSite.carcasses`, none by default),
`PredatorFeed` decides, and `PredatorFeedDriver` (#475) walks it there in
the feed's `move` and starts the feed only within `AT_FOOD`. On the way it
asks its site once a think, as the lookup scans the world. Hunger falls
evenly while it eats (`hungerWhileEating`), so a meal cut short, by the
carcass going, water or a stronger drive to rest, keeps the rest.
One it finds no way to it leaves alone for 5 to 10 seconds. The last
steps go straight only over safe ground (`StraightWay`), else by a path
round, and so do a digger's to a burrow and to its kill. A plan
with no carrion feed, such as one that takes only live prey, is never fed
carrion. The spotted hyena runs it in the lab, with a pink `carrion`
carpet as the carcass (#478).

An animal at its kill sends `food` (`FoodSignal`, #385) for as long as it
is there. A hungry animal with a carrion feed that sees it within the
signal's range answers by its plan's `[reactions.food]`, else by the
signal: `come_if_heavier` goes only to a kill where it is heavier than all
that are at it, `come` (the spotted hyena) to any. It walks there past its
own `carcass_within`, in the wander's gait when its feed names none (polar
bear), and before any hunt of its own, which would take the one at the kill
for prey. Within 4 blocks (provisional, no plan gives a distance) the lighter
ones leave the kill for good and walk off, and the kill is the comer's.
Beside a heavier one it eats too and drives nobody off. The masses are
those the plans give each form, so a cub leaves a kill that its mother would
take. A kill in the water draws only swimmers: a hungry crocodile
with no prey near comes to another's by the same rules. The other water
hunters have no carrion in their diet. Deferred: a carcass being eaten up.
Carrion in a diet with no feed on it draws nobody. Any other food in a
`[[diet]]` that no behaviour eats, such as the ibex's `browse`, only
describes the animal, and stays that way (owner).

A `wait_and_strike` feed on `water_catch` (heron, northern pike) has
`StrikeFeed`, compiled by `tools/strike_plan.py`, and `StrikeDriver`,
which finds water with that catch in its zones and runs it on a walker or
a swimmer. The heron runs it in its ground routine as its only feed. It
starts between two actions, and a stronger wish to rest ends it until it
strikes. In the shallows it fishes in, it also preens, rests and wanders
as on land. Hungry elsewhere, it flies to the nearest shallows it finds
(`fly_to_water`, on `AirEscape` below). Its hunt for live prey is below.

The bear's `fish` runs beside its `forage` (`GroundPlan.strike` with its
feeds). Feeds are ordered by their hunger threshold, so the compiler takes a
strike feed beside others only with a higher `hunger_above` than all of
theirs, else it is deferred by its key; a hunt, asked first, still needs a
higher one than the feeds. It starts only in its `season` (an unknown season
closes it). Without an `approach`, `in_zone` holds where it eats, not where it
sets out, as for a feed: it walks in its wander's gait into that zone and waits
and strikes standing in it.
With nothing to catch in reach, too little hunger or out of its season, it
forages. In its season it stands in the water it fishes in and walks out from
it; it never rests there.

Rut fights (`RutDriver`, #384) of the bison, musk ox, moose, red deer and
reindeer run in the routine, after threats and before everything else. The
urge fills over half a day in the plan's season (provisional) and is gone
outside it and after a fight. The lighter one gives in, by the mass of its
form, so two of one form tie. Nobody is hurt. In the lab set two of them to
`auto idle` near each other and the season to theirs: `auto idle` fills the
urge.

A second `interact` behaviour on the same interaction, started by `sex_is`
and `now_and_then` alone, is its bout in play (`RutDriver.Play`): the
ibex's `play_spar` next to its `spar`. It runs the fight's steps in any
season and whatever the urge, on average once in its minutes while the
animal is free, and leaves the urge alone. Only the one that starts it
draws; the other joins when it is free and of the forms (provisional, as
the plan does not say). `IbexSparGameTest` shows both clashes.

Over the last 3 blocks rivals go straight at each other only where the ground
between them is safe, as a charge does (`StraightWay`). Else they take a path
round, and with none the fight times out.

A behaviour a plan writes as its own `steps`, outside the threat responses,
has `PlanSteps` (#385), compiled by `tools/steps_plan.py`: one step, either
an action played to its end (the red squirrel's `cache`) or a gait towards
the threat until a time or a `threat_within` (the goblin's `skulk`). Its
`starts` may test `season`, `hunger_below`, `now_and_then`, `threat_within`
and `group_beyond`; anything else is deferred by its key. `GroundRoutine`
runs them between two actions, after the threat responses and any hunt or
meal, and before its drives. A threat, a flight or a climb ends them. A
step towards a threat runs only if the plan's threat responses run.
A `defend` that `ends` by `group_beyond` neither starts nor goes on with
its group further off than that.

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
two high, is in the `tree` zone (`TreeClimb.up`). No hunt starts on prey in
the air, but a chase runs on under prey that takes off, until it lands or no
path leads to it. An
ambush stalks, pounces from `strike_within` and runs after what it
missed. The `pounce` clips leap on the spot, so the game carries the
animal to its prey while the body is in the air, 0.2 to 0.7 seconds after
the crouch (the clip's loop). A leap that lands within reach of prey it may
still take hurts it once, as the finish's hit does (the owner on #385). A
strike without a crouch has no leap and no such hit. The rest of the clip is
then hurried out, so the finish or the chase follows at once. A pursuit runs
from the start. The finish lands at its `hit` mark as the game's own melee
hit, so the animal needs `ATTACK_DAMAGE`, and it strikes until the prey is dead. The kill leaves no entity: it is a
carcass where the prey fell (`HuntDriver.kill`), and `PredatorFeedDriver`
eats it by `eat_kill`. It gives up when the prey is gone, out of reach,
past `chase_max` or its time, and then leaves that animal alone for 30
seconds; a hit ends the hunt too. The 30 seconds are provisional. A plan
that `ends` by `spotted` also gives up its stalk (not its chase) once the
prey has spotted it, also from strike range: the prey looks at the hunter
in its alert or runs from it, or it still answers an alarm whose caller's
ears are on the hunter (`AnimatedMob.hasSpotted`, ground animals and
swimmers; fliers and vanilla animals never spot). No hunting cat is in the
`threats` tag, but while one stalks, every animal its diet takes counts it
as a threat it sees only from near (`HuntRoutine.stalkSeen`, the owner on
#385): a third of the distance it senses other threats at, and not at all
with its head down, eating or asleep. The third is provisional. While its
own prey has its head up, the hunter holds still, and nobody sees it then
(`HuntDriver`, the owner on #385). It creeps on once the prey eats or
sleeps, and strikes at once if the prey comes within 4 blocks. Holding still
does not count toward the hunt's time, but the whole stalk ends after 3 minutes
(provisional, decided on #385). It also ends once the prey is farther off than a hunt may start (`prey_within`), so that
the hunter looks for nearer prey. So its prey spots it only through another animal
that saw it creep: a zebra or deer (alert at 24) from 8 blocks, a rabbit
(32) from 10. A swimmer lowers its head only to sleep; fliers and vanilla
animals never spot, so nothing holds still for them. The crouch before a pounce
is still the stalk, and unseen as it holds still, until its feet leave the ground.
Once a ground hunter leaps or runs, it is a threat like any other to every animal its diet takes, not
only to the one it runs at (`AnimatedMob.charges`). A swimmer's lunge is not:
its prey sees it by the stalk's rule while it swims at it, but not while it lurks.
A calm ground hunter, awake, with no hunt on and not eating, counts as a threat to what its diet takes by the stalk's
rule, from a third of the distance and not with its head down (`GroundRoutine.wary`, the owner on #385); fliers do not mind it yet. A possible later step is the full
distance: the owner wants to look at it again once hunts succeed more often, as prey would then keep clear of every
hunter in sight. A
`group_beyond` in its `starts` stays a gate, so a goblin alone does not
hunt.
A warning (`warn`, sent as `threat` within 12 blocks) drives the one it is aimed at off, by `give_way_or_answer`: the
lighter one walks away unless it is as bold with a defence besides its group (`HuntRoutine.Profile.givesWayTo`). It ends a
stalk, not a chase, a meal or the hunt of one with its pack in sight, and that prey is left alone for 30 seconds. Only an
awake animal with nothing else to do gives way. A soaring bird does so too: idle on the ground it walks off, and it ends a
hunt it has not yet dived in; soaring it takes no notice. A swimmer does so too, in the water and on land: one moving
about, stalking or lurking breaks off and swims or walks away, while one that chases, feeds, rests, calls, plays a
pastime, comes up for air, answers a threat or has its pod in sight stays. The bat does not give way yet.
A `chase` with `together = true` (the `pack_hunter` archetype's: grey
wolf, spotted hyena, goblin; and the orca's) is hunted as a group (#450):
`GroupHunt` has a member join the prey that a mate in sight already hunts,
when it may take that prey itself, else choose as a lone hunter does, so a
lone member simply hunts alone. A member shows its prey as its target, which
the others read; the lowest id of several mates is followed, and a hunt
already under way is not changed. The one that lands the blow makes the kill;
the mates that were on that prey eat from the same carcass. No plan names a
role, a side, a smallest group or prey that needs a group, so there are none.
A `wait_and_strike` without a `source` (the heron's) is a hunt too: it takes
prey by `how = "strike"` within its `prey_within` at once, also from the
shallows, before it starts to fish or flies to the water, follows it no further than that, and
its `finish` is the meal. Prey that comes near during its fishing wait is
left alone until that wait is over.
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
The otter's swim carry is `WaterHuntDriver`'s, below. While a hunter carries,
the client draws the prey in its mouth: that species' own model (a grown one of
its usual form), on its side at the `head` part and no longer than the hunter is
tall. `KillCarryGameTest` runs all four cases with a bear.

A hunter that takes its prey from the water, the crocodile, has the same
`HuntRoutine` run by `WaterHuntDriver` (#450, #448). Its chase moves in a
`profile.moves.swim` gait, and it starts a hunt only from the water. It
swims straight at prey that its diet takes in `water` or `shallows`, afloat
at the surface. A `death_roll`-shaped behaviour (one step played to its
end, with food, `in_zone`, `not after` itself) becomes its `Roll`: over a
kill in those zones it plays the clip once and then eats; elsewhere it
eats at once. It eats within `PredatorFeed.AT_FOOD`, so a kill on a shelf
or bank where its body cannot float counts. One that cannot go on land (the
orca, the great white shark) eats a kill its last blow threw ashore or into the
shallows from where it is stopped, as far as that blow throws it
(0.75 blocks past its strike, provisional). On its way to its
kill, and with it to a place, it swims round what stops it (`WaterWay`), also
a shelf with less water over it than it floats in. It
leaves a kill it cannot get to within 10 seconds, the way round not counted.
One that hunts at the surface (the crocodile) goes down to a kill that sank, no
deeper than it must to eat, and one that walks climbs out to a kill ashore. `tools/water_hunt_plan.py` compiles it and
returns None for a hunt that does not swim. The great white shark's and orca's
`eat_kill` is their one-shot `attack`: a clip with no loop is eaten in bites,
each facing the kill, and it swims back between two where a bite's travel
carried it out of reach. One whose zones take in `deep` follows prey and kill
below the surface; a fish (`kinds`) loses no breath while it hunts, and the
orca breaks off a hunt or meal to breathe, in time for the way up. A pod of
orcas hunts by the wolves' `GroupHunt`: one joins the prey that a mate in sight
hunts, and all that were on it eat from the one kill (#385). One that was up
for air when the prey died gets no share. An orca returns
to its kill, but not to one too deep to reach on one breath, and leaves the
prey of a broken-off hunt for 30 seconds, as one it gave up. So strong prey far
down may outlast it: at 10 blocks a breath is not enough for a whole grey seal. The orca's
`sends = "noise"` is heard round its chase. The otter's and grey seal's finish
and meal are `eat_ground`, whose `hit` is where the muzzle first reaches the
food. A `carry` in a swim gait (the otter's) takes the kill straight through
the water to the nearest marked `to` place within the hunt's reach, up the shore
and on at its walk, and it eats there. On land it goes straight only over safe
ground (`StraightWay`), else by a path. Where it gets no further for 5 seconds
(provisional), as below a step too high to climb, it takes another place at
least 3 blocks from that one. With no such place, or after 30 seconds
(provisional) without getting there, it eats where it is. `returns` (crocodile,
great white shark) works as for a ground hunter, from the water. To a kill ashore
it walks as with one, and leaves it when lava or a drop lies between and no path
leads round. A kill on land is
shown as `food` and left to a heavier comer, a kill in the water only to
swimmers whose diet has carrion (the crocodile). The pike's `wait_and_strike` without a `source` lurks: it glides
to within its `strike_within` of prey, holds its `wait` clip still and, once
that clip is in its loop and the prey is that near, strikes, following no
further. It swallows what it kills (no `eat_kill`), which ends all its hunger
(provisional). A miss gives the hunt up, as does the end of its `hold`. Beside a hunt, a feed's `not prey_within` runs: with prey that
near it does not start to fish, and no hunt starts during a fishing bout. The
crocodile has no `feed`, so `swim_plan.py` compiles its `SwimRoutine` with
none. A plan's hunt comes out as
`WATER_HUNT`. `SwimDriver` ticks the hunt before its own choices, after a
threat, its breath and a rest under way, which break a hunt off; while a
hunt or meal is under way the hunt owns the animal. The lab's prey are its
own mobs, by `PreyProfiles`: each in the form it has, so a calf is prey with
its own mass, speed and defence.
`CrocodileGameTest` shows it taking a zebra at the water's edge. Its silent
`alert` (within its flee's 8 blocks, 10 threat-free seconds) gives it the
swimmers' recovery after a hit.

For a new library capability, start with a failing scenario. Keep shared
selection in `GroundPlan`, movement and action timing in `GroundRoutine`,
and plan validation and generation in `tools/ground_plan.py`. Use the
existing checker for the vocabulary and archetype merge. Add a negative
test naming the invalid key. Never add a species switch to the selector.
Sound playback is outside this first routine.

## High-priority follow-ups

- [x] [Perception, threats and defence](https://github.com/Illuminum2/BrutalVanilla/issues/263). Test interruption, alarm waking and recovery.
- [ ] Herd coordination and social behaviour. Check separation, regrouping and responses to signals. Regrouping by `follow_group` runs ([#327](https://github.com/Illuminum2/BrutalVanilla/issues/327)); group membership and signals do not.
- [ ] Seasonal interactions and rival fights. Exercise the bison plan's two-animal clash during the rut.
- [x] [Persistent drives](https://github.com/Illuminum2/BrutalVanilla/issues/353). Hunger, tiredness and the urge of the rut or to nest are saved with the animal.
- [ ] Environmental preferences. Check choices between suitable places.
- [x] Generate lab entities for compatible plans and test cattle on the server.

## AI issue batches

Use the [live queue](https://github.com/Illuminum2/BrutalVanilla/issues/375)
for priorities and coverage and the [claim rules](../../CONTRIBUTING.md#game-and-behaviour-work)
for independent components and integration.

Implement what the plan already says. For example, `any` needs at least
one matching condition and `state = "feeding"` identifies a feed. Test its trigger and
the hunger change. Ask about competing priorities only when the records
leave them open. See [questions and new issues](../../AGENTS.md#questions-and-new-issues).

In the lab, defer an unsupported optional behaviour by name and condition
when a working basic routine remains. Keep dependent responses together.
Preserve the plan and all gates. Report a missing required routine as
unsupported. Never count a deferred behaviour as demonstrated.

After adding a template, run `cd game && ./gradlew :lab:generateSpecies --rerun-tasks`.
Report newly supported species and remaining gaps together in the handoff.
Keep component tests separate from combined lab replays and human verdicts.

## Reproduce a decision

Use the built-in `routine` scene in the review panel or its
[setup](../../game/lab/src/main/resources/brutalvanilla/lab/scenes.json)
as an example. A controlled scene uses a fixed seed. `auto day` starts
hungry, `auto evening` hungry at night, `auto night` tired at night, `auto tired` tired by day,
`auto morning` rested, `auto idle` with a pastime due and `auto dusk` the same at dusk. `season autumn`
sets the season; without it the season is unknown, but for `auto live`, which
takes it from the calendar (`GroundSeason.at`, #385). These are
inputs. Every one is set at noon (6000 ticks), but `auto evening` and `auto night`
at midnight (18000); `auto live` follows the level's clock. Use `expect graze`, `expect sleep` or
`expect wallow` to check the actual action reaches its hold and any declared box height, and
`expect awake` to check the animal has stood up. A failed expectation
stops setup after 600 ticks. `"mob": "<id>"` in a scene names its animal,
the bison without one. `lab-review/decisions.jsonl` has every change of
`behaviour` and `reason` with its tick in the scene. Replay creates a
fresh animal.

`expect` needs the mob to have a clip of that name. `behaves <behaviour>`
waits for the routine's choice instead, so it also works for a mob without
a clip for it (the musk ox has none for `alert`). The built-in
`routine` scene uses the merged rest schedule. Unrestricted sleepers
get the full hold to wake by themselves. For a shorter test through
sleep onset, see [quick rounds](../lab-rounds.md). For explicit rest
hours see the [lab replays](../../game/lab/src/gametest/resources/brutalvanilla/lab/test/rest-hours-scenes.json).

For example, with `auto day` hunger starts at 0.8. Raising
`behaviours.graze.starts.hunger_above` above that should postpone
feeding. A unit test can compare choices at exactly the same inputs.
The in-game hunger drive continues to rise while the animal waits.

For threats, the `threat-*` scenes put a stand-in wolf ahead of the
animal (`threat 20`), walk it in or out (`approach 7`, `retreat 22`), let it
bite (`hit`) or take it away (`remove`). `neighbour 5` puts a sheep, which
is no threat. `behaves alert`, `expect warn` and `expect attack` wait for
each response, and `expect calm` waits until none runs. The `flee-*`
scenes do the same for an animal that runs: `python3 tools/lab.py scenes
--kind behaviour --mob donkey`.

`threat-wakes` and `flee-asleep` lay the animal down at its plan's rest
place and hour, then check that the wolf gets it up. The lab fits them to
the compiled plan: `behaves flee` becomes the name of the flee a wolf that
near starts, and a flight to a refuge gets the time of its stay. Both are
left out for a mob only a hit wakes (no `wake_above`), and `flee-asleep`
for one with no flee from a wolf (none, only from a heavier threat, or a warn
or defend that is more specific there, as the ostrich's).
