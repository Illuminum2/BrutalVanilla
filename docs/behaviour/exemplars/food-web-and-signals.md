# The five exemplar plans against each other

A dated study: the food web, signals and wishes among five mobs, worked by hand.

## The food web among the five

Masses used (adults, estimates): red deer stag 190 kg, hind 100, old stag 220; lynx 22; marmot
4.5; heron 1.5; bear 250, old 300. Diets that take animals: lynx 0.5 to 30 kg on `ground`
(ambush); heron 0.01 to 0.5 kg on `ground`, `shallows`; bear 2 to 120 kg on `ground`,
`shallows` (rush). Red deer and marmot take no animals.

By the rule of section 4 (mass in range, a shared zone, kinds not excluded):

| Hunter | Red deer | Lynx | Marmot | Heron | Bear |
|---|---|---|---|---|---|
| Lynx | no (190 and 100 kg) | **yes** (22 kg, ground) | yes (ground; not in `burrow`) | **yes** (ground; not in shallows, air, perch) | no |
| Heron | no | no | no (4.5 kg) | no | no |
| Bear | hind **yes** (100 kg, ground, shallows); stag no | **yes** (22 kg) | **yes** (ground; not in `burrow`) | no (1.5 kg is under 2) | no |

Right: lynx takes marmot on the ground and loses it at the burrow; bear takes hind but not stag;
heron takes none of the others; nobody takes the bear.

Wrong or odd:

1. **Lynx takes lynx.** Its own mass is in its own range. The rule has no same-species exclusion,
   so every predator whose range covers itself is a cannibal. Needs an implicit rule.
2. **Lynx misses red deer, the reverse error.** Real Eurasian lynx kill red deer calves and
   sometimes hinds. There is no calf form, and forms carry only a mass, so the web cannot see
   young animals at all. Any predator whose real prey is the young of a large species (lynx and
   deer, wolf and bison, bear and deer calves) is wrong in the same way.
3. **Bear takes lynx.** Mass and zone say yes; a bear may kill a lynx at a kill, but it does not
   hunt it. `defence = ["bite"]` lowers the appeal, but the draft gives no scale, so whether it
   lowers it to zero is a guess. Same for lynx and heron: a heron on a bank is in range, real lynx
   take one rarely.
4. **Bear takes marmot, and always fails.** The pair is real (bears dig marmots out in the Alps),
   but the rule gives the wrong half of it: it says yes on the ground, where a 250 kg bear's rush
   never catches a marmot 12 blocks from its hole, and no in the burrow, where the real bear gets
   it by digging. The rule has no notion of speed or of a way into a zone (`how = "dig"`), so the
   table both wastes hunts and misses the real one.
5. **Distress crosses the web unfiltered.** A hurt stag sends `distress`, and by the default
   reaction every "predator" comes: the lynx would run to a 190 kg stag. Reactions must be
   filtered by the pair table, not by a global role.
6. **The player is not in the web.** Every "threat" in the plans is in practice the player, who
   has no profile. Without one, `threat_within` cannot be computed by the same rule.
7. **Defence is per mob, not per form.** The hind has no antlers but carries the stag's
   `horns`; the old stag is heavier and should be less attractive than the hind by more than
   mass.

## Signals: who reacts by the default rules

"Prey" is read here as "some mob in range can take it by the table", the only reading the draft
allows. Then the lynx (bear can take it), the marmot, the heron and the hind are prey; the bear is
not.

| Sender, signal | Deer | Lynx | Marmot | Heron | Bear | Verdict |
|---|---|---|---|---|---|---|
| Deer `alarm` (bark, tail up) | relays | alert (prey of bear) | alert | alert | ignores | Mostly right. Wrong for the lynx: an alarm about itself should end its hunt, not make it look round as prey |
| Deer `courting` (roar) | kin react | - | - | - | - | Right |
| Deer `distress` | herd flees | comes | - | - | comes | Lynx wrong (see web point 5); bear right for a hind, wrong for a stag |
| Deer `noise` (gallop) | - | looks | looks | looks | looks | Right |
| Lynx `noise` (the rush) | looks | - | looks | looks | looks | Right |
| Lynx `food` (its kill) | - | - | - | - | comes, lynx gives way | Right, the best result of the general rules |
| Lynx `courting` | - | kin react | - | - | - | Right |
| Marmot `alarm` (whistle, far) | alert | alert | colony flees | alert | ignores (plan) | Deer right (chamois and deer use marmot whistles). Lynx wrong as above. Heron harmless. The whistle cannot say "eagle" or "fox", which real marmots do with different calls |
| Marmot `distress` | - | comes | colony flees | - | comes | Right |
| Heron `alarm` (croak at take-off) | alert | alert | alert | - | ignores | Plausible but weak: a heron flushes at anything, and every deer on the river alerts each time. The relay fade keeps it bounded; a per-sender "reliability" would be better |
| Heron `noise` (splash) | - | looks | - | - | looks | Right |
| Bear `threat` (rear) | aimed one only | gives way if aimed | - | - | - | Right, but the draft cannot aim a threat at a group, which is what a bear rearing at a herd does |
| Bear `food` (eating) | - | comes, then gives way | - | - | - | Wasteful: the lynx walks up only to give way. Needs "weaker do not come", not "come, then give way" |
| Bear `roar` sound | kin react as courting | - | - | - | other bears | **Wrong**: the vocabulary ties `roar` to `courting`, and a bear's roar is a threat |
| Bear `noise` (rush, splash) | looks | looks | looks | looks | - | Right |

## Wish ledger

| From | With | Wish | Answer by the five |
|---|---|---|---|
| red_deer | `#pursuit_pack_hunter` | The herd bunches and runs; hunters single out the slowest or a calf | Open (no pack hunter among the five) |
| red_deer | `#ambush_hunter` | Hunted as calves and hinds; a deer that spots a stalker stares and stamps, the stalker gives up | Lynx: half taken up (it gives up when the alarm is about it, its plan says so); calves impossible without a young form |
| red_deer | alpine_marmot | The whistle alerts deer | Taken up by the general rule |
| eurasian_lynx | `#wary_herd_grazer` | Prey that has seen the lynx stares at it | Deer: taken up (alert looks at the threat); needs the alarm's subject |
| eurasian_lynx | `#colony_burrower` | Ambushed between burrow and grazing; the alarm ends the hunt | Marmot: taken up, same wish both ways |
| eurasian_lynx | `#bold_omnivore` | A larger carnivore takes over the kill; the lynx comes back later | Bear: taken up (`take_over_kill` interaction); "comes back later" has no field |
| alpine_marmot | `#soaring_raptor` | Taken from the ground, never from the burrow; whistle at an eagle | Open (no raptor among the five); zone rule already gives it |
| alpine_marmot | `#ambush_hunter` | As above | Lynx: taken up |
| alpine_marmot | `#bold_omnivore` | Dug out of the burrow | Bear: wanted, **not possible**: no dig clip, no way into the burrow zone |
| heron | `#wading_fisher` | Two herons keep about 20 blocks apart | Open; a same-species spacing rule, not an interaction |
| heron | `#ambush_hunter` | Taken on the bank; a heron that sees a stalker takes off | Lynx: taken up by the web; heron side by its alarm reaction |
| bear | `#ambush_hunter` | A lynx at a kill gives way | Lynx: taken up |
| bear | `#colony_burrower` | Dig a marmot out | Same as the marmot's: not possible |
| bear | bear | Mother with cubs that follow and climb | Not possible: no cub form; the wish names its own species, which the ledger did not foresee |
