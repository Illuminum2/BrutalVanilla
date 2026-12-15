# Mob behaviour: design, draft 2

**Status: draft 2, 2026-12-14. A proposal, not accepted.** The behaviour
pipeline is not open; nothing here is built. Points marked *(owner)* were
settled by the owner in conversation on 2026-12-14. Everything else is a
proposal to be changed by review. Numbers are defaults to tune in play.

Draft 1 was tried on five mobs; [what that showed](exemplars.md) and a
[survey of all mobs](survey.md) are beside this file. Draft 2 takes up
their findings. **The five plans in `mobs/` are still written to draft 1**
and are rewritten once this draft is reviewed.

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
| Vocabularies | The names every mob shares | `style/`: `animations.toml` (exists), `sounds.toml`, `signals.toml`, `conditions.toml`, `sources.toml`, `places.toml`, `archetypes.toml` |

The library's source is in this repository *(owner)*. A contributor's
agent does not edit it: it asks for a change with a file in `feedback/`,
as for any tool, and the maintainers build it in.

`behaviour.md` stays what it is, the prose about the animal and its
animations. The plan is the part the game reads.

**A plan uses only names from the vocabularies.** `check` refuses any
other. A plan that needs a name that is missing asks for it through
`feedback/`. This is what keeps sixty plans by different authors alike.

## 2. What one mob can know about another

A mob never reads another mob's plan or code. It sees three things, and
they are the whole interface between mobs:

