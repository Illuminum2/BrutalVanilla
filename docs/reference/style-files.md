# The files in `style/`

The shared vocabularies: what each file lists, its fields and who reads it.
Code: the reader named in each row. The look itself is in the
[style guide](../../style/style-guide.md).

| File | Lists | Read by |
|---|---|---|
| `palettes/<ramp>.hex` | Colour ramps ([below](#palettes)) | `texture.py`, `sprite.py`, `check.py`, `items.py` |
| `animations.toml` | Animation names ([below](#animations)) | `check.py`, `play.py`, the review page |
| `variants.toml` | Forms and coats ([below](#forms-and-coats)) | `check.py`, the review page |
| `drops.toml` | What each mob drops ([below](#drops)) | `drops.py` |
| `profile.toml`, `sources.toml`, `places.toml`, `signals.toml`, `sounds.toml`, `conditions.toml`, `templates.toml`, `archetypes.toml`, `owner.toml` | The words of a [behaviour plan](../behaviour/plan-format.md) | `tools/behaviour_check.py` and the [plan compilers](../tools/plan-compilers.md) |

A new name in any of them comes in the same pull request as the first asset that
uses it. Look for an existing one first.

## Palettes

One `RRGGBB` per line, dark to light. The file name is the ramp's name in a card's
`palettes` and in `ramp(...)`. `palettes/README.md` lists them all. Shared fur
ramps are not changed for one mob: add a mob's own ramp instead.

## Animations

```toml
[breathe]
kind = "core"
play = "ambient"
means = "Breathing: the body swells and settles slowly, ..."
```

| Field | Value |
|---|---|
| `kind` | `core` (standing and moving) or `motion` |
| `play` | `base`, `gait`, `trim`, `action`, `gesture`, `ambient` ([what each means](../mobs/animating/layers.md#how-the-game-plays-a-clip)) |
| `by_distance` | A gait whose clip runs with the distance walked |
| `from`, `to` | The state a change of state starts and ends in |
| `means` | What the clip shows |
| `replaces` | Old names; `check` suggests the new one |

## Forms and coats

`[forms.<name>]` is a model of its own (`female`, `old`, `young`); `[coats.<name>]`
another texture on the same model. Fields: `means`, `replaces`, and for a coat
`kind` (`morph`, `season`, `place`, `age`). `[later.*]` names are not made for now.
Which ones a mob needs: [forms and coats](../mobs/layout/forms-and-coats.md#forms-and-coats).

## Drops

One table per mob id: `meat` (cuts, made by the family `meat_<cut>`), `other` (our
own item ids), `vanilla` (vanilla item ids), or `nothing = true`. The rules are in
[drops](../items/drops.md); `check --drops` compares the table with the families.
