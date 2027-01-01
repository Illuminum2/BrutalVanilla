# Three-banded armadillo: behaviour

## Summary

- A small domed armadillo that tiptoes on its front claw tips through dry scrub, nosing and digging for ants and termites.
- Its point is the roll: against a threat it shuts into a closed ball, head and tail plugging the gap, peeks out, then unrolls.
- Standing is breathing and a small sway with a sniff now and then; it also digs, licks up insects from the ground and sleeps rolled up.
- Reads from far by the high shell of two big shields with three bands between them, the narrow plated head and the small round ears.
- Walk: a quick four-beat walk in short steps on the front claw tips; hurrying, a fast scurrying trot (`run`), never a bound.

## Behaviour

What the idea leaves open, or the real animal does differently:

- The shell is two rigid shields (shoulder and hip) joined by three
  movable bands. So `body` is the bands, with `shell_front` and
  `shell_rear` as child parts hinged at the bands: rolling up turns
  the shields down round the belly, which is how the real animal closes.
- In the ball the head shield and tail shield fit side by side and plug
  the opening; the legs fold inside. This is the only armadillo that
  closes fully. Box parts cannot make a sphere: the model's ball is the
  shell set on the ground, the shields slid a texel under the bands and
  tipped in 10 degrees, the head and tail drawn in behind them.
- It does not dig burrows (it uses others' or rests in scrub); `dig` is
  shallow scraping at a termite mound or the soil with the front claws.
- Eating is licking ants and termites off the ground with a long tongue
  (`eat_ground`, the head down and working; no tongue part).
- The game turns the head to look and the ears to a sound; real ears
  barely flick, so no `ear_flick`.
- Size: twice life (note 2), about 0.6 x 0.38 x 0.38 blocks; the real
  animal is about 0.25 m head and body and 0.15 m high, so it stays
  smaller than our marmot (real 0.5 m).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs, short quick steps; `body` small roll; `head` low, small nod; `tail` follows |
| `run` | fleeing | four legs fast, diagonal pairs; `body` bobs; `head` level; `tail` follows |
| `breathe` | always (ambient) | `body` swells and settles a little |
| `sway` | always (ambient) | `head`: a small drift to each side and a nod |
| `sniff` | now and then (gesture) | `head` lifts a little and nods quickly, nose working |
| `roll_up` | threatened, a player running near | legs fold in; `shell_front`, `shell_rear` turn down round the belly; `head` and `tail` tuck into the gap; held shut and still (the loop); a peek (`head` out a texel), then unrolls and stands |
| `dig` | foraging | `body` tipped nose-down; `front_leg_left`/`front_leg_right` scrape in turn (the loop); `head` low |
| `eat_ground` | food on the ground | `head` down, small quick licking nods (the loop); `body` tipped a little |
| `sleep` | at night | settles and rolls into the loose ball; asleep: slow breathing (the loop); unrolls, a stretch, a shake of the head |

## Gait

- Walking speed: a lateral-sequence four-beat walk in short quick steps,
  the front feet on the tips of the long middle claws, the hind feet flat.
  Hurrying (`run`): a fast trot on diagonals, short steps at a high rate;
  it does not bound; the legs swing 32 degrees each way, a 0.57 block
  stride about 3 times a second, the plan's 1.7 blocks/s (#253). Unsure: I found no measured footfall study, so the
  walk's order is the common small-mammal one, not observed.
- Speeds: not measured for this species; a guess of walk below about
  1 block/s, run above. The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the high shell rolls a little towards each planted front
foot, the head nods small and low, the short tail follows late.

## Forms and coats

- Sex: males and females look alike; no form.
- Age: the young is born with a soft, pale, leathery shell that hardens
  in weeks, a larger head and a shorter snout: `young`, as the idea says.
- Colour: one coat across its range (yellow-brown shell, darker skin);
  no colour morphs or seasonal change known. No coats.
- The southern three-banded armadillo (Tolypeutes matacus) is a species
  of its own and would be a mob of its own, not a coat.
