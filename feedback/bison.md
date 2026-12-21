# Feedback: bison

- Agent: Claude Code, Claude Opus 5.5; Update 60: Claude Code, Claude Fable 5.2 (a subagent, the orchestrator waiting on the page)
- Sessions: Update 49: 1; Update 60: 1; Update 3: 2
- Rounds: Update 49: animated 1 (a question, no change notes); Update 60: variants 2 (the owner's words relayed by the orchestrator, no notes on the page); Update 3: hit parts 1 (note 26)

## What worked well

- Update 3: `[hit]` in the card and `check` rewriting the play data made the change two numbers; the row G client check on #385 gave the exact leg ranges to cover.
- Update 49: `update bison --issue 49` set up the branch, the draft pull request and the issue's label and assignee in one command; the mob opened at the animated stage with every approval standing.
- Update 49: `check bison` listed the rig's wanted animations (`run`, `fall_asleep`, `sleep`, `wake_up`) and the old name `gallop`, so the issue and the warnings together were a complete checklist.
- Update 49: the mountain bear's `run`, `fall_asleep`, `sleep` and `wake_up` (its `GALLOP` table, the decaying shake in `wake_up`) carried over almost as they were; the bison's existing `LYING` pose and its charge poses were reused for kneeling, sleeping, the rush and the hook.
- Update 49: `gait.walk`'s result lines found the gallop's bad body motion at once (`pitch=1.5, heave=0.4`: forefoot sink 0.99 and two socket-travel warnings); `heave=0.25` alone brought sink to 0.10 with no warning.
- Update 60: `check bison`'s warnings about the old `[variants]` said where each line goes (winter the coat, calf off the card), and the ibex was a complete pattern for forms, a winter coat and `coat_winter_*` groups.
- Update 60: `build <id> --compare` plus a comparison of the keyframes against the file from `main` showed that the main model's 23 boxes, texture per cube and 14 animations stayed as they were while the script was restructured for forms; `build` printing `unchanged` made every later refactor safe.
- Update 60: `Timeline(ground=True)` and reading the hind hips and the chest's edge from the model let the lying, kneeling and wallow poses fit a narrower cow and a much smaller calf without a pose of their own.

Update 2: the #269 selector check, `measure --animation run` and a rebuild of HEAD's build.py to compare against answered the update in numbers; the contributor shipped without notes.

## What did not work

- Update 3: the leg gap was only found in the game client (row G on #385); nothing in `check` or `measure` compares the hit parts with where the legs stand.
- Update 49: `measure <id> --animation trot` and `--animation run` print no slide: they read only the card's `[walk]` table, though the card now has `[trot]` and `[run]` tables. The figures had to come from `gait.walk`'s result, printed by wrapping `gait.walk` in a throwaway script.
- Update 49: `measure --pose` gives no part name for the overall "lowest point" (only for legs). A beard and a tail tuft below the ground had to be found with a throwaway script over `geometry.posed_quads`.
- Update 60: `update bison --issue 60` refused at first: the branch `update/bison-1` of the earlier update, whose pull request was closed without merging, was still on the remote, and the tool counts any such branch as an open update. Only the owner deleting the branch unblocked it; the run stopped and had to be started again.
- Update 60: `preview <id> --animation <name> --model <form>.bbmodel` ignores `--model` without a word: it rendered the main model and overwrote the committed `preview/anim_*_8.png` sheets (and wrote a new `anim_sleep_8.png`), which had to be restored from git. A form's animation can only be looked at frame by frame with `--camera ... --animation ... --time`.
- Update 60: the review page shows whatever is built on disk, so the owner pressed Ship on a second round that was built but not yet committed or handed over, and the page offers no approval while no agent waits on it: an orchestrator had to hold `notes --wait` open for the working agent.
- Update 60: `check --all` takes about ten minutes for 20 mobs, longer than a default command timeout.
- Update 60: the first old bull followed the issue's 'grey face and beard' although the sources did not support it; I built it and wrote the doubt into `behaviour.md` instead of raising it before building. The owner found it odd and it was redone.

Update 2: swing 34 (the musk ox's) pushed the forelegs 3 texels into the mane and sank a forefoot 0.16; swing 30 and duty 0.28 gave a 3.08 block stride (0.375 s for 8.2 blocks/s).

## Tips and tricks

- Update 3: on a long mob whose legs stand outside the collision box, let the rump part reach the ground (bottom 0) so the hind legs can be hit; keep the head part at the chin as hitboxes.md asks.
- Update 49: lying down as cattle do is two poses: `KNEEL` (the body pitched about the hind hips, `rot(-23, about=HIND_HIPS)`, forelegs folded `rot(-80)`, the hind legs countering the pitch with `rot(23)`), then the approved `LYING`. Getting up runs the same two backwards: hind end first.
- Update 49: when a pose tips the body nose down, hanging planes (beard, mane) swing into the ground with it: fold them back or forward in that pose (here beard `rot(60)`, mane `rot(-75)`).
- Update 49: for a gallop on a heavy short-legged mob, give the body only `heave`; the rocking goes onto the head and hair as formulas. With the gallop's footfalls, 1 degree of `pitch` sank a forefoot 0.7 texel.
- Update 49: a lag on a Timeline's last pose must still end inside the animation (`'tail' lagged by 0.15 s arrives at 2.65 s, outside the animation's 0..2.6 s`): leave the lag's length free at the end.
- Update 60: a coat's longer hair is easiest as a second plane in the same plane right below the hair plane, in a `coat_<coat>_<part>` group inside the plane's own part (same pivot): it swings with it without a key of its own, and the coat's texture paints both as one plane (rows of the end counted on from the plane's).
- Update 60: for a form on shorter legs, write the poses once for the main model and scale every move in texels by the legs' ratio in one place (`P()` in `build.py`), with points a part turns about read from the form's model; only the calf's graze needed a move of its own (the neck).
- Update 60: keep a form's leg length and the chest's underside where the main model's are when the real size allows it (the cow at 0.90): every pose and gait then fits unchanged.
- Update 60: a face feature (`sheet.feature` at a fixed cell) is hidden behind the muzzle on a smaller skull; `paint` refuses with the cell, so shrink the muzzle or the eye grid for the form.

Update 2: to tell the gait change from tool drift, compare against a fresh build of `git show HEAD:` build.py, not the committed bbmodel; the committed one also differs in texture sources and a few warn and sleep keyframes.

## Problems found

- Update 3: docs/mobs/hitboxes.md's worked example and lab table still use the old bison numbers (rump from 0.7); see feedback/bison-hit-legs.md.
- Update 49: `measure --animation <name>` should use the card's `[trot]` and `[run]` tables for slide, as it uses `[walk]`.
- Update 49: `bison_calf.bbmodel` changes the rig's parts' boxes (body, head, legs), which `check` warns about; it is issue #60's to settle (forms and coats).
- Update 60: `update` should tell a closed, unmerged update branch from an open one (by its pull request's state) or offer the next number, instead of needing the owner to delete the branch.
- Update 60: `preview --animation` should honour `--model`, or refuse it, and never write a form's frames over the main model's committed sheets.
- Update 60: there is no committed preview of a form or a coat; a reviewer on GitHub sees only the main model's turnaround.
- Update 60: the size of a young animal has no rule yet (which age, how it is derived); the calf's 0.65 of the cow's height is worked out from weights, not from a measured height.
- Update 60: not verified in this update: `joints` on the forms, the forms' animations beyond eight still frames of the calf, and the second half of both Wikipedia pages.

Update 2: `behaviour_check` warns that alert, warn and graze have no mark sound; that was there before and is not part of this update.
