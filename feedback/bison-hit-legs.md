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
The update lowers both parts to the ground, so the space under the chin
(0.94 to 1.65 ahead, below 0.8) now counts as a hit.

What would help: say in hitboxes.md that legs outside the collision box
belong in the nearest part (bottom = 0), and update the worked example and
the lab table to the new bison numbers once this is merged.
