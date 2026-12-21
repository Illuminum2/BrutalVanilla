# Feedback: common_frog

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the first ran out of context during the animation stage and was continued from a summary)
- Rounds: concept 1, model 11, texture 3, animated 2, variants 8 (notes 18 to 25, one question)

## What worked well

- Update 1: `measure --animation eat_ground` reports the split and the seam (jump and kink) at once, so a new loop section around an approved one-shot needed no picture to check.
- #253 swim: lengthening only the kick (0.3 -> 0.47 s) inside the kept 1.4 s cycle took the swim from 1.35 to 0.87 blocks/s (plan 0.86) with the poses and `joints` unchanged; the tadpole's tail beat is untouched. The contributor took it at the first look.
- Gait update: cycle 0.7 -> 0.88 s with duty 0.45 -> 0.56 took the run from 2.14 to 1.70 blocks/s (#253, plan 1.7); slide 0.03, sink 0.
- `measure`'s per-leg slide and sink, on a walk that is not made by
  `gait.walk`: it read the planted feet of a hand-keyed hop correctly and
  showed the 1 to 2 texel toe sink that the picture did not.
- `notes --resolve`'s evidence line (pixels changed around the clicked
  point) caught answers that changed nothing; `--force` for notes without
  a point.
- `joints --animation` on swim and eat_ground: no surprises reached the
  contributor in the animation stage, which took two notes.
- The Variants tab: the contributor went through every form and coat
  pairing and every clip quickly, which is how the tadpole's clips got
  noticed.
- `check` naming each texel outside the card's ramps by cube, face and
  position: adding a coat's ramp to `palettes` was the whole fix.

## What did not work

- Update 1: the feed's "needs a hold loop" rule in `tools/ground_plan.py` was only found by the behaviour work (#447), long after the clip was approved; `check` does not warn that a plan's feed action has no loop section.
- The front legs were hidden under the head and nobody noticed until the
  texture stage; no tool reports a rig part that cannot be seen from
  outside ([common_frog-hidden-legs.md](common_frog-hidden-legs.md)).
- The gait tool has no hop. A frog's walk and run had to be written as
  timelines with a body sliding back during stance
  ([common_frog-hop-gait.md](common_frog-hop-gait.md)).
- A form must carry every clip of the main model. The tadpole got four
  rounds of notes (18, 20, 22 to 24) asking to remove clips it cannot do,
  ending in empty clips and a question
  ([common_frog-form-clips.md](common_frog-form-clips.md)).
- Placing the front legs took eight notes (5 to 15) of one-texel moves
  and angle changes. I should have asked with options after the third,
  as the skill says.
- A context summary in the middle of the animation stage: what was done
  and what was pending survived, but the numbers behind earlier answers
  had to be read back from `notes`.

## Tips and tricks

- Update 1: to give a one-shot action a hold, keep the approved strike unchanged and put it inside the loop between two identical watch poses held still: the seam is then clean by construction.
- Gait update: to slow a hop, lengthen the sit and keep the stride and the air time (here 0.39 s). The leap stays the same and does not turn into slow motion.
- A frog: body 6x3x5 with the head the torso's width, the jaw as the
  throat (its own scale for breathing and croaking, no throat box), hind
  legs as thigh plus a long flat foot folded beside the body.
- A rotation that must keep one edge on the ground (a leg rolled
  outward) goes on a part of its own pivoted on that edge (`*_tilt_*`),
  so the joint pivots stay free for the animations.
- A hop as a timeline: during stance the body moves back linearly by
  stride x duty / 2 each way, so `read_stride` reads the stride from the
  planted feet and slide is 0. In the air, add the arc as
  `height * sin(pi * t)`. Keep a hind foot level in a short hop, or its
  toes go through the ground.
- `own_scale` and `between` take absolute values: write a scale as
  `1 + between(...)`, since a scale of 0 divides by zero.
- A tongue that shoots from a dipped head: turn it up against the jaw
  and head, or it goes into the ground.
- A coat ramp for a frog: the contributor wanted muted colours (green at
  saturation about 0.25, a muddy grey-brown with warm hues throughout),
  not the saturated first try.
- A larva form (a tadpole): ask early which of the main model's clips it
  should have at all, before making any.

## Problems found

- Update 1: `check` could warn when a behaviour's feed, rest or watch action names a clip without `loop` in `[play]`, as `tools/ground_plan.py` requires.
- Gait update: `measure common_frog --animation run --model common_frog_young.bbmodel` ends in a numpy traceback (`zero-size array to reduction operation minimum`): the tadpole has no legs. `check` passes it.
- `check` requires every main-model clip on a form
  (`tools/brutalvanilla/check.py`, `check_variants`), but the guides say
  nothing about a form that cannot do an action. Empty clips pass, which
  means the rule only checks names.
- Play data (loop sections, hurry) is read from the main model only, so a
  form's clips have to keep the main model's lengths. No guide or check
  says so.
- `preview --model` takes a bare file name (`common_frog_young.bbmodel`)
  but refuses a path (`mobs/common_frog/common_frog_young.bbmodel`), with
  an error that doesn't say which form it wants.
