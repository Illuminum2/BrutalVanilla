# Mob behaviour: design, draft 1

**Status: draft 1, 2026-12-14. A proposal, not accepted.** The behaviour
pipeline is not open; nothing here is built. Points marked *(owner)* were
settled by the owner in conversation on 2026-12-14. Everything else is a
proposal to be changed by review. Numbers are defaults to tune in play.

What this covers: how a mob's behaviour is described, how mobs act on each
other without knowing each other, the names sounds and signals get, and
how behaviour is run and checked in a small test game. It does not cover
where and how often a mob spawns: that is a separate definition, written
later *(owner)*.

## 1. The parts

| Part | What it is | Where |
|---|---|---|
| Animation player | Plays a mob's clips in layers (gait, action, gestures, ambients), the same on server and client | `game/anim/`, plain Java |
| Behaviour library | Senses, drives, the selector, behaviour templates, signals, the food web; drives the animation player | `game/kit/`, a Fabric mod |
| Lab | A small game with nothing but the library and the mobs: scenarios, traces, an overlay, notes from the game | `game/lab/`, a Fabric mod, never shipped |
| Behaviour plan | One checked data file per mob | `mobs/<id>/behaviour.toml` |
| Vocabularies | The names every mob shares | `style/animations.toml` (exists), `style/sounds.toml`, `style/signals.toml` |

The library's source is in this repository *(owner)*. A contributor's
agent does not edit it: it asks for a change with a file in `feedback/`,
as for any tool, and the maintainers build it in.

`behaviour.md` stays what it is, the prose about the animal and its
animations. The plan is the part the game reads.

## 2. What one mob can know about another

A mob never reads another mob's plan or code. It sees three things, and
they are the whole interface between mobs:

