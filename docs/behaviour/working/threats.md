# Threats

How a ground animal senses a threat, alerts, warns, defends, flees or takes refuge, and what fear does to its sleep.

## Sensing, alert and alarm

Threats come before the routine. Every 10 ticks one sensing pass finds
the nearest threat in sight within the alert distance. A threat is a
player who can be hurt, or an entity type in the kit's tag
`brutalvanilla-kit:threats` (the wolf, as a stand-in until the food web
says who can take whom). A game may tag the kit's own animals too; one of
its own type is never a threat to an animal by being near or heavy
(`GroundRoutine.fears`, `OwnKindGameTest`), only by hitting it. Nor is
one it meets at a kill, while one of them comes to it or eats there
([the food signal](carrion-and-fishing.md)), nor a hunter that could not get at
it: one that takes no prey in the zone the animal is in, nor within 2 blocks of
it (provisional), and does not hunt it (`AnimatedMob.mayGetAt`,
`WaterHunterSeenGameTest`). So a deer grazes by an idle orca, but not at the
water's edge, and a seal far out does not mind a calm polar bear. Only land and
kinds of water count as zones here: in its burrow or up a tree an animal goes on
fearing what it fled from.

The responses are the plan's `alert`, `warn`, `defend` and `flee`. The alert watches a threat within `threat_within`, or answers a
neighbour's alarm, until it has been gone for `threat_gone`. A threat that has
come no nearer for that long ends it too (`Vigil`, #385): the animal goes about
its day, and watches again once the threat is 2 blocks nearer (provisional) or
an alarm is heard.

It does not get used to one that crowds it (`GroundRoutine.crowded`,
`CloseWatchGameTest`): awake, neither eating nor asleep, no player, warned off
by it, able to take it or heavier than it, and within its warning's distance or a third of the
distance it senses threats at, from where it notices a calm hunter at all. One that has an owner and neither
stalks nor charges it does not crowd it, so penned livestock feeds beside a tame wolf. Its
patience over, it walks off out of the way at its wander's pace, as from one
that warned it off, with its head up, and goes about its day from there; still too near,
it goes on. With no way that leads 2
blocks farther off it stays on guard and looks for one again after 3, 6 and then every 12 s
(provisional), from 3 again once the threat stands 2 blocks elsewhere. While a hunter has it as its prey the vigil does not end at all.
Ground animals only: fliers and swimmers that watch a threat flee it from close
by.

An animal turns its body to the threat before its alert's
clip, as before a warning. A clip that holds the body (an empty `with`) ends
once the threat has gone round further than the head turns, and the animal
faces it and starts the clip again.

With the slot `gather` in its alert (musk ox, bison) a herd first draws up
against a threat it sees. Each goes, in that gait, to its own place
(`HerdRing` in `:anim`, `HerdStand`): five grown ones or more within 16 blocks
stand in a ring, fewer in an arc of 60 degrees each towards the threat, the
young behind them in the middle. All keep their order about the middle, so no
ways cross, and reckon the same from where the others stand, looked at anew
every 2 s; nothing is told between them. Those past the front of the ring look
outward, the others at the threat. It goes there before it warns, but not with
the threat within 4 blocks. A charge goes before the way to the place, and where
no safe way leads there it stands where it is.

An alert sends one
alarm when it first senses a threat itself and never answers its own. A
heard alarm gives fear 0.75 and is not passed on. With `alarm.group = "flee"`
in its plan's `[reactions]` (sheep, marmot, walrus) an animal runs at once
from what the caller watches, with fear 1, and the rabbit, whose flee starts
on an `alarm`, from any animal's. With `alarm.group = "look"` (the badger) a
ground animal only glances at a caller of its kind. Other reactions to an
alarm are deferred by name.

## Warn and defend

A ground plan without an alert stays on what it has answered: after a warning or
a strike it goes on facing the threat while that is within the reach of its warn
or defend (`Threats.reach`), and keeps it in mind while in sight, whatever a
hunter does then. A threat that comes no nearer holds it for 10 s (`Vigil`, as
with an alert's `threat_gone`, and with the same walk out of the way of one that
crowds it); gone or farther off, it goes back to its life.

The
warning faces the threat first, then holds for `hold`. Once a warning has
run its hold, it is not repeated while the threat stays within its
distance. After `threat_stays` there, or within `hurt` of a hit, the mob
charges at the `defend` gait and strikes once. A `strike` that names the
same gait (the woolly rhinoceros's) is made on the run: it starts early
enough that its `hit` falls as the animal arrives, and there it stops. The
hit lands at the strike's `hit` mark, and another warning comes before the next charge.
A strike whose clip has no such mark is refused, unless the plan says
`harmless = true` (the skunk's spray, whose effect waits).

With `behind = true` (the horse's kick) the strike goes out behind. The
animal walks up like any other, stops within reach, turns its hindquarters
to the threat at the pace of any other turn, looking back at it, and only then strikes.
Its reach is measured from its middle back to the hooves, and the hit
lands only on what is behind its middle at the mark: a threat that has
got round to its front is missed. It turns no further once the strike has begun.
A kick that goes forward (the ostrich's) needs no `behind`. It stands for it, as the kick takes the
leg it runs on, so a wolf at a full run often gets past before the hit.

A charge that something stops goes on by a path round it, also while the threat is
out of sight. So does one with a deep drop, lava or the like on its straight way; with
no way round, the animal stays on its side and warns again. A swimmer charging on land
does not look for a way round. A ground hunter looks likewise before it pounces, bites or
takes its last steps to prey or a kill. On land a swimmer goes straight to its water, but by a
path round such ground; with no way round it stays ashore. The animal
gives up beyond `beyond`.

### Forward strike trial

The server reads `brutalvanilla.defence` once at startup. Its default,
`legacy`, keeps the behaviour above. With `observe` the same behaviour
runs and a second calculation predicts a heading, speed and time to
contact without steering or making choices. With `trial` an adult form
with a measured [forward strike](../plan-format/behaviours.md#behavioursname)
uses the following approach on land. The African bush elephant stops to
strike and the woolly rhinoceros strikes on the run. The white rhinoceros
keeps its usual charge in every mode.

The same warning and response rules choose a defence. Against another
mob the animal keeps its target and any bluff decision while finding
a way. It can plan while getting up. Movement waits for the hurried
action to end and the standing box to fit. Each leg and eye ray needs
loaded terrain where entities are ticking. The animal checks each step
and looks as far as the front edge of its intended stop. It checks again
when the target moves or braking would leave little time. An obstacle
can prompt a short detour. If the target has moved since the detour was
chosen, the animal checks again at the first turn for a clear approach
to the last sighting. The level admits up to eight detour searches per
tick. The animal can keep going to its last sighting for up to five
seconds.

On those approaches the elephant slows and plants its feet before
striking. The animal allows for extra sliding on ice and waits for a
step up or down to finish before committing to a run. The woolly
rhinoceros commits to a distance, can steer a little more and holds
its bearing for the last two ticks before contact.

A player can break off the trial approach by leaving sight, including
between decisions. The charge checks the next command and the ground
ahead of its head and feet, including room to coast. It rejects a turn
over 15 degrees in a tick, counting movement and facing together. Five
grounded ticks below 0.012 blocks per tick end an obstructed run. A
one-block ledge has until the next ordinary path decision, at most ten
ticks of stalling. An upward path still needs a safe heading before a
jump. These conservative limits can cost the animal a strike, especially
on a slope or just after knockback. A rejected approach spends the
opportunity for this alert. A fresh player response needs the plan's
quiet period with no threat or alarm. The [ground movement trial](movement.md)
is independent.

Against a player the ordinary response drives the charge, decides
whether to bluff and sets the strike and recovery times. It checks
that the corridor is ticking before using the usual direct route or
trying a path around an obstacle. A player behind the animal when
the strike would begin costs it that chance. It still brakes and
recovers on schedule. A second threat can draw its attention, but the
strike is lost for the remainder of that response. The original player
must still be a valid threat, visible and within
ordinary reach at the action's `hit` mark and again at the end of
that tick. Missing at the mark spends the attempt, even if the player
returns or the attacker lands a tick later. If the player's damage
protection would expire between the two checks the blow is withheld.

For both kinds of target the server waits for both bodies to finish
the tick of the mark. It checks the floor again under the attacker,
even if it just landed. A player teleport changes the connection's
teleport counter. For a moving attacker, the tick must start where the
previous sample ended. A server teleport resets that starting position.
A push during the tick can still carry the animal across a target.
A displacement over two blocks by either body cancels contact.

The trial treats paired tusks as one front. At commitment the animal
aims down by at most one block for a short target and allows up to one
block of ground height difference. A last-moment change of height can
leave that front. The server follows body yaw through the shortest turn
and uses the measured front at each end of the tick. A hit needs actual
overlap during that motion. A solid in the path from shoulder to tip
before or at first touch blocks the strike, even if the animal then
turns clear. An overlap at the start counts immediately. A wall behind
that target or a later obstruction cannot undo it.

The calculation assumes straight travel between the two recorded
positions and a linear change in the front's dimensions. A turn is
checked in smaller intervals. An unresolved graze can cost the animal
a hit. A contact calls the usual attack once. An interruption
loses the attempt. A save keeps the usual drives and held loops. Loading
starts a fresh decision.

Set `brutalvanilla.defence.trace=true` to log `DEFENCE|` events. Tracing
defaults to off. The equivalent environment variables are `BV_DEFENCE`
and `BV_DEFENCE_TRACE`. A Java property takes precedence over its
environment variable. Match the kit and animation library on both sides.

## Fear and waking

Fear rises with nearness (1 on a hit) and fades
in 10 seconds. What an animal charged of its own accord does not frighten
it by being near (`fear_above`), until that one hits it or a member of its
group, or is gone: the hippo that has bitten on land stands its ground or
charges again, where it would run for the water. A sleeper gets up by its `wake` once fear passes
`wake_above`, or when it is hit, and it does not lie down again while its
fear would wake it, even if it answers with nothing; without a
`wake_above` it sleeps on and only a hit counts. Woken by a hit, it does not choose rest
again until no threat was sensed for its alert's own `threat_gone`
within the alert's `threat_within`. Its attacker counts as a threat,
whatever it is, unless it is of its own type: that one goes on living beside
it. It may still feed and walk meanwhile (#385).
A flier's fear is that of what it last sensed, `1 - distance /` its alert's
`threat_within`, without the fading; with a `wake_above` it wakes to what it
counts as a threat and does not rest while one is that near
([fliers](fliers.md)).
A tied animal flees within the 5 blocks round its lead's holder that the
game leaves it (`TiedGameTest`).

## Deferred responses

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

## Flee beside warn or defend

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

### Turning in a flight

A flight goes on asking which response wins. Once that is the defence, as
for a boar hit while it runs from a near wolf, the animal turns and strikes,
and only then may run again. Until its strike a flight cannot take over
again, unless the threat goes beyond the defence's distance or another
threat comes. Where the flight wins the tie (a lone grey wolf, a tiger
before something heavier) a hit does not turn it. A flight into or
hidden in a refuge, by air or up a tree, is not broken off.

### Staying by the young

An animal whose `warn` or `defend` has an alternative with `with_young` and
`threat_within` (the wild sow within 8 blocks, the ostrich within 10) does
not leave its young when its `flee` starts farther off. It holds in between
(`Response.GUARD`, the behaviour `guard_young`): it takes a place 3 blocks
before the young one nearest the threat, faces the threat, falls back at
the young's pace while they run, and warns or defends once the threat is
near enough. If its flight sends an alarm, so does this. The 3 blocks are an
estimate.

### Driving hunters off the young

A grown one whose plan has a `defend` goes for a hunter that comes for a
young one of its group or bites it, at once: no warning, no bluff, and ahead of
its own flight (`GroundRoutine.raid`). The young one's parent does so from as
far as it senses a threat. Any other does only when its `defence` names
`group` and it is within 8 blocks of the young one. It sees a hunter that stalks
the young one from as near as one that stalks itself, and hears a bite like any
distress. It strikes again and again, also at a hunter that already eats, until
that one is more than 8 blocks from where the young one was, or 15 seconds after
it last went for one; then the hunter gets its meal. With no way to the
hunter it leaves it for 5 seconds. The numbers are provisional. A parent that can
defend does not run because its young one does. One whose plan only
flees runs with its young, and a player at a young one starts nothing by this
rule except by a blow. The young themselves do not take part
(`YoungRaidGameTest`).

## Hurrying out an action

A response hurries out the action it interrupts. An alert gives it 0.6 s,
so a grazer that only starts to watch does not snap its head up. This
number is provisional: no plan sets it. `warn`, `defend` and `flee` give
it 0.25 s, and so does a sleeper's wake, whose clip has its own longer
`least`. A hurry once given stands, so a response that follows an alert
waits for the rest of the 0.6 s.

## Flee

A solitary `flee` (the donkey) starts with a threat within
`threat_within` or within `hurt` of a hit, one flight per hit. An action
is hurried out first, so a sleeper gets up before it runs. It runs away in
the `move` gait until the threat is `distance` off or `time` has run,
whichever comes first, sends its signal as it starts, and then watches as
the alert does. Neither ends the flight while one that is after it comes on
(3 blocks a second or more towards it, within `distance`) or did in the last
2 seconds: it runs on from the nearest of those without a halt, also where it
fled another of the pack. Once it is spent (`Exertion`), distance and time
end it all the same. Nothing else limits a flight before one that comes on: animals give up a hunt by its time and
length, and every animal with a run tires, so only a player who keeps after one that does not could go on for ever,
unless it comes back out beside a hunter that waits at the edge. The
flight would start anew at once if it ended then. Deferred on foot are a flight to a tree by an animal
that does not climb, an `arrive` action without a refuge, and a start by any `signal` but `alarm`. An alert's `hold`
is checked but not played: watching ends with `ends.threat_gone`, and a
nearer threat is answered at once, however short the alert was. A flight is
not saved; after a reload the animal senses the threat afresh.

### Where to

`Escape` (`:anim`) chooses the place on the terrain and `EscapeRun` runs there. It scores 12 directions by 3 distances
up to 16 blocks: away from every threat in sight, from where it is and where it will be in a second; on with its own
bearing, so that it runs curves; with ways on from there, not into a dead end (a way on counts as far as it leads within
the next 16 blocks and the animal is there before a threat, so a corner of a plateau is one); out of water, out of
sight, and round a bush sooner than over it, as a hop costs its speed. What else counts follows from the animal:

- up to 10 kg it hides: it makes for tall plants, a bush or a gap too low for its hunter, comes to rest in the middle of
  that block and stays there still while no threat sees it or comes within 2.5 blocks, 30 seconds beyond its flight's
  time at most. Plants hide it only a block deep, with more of them on its hunter's side, so one plant or one row is no
  shelter; of the columns there it takes the one with plants on most sides;
- with its group it keeps to the open and to the group's way;
- with a refuge in the cliff zone it likes to go up, and from 300 kg on it avoids a climb;
- it makes for a place its hunter cannot get to by its own gait (`Footway.cutOff`: by no way, or by one of 12 blocks or
  more), stays there and faces it, until it is hurt or the hunter finds a way nearer than that. An animal of the cliff
  zone hops up two blocks where others get up one, so ledges are such places for it;
- with a refuge in water it runs into that.

It plans again when it nears the end of its way, is blocked, or its threat turns, gains on it or gets in its way, at
most twice a second, and at the end of a short way after 3 ticks, so that it does not stand there. One plan reads up to
about 1,700 blocks in a wood on a slope and 2,500 on a small plateau. The way there is laid straight over the ground
without a path search (`RunWay`), where both sides of its body pass the trunks as well; the game searches one only to a
shelter behind something and where the animal got stuck. With no place found it falls back on a point the game finds,
and looks again half a second later. A hider that runs at 5 blocks a second or more jinks, by 65 degrees to alternate sides, with its
hunter within 3.5 blocks.

A hunter that leaps, or breaks from its stalk into a run, tells its prey (`AnimatedMob.rushedBy`), which takes that in
for 5 to 10 ticks (`Reaction`) and then senses, whenever its next think is. The stalk itself tells nothing.

## Flee with the group

With `group_state = "fleeing"` in its starts (red deer, zebra) an animal
also flees when it sees a member of its group flee a threat that member
sensed itself (`HerdEscape`, the owner on #381). It runs from where the
member last sensed the danger, however far off it is itself, unless that
is already beyond its own `distance`. Such a flight sends no alarm and
starts no other. A threat or hit of its own replaces it. A sleeper sees
nothing: the alarm wakes it first. A member that runs within 8 blocks
is heard, seen or not. Its own young's flight does not count for a parent that
[drives hunters off them](#driving-hunters-off-the-young). The group runs as one (#385): each aims straight on
from the danger through the middle of the members within its sight and
closes up a little on the way. An animal with the danger between it and its
group, or with no way through there, runs its own way, and a refuge in
reach comes first.

## Refuge

With a refuge (`to` a burrow, den or cover, or `into` the cliff zone:
marmot, fennec, ibex, chamois) it runs to the nearest such place within
16 blocks that a whole path leads to and that is nearer to it than to the
danger (`GroundRefuge`). One path search takes in the 100 nearest at once
(`AimNavigation.toAny`): a body wider than a block cannot stand on every
block, as at the west and north edge of a pool. A `leave` action comes first. One
whose clip has marks for `leave` and `touch` (the chamois's leap) is a bound: it
plays over the first blocks of the way, at the running speed, from just before the
feet leave the ground until they touch it again, and goes over into the run. Any
other plays to its end where the animal stands. An `arrive` action comes as it gets
there (the beaver's `tail_slap`). It hides there for
its `stay`, whatever goes on outside, and its group no longer sees it
flee. If the threat is still close then, it hides again. A hit in the
refuge drives it out, and that flight goes to no refuge. With none in
reach it runs away as above and looks again every second. In the lab it
stays visible on the mark.

**From a hunter in the water.** An animal knows the zones that a hunter of the kit takes prey in (its diet's `where`). The
water is no refuge from one that takes prey there: the frog runs on from an otter, or swims to the nearest land. A
swimmer that walks (`flee.run` over 0) gets ashore from one that takes nothing on land, as the seal does from the orca
(`Shore`). It looks along 16 bearings over at most 24 blocks of water for a bank no more than a block high, and goes 4
blocks up it, out of reach from the water: to the nearest it reaches before the hunter, else to that where the hunter is
the least ahead. While it only watches a hunter that is after it, it sets out once its lead to that shore is down to half
a second, so the sooner the farther the shore is. It stays there until its flight ends, or until
something else that gets at it there comes near or it is hit: then it flees that, farther up the land
from a hunter of the water. One ashore that only its group shows such a hunter runs over land too. With no such shore it flees through the water as before.
In the water another takes over from the one it flees once it hits it, or is less than half as far off and can get at it
there, as an orca may be to a seal that a bear drove off the bank.

**Water as a refuge** (capybara, beaver, hippo, frog) is open to view, so there it does not hide (`OpenWater`). It swims on
until it is 12 blocks from its danger with 3 blocks of water on every side, as far as the water allows, then turns to
watch it and paddles a block or so every 2 to 6 s: back towards the danger once it is well clear of it, else, or where
that is too near the bank, any of four ways that keeps the distance. The 12 blocks shrink to 6 as its `stay` passes, so it comes back by
degrees. It looks every half second, at most some 330 blocks. Its head stays out: none of the four plans says that it dives. The distances are
provisional.
