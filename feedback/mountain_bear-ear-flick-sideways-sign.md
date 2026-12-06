# The ear flick's sideways sign: the coastal bear's right ear flicks in

Checking the mountain bear's ear flick with `geometry.cube_matrices` (the ear tip's top centre,
`ear_right` turned alone): `rot(18, 0, 0)` moves it 0.95 texel towards the tail (back, as the
coastal bear found), and `rot(0, 0, -10)` moves it 0.53 texel towards +x, out on the right ear;
`rot(0, 0, 10)` moves it 0.51 texel in. So "out" on the right ear is `z=twitch(0.05, -10)`, the
sign `docs/animating.md` (*Gestures*) uses (`("right", -1)`).

The coastal bear's `gestures` (`mobs/coastal_bear/build.py`) uses `("right", 1)` with a comment
"+z on the right ear out"; the same check on its model gives 0.35 texel inwards (-x) for
`rot(0, 0, 10)` on `ear_right`. Its right ear flicks back and in, its left ear back and in too.
Not changed here (another mob).

What would help: the `ear_flick` clip note could give the one-line corner check for both axes,
or `measure --animation ear_flick_right` could print how far the part's farthest corner moves and
in which direction (towards the tail, outwards).
