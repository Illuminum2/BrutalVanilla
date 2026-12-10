# Adding a new coat conflicts with "never write outside the mob's folder"

`docs/mobs/layout.md#forms-and-coats` says a coat no mob had yet is added to
`style/variants.toml` in the mob's pull request, and the concept skill
says the same. AGENTS.md's "Never" list allows writing outside
`mobs/<id>/` only for a new ramp, the backlog file and feedback, so it
forbids that. I added `[coats.moult]` following the layout doc.

What would help: name `style/variants.toml` (a new coat the contributor
agreed to) in AGENTS.md's exceptions.
