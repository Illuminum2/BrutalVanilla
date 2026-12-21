# Bison: the hit parts left the legs unhittable

The client check of row G on #385 found that neither the bison's front nor
its hind legs could be hit: both pairs stand outside the 1.0 collision box
(forelegs 0.56 to 0.94 ahead, hind legs 0.44 to 0.81 behind, measured), and
the head and rump parts began at 0.8 and 0.7 high, above them.

docs/mobs/hitboxes.md says "no boxes for legs" and "do not reach to the
ground under a head", and its worked example and lab table use the old
bison numbers (a hit under the chin should miss). On a long mob whose legs
sit outside the square box, those two rules together leave the legs a miss
for the player who punches a leg at close range, which felt wrong in game.
The update first lowered both parts to the ground; the contributor chose
to keep the guide's rule that a hit under the chin misses, so only the
rump part now reaches the ground (hind legs hittable) and the forelegs,
which sit under the chest outside the box, stay a miss. With at most two
parts there is no way to cover the forelegs without the space under the
head.

What would help: say in hitboxes.md that legs outside the collision box
belong in the nearest part (bottom = 0), and update the worked example and
the lab table to the new bison numbers once this is merged.
