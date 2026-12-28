# Inside one mob

How one animal chooses what to do, and where.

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
  before the plans, from the [survey](../survey.md).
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
