# Frictions with draft 1 of the plan format

A dated study: what the first format could not say. Draft 2 answers most of it.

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
