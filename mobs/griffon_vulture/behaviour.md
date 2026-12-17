# Griffon vulture: behaviour

## Summary

- A huge sandy-brown vulture that stands hunched on cliff ledges, the white head sunk into its pale ruff, and soars for hours on still, finger-tipped wings.
- In the air it soars (`glide`) and flaps heavily (`fly`), takes off with a hopping run-up and lands with braking strokes; on the ground it walks, eats, squabbles (`warn`), suns its spread wings (`bask`) and sleeps.
- Reads from far by the long bare white neck that stretches out of the ruff, the broad dark-edged wings and the short dark tail.
- The neck is its main moving part: pulled in at rest, thrust forward and deep into a carcass when feeding or threatening.
- Walk: a slow rolling stride on alternating feet; hurrying at a carcass, two-footed hops with half-open wings.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The neck is a part of its own (`neck`): withdrawn into the ruff when
  standing, stretched long when eating, threatening or waking.
- Take-off from flat ground is hard for a 6-11 kg bird: a run of hops
  with heavy beats; from a ledge it simply drops into the air. The clip
  is the run-up.
- Flapping is rare and slow; it soars on thermals and changes between
  `fly` and `glide` (the game decides). The real beat is about 2-3 a
  second (unsure); slowed to read as heavy.
- Squabbling at a carcass is `warn`: neck low and forward, wings half
  raised, tail cocked, a hop at the rival, beak open. No real attack on
  players, so no `attack`.
- Standing it gets `breathe` and `sway` on top, and a texture-swap blink.
  The head turns are the game's look.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving on the ground | `leg_right`, `leg_left`; `body` rolls and dips; `neck`, `head` steady; `tail` follows |
| `breathe` | always, on top | `body` widens; `neck`, `head` ride on it |
| `sway` | standing | `neck` and `head` drift and nod a little |
| `glide` | soaring | `wing_right`, `wing_left` held, `wing_tip_right`, `wing_tip_left` flex; `tail` tilts; `body` banks; legs tucked |
| `fly` | climbing or hurrying in the air | wings beat deeply, wing tips fold on the upstroke; `body` rises and sinks |
| `take_off` | leaving the ground | `body` crouches; legs hop twice; wings beat down hard; `neck` forward |
| `land` | coming down | `body` rears, legs forward, wings brake twice, then fold |
| `eat_ground` | at a carcass | `body` tips forward, `neck` thrusts down, `head` tugs (the loop), swallows head up; wings half open |
| `warn` | a rival at food | `neck` low and forward, wings half raised, `tail` up, `body` hops forward, beak open; back |
| `bask` | standing, in sun | wings open wide and held (the loop), `wing_tip_right`, `wing_tip_left` spread, `tail` fanned; fold |
| `sleep` | at rest, perched | `body` settles, `neck` sinks into the ruff, the bill on the chest; breathing (the loop); `neck` stretches up, wings arch, shake |

## Gait

- Walk: alternating steps, slow and rolling. Hurrying at a carcass:
  two-footed hops with half-open wings (`run`, planned). Ground speeds
  are not documented; the game sets them.
- The walk's timing: a stride of 0.37 blocks in 0.86 s, about 1.2 strides
  a second at the plan's 0.43 blocks/s (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.65 |
| `leg_right` | 0.50 | 0.65 |

With the step: the body rolls over the planted foot and dips at each
footfall, the neck and head hold steady against the sway (unsure how
much), the tail swings late and small.

## Forms and coats

- Sexes: look alike. No form.
- Old: no visible sign of age once adult. No form.
- Season: no seasonal plumage. No coat.
- Morphs: adults vary a little from pale sandy to warmer brown, no clear morphs. No coat.
- Place: the South Asian birds (*G. f. fulvescens*) are a little more rufous; too small a difference. No coat.
- Juvenile: yes, for 5-7 years: darker, more rufous-brown, streaked, with a brown ruff of long pointed feathers and a dark bill. The coat `juvenile`.
- Young: the downy chick stays on the nest ledge for about four months and leaves it full-sized in juvenile plumage. No form.
