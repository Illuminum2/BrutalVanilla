# The ear flick's sign: the bear's flicks forward

While moving the coastal bear's ear flick out of its old `idle`, I tracked the top front corner of
the right ear (`geometry.posed_quads`, the ear's box 2x2x1 standing on its back lower edge on top
of the skull): at `rot(-18)` it moves from z -17 to -17.57 (forward, towards the snout), at
`rot(18)` to -16.33 (back, towards the tail). The old idle, the bear's `gestures` and the example
in `docs/mobs/animating.md` (*Gestures*) all use `x=twitch(0.05, -18)`, so on an ear built like the
bears' the "flick back" goes forward. The coastal bear now uses +18.

What would help: the example in *Gestures* and the `ear_flick` clip note could say plainly that
the sign follows the ear's box (as the rhinoceros line does) and give the one-line check, or
`measure` could print how far a gesture moves its part's farthest corner, and in which direction.
The bear's `ear_flick` (`mobs/bear/build.py`, `gestures`) looks like it flicks forward; not
changed here, as it is another mob.
