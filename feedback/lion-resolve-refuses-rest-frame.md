# notes --resolve refuses a change that is not at the note's frame

Notes 6 and 7 were written on `eat_ground` paused at its last frame (4.80
of 4.80 s), where the clip is back at rest. The change they asked for
(the mane and head during the hold) is invisible at that frame, so
`notes lion --resolve 6` said "Change the model and build it first" and
I had to answer with `--force`. Note 8 on the Variants tab was written
on the main model while the coat I changed was `pale`, and was refused
the same way.

What would help: when the note's animation is an action, compare the
whole clip (or say "the note's frame is at rest: the change may be in
the clip's middle; answer with --force") instead of only the clicked
frame; and say which model and coat the note was on, so the agent sees
that a coat change does not show there.
