# The hurry stretch cannot start close to the loop when waking changes the pose

**What happened.** The wild boar sleeps on its side; waking, it lifts its
head off the ground and looks round (`HEAD_UP`: the head 24 degrees of yaw
and 18 of roll from the sleeping pose). The sleep note says the hurry
stretch is the getting up alone, "no look round before it", and
*Hurrying an action* says its start is "close to the loop's poses, so the
crossfade into it is small". Both cannot hold here: the stretch starts at
10.4 s from `HEAD_UP`, and a threat during the loop section crossfades the
head through 24 degrees in 0.1 s. Starting the stretch at the loop's end
(8.8 s) would put the look round inside it.

**What would help.** A line in `docs/mobs/clips/sleep.md` for an animal whose
waking pose differs from its sleeping pose: either start the stretch at the
loop's end and accept the look in it, or keep the look out and accept the
crossfade, or ask for the waking to be a small move. `check` could also
print how far the stretch's start is from the loop's end pose, as it does
for the stretch's end.
