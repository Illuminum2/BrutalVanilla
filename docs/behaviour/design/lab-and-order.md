# The lab, the order of work and what is open

How behaviour is tried, and what the draft left to decide.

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
   the most mobs ([survey](../survey.md)): one mob alone on the ground (9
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
