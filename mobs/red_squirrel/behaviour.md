# Red squirrel: behaviour

## Summary

- A small, quick tree squirrel that hops about the forest floor, sits up to look around and nibbles food held in its front paws.
- First version: walk, idle, eat, run, bury and climb; the idea's four plus burying food and climbing.
- Update 1: sleep; then the animations in layers: the idle became the ambient `breathe`, the
  action `alert` and the gestures `ear_flick` and `tail_swish`; the old variants became the
  coats `dark` and `winter`.
- Reads from far by the big bushy tail standing up behind in an S, the tufted ears and the upright sitting pose.
- The tail flicks in waves and lags the body in every hop; the ears twitch.
- Walk: slow half-bound hops (both hind feet together, the front feet just apart); the run is a long full bound.

## Behaviour

What the idea leaves open, or the real animal does differently:

- On the ground a red squirrel almost never walks leg by leg; even
  foraging it moves in short hops, pausing between them. The game's
  walk is these hops.
- Sitting up: the body pitches up onto the hind legs, the front paws
  are held against the chest, the tail stands up against the back.
- The alarm flick is the tail jerked up and out in quick waves; the
  game plays it as the gesture `tail_swish`, on top of what the
  squirrel is doing. Sitting up to watch, ending in a stamp of a front
  foot, is the action `alert`; the game turns the head to look.
- Standing it holds still and moves in jerks: a fast breath, an ear
  twitching now and then, the tail flicking; no slow sway of the head.
- Eating: sits up, turns the food in both paws and strips it with
  short quick bites (fast small head nods). The paws are empty in the
  model; the game may draw a held item there later.
- Ear tufts are long only in the winter coat; the main model keeps
  short ones painted on the ear's tip, as they make the animal readable
  at this size. The winter coat adds the long tufts as parts of its own.
- Burying: scrapes a shallow hole with quick alternating front paws,
  pushes the food in with the snout, then pats the soil down.
- Sleeping: curled up in a low ball on its belly, the nose tucked down
  to the paws, the tail over back, ears and head like a blanket; on
  waking it stretches long before it moves off.
