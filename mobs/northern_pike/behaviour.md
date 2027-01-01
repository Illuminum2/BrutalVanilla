# Pike: behaviour

## Summary

- A long green ambush hunter that hangs still among weeds and strikes at smaller fish in one burst.
- Animations: swim; standing is the ambients breathe (the gill beat) and sway (fins sculling); a fin flick; lurk (dead still in ambush) and attack (an S-bend, then a burst with the jaw open).
- Reads from far by its length, the flat duck-bill snout and the back and belly fins set far back by the tail.
- Pectoral and pelvic fins scull while it hangs; the jaw pumps gently as it breathes.
- Walk: a slow body-and-tail wave when cruising; the attack is one strong beat, not a faster swim.

## Behaviour

What the idea leaves open, or the real pike does differently:

- The body bends in two parts: `body` (with the head) and `tail` (the
  rear third, carrying the back and belly fins), then `tail_fin`. A pike
  swims with its rear half; the front stays steady, so the head barely
  yaws.
- While hanging still it holds its place with the pectoral and pelvic
  fins and small ripples of the back and belly fins; the tail is still.
- Before a strike it slowly bends into an S, then unbends in one beat.
  The jaw opens during the burst and closes at the end. The jaw is a
  part of its own, visible at rest, so nothing pops out.
- Breathing: the gill beat, one in 2 s; the head widens a little and the
  jaw opens a hair with it; no gill part.
- No blinking: fish have no eyelids.
- On land it flops like vanilla fish (the game's own behaviour, no new
  animation).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `swim` | moving | `body` slight yaw, `head` turned against it; `tail` and `tail_fin` wave, late; `fin_left`, `fin_right` fold back; `fin_top`, `fin_bottom` follow. Claims the tail fin and the paired fins |
| `breathe` | always (ambient) | `head` widens up to 3 %, one beat in 2 s; `jaw` opens up to 3 degrees with it |
| `sway` | always (ambient), quiet while it swims | `fin_left`, `fin_right`, `pelvic_fin_left`, `pelvic_fin_right` scull out of phase; `fin_top`, `fin_bottom` and `tail_fin` drift 3 to 4 degrees; one cycle in 3 s |
| `fin_flick` | now and then (gesture) | one pectoral fin flicks out 25 degrees and back |
| `lurk` | prey in sight, before `attack` | paired fins drawn in and held, one slow drift of the pectorals (the loop); `tail` cocked 5 degrees. Claims the paired fins and the tail |
| `attack` | attacking | `body`, `tail` S-bend (anticipation), then one hard beat while the game carries it forward half a block; `jaw` opens and snaps shut (the hit); `head` turns into the bend. Claims body, tail and head; the fins stay the swim's |

## Gait

- Cruising: a sub-carangiform swim, the wave growing from the middle of
  the body to the tail; about one tail beat per second (estimate, real
  pike cruise around 0.3 m/s). The game sets its own speed.
- Clip timing: one full beat takes 0.65 s, chosen by eye at the plan's 3.4
  blocks per second (#253): it carries the pike 1.3 of its 1.75-block
  length. The 0.36 s that 0.7 lengths would take looked frantic.
- Attack: a fast start, one S-bend and a single beat; real pike reach
  several metres per second in a fraction of a second (general
  knowledge, not measured).
- A fish has no legs, so the phase table gives the wave instead:

| part | phase (0-1) | share of the swing |
|---|---|---|
| `body` | 0.00 | 0.2 |
| `tail` | 0.15 | 0.6 |
| `tail_fin` | 0.30 | 1.0 |

With the beat: the pectoral fins stay folded, the back and belly fins
trail the tail slightly.
