# Lynx: behaviour

## Summary

- A shy, long-legged wild cat that sits still and watches, stalks low and pounces on small animals.
- First version: walk, idle (standing, watching), stalk and pounce; all four from the idea.
- Reads from far by the black ear tufts, the cheek ruff with its beard under the jaw, the stub tail with the black tip and the spotted coat; a compact, blocky cat of wolf size (owner's rework).
- Ears turn on their own and the tail tip flicks; blinking is a texture swap.
- Walk: a slow lateral four-beat walk, hind feet stepping into the front prints, about 25 degrees of leg swing.

## Behaviour

What the idea leaves open:

- The hind legs are longer than the front legs, so the back slopes
  slightly down to the shoulders; the head is carried at or just below
  the back line when walking.
- Sitting is the cat way: haunches on the ground, hind legs folded
  forward under the body, front legs straight, body tilted up. Ears turn
  independently towards sounds, the head turns slowly, the tail lies on
  the ground and twitches only at its tip.
- Stalk: body and head low, shoulders working, slow placed steps with
  a pause between them; the tail stays low and still.
- Pounce: a short crouch with the hind end wiggling, then both hind legs
  push off and the front legs reach forward with the paws spread. The
  game moves it; the animation is the crouch, the leap and the landing.
- The ruffs and tufts are fixed to the head and ears; no jaw part.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` shoulder roll; `head` steady; `ear_left`, `ear_right`, `tail` follow |
| `idle` | standing still | stands, feet planted; `head` looks around, tilts into the look, snaps towards a sound and listens; ears turn one at a time and settle; `tail` sways, its tip flicks; breathing |
| `stalk` | approaching prey | slow walk with the legs angled under the body so it sits lower (one box per leg, no knee); `head` low and forward; `tail` low |
| `pounce` | attacking prey | crouch, hind-end wiggle, leap: hind legs push, front legs reach; land; `tail` swings for balance; ears forward |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side), like all cats. Running: a trot at middle speed and a
  bounding gallop when chasing; both left out, since the game only walks
  it.
- Speeds: a lynx walks about 1 m/s and sprints about 15 m/s over a few
  bounds (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulders roll a little with each front foot, the
head stays level (a cat's head moves least of all), the tail swings
slightly and the ears stay still.

## Contributor decisions

- Note 2: about twice the idea's size (card 1.2 x 0.75 x 0.4 -> 2.4 x 1.2 x 0.6 blocks); replaced in the owner's rework (note 24) by wolf size, 1.35 x 1.25 x 0.5 blocks with the back at 13 texels like the wolf's, a little larger than a real lynx (shoulder 60-75 cm).
- Note 22: the idle lay down (sphinx) instead of sitting; replaced in the owner's rework (note 27) by a standing idle.
- Note 23: the snow coat's cheek ruff hangs a texel lower; since the rework a plane 6x1 under the beard in the group `coat_snow_ruff`, shown with the snow coat only.
- Note 25 (owner's rework): the back is level on four legs of one length, as the reference; a real lynx's rump stands a little higher on its longer hind legs.
