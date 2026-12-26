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

## Rules for a planner

- It is plain Java on a `Terrain`, so that a unit test tries it on a made-up mountain or forest (`Land` in the tests).
- It looks when something is decided, or every few ticks spread by the animal's id, never each tick, and it says in its
  documentation how many blocks it reads at most.
- It scores a handful of candidates and takes the best; it keeps to its last choice unless another is clearly better.
- The game's path search is asked once, for the way that was chosen, never to compare ways.
- What a species can do comes from its plan and its size. No species names, and no random number where a score will do.
