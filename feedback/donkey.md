# Feedback: donkey

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (one context compaction in the middle)
- Rounds: concept 2, model 2, texture 11, animated 1, variants 3 (one note, three rounds)

## What worked well

- `notes --resolve` recording a diff per answer made the two revert requests
  (note 8: neck shortened, note 14: muzzle shortened) a one-line
  `git apply -R mobs/donkey/review/changes/<hash>.diff`, with later changes kept.
- `measure --animation` foot tables. The walk and run were right after the
  first `gait.walk` call: slide 0.02 and 0.14, touchdowns where the gait
  table said. They checked the foal's sleep frame by frame when the pose
  tools could not.
- The seam numbers in `measure` (jump and kink) found the bray's loop
  section starting mid-pump. Moving it to [1.0, 4.6] took the kink from
  5.8 to 3.2 degrees/s.
- `joints --animation` found the sleep poses' legs crossing under the body
  before the contributor saw them.
- The bison's form pattern (a size table per form, poses scaled by leg
  length) moved over to the donkey almost unchanged. Turning the body into
  a `measures()` dict also kept the approved adult byte-identical:
  elements, outliner, animations and the first texture compared equal
  after the refactor.
- Update 1: `behaviour_check.py speeds` and `measure --animation run` together settled the retime in two builds: one for the stride, one for the cycle.

## What did not work

- The texture stage took 11 rounds, mostly model changes on its tab: the
  mane and neck crest (notes 6, 8, 9, 10) and the muzzle-skull joint
  (notes 11 to 14). Short notes like "move this one voxel forward" or
  "angle this down like it was before" needed a question each time to
  find out which box was meant.
- Note 16 took three rounds. I first read "the neck clips through" as the
  neck's underside leaving the chest's bottom edge, and fixed that on both
  models. The actual clip was the mane's buried bottom swinging up
  through the chest's top. `joints` did not flag it: it measures
  penetration as depth to the nearest face, and a box that passes right
  through the chest's top and out reads as shallow (0.36 texels).
- `joints` has no `--model`, and `measure --pose` with `--model` uses the
  main model's poses on the form
  ([donkey-joints-no-form-model](donkey-joints-no-form-model.md)).
- Commons rate limiting on `refs --add` (429), which needed retries
  ([alpine_ibex-refs-rate-limit-message](alpine_ibex-refs-rate-limit-message.md)).
- The idea mentions saddle and chest layers, which the pipeline has no
  definition for ([donkey-saddle-chest-layers](donkey-saddle-chest-layers.md)).
  It also points to a horse build script that does not exist
  ([donkey-rework-idea-gaps](donkey-rework-idea-gaps.md)).
- Update 1: the lying-down change (#346) and the run retime (#253) went to the page in one handover. Ship followed 27 s later, so the page does not show which of the two was looked at; one handover per change would.

## Tips and tricks

- For a head that must reach the ground over the forelegs on a short
  neck, scan neck and head angles in a throwaway script. Use
  `brutalvanilla.geometry.cube_matrices(model, offsets)` and print, per
  pair:
  - the lowest muzzle point;
  - the depth into the forelegs;
  - the lowest neck point just in front of the chest's front face;
  - any neck or mane point above the chest's top behind its front edge.
  All four together settle the graze in one pass. The clip note
  `docs/mobs/clips/graze.md` now says so.
- A part sunk into the body at rest (a mane, a neck base) needs only as
  much depth as the rest pose and the gaits need. In a far-reaching pose
  the buried end swings out of the other side. Trim the buried part and
  measure the rest overlap afterwards: the mane needed 1.6 texels, not 5.
- Equids get up front end first. Turn the push-up and sitting poses about
  the rump's lower back edge (`about=`), with the body lowered by
  `pos`, so the rump stays on the ground.
- Folded 3-wide legs on both ends of a short body collide. Moving the
  folded forelegs 1 texel in and the hind legs 2 out lets them pass.
- For a form, compute the poses from a function of the form, `poses(form)`,
  with every `pos()` scaled by the leg-length ratio. `POSES` stays the main
  model's, for `preview --pose`.
- Update 1: retime a gallop by its duty and swing before its cycle. Duty 0.32 -> 0.25 and swing 24 -> 28 took the stride 2.44 -> 3.63 blocks; then the cycle 0.6 -> 0.48 s hit the plan's 7.6 blocks/s. Tie every wave period in the clip to the cycle constant, or the head and tail drift off the stride.

## Problems found

- `measure --model <form> --pose <name>` silently applies the main
  model's `POSES` to a form and reports feet up to 3 texels under the
  ground that the real clip never has. Either refuse, or take the form's
  poses.
- `joints` did not flag the mane coming out through the chest's top in
  the graze (1.35 texels out, reported as penetration 0.36). It is a clip the contributor sees at once from
  above. A check for points of a child part exposed on the far side of
  its parent's box, not only penetration depth, would catch it.
- Update 1: `measure` and `joints` take a form as `--model donkey_young.bbmodel`, not `--form young` (which `build` takes). The two spellings for one thing cost a retry.
