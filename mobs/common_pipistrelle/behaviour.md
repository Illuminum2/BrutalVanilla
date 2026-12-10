# Common pipistrelle: behaviour

## Summary

- A tiny brown bat that hangs upside down from a ceiling by day and flits about in fast, jerky loops at dusk.
- Flight (`fly`) is quick, deep wing beats with sudden turns; it drops from the ceiling into flight (`take_off`) and swings up to grip it again (`land`).
- Reads from far by the big rounded ears, the dark face and the dark wing skin against the brown fur.
- At rest it hangs wrapped in its folded wings (`sleep`), breathing, now and then flicking an ear.
- Walk: a slow, clumsy crawl on wrists and feet, a lateral sequence, about 0.2 blocks per second.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- Hanging is the roost, not the rest pose: the model's rest pose is the
  bat on the ground, wings folded, as the crawl needs. `land` ends hanging
  under the ceiling (the body turned half a turn about the feet), `sleep`
  holds that hang (its loop section), and `take_off` starts from it:
  the feet let go, the bat falls head first and opens its wings.
- The real wing beat is about 10-15 a second (Wikipedia, Bat flight),
  far too fast to read at 20 frames a second; slowed here to 4 a second,
  still the fastest beat of the pack's flyers.
- It hunts insects in flight and eats them on the wing; it does not eat
  on the ground or sitting. None of the four eating clips fits, so none
  is made (the rig's eating wish stays a warning).
- Pipistrelles roost in tight clusters but each one hangs alone; nothing
  to model.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `fly` | in the air | `wing_right`, `wing_left` beat deeply, `wing_tip_right`, `wing_tip_left` fold on the upstroke; `body` rises and dips; `leg_right`, `leg_left` trail; `ear_right`, `ear_left` lie back |
| `walk` | crawling on the ground | `wing_right`, `wing_left` (the wrists) and `leg_right`, `leg_left` step; `body` rolls; `head` bobs |
| `breathe` | always, on top | `body` widens a little, one breath in 0.6 s |
| `take_off` | a player near the roost, or dusk | from the hang: feet let go, `body` falls and turns head down to level, wings open into the first beats |
| `land` | reaching the ceiling | wings brake, `body` swings up and over, the feet grip; ends hanging |
| `sleep` | hanging, by day | hanging: wings wrap round the body, `head` tucks; slow breathing (the loop section); waking: head up, wings loosen |
| `ear_flick` | at random, on top | `ear_right` or `ear_left` flicks back and returns |

## Gait

- Crawl: a lateral-sequence walk on the wrists (the folded wings) and the
  hind feet, about 0.2 blocks per second (an estimate; bats crawl slowly
  and rarely). There is no faster ground gait: when hurried it flies.
  Flight about 4-6 m/s, so the game's flying speed.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `leg_left` | 0.00 | 0.75 |
| `wing_left` | 0.25 | 0.75 |
| `leg_right` | 0.50 | 0.75 |
| `wing_right` | 0.75 | 0.75 |

With the step the body rolls toward the planted wrist and the head bobs a
little; unsure how much, bats crawl too seldom to be well filmed.

## Forms and coats

- Sexes look alike (females a little larger): no forms.
- Pups are pink and naked, stay in the roost and are not seen flying: no
  `young`.
- Fur colour varies only slightly between individuals and seasons: no
  coats. The soprano pipistrelle, a close lookalike, is a species of its
  own and would be a mob idea of its own.
