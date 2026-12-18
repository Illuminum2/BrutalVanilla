# Feedback: griffon_vulture

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1, model 2, texture 1, animated 0, variants 0

## What worked well

- The golden eagle's `build.py` as the starting point: same rig, same folded-wing trick (`FOLD`,
  `wings()`, `SPAN`), so the model and most poses carried over with new numbers. Reading the
  closest mob's whole script first saved many rounds.
- `joints --animation` found every wing passing through the body before the contributor saw it
  (warn's way in 2.75 texels, bask's way out 2.5); routing through a raised wing pose fixed both.
- `check` refusing a loop seam (warn: 0.28 degrees on the lagging tail) and `measure --animation`
  printing the seam per channel made loop sections quick to get right.
- `ascii --stats` and the 16-colour warning: slicing the ramps to the steps used
  (`ramp("marmot_fur")[1:7]`) kept the sheet at 16 colours without new ramps.
- The review page's questions and German texts in `de.json`: the contributor answered and approved
  each stage within minutes.

## What did not work

- Wikimedia's rate limit stopped `refs --add` twice (HTTP 429 reported as "is this machine
  offline?"); pausing 8-10 s between calls worked. Already filed as
  `alpine_ibex-refs-rate-limit-message.md`.
- A plane's two faces run opposite ways in `p.fx`, so the finger plane's underside cut its
  fingers at the hand; `ascii` printed both faces the same way and hid it
  ([griffon_vulture-plane-faces-run-opposite.md](griffon_vulture-plane-faces-run-opposite.md)).
- I asked the first question with German text instead of English plus `de.json`; the page keeps
  only one open question set, so it could not be re-asked and I corrected `notes.json` by hand
  afterwards. A `--question` that refuses non-English text (or warns) would catch it.
- `joints --animation` lists leg-to-wing and wing-tip-to-torso pairs as CHECK on every flying
  clip, although they never are joints (they only touch at rest). The real joints are hard to see
  among them; I filtered with grep.

## Tips and tricks

- Gait update (#253): a 20 % speed gap on a slow bird walk is closed by the cycle alone (1.0 to 0.86 s); the stride and swing stay, and the slide does not change.
- A long neck that pulls in and stretches: one neck part with most of its box inside the torso
  at rest (3 of 5 texels), its top a texel under the back so the inside end does not come through
  the back when the neck tips; stretch it with a position along its own line, not only a rotation.
- A ruff can be painted round the neck's base with a distance rule from the neck's rest point in
  model space (`ruff()` in `texture.py`) instead of extra boxes.
- Wing paths: from folded to any spread pose and back, go through `wings(rot(0, 90, -20))`
  (up and out); straight from the flank to a spread pose, or through `UNFOLD`, the wing's trailing
  edge passes through the torso.
- A loop section must start after the last lag of the way in has arrived: end the way in with
  `.hold(until=..., lag={})` and start the loop there.

## Problems found

- `joints --animation` treats any pair touching at rest as a joint (leg and folded wing, wing tip
  and torso), so a flying bird has a dozen false CHECKs per clip.
- The bird row of the ambients table says birds get no `sway`; a long-necked bird (vulture,
  heron) does drift its neck. The table could say "none, unless the neck is long and loose".
