# Home, rest and time of day

How far an animal goes from its home, when it sleeps and wakes, and the four phases of the day.

## Home and range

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
its drop (`strollHeight`, [walkable ground](ground-and-water.md#walkable-ground)) is none of them.

## Rest and waking

A ledge lost before the sleep starts gets the animal up.
Lost later it sleeps on, as no plan says otherwise. An animal that falls
or is pushed more than a step below where it lay down gets up as its
plan's `wake` says, so `hurry` cuts the sleep clip short (#385). A
bird sleeps on its roost off the ground. It walks to one it can reach on
foot; with none, one whose plan has a flight flies up to the nearest
(`AirEscape.toRoost`), in the gait of that flight and no further in a
straight line than its `distance` allows, so a chicken only gets to one
beside it. It looks every 5 seconds, at most 16 blocks across, at the tops
of the trees only (provisional), near its home and its group, for one with
room for its body, a clear way and nobody on it. A roost 1 to 5 blocks
above it and at most 8 across is too steep for a flight: a bird that is no
soarer flutters up to it in one short, hard beaten arc (`FlutterUp`; the reach
is an estimate). It goes for no place another is on its way to. It flies only while its
rest comes before its food and stays up as long, so it does not go back and
forth; then it flies down to the ground near by, or walks down from a low
roost. A ledge is still only walked to.

A plan's rest with `or_ground = true` makes do without its place: after it
set out for one, or found none, three times (provisional, 10 to 20 seconds)
it lies down on the ground where it is. It tries again the next time rest is
due. The chicken, the capercaillie, the herring gull, the chamois and ibex, the wild boar, the
armadillo, the rabbit and the skunk have it: they also lie up in the open.
The swimmers' own routine does not know it (the otter waits for its holt).
The other birds with a roost or a ledge, the animals that sleep in a den or
burrow of their own and those that sleep at the water stay up without their
place.

A rest starts tired at the plan's time of day or, when the plan
says `any`, tired or at that time; it then ends when neither holds (#385).
Such a plan may ask for less tiredness at that time than at others (the
lion and tiger: above 0.6 at any time, above 0.3 by day).
While that time lasts, a rest it wants comes before hunger, even on its food.
So it does on the way to its rest place: it stops for no food there unless it finds no way to one.
A meal under way is not cut short for it; that takes being as tired as
hungry. A rest with no time of day always goes by the stronger drive.

## Time of day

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
swims (`GroundWaterWander`): at its hours the animal walks to the nearest water it can get to
and swims about there, else its reason says none is near; outside them, or
when rest with a place in reach (or `or_ground`) or a due feed comes first, it
swims to land.
One that also starts `in_zone` water, as the gull's `float`, never goes to
water for it, but swims about in water it got into. A plan without a
`cross_water` swims to land in that wander's gait.