1. **The profile:** what kind of animal it is ([section 3](#3-the-profile)).
2. **The public state:** what it is doing now, one of a short fixed list:
   `resting`, `asleep`, `moving`, `feeding`, `alert`, `fleeing`,
   `displaying`, `stalking`, `attacking`, `hiding`, `carrying`, `dead`.
   A behaviour declares which state it shows.
3. **Signals:** things it sends out ([section 5](#5-signals-and-sounds)).

Interactions come from two sources:

- **General rules** over profiles, states and signals. An alarm from any
  prey animal alerts other prey that hear it. A marmot's whistle moves a
  deer, and neither plan names the other.
- **Named interactions** ([section 8](#8-named-interactions)) for what
  general rules cannot give: two stags clashing, a cub following its
  mother.

Order when both apply: a named interaction, then a rule on tags, then the
general rule.

## 3. The profile

Every mob states all of it; `check` refuses a plan with a gap.

| Field | Meaning |
|---|---|
| `mass` | Kilograms, of the adult. Forms (female, calf) may override |
| `kinds` | Tags such as `mammal`, `bird`, `fish`, `reptile`, `hoofed`, `rodent` |
| `zones` | Where it can be: `ground`, `tree`, `burrow`, `shallows`, `water`, `deep`, `air`, `perch` |
| `moves` | How it moves in each zone it uses, and how fast ([section 6](#6-inside-one-mob)) |
| `senses` | Sight, hearing and smell: a range each, and sight's angle |
| `social` | `alone`, `pair`, `family`, `herd`, `colony`, with a usual size |
| `active` | `day`, `night`, `dusk` (dawn and dusk) or `any` |
| `bold` | 0 to 1: how near a threat may come before it gives way, and whether it stands and warns |
| `defence` | What makes it a bad meal: `size`, `horns`, `spray`, `armour`, `group`, `bite`, or none |
| `tier` | The card's tier; sets the cost budget ([section 10](#10-cost)) |

## 4. The food web is derived

*(Proposal. The owner asked whether this can be resolved without a fixed
hierarchy.)* No mob lists the species it eats, and there is no global
ranking. A mob states **what it can take**, in classes:

```toml
[[diet]]
takes = "animal"
mass = [0.3, 25]              # kilograms of the prey
where = ["ground", "shallows"]  # zones it can take prey in
how = "ambush"                # the hunting template

[[diet]]
source = "carrion"
```

From every pair of profiles the library works out a table once, when the
game loads: for A and B, is B possible prey for A, and how attractive.
The rule: B's mass lies in one of A's ranges, B uses a zone A takes prey
in, B's kinds are not excluded, and B's `defence` and group size lower the
appeal. At run time a predator looks the pair up in the table and adds
only what changes: is B in a reachable zone *now*, what is B doing, how
hungry is A.

So water, land and air need no separate hierarchies. A beaver in the
water is out of a lynx's reach and on the bank it is not; an eagle takes a
marmot from the ground but not from its burrow. The cost at run time is a
table lookup, the same as a hierarchy's.

`check` writes the whole web out as a table for review: who can take
whom, and every pair that looks wrong. A plan may correct a pair by tag or
by name (`never = ["#armoured"]`, `prefers = ["european_rabbit"]`). The
hierarchy is a result that is reviewed, not an input that is maintained.

**Food that is not a mob.** Grass, browse, fruit, carrion and **fish from
water** are *sources*: a place gives food at a rate, with no animal behind
it. A bear fishing, a heron striking and an eagle taking a fish from the
surface all use the source `water_catch`, which works like the game's own
fishing: the water's size and the time waited decide the catch, and the
catch is drawn by the game as a held object. No fish is looked for
*(owner)*. Taking a real small animal, such as an eagle a rabbit, is
predation with the `carrying` state.

## 5. Signals and sounds

A **signal** is what the library sends from one mob to those around it. A
**sound** is what the player hears. They are declared together, and
behaviour reacts only to the signal. No mob listens to audio, so a mob's
sounds may be missing and its behaviour is complete *(owner: sounds are
placeholders until a sound system exists)*.

`style/signals.toml`, the fixed list:

| Signal | Sent when | Channel | Default reaction |
|---|---|---|---|
| `alarm` | A threat was noticed | heard or seen | Prey: `alert`, look at the sender, then at what it looks at |
| `threat` | A warning display | seen, some heard | The one it is aimed at: give way or answer, by `bold` and mass |
| `distress` | Caught or hurt | heard | Kin and herd: flee, or defend if `defence` has `group`; predators and scavengers: come |
| `contact` | Keeping a group together | heard | Group members: move nearer |
| `courting` | Calling for a mate or a rival | heard | Same species: rivals come, others ignore |
| `food` | A carcass or a kill | seen, later scent | Scavengers come; the weaker give way |
| `noise` | Moving fast, digging, splashing | heard | Predators and wary prey: look |

A signal has a sender, a channel and a range. `heard` reaches everything
in range; `seen` needs a line of sight. Scent, tracks and cover (a den, a
foxhole, tall grass that hides) come later as their own channels and
places; plans must not invent them now.

`style/sounds.toml` names the kinds of sound the way
`style/animations.toml` names clips: one table per name with `means`, the
`signal` it carries if any, and a `loud` class that gives the range
(`quiet` 8 blocks, `normal` 16, `loud` 32, `far` 64). The first list:

`call` (the ordinary voice), `alarm`, `warn`, `roar`, `hurt`, `death`,
`contact`, `court`, `eat`, `step`, `splash`, `wingbeat`, `dig`, `sleep`.

A mob lists the kinds it has with one line each on how this animal
sounds. The game's sound id is `<mob>.<kind>`. Where a clip makes the
sound, the plan names the clip and the moment, so sound, signal and motion
start together:

```toml
[sounds]
roar  = { how = "Two or three deep bellows, each falling", at = { clip = "roar", time = 0.9 } }
alarm = { how = "One short hoarse bark", at = { clip = "alert", time = 0.4 } }
step  = { how = "Light hoof on earth" }
```

Until there is audio, a sound plays nothing. In the lab every sound and
signal shows as a caption and a ring of its range, so a tester sees what
would be heard and who reacted *(owner: testers must be able to see it)*.

## 6. Inside one mob

- **Drives:** `hunger`, `fear`, `tired`, `company`, and `urge` for
  seasonal things (the rut). Each is a number that moves by simple rules.
- **Behaviours:** each is a template from the library with this mob's
  numbers. A template scores itself from the drives and what the mob
  senses; the selector runs the best one, with a margin so the mob does
  not flicker between two.
- **Archetypes:** a named set of behaviours with defaults, such as
  `wary_herd_grazer`, `ambush_hunter`, `pursuit_pack_hunter`,
  `bold_large_grazer`, `colony_burrower`, `wading_fisher`, `soaring_raptor`.
  A plan names one and changes what differs.
- **Movement modes:** `ground`, `swim`, `fly`, `perch`, `climb`, `burrow`.
  Each has its own gaits and its own way of finding a path. Changing mode
  is an action with a clip (`take_off`, `land`, `dive`). Birds are the
  hard case and get their own slice of work.

**Behaviour drives the animation player through one interface** *(owner:
deeply integrated)*. A behaviour asks for two things at once:

- a **move**: where and how fast. The library picks the gait for the
  speed from the play data;
- an **action**: start, hold, release, hurry, cut, and the action's marks
  (`hit`, a sound's moment) come back as events.

The play data says which gaits an action allows (`with`). The library
enforces it: grazing while walking on works because `graze` allows
`walk`; a behaviour that wants to run from a wallow gets the action
hurried out first. No behaviour times a clip by hand, and no number from
a clip is typed twice.

## 7. Bounds

General rules must not run away *(owner agreed)*:

- A predator hunts only when hungry, and one kill feeds it for a long
  time.
- Every hunt ends: by distance, by time or by tiredness. Prey that reaches
  a zone the hunter cannot enter is safe.
- A number of kills per area and day that the library does not exceed.
- Fear fades. An alarm passed on from mob to mob loses strength each
  time, so one whistle does not empty a valley.
- A mob reacts to at most a few signals per second; the rest are dropped.
- Numbers of animals are the spawning definition's matter, never this
  one's.

## 8. Named interactions

For two or more mobs acting together. An interaction has roles, a
condition for each role, and steps; while it runs it holds its mobs, and
each must have agreed by its own selector.

```toml
[[interaction]]
name = "clash"
roles = { a = "self", b = "same species, male, urge high, mass within 30 %" }
steps = ["approach", "face", "both: clash (held 4 to 10 s)", "weaker: give way"]
```

A plan may name a mob that does not exist yet. That is a **wish**
([section 9](#9-the-behaviour-plan)).

## 9. The behaviour plan

`mobs/<id>/behaviour.toml`. Sections: `[profile]`, `[[diet]]`,
`archetype`, `[behaviours.<name>]`, `[sounds]`, `[signals]` (what it sends
beyond the archetype's, and reactions that differ from the default),
`[[interaction]]`, `[[wish]]`, and later `[[scenario]]`.

A behaviour entry names its template, the action it plays, the state it
shows and its numbers:

```toml
archetype = "wary_herd_grazer"

[behaviours.graze]
template = "feed_at_source"
source = "grass"
action = "graze"        # allows walk: it steps on while feeding
state = "feeding"
hold = [4, 20]          # seconds

[behaviours.flee]
template = "flee"
gait = "run"
state = "fleeing"
starts = { threat_within = 8, or_signal = "alarm" }
sends = "alarm"

[[wish]]
with = "#pursuit_pack_hunter"
what = "The herd bunches and runs together; the hunters single out the slowest"
```

**Wishes** are how mobs made at different times fit together. `check`
collects every wish into one ledger. Whoever plans a mob later gets every
wish that names it or its tags, and answers each: taken up, or not and
why.

Every clip in the card should be played by some behaviour, and every
behaviour's action must exist in the card; `check` reports both.

## 10. Cost

The library is built to be cheap first: one sensing pass per mob every
few ticks, shared between its behaviours; the pair table instead of tests;
far and unseen mobs think less often.

The lab counts work, not time, so the figures are the same on every
machine: per mob and 1,000 ticks, the sensing passes, the mobs looked at,
path requests and path nodes, behaviours scored, signals sent and
received, action changes and values synced. Each tier has a budget, and a
run reports each count against it with the behaviour that caused it. An
agent can then see that its mob's `stalk` asks for a path every tick, and
fix that.

## 11. The lab

- A flat or simple built arena, no terrain generation, only the library
  and the mob mods.
- **Scenarios** are files: arena, which mobs where, seed, time of day,
  scripted events (a stand-in player walks a path, a hit, a signal sent),
  what must happen, and when to take pictures.
- **A run without a window** writes a trace: per mob the drives, the best
  behaviour scores, state, action, what it sensed, signals in and out, and
  the counts of section 10. This is what an agent works from.
- **A run with a window** is for people: an overlay (state, drives, lines
  to what a mob attends to, signal rings, sound captions), and commands to
  pause, step and force a behaviour.
- **Notes from the game:** point at a mob and write a note. It is saved
  with the last seconds of trace and a picture, and the agent reads it as
  it reads review notes.

## 12. Order of work

1. The animation player as a library, with the bison in a first lab.
2. This draft's formats tried on five mobs that differ: red deer, lynx,
   marmot, heron, bear. Review, then every mob gets a plan.
3. The cross-mob pass: the derived food web and the wish ledger, reviewed.
4. The library in slices, each on the lab: one mob alone; general rules
   and signals; named interactions; water and fishing; flight.
5. The pipeline's guides, skills and checks, then opened.

## 13. Open

- Whether the selector is built on the game's own goal or brain system or
  is the library's own. Needs a comparison against the game's source.
- Whether a plan needs Java for special behaviours, and where that lives.
- The public state list and the first signal and sound lists: guesses
  until the first plans have used them.
- The lab's commands and file formats.
- How the spawning definition will refer to a mob's profile.
