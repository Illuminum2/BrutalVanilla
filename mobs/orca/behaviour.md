# Orca: behaviour

## Summary

- The largest dolphin: a black-and-white pod hunter of the open sea that surfaces to blow, spyhops, breaches and slaps its tail.
- Animations: swim (a dolphin kick, the fluke beating up and down); standing is breathe and sway; surface, breach, spyhop and tail_slap; a pectoral flick and the attack on seals and fish.
- Reads from far by the male's tall straight dorsal fin, the white eye patch and the white belly running up into the flanks.
- The fluke lies flat and beats up and down; the fish rig carries that, since it names the parts, not the way they beat.
- Walk: no legs; it swims with a vertical body wave, about 2 blocks per second cruising, short bursts up to about 12.

## Behaviour

What the idea leaves open, or the real orca does differently:

- The body bends up and down, never side to side: `body` (with the dorsal fin), `tail` (the rear third, the tail stock) and `tail_fin` (the flat fluke). The head and front body stay steady; the head barely moves on the body, it has no neck to speak of.
- `head` is short, from just behind the eye, with a `jaw` for the bite. The game's look-at turns it only a few degrees.
- It breathes only at the surface, every 30 s or so: `surface` is the breath. Underwater the chest does not work, so `breathe` stays tiny.
- It blinks: `orca_blink`, `orca_female_blink` and `orca_young_blink` shut the real eye, the small dark dot with its glint in the black below the white patch; the patch is skin and never changes. The blink is all the closed eye is for so far: it has no `sleep` animation, and swimming or lying at the surface to breathe is not sleep.
- Beached on land it lies still; no flopping like vanilla fish.

## Animations

| animation | trigger | parts that move |
|---|---|---|
| `swim` | moving | `body` pitches slightly; `tail` and `tail_fin` beat up and down, late; `fin_left`, `fin_right` held out, steering |
| `breathe` | always (ambient) | `body` swells about 1 % over 6 s |
| `sway` | always (ambient), quiet while it swims | pectorals scull slowly out of phase; `tail_fin` drifts a few degrees up and down |
| `fin_flick` | now and then (gesture) | one pectoral lifts out and back |
| `surface` | every so often in water | body rises nose first, holds at the top (the blow), then rolls forward and down, the dorsal fin last, the fluke stays under |
| `breach` | now and then, more in a pod | a fast run up, the body leaves the water near upright, twists a little and falls on its side |
| `spyhop` | a boat or player near | rises upright, head and pectorals out, sinks back; the head turns slowly |
| `tail_slap` | excited, or stunning fish | tail and fluke rise and slap the water flat, the body tips forward |
| `attack` | attacking | a burst forward, `jaw` opens and snaps shut; head and body turn into the bite |

## Gait

- Cruising: a dolphin kick, the fluke beating about once per 1.2 s
  (estimate); real orcas cruise at 1.5 to 3 m/s, so 1.5 to 3 blocks per
  second. Bursts up to about 12 m/s (reported around 45 km/h) for
  seconds, where they porpoise (leap clear in arcs, planned later).
- Clip timing: as a visual trial (#253), one full beat carries the orca
  0.7 of its 6.38-block length: 0.59 s a beat at the plan's 7.6 blocks per
  second, 1.7 beats a second.
- No legs, so the table gives the wave, in pitch, as the pike's does in
  yaw:

| part | phase (0-1) | share of the swing |
|---|---|---|
| `body` | 0.00 | 0.1 |
| `tail` | 0.15 | 0.5 |
| `tail_fin` | 0.30 | 1.0 |

With the beat: the head bobs a hair against the tail, the dorsal fin rides with the body, the pectorals stay out.

## Forms and coats

- Sexes: the male is larger (up to 9 m against 7 m) with a straight dorsal fin up to 1.8 m and larger, rounder pectorals; the female's fin is under 1 m and curved back. Made: `female`.
- Old: older males' fins may lean or be nicked, not a general look. Not made.
- Season: no change. Not made.
- Morphs in one place: none.
- Place: Antarctic types B and C are grey and white with a dark cape and a yellowish film of algae; type D has a tiny eye patch. Not made: the contributor chose no extra coat.
- Full-sized young: no own look.
- Young: the calf is small with a short fin and orange-yellowish instead of white patches. Made: `young`.
