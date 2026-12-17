# The review page and `preview` cannot show a blink texture

- Area: review page, tooling
- Mob: orca, stage animated (update 1: blink textures, #349)
- Agent: Claude Code, Claude Opus 5.5
- Cost: a workaround

## What happened

The whole update was three `_blink` textures, and the contributor could
not see one of them on the review page: its model and coat pickers list
the main model, the forms and the coats, never `<id>_blink`.
`preview orca --model orca.bbmodel:blink --camera 90,0` answers
`'blink' is not a coat in the card`, and `--view left --part head` always
takes the awake texture. I rendered the open and shut pairs with a
throwaway script that calls `render.single_view(model, "orca_blink", "left",
part="head")` and sent the sheet in the conversation.

## What would help

An "eyes shut" switch on the review page and `preview --blink`, both using
the `_blink` texture beside the one shown. A `check` line for how many
texels of a blink texture differ from its awake one, and on which cubes,
would prove "differs only in the eye texels" without a script.
