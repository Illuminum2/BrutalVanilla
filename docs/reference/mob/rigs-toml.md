# Rig types (`rigs/<rig>.toml`)

A rig file lists the part and animation names every mob of that rig must
have, because the game code attaches to them. The rigs themselves:
[rigs/](../../../rigs/README.md).
Code: `load_rig`, `check_parts` and `wanted_warnings` in
`tools/brutalvanilla/check.py`.

A rig type fixes the names the game code attaches to. A mob of that rig has
every required part and animation under exactly these names; it may add its
own (a tail, ears, a `rear` animation). Part names are unique within a
model, `snake_case`, and never `root`.

```toml
name = "quadruped"
description = "Four legs, body, head"
parts = ["body", "head", "front_leg_right", "front_leg_left", "hind_leg_right", "hind_leg_left"]
optional_parts = ["tail", "ear_right", "ear_left"]
animations = ["walk", "breathe"]
wanted = ["run", "sleep"]
wanted_one_of = [["graze", "browse", "eat_held", "eat_ground"]]
```

`animations` are required: `check` fails without them. `wanted` are the
animations every mob of the rig should have, and `wanted_one_of` lists of
which it should have at least one (a way to eat); `check` warns about
them until the merged mobs have them, then they move into `animations`.
A mob from before the ambients meets `breathe` with its `idle`, with a
warning ([animating](../../mobs/animating/vocabulary.md#the-vocabulary)).
Left and right are the mob's own left and right.
