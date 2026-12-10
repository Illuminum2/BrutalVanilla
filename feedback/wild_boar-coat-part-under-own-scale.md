# A coat part that adds to a scaled part is held still by own_scale

**What happened.** The wild boar's winter coat makes the bristle ridge a
texel taller. The extra row is a coat part, `coat_winter_ridge`, and it
must hang from the ridge so it rises when the charge raises the bristles
(`own_scale(anim, "ridge", y=1.6)`). But `own_scale` writes the inverse
scale on every part hanging from the scaled one, so the coat's row would
have stayed at the old height while the ridge grew through it. The charge
now keys the ridge's scale with `curve(anim, "ridge", "scale", y=1.6)`,
which carries the child along (the same keys as before on the main model,
where the ridge had no child).

**What would help.** *Coats* in `docs/mobs/building.md` warns only about the
breath on the body. One line there: a coat part that extends a part which
some clip scales hangs from that part, and that clip scales it with
`curve(..., "scale", ...)`, not `own_scale`. `check` could also warn when
`own_scale` counter-scales a `coat_*` group.
