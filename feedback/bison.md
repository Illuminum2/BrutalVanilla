# Feedback: bison

- Agent: Claude Code, Claude Opus 5.5
- Sessions: Update 49: 1
- Rounds: Update 49: animated 1 (a question, no change notes)

## What worked well

- Update 49: `update bison --issue 49` set up the branch, the draft pull request and the issue's label and assignee in one command; the mob opened at the animated stage with every approval standing.
- Update 49: `check bison` listed the rig's wanted animations (`run`, `fall_asleep`, `sleep`, `wake_up`) and the old name `gallop`, so the issue and the warnings together were a complete checklist.
- Update 49: the mountain bear's `run`, `fall_asleep`, `sleep` and `wake_up` (its `GALLOP` table, the decaying shake in `wake_up`) carried over almost as they were; the bison's existing `LYING` pose and its charge poses were reused for kneeling, sleeping, the rush and the hook.
- Update 49: `gait.walk`'s result lines found the gallop's bad body motion at once (`pitch=1.5, heave=0.4`: forefoot sink 0.99 and two socket-travel warnings); `heave=0.25` alone brought sink to 0.10 with no warning.

## What did not work

- Update 49: `measure <id> --animation trot` and `--animation run` print no slide: they read only the card's `[walk]` table, though the card now has `[trot]` and `[run]` tables. The figures had to come from `gait.walk`'s result, printed by wrapping `gait.walk` in a throwaway script.
- Update 49: `measure --pose` gives no part name for the overall "lowest point" (only for legs). A beard and a tail tuft below the ground had to be found with a throwaway script over `geometry.posed_quads`.

## Tips and tricks

- Update 49: lying down as cattle do is two poses: `KNEEL` (the body pitched about the hind hips, `rot(-23, about=HIND_HIPS)`, forelegs folded `rot(-80)`, the hind legs countering the pitch with `rot(23)`), then the approved `LYING`. Getting up runs the same two backwards: hind end first.
- Update 49: when a pose tips the body nose down, hanging planes (beard, mane) swing into the ground with it: fold them back or forward in that pose (here beard `rot(60)`, mane `rot(-75)`).
- Update 49: for a gallop on a heavy short-legged mob, give the body only `heave`; the rocking goes onto the head and hair as formulas. With the gallop's footfalls, 1 degree of `pitch` sank a forefoot 0.7 texel.
- Update 49: a lag on a Timeline's last pose must still end inside the animation (`'tail' lagged by 0.15 s arrives at 2.65 s, outside the animation's 0..2.6 s`): leave the lag's length free at the end.

## Problems found

- Update 49: `measure --animation <name>` should use the card's `[trot]` and `[run]` tables for slide, as it uses `[walk]`.
- Update 49: `bison_calf.bbmodel` changes the rig's parts' boxes (body, head, legs), which `check` warns about; it is issue #60's to settle (forms and coats).
