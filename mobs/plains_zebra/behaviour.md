# Plains zebra: behaviour

## Summary

- A wary savanna herd grazer: a stallion's harem and its foals, heads high, that freezes and stares when a player nears and bolts as a herd when they keep coming.
- It reads by broad black-and-white stripes over body, legs and a stiff upright mane, a stocky barrel on short legs, a black muzzle and a tufted tail.
- Animations: `walk`, `run` (the herd's bolt), `graze`, `alert`, `sleep`; standing is the rest pose with `breathe` and `sway`, and `ear_flick` and `tail_swish` on top.
- The game turns the head and the ears; ears flick, the tail swishes, the barrel breathes, and head and mane follow each step late.
- Walk: a four-beat lateral-sequence walk up to about 1.5 blocks per second; the bolt is a gallop of up to about 15 blocks per second in a burst.

## Behaviour

Only what the idea leaves open, or the real animal does differently:

- The herd is one stallion with several mares and their foals of the year; young stallions graze in bachelor groups nearby, and the two often feed beside wildebeest. The stallion walks behind or beside his mares and turns to face a threat.
- Wariness comes before the bolt: head up, ears forward, standing still and staring, and several herd members take turns watching while the rest graze. `alert` is that freeze with a snort; the mob runs only when the player keeps coming or comes close.
- Grazing fills most of the day and the herd keeps stepping on while it eats, so `graze` moves only the neck and head and lets `walk` carry the legs.
- Defence is a bite and a two-legged kick with the hind hooves, no horns or antlers; the kick is planned as `attack`, not made yet.
- Zebras mostly doze standing up in short bouts, one hind hoof rested and the head low, and lie down only for a few minutes; `sleep` is the standing doze rather than the folded-legs pose of a deer.
- The stripes are the animal's own and differ by population: broad with faint shadow stripes between them in the south, narrower and more numerous in the north. That is a cline in the pattern, not a change of colour.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving slowly, or grazing on the move | four legs; `body` bob and slight roll; `neck`, `head` and `mane` nod; `ear_left`, `ear_right` and `tail` follow late |
| `run` | fleeing, or bolting with the herd | four legs in a gallop; `body` stretches and gathers; `neck` and `head` stretched forward and low; `tail` up and streaming; ears back |
| `graze` | standing or walking on grass, at random | `neck` and `head` down to the grass; a pull every second, `jaw` chewing (the loop); up again |
| `breathe` | always (ambient) | `body` widens and narrows, one breath in 1.75 s |
| `sway` | always (ambient) | `head` drifts a little to each side and nods |
| `ear_flick` | at random, every 3 to 10 s | one ear flicks back and out |
| `tail_swish` | at random, every 4 to 12 s | `tail` swishes to one side and back |
| `alert` | a player near, while standing | `neck` and `head` up; `ear_left`, `ear_right` forward; `tail` up; still and listening (the loop); then relaxes or bolts |
| `sleep` | night, or resting while the herd stands | head low, one hind hoof rested on its toe, ears drooping; slow breathing (the loop); wakes with a shake of the head and body; startled, the head just comes up in 0.6 s |

## Gait

- Walk: a four-beat lateral-sequence walk, each hind foot landing about
  a quarter cycle before the front foot of the same side, up to about
  1.5 blocks per second; the herd grazes while it walks.
- Trot: diagonal pairs, for covering ground between walk and bolt
  (planned; a real zebra trots readily).
- Run: a transverse gallop from about 4 blocks per second, up to about
  15 blocks per second in a burst (a real plains zebra reaches 55 to
  65 km/h), the left hind leading as in the walk. Speeds are general
  knowledge, not measurements; the game sets its own. The bolt: each
  foot down 25 % of the cycle, a stride of 3.6 blocks in 0.4 s, 2.5
  strides a second at the plan's 9 blocks/s (#253).

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.62 |
| `front_leg_left` | 0.25 | 0.62 |
| `hind_leg_right` | 0.50 | 0.62 |
| `front_leg_right` | 0.75 | 0.62 |

With the step: the head nods after each front footfall, the stiff mane
and the ears bounce late, the barrel rolls slightly and the tail swings.

## Forms and coats

- **Sexes:** the stallion is a little heavier with a thicker neck, but
  only in size, which the game scales; at a few blocks they look alike.
  No form.
- **Old:** an old zebra has no worn horns, tusks or grey face; it looks
  like an adult. No form.
- **Season:** the coat does not change colour or length with the season.
  No coat.
- **Morphs:** individuals differ in stripe pattern, but there is no
  clearly different colour morph. No coat.
- **Place:** the southern herds (Burchell's and Chapman's zebra) carry
  faint brown shadow stripes between the dark ones on the rump and
  haunches; the northern herds have none. Made as the coat `shadow`, as
  the contributor chose.
- **A full-sized young animal:** a young zebra looks like an adult. No
  coat.
- **The young a player meets:** yes, the foal, born with brown-black
  stripes, a fuzzy coat, longer legs and a shorter mane. Form `young`.
