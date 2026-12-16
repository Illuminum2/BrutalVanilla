# attack

An action: the melee hit itself, a bite, swipe, hook, kick or butt
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-05.

## What the animal does

Each animal hits its own way; take it from `behaviour.md`. What they
share is the timing: a short gathering, a strike much faster than
anything else the animal does, and a slow recovery.

## Shape

The bison's, 1.5 s, no leg and no body (head, neck, ears, tail and
hair):

1. **Gather**, 0 to 0.2 s: the horns drop.
2. **Strike**, to 0.5 s, ease `in` (it speeds up into the hit): the head
   drives forward and hooks up. The hit lands at its end.
3. **Hold**, to 0.7 s.
4. **Recover**, to 1.3 s, ease `in_out`, the passive parts lagging.

```toml
[play]
attack = { claims = ["tail", "ear_right", "ear_left"], marks = { hit = 0.5 }, travel = { forward = 1.0, from = 0.2, to = 0.5 } }
```

- `marks.hit` is when the game deals the damage: the strike's last
  moment.
- **Leave legs and body alone where the animal can.** Then the attack
  plays over the run, the mob need not stop for it, and `travel` may
  carry it forward during the strike (the game moves the mob, a gait
  moves the feet).
- An attack that needs the body (a bear's swipe from a rear) has no gait
  under it: the mob stands for it, and it carries no `travel`. Turn the
  body about the hind hips and plant the hind feet
  (`rot(..., about=HIND_HIPS)`, `Timeline(planted=...)`).
- The threat before it is `warn`, the rush is `run`: three clips, which
  the game puts in order. In one clip the game could not hold the
  threat, shorten the rush or time the damage.

## What went wrong before

- tiger: a forepaw swipe raises the paw under the head: it ran 1.6 texels
  into the skull until the gather pose lifted the head 1.5 texels and back
  (`joints`).
- polar_bear (2026-12): on a model with a neck box in the head, a half-rear with the
  head turned back by most of the body's angle drove the skull 1.1 texels into the chest
  (`joints`); turning it back 12 degrees less cleared it.
- **A grapple before the bite** (sabre-toothed tiger, 2026-12): rear 16 degrees about the hind hips, both forelegs out (55), pull down, then the head stabs with the jaw open; `planted=HIND_LEGS`. The forelegs keyed in the bite pose need lifting by the chest's drop (`pos(0, 1.2, 0)`), or the forepaws go under the ground: check `measure --pose`.

## Examples

None the owner has called good yet. The bison's (`mobs/bison/build.py`,
`attack`) is the first with `marks` and `travel`.

The rhinoceros's horn toss (2026-12), 1.2 s: the head drops 10 degrees
by 0.28 s, hooks up to +32 by 0.48 s with a tenth of overshoot
(`marks = { hit = 0.48 }`), holds to 0.62 s. Head, ears and tail only,
so it plays over the run that is the charge's rush; no `travel`, since
the toss goes up, not forward.

The common ostrich's forward kick (2026-12), 1.3 s: the right leg lifts
to +70 with the shank folded -70 by 0.3 s (ease out), strikes to +40 by
0.45 s (ease in, `marks = { hit = 0.45 }`), holds to 0.6 s. It claims
the kicking leg and foot; the body leans back 8 degrees about the hips.
The hippopotamus's bite (2026-12), 1.2 s: the jaw opens 55 degrees as
the head draws back 14 by 0.3 s, then the head lunges 2 texels forward
and 8 down while the jaw snaps shut by 0.48 s, ease `in` (`marks = { hit
= 0.48 }`, `travel = { forward = 0.5, from = 0.3, to = 0.48 }`). Head,
jaw and ears only.
The white shark's bite (2026-12), 1.5 s: snout up 10 degrees and jaw open 30 by 0.3 s, the snap with ease `in` at 0.42 s (`marks = { hit = 0.42 }`, `travel` 1 block from 0.3 to 0.42), then two saws of the head (8 degrees, the body 4 against it) and a `settle` back to rest. Keys head, jaw and body only, so it plays over `swim`; a pitched head turns its top back edge up to a texel into the trunk, unseen inside it.

The mule's hind kick (2026-12), 1.5 s: a gather to 0.25 s (body 4
degrees nose-down about the shoulders, hind legs forward 12), the lash
to 0.45 s, ease `in` (body 12 nose-down, both hind legs back 50, hocks
straight, ears back), held to 0.7 s, back by 1.3 s; front legs planted,
`marks = { hit = 0.45 }`. It needs the body, so no gait under it.
