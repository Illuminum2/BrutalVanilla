# Feedback: common_hippopotamus

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the review page was stopped once and restarted on a new port)
- Rounds: concept 1, model 1, texture 4, animated 0 (approved as handed over), variants 1 (the merge question)

## What worked well

- #253 swim: one cycle 1.8 -> 0.88 s with the bounce's diagonal order, duty 0.35 and swing 22 kept took the swim from 0.93 to 1.91 blocks/s (plan 1.9); `joints` identical to main. Swing 30-40 would keep the cycle slower than the walk but pushed the legs up to 0.65 texel deeper into the body. The contributor took the faster cycle at the first look.
- Starting every clip from the white rhinoceros's `build.py`: same rig, legs of the same height
  (pivot 12, body bottom 7), so its lying poses, breathe, sway and the warn/attack timeline
  structure carried over with small changes; all ten clips were built in one pass.
- `gait.walk` with a footfall table of the animal's own (diagonal couplets): the first walk and
  trot had slide 0.02 to 0.06 and sink 0.02 texel, no tuning needed.
- `measure --pose` caught the kneel (chest 1.4 texels in the ground) and the sitting pose (rump
  0.96 in the ground) before the contributor saw them.
- `joints --animation` found a false joint I would not have seen: the neck's back touched the
  front legs inside the chest. Shortening the neck 2 texels removed 6 CHECK lines.
- `check`'s loop-section seam test found the graze loop 7.8 degrees open on the jaw.
- `build --compare` after the per-form refactor: "17 of 17 cubes unchanged" and the main
  model's bytes unchanged proved the refactor exact.
- Asking the size on the page before building: the card's 4 x 1.6 blocks would have made the
  hippo larger than the heavier rhinoceros; the contributor took 3.4 x 1.5 x 1.35 at once.
- `ascii --cube ... --face ...` to read faces as numbers instead of opening pictures.
- Update 1 (#253): the #269 selector check, `measure --animation run` and `joints.report` against a fresh build of HEAD answered the update in numbers; swing 30 and duty 0.3 gave the plan's 6.3 blocks/s at once. The contributor shipped without notes.

## What did not work

- The idea could not be claimed: its issue was free but had no `backlog/` file, so `next` showed
  nothing ([problem file](common_hippopotamus-free-issues-without-ideas.md)). Main has since
  changed the Action to sweep all open mob issues (#145), which should fix this.
- `joints` has no `--model`, and `measure --pose` on a form uses the main model's `POSES`, so a
  form with its own body could not be checked directly
  ([problem file](common_hippopotamus-forms-not-in-joints-or-poses.md)).
- A first texture with the pink as a band along the lower flank read as "stripes around the
  body" (note 3), and a pink lip line read as one more stripe; pink at the mouth corners and on
  the jaw's visible top strips came back in two more notes (7, 8). Three rounds on one material.
- The face-template orientation of an `up` face is not obvious: row 0 is the back. The nostrils
  first landed next to the eyes; I had to print `p.fy` against `p.z` to find out.
- The page's language switched between German and English twice in one minute; an `--ask` sent
  in between went out in the wrong language and had to be repeated.
- The merge of main stopped on the move of `docs/clips/` to `docs/mobs/clips/` with my two new
  notes; git placed them right, but the rule to abort and ask cost a round on the page.
- Update 1 (#253): at the longer stride the old body heave (0.5 texel) sank the forefeet 0.7 texel; a shorter duty made it worse, not better. Halving heave and pitch fixed it.

## Tips and tricks

- For an animal whose run is a trot (hippo), write the walk as diagonal couplets too
  (`{"hind_left": (0, 0.7), "fore_right": (0.08, 0.7), ...}`); the tool handles it.
- A separate `jaw` part with its hinge under the ear makes the yawn, the bite and chewing
  cheap; put the lower canines in the jaw, buried in the muzzle at rest, and paint the
  muzzle's underside and the jaw's top as the inside of the mouth (only under the muzzle).
- Keep a jaw no wider than the skull, or paint the strips it shows behind the muzzle as hide.
- Pink on a grey hide: clumped patches with a threshold that rises with height
  (`noise(2.5) > 0.42 + (y - 7) / 7`), not a height band.
- A loop section needs 0.3 s between its ends and the ends of any `between` window, and a
  timeline tolerance of 0.1 degree, or its seam stays open.
- For forms with a body of their own: one size table per form, `poses(size)` scaling positions
  by the leg length, and per-form corrections for folded legs measured with
  `POSES |= {f"young_{n}": p ...}` and `measure --model <form> --pose young_<n>`.
- Update 1 (#253): when a faster trot sinks the feet, try the `body_motion` heave before the swing or the duty; sweep it with `measure --animation run`.

## Problems found

- `measure --pose` silently measures a form with the main model's pose; nothing says the pose
  was made for another body.
- `ascii` shows no orientation hint for `up`/`down` faces (which row is front).
- `check` warns about more than 7 colours on a flank where two materials (hide and pink) meet
  plus a painted crease; the rule counts a second material as excess. Explained in
  `texture.py`.
- Update 1 (#253): `measure` has no `--form`; the forms' feet are measured with `--model common_hippopotamus_<form>.bbmodel`.
