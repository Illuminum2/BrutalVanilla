# Climbers and carried young

How an animal of the crowns runs (`ClimbDriver`), how a parent carries its young, and how a ground animal climbs.

## Animals of the crowns

An animal that lives in the crowns of trees, the brown-throated sloth, has
`ClimbDriver` with `ClimbRoutine`. `TreeClimb` moves it, from block to
block at its `profile.moves.climb` speed and without gravity. On a level
step from one leaf or log top to the next it keeps its gravity and moves in
the ground gait nearest that speed: the squirrel runs, the bear walks and the
sloth crawls, there four times as fast as on the ground, as its plan has only
the climb's speed for its crown (provisional). Onto a leaf or log top one
block higher or lower beside it, it hops, in 10 ticks (provisional) and in
the same gait; two blocks it climbs. An animal faster on a trunk than on the
ground, as the sloth, does not hop and climbs one block too. A trunk is a
column of logs, two or more high, with free blocks or leaves beside it. One may
stand on roots above the ground: those in the kit's block tag `climbed_roots` carry
a climber as wood does, and it gets over them to the trunk and back to the ground by
the shortest way. An animal too heavy for the crown takes no trunk on roots. To a hunter
prey on such roots is not up a tree, as any animal gets onto them. The
animal goes straight up beside the trunk, through the leaves, and bends over the
edge onto the top of the trunk or of the leaves on it. It comes down as far out from the foot
as its body behind it is long, where there is room. Under something solid it holds on.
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
owner on #385); it does nothing else about the threat. Idle in its tree, it hangs (`hang`): it
climbs along the bark and the leaves to the underside of a log or leaves
([below](#along-undersides)), one of the eight nearest of its crown
(provisional), hangs there for the pastime's `hold` and climbs back up.
Finding no such place, it looks again after a minute (provisional). `tools/climb_plan.py`
names what is deferred. A reloaded animal that hung or was on a trunk or under
a branch holds on there and climbs back to its crown. One pushed half over the edge of
its crown is still in the tree and steps back. To see it, summon it on or beside a tree.

## On the bark

The climb clip is flat, and the game turns the animal. `TreeClimb` sets the
mob's `Surface` every step: the side its bark is on and the way it heads along
it. It is synched and saved, and stays while the animal hangs. On its feet and
in the air it has none. Nothing in it is about trunks alone: any face of a block
and any way along it can be a surface.

On the client `BodyTurn` turns the drawn body, so that its ground lies on the
block's border, whatever the width of the collision box, which stays upright
beside the log. The middle of the body is half its length above its feet. From
one surface to the next, on at the foot, off on the top and round on the
trunk, it eases for as long as the animal takes to climb its own length, 6 to
20 ticks. An animal first seen on a trunk is on it at once. The hit parts lie along
the surface as soon as it changes. What is drawn on the body, with a load or prey in
the mouth, turns with it, and so does a young one on its back. On a surface
the head does not turn to what the animal looks at, and its shadow stays
under the box.

An action plays on the bark as on the ground: a squirrel that watches from a
trunk grips it with its hind paws and leans out.

## Along undersides

An animal no longer than a block, as the sloth and the squirrel, also holds on
to the sides and the undersides of logs and leaves and moves along them, upside
down below. The bear is too long for these corners and only bends over the edge of
a top, up and down. A place on the way is a free
block and the side of it that is held (`TreeClimb.Place`), so one block in the
angle of trunk and branch is two places. A step goes one block along the same
face, over an inner corner to another side of the same block, or round an outer
corner, past the edge of the held block to its next face. `TreeClimb` searches
these places breadth first, 2048 at most, and only when an animal sets out: 1.3
ms for a crown 16 blocks wide. Down through leaves it only follows logs. Every
way to a hanging place and back holds on all along, and never leads through open
air. An animal already on its feet starts over the rim of its crown or from a
trunk.

At a corner the box goes round in the time of a step, and `BodyTurn` slides the
drawn body round: at an inner corner along an arc, and over an outer edge on its
underside. The edge of a top is such an edge, for every climber and every way over
one. The body lies down on its underside as the edge passes its head, turns while
the edge passes from its chest to its hips, touching them all the time, and rises
onto its paws once the hips are over; down from a top it does the same, after it has
turned to the edge. The legs keep their gait and reach further ahead or back as far
as it takes to get hold of the wood, the forelegs on the new face while the hind
legs still push on the old one. `Grip` works all this out from how far the edge
has passed, for every climber alike, and from the animal's own underside and legs, which
`tools/body_heights.py` (`grip`) measures on its model and `BodyShape` holds.
The corner takes as long as the animal takes to climb its own length, in flight at
the speed of its flight, and its legs run at the pace of the drawn body. The animal keeps the surface until the
drawn body lies there, and then stands on its feet. The hit parts turn at once, so they can be up to a block off the
drawn body during a corner.

Nobody pushes an animal off what it holds on to, as on a ladder, so two on the
same branch pass each other.

When the next block to hold on to is gone, the animal looks for a new way from
where it is. With nothing left to hold on to it falls. A hang ends early when its
branch is gone.

## Carried young

A young sloth (`care = "carried"`) rides on its parent (`CarriedYoung`), as the
game's own passenger, so the game moves, syncs and saves the two together. It
gets onto the nearest grown one of the form its plan `follows` that carries
nobody, from 2 blocks, and climbs over the crown to one within its wander's
`range`. One parent carries one young. On it the young has no will of its own:
it plays the feed and the sleep of its parent along with it, and either one stills its
own drive. It lies on its parent's back, on a trunk and under a branch as well,
where it is turned with the parent. While the parent hangs, belly up, it lies on
the belly: it climbs round the parent's side as the hang begins, and back as it ends. The parent acts as it
does without a young. With the parent dead or gone, the young holds
on to the tree where it is, climbs back to the crown and lives there by the
plan's own rules, until another parent is free. With no tree beside it, it
falls. One that grows up on its parent gets off in the same way. No plan gives the 2 blocks, the one young, the place or how it is fed:
all four are provisional. To see it, summon a sloth on a tree and one with
`{Form:"young"}` beside it.

## Ground animals that climb

The [movement trial](movement.md#branch-crossings) can add a two-block
leap between level logs on the same route as the ordinary climb. A walk
or hop ending at the takeoff log can put the feet there before the game
reports ground contact. With support still underfoot, the animal gives
gravity one tick to confirm contact. The jump still checks both logs
and the full path at launch. Turns during the trial share a limit of
15 degrees per tick, including when one step ends and the next begins.

A dodge can begin partway up a log. The animal keeps that height around
the trunk, allowing a full step to reach the edge and whole ticks on
each side of it. The next search for cover waits until it clears the
corner. This keeps the collision box outside the log. Check the drawn
paws separately in the client.

In the movement trial, the first step up a log can be visible for only
a tick before the trunk hides the hunter. While holding on, the climber
checks the hunter it remembers each tick, within ten blocks and subject
to the shorter sighting distance for stalking. A clear view of a climbing
pose counts even while the hunter's feet still report ground contact.
Behind cover the climber has only the last sighting.

A ground animal climbs by `GroundClimb`, compiled by `tools/ground_climb.py`, and moved by the same `TreeClimb`. It
climbs in the gait its climb names, and from a threat in the fastest gait of `profile.moves.climb`: the `scramble` of
the bear and the cats, the squirrel's one `climb`. A climb starts `after` its flee, from a threat within
`threat_within`, `tired_above` or `now_and_then`, each alone or with `place_within` a tree, `form_is` young, `time_is`,
idle and not `in_zone` tree. Any other start waits by its key. It goes to the foot of the nearest trunk within 16
blocks, from danger at its fastest ground gait. A flee `to` a tree runs to the nearest trunk that is nearer to it than
to the threat, and away as any other flee without one. It climbs from no threat that can climb too and weighs at most
four times as much (an estimate): that one would come after it, so a cat runs from an ocelot over the ground. Up there
it goes on once to the nearest place of the crown, within 4 blocks (provisional), from where it sees what it fled from.
An animal no longer than a block and at most half a block wide keeps its trunk between it and the danger on the way:
seen from below it goes level round the trunk to a side out of sight and on up, again each time the danger walks round,
and 4 blocks over it holds on there. It minds every danger within 10 blocks, also one its trunk hides: with no side out
of sight of them all, as between two hunters, it goes on up to its crown. It goes on to its crown 4 seconds after the
danger is dead or more than 10 blocks off, or after 40, also where two take turns as the nearest. In the crown it goes
to the far side as the danger walks round below, and through the branches to the next tree, where the crowns meet, from
one that climbs after it. It watches as its alert does (with a flight alone in its plan, as the lynx, its behaviour is `watch`), but neither flees, warns nor defends, and rests where it stands.
The format has no word for coming down. Provisionally it climbs down the nearest trunk when it is hungry, its rest place
is on the ground, its season to sleep has come or its parent is far off, and up again from a threat below. One whose
plan has no wander about the crown also comes down after a minute with nothing to do there (an estimate), so no cat
stays up. The red squirrel flees up a tree this way and climbs one when tired. The domestic cat, the ocelot and the lynx
flee up one too. By day the ocelot also rests up there, and now and then the lynx. An animal about to rest on the ground
asks such a `tired_above` start first, with a `now_and_then` beside it only once that has come up, whatever its hunger,
and sleeps where it is only with no trunk it can get to. With nothing to do up there it goes about the crown (`scamper`,
a wander at the climb's speed that stays in the tree) within its `range`.
The ground routine schedules the next walk after three to six seconds
of idle time. That delay also applies when a route ends early. Every one or two minutes that way goes [along
the underside](#along-undersides) of a branch instead, and on to the crown at once, for an animal no longer than a
block. The bear climbs one now and then; its young do so from a threat. One loaded on a trunk holds on and climbs up to
the crown. So does one that a branch over it stops on its way up: it climbs round it, and round it again where no side
of a trunk is free to come down by. With no way to the crown it holds on, and comes down once it senses no threat,
hungry or not. The climb clip plays while the animal has no gravity, and starts without a fade.

A climb with a `height`, as the lion's and the tiger's, is that of an animal too heavy for a crown. Grown, it only takes
a trunk it can get off onto wood at most that many blocks over the foot: a low fork or a level branch, never leaves. It
stays there, and goes neither on to the crown nor after prey in it. Its young climb as any other. Such a grown one does
not count as a climber for an animal it is after, which so is safe from it up a tree. The lion flees and now and then
rests by day on such wood; the grown tiger only flees onto it. The height is an estimate, as no source gives one.

An animal whose feet need more than one block stands along a narrow branch. As it arrives or is loaded it looks once for
the line, here or one block on, with something under both its ends (`TreeClimb.footing`), goes to the middle of that
block and turns along it. Until it leaves, idle, resting or warning, its body stays so and its head alone turns to what
it faces, as far as it can; once that is well behind it, it turns about. Where it may stand either way, or no line
carries it, nothing changes. A cat, an ocelot, a lynx and a squirrel fit on one block. A hunt up a tree skips this.

## A hunt up a tree

Every ground hunter with a climb follows prey that goes up a tree while it hunts it, whatever its `where` says of the
`tree` zone; it starts no hunt at prey that is up there already. It runs to the trunk nearest to its prey, within 5
blocks of that, climbs in its fastest climbing gait and strikes from its hold on the bark as on the ground. In the crown
it steps to the place nearest to its prey, within 6 blocks. One heavier than 2 kg keeps to the thick wood there: a log, or
leaves right beside one, so small prey is out of its reach at the end of a branch, and the way from crown to crown is
closed to it. It gives up with no trunk to take, after 3 seconds at rest up there without a place nearer to its prey, or once its prey has
been up a tree for 15 seconds of the hunt, climbs down the nearest trunk, and leaves that animal alone as after any
hunt. It comes down to its kill too, which fell. All these figures are estimates.

A climber hunted up its tree by one that climbs does not sit still at the top: it takes no look back from its trunk,
moves on each time the hunter has moved a block, to the place farthest from it and through crowns that meet into the next
tree. With no better place left and the hunter within 3 blocks it climbs down another trunk and runs. As long as a
climber is after it up there it neither feeds nor rests, and hungry or tired it does not come down past one within 10
blocks of its trunk.

A search in a tree reads each block once a tick and ends at 1,800 blocks, with the best it has found by then. The one
along the bark and the undersides, for a branch to hang under or a way back up to the crown, goes on at the next think
where it stopped if it has found nothing yet, up to 2,048 places in all; the animal stays where it is that long.
