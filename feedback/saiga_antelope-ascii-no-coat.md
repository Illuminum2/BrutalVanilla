# ascii cannot read a coat's texture

**What happened.** A note on the winter coat said the head was too brown. `measure` and
`preview` take `--model <id>.bbmodel:winter`, but `ascii` refuses `--model`, so I could not
read the winter texture's face back in numbers and had to reason from `texture.py`.

**What would help.** `ascii <id> --model <id>.bbmodel:<coat>` (and `<id>_<form>.bbmodel`),
like `measure`.
