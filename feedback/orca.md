# Feedback: orca

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (one question), model 0, texture 1 (a model note: slimmer body), animated 0, variants 0

## What worked well

- The fish rig carried a whale without a new rig. It names parts, not
  how they move, so the flat fluke is `tail_fin` beating in pitch. The
  idea's warning ("open a New rig issue if the rig cannot carry that")
  was easy to settle by reading `rigs/fish.toml` and the gait-claims
  table in `animating.md`.
- `check` caught three real mistakes in the animation stage at once: a
  lagged part arriving after the clip's end, a loop section that did not
  close (0.35 degree, fixed with a tighter `Timeline` tolerance), and an
  attack whose `travel` was refused because it keyed `tail_fin`, which
  `swim` claims. All three messages said what to do.
- `texture.py` rules in model space made the forms cheap. Mapping a
  form's z piecewise onto the male's anchors (melon tip, trunk front and
  back, peduncle end, fluke tip) put the white pattern on the calf with
  no new rules.
- `ascii --stats` and `check`'s colour-count and flat-square warnings
  steered the black and white shading in four quick builds, without
  opening an image.
- Writing the poses as `poses(k)` with the rises scaled by the form's
  length kept one set of actions for all three models.

## What did not work

- The review page's server logged a `FileNotFoundError` when it set the
  language on first open ([orca-language-json-race](orca-language-json-race.md)).
- `joints` has no `--model`, so the forms' joints needed a throwaway
  script calling `joints.report` on `review.load_look(...)` (already
  reported as alpine_ibex-joints-no-variants).
- My own mistake: I piped `joints --animation` through `head -8`, which
  cut off the `tail/stock - body/trunk` line. I first told the
  contributor that the only overlap was 1.2 texels in the attack, but
  the stock sinks up to 3.7 texels into the trunk at the top of
  `tail_slap`, 1.6 in `surface` and 1.4 in `breach`. It stays inside the
  body and no gap opens; I said so in the variants handover, after the
  animation stage was already approved.
- A rate limit (HTTP 429) came after six `refs --search` calls, still
  reported as "is this machine offline?". A small script with pauses
  between the downloads worked.

## Tips and tricks

- For a cetacean on the fish rig, key the swim's wave in pitch (`x`),
  not yaw: body 1.5, tail 9 and fluke 16 degrees with lags of 0.15 and
  0.30 of a 1.2 s beat. +x on a part behind its pivot drops its end.
- Big actions that lift the whole animal (breach, spyhop, surface) work
  as `pos` offsets on the body in the poses; a 40-texel breach in about
  1 s is a little faster than real gravity and reads well.
- In a spyhop the body is upright, so the head's look round is a
  rotation about its own z (the long axis), not y.
- When a strike must carry `travel` over `swim`, let the fluke ride on
  the bending tail and key no part that `swim` claims.
- Box-UV mouth: paint the texels hidden at rest (`p.hidden`) under the
  skull and on the jaw's top dark, so the open mouth shows a dark inside.
- Before refactoring `build.py` for forms, save the main `.bbmodel`
  and compare `elements`, `outliner`, textures and animations after; here
  all four stayed equal.
- Read `joints` output whole (or grep for `CHECK`), never through `head`.

## Problems found

- `_write_json` in `tools/brutalvanilla/review.py` uses one fixed `.tmp`
  name per file, so two requests at once collide
  ([orca-language-json-race](orca-language-json-race.md)).
- `joints` reads only the main model, so forms with their own geometry
  are not checked by any command, and `check` does not run joints.
- `docs/mobs/clips/` had no notes for `swim` and `fin_flick` although the
  pike made both; this pull request adds them.
