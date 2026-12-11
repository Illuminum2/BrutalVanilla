# brown_throated_sloth: a walk for limbs that lie flat

## What happened

The sloth cannot stand, so its rest pose is a sprawl: the arms lie
forward along the ground and the hind legs back, each turned out 15
degrees (a rest rotation on the leg parts). `gait.walk` refuses legs with
a rest rotation and assumes a column turning about its hip, so the crawl
had to be keyed by hand: each limb slides back along the body's side
while its claws are down (a position key, the shoulder working in its
socket) and lifts and reaches forward in the last quarter of its cycle.
`measure --animation walk` checked it well (slide at most 0.09 texel,
sink 0.11), and the stride was read from the keys.

## What would help

A note in animating.md (the walk) that a crawling or sprawling animal
keys its limbs by position, with `measure` as the check; or a gait
helper for limbs that slide rather than swing.
