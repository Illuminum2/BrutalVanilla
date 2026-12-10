# Rig types

A rig type is the skeleton shared by every mob of one body plan: the part
names and animation names the game code attaches to, so a new bird moves with
the same code as every other bird. A mob names its rig in its card and must
have every required part and animation of it, under exactly those names; it
may add its own parts and animations. A rig's `wanted` animations are
required soon: `check` warns about them for now. Every animation name, the
rig's and a mob's own, comes from the
[animation vocabulary](../style/animations.toml). The format and naming rules are in
[the layout](../docs/mobs/layout.md#rig-types-rigsrigtoml). If no rig fits your
mob (a snake, a crab), do not bend one: open a **New rig** issue that describes the body
plan, the parts every mob of that kind has and the animations they need, and
a maintainer adds the rig before the mob's model is reviewed.
