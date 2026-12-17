# AI regression scenarios: ordinary routines and recovery

Replayable lab scenes for [#379](https://github.com/Illuminum2/BrutalVanilla/issues/379),
part of [#375](https://github.com/Illuminum2/BrutalVanilla/issues/375). They
check that compiled ground animals feed when hungry, rest when tired, wake and
then resume their routine, and that regrouping happens with a herd in sight
but not when alone. Nothing here edits a shared file: the scenes use only
the existing lab steps.

## Replay

From the repository root, with Java 25 and Python 3.11+ on `PATH` as
`python3` (the lab build calls `python3` itself):

```sh
python3 tools/lab.py run tests/ai_scenarios/routines.json --verbose
python3 tools/lab.py run tests/ai_scenarios/must-fail.json --verbose
```

The first must print `7 of 7 scenes ok` and exit 0. The second must print
`FAILED` and exit 1: it is a deliberately wrong expectation that proves a
broken routine would be caught. To watch a scene in game, install it with
`python3 tools/lab.py scenes tests/ai_scenarios/routines.json` and run
`(cd game && ./gradlew :lab:runClient)`.

Every scene sets its starting conditions with `auto`, which makes the
routine with **seed 1** (only `auto live` uses the animal's UUID), so the
decisions repeat. `auto day` sets hunger 0.8 and day, `auto night` and
`auto tired` tiredness 0.9 at night or by day, `auto morning` both drives 0.
The hunger drive keeps rising in game, so an animal woken with zero hunger
can still graze a little later.

## Cases

Times are seconds into the scene. The traces were identical at `4cc03749` and `b8e4949d` (after #360 and #369 merged).

| Scene | Mob, rest window | Setup in short | Expected, and recovery | Actual trace |
|---|---|---|---|---|
| `cattle-night-cycle` | cattle, night | hungry → night → morning → hungry | grazes, sleeps at night, wakes in the morning, grazes again | 0.6 graze; 6.2 sleep (tired at rest time); 12.2 rest time ended; 24.2 graze |
| `deer-day-cycle` | red deer, day | hungry → tired by day → night → hungry | grazes, sleeps by day, wakes at nightfall, grazes again | 0.6 graze; 5.8 sleep; 12.2 rest time ended; 24.9 graze |
| `zebra-any-hour-cycle` | plains zebra, any hour (hold 30–120 s) | hungry → night → morning, wait out hold → hungry | grazes, dozes; morning does not wake it; wakes when the hold ends, grazes | 0.6 graze; 5.8 sleep; still asleep after morning; 93.8 graze |
| `cattle-regroup-then-feed` | cattle, herd (beyond 12, sight 24) | rested, herdmate at 20 → hungry | walks to within 12, stops, grazes | 0.6 follow_herd at 20.0; 14.6 idle at 11.8; one short regroup at 12.3 (#327); 18.1 graze |
| `sheep-close-short-regroups` | domestic sheep, herd (beyond 6) | rested, herdmate at 4 → hungry | wanders first; each step past 6 blocks gives a short regroup; grazes | 0.6 wander; follow_herd at 6.0, 6.0, 6.2, each back to within 6; 18.1 graze |
| `cattle-isolated` | cattle, nobody in sight | rested, alone → hungry | wanders, never regroups, grazes | wander/idle only, no follow_herd; 18.1 graze |
| `rhino-solitary-ignores-herdmate` | woolly rhinoceros, `social.form = alone` | rested, another rhino at 20 → hungry | ignores it (follow_group deferred), grazes | wander/idle only, no follow_herd; 18.1 graze |
| `deer-sleeps-at-night-wrong` (`must-fail.json`) | red deer, day | tired at night, `expect sleep` | **must fail**: a day sleeper stays awake at night | wanders, 18.1 graze; `tick 599: expect sleep, got graze` — FAILED, exit 1 |

The three species cover the three rest windows the compiler supports:
`time_is = night`, `time_is = day`, and unrestricted with a sampled hold.

The two isolation cases have no step that can assert an absence: the lab
has no `never <behaviour>` step. They pass on `expect graze`; that no
`follow_herd` was chosen is read from the trace above (and from
`game/lab/build/run/gameTest/lab-review-test/given/decisions.jsonl`). A
`never` step, or a `GameTest` that scans the decision log, would make that
check automatic.

## Not executable yet

These need behaviour or lab steps that do not exist. Each lists what should
be observed once they do and what is missing. None of them is faked here.

### Group flight

- **Expected:** a herd animal that senses a threat, or hears a herdmate's
  alarm, flees with its group at the plan's `flee` gait, away from the
  threat; members keep `keep_within` of each other while running; after
  `threat_gone` they stop, regroup and return to feeding or rest.
- **Missing:** `flee` is deferred for every lab herd animal
  (`threat responses (wait for flee)` in `ground_plan.py`); #360 added
  solitary flight for the donkey only. The lab has no herdmate that runs a
  routine: `herdmate` stand-ins have no AI. Needs group escape
  ([#381](https://github.com/Illuminum2/BrutalVanilla/issues/381)) and a
  routine-driven herdmate step.

### Lost companions

- **Expected:** a herd animal whose last visible member disappears goes on
  with its routine as alone (no search pattern is in the plan format), and
  regroups as soon as a member comes back into sight.
- **Missing:** `remove` only takes away the threat stand-in, not a
  herdmate, and there is no step to move a herdmate out of sight. Herd
  membership is still "any of the species in sight"
  ([#380](https://github.com/Illuminum2/BrutalVanilla/issues/380)).

### Repeated alarm

- **Expected:** an animal that hears a second alarm while already alert
  stays alert and does not pass the alarm on; once the threat has been gone
  for `threat_gone`, it calms and resumes grazing; a sleeper woken by an
  alarm goes back to its routine afterwards.
- **Missing:** there is no step for a neighbour sending an alarm; alarms
  come only from animals with their own routine, and stand-ins have none.
  Signal routing is [#383](https://github.com/Illuminum2/BrutalVanilla/issues/383).
  The single-threat cases already run as the built-in `threat-*` scenes on
  bison and musk ox.

### Rival interruption

- **Expected:** during the rut, a grazing or resting male faced by a rival
  breaks off, runs the clash, and the loser leaves; afterwards both resume
  feeding or rest.
- **Missing:** `RutEncounter` exists but no plan compiles `fight_rival`
  (deferred, for example, on red deer), there is no calendar or season
  input and no rival step. Needs seasonal inputs
  ([#384](https://github.com/Illuminum2/BrutalVanilla/issues/384)).

## Handoff to the integrator

All seven cases in `routines.json` are executable now and can become
GameTests as they stand. Worth turning into GameTests first:
`deer-day-cycle` and `zebra-any-hour-cycle` (the two rest windows the
built-in `routine` scene covers only on one mob at a time, here followed by
recovery) and `cattle-regroup-then-feed`. The isolation cases need an
absence check on the decision log to be more than a trace read.
