# Blubber

## What it is

A slab of blubber cut through the skin: food that sea mammals drop,
eaten raw or cooked on a fire or in a furnace. A cut of its own, not a
vanilla item.

## Look

A thick rounded block lying on the diagonal, as vanilla's meats do. In
cross-section it shows three bands: a thin dark skin along the top, a
thick pale layer of fat filling most of the block, and a thin strip of
dark red meat along the bottom. The thick pale band is the feature: it
must read as fat on meat, not as `slime_ball` (a round blob of one
colour) or `porkchop` (meat with a thin fat rim).

## Family

One drawing for all 6 members: 3 animals, each raw and cooked. A
member swaps its animal's flesh ramp; skin keeps `meat_skin_dark`, fat
keeps `meat_fat_blubber`. Orca has no meat strip (blubber only). Cooked
swaps in the cooked flesh and `meat_fat_cooked` and may add a few
texels of `meat_browning` on the edges; the silhouette stays the same.

## Crafts into

A blubber block, crafted from these items: one block for all animals,
the pale blubber colours without the skin and meat, a whitish block in
the spirit of slime and honey blocks (and the sulfur cube's style). It
is an asset of its own and needs the placed stage, which the item
pipeline does not have yet, so it is not made here.
