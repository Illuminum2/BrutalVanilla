# Ground movement trial

A ground plan can try new movement on the same animal and in the same
world as its ordinary routine. The original plan chooses the task, gait,
clip and timing. `GroundRoutine` still owns that choice.

When a calm animal starts a stroll, it turns towards the next path
node by at most 15 degrees per server tick. It waits to step until
it can face the node. The same signal that holds the body along a
branch lets the client follow this turn before the feet move.
Compare body rotation and travel direction separately. Escape and
defence keep their own steering.
When a resting animal is free to look down, it lowers and raises
its head by at most two degrees per tick. The usual routine still
sets the time it spends looking down. A threat or a clip that
controls the head takes over the look.

## Select a trial

Add one optional table in `mobs/<id>/behaviour.toml`. For a grazing
clip whose mouth takes grass in front of the animal, use

```toml
[movement]
ground = true
ground_feeds = ["graze"]
```

For an animal that already climbs and can cross a gap between branches, use

```toml
[movement]
ground = true
leap = { span = 2.0, rise = 0.6, ticks = 8 }
```

Both extra keys are optional. A bare `ground = true` selects observation,
movement and completion checks. The checker requires a ground gait. The
compiler requires a working ground plan and writes `GroundMovement` on
its `GroundPlan.Wander`. The lab and any host using the generated plan
read the same options. Keep the behaviour, its conditions and the
animation in their usual places.