- Climbing: the game moves it along the trunk, up and head first down,
  and turns the whole animal to the bark; the animation is flat as a gait
  of the ground, legs spread and gripping in short bursts, tail straight
  out behind. Between six and seven quick strides a second (duty 0.4, the old footfall
  order); a gripping paw slides 3.4 texels back along the body, so it
  holds still on the bark at 3.5 blocks per second, the plan's climb (#253). The game plays the climb by time, so
  the paws match the bark only at that speed.
  Now and then it scampers along the underside of a branch the same way, upside down.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` arcs and pitches with each hop; `head` steadies; `tail`, `tail_mid`, `tail_tip`, ears follow late |
| `run` | fleeing a player | full bound on the legs; `body` stretches and bunches; `tail` streams out behind |
| `climb` | on a tree trunk | `body` low and level; legs spread, gripping in bursts; `tail` straight out behind |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 0.8 s |
| `eat_held` | foraging | `body` sits up; front legs at the mouth, turning; `head` quick bites (the loop); down again |
| `bury` | burying food | `body` pitched forward; front legs scrape in turn, `head` pushes the food in, the paws pat it down (the loop); `tail` up |
| `alert` | a noise, a threat nearby | `body` sits up on the hind legs and holds still (the loop); down again; `front_leg_right` stamps |
| `sleep` | night, resting | legs draw together; `body` sinks onto its belly; `head` tucks to the paws, ears laid back; the tail folds over back and head; asleep, slow breathing, `tail_tip` twitches (the loop); unfolds, looks round, stands up, stretches front low, a shake and a tail flick |
| `ear_flick` | at random (gesture) | one ear twitches back and out |
| `tail_swish` | at random (gesture) | `tail`, `tail_mid`, `tail_tip` jerk up in quick waves, the alarm flick |

## Gait

- Walking speed: a half-bound, short hops with a pause feel; the hind
  feet land together, ahead of where the front feet were. Running: a
  full bound with a flight phase. Speeds are general knowledge, not
  measured: hopping about 1 m/s, the dash up to about 5 m/s. The game
  sets its own speeds. The dash: each foot down 20 % of the cycle, a
  bound of 1.41 blocks, 3 bounds a second at the plan's 4.3
  blocks/s (#253), the head level against the body's rocking.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `front_leg_left` | 0.00 | 0.45 |
| `front_leg_right` | 0.08 | 0.45 |
| `hind_leg_left` | 0.55 | 0.40 |
| `hind_leg_right` | 0.55 | 0.40 |

The duty factors are a guess for slow hops (below 0.5: a hop has a
moment with few feet down). With the step: the back arches as the hind
feet come forward and stretches as the front feet reach, the head stays
nearly level, the tail rolls through the hop half a beat late.

## Playing the plan

The `climber` archetype supplies the feed, climb and rest templates. The
generated plan runs in the ground routine, including its tree movement,
needs, threat response and juvenile follow rule. `BV_MOVEMENT=trial` selects
the shared movement trial at launch. Leave it unset for the comparison.
Both runs use the same clips, thresholds and diet.

| Action | What to look for | Interruption, recovery and failure checks |
|---|---|---|
| Idle and wander | On quiet ground the squirrel pauses between half-bounds at 0.5 blocks/s, wandering within 24 blocks of home. | A closer need or a threat can take over. When it passes, look for a fresh choice. Running into a wall, repeatedly starting the same blocked walk and stepping into an unseen drop all fail. |
| Feed | Above 0.3 hunger it seeks seeds on the ground or in a tree. The feet stop and it sits up for `eat_held`. The hold lasts 80–400 ticks. | Take away the food before the last bite. It must leave the pose hungry and be able to try again. A complete meal clears hunger once. The repeated sound marks give no extra meals. |
| Feed nuts | Fruit, including nuts, uses the same pose and hunger threshold, only in autumn. Seeds come first if both are eligible at the same place. | Show fruit alone in summer, then in autumn. Check the source and hunger change. The same pose on seeds proves nothing about fruit. |
| Cache | In autumn, when hunger is below 0.3, a cache can come due about every two minutes. On the ground it plays one 56-tick scrape and pat, then moves on. | A nearby threat interrupts the dig. Check that the animal can move again. No nutrition, block edit, placed item or persistent food store comes from this gesture. |
| Alert | A visible threat within 24 blocks or an alarm can make it sit up and watch. It steps down after losing the threat for 200 ticks or answers danger within 12. | Try a sheep, two different hidden paths after the same sighting and a fresh sighting. It must be possible to surprise it. A moving, unseen target must not steer the animal. |
| Flee | Within 12 blocks on the ground it bounds at up to 4.3 blocks/s towards a safer trunk, or flees across ground. Its stay at the foot is 20–40 ticks. | Block the first path, add a second threat, then remove both. Check actual distance, a new escape or a safe stop and eventual calm. It has no attack. |
| Climb and descend | After flight, near a trunk within two blocks under close threat, or when calm and above 0.5 tiredness, it can climb at 3.5 blocks/s. It can hide round the trunk, continue up, then climb down hungry. | Remove bark, block the turn or reload on the trunk. Paws must meet a real face. When no hold remains it must fall and recover from where it lands. No frozen grip. |
| Scamper | With nothing pressing, it explores up to 12 blocks around its crown, including occasional trips under a branch. | Disturb it on a branch. Check that every grip has support and the animal can regain the top. A grounded gait across the top is expected. |
| Gap in a crown | In the trial, an adult or kit can cross one empty block between two level, dry log tops. The centres are two blocks apart. The trial targets a rise of 0.6 blocks in eight ticks. | Interrupt before launch and again in flight. A lost landing, blocked arc or visible occupant on the destination must veto takeoff. Try moving a collared wolf onto the landing. The escape must not jump at the wolf. The possible flight without its landing must stay in ticking terrain. In flight, watch the real fall or catch, then recovery. No snap to a missing log, invented support or broken hedge. |
| Sleep and wake | Above 0.6 tiredness at night it prefers a reachable tree. Without one it can curl up on the ground. A normal hold lasts 1,200–6,000 ticks. At dawn it stretches and resumes its day. | Hit a sleeping squirrel or remove its support. Watch the exit and check the remaining tiredness. A passer-by alone has no explicit wake threshold. |
| Follow parent | A kit separated by over six blocks walks towards a visible adult and closes to about three. Its size is about 79% of an adult's. The nine-month childhood is 48 live days on the lab calendar. | Remove the adult and restore it. Check an actual reunion, continued feeding and a fresh decision after growing up. Following along a parent's crown route is still deferred. |

The ear and tail gestures run on their own schedules. Breathing and coats
are presentation. The named sounds are placeholders. The plan keeps five
wishes visible. `find_cache` needs a stored place and winter retrieval,
`drey` a nest, `alarm_tail_flick` a gesture tied to a signal and
`held_food` a visible item in the paws. The wish named `head_first_down`
describes crown jumps. The short trial crossing covers only level log
tops. A last-moment loss still permits real fall damage. There is no
separate launch, reach or miss clip. Check bark contact
and the turn in a side view before judging the pose.

### Replays

From the repository root, run the three
[review scenes](../../game/lab/src/gametest/resources/brutalvanilla/lab/test/red-squirrel-scenes.json)
with the lab. They set needs and time to show the action. The
[registration tests](../../game/lab/src/gametest/java/brutalvanilla/lab/test/RedSquirrelGameTest.java)
also check the meal, soil, kit, a lost branch during flight and a wolf
taking the landing before launch. Run the existing climb, escape and
reload cases with them. Repeat both commands with `BV_MOVEMENT=trial` in
the environment.

```sh
python3 tools/lab.py run game/lab/src/gametest/resources/brutalvanilla/lab/test/red-squirrel-scenes.json --verbose
(cd game && ./gradlew :lab:runGameTest -PgtFilter='*squirrel*')
```

For a daily replay, leave the drives and clock alone for 24,000 ticks.
Include a trunk, a branch, grass and both food sources. Count hunger
resets, completed burials, rest, waking and movement after each interruption.
Record the starting season, heading, seed and form. A clip appearing once
cannot establish that the animal ate, slept through a hold or landed.
