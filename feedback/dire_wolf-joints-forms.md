# joints cannot check a form

`measure` and `preview --camera` take `--model <id>_<form>.bbmodel`, but
`joints` does not (`unrecognized arguments: --model`). So the clips of
the young and old dire wolf, built from poses scaled to their own hips,
could be checked for foot contact (`measure --animation`) but not for
cracks and penetration at the joints, which differ most on the pup (a
large head on a small chest).

What would help: `joints <id> --model <file>`, the same as `measure`.
