# Clip notes from the red deer

What the red deer (`mobs/red_deer/build.py`, quadruped, 2.0 blocks long, a
light long-legged hoofed animal with a long neck) taught, one heading per
animation name, for `docs/mobs/clips/<name>.md`. None of it has been seen by
the owner yet; the numbers are `measure`'s and `joints`', on the main
model and both forms (female, old).

## breathe

- The first medium mob (1 to 2 blocks) made from the table: one breath in
  1.75 s, the loop 3.5 s (two breaths), `own_scale(anim, "body",
  x=1.0125 + wave(0.0125, 1.75), y=1.004 + wave(0.004, 1.75))`: 0 to 2.5 %
  wider (0.2 texel on the 8-wide body), the height by a third of that.
- The old idle breathed once in 4 s at 2 %; that read as a large animal's.
- No coat part hangs from the body (the highland coat is a texture only),
  so `own_scale` needed no hand-written loop.

## sway

- The head alone, rotation only: `x=wave(1.5, 3.0, 0.1)`,
  `y=wave(5, 6.0) + wave(1.25, 1.5, 0.3)`, loop 6 s (the medium row).
- The old idle turned the neck (4 degrees) and the head (9) together; on a
  long neck that adds up to a look round. The neck is left out: the
  anchor is the head, so a graze that claims the head quiets it.

## ear_flick

- On a mob whose ears stand up from the head, +x tips the ear back (the
  bison's -18 is for its sideways ears): `x=twitch(0.05, 18)`, out
  `z=twitch(0.05, 10 * sign)` with the right ear's sign -1. Check the
  sign against a pose of the mob that lays the ears back before copying
  the bison's formula.

## tail_swish

- A deer's short scut flicks rather than swishes: one twitch of 0.4 s in
  a 0.5 s clip, `z=twitch(0.05, 25, length=0.4)` to the side with
  `x=twitch(0.05, -15, length=0.4)` up, so the pale rump patch shows for
  a moment, as the old idle's upward flick did.

## trot

- `gait.TROT`, swing 22 degrees (between the walk's 19 and the gallop's
  26), lift 1.5, length 0.7 s, `body_motion(pitch=0.6, heave=0.2)`:
  stride 1.89 blocks, natural speed 2.7 blocks per second (walk 1.14,
  run 5.55). Slide 0.05 to 0.07, sink 0.04 on every model.
- Head and neck nod twice a cycle by 1.5 degrees; the tail held 15 up.

## run

- **A gallop table that starts with the right hind foot** (red deer, the
  first version): it plays, and `measure` is clean, but the fade from the
  trot (left hind first) swaps the legs. Mirrored to `hind_left 0.0,
  hind_right 0.1, fore_left 0.35, fore_right 0.45` (duty 0.3): slide
  0.10 to 0.15, sink 0.07 to 0.10, the same as before. `measure`'s
  "down at" column is where to see it.
- A pitch of `wave(2.5, 0.6, 0.1)` with heave 0.3 stays clean on a light
  long-legged mob (swing 26), unlike the bison's.

## graze

- **Leave the legs out.** The old graze stepped (forelegs 6 and -4
  degrees, all four feet planted); without them the long neck (-121
  degrees) and head (+46) still bring the muzzle to 1.2 texels above the
  ground, and the clip plays over walk, trot and run.
- **Pulls a whole period apart.** Pulls at 1.8, 2.6, 3.4, 4.6 s do not fit
  a loop section; every 1.0 s (2, 3, 4, 5) with chewing at 0.5 s does,
  loop [2.7, 4.7], two pulls.
- **Put the loop's ends in the middle of a move**, not on the pose a
  pull returns to: at [2.35, 4.35] (on the arrival) the seam kinked 36
  degrees per second on the head, at [2.7, 4.7] 0.
- Claims the head, as the bison's: the sway rests while it grazes.

## alert

- Loop section [1.5, 2.8] on the held pose after the stamp; claims both
  ears and the tail. The old clip's slow turn of one ear inside the hold
  went: ears onto a sound are the game's, and it would have broken the
  loop.
- `joints` shows a gap of 0.73 texel between the neck and the shoulder
  box with the neck up 18 degrees; the point lies inside the chest
  (2, 15, -9), so nothing shows.

## roar

- Loop section one bellow long, [1.0, 1.9] (the pump's period 0.9 s,
  faded in by 0.9 s). With the default tolerance the jaw's seam kinked
  23 degrees per second, with `tolerance={"rotation": 0.1}` 9.

## clash

- No mob had the deer's way: head down, antlers locked, pushing and
  twisting on four planted legs (the vocabulary's meaning is the ibex's
  rear and strike). Poses: lower (neck -45, head -20, ears back), engage
  (body -4 about the hind hips and 1 forward), push (body -5 and 1.6
  forward, neck -54) and brace (-3 and 0.4, neck -46) every 0.6 s; the
  head rolls `wave(8, 1.2, 0.25)` and the neck yaws `wave(5, 1.2)` over
  the pushes. `Timeline(planted=all four legs)`: feet within 0.01 of the
  ground.
- Loop section [2.4, 3.6], one push, its ends mid-move (on the brace pose
  the seam kinked 20 degrees per second on the neck). Claims the head.
- The hind plays the same clip (head to head without antlers).
- `measure --pose push` shows the forefeet 1.5 texels under the ground:
  it does not apply `planted`. Check a planted action's feet with
  `measure --animation`.

## sleep

- A deer goes down front first and gets up hind end first, as cattle do;
  the bison's order and times (18 s) fit with small changes (19 s:
  loop [4.4, 10.4], hurry [12.4, 16.2] with least 1.2, a stretch at 16.8
  and a shake at 17.7).
- Long one-box legs: kneeling is the body pitched -25 about the hind hips
  with the forelegs at only -36 (not the bison's -80): the leg then
  slopes back from the shoulder with its end on the ground.
- Lying: the body 10 down (chest 2 above the ground), forelegs -90 and
  moved 4 down, 1.5 in and 2 forward so they lie under the chest; hind
  legs +90, 6 down, 1.5 out and 1 back, so they lie along the belly
  outside the forelegs. Shifting the forelegs in by 1.5 already while
  kneeling pushed the shoulder 1.5 into the chest; 0.5 is enough, with
  the hind legs moving out by 1.5 while the hocks bend.
- The chin on the ground with a long neck: neck -90 and head +104, the
  head moved along the neck's own axes (`pos(0, 0.43, -0.94)`, which is
  1 texel straight down in the neck's frame): a position on the head is
  in the neck's rotated frame. Ears 15 degrees less splayed, or they go
  into the neck.
- Antlers clear: the lowest antler point is 5.3 texels above the ground
  on the old stag (5.35 on the main model).
- `joints` flags a gap of up to 3 texels between the neck and the
  forelegs while lying: they touch at rest only because the neck's base
  hangs beside the shoulder; it is no joint that opens.
- With `tolerance={"rotation": 0.1, "position": 0.01}` the loop closes
  (head jump 0.27 degree with the default).
