# common_pipistrelle: a roost that is not the rest pose

The idea wants `land` to end hanging from a ceiling, `sleep` to hang, and
`take_off` to start from the hang. The vocabulary fixes `from`/`to` per
name for every mob (`take_off` from rest, `land` back to rest), so a bat
cannot say that its `land` ends in the hang and its `take_off` starts in it.

What would help: a per-mob `from`/`to` in the card's `[play]` table, or a
core `hang` (or `roost`) pose/action that the game holds between `land`
and `take_off`, for bats and any later clinging animal.
