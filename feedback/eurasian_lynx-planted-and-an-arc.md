# A planted timeline cannot hop

What happened: the brief made the lynx's `pounce` a hop on the spot like the ibex's `leap` (the
body lifted in an arc). The old pounce kept the hind feet on the ground with
`Timeline(planted=("hind_leg_right", "hind_leg_left"))` through its crouch and wiggle. `planted`
holds for the whole timeline, so with the arc added to the body the planted legs would be solved
to stay on the ground while the body flies. I dropped `planted` and gave the crouch's legs their
angle by hand (`rot(6.5) + pos(0, 1.7, 0)` for the body's shift of 0.8 back and 1.5 down, found
by trying until `measure --pose crouch` showed the feet at 0.02), and relied on `ground=True` for
the rest; the wiggle's yaw now moves the feet a little sideways.

What would help: `planted` for a stretch of time (`planted={"hind_leg_right": (0, 1.3)}`), with
the legs blending out of the solve before take-off and back in at touchdown; or a sentence in
`docs/mobs/clips/leap.md` that a hop cannot be planted and how to set a crouch's legs without it.
