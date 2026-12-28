---
name: item-held
description: The held stage of an item in this repository - settle how the item sits in the hand by choosing one of the game's three poses for a flat sprite in the card's held, show it on the review page's Held tab and answer the contributor's notes. Use when an item's card says stage = "held". Not for mobs, and not for an item's own 3D model, which the pipeline cannot make yet.
---

# Item held

An item is held as its sprite, one texel thick, in one of the game's
three poses. This stage settles which, and that the sprite reads in the
hand. Its result is the card's `held`. The process around it is in
[the workflow](../../../docs/items/workflow.md).

## The three poses

The numbers behind them: [held poses](../../../docs/reference/item/held-pose.md).

| `held` | For | In the hand |
|---|---|---|
| `handheld` | tools and weapons | gripped at the sprite's lower left, the working end forward and up |
| `handheld_rod` | rods | held out in front, turned the other way round |
| `generated` | everything else | flat |

The pose is the game's; you choose one, you do not adjust it. A model of
its own in the hand does not exist in this pipeline: if the contributor
wants one, say on the page that it cannot be made yet and offer the
nearest pose.

## Do

1. Set the card's `held`. The review page makes the held model again by
   itself; no build is needed for the page, but run `python
   tools/assets.py build <id>` so the game's model file follows, then
   `check <id>`.
2. Think through where the hand closes: with `handheld` the grip is the
   lower left of the sprite. If the drawing's grip is elsewhere, the
   item sits wrongly in the hand, and the fix is in the drawing
   (`icon.py`), which reopens the icon: ask the contributor on the page
   before changing an approved sprite.
3. Hand the stage over (`notes <id> --ask "..."`): say which pose it is
   and that the Held tab shows it from outside, on a grey arm that is
   not part of the item. First person and the left hand are not shown
   yet.
4. Wait (`notes <id> --wait`) and answer the notes. A note on a point of
   the held model names a cube `t_<x>_<y>`: the texel `(x, y)` of the
   sprite.

The approval of the last stage is **Ship**: go on with
[ship](../../../docs/items/workflow.md#ship)
([your turn ends only in `notes --wait`](../../../items/AGENTS.md#your-turn-ends-only-in-notes---wait)).

## Done when

- the card's `held` is the pose the contributor approved;
- `build <id>` was run after the last change and `check <id>` is clean.
