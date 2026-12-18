# Feedback: polar_bear

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1, model 9, texture 8, animated 0, variants 5 (all on the eating neck)

## What worked well

- #253 swim: one cycle 1.2 -> 0.57 s with the 32-degree forepaw stroke kept took the swim from 1.24 to 2.61 blocks/s (plan 2.6). A 40-degree stroke at 0.7 s was tried first and dropped: the forelegs went 0.2 texel deeper into the chest and the cub got a new `joints` CHECK. The contributor took the timing-only version at the first look.
- `measure --animation walk|run --model <form>.bbmodel`: the forms' feet checked in numbers at once
  (slide at most 0.05 texel on every form), so the forms needed no walk rounds.
- `build --compare` after every geometry change: it said in one line that the texture stayed (14 of
  14 cubes unchanged) when the neck was restructured.
- The bison's form layout (a BODY table, `FIT` scaled by the legs, `P()` for positions) carried over
  directly: old and young play every clip with the adult's angles.
- Porting the brown bear's animation code (`mobs/bear`) gave walk, run, rear, sleep and attack in one
  pass; `joints` then found the few clips the new neck caused before the reviewer did.
- A questions-file with options settled the long model discussion (note 15: "bear layout, scaled up")
  after eight rounds of single-box changes.

Update 1: run 2.11 -> 7.32 blocks/s (plan 7.3) with the bear's change (swing 18 -> 30, duty 0.35 -> 0.28, cycle 0.6 -> 0.36 s); feet slide <= 0.09 texel, walk untouched, Ship without notes.

## What did not work

- The eating neck took five rounds (notes 18, 20, 21, 22, 24). I followed animating.md's "clips and
  gaps" to the letter (a hidden filler, then a filler turning at its own rate), and the reviewer
  rejected both: a filler that turns less than the neck rises above the neck's top line, and the two
  boxes read as two necks. What they wanted from the start was one neck part, carrying the head,
  pivoted at the chest's front. The guide presents fillers as the fix; it should name this first.
- Model stage: about eight rounds of moving single boxes (neck, waist, three-part body) before the
  reviewer asked for the brown bear's layout. Starting from the closest merged mob's part list,
  scaled, would have saved most of them.
- `joints` has no `--model`, so the forms' joints could only be looked at in pictures
  ([polar_bear-joints-no-forms](polar_bear-joints-no-forms.md)).
- `notes --resolve` refused real changes on same-coloured faces; `--force` every time
  ([polar_bear-resolve-refuses-real-change](polar_bear-resolve-refuses-real-change.md)).
- `refs --add` hit Commons' rate limit with no retry ([polar_bear-refs-rate-limit](polar_bear-refs-rate-limit.md)).
- `ship` stages the feedback note and `review/notes.json` before its pull; when that pull stopped on
  a conflict, the workflow's `git merge --abort` reset both: the never-committed note was deleted and
  the contributor's Ship (and two note acceptances) vanished from `notes.json`, so Ship had to be
  pressed twice. `ship` should pull before it stages anything, or commit first.

Update 1: nothing new; the bear's recipe carried over unchanged.

## Tips and tricks

- A head that goes far down (eating, grazing) on a mob with a short neck: lower the front with the
  body first (10 degrees about the hind hips, forepaws 24 forward, `ground=True`), then make the neck
  one part on the body that carries the head, pivoted where its top leaves the chest's front, and
  bend the head further on it (neck 14, head 20). Neck surface coming out of the chest: 146 -> 18
  square texels, no gap. Moving every old `head` key to `neck` kept the other clips unchanged.
- To compare variants of a pose in numbers, a small script over `joints.boxes`/`joints.pose`
  measuring how much of a cube newly shows (and of which face) answers "it sticks out above"
  far better than renders; env-var knobs in `build.py` let a shell loop try a grid of poses.
- `joints` over all animations takes 5 minutes or more on a 15-box mob: run it in the background, or
  per `--animation`.
- Run `preview` after `build` before `check`, or `check` reports a stale turnaround.
- Polar bear numbers: adult 16 x 21 x 37 texels on 6x11x6 legs; cub 10 x 14 x 25 on 4x7x4 legs,
  skull 6x6x5 (head 0.6 of the body's width); old form 2 wider in chest and rump on lynx_cream.

Update 1: the bear's numbers (swing 30, duty 0.28) fit its sibling as they are; only the cycle changed, from stride / plan speed (2.64 / 7.3 = 0.36 s). Build HEAD's build.py once and diff `joints --animation run` CHECK lines to tell new contacts from old.

## Problems found

- docs/mobs/animating.md, "Clips and gaps": offers only repositioning and fillers; a neck part that
  carries the head (as the bison's neck does, but as the parent) is the fix a reviewer may expect.
- `joints` cannot check a form's model (above).
- Notes deleted by the reviewer give `no note #N` on `--resolve` without saying they were removed.
- Two mobs in work at once both write `docs/mobs/clips/<name>.md` for a new clip (here eat_ground,
  with the domestic cat): the second to merge always conflicts.

Update 1: in the faster gallop the left foreleg's top now also dips 1.26 texel into the chest (the other three legs did before, up to 1.66 now); no gaps.
