# Feedback: walrus

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (one long session with one context summary, then a second day for the forms)
- Rounds: concept 1, model 2, texture 5, animated 2 (plus the forms, 0 notes)

## What worked well

- `joints <id> --animation <name>` found every real clip before the
  contributor did: the neck going into the chest when the head was
  lowered or swept in `eat_ground`, the fore flippers going into the
  chest in `swim`, and the box legs going through the body in a sideways
  sleep. Each had a time and a point, so the fix was one position offset
  or pose change.
- `measure --animation` on a loop section printed the seam's jump and
  kink. That caught the scratch burst starting at full speed, a kink of
  240 degrees per second, which a single picture would never show.
- `gait.walk` with `body_motion` and the foot table: the warning about
  hind leg splay at roll 2 led straight to roll 1.2. Foot figures per
  leg made "is the run sinking" a number (0.16, then 0.14 at swing 10).
- `ascii --stats` and its largest one-colour square found the flat
  patches on the hips that the texture notes had caused, before the
  contributor saw them.
- Writing the forms as tables of boxes per form, with `make_poses(f)`
  scaling the poses' texel moves, kept all 13 animations working on the
  cow and the calf with two small geometry fixes.

## What did not work

- `next` found no ideas because the Idea Action runs had been cancelled;
  it took a manual `gh run rerun`
  ([walrus-idea-action-cancelled-in-bursts](walrus-idea-action-cancelled-in-bursts.md)).
- `joints` cannot check a form, so the forms' clips had to be found with
  a throwaway script ([walrus-joints-no-form](walrus-joints-no-form.md)).
- The review page broke silently after merging main under the running
  server ([walrus-review-page-stale-after-merge](walrus-review-page-stale-after-merge.md)).
- `refs --search` crashed on the Windows code page (cp1252) and needed
  `PYTHONIOENCODING=utf-8`; Wikimedia Commons then sent rate limits
  (HTTP 429) after a few searches. This is noted in
  [red_deer-refs-search-codepage](red_deer-refs-search-codepage.md).
- In the first session I gave the review address too late; the
  contributor had to ask for it twice. The guide says it clearly; I did
  not follow it at the start.
- The worktree sandbox refused long compound bash commands, so I wrote
  more scratch scripts than the work needed.

## Tips and tricks

- Formulas are called with numpy arrays of times: use `np.where` and
  switch a wave on where it is at 0, never `if t > ...`.
- For a burst inside a loop section, use one-sided strokes
  (`A * sin(pi * t / T) ** 2`): they start and end with no speed, so the
  seam has no kink.
- For a heavy animal whose belly sits low, `own_scale` the front body
  part only in `breathe`. Scaling the parent that carries the rear part
  as well doubles up its scale keys.
- A sideways roll for sleep does not work with box legs on a wide body:
  every angle pushed the legs through the body. Lying on the belly with
  the legs spread 60 to 70 degrees outward is clean and true to many
  animals.
- Make a pose's texel moves and `about=` points functions of the form
  (`make_poses(f)` with the form's scale, belly height and hip point).
  Then one set of animations fits every form.
- A gait's loop is one stride, so a request for "less even" motion can
  only be met inside the stride: give `body_motion` functions with a
  second harmonic (a fast rise, a slow sag) and the head an off-beat bob.
- When a reviewer shows a picture of another mod's texture, take only
  the direction from it (warmer, calmer, clearer folds) and say why on
  the page; the contributor accepted that.

## Problems found

- `joints` has no `--model` while `measure` and `preview --camera` do
  ([walrus-joints-no-form](walrus-joints-no-form.md)).
- `preview <id> --model <form>` without `--camera` writes nothing new
  and prints "unchanged mobs/<id>/preview/turnaround.png". It looks like
  it worked, but `--model` only applies with `--camera`; the option could
  refuse instead. Two `--camera` renders of different models with the
  same camera also overwrite one file.
- The review server shows no error when the tools change under it (see
  above).
- #253 (PR #405): the lurch was 1.5 times too slow for its plan: swing 9 -> 10 degrees, cycle 0.6 -> 0.44 s, stride 0.51 -> 0.57 blocks, 1.28 blocks/s. The hind right sink grows with the swing (0.13 at 9, 0.15 at 10, 0.16 at 11 degrees) and does not move with the body's heave, pitch or yaw, so the swing stays small and the cycle carries most of the change. Not seen in game.
- #253 swim (fin method trial): the clip length comes from 0.7 body lengths a beat, an estimate, not a measured stride; only in-game playback at plan speed can tell whether the beat matches the distance covered. Nobody has seen it in the game.
