# Great white shark: behaviour

## Summary

- A big lone hunter that cruises slowly and stiffly, circles what interests it and rushes from below with the jaws open.
- Animations: swim (the slow cruise), breathe (gills and mouth), charge (the rush), attack (the bite) and warn (a hunched threat display).
- Reads from far by its torpedo body, tall dorsal fin, crescent tail and the sharp grey-over-white line.
- The front of the body stays stiff; only the rear third and the tail sweep, the pectoral fins held out like wings.
- Walk: a slow cruise of about one block per second with one tail sweep in two seconds; the charge is a fast, wide-beat burst.

## Behaviour

What the idea leaves open, or the real shark does differently:

- It never hangs still: a white shark breathes by swimming (ram
  ventilation), so it has no `sway` and no resting pose in water. The
  game keeps it moving.
- The body bends in two parts: `body` (with the head, first dorsal and
  pectorals) and `tail` (the rear third with the second dorsal, the
  small anal and pelvic fins), then `tail_fin`. A lamnid swims with the
  tail; the head barely yaws.
- Pectoral fins are stiff and do not scull or flick; they tilt down to
  turn, rise or brake.
- The bite: the snout lifts, the lower jaw drops, the upper jaw pushes
  forward, then the jaws snap and the head shakes side to side. Needs
  `head` and `jaw` as parts, the jaw visible at rest.
- The threat display (documented in white sharks at seal colonies):
  back hunched, pectorals dropped, a slow gape; then it turns away.
- Breaching out of the water after seals is real but regional; left for
  later.
- No blinking: sharks have no moving lids in this view (the eye rolls
  back in the bite; too small to show).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `swim` | moving (the idea's cruise) | `tail` and `tail_fin` sweep, late; `body` a little yaw; `fin_right`, `fin_left` held out, small tilt. Claims tail, tail fin and pectorals |
| `breathe` | always (ambient) | `head` widens a hair at the gills, `jaw` opens up to 4 degrees, one beat in 2 s |
| `charge` | rushing at prey | `tail`, `tail_fin` wide fast beats; `fin_right`, `fin_left` swept back; `jaw` opening towards the end. Claims body, tail, tail fin, pectorals |
| `attack` | the bite | `head` lifts, `jaw` drops and snaps (the hit), then `head` and `body` shake side to side twice |
| `warn` | a rival or a player close | `body` hunched (head and tail down), `fin_right`, `fin_left` dropped, `jaw` slowly open, then back |

## Gait

- Cruise: about 0.9 m/s, so about 0.9 blocks per second, with roughly
  one tail sweep (left and right) in 2 s (estimate from tagging studies;
  unsure to a factor of 1.5).
- Charge: bursts of several metres per second over a short distance
  (often quoted 10 m/s; not well measured); tail beats about three
  times as often and twice as wide.
- Clip timing: as a visual trial (#253), one full charge beat carries the
  shark 0.7 of its 4.37-block length: 0.44 s a beat at the plan's charge of
  6.9 blocks per second, 2.3 beats a second. The cruise keeps its 2 s.
- No legs; the phase table gives the wave:

| part | phase (0-1) | share of the swing |
|---|---|---|
| `body` | 0.00 | 0.15 |
| `tail` | 0.15 | 0.6 |
| `tail_fin` | 0.30 | 1.0 |

With the beat: the dorsal fin rides with `body`, the pectorals stay out,
the head yaws against the tail by a degree or two.

## Forms and coats

- Sexes: alike; females grow larger, which is size alone. None.
- Old: no visible change beyond scars. None.
- Season, morph, place, juvenile colour: none known; the colour line
  varies a little between animals. None.
- Young: pups are born at about 1.5 m and look like small adults; the
  game scales the adult. None.
