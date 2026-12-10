# Clip notes from the pike (the first fish moved to the layers)

What the pike taught, one heading per animation name, for `docs/mobs/clips/<name>.md`
after the merges. Pike: 1.75 blocks long (28 texels), head 4 texels wide, rig `fish`.
Nothing here has the owner's word yet: these were made without a review round.

## breathe

- **Fish.** The gill beat on the head, not the body: `curve(anim, "head", "scale",
  x=1.015 + wave(0.015, 2.0))`, 0 to 3 % wider (0.12 texel on a 4-texel head), one beat
  in 2 s, in a 4 s loop; the jaw with it, `curve(anim, "jaw", "rotation", x=-1.5 +
  wave(1.5, 2.0))` (open 3 degrees at 1.5 s, shut at 0.5 s, the head widest as it
  shuts). Period and jaw angle are the old idle's; the width is the medium row's.
- A plain `curve` on the head's scale, not `own_scale`: the jaw is part of the gill
  pump and widens with the head; there is nothing else hanging from the head.
- The anchor is the head, so the beat goes on while the fish swims (the swim claims
  fins only) and rests under `attack`, which claims the head.
- `joints` reports the jaw opening 3 degrees as a 0.1-texel gap to the bill: that is
  the mouth, expected.

## sway

- **Fish.** No head in it: holding its place on the fins. From the pike's old idle,
  in a 4 s loop: pectorals `y=wave(10, 1.0)`, `z=wave(6, 1.0, 0.25)`, the left one half
  a period later; pelvics `wave(8, 1.0)` a quarter and three quarters late; the back and
  belly fins tremble `wave(4, 0.5)` (the belly fin 0.3 later); the tail fin drifts
  `wave(3, 2.0)`.
- The anchor is the first paired fin in the outliner (`fin_right`); `swim` claims it,
  so the whole sway rests while the fish swims, and an action that claims the paired
  fins (`lurk`) quiets it too. Under an action that leaves the fins free (`attack`) the
  fins go on sculling.
- The old idle's slow body drift (0.3 texel up and down and 1 degree of pitch over
  4 s) went: no ambient keys the body. Nothing replaced it.

## fin_flick

- **First mob with it (pike).** `fin_flick_right` and `_left`, 0.5 s: `curve(anim,
  "fin_right", "rotation", y=twitch(0.05, 25, length=0.4))`, the left one with -25.
  On the pike +y on `fin_right` spreads the fin out from the flank (its trailing edge
  away from the body), -y folds it back; check the sign on your fin's rest rotation
  with a top view (`preview --camera 0,89 --animation fin_flick_right --time 0.13`).
- `every = [4, 12]`, a little rarer than the table's `[3, 10]`: a pike holding still
  in ambush moves little.
- Yaw alone read as a flick from above; no roll was needed.

## lurk

- **First mob with it (pike).** An action of 4 s: 0 to 0.8 s the paired fins draw in
  half way (pectorals 18 degrees back, 6 in; pelvics 10 back, 6 in, 0.15 s late) and
  the tail cocks 5 degrees to the side the attack's coil goes; held to 3.1 s; back to
  rest by 3.9 s, the tail 0.1 s late. The loop section `[1.0, 3.0]`, with a tremble of
  the pectorals on top (`between(wave(2, 0.5), 0.6, 3.4)`, the left half a period
  later): the formula is fully on through the section and its period divides it.
- Tolerance `{"rotation": 0.1, "position": 0.01}` on the timeline: seam jump 0.055
  degree (fin_right), kink 0.31 degree per second (tail).
- Claims the paired fins and the tail (their pose is the point), so `with` is empty:
  the fish stops for it. It keys no body and no head, so the gill beat goes on.
- Its pose leads into `attack`'s coil (same side), but the game starts `attack` from
  rest: the lurk's way out comes first.

## attack

- **Fish (pike).** The strike keys `body`, `tail`, `head` and `jaw` only and claims
  body, tail and head: the fins stay the swim's, so it plays over `swim` (`with =
  ["swim"]`) and carries `travel`. Coil 0 to 0.45 s (body yaw 10, head -4, tail -28),
  the beat to 0.6 s with ease `out` (body -8, tail 26, jaw open 28), jaw shut at
  0.72 s, rest by 1.2 s with `settle` 0.08.
- The tail fin needs no keys of its own: it rides on the bending tail. The old clip
  keyed it (18 degrees against the coil, -12 against the beat) for a whip; that whip is
  gone.
- The burst forward was 6 texels of the body's position in the clip, which came back
  at the end; it is now `travel = { forward = 0.5, from = 0.45, to = 0.6 }`: half a
  block in 0.15 s, about the burst of a real pike (several metres a second, from
  memory). No guide gives a distance for a strike; this is a guess to tune in the game.
- `marks = { hit = 0.72 }`: for a bite the hit is when the jaw shuts on the prey, not
  the end of the burst (0.6 s).
- `joints` flags the open mouth (jaw to bill, 0.97 texel at 0.6 s) as a CHECK gap: it
  is the mouth opening 28 degrees, as before the move.

## swim

- **Fish.** `[play] swim = { claims = ["tail_fin", "fin_right", "fin_left",
  "pelvic_fin_right", "pelvic_fin_left"] }`: the tail fin and every paired fin, not the
  body and not the tail (the body's rear part), so an `attack` that bends them plays
  over it. The back and belly fins (`fin_top`, `fin_bottom`) are keyed by the swim but
  not claimed: no gesture or action of the pike moves them on their own.
- The keys did not change in the move.
