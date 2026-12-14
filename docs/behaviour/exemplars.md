# Mob behaviour: what the five exemplar plans showed

**Status: 2026-12-14, a trial of draft 1 of the [design](design.md), not accepted.** Step 2 of
the draft's order of work: the formats tried on five mobs that differ. The plans are
`mobs/{red_deer,eurasian_lynx,alpine_marmot,heron,bear}/behaviour.toml`; the vocabularies are
[style/signals.toml](../../style/signals.toml) and [style/sounds.toml](../../style/sounds.toml).
Nothing reads any of them yet: every result below is worked by hand. Real-animal figures marked
`# estimate` in the plans are general knowledge.

The most important part is [frictions with the format](#frictions-with-the-format).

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

## Clips and behaviours, per mob

Ambients (`breathe`, `sway`) and random gestures (`ear_flick`, `tail_swish`) are left out: the
game plays them on its own, so the draft's "every clip played by some behaviour" must exclude
them or every plan fails.

| Mob | Clips no behaviour plays | Behaviours that would need a clip the card lacks |
|---|---|---|
| red_deer | none (`trot` only as the herd's catch-up gait) | drinking (`drink`), swimming across water (`swim`), lying up to chew the cud without sleeping, wallowing in the rut (`wallow`), the calf following its mother (a young form) |
| eurasian_lynx | none | sitting to watch (`sit`; behaviour.md describes it, the card has none), warning (`warn` or `hiss`), climbing (`climb`), covering a cached kill (`bury`), the late-winter call |
| alpine_marmot | none (`walk` only after adding a wander behaviour for it) | digging the burrow (`dig`), going in and out of the burrow (no clip; it vanishes at the hole), greeting and play-fighting, basking (`bask`) |
| heron | none | the alarm croak and neck-stretched threat (`call` or `warn`), perching or roosting in a tree (`perch`, `roost`), gliding in to land (`glide`) |
| bear | none (`climb` has no reason to start; `rare = true` is a placeholder) | sniffing (`sniff`; the summary says it "stops to sniff"), the bluff charge (`charge`), digging for roots and marmots (`dig`), grazing grass in spring (`graze`), sitting, cubs |

## Templates and archetypes used

From the draft: `feed_at_source`, `flee`; archetypes `wary_herd_grazer`, `ambush_hunter`,
`colony_burrower`, `wading_fisher`. Invented here, consistently across the five:

| Archetype | What it must do |
|---|---|
| `wary_herd_grazer` | Graze and wander with the herd, freeze at a threat, flee together, rest by day |
| `ambush_hunter` | Watch, stalk unseen, pounce from close, eat at and come back to the kill; give up when spotted |
| `colony_burrower` | Graze near its burrow, keep a sentry, whistle, dash into the burrow and stay there a while |
| `wading_fisher` | Wade slowly in shallows, wait and strike at the `water_catch` source, fly off at a threat |
| `bold_omnivore` *(new)* | Forage many sources, warn before it fights, take over kills, hunt only what is close |

| Template | What it must do |
|---|---|
| `feed_at_source` | Go to a food source, play the feeding action, step on while feeding when the clip allows |
| `flee` | Run from a threat to a distance or for a time, with the herd |
| `wander` *(new)* | Move about at walking pace inside a home range or zone list |
| `follow_group` *(new)* | Keep within a distance of the group, hurrying with a faster gait when left behind |
| `freeze_and_watch` *(new)* | Stand still facing a threat, send alarm, then relax or hand over to flee |
| `rest` *(new)* | Sleep or lie up by time of day and tiredness, with the clip's hurry when woken |
| `call_out` *(new)* | Play a call action at intervals by urge and time of day, sending its signal |
| `sit_and_watch` *(new)* | Hold still at a vantage point, looking about (no clip needed) |
| `stalk_and_pounce` *(new)* | Approach seen prey in the stalk gait, pounce from close, chase briefly, finish with attack |
| `rush_prey` *(new)* | A short charge at close prey, ending in attack; no stalk |
| `eat_kill` *(new)* | Eat at a carcass for a time, come back to it later, send `food` |
| `eat_catch` *(new)* | Eat a caught water_catch item on the ground |
| `carry_prey` *(new)* | Carry a kill or catch to a place (cover, bank) in the `carrying` state |
| `fish_at_source` *(new)* | Stand at the `water_catch` source in the waiting loop; the source decides when the strike or pounce catches |
| `sentry` *(new)* | One of the group holds the lookout action while the others feed |
| `raise_alarm` *(new)* | Play an alarm gesture over whatever is playing and send alarm |
| `flee_to_refuge` *(new)* | Run to a refuge zone (burrow) and stay inside for a time |
| `hibernate` *(new)* | Stay asleep in a den or burrow for a season |
| `groom` *(new)* | Play a grooming action when idle and fed |
| `change_mode` *(new)* | Play a transition action between two movement modes (take_off, land) |
| `fly_to` *(new)* | Fly to a target place and land there |
| `warn_display` *(new)* | Play a threat display at a threat and send `threat` |
| `defend` *(new)* | Charge and attack a threat that stayed after the warning or hurt it |
| `mark_at_tree` *(new)* | Rub at a tree trunk when idle |
| `climb_tree` *(new)* | Climb a trunk in the climb mode |
| `cross_water` *(new)* | Swim when the path goes through water |

Also invented: the food sources `browse`, `berries`, `roots`; the diet `how` names `ambush`,
`rush`, `wait_and_strike`, `wait_and_pounce`; the places `burrow` (as a refuge), `den`, `cover`,
`bank`, `tree_trunk`; and about thirty condition keys (next section).

## Frictions with the format

Blunt and in order of cost. Each ends in a proposed change to the draft.

### 1. `starts` and `ends` have no vocabulary (the largest gap)

The draft shows two condition keys (`threat_within`, `or_signal`). The five plans needed about
thirty: `hunger_above`, `hunger_below`, `tired_above`, `urge_above`, `idle`, `time`,
`threat_within`, `threat_gone`, `threat_mass_below`, `threat_stays_after`, `or_hurt`,
`or_kin_state`, `or_noise`, `group_further_than`, `group_feeding`, `prey_seen`, `prey_within`,
`prey_alert_at_self`, `has_kill`, `kill_mass_below`, `in_zone`, `water = "flowing"`, `at_place`,
`path_through`, `at_target`, `after`, `signal`, `carcass_holder_lighter`, `rare`, plus `ends`
keys `distance`, `or_time`, `or_chase_beyond`. The `or_` prefix is a hack for "any of", and there
is no "all of". Every author will invent different names for the same test, and `check` cannot
check any of them.
**Proposal:** a fourth vocabulary, `style/conditions.toml`, one table per test with its argument
type; `starts` and `ends` take `any = [...]` and `all = [...]` lists of those tests.

### 2. A behaviour is one action, but most behaviours are sequences

Lookout, whistle, run, hide (marmot); take_off, fly, land (heron); fish, carry, eat (bear);
stalk, pounce, attack, eat (lynx). The draft's entry has one `action`, so the plans invent
`gesture`, `finish`, `approach_gait`, `chase_gait`, `hurry_gait`, `then`, `after`, and chain
behaviours by name with `then = "carry_catch"` and `starts = { after = "take_off" }`. These are
untyped and will differ per author. The marmot's whistle is a gesture, not an action, and the
draft has no field for a gesture a behaviour plays.
**Proposal:** a behaviour may have `steps`, a list of `{ action | gesture | gait, until }`
entries, the same grammar as an interaction's steps; templates name their slots
(`stalk_and_pounce` has `approach`, `strike`, `finish`), and a plan fills slots, not free keys.

### 3. Signal reactions are keyed on roles the profile does not have

"Prey", "predators", "kin and herd", "scavengers" are not profile fields. The lynx is both prey
(of the bear) and predator; the bear is nobody's prey. The only workable reading is per pair from
the food table, and the draft does not say so. And a signal has no subject: an alarm about a lynx
must end that lynx's hunt and only alert the others; the default rule cannot tell. The marmot's
real whistles differ for an eagle and a fox; that cannot be said either.
**Proposal:** reactions are keyed by the receiver's relation to the sender and to the signal's
subject, from the pair table: `subject_can_take_me`, `i_can_take_subject`, `subject_is_me`,
`kin`, `group`, `none`. Every signal carries `about` (the mob or player it concerns) and an
optional `kind` (`aerial`, `ground`) for alarms.

### 4. Forms carry only mass; there are no young

The web is blind to calves and cubs (web point 2), the bear's mother-and-cubs wish is impossible,
and the hind keeps the stag's antlers as `defence`. The roar's "stags only" had to be written as
`forms = ["main", "old"]`, because there is no sex. Young animals are what most real predation
is about.
**Proposal:** `[profile.forms.<name>]` may override `mass`, `defence`, `bold` and states `sex`;
every plan lists its `young` (mass, follows mother, for how long) even before a model exists, and
the web treats young as their own rows.

### 5. Places are "later", but three of five plans cannot be finished without them

The marmot's burrow is a zone (allowed), but the bear's den, the lynx's cover, the bear's bank,
the rub tree and the heron's roost tree are places, which the draft says plans must not invent.
Hibernation, caching a kill, fleeing to a burrow and rubbing all need one. The plans invent them
anyway (`to = "cover"`, `where = "den"`, `at_place = "tree_trunk"`).
**Proposal:** a short fixed place list now (`burrow_mouth`, `den`, `cover`, `bank`, `tree_trunk`,
`roost`, `ledge`), even if the lab first stubs them as marked blocks; scent stays later.

### 6. Sounds are tied to signals in the vocabulary, which is wrong per mob

`roar` carries `courting` in the vocabulary, but a bear's roar is a threat; the deer's roar is
both a roar and a court. `warn` (sound) carries `threat` (signal) and `alarm` is the name of both
a sound and a signal, which reads as a mistake but is not. The sound list lacks a growl, a hiss
and a croak as their own kinds (they become `warn` or `call`).
**Proposal:** the vocabulary gives a default signal; a plan's sound may override it
(`roar = { ..., signal = "threat" }`). Rename the sound `warn` to `threat` so the pair matches,
or rename the signal; one name per thing.

### 7. The food rule ignores catchability and same species

Lynx eats lynx; bear always fails at marmots on the ground and never digs them out (web points 1
and 4). A pair table that says yes to hunts that never succeed costs path requests every time.
**Proposal:** exclude same species unless a plan opts in; add a catch test per `how`
(`rush` needs the hunter faster than the prey over the distance to its refuge; `ambush` needs
cover or an unseen approach); let `how = "dig"` reach into `burrow`.

### 8. Archetypes have no definition and no way to drop a behaviour

Naming an archetype brings behaviours nobody has listed, which may need clips the card lacks
(does `wary_herd_grazer` bring a `trot`? the zebra has none). A plan cannot remove an inherited
behaviour, and it is unclear whether a plan's `[behaviours.flee]` replaces or merges with the
archetype's. The survey also found 15 archetypes with one mob each, so archetypes will multiply.
**Proposal:** archetypes defined in `style/archetypes.toml` before plans are written, each listing
its behaviours, required clips and default numbers; a plan's entry of the same name merges key by
key; `flee = false` removes one. Keep archetypes few (about ten) and let modes and needs, not new
archetypes, carry the variety.

### 9. Zones and movement modes are two vocabularies that almost match

Zones: `ground, tree, burrow, shallows, water, deep, air, perch`. Modes: `ground, swim, fly,
perch, climb, burrow`. `moves` is keyed by zone in the draft's table and by mode in section 6;
the plans use zone keys holding gait names (`air = { fly = 10 }`, `tree = { climb = 0.7 }`),
which is guesswork. `burrow` is a zone, a mode and (for the marmot) a refuge. The heron lists the
zone `perch` with no clip and no mode work for it.
**Proposal:** `moves` keyed by mode with gaits and speeds; `zones` derived from modes plus an
explicit list only where it differs (a heron's shallows); `burrow` a zone you enter by a place,
not a mode, until a burrow is ever drawn.

### 10. Sound moments are guesses

`at = { clip, time }` needs the moment of the bark, the bill entering the water, the plunge. The
card's `[play]` marks have only `hit`. Every time in the five plans except the roar's loop start
is a guess.
**Proposal:** sound moments live in the card's `[play]` marks (`marks = { sound = 0.6 }`), made by
the animation stage, and the plan refers to the mark by name, as the draft already does for `hit`.

### 11. Named interactions overlap behaviours

The bear's take-over of a kill was first a behaviour and then an interaction; both work and say
the same. The draft says an interaction holds its mobs "each by its own selector", but not how a
selector chooses one (the plan wrote `starts` into the interaction, which the draft does not
show). Interaction `steps` are free text and uncheckable.
**Proposal:** an interaction is started by a behaviour of the initiator (`template = "interact"`,
`interaction = "take_over_kill"`); steps use the step grammar of friction 2.

### Fields that were guesses

`senses` all three ranges and the sight angle (no source in any card; smell is required but unused
until scent exists); `bold` (one number for "how close" and "stands and warns": the bear is shy of
people in reality and bold at a kill); `hold` (duplicates the clip's loop, which already sets how
long one round lasts); every `mass` (the cards have sizes in blocks, not kilograms); `defence`'s
scale; `active` for the heron.

### Fields never needed

`tier` (already in the card; copy it, do not restate it); `social.size` for `alone` mobs; the
profile's `smell` for now; `kinds` was used only by `never = ["#armoured"]`, which then does not
match: `armoured` is a `defence`, not a kind.

### Names that are unclear

- `#tag` means a kind in `never`, and an archetype in `with` of a wish (`#pursuit_pack_hunter`).
  One namespace or two prefixes.
- `horns` for antlers; `bite` for a beak's stab. A `defence` called `weapon` or a list including
  `antlers`, `beak`, `claws` would read.
- `carrying` is for predation in section 4, but the bear carries a fish from the source too.
- The public state list has no `swimming`, `flying` or `climbing`: a heron in the air is
  `moving`, and a predator must look up the zone separately. Fine if the zone is public too; the
  draft does not say it is.
- `displaying` was used for roaring, rubbing and rearing; `threat`-display and courtship-display
  are different for every receiver.

### Smaller points

- "Every clip played by some behaviour" fails for ambients and random gestures; gaits are chosen
  by speed, so a gait counts as played whenever `moves` lists it. State this in `check`.
- Seasons: the rut, hibernation and the lynx's late-winter call need a `season` condition and
  `urge` needs a calendar; the draft names `urge` but nothing that raises it.
- Food sources: the survey needs `insects`, `lichen`, `shellfish`, `seagrass`, `wood` and `water
  plants`; the five needed `browse`, `berries` and `roots`. A source vocabulary is missing.
- The bear's `climb` has no reason to start; a behaviour that is real but rare needs a "now and
  then" condition or an honest "no trigger yet".
- No field for "comes back later" (the lynx's return to its cached kill after the bear left).
- The draft's bounds (kills per area and day) are library settings; no plan field touches them,
  which is right.
