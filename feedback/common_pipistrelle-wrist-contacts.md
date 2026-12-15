# `measure` checks only legs, so a bat's wrists slid unseen

Update 1 of common_pipistrelle (#253). The crawl stands on the hind feet
and on the wrists of the folded wings. `measure --animation walk` lists
only the parts with "leg" in their name, so its slide and sink figures
covered two of the four contacts. The wrists, keyed by hand in `build.py`
as a pitch of the folded wing, had slid the whole stance since the mob was
made (0.51 texel at the old 0.04 blocks/s; 1.02 at the new speed before
the fix): with Blockbench's order, x turns the wing about its own span,
which only twists it.

To see it, I called `gait.contacts(bbmodel.load(...), "walk", {"wing_right":
(0.75, 0.75), ...}, stride)` from a scratch script. Its "lowest corner"
also misleads on a part with a long bottom edge: the corner jumps between
the front and back ends as the wing tilts, so the figure was 0.40 for the
old walk and 0.96 for the new one, neither being the wrist's real slide.
I followed one chosen point instead (the front bottom corner).

What would help: a card setting (for example `[walk] contacts = { wing_right
= "front bottom", ... }`) or a rig field that names the parts a gait
stands on that are not legs, and which point of them touches. `measure`
would then report their slide and sink beside the legs'. A bat, a
pangolin on its knuckles, or a seal on its flippers would all use it.
