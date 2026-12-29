# Forms and coats in the scripts

How `build.py` and `texture.py` make a mob's forms (a model each) and coats
(a texture in every model), and how the files are named. Which ones a mob
needs is in [the layout guide](../../mobs/layout/forms-and-coats.md#forms-and-coats).
Code: `tools/brutalvanilla/build.py`, `tools/brutalvanilla/bbmodel.py`
(`look`, `coat_of`), `check_variants` and `check_coats` in
`tools/brutalvanilla/check.py`.

## Forms

A form ([forms and coats](../../mobs/layout/forms-and-coats.md#forms-and-coats)) is the parameter
`form` of `build()`, `None` (the main model) by default; forms are made
after the main mob is approved
([the variants step](../../mobs/workflow/variants.md)). `build <id>` writes
the main model; `build <id> --form female` calls `build(form="female")`
and writes `<id>_female.bbmodel`.

Keep the form's `Model` named `<id>`, so its animations keep the main
model's names, and name its textures `<id>_<form>` (and
`<id>_<form>_blink`). A form has a body of its own: leave the antlers
out, make the horns longer, the head slimmer. The rig's parts keep their
names and the animations stay the same, written once for all forms;
where a form's pivots differ, key the animations from the parts' own
measures so they fit every form.

## Coats

A coat is a texture, not a model: every model `build()` makes, the main
one and each form's, gets one texture per coat of the card, after its own
ones, named `<model>_<coat>` (`bear_dark`, `bear_female_dark`) with
`_blink` beside it where the model blinks. Paint them with the same
painter and another ramp, so a coat is mostly a change of ramps:

```python
COATS = {None: "bear_fur", "dark": "bear_fur_dark", "winter": "bear_fur_grey"}


def build(form=None):
    mob = Model("bear")
    ...
    name = mob.name if form is None else f"{mob.name}_{form}"
    for coat, ramp in COATS.items():
        coat_name = name if coat is None else f"{name}_{coat}"
        mob.add_texture(coat_name, texture.paint(mob, ramp, coat=coat))
        mob.add_texture(f"{coat_name}_blink", texture.paint(mob, ramp, coat=coat, blink=True))
    return mob
```

The first texture is the one the cubes use. Parts a coat adds (a winter
coat's ear tufts) are in every model, in groups named
`coat_<coat>_<part>` (`coat_winter_tuft_left`), painted in that coat's
texture; the game and the review page show them only with that coat,
and `preview` and `measure` leave them out. Preview and measure a form or
a coat with `--model <id>_female.bbmodel` or `--model bear.bbmodel:dark`
on `preview --camera` and `measure`.

## Old variants

A card from before forms and coats may still have `[variants]`: each is
the parameter `variant` of `build()` and `build <id> --variant <name>`
writes `<id>_<name>.bbmodel`, as a form. Change the card to forms and
coats when the mob is next updated (`check` says where each goes).
