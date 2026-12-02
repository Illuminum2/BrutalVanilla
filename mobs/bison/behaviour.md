# Bison: behaviour

## Summary

- A massive, slow grazer that lives in herds, carries its head low under a huge shoulder hump, and charges when its herd is threatened.
- First version: walk, idle, graze, wallow (lies down and rubs its shoulders in the dust) and charge (a threat display, then a lunge).
- Reads from far by the hump, the low head with short upcurved horns, the shaggy front half and the small smooth rear.
- Mane, beard, ears and tail only follow the body, late and small; the tail rises stiffly before a charge.
- Walk: a slow lateral four-beat walk with a small leg swing and a deep head nod, the same walk played faster when hurrying.

## Behaviour

What the idea leaves open, or what the real animal does differently:

- The charge has a warning first, as real bison do: head lowered,
  tail raised, one front hoof paws the ground twice. Then a short lunge
  with an upward hook of the horns; no repeated head-butting.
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
| `charge` | herd threatened, player close | `head` lowers; `tail` rises; `front_leg_right` paws twice; then `body` lunges and `head` hooks up |

## Gait

- Walking speed: lateral-sequence walk (hind foot, then the fore foot of
  the same side). Hurrying: the same walk faster. Real bison trot and
  gallop at speed; a gallop for the charge's run is left for later.
- Speeds: a European bison walks about 1 m/s and gallops up to roughly
  14 m/s (general knowledge, not measured). The game sets its own speeds.

| leg | touch-down (0-1) | duty factor |
|---|---|---|
| `hind_leg_left` | 0.00 | 0.65 |
| `front_leg_left` | 0.25 | 0.65 |
| `hind_leg_right` | 0.50 | 0.65 |
| `front_leg_right` | 0.75 | 0.65 |

With the step: the body dips onto each front foot, the heavy head nods
after each front footfall, the hump rolls a little side to side, and the
mane, beard and tail swing late and small.

## Contributor decisions

- Keep the `calf` variant (no hump, no mane); concern: a different body is usually a separate mob, not a variant.
