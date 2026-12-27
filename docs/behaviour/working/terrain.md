# Terrain

How animals take the ground, trees and rock into account: what they read, and the planners built on it.

## Reading it

`brutalvanilla.terrain` (`:anim`, no Minecraft class) holds what can be told from the terrain, `WorldTerrain`
(`:kit`, one per level) reads the world for it:

| Class | Tells |
|---|---|
| `Terrain` | what a block is to a body (`OPEN`, `SOLID`, `WATER`, `HARM`), whether it hides one (tall plants, a bush) or is a fence no step goes over, and a column's height with and without leaves |
| `Sight` | whether a straight line between two points is free |
| `Footway` | how far a straight walk gets over the ground as it lies, how much it climbs and drops, what stops it, and whether a body of some width has room on it; whether a hunter gets to a place at all, on foot or swimming, or only a long way round |
| `Escape` | where to run from threats: the best of 12 directions by 3 distances and the shelter near by, on rock a place its threats cannot follow to, with its reason |
| `Grab` | where a leap or a strike under way has to go to land on prey that runs off, and whether it would (no terrain read) |

Nothing is stored about the terrain, so nothing can be out of date: a read goes to the game's own chunk and costs 12 to
22 ns, a height 11 to 15 ns, with a cold cache on the build PC. What is not loaded is solid, and nothing is loaded for it.

## What harms

`Harm` (`:kit`) says which blocks harm an animal, so every way it goes by itself keeps out of them: what burns (fire, a lit
campfire, magma, lava), a cactus, a berry bush and powder snow. The game's path search reads its own price for each of
these, which `AnimatedMob` sets to none for fire. Straight walks, runs, leaps, falls and landings ask `Harm` or the
terrain's `HARM`. One that is hungry or flees keeps out all the same. An animal immune to fire minds nothing that burns.

- A straight walk keeps out only of what kills, burning blocks and powder snow, as food may lie among berry bushes.
- Others of its group that crowd in do not shove an animal into what harms it, into water or over an edge: it stands
  its ground on that side. One that falls is not shoved on either where it would then miss the ledge under it or slide
  off it (`Downhill.rests`, see [ground and water](ground-and-water.md)).
- One that stands in what harms it leaves by the shortest way, at its fastest gait and before anything else it does: to the
  nearest free ground within 8 blocks, a block up or down. With none there it looks again after 2.5 s, or at once from
  another block. Thorns do not drive it out while it eats, or is about to, with its mouth at its food there. In water, in the air and on a tree it does not look.
- A wither rose and dripstone are not known as harm yet, nor magma to an animal that walks on the bottom of a water.

## Rules for a planner

- It is plain Java on a `Terrain`, so that a unit test tries it on a made-up mountain or forest (`Land` in the tests).
- It looks when something is decided, or every few ticks spread by the animal's id, never each tick, and it says in its
  documentation how many blocks it reads at most.
- It scores a handful of candidates and takes the best; it keeps to its last choice unless another is clearly better.
- The game's path search is asked once, for the way that was chosen, never to compare ways.
- What a species can do comes from its plan and its size. No species names, and no random number where a score will do.
