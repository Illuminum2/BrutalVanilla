# Feedback: capercaillie

This note covers only the owner's pass of 4 December 2026 (a texture fix on the
wings and two notes on the review page); the earlier stages left no feedback
note.

- Agent: Claude Code, Claude Opus 5.5
- Sessions: 1 (the owner's pass)
- Rounds: animated 3 (wing white, belly, left wing texture)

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

## What did not work

- Counting separate white spots across a cube's faces had no tool: `ascii`
  shows faces one by one, and a spot that wraps an edge (the bottom front
  corner had white on the outer face, the front and the underside) looks like
  three spots there. I wrote a throwaway script that groups same-ramp texels by
  their 3D centres; something like `ascii --ramp <ramp> --spots` would help
  for "how many white marks does this part show" notes.
- `check` did not warn about the nearly flat left wing outer face
  ([capercaillie-flat-faces-not-flagged.md](capercaillie-flat-faces-not-flagged.md)).
- `texture.py`'s old shoulder rule used `abs(p.nx) > 0.5`, so it also painted
  the inner face of each wing. That face is hidden at rest and slips past every
  rest-pose count, but it shows when the wings open in `fly` and `display`.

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

## Problems found

- `check` only warns at a 6x6 square of one colour, which small faces can never
  hold ([capercaillie-flat-faces-not-flagged.md](capercaillie-flat-faces-not-flagged.md)).
