# measure's 8 frames hide a short foot stamp

`measure --animation alert` prints foot heights at 8 frames over 3.2 s, one every 0.46 s. The stamp of
the front foot lasts 0.25 s and fell between them: the default table showed no foot below the ground,
though the old idle's stamp had gone 0.16 texel in. Only `--frames 300` and a scan for the lowest value
showed it (now -0.01).

What would help: `measure --animation` printing, for an action, each leg's lowest point over the whole
clip sampled densely (as `joints` does at 20 per second), besides the frame table.
