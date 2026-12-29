# The variants step

Forms and coats are made after the main mob, all in one step.

Forms and coats ([forms and coats](../layout/forms-and-coats.md#forms-and-coats)) come after
the main mob is finished, all in one step. With `[forms]` or `[coats]`
in the card, the animation stage ends with **Approve animated** instead
of Ship. The card stays at `stage = "animated"`; the agent then makes
them all at once with the same `build.py`:

- each form with `build(form=...)`, written by `build <id> --form <name>`:
  a body of its own where sex or age shows (no antlers, longer horns),
  the rig's parts and the main model's animations;
- each coat as a texture in every model ([building](../../reference/mob/forms-and-coats.md#coats)):
  mostly other ramps and markings, and the parts only that coat shows;
  then `build <id>` and each form are built again.

An animal with a species name of its own is a mob of its own, not a
form or a coat ([a variant or a mob of its own](../layout/forms-and-coats.md#forms-and-coats)). The agent hands all forms and coats over once and waits;
the page's **Variants** tab picks a form and a coat in two dropdowns and
shows the main model in a corner for reference. Notes on a form or coat
are answered as any note. **Ship** then approves them and covers the
main model and the forms and coats together; `check` checks each form
like the main model and every model for every coat, and `ship` refuses
while one is missing. A card with the old `[variants]` does the same
with `build <id> --variant <name>`.

Approving a stage on the page is the contributor saying they are happy to
go on. It does not approve the mob: only the project owner's approval in
the pull request does ([review](../../review/pull-request.md#approval)).
