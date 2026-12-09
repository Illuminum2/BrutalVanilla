# Bison: behaviour

## Summary

- A massive, slow grazer that lives in herds, carries its head low under a huge shoulder hump, and charges when its herd is threatened.
- First version: walk, idle, graze, wallow (lies down and rubs its shoulders in the dust) and charge (a threat display, then a lunge).
- Update #49: trot and run (gallop), fall_asleep, sleep and wake_up (lying and getting up as cattle do), and the charge split into charge (warning and rush) and attack (the horn hook).
- Reads from far by the hump, the low head with short upcurved horns, the shaggy front half and the small smooth rear.
- Mane, beard, ears and tail only follow the body, late and small; the tail rises stiffly before a charge.
- Walk: a slow lateral four-beat walk with a small leg swing and a deep head nod, the same walk played faster when hurrying.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The charge has a warning first, as real bison do: head lowered,
  tail raised, one front hoof paws the ground, stroke after stroke for
  as long as the threat lasts. Then the rush:
  it gathers onto its hind legs and launches forward, horns low, into
  the run. The hit is `attack`: one upward hook of the horns; no
  repeated head-butting.
- Lying down and getting up as cattle do: down onto the folded
  forelegs first (kneeling, the hind end still up), then the hind end
  drops. Getting up is the other way round: the hind end rises first
  while it still kneels, then the forelegs, one after the other. It
  sleeps lying on its folded legs, the head low, not flat on its side.
- The wallow: the real animal lowers itself onto its chest, rolls onto
  one side and rubs its shoulder and hump on the ground, kicking its
  legs; it rarely rolls fully over. The model rolls onto its left side
  and back up, never onto its back.
- Grazing is head down, slow chewing nods and one or two steps; no jaw
  part.
- Facing outward as a herd is behaviour (the mod's AI), not an
  animation.
- Idle: breathing, an ear flick, a tail swish against flies, a slow head
  turn. Blinking is a texture swap (`bison_blink`).

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `walk` | moving | four legs; `body` bob and slight roll; `head` nod; `tail`, `ear_left`, `ear_right`, `mane`, `beard`, `shag`, `shag_right`, `shag_left` follow |
| `idle` | standing | `body` breathing; `head` turn; one ear flick; `tail` swish |
| `graze` | standing on grass, at random | `head` down to the ground, chewing nods; `beard` and `mane` follow |
| `wallow` | standing on dirt, sand or gravel, at random | `body` lowers onto the chest, rolls onto its left side and rubs; legs fold, then kick; `head` low; back up |
| `charge` | herd threatened, player close | `head` lowers; `tail` rises; `front_leg_right` paws; then `body` gathers back and rushes forward, `head` low |
| `attack` | the hit, in reach | `head` dips, then drives forward on the `neck` and hooks up; body and legs are the gait's (plays over standing, walk, trot, run) |
| `trot` | hurrying | four legs in diagonal pairs; `body` bob and pitch; `head` nod; hair and `tail` follow |
| `run` | chasing, fleeing, the charge's rush | four legs in a transverse gallop; `body` heave; `head` low, `tail` up, hair streams back |
| `fall_asleep` | night, resting | `body` tips forward onto the folded forelegs, then the hind end drops, hind legs fold; `head` low |
| `sleep` | asleep | `body` breathing; `head` nods slightly; one ear twitch; `tail` flick |
| `wake_up` | morning | `head` up and looks round; hind end up first, then `front_leg_right` steps forward and the front rises; a shake from `head` back to `tail` |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: a diagonal trot (`trot`). Fast: a transverse
  gallop (`run`): hind feet close together, then the fore feet, then a
  short flight (table below).
- Speeds: a European bison walks about 1 m/s and gallops up to roughly
  14 m/s (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

Gallop (`run`), swing 18 degrees:

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.35 |
| `hind_leg_right` | 0.10 | 0.35 |
| `front_leg_left` | 0.45 | 0.35 |
| `front_leg_right` | 0.55 | 0.35 |

Trot (`trot`), swing 15 degrees: the diagonal pairs land together, at
0.00 and 0.50, duty factor 0.45.

With the step: the body dips onto each front foot, the heavy head nods
after each front footfall, the hump rolls a little side to side, and the
mane, beard and tail swing late and small.

## Forms and coats

Checked against the real animal for issue 60 (de.wikipedia.org "Wisent", en.wikipedia.org
"European bison", read 2026-12-09).

- **female** (the cow). Sourced: cows reach 1.67 m at the withers against the bull's 1.88 m (0.89)
  and 2.70 m head and body against 3 m (0.90), and are much lighter (wild four-year-olds 341 kg
  against 467 kg); the bull's hump is clearly larger (longer, more muscled spines of the chest
  vertebrae); a cow's horns are shorter and thinner and curve in more strongly, so their tips are
  closer together. Not sourced: a smaller beard (the pages give only the bull's, up to 34 cm);
  taken from the issue. In the model: hump top 26 texels against 29 (0.90), 14 wide against 16
  (0.88), body 28 long against 30 (0.93), on legs of the same length; hump 2 high against 4;
  beard 4 x 3 against 6 x 4; horns one texel thick, out and up, their tips 10 texels apart
  against 12.
- **old** (the old bull). Sourced: older bulls often have blunted horn tips. Not sourced: a grey
  face and beard (neither page mentions greying; the pages say the sides of the head are the
  darkest part of any adult, with a pale grey stripe above the nose pad); taken from the issue as
  the look of the `old` form in the variant vocabulary. In the model: the horn tips 1 texel high
  against 2; the front of the skull, the muzzle and the beard on the ramp `squirrel_grey`.
- **winter** (a coat). Sourced: the coat has the most wool and guard hair in winter; the change to
  the summer coat starts in early March. In every model: mane, beard and shag 2 texels longer (the
  `coat_winter_*` groups) with frost-pale lowest rows.
- Young animals are not made for now: `calf` left the card with issue 60; `bison_calf.bbmodel`
  stays in the folder as it was built, and `build.py` no longer builds it.

## Contributor decisions

- Keep the `calf` variant (no hump, no mane); concern: a different body is usually a separate mob, not a variant.
