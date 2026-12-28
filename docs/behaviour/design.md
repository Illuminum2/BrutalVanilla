# Mob behaviour: design, draft 2

**Status: draft 2, 2026-12-14. A proposal, not accepted.** It gives the
reasons behind the system, not its state: much of it is built since, and
[what runs today](working.md#what-runs-today) says which part and how. Points marked *(owner)* were
settled by the owner in conversation on 2026-12-14. Everything else is a
proposal to be changed by review. Numbers are defaults to tune in play.

Draft 1 was tried on five mobs; [what that showed](exemplars.md) and a
[survey of all mobs](survey.md) are beside this file. Draft 2 takes up
their findings.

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

Profile, public state, signals. [What a mob is and what others know of it](design/knowledge-and-profile.md#2-what-one-mob-can-know-about-another).

## 3. The profile

Mass, kinds, zones, senses, social form. [What a mob is and what others know of it](design/knowledge-and-profile.md#3-the-profile).

## 4. The food web is derived

Diet, reach, appeal, and the threat each mob is to others. [The food web](design/food-web.md#4-the-food-web-is-derived).

## 5. Signals and sounds

Signals, relations, default reactions, sound kinds. [Signals and sounds](design/signals-and-sounds.md#5-signals-and-sounds).

## 6. Places

Named spots a behaviour goes to. [Inside one mob](design/inside-one-mob.md#6-places).

## 7. Inside one mob

Drives, the selector, behaviours, templates, archetypes. [Inside one mob](design/inside-one-mob.md#7-inside-one-mob).

## 8. Bounds

Limits on hunting, fleeing, groups and reactions. [Bounds and cost](design/bounds-and-cost.md#8-bounds).

## 9. Named interactions

Fights, greetings, courtship. [Named interactions and the plan](design/interactions-and-plan.md#9-named-interactions).

## 10. The behaviour plan

The data file per mob. [Named interactions and the plan](design/interactions-and-plan.md#10-the-behaviour-plan).

## 11. Cost

Sensing and thinking per tick. [Bounds and cost](design/bounds-and-cost.md#11-cost).

## 12. The lab

Scenarios, traces, notes from the game. [The lab, the order of work and what is open](design/lab-and-order.md#12-the-lab).

## 13. Order of work

The steps the draft proposed. [The lab, the order of work and what is open](design/lab-and-order.md#13-order-of-work).

## 14. Open

Questions the draft did not settle. [The lab, the order of work and what is open](design/lab-and-order.md#14-open).
