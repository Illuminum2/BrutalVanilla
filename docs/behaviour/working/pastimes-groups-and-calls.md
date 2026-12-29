# Pastimes, groups, calls and hibernation

What an idle animal does: pastimes, regrouping, calls, and the winter sleep.

## Pastimes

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
then, and never while a need to feed or rest waits. One hungry for its
hunt or digging, with nothing to start either on, still picks among the
pastimes that await prey: those whose `starts` names `hunger_above` and
those that end at a `prey_within`. Threats, feeding and rest come first;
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
So a hungry cat with no prey about walks in search and stops to listen in
turn, and prey that comes near ends the listening for the hunt.
A `sentry` runs as a pastime with its `watch` for the action (#385):
`none_running` holds while no member of its group in sight runs that
behaviour, so one at a time keeps the lookout, and `group_state` takes only
`feeding`. An animal alone keeps the lookout for itself unless its plan
asks for a feeding group. On watch it never lowers its head as other calm
animals do in turns, so it sees a hunter that stalks.

## Follow the group

A plan's `follow_group` regroups it. Once idle, before choosing a new
feed, rest or wander, it walks in the `move` gait towards the nearest
member it can see when that one is further than `group_beyond`, until a
member is within `keep_within`. It sees as far as its
`profile.senses.sight` range; with no member in sight it counts as alone
and stays. Once on its way it goes on to the last member it saw while a
dip or a tree hides them all, as long as that one is within that range.
When a path brings it no nearer, as across a cliff or a river,
it gives up and sees to its other needs for 30 seconds before it tries
again. For a minute after a flight it goes to the member nearest to the
middle of all within 64 blocks, seen or not, as two that fled together
would else be content with each other and the herd stay in parts
(`GroundRoutine.midst`). A member is, for now, any other animal of its species: the
format does not say how a group forms, so kin from another herd count
too. Once its group is further than 20 blocks, it goes in the plan's
`hurry` gait instead, and keeps to it until it is back. 20 is the owner's
number for every species. One that sees no further than that (the white
rhino) hurries only if its group can call it from there; else the compiler
names the `hurry` as deferred. A swimmer never hurries. A plan whose
`social.form` is `alone` keeps an inherited `follow_group` deferred. The
`burrower` archetype has none, as most burrowers forage alone; the marmot's
own plan has one, so one more than 10 blocks from its colony goes back to it.
With `keep_within`
equal to `group_beyond` (cattle, sheep), a wander step out again starts
another regrouping at once, so the `herd-regroup` scene shows a second,
short one ([#327](https://github.com/Illuminum2/BrutalVanilla/issues/327)).

## Places at a meal

Animals that eat of one kill or carcass stand round it (`MealPlace`): one
that comes within 5 blocks and finds its side taken goes round to the
nearest free side, and eats where it is if there is none.

## Calls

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

## Hibernate

A `hibernate` sleeps through its season at its place (marmot, bear). It
comes before any other choice: the animal walks to the nearest such
place in its wander's range, lies down and stays until the season has
passed, whatever its hunger. Only a hit wakes it, and once it has
recovered it goes back. With no place in reach it lives on as in any
season. As in its rest it is seen at the entrance, and an unknown season
starts nothing.
