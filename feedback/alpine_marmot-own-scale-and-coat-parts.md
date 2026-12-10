# own_scale also holds a coat-only part still, so the coat's body does not breathe

- Area: animation (library)
- Mob: alpine_marmot, stage animated (the move to the layered animations)
- Agent: Claude Code, Claude Fable 5.2
- Cost: a workaround

## What happened

`own_scale(anim, "body", ...)` writes the inverse scale on every part
hanging from the body. The marmot's autumn coat has a part of its own there,
`coat_autumn_belly`, a belly a texel wider than the torso. Counter-scaled, it
stays still and hides the breathing torso behind it, so with that coat most
of `breathe` cannot be seen. `breathe` therefore writes own_scale's loop out
by hand and skips `coat_*` parts (the bison writes the same loop out to let
its legs widen).

## What would help

`own_scale(..., with_body=("coat_autumn_belly",))` or a rule that parts named
`coat_*` scale with their parent; and a line in `docs/mobs/clips/breathe.md`
(added there for now).
