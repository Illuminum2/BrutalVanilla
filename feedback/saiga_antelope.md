# Feedback: saiga_antelope

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1
- Rounds: concept 1 (three questions), model 0, texture 7, animated 1, variants 1

## What worked well

- Building on `mobs/alpine_ibex/build.py` and `texture.py`: the closest merged mob gave the part
  list format, the poses (kneel, lying, stretch), the sleep timeline with its hurry stretch and the
  coat painting, so the saiga's animations needed only new numbers and one new clip (`trot`).
- `measure --animation` for the gaits: one table per gait, foot slides read in seconds. All three
  gaits came out at 0.07 texel of slide or less.
- `measure --pose` with `--model <id>.bbmodel:winter` found the winter mane in the chest while
  grazing and in the ground while lying, before the contributor saw either.
- `--questions-file` in the concept stage: the eating name, the forms and coats and the trot were
  settled in one round.
- The change diffs `--resolve` records made the revert in note 8 (jaw removed, then wanted back)
  quick to undo exactly.

Update 1: the #269 selector check, `measure --animation run` and `joints` on all forms against the committed files answered the update in numbers; the contributor shipped without notes.

## What did not work

- The gait tool's overlap warnings show nowhere in `build`, `check` or `measure`; I found them
  only with a throwaway script ([saiga_antelope-gait-warnings-hidden.md](saiga_antelope-gait-warnings-hidden.md)).
- `ascii` has no `--model`, so a note on the winter coat could not be read back in numbers
  ([saiga_antelope-ascii-no-coat.md](saiga_antelope-ascii-no-coat.md)).
- Commons answered `refs --search` with HTTP 429 after eight downloads in a row; the message
  asks whether the machine is offline (already filed as `alpine_ibex-refs-rate-limit-message.md`).
- Five of the texture notes (3, 4, 6, 7, 8) went round the nostrils: outer columns, middle, one
  lower, on the jaw's underside, jaw removed, jaw back. Asking with a `--question` and two or
  three sketched options after the second round would have saved two rounds.
- My first build had the texture at 17 colours because `break_up` pushes values one step beyond
  the rule's clip; I narrowed the clip ranges three times before it fit.

Update 1: the committed bbmodels' embedded PNGs differ from a fresh build byte for byte, though the decoded pixels are identical; the diff looks like a texture change when it is only encoding.

## Tips and tricks

- A light, slim antelope on 2x2 legs: legs flush with the body's ends (8 texels apart on a
  12-texel body) let the walk swing 22 and the trot and gallop 24 without overlap warnings.
- Keep a rule's clip range about a step inside the ramp's ends: `break_up` with `shift` 0.9 and
  speckle still reaches one step further, and each extra end shade costs a colour.
- Coat templates: map the template letters (`f` for the coat) to the coat's own ramp, or a
  winter coat shows summer patches on the face.
- A form with a different body depth needs its lying drop worked out from the form's chest:
  `ground=True` lifts what sinks but never lowers what floats.
- Coat planes hanging from a part that turns far (a mane under a grazing neck) need their own
  offsets in those poses; measure every pose with the coat model.
- Small texture notes on the face: read the clicked point's coordinates in `notes`, then
  `ascii --cube <cube> --face <face>` to find the texel before changing a template.

Update 1: a sweep of `gait.walk` on a fresh `build()` with a throwaway animation (swing 24-34, duty 0.33-0.25) gave every stride with its slide and sink in one run; swing 30 and duty 0.28 gave 2.07 blocks, 0.2 s for 10.3 blocks/s.

## Problems found

- `ascii` refuses `--model`, so coats and forms cannot be read back as text.
- `build`, `check` and `measure` drop `gait.walk`'s warnings.
- `joints --animation run` flags a 0.68-texel "gap" between a horn and an ear, two parts that only
  touch at rest by accident and are no joint; such pairs could be left out or marked.

Update 1: `joints.report` needs a model loaded from a bbmodel (`bbmodel.load`), not the builder's `Model`; the builder one fails with `no attribute 'cubes'`.
