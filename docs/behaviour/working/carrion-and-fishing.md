# Carrion, the food signal and fishing

How an animal finds and shares a carcass, and how a heron, a pike or a bear fishes.

## Carrion

A ground plan may also have a carrion feed (`GroundPlan.Carrion`, #450):
a `feed` whose source is `carrion`, with its `hunger_above`,
`carcass_within` (without one, only a carcass where it stands) and zones.
It counts as one more feed after the others in plan order, and may be a
plan's only feed, as the spotted hyena's is. Its site reports the
carcasses in reach (`GroundSite.carcasses`, none by default; a site also
reports the bodies no hunter keeps, `Carcass.free`, so that a flier and a
ground scavenger find them alike),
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

## The food signal

An animal at its kill sends `food` (`FoodSignal`, #385) for as long as it
is there. A hungry animal with a carrion feed that sees it within the
signal's range answers by its plan's `[reactions.food]`, else by the
signal: `come_if_heavier` goes only to a kill where it is heavier than all
that are at it, `come` (the spotted hyena) to any. It walks there past its
own `carcass_within`, in the wander's gait when its feed names none (polar
bear), and before any hunt of its own, which would take the one at the kill
for prey. Within 4 blocks (provisional, no plan gives a distance) the lighter
ones leave the kill for good and walk off, and the kill is the comer's.
A ground scavenger comes within that distance before circling for a free
side, so it can claim the food while the lighter animal still holds it.
Beside a heavier one it eats too and drives nobody off. As long as one
comes to the other's kill or eats there, or has the kill the other left
it, neither is a threat to the other by the tag (`FoodSignal.between`); a
stalk, a charge or a hit counts as ever, and one that stays away fears the
one at the kill as anywhere else. The masses are
those the plans give each form, so a cub leaves a kill that its mother would
take. A kill in the water draws only swimmers: a hungry crocodile
with no prey near comes to another's by the same rules. The other water
hunters have no carrion in their diet. A comer at a carcass whose hunter
is gone eats it up ([the carcass](hunting.md#the-carcass)).
Carrion in a diet with no feed on it draws nobody. Any other food in a
`[[diet]]` that no behaviour eats, such as the ibex's `browse`, only
describes the animal, and stays that way (owner).

## Wait and strike

A `wait_and_strike` feed on `water_catch` (heron, northern pike) has
`StrikeFeed`, compiled by `tools/strike_plan.py`, and `StrikeDriver`,
which finds water with that catch in its zones and runs it on a walker or
a swimmer. The heron runs it in its ground routine as its only feed. It
starts between two actions, and a stronger wish to rest ends it until it
strikes. It stands on the bank beside water that would wet its belly and
strikes into it from there, and wades only where the water is
[thin enough](swimmers.md#depth-of-the-zones) (`Wading`). There it also
preens, rests and wanders as on land. Hungry elsewhere, it flies to the
nearest bank or shallows it finds
(`fly_to_water`, on [`AirEscape`](threat-answers.md#short-flights)). Its hunt for live prey is in [hunting](hunting.md#strike-at-prey-beside-a-feed).

## The bear's fishing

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

The bear's height makes its shallows water one block deep at most, and its
`pounce` waits with the head held high, so nose, eyes and back stay out. One
that waits standing in the water takes its catch in its mouth (drawn as a
salmon, as the water gives no species), walks by a path to the nearest dry
place and plays the `finish` there, facing as it arrived. With no way to
one, or none in time, it eats where it is.