1. **The profile:** what kind of animal it is ([section 3](#3-the-profile)).
2. **The public state:** what it is doing now and where:
   - a state from a short fixed list: `resting`, `asleep`, `moving`,
     `feeding`, `alert`, `fleeing`, `threatening`, `courting`, `stalking`,
     `attacking`, `hiding`, `carrying`, `dead`. A behaviour declares which
     it shows;
   - the zone it is in now (`ground`, `air`, `water` and so on).
3. **Signals:** things it sends out ([section 5](#5-signals-and-sounds)).

The player is seen the same way: the library gives the player a profile
(mass, zones, what it can take), so "is this a threat to me" is one rule
for a lynx and for a person.

Interactions come from two sources:

- **General rules** over profiles, states and signals. An alarm from any
  animal alerts those the same hunter could take. A marmot's whistle moves
  a deer, and neither plan names the other.
- **Named interactions** ([section 9](#9-named-interactions)) for what
  general rules cannot give: two stags clashing, a cub following its
  mother.

Order when both apply: a named interaction, then a plan's own reaction,
then the general rule.

## 3. The profile

Every mob states all of it; `check` refuses a plan with a gap. The tier
is read from the card, not repeated.

| Field | Meaning |
|---|---|
| `mass` | Kilograms, of the adult main form |
| `kinds` | What it is: `mammal`, `bird`, `fish`, `reptile`, `amphibian`, `hoofed`, `rodent`, `carnivore` |
| `moves` | By movement mode (`ground`, `swim`, `fly`, `climb`): the gaits it has in that mode and their speeds. A mode it lacks is left out |
| `zones` | Only what the modes do not already give: `shallows` for a wader, `burrow`, `perch`, `deep` |
| `senses` | Sight (range and angle) and hearing (range). Smell comes with scent, later |
| `social` | `alone`, `pair`, `family`, `herd`, `colony`; a usual size for the last three |
| `active` | `day`, `night`, `dusk` (dawn and dusk) or `any` |
| `bold` | 0 to 1: how near a threat may come before it gives way |
| `defence` | What makes it a bad meal: `size`, `antlers`, `horns`, `tusks`, `claws`, `beak`, `spray`, `armour`, `group`, or none |
| `forms` | Per form of the card, what differs: `sex`, `mass`, `defence`, `bold` |
| `young` | Mass, whom it follows and for how long. Stated even before a model for the young exists |

Each form and the young are **rows of their own** in the food web: a lynx
can take a calf and a hind and not a stag.

## 4. The food web is derived

*(Proposal. The owner asked whether this can be resolved without a fixed
hierarchy.)* No mob lists the species it eats, and there is no global
ranking. A mob states **what it can take**, in classes:

```toml
[[diet]]
takes = "animal"
mass = [0.3, 25]              # kilograms of the prey
where = ["ground", "shallows"]  # zones it can take prey in
how = "ambush"                # rush, ambush, pursuit, stoop, dig, strike

[[diet]]
source = "carrion"
```

From every pair of rows the library works out a table once, when the game
loads: for A and B, can A take B, and how attractive is it. The rule:

1. B is not A's own species, unless A's plan says so.
2. B's mass lies in one of A's ranges, and B uses a zone A takes prey in.
3. **A can catch B** by its `how`: `rush` and `pursuit` need A faster than
   B over the distance that matters; `ambush` needs a hidden approach;
   `stoop` needs B in the open; `dig` reaches into a `burrow`.
4. B's `defence` and group size lower the appeal. A pair with low appeal
   stays in the table but is hunted only by a very hungry animal.

At run time a predator looks the pair up and adds only what changes: is B
in a reachable zone *now*, what is B doing, how hungry is A.

So water, land and air need no separate hierarchies. A beaver in the
water is out of a lynx's reach and on the bank it is not; an eagle takes a
marmot from the ground but not from its burrow, and a bear digs it out.
The cost at run time is a table lookup, the same as a hierarchy's.

`check` writes the whole web out as a table for review: who can take
whom, and every pair that looks wrong. A plan may correct a pair
(`never = [{ defence = "armour" }]`, `prefers = [{ mob = "european_rabbit" }]`).
The hierarchy is a result that is reviewed, not an input that is
maintained.

**Food that is not a mob** is a *source* from `style/sources.toml`:
`grass`, `browse`, `fruit`, `roots`, `water_plants`, `seagrass`, `lichen`,
`wood`, `insects`, `shellfish`, `carrion`, `water_catch`. A place gives
food at a rate, with no animal behind it. A bear fishing, a heron striking
and an eagle taking a fish from the surface all use `water_catch`, which
works like the game's own fishing: the water's size and the time waited
decide the catch, and the catch is drawn as a held object. No fish is
looked for *(owner)*. Taking a real small animal, such as an eagle a
rabbit, is predation.

## 5. Signals and sounds

A **signal** is what the library sends from one mob to those around it. A
**sound** is what the player hears. Behaviour reacts only to the signal.
No mob listens to audio, so a mob's sounds may be missing and its
behaviour is complete *(owner: sounds are placeholders until a sound
system exists)*.

A signal has a sender, a channel (`heard` reaches everything in range,
`seen` needs a line of sight), a range, and:

- `about`: the mob or player it concerns, if any. An alarm is about the
  threat; distress is about the attacker.
- `kind`, for alarms only: `ground` or `aerial`.

**Who reacts is decided per receiver from the pair table**, not from a
role a mob has. A lynx is prey to a bear and a hunter to a marmot. The
receiver's relation is one of:

| Relation | Meaning |
|---|---|
| `about_me` | The signal is about the receiver |
| `it_can_take_me` | What it is about can take the receiver |
| `i_can_take_it` | The receiver can take the sender |
| `group` | Sender is in the receiver's group |
| `kin` | Same species, another group |
| `other` | None of these |

`style/signals.toml`, the fixed list with the default reactions:

| Signal | Sent when | Default reaction |
|---|---|---|
| `alarm` | A threat was noticed | `it_can_take_me`: alert, then look where the sender looks, flee if near. `about_me`: the hunter knows it is seen and gives up a stalk |
| `threat` | A warning display, aimed at one mob | `about_me`: give way or answer, by mass, `bold` and defence |
| `distress` | Caught or hurt | `group`: flee, or defend if `defence` has `group`. `i_can_take_it` and carrion eaters: come |
| `contact` | Keeping a group together | `group`: move nearer |
| `courting` | Calling for a mate or a rival | `kin`: rivals come or answer |
| `food` | A carcass or a kill | Those that eat it come; the lighter give way |
| `noise` | Moving fast, digging, splashing | `it_can_take_me` and `i_can_take_it`: look |

`style/sounds.toml` names the kinds of sound the way
`style/animations.toml` names clips: one table per name with `means`, the
signal it carries **by default**, and a `loud` class that gives the range
(`quiet` 8 blocks, `normal` 16, `loud` 32, `far` 64). A kind names what
the sound is for, not how it sounds; that is the mob's own line. The list:

`call` (the ordinary voice), `alarm`, `threat`, `roar`, `hurt`, `death`,
`contact`, `court`, `eat`, `step`, `splash`, `wingbeat`, `dig`, `sleep`.

A mob lists the kinds it has. The game's sound id is `<mob>.<kind>`.

```toml
[sounds]
roar   = { how = "Two or three deep bellows, each falling", clip = "roar", signal = "courting" }
alarm  = { how = "One short hoarse bark", clip = "alert" }
step   = { how = "Light hoof on earth" }
```

The moment inside the clip is the clip's mark `sound`, which belongs to
the card's play data and is set when the clip is made; a clip without the
mark sounds at its start. So sound, signal and motion start together and
no time is typed into a plan.

Until there is audio, a sound plays nothing. In the lab every sound and
signal shows as a caption and a ring of its range, so a tester sees what
would be heard and who reacted *(owner: testers must be able to see it)*.

## 6. Places

*(Changed from draft 1, which put places off. Three of five plans could
not be written without them.)* A short fixed list in `style/places.toml`:

`burrow`, `den`, `cover`, `bank`, `tree`, `roost`, `ledge`.

A plan may send a mob to a place, keep it there and test for one. What a
place *is* in the world (which blocks make cover, where a den is dug) is
the library's matter and is settled later; in the lab a place is a marked
block. Cover that hides a mob from sight, scent and tracks come later
*(owner)*; plans must not assume them.

## 7. Inside one mob

- **Drives:** `hunger`, `fear`, `tired`, `company`, and `urge` for
  seasonal things. A plan names its seasons (`[seasons] rut = "autumn"`);
  the calendar raises `urge`.
- **Behaviours:** each is a template from the library with this mob's
  numbers. A template scores itself from the drives and what the mob
  senses; the selector runs the best one, with a margin so the mob does
  not flicker between two.
- **Archetypes:** `style/archetypes.toml` defines about ten, each with its
  behaviours, the clips those need and default numbers. A plan names one.
  An entry of the same name in the plan changes single keys;
  `flee = false` drops a behaviour. Variety comes from movement modes and
  single behaviours, not from more archetypes. The archetypes are written
  before the plans, from the [survey](survey.md).
- **Movement modes:** `ground`, `swim`, `fly`, `climb`. Each has its own
  gaits and its own way of finding a path. Changing mode is an action
  with a clip (`take_off`, `land`, `dive`).

**Conditions.** When a behaviour may start and when it ends are tests from
`style/conditions.toml`, each with a typed argument (`hunger_above`,
`threat_within`, `signal`, `in_zone`, `at_place`, `season`, `after`, ...):

```toml
starts = { any = [{ threat_within = 8 }, { signal = "alarm" }] }
ends   = { all = [{ threat_gone = 6 }, { at_place = "cover" }] }
```

**Steps.** Most behaviours are a sequence: stalk, pounce, bite; take off,
fly, land. A template names its steps as slots, and the plan fills each
slot with this mob's clips:

```toml
[behaviours.hunt]
template = "stalk_and_pounce"
state = "stalking"
approach = { action = "stalk", gait = "walk" }
strike   = { action = "pounce" }
finish   = { action = "bite" }
```

A slot takes an `action`, a `gesture` or a `gait`. A behaviour no
template fits writes `steps` itself, a list of the same entries each with
an `until` condition.

**Behaviour drives the animation player through one interface** *(owner:
deeply integrated)*. A behaviour asks for two things at once:

- a **move**: where and how fast. The library picks the gait for the
  speed from the play data;
- an **action**: start, hold, release, hurry, cut. The action's marks
  (`hit`, `sound`) come back as events.

The play data says which gaits an action allows (`with`). The library
enforces it: grazing while walking on works because `graze` allows
`walk`; a behaviour that wants to run from a wallow gets the action
hurried out first. How long a held action lasts comes from the clip's
loop and the behaviour's `until`; no behaviour times a clip by hand.

**Phases.** An action that is held has three phases, and the library
tells a behaviour which one it is in and when it changes:

| Phase | What plays | Example: `sleep` |
|---|---|---|
| way in | The clip up to its loop section | Lies down, lowers the head |
| hold | The loop section, round and round | Asleep, breathing |
| way out | From the loop section to the clip's end | Lifts the head, stands up |

A behaviour's public state and its effects belong to a phase, not to the
whole action: a mob lying down is not yet `asleep`, and its senses are
dulled only in the hold. A slot may say so:

```toml
[behaviours.sleep]
template = "rest"
state = { in = "resting", hold = "asleep", out = "resting" }
hold = { action = "sleep", until = { any = [{ tired_below = 0.1 }, { time_is = "day" }] } }
wake = "hurry"                # how it leaves when something more urgent wins
```

**Leaving early.** When the selector picks a more urgent behaviour while
an action plays, the action is left in one of two ways, named per
behaviour as `wake` (default `release`):

| Way | What happens | For |
|---|---|---|
| `release` | The action finishes its round and plays its way out in full | Nothing urgent: stops grazing to walk on |
| `hurry` | The way out is played fast, within a budget the new behaviour sets, never shorter than the clip's own least time | A sleeper woken by an alarm or a hit; a wallower charged |

A behaviour never stops an action dead. Only the library does that
(`cut`), for death and for commands, so an animal is never seen to jump
from lying to running. The price is that the clip's least time is the
fastest a mob can react out of that action: a bison wakes in 1.2 seconds,
not at once. Whoever makes the clip sets that time.

The new behaviour starts when the old action is over, not before; the
library holds it waiting and tells it how long the exit will take. A
hurry, once given, stands: a second one cannot shorten it. An exit works
from every phase: an animal hurried while still lying down gets up from
where it is. The urgency that may wake a mob is a number of the behaviour
(`wake_above`), so a deep sleeper ignores a `noise` and wakes to an
`alarm`.

## 8. Bounds

General rules must not run away *(owner agreed)*. These are settings of
the library; no plan touches them.

- A predator hunts only when hungry, and one kill feeds it for a long
  time.
- Every hunt ends: by distance, by time or by tiredness. Prey that reaches
  a zone or place the hunter cannot enter is safe.
- A number of kills per area and day that the library does not exceed.
- Fear fades. An alarm passed on from mob to mob loses strength each
  time, so one whistle does not empty a valley.
- A mob reacts to at most a few signals per second; the rest are dropped.
- Numbers of animals are the spawning definition's matter.

## 9. Named interactions

For two or more mobs acting together. An interaction has roles, a
condition for each role, and steps in the step form of section 7. It is
started by a behaviour of one mob (`template = "interact"`), so the
selector chooses it like any other; the other mob joins if its own
selector agrees, and while it runs it holds both.

```toml
[behaviours.fight_rival]
template = "interact"
interaction = "clash"
starts = { all = [{ season = "rut" }, { urge_above = 0.7 }] }

[[interaction]]
name = "clash"
other = { same_species = true, sex = "male", mass_within = 0.3 }
steps = [
  { both = { gait = "walk" }, until = { within = 2 } },
  { both = { action = "clash" }, until = { time = [4, 10] } },
  { lighter = { gait = "run" }, until = { distance = 16 } },
]
```

## 10. The behaviour plan

`mobs/<id>/behaviour.toml`. Sections: `[profile]`, `[[diet]]`,
`archetype`, `[seasons]`, `[behaviours.<name>]`, `[sounds]`,
`[reactions]` (to signals, where they differ from the default),
`[[interaction]]`, `[[wish]]`, and later `[[scenario]]`.

**Wishes** are how mobs made at different times fit together. A plan may
describe what it wants with a mob that has no plan yet, by name, kind or
archetype:

```toml
[[wish]]
with = { archetype = "pursuit_pack_hunter" }
what = "The herd bunches and runs together; the hunters single out the slowest"
```

`check` collects every wish into one ledger. Whoever plans a mob later
gets every wish that fits it, and answers each: taken up, or not and why.

`check` also reports: an action a behaviour names that the card lacks;
an action or gesture of the card no behaviour plays (gaits count as played
when `moves` lists them, ambients are exempt); a name not in a
vocabulary; a gap in the profile.

## 11. Cost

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

## 12. The lab

- A flat or simple built arena, no terrain generation, only the library
  and the mob mods.
- **Scenarios** are files: arena, which mobs where, seed, time of day and
  season, scripted events (a stand-in player walks a path, a hit, a signal
  sent), what must happen, and when to take pictures.
- **A run without a window** writes a trace: per mob the drives, the best
  behaviour scores, state, action, what it sensed, signals in and out, and
  the counts of section 11. This is what an agent works from.
- **A run with a window** is for people: an overlay (state, drives, lines
  to what a mob attends to, signal rings, sound captions), and commands to
  pause, step and force a behaviour.
- **Notes from the game:** point at a mob and write a note. It is saved
  with the last seconds of trace and a picture, and the agent reads it as
  it reads review notes.

## 13. Order of work

1. The animation player as a library, with one mob in a first lab.
2. Review of this draft and the five plans. Then the vocabularies and
   archetypes are fixed, and every mob gets a plan.
3. The cross-mob pass: the derived food web and the wish ledger over all
   mobs, reviewed.
4. The library in slices, each on the lab, in the order that completes
   the most mobs ([survey](survey.md)): one mob alone on the ground (9
   mobs); threat and defence (20); predation (28); burrows and dens (32);
   water and fishing (45); flight (52); climbing (57); riding and taming
   (60). Seasons and named interactions follow water.
5. The pipeline's guides, skills and checks, then opened.

## 14. Open

- Whether the selector is built on the game's own goal or brain system or
  is the library's own. Needs a comparison against the game's source.
- Whether a plan needs Java for special behaviours, and where that lives.
- Memory: a mob coming back later to a place (a hidden kill, a den).
- `bold` is one number for two things: how near a threat may come, and
  whether the mob stands and warns. It may need to split.
- The `sound` mark is new to the play data and the animation stage.
- The exact tests in `conditions.toml` and the archetype list: written
  after review, from the five plans and the survey.
- The lab's commands and file formats.
- How the spawning definition will refer to a mob's profile.
