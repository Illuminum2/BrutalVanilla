# Ground, water and changing mode

Which ground a walk may use, how a ground animal crosses water, and `change_mode`.

## Walkable ground

In the lab a walk keeps to grass at the animal's own height. Only one that
stands off the grass, as on a roost, may step one block down to it. A mod
whose land has slopes says in its `GroundSite` which ground is `walkable` and
how many blocks up or down a walk may lead (`strollHeight`). Food and places
are then found twice as far up and down as that. Its animals then
walk up as readily as down, and take a drop they could not climb back only
once nothing else is left for a while. One driven beyond its range walks back
towards it.

## Cross water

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

## Change mode

A ground plan's `change_mode` runs in the routine (`ChangeMode`, right
after the threats and a rut fight): one into a zone its path goes through
(`path_through`, the ibex and chamois onto a ledge) leaps there with its
`act` clip, and one into the `ground` `after` its `cross_water` (the polar
bear) shakes once it stands on dry ground. The walk goes on afterwards, and
any other `change_mode` is deferred by name (`tools/mode_plan.py`).
