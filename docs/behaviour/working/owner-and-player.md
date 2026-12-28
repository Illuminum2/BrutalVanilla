# Owners and the player

How a ground animal answers a player: tempting, owning, the shoulder, greeting, riding, a chest, dye.

## Tempt with an item

A plan's `[owner] tempt` draws a ground animal after a player within 10
blocks, in sight, who holds one of its items in either hand (`Tempt`). It
walks up at its wander's speed, stops about 2.5 blocks short and looks at
them, out of a feed or a pastime but not out of its sleep; threats, alarms
and water come first. A player holding its food is no threat to it, however
far off, unless they hit it in the last 5 seconds. A swimmer follows in
the water, up the bank and on land, but ends a meal or a rest first.

## Owner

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

## Shoulder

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

## Greet

With `greet` in its plan (the cat's rub) it greets its owner once each time
they are together again, idle and within 3 blocks. With `defends_owner` (the
wolf) it turns on what hurt its owner within 16 blocks as on what hurt one of
its pack, also where it would run for its own sake, but not while told to sit.

## Ride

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

## Carry a chest

With `carry = ["chest"]` (the donkey) a grown one with an owner takes a chest
from any player's hand. Its owner alone opens it by sneaking and using the
animal, within reach: the game's two-row chest menu, 18 slots (provisional).
The chest is its body equipment; it and its contents are saved with it and drop
when it dies, and one with a chest does not despawn. It can still be saddled
and ridden. There is no chest model yet, so the chest cannot be seen.

## Dye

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
