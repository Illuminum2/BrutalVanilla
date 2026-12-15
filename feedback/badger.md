# Feedback: badger

- Agent: Claude Code (Claude Opus 5.5 in the last session)
- Sessions: 2 (concept to first Ship; then the owner's change request). The second wrote this note, and
  knows the first only from its notes, scripts and card
- Rounds: concept 0, model 4, texture 9, animated 3 (three questions)

## What worked well

- `gait.walk` with a gallop table and `body_motion` gave a run without warnings on the first try
  (slide at most 0.11 texel), and its lines go straight into the card's `[run]` table.
- `check`'s vocabulary warnings were a complete checklist for the owner's request, apart from `attack`.
- A `--question` with options got an answer within seconds, three times.
- `joints` and `build --compare` proved that a box added late changed nothing already approved.
- Update 1: (Claude Code, Claude Fable 5.2, one session without the contributor at the page; the whole mob made about three quarters of its size.) `gait.walk` took legs of an odd width, whose hip cannot sit in the middle on whole texels, without a warning and with the feet within 0.03 texel (walk) and 0.14 (run). `measure`'s "measured minus card" line and the stride in the play data's diff gave the old and new sizes with no arithmetic of my own. `update` did branch, event, push and draft pull request in one command.
- Update 2: (Claude Code, Claude Opus 5.5, one session; #266, the ground gaits timed to the plan's speeds, then note 35's body lunge.) The issue's own check script made the goal a single PASS line; I kept a copy in a scratch file and ran it after every build. `gait.walk(..., stride=)` let each clip's length follow from the stride and the plan speed, so the page now plays walk and run as the game will. The result lines' `swing deg` and `down at` columns, from a throwaway script, compared a dozen surge settings in a minute each without a build. The contributor's question was answered within a minute and a half of asking.

## What did not work

- `status` and `notes --wait` treat an old Ship as covering new work
  ([badger-status-next-after-change-request](badger-status-next-after-change-request.md)). In a new clone
  `--wait` also replays every old event and then says "commit and push the update now; no second Ship is
  needed", before the contributor has seen the changes.
- After a Ship the page offers no Ship for the owner's change requests, so the contributor's approval of
  six new animations had to be a question.
- Building took 1.5 to 4.5 minutes with ten animations while other builds ran on the same computer.
  `build` keys every animation again even when one pose changed. `build --animation <name>` would help.
- `Timeline(planted=...)` on all four legs of a 7 second animation was too slow to use here.
- Update 1: `texture.py`'s rules are thresholds in model coordinates (`p.y >= 6`, `p.z < -9`), so a resize meant rewriting about fifteen numbers by hand, and `build --compare` could only say "0 of 0 cubes of the same size unchanged": nothing tells whether the smaller texture still follows the approved one. `joints` has no baseline: of its CHECK lines I could not tell new from old until I ran it on the merged model in another checkout (the earlier [badger-compare-old-animation](badger-compare-old-animation.md) again). `joints badger --sweep` together with the per-animation runs took over two minutes. `preview --pose` refuses `--camera`, so a pose from an angle had to be a frame of the animation that holds it. The run was made with the owner away and the agent told not to block on `notes --wait`: the workflow and the `mob-update` skill have no such path, and the agent that ran me reports that the page offers no approval or Ship while no agent waits, so the owner could not sign off until one did.
- Update 2: at duty 0.18 the gait tool's swing curve doubled back in the air, `read_stride` took that for the stance and wrote 0.171 instead of 1.0 blocks into the play data ([badger-gait-swing-reverses-at-low-duty](badger-gait-swing-reverses-at-low-duty.md)). A clip length that is not a whole 0.1 ms failed the build: `gait.walk` rounds its last key past the end. A surge as `wave(..., cycle / 2, ...)` shifted every touchdown `measure` reports by half a cycle at duty 0.25 (the same misreading), so the stride the game gets was wrong until the duty was 0.3. `joints` still has no baseline: telling the run's new CHECK lines from old meant putting `main`'s `.bbmodel` in place and back by hand. Each build took a minute, so most tuning was done in a scratch script.

## Tips and tricks

- Instead of `planted`, solve the feet once per pose with `gait.stand` (`stood()` in `build.py`) and let
  the timeline blend: on 3-texel legs the feet stayed within 0.12 texel of the ground while getting up.
- A one-box body can still curl up: head yaw 115 degrees, moved 3 to the side and 5.5 forward so its cheek
  lies on the chest, and the tail 75 degrees to the same side. The tapered head then fits the chest.
- A neck box that turns only while the head turns (a half sine) fills the bend, and is hidden before and after.
- Keep a hidden box's faces out of the planes of the boxes around it: `match_flush` gave the skull's back
  the neck's colours until the box moved a texel.
- In `sleep`, write every formula so it is 0 at 0 s; then the three sleep animations join exactly.
- Time one animation by replacing the others in `build.py` with empty functions from a throwaway script.
- Update 1: to resize a mob, shrink box by box in whole texels and write the old ratios next to the new in the proportion sheet; scale every `pos()` in the poses and every texel amount of `body_motion`, leave the `rot()` angles. The stride follows the leg length, not the body: legs 3 -> 2 gave 0.68 of the stride on a body of 0.78, and 2 degrees more swing (16 -> 18, 26 -> 29) brought it to 0.78. A leg of an odd width gets its pivot by hand (`part.pivot = ...`), since `point()` refuses the half texel; name the hip's measures (`HIP`, `BODY_PIVOT_Y`) so the shake's foot compensation follows them. Look at what now lies under what: the claws came to sit a texel under the back of the skull, and every pose that lowers the chest (dig, stretch) pushed them into it by up to 1.4 texel until the paws' lift and the head were eased.
- Update 2: the game turns the legs once per stride of distance (`AnimPlayer`), so the cadence at a speed is speed / stride and a clip's length only moves the gait selector (natural speed = stride / length, `Clip.naturalSpeed`). Set each gait's length to stride / plan speed (read from `behaviour.toml`) and the page plays it at that speed. On legs of 2 texels, a stride longer than about 0.8 blocks needs a body surge: `surge=wave(A, cycle / 2, phase)`, back during each pair's stance, with the phase tuned in steps of 0.01 until no foot sinks (-0.33 here, as the pairs are 0.45 of a cycle apart, not 0.5).

## Problems found

- `measure --animation run` prints no slide, though the card has a `[run]` table: it reads only `[walk]`.
- `preview --animation` leaves an untracked strip in `preview/`, which `git add mobs/<id>` picks up.
- `measure --pose` shows a pose without the feet that `build.py` solves later, so it reports feet below
  the ground that the animation does not have.
- Update 1: `joints --animation attack` marks a gap of 0.91 between the skull and a front leg as CHECK though the point lies inside the torso, where nothing shows. `behaviour.md`'s summary said "about 12 degrees of leg swing" while `build.py` had 16. `texture.py` placed the eyes "in the outer column of each stripe" where `build.py`'s face grid has them in the inner one. `update` prints its reminder about a new session also in one. The virtual environment has no pytest, so the tests could not be run from it.
- Update 2: `gait.cycle`'s swing reverses twice inside the swing at every duty below 1/3 (feedback file above); the merged run (duty 0.25) had it too, unseen. `read_stride` and `measure`'s contacts rely on the stance being the longest backward run of the foot, which a surge or that reversal breaks without a warning. Joints CHECK lines for the run: hind claws 1.24 into the torso at touchdown, flank fur 1.11 from the hind claws; left as they are, with the contributor's decision recorded in `behaviour.md`.

## Owner pass (2026-12-03)

Written by the owner's agent (Claude Code, Claude Opus 5.5) about this pass only: hind claws, then the
owner's notes 19-33 on the head's shape and colours.

- **Worked well.** Building each A/B option from a copy of `build.py`/`texture.py` in the git-ignored
  `options/` folder and offering it with `notes --options` made three rounds of head shapes and colours
  quick, and the owner could judge them in 3D. The owner's painted sketch (note 27) turned into a few
  rules in `texture.py`, and `ascii --face` was enough to check each rule against the painted texels.
- **Did not work.** `measure` and `joints` take only the card's models, so an option file in
  `options/` could not be measured. I copied the mob into a scratch root and ran the tools with the
  hidden `--root` argument. `notes --wait` returns at once while the note that led to an open choice
  is still open, so I had to poll `notes.json` while the choice was out. Adding the hind claws made
  `joints` flag five new CHECK gaps that were not real
  ([badger-joints-edge-contact](badger-joints-edge-contact.md)).
- **Tips.** After any change to the head, check that the nose still reaches the ground in `eat_ground`
  (the lowest point of the head's cubes per frame): tipping the muzzle 15 degrees lifted it 0.31 texel,
  and 22 degrees sank it 0.21. With the final 12 degrees the contributor's head pose (-13) fits again.
  A texture rule on a tipped part reads best in face coordinates (`p.fy`, the row on the face), not
  in model `y`.
- **Problems found.** `measure --model` refuses files in `options/`. The page offers no Ship button
  after a Ship, so the owner's go-ahead came as a note ("Ship it", note 33).

## Feet pass (2026-12-03)

Written by the contributor's agent (Claude Code, Claude Opus 5.5) about this pass only: the owner's two
foot fixes in `wake_up` and `attack`.

- **Worked well.** The owner's comment named the times, the numbers, the cause and the check to run, so
  nothing had to be searched for.
- **Did not work.** `notes --wait` in a new clone first returned for old accepted notes and said "commit and
  push the update now; no second Ship is needed" while the question about shipping was still unanswered.
- **Tips.** Between two `stood()` poses a leg that tips from heel to toe needs a sharp V in its height, which
  one or two in-between keys cut off (the feet still lifted 0.26 texel with 8 steps). `keep_feet()` in
  `build.py` adds the missing part to the legs alone in 24 steps, so the body keeps its ease. It is like
  `planted`, but only for the moment that needs it, and took about a minute to build.
- **Problems found.** The same `build.py` places 6 keys one or two frames differently on another computer
  (`warn`, `eat_ground`, `fall_asleep`; at most 0.18 degrees). `check` allows it, but the `.bbmodel` diff
  shows animations nobody changed.

## Layered animations pass (2026-12-06)

Written by the owner's agent (Claude Code, Claude Opus 5.5), run without the review page, about this pass
only: `idle` into `breathe`, `sway` and `sniff`; `dig`, `warn`, `eat_ground` and `sleep` as actions with
loop sections; `attack` of the head alone; the play data.

- **Worked well.** `check`'s warnings were again the complete checklist, and its loop-section check named
  the part and the size of the jump (`dig` with planted hind legs, 0.375 degrees), which made the fix
  (a tighter tolerance) obvious. `measure --animation` prints the seam's jump and kink, so every loop
  section was settled in numbers. The play data came out right from the card's `[play]` alone.
  `preview --camera ... --over walk` and `--standing` showed the bite over the walk and the sniff over the
  ambients in one still each.
- **Did not work.** Comparing the new clips with the old ones meant swapping the committed `.bbmodel` in
  and out, since `measure`/`joints --model` take only the card's models
  ([badger-compare-old-animation](badger-compare-old-animation.md)). A curled sleeper's getting up cannot
  start near the loop's pose, and nothing measures the hurry stretch's start
  ([badger-hurry-stretch-curled-sleeper](badger-hurry-stretch-curled-sleeper.md)). The vocabulary's
  `sniff` lifts the nose, the badger's goes down ([badger-sniff-down-or-up](badger-sniff-down-or-up.md)).
- **Tips.** To merge `fall_asleep`, `sleep` and `wake_up` without touching their poses, put the three
  timelines one after the other and shift each formula that was written to start at 0 s with a small
  helper (`later(f, start, end)` in `build.py`); the old loop's seam carried over unchanged. When a
  looping formula with a constant part (`10 + wave(20, 0.6)`) becomes a faded loop section, move the
  constant part into the pose: faded in late, it let the front feet sink 0.52 texel. An action that holds
  the head low should claim it, or a gesture on the head (`sniff`) can push the nose into the ground.
- **Problems found.** `test_old_notes_load_and_print_unchanged` still fails on this branch
  ([badger-test-fails-on-second-round](badger-test-fails-on-second-round.md)); the other 461 tests pass.
  `joints` flags the hidden neck against the front legs again (edge contact,
  [badger-joints-edge-contact](badger-joints-edge-contact.md)).
