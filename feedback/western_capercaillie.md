# Feedback: western_capercaillie

This note covers the owner's pass of 4 December 2026 (a texture fix on the
wings and two notes on the review page) and the owner's pass of 6 December 2026
(the move to the layered animations and the hen), marked "6 December" below; the
earlier stages left no feedback note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 2 (the owner's passes)
- Rounds: animated 3 (wing white, belly, left wing texture); 6 December: none,
  run autonomously without the review page

## What worked well

- `ascii --cube <cube>` printed every wing face with its ramp and shade per
  texel, which made the white texels easy to find and count; `ascii --stats`
  gave the flatness of each face in one line and showed at once why the left
  wing looked plainer than the right (83% one shade against 38%).
- `build --compare` said per cube how much of the texture changed (wings 93%
  and 94% unchanged, body 98% after removing the belly), so only those cubes
  needed a look.
- `joints` before and after removing the belly could be diffed as text: no
  joint changed, which settled the "do the animations still work" question
  without watching them.
- `notes --resolve --reply` recorded the diff of each answer, so each change
  can be traced to its note.

- 6 December: `check`'s warnings were a complete to-do list for the move (the
  rig's wanted clips, the play file, `idle`), and its loop-seam and from/to checks
  caught the two things I could not see: a seam missed by fit error, and whether
  `take_off` really ends in `fly`'s first frame.
- 6 December: `joints --animation` found every real clip and gap (a wing beat into
  the body in `take_off`, the head into the breast in `graze` and `sleep`) before
  any picture was needed, and its point and time made each fix one change.

## What did not work

- Counting separate white spots across a cube's faces had no tool: `ascii`
  shows faces one by one, and a spot that wraps an edge (the bottom front
  corner had white on the outer face, the front and the underside) looks like
  three spots there. I wrote a throwaway script that groups same-ramp texels by
  their 3D centres; something like `ascii --ramp <ramp> --spots` would help
  for "how many white marks does this part show" notes.
- `check` did not warn about the nearly flat left wing outer face
  ([western_capercaillie-flat-faces-not-flagged.md](western_capercaillie-flat-faces-not-flagged.md)).
- `texture.py`'s old shoulder rule used `abs(p.nx) > 0.5`, so it also painted
  the inner face of each wing. That face is hidden at rest and slips past every
  rest-pose count, but it shows when the wings open in `fly` and `display`.

- 6 December: `joints` has no `--model`, so a form cannot be checked from the
  command line; the error was hidden in a loop and looked like a clean run
  (added to [alpine_ibex-joints-no-variants.md](alpine_ibex-joints-no-variants.md)).
- 6 December: no tool gives the lowest point of a part that is not a leg, which
  graze needed for the beak
  ([western_capercaillie-no-height-of-a-part.md](western_capercaillie-no-height-of-a-part.md)).
- 6 December: a planted timeline's loop section failed the 0.2-degree seam limit by
  its 0.5-degree fit tolerance alone
  ([western_capercaillie-planted-seam-over-limit.md](western_capercaillie-planted-seam-over-limit.md)).
- 6 December: I shipped the animation commit with a `sleep` in which the bird never
  sat down: `measure`'s foot heights were all 0 (as they should be) and nothing
  looked at the body's height, so only a picture of the form showed it.

## Tips and tricks

- For a mark meant for one side of a part, select the outer face with
  `p.nx * np.sign(p.x) > 0.5`, not `abs(p.nx) > 0.5`, or the inner face gets
  it too.
- When one of two mirrored faces comes out flat, try a few seeds for the coat
  noise in a throwaway loop that prints `face_stats` for both faces and the
  texture's `colour_count`; seed 38 brought both wings to 25-38% while keeping
  16 colours.
- Taking out a coloured mark that the coat relied on for variation (the white
  wing bars) leaves the face flat: keep the mask and paint it one step darker in
  the coat's own ramp instead of dropping it.
- Clamp a darker-step rule (`np.maximum(value, 1)`) so it does not pull in an
  extra shade of the ramp and push the texture over 16 colours.

- 6 December: for a clip that must end in another (`take_off` into `fly`) or start
  from it (`land`), write the other clip's formulas as module-level functions and
  fade its motion in (`smooth(t) * (fly(t - length) - fly(0))`) or out: the end then
  matches in pose and in speed, and `check`'s from/to test passes with 0 jump.
- 6 December: a wing beat added on top of a base angle must stay smaller than the
  base, or the downstroke drives the wing into the body.
- 6 December: `Part.boxes()` returns the boxes of every part below too; for "the
  body's own lowest box" take `[c for c in part.children if isinstance(c, Box)]`.
- 6 December: a form shares the script when a pose is keyed from the part it moves:
  the display spreads each plate by its own rest yaw, sleep drops the body by its own
  height, graze tips the body until the form's own beak reaches the ground.
- 6 December: after a change, compare the new `.bbmodel`'s animators with
  `git show HEAD:` for the clips that must not change (walk, fly): equal JSON
  proves a refactor left them alone.

## Problems found

- `check` only warns at a 6x6 square of one colour, which small faces can never
  hold ([western_capercaillie-flat-faces-not-flagged.md](western_capercaillie-flat-faces-not-flagged.md)).
- 6 December: the display pose turns the head to pitch -34, which is beak down,
  while its docstring and `behaviour.md` say "beak at the sky" (pitch +34 would
  be). Left as it was, for the owner to decide.
- 6 December: `joints` has no `--model`
  ([alpine_ibex-joints-no-variants.md](alpine_ibex-joints-no-variants.md)).
- #253 (PR #405): the walk was 1.7 times too slow for its plan: swing 22 -> 28 degrees, cycle 1.0 -> 0.73 s, stride 0.25 -> 0.32 blocks, 0.44 blocks/s. The head's nod and swing had the old cycle written in as numbers; they now use `WALK`. Feet slide 0.02 and sink 0.02 texel in both forms. Not seen in game.
