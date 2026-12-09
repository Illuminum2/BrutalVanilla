# Renaming an animation leaves its old preview sheet, which `check` then refuses

- Area: tooling
- Mob: northern_pike, stage animated (owner pass)
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

After renaming `lunge` to `attack` (as `check`'s vocabulary warning asks) and
rebuilding, `check pike` went from 0 problems to 1:

    mobs/pike/preview/anim_lunge_8.png: is not an image the preview tool makes. Remove it; single views and close-ups belong in preview/work/

`build` and `preview` do not remove the sheet of an animation that no
longer exists; it had to be deleted by hand (`git rm`) and the new sheet
made with `preview pike --animation attack --frames 8`. Every mob that
gets a vocabulary rename will hit this.

## What would help

`preview` (or `build`) removing `preview/anim_<name>_<n>.png` for
animation names the model no longer has, or `check`'s message saying
"its animation 'lunge' is gone: delete the sheet and make the new one
with `preview <id> --animation <new>`".
