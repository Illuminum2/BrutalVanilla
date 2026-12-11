# common_pipistrelle: a roost that is not the rest pose

The idea wants `land` to end hanging from a ceiling, `sleep` to hang, and
`take_off` to start from the hang. `check` wants every action to start
and end at rest (or at the vocabulary's fixed `from`/`to`), and a bat's
rest pose must be on the ground for the crawl, so the approved concept
could not be built. The contributor chose a new action `roost`
(fly to fly) holding the whole hang; `sleep` is now missing (a rig
warning) and `take_off`/`land` are ground versions.

What would help: the bird rig's `wanted` could accept `roost` in place of
`sleep` for bats, and the bat idea (and later bat ideas) could name
`roost` instead of `land`/`sleep`/`take_off` from the ceiling. The game
code needs to play `roost` when a bat reaches a ceiling.
