# The play table

Every key of the card's `[play]` table: loop sections, claims, marks,
travel, hurry, height, hit.
Code: `KEYS`, `SHAPES`, `check_table` and `check_clips` in
`tools/brutalvanilla/play.py`.

The game plays a mob's clips in layers
([animating](../../mobs/animating/layers.md#how-the-game-plays-a-clip)), and `[play]` says
what it needs for that beyond the keys. One line per animation that needs
any, `name = { key = value, ... }`, the name from `[animations]`:

| Key | For | Means |
|---|---|---|
| `loop = [start, end]` | an action | The loop section (the hold), in seconds: the game plays the way in (0 to `start`) once, repeats the hold while it holds the action, then plays the way out (`end` to the animation's end). The hold carries everything the action is about, the ways in and out only get there and back; content decides its length, with no upper limit ([animating](../../mobs/animating/actions.md#actions-and-loop-sections)). `0 < start < end <` the animation's length, and the pose is the same at both ends |
| `claims = ["part", ...]` | an action or a gait | On an action: parts the action alone moves while it plays; gaits, gestures and ambients go quiet on them. Nothing is claimed unless you say so. On a gait: parts that carry the mob besides its legs (a bird's wings in `fly`, a fish's fins in `swim`), added to the generated ones ([animating](../../mobs/animating/layers.md#what-a-gait-claims)). A gesture's claims are generated |
| `marks = { hit = 0.5 }` | any | Named moments in seconds for the game: when a hit lands, when a sound plays |
| `every = [shortest, longest]` | a gesture | Seconds between two of the gesture, at random in that range; the game may change it. Left out for a gesture only the game starts (a whistle) |
| `travel = { forward = 1.0, from = 0.2, to = 0.5 }` | an action | The game moves the mob `forward` blocks between `from` and `to` seconds; the clip itself stays in place (a lunge). Only on an action that plays over a gait (its `with` is not empty): the gait moves the feet meanwhile |
| `hurry = { from = 12.8, to = 16.6, least = 1.2 }` | an action with a loop section | The stretch the game plays, faster, when it must end the action soon (a threat while asleep; a hit cuts the action instead): `from` and `to` in seconds, at the loop section's end or after it, and the shortest time in seconds it may take. A lying action names the getting up alone, without the waking and the shake. Without it the game hurries the whole way out ([animating](../../mobs/animating/actions.md#hurrying-an-action)) |
| `height = 1.4` | an action | The body's height in blocks while the action holds (lying, wallowing), below the card's standing height. The game lowers the mob's box when the hold starts and raises it again when the action leaves the hold, as soon as there is room to stand. Width and length stay as standing |
| `hit = { head = { bottom = 0.05, top = 1.0 } }` | an action with a loop section | Where a part of the card's `[hit]` lies while the action holds (the head lowered to graze): any of its keys, the others as `[hit]` has them. The game moves the part when the hold starts and back when the action leaves the hold. The part is checked as `[hit]` is, against `height` if the action has one, and is not lowered with the box ([hitboxes](../../mobs/hitboxes/special-cases.md#head-down)) |

## What `check` refuses

- A key on the wrong kind of clip, or a claimed part the model lacks.
- A mark, a travel or a hurry stretch after the animation's end.
- A travel on an action with an empty `with`.
- A `height` not below the card's standing height.
- A hurry without a loop section, or starting inside it.
- A hurry stretch whose end is more than 5 degrees, 0.5 texel or 0.02 of scale off
  rest on any part. The game fades the action out over its last 0.15 s, which hides
  that much, not a lying body.
- A loop section whose two ends differ by more than 0.2 degree, 0.02 texel or 0.002
  of scale on any part.

It warns about a loop section under 1 s, or shorter than a third of the longer of
the way in and the way out. `base`, from before the claims, is ignored with a
warning.

`measure <id> --animation <name>` prints the split (way in, hold, way out) and the
seam: the jump, and the kink (the change of speed across it), which is yours to
judge by eye.
