# Lion: behaviour

## Summary

- A heavy, unhurried male lion that rests most of the day, patrols slowly and roars to hold its ground.
- Standing is its rest pose with `breathe` and `sway`; the ears flick and the tufted tail swishes as gestures.
- Reads from far by the mane round head and chest, the long low body and the dark tail tuft.
- Its own motions: the `roar`, the jaw dropping, and a two-paw `attack` from a short rush.
- Walk: a slow lateral four-beat cat walk, head low and level; run: a rotary gallop in short bursts.

## Behaviour

What the idea leaves open:

- The main model is the adult male; the lioness is the form `female`.
  The stalk and rush of the hunt are mostly hers in the wild; a male
  hunts too, so `stalk` and `pounce` are made for every form.
- The roar: head lowered and pushed forward, the belly pumping, the jaw
  opening wide in grunts at the end. Needs a `jaw` part under the head,
  visible at rest (the lynx and crocodile have one).
- The mane is its own group on the head (`mane`) so it lags a little
  behind fast head moves; on the chest it hangs from the body.
- A beard tuft, a hair plane under the chin, on the male and the old male
  (the contributor's request, after Ship); the lower jaw is a plane too (note 9).
- Resting: lions lie flat on their side for hours. `sleep` settles onto
  the belly, then rolls onto the side, legs out.
- Eating: crouched over the kill, tearing with sideways tugs of the head.
- No tail wag; the tail hangs in a low curve and only its tip moves.
- Blinking is a texture swap (`lion_blink`).
- Climbing: a poor climber, too heavy and with its weight too far forward;
  it is the shape of the tree that lets it up, and young lions do it more
  often ([Panthera](https://www.panthera.org/blog-post/wild-cats-101-why-do-lions-climb-trees)).
  Where it does, it lies on low, level branches of figs and umbrella
  acacias ([bdnews24](https://bdnews24.com/wildlife/why-dont-all-lions-climb-trees)).
  So a grown one only gets onto a log at most 4 blocks up, slowly, to
  rest by day now and then or from something heavier; a cub climbs on
  into the crown. Height, speeds and how often are estimates.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` shoulder roll; `head` level; `tail` swings a little, `mane` follows |
| `run` | chasing or fleeing | four legs; `body` flexes; `head` low and forward; ears back; `tail` streams |
| `breathe` | always (ambient) | `body` widens; `mane` rocks with it |
| `sway` | standing (ambient) | `head` drifts and nods, `mane` late |
| `ear_flick` | at random (gesture) | one ear |
| `tail_swish` | at random (gesture) | `tail`, the tip most |
| `roar` | at random, or a player near (action) | `head` low and forward, `jaw` open in pulses; `body` heaves; `mane` follows |
| `attack` | target in reach | a short rush, `body` up; both forelegs strike down; `head` bites, `jaw` open; ears back |
| `stalk` | approaching prey (a gait played by time) | four legs bent; `body` and `head` low, the head below the shoulders; `tail` low, the tip twitching |
| `pounce` | prey in reach after a stalk | crouch, hind legs tread (the loop); a rush and a leap, forelegs reaching; `tail` up as a counterweight |
| `eat_ground` | at food on the ground | front crouched; `head` tears sideways; `jaw` chews |
| `sleep` | resting | lies down, rolls onto its side (all legs, `body`, `head`, `tail`); slow breathing; gets up, stretches, yawns with the `jaw` |
| `climb` | on a tree trunk | `body` low and level, turned to the bark by the game; one leg after the other, splayed round the trunk, reaches ahead and grips; `head` a little up; `tail` straight out behind |
| `scramble` | on a tree trunk, from danger | as `climb`, both forelegs and then both hind legs in bounds; `ear_*` back |

## Gait

- Walking speed: lateral-sequence walk, like all cats. Running: a rotary
  gallop, short bursts only; lions seldom trot (from memory, not checked
  against footage). The trot is left out.
- Speeds: a lion walks about 1 to 1.4 m/s and sprints up to about
  15 m/s for a few hundred metres (general knowledge, not measured). The
  game sets its own speeds.
- The `run` gallop: hind feet down at 0.00 and 0.08, fore feet at 0.42
  (right) and 0.52 (left), each down 30 % of the cycle, swing 30; 2.39
  blocks per 0.28 s (8.5 blocks per second, the plan speed; re-timed in
  #253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the shoulder blades roll with each front foot, the head
stays low and level, the mane bounces a little late, the tail sways.

## Forms and coats

- Sexes: the male has the mane and a heavier body. Made: `female`.
- Old: the mane darkens and fills with age, scars on the face. Made:
  `old` (the idea's).
- Season: no seasonal coat change in the savanna. Not made.
- Morph: white lions (leucistic, Timbavati), rare. Made: `pale` (note 1).
- Place: Asiatic lions (Gir) have a sparser mane and a belly fold;
  Kalahari males have black manes. Not made unless asked: the old form
  already carries a dark mane.
- Full-sized young: young males (2 to 3 years) have a short, scruffy
  mane (the side reference); that is body, not colour. Not made.
- Young: cubs, seen with the pride, have their own proportions and faint
  rosette spots. Made: `young` (the idea's).
