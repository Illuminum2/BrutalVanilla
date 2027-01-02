# Feeding

What a feed eats and where, the lab's coloured marks, food in water, and which of several feeds, rests and wanders runs.

## Food, places and the lab's marks

A feed eats its plan's `source` (`GroundFood`), and a rest with `at`
starts only at that place (`GroundRestPlace`). Both judge what
`GroundSite` reports at the animal's feet. The kit knows the grass block
only. The lab adds marks: a green carpet stands for browse, a red one
for fruit, a yellow one for roots, a black one for insects, an orange
one for seeds, a gray one for a ledge, a blue one for cover, a brown one
for a burrow, a white one for a den and a purple one, on logs one block
above the grass, for a roost, and a light gray one for the foot of a tree. Leaves count as browse and logs as wood for an
animal whose mouth gets to them. They are stand-ins and settle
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

## Where its mouth gets

An animal eats with its mouth at its food (`FoodReach`). How high and how far
ahead that is comes from the clip it feeds or eats its kill with: `tools/body_heights.py` (`eating`)
measures the mouth over the clip's loop and the generator writes it into
`BodyShape` (`Mouth`), scaled with the body, so nothing is set per species. A
site says what food a single block is (`GroundSite.foodAt`) and what the
animal has under it (`underfoot`).

A [ground feed named in the movement trial](movement.md#feeds-and-rest)
takes its source at the measured mouth. Other feeds follow these rules.

- **Under it**, the ground it stands on: it grazes at once, with no turn or step.
- **In front, beside or overhead**, a trunk, a plant or leaves: it stands so
  that its mouth is in the plant or on the side of the solid block, from the
  side it comes from if there is room, and turns to it before the clip starts:
  "turns to its wood". At a berry bush its body may touch the thorns, which
  hurt only what moves in them ([What harms](terrain.md#what-harms)). It needs dry ground, room for its body and nothing
  solid between mouth and food. When a flank would hang over water, it
  tries another stand around the same food before turning to face it.
  The movement trial checks both flanks on each held bite. Flooding
  either side interrupts the meal without satisfying hunger.
- **Out of reach**, a shrub far below the lowest point of the mouth or leaves
  over its highest: no food to it with that clip. A plan gives an animal a
  second reach by a second feed on the same source with another clip: the
  dromedary's `browse` takes leaves two blocks up and its `browse_low`
  (`graze`) the dead bush at its feet.

A search reads about 10,900 blocks where nothing is found, and some 1,100 more
for each layer over two that the mouth gets to (one for an elephant, two or
three for a giraffe). It tries to stand at no more than 24 blocks. Food eaten
in or on the water and what a climber eats in its tree go by the feet as before.

## Food in water and shallows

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

## Several feeds, rests and wanders

Of several feeds the routine takes, among those whose
hunger threshold is passed and whose source is here, the one with the
highest threshold, the first in plan order among equals; with none it
does not feed (#375). That holds where it stands. When it has to walk, distance
counts too: it leaves that feed's food for another's less than half as far
away, unless it is within 8 blocks (`GroundRoutine.worthTheWay`). A step or
two from the food it went to, it finishes that approach before turning or
stepping to another feed, as long as its chosen food is still available.
A bite already within reach can still start immediately.
Only the food of the feed it chose ends its bout.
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
