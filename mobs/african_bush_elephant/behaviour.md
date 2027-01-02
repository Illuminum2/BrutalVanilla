# African bush elephant: behaviour

## Summary

- A huge, calm herd animal that feeds with its trunk all day, fans its ears to cool, and mock-charges a player who comes too close.
- Animations: walk, run; breathe and sway; graze and browse with the trunk, sleep, warn (the mock charge), attack; the gestures ear_flap and tail_swish.
- It reads from far by its size, the long trunk, the huge ears shaped like Africa and the white tusks.
- A warning usually comes first, ears spread wide, head high, trunk up. A rush can stop short or end in a real attack.
- Walk: a slow four-beat walk, about 1.5 blocks per second; it never trots or gallops, the run is a fast walk with no moment off the ground.

## Behaviour

These are design notes. See [In the game](#in-the-game) for the actions available in the trial.

- In the wild cows with their calves and bulls are in herds of their own,
  about one in three of bulls (estimate).
- The main model is the adult bull, with the largest tusks.
- Feeding is done by the trunk, not the head. On the ground it wraps
  the trunk round a tuft of grass, pulls (or loosens it with a kick of a
  front foot), knocks the soil off against a leg and puts it in the
  mouth: `graze`. The idea's `eat_ground` is the vocabulary's name for
  meat-eaters; a plant-eater grazes. At a tree the trunk reaches up and
  strips leaves and twigs: `browse`.
- Ears: fanned slowly forward and back to cool, both together, more in
  the heat (`ear_flap`, a new gesture). Spread wide and held, they are a
  threat.
- The mock charge (`warn`): ears spread, head up, trunk raised or swung,
  a few steps forward, a head shake, often a trumpet. It mostly ends
  there. A real charge is different: ears pinned back, trunk curled under,
  head low (`charge`, planned).
- Attack: the head drops and the tusks hook forward and up.
- Sleep: a wild elephant sleeps mostly standing and lies down on its side
  only every few nights, for an hour or so. `sleep` is that sleep, on the belly as the other large animals,
  since a standing sleep looks like standing. Which legs go down first is
  checked in footage in the animation stage.
- Drinking (the trunk sucks water and curls to the mouth, `drink`) and
  spraying water or dust over the back (`douse`) are new vocabulary
  names; planned.
- The tusks are fixed to the head; ears, trunk tip and tail follow the
  body late. Herding is the mod's AI. Blinking is a texture swap.

## In the game

The [plan](behaviour.toml) inherits the [bold grazer](../../style/archetypes.toml)
routine. The [ground trial](../../docs/behaviour/working/movement.md)
runs only with `BV_MOVEMENT=trial`.
`BV_DEFENCE=trial` separately selects the measured, planted
[adult strike](../../docs/behaviour/working/threats.md#forward-strike-trial).
Leave both unset to compare with the previous behaviour. Start a fresh
server for each setting. These are acceptance scenarios for the trial,
with 20 server ticks to the second. Run the
[elephant tests](../../game/lab/src/gametest/java/brutalvanilla/lab/test/AfricanBushElephantGameTest.java)
using the [Lab guide](../../docs/behaviour/working.md#run-chosen-gametests)
and filter `*african_bush_elephant_game_test*`.

Use copies of test worlds. Let a trapped elephant stand up in the
open and save before switching off the trial. A previous build can
[lose the lowered posture on load](../../docs/behaviour/working/movement.md#feeds-and-rest)
and place the animal inside the roof.

### A day in the herd

| Situation | What to look for | Interruption and recovery |
|---|---|---|
| Walking or waiting | A fed animal takes short walks at 1.5 blocks per second with pauses. On a slope its gait follows the distance it covers. | Close a path with a log. The animal stops or goes around with one route at a time. Watch for sliding in place, clipping and falls. |
| Grazing | Above 0.3 hunger the trunk can take grass at its lowest reach. On a meadow it can take a short step while feeding. It holds the feeding pose for 80–400 ticks. | Leave one grass block under the feet. It must turn or step into reach before receiving food. Remove the grass or block the reach just before completion. Hunger must stay up until a fresh valid meal. |
| Browsing | Above 0.3 hunger, with a tree within 12 blocks, approach reachable leaves, turn to them and raise the trunk. Test an adult at three blocks above the feet and a calf at one. | Move the leaves up to five blocks, remove the tree cue or put wood in the way. No meal from air or through the wood. Restore reachable food and look for another attempt. |
| Herd | Beyond 16 blocks an adult walks to a visible member within 24 blocks and settles within 12. Try cows together and bulls together. | Lose sight of the group, then meet it again. It should wait or walk around a wall. |
| Calf | Follow the birth parent if present. Otherwise prefer a cow within 24 blocks even when a bull is closer. Start past six blocks and regroup within three. | Offer grass within 16 blocks of the parent. Allow a short trip for food. Separate them first and check that following takes precedence over a distant meal. |
| Growing up | The authored 60 months reach the calendar cap of 64 days. A calf becomes an adult only when its standing box fits. | Reload just before growth under a low roof. It stays young until there is room, keeps its drives and stops following as a calf once grown. |
| Lying down | At night above 0.8 tiredness it lies down, lowering its box to 1.9 blocks at adult size. Rest holds for 1,200–6,000 ticks or until its rest time ends. | A close threat, alarm or blow can interrupt it. Keep a two-block ceiling over a waking adult, then reload. It must wait low without moving, warning or taking damage until there is room to stand. |

On live time, watch an unprompted dawn-to-dawn cycle. Look for more than
one meal, periods of walking and standing still, sleep at night and a
return to activity. Check that the body stays on the ground through steps
and turns. A stream bank should offer a way out. Mud, ice or a narrow gate
must never justify moving through a wall.

### Disturbance

| Situation | What to look for | Counterexample and recovery |
|---|---|---|
| Alert | A visible threat within 16 blocks or an alarm interrupts ordinary activity. It watches and settles once the danger has been absent for 200 ticks. | A sheep walking past should leave a meal uninterrupted. At rest an alarm gives fear 0.75. An unprovoked wolf seven blocks away is below the 0.6 wake threshold, four blocks away is above it. |
| Warning | Inside ten blocks it faces the threat and spreads its ears. Let the display hold for 60–160 ticks, followed by 80 ticks of lingering before a normal charge. | Withdraw during the display. The animal should stand down without a strike. A hit within the preceding 100 ticks can bypass the wait. |
| Bluff | With room to stop, each eligible charge has a 60% chance of being a bluff. Look for an approach that stops short. | Change the route during the approach. One attempt keeps its choice and a bluff does no damage. Another attempt needs a new response. |
| Defence | An adult can close at 5.2 blocks per second, plant its feet and hook with the tusks. The hit mark is at 0.55 seconds. Test a bull, cow and old bull. | Dodge clear, build a wall or remove support before contact. Expect no hit. Count one effect at most per valid contact, then recovery. Repeat in both tick orders and check each player's health separately. |
| Protecting young | Try a hunter targeting a calf near its mother. Protection can start immediately without a warning or bluff. | A lone calf can watch. Repeat with an adult so it can stand its ground. A calf can drive a wolf out of reach before its mother strikes. Count their effects separately. |

### Boundaries

- Grass and leaves supply food observations. A successful meal resets hunger once.
  It does not remove a block, strip bark, change a garden or establish regrowth.
  Fruit appears in the diet without a corresponding feeding action.
- A wild group draw separates bulls from cows and calves. Group following
  uses nearby members of the species. There is no permanent matriarch,
  defensive ring or rule for giving way at water.
- Calves can defend in a group. Their numeric boldness of 0.2 remains
  deferred. Only adults have measured tusks. There is no separate
  flee plan.
- Breathing and swaying are ambient. The ear fan and tail swish are
  gestures at intervals of 3–10 and 4–12 seconds. The fan does not measure
  temperature. Standing dozes have no distinct action. The nightly rule
  has no extra interval of several nights. Sounds are named cues.
- The dedicated charge, drink, douse and head-shake clips remain
  planned. Entering water does not count as drinking or bathing.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` rolls side to side; `head` nods a little; `trunk_*` swings like a pendulum; `ear_left`, `ear_right`, `tail` late |
| `run` | the rush after `warn` or to protect a calf | four legs faster in the walk's order; `head` up, ears out; `trunk_*` and `tail` late |
| `breathe` | always (ambient) | `body` widens and settles, slowly |
| `sway` | always (ambient) | `head` drifts to each side and nods; `trunk_*` tip swings |
| `ear_flap` | at random (gesture) | `ear_left`, `ear_right` fan forward and fall back |
| `tail_swish` | at random (gesture) | `tail` to one side and back |
| `graze` | at grass | `trunk_*` curls, pulls, knocks, curls to the mouth (the loop); `head` dips a little; `front_leg_right` kicks now and then |
| `browse` | at leaves above the ground | `head` up; `trunk_*` reaches up, pulls and strips, back to the mouth (the loop) |
| `warn` | player close | `ear_left`, `ear_right` spread; `head` up; `trunk_*` raised; `body` a step forward; head shake (the loop) |
| `attack` | the hit itself | `head` drops, then hooks up; `trunk_*` curls out of the way; ears late |
| `sleep` | resting | `body` sinks hind end first onto its belly, trunk out on the ground; slow breathing, an ear twitch (the loop); front up first |

The trunk is a chain of segments (`trunk_1` at the face to the tip), each
pivoting at its root so it can curl. Each ear is a front plate with a fan hinged
to its back edge (`ear_fan_right`, `ear_fan_left`) that follows it later.

## Gait

- Walk: hind foot, then the front foot of the same side (a
  lateral-sequence walk), about 1.5 blocks per second.
- Elephants never trot or gallop. Faster, the walk turns smoothly into a
  fast amble in the same order, the duty factor falling below 0.5 but
  never with all four feet off the ground; `run` is that, up to about
  6 blocks per second. There is no sharp switch; from about 2.5 blocks
  per second the run is used. As built: a stride of 3.28 blocks in
  0.63 s, the plan's 5.2 blocks per second (#253).
- Speeds and duty factors are estimates from published elephant gait
  studies, not exact.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.70 |
| `front_leg_left` | 0.22 | 0.70 |
| `hind_leg_right` | 0.50 | 0.70 |
| `front_leg_right` | 0.72 | 0.70 |

With the step: the body rolls over the planted side, the head nods
slightly after each front footfall, the trunk and tail swing late.

## Forms and coats

- Sexes: the cow is smaller, with thinner, shorter tusks and a more
  angular forehead: form `female`.
- Old: a bull's tusks grow all its life, long and heavy; the ears get
  torn, the temples sunken: form `old`.
- Season: no seasonal change: no coat.
- Morphs: all grey; no coat.
- Place: the skin takes the colour of the local soil (red, ochre) from
  dust bathing; that is a condition, not made for now.
- Juvenile at full size: no difference: no coat.
- Young: a calf is met in every herd, with a big head, short trunk, no
  visible tusks and a hairier skin: form `young`.