Set `BV_MOVEMENT=trial` in the environment of the server process, then
start a fresh process for the other arm. Leaving it unset or using
`legacy` keeps the ordinary routine. A plan with no table stays on the
ordinary routine in both arms. Unknown values fail at startup of the
ground routine. The [forward strike trial](threats.md#forward-strike-trial)
has its own switch, `BV_DEFENCE`. Keep it fixed for a movement
comparison. Use `BV_DEFENCE=trial` separately to test measured strike
contact. Neither switch sets the other.

## Inspect one animal

`GroundRoutine.progress()` and `LabAnimal.progress()` return a
`GroundProgress` snapshot for an active trial and `null` otherwise.
On the server record the game tick, seed, body form, position, yaw,
animation phase, goal and the snapshot before and after the event.

- `intent` and `started` identify the current task. A path change can
  keep the task. The reporting order gives a rider priority, distinguishes
  an escape through a tree from a calm climb, then reports threat
  responses, swimming, regrouping, a current action, searching or
  wandering. Actual choice still follows the plan's hunger, sleep,
  family and response conditions.
- `phase` locates the animal in the task. `owner` identifies the source
  of movement. A tree can own the one takeoff while Minecraft carries
  the animal in the air. When support is lost, the previous task stays
  visible with `GRAVITY` and `RECOVERY` until support or water returns.
- `previous`, `outcome` and `resolved` retain the last reported result,
  including a miss, refusal, interruption or loss of support. A result
  may belong to a prior attempt. Compare the times. `NONE` and tick
  `-1` mean there has been no result yet.
- `landing` is the proposed block at foot height. A proposal with
  `APPROACH` can still be refused. `AIRBORNE` marks the committed jump.
- `checks` counts the guard's probes during that game tick. Measure
  block reads, terrain and pathfinding costs separately. Only the
  availability of a chunk is reused within a tick. The small cache
  holds sixteen columns. A serving and a landing need live blocks.

Keep the usual save data. No path, sighting, proposed landing or
completed result is written by the trial. A gap in server ticks drops
the old route and sightings. A loaded animal may still show its saved
pose while its next decision checks its needs and the world again.
Creating the server routine refreshes a young animal's scaled dimensions.
Do this before the first living tick. Hosts with a later routine setup
need to call `refreshDimensions()` on restored scaled young before the
first server tick. Loading beside a trunk then tests the young eye
position against the bark.

## Feeds and rest

`ground_feeds` names distinct feeding **clips**. A clip must compile
and its measured low point must be ahead of the animal and within
0.15 blocks of the ground at full size. `FoodReach` uses the resulting
`BodyShape.Mouth.lowAhead()` at the current body scale. The site gives
the ground source with `GroundSite.underfoot` at the projected position.
The animal may turn or find a new stand on bare dirt. A short feeding
step needs food at its projected end. A solid block between the mouth
and the food prevents credit.

Ordinary [side and overhead feeds](feeding.md#where-its-mouth-gets)
use `GroundSite.foodAt`, a measured stand, facing and reach. The last
stride allows for coasting on ordinary ground, up to 0.12 blocks.
Arriving at the stand mid-stride cannot start a side or overhead bite
until the mouth faces and reaches the source. When choosing between
a last step to ground food and a turn to another feed, the reserved
stand needs dry support, room and a clear line to the ground food.
For a land bite beside or above it, check both flanks while facing
the food. Both routines avoid a wet stand. The trial also requires
ground within one block under each flank. Try a short step around
the same food before going farther. Recheck the stance and mouth
contact during the hold and before credit. If the bank floods or
gives way, abandon the bite. Allow a fresh approach if another stand
still works within the usual attempt limit.

A near-place condition shares the tick budget of the existing `PlaceSearch` mechanism.
It may take several ticks before a distant place is known. A remembered
place must still match when used. Verify the source again during a
hold and on the final bite. A missing source leaves hunger unsatisfied.
A sleeper or feeding animal that loses its support leaves the hold.
A low sleeper can wake before it has room to stand. Keep it in
`STILL` recovery after its pose ends until the standing box fits.
Test a roof put in place during rest, a nearby threat and clearance.
Look for a real warning or departure only after the roof opens.

The usual held pose still saves as `HeldAction`. A trial animal that
has released its rest but cannot stand can save an optional `LowRest`
compound. The [host factory](../../reference/java/kit.md#routines)
must identify the same ground plan. The saved type, form, looping
rest clip, standing height and resting height must match the current
body. Loading restores only the approved height. It plays no action
and awards no sleep, food or hit. Once the animal stands the extra
record disappears.

**Before switching off or rolling back**, let trapped animals stand
and save them in open space. A host without the hook, an older build,
the legacy switch or a changed body may ignore the record and load
the animal at full height inside the ceiling. Test this only on a
copy. An old save without the record cannot recover a lost posture.

A timed pastime such as caching is still a plan action. It creates no
new block inventory.

Test a single patch directly ahead and another under the feet. Look
for a turn or a real approach when only the latter is available. Replace
the food or close the line one tick before the last bite. Repeat at
young and adult sizes. Keep both a clear meal and a clear rest as
positive controls.

## Branch crossings

`leap` requires a compiled climb. The existing crown search prefers a
walk. It may add a cardinal crossing between two dry level logs with
centres two blocks apart. The intervening block must be clear. Leave
adjacent hops, bark movement, leaves and protected blocks to the
ordinary [climbing rules](climbers.md#ground-animals-that-climb).

The only supported `span` is 2. Heights are blocks above the log top.
Use whole server ticks. The rise ranges come from drag and gravity on
ordinary logs and leave room for the last footfall.

| `ticks` | `rise` in blocks |
|---|---|
| 8 | 0.56 to 0.63 |
| 9 | 0.72 to 0.79 |
| 10 | 0.91 to 0.98 |
| 11 | 1.12 to 1.19 |
| 12 | 1.35 to 1.42 |

Before takeoff the animal turns, rechecks both supports, checks the
swept body on each step and refuses a visible occupant of the landing.
Losing the launch log during the turn means a fall. The animal cannot
grab the distant trunk across the gap. A reload in flight forgets the
route and threat. Gravity keeps control until support or water returns.
It also refuses a jump closer to a recently seen danger within ten
blocks, even during a new calm choice. A wall, liquid, harmful block,
unsafe flight or insufficient simulation space can stop the attempt.
The check uses current gravity and the supporting block's friction.
Modified drag or friction attributes and discarded friction are outside
this trial.

`BranchLeap` solves for one push, capped at half a block horizontally
per tick. Minecraft then moves the body. Under normal gravity the
vertical speed loses 0.08 blocks per tick and is multiplied by 0.98.
The horizontal speed retains 0.91 each tick, multiplied on the first
step by the log's friction. Losing the landing must leave room to coast.
For a first step of 0.5 and friction 0.6 the entire unsupported horizontal
distance is about 3.53 blocks. The simulation check includes half the
body width and 0.05 blocks for error. This can rule out both outermost
columns at the edge of ticking terrain.

Once airborne, a removed landing or collision can still cause a fall
and ordinary damage. There is no corrective teleport, air steering or
second push. The checks cannot guarantee a safe landing after an outside
push or a change to the set of simulated chunks during flight.

Run clear and obstructed crossings with and without a threat. Remove
the goal during the turn, on the first airborne tick and just before
landing. Put an animal on the landing while the jumper turns. Check
for a refusal or a real fall, for recovery only on actual support, and
for no new chunk requests. Repeat near the simulation boundary and two
or more blocks farther in.

## Threats and tuning

Visible sightings feed `ThreatMemory` for escape on foot and in a tree.
It holds up to four observations for 80 ticks and uses a measured heading
for at most ten ticks. While hiding on bark, it can retain the last
seen positions through the existing 800 tick refuge. Waiting out of
sight can keep it there after the danger has gone. An attacker behind
cover may injure or alarm the
animal. A live position behind cover cannot supply the next aim. Compare
two runs with the same last sighting and opposite later movements behind
a solid wall. Also check that removing the wall restores sight. Recheck
safe footing on the original strike tick, including after knockback.
A veto can cost a hit. Watch for a later hit or a second window.

Treat the memory durations, the 0.15-block ground reach cutoff, the
0.05-block crossing tolerance, the approach turn and stall limits and
the horizontal push cap as provisional. Tune them against the clip on
each body size, actual displacements and support in a server replay.
Keep the checker and Java bounds together. A wider gap, a different
arc or an unsupported source belongs in a core change with an example
that fails on the previous build.

## Reproduce the checks

Run the checker and compiler for the selected plan, then the narrow
tests from the repository root. Start a fresh server for each setting.

```sh
python3 tools/behaviour_check.py check "$mob"
python3 tools/ground_plan.py "$mob"
python3 tools/run_tests.py test_ground_movement
(cd game && ./gradlew :lab:test --tests 'brutalvanilla.kit.BranchLeapTest')
(cd game && BV_MOVEMENT=legacy ./gradlew :lab:runGameTest -PgtFilter='*ground_meal_game_test*')
(cd game && BV_MOVEMENT=trial ./gradlew :lab:runGameTest -PgtFilter='*ground_meal_game_test*')
(cd game && BV_MOVEMENT=trial ./gradlew :lab:runGameTest -PgtFilter='*ground_crossing_game_test*')
(cd game && BV_MOVEMENT=trial ./gradlew :lab:runGameTest -PgtFilter='*ground_safety_game_test*')
(cd game && BV_DEFENCE=trial ./gradlew :lab:runGameTest -PgtFilter='*defence_visibility_game_test*')
```

The small fixtures isolate the failure. Also use the real generated
plan without forcing hunger, threat or action selection. Follow a day
into the next waking period and record the ordinary meals, rest, social
responses and travel. Preserve the seed, body form, inputs, event times
and both traces for any failure. A repeated fixed start checks a replay.
Use distinct starts to test variation.
