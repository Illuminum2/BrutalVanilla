# The play-data file

What the generated `mobs/<id>/<id>.play.json` holds and where each value
comes from. The game side reads it; nobody edits it.
Code: `play_data`, `dumps` and `file_path` in `tools/brutalvanilla/play.py`;
read by `tools/bb2java.py` ([generated classes](../java/generated-classes.md)).

`mobs/<id>/<id>.play.json` carries the clips' data to the game side, so
nothing is typed twice there: per clip its kind, length, the parts it
moves, what it claims, a gait's stride, and what `[play]` says, plus
the card's `size`. `build <id>` writes it
with the model; after a change to the card alone, `python tools/assets.py
play <id>` writes it again. It is generated: never edit it. `check`
refuses one that no longer matches the card, the vocabulary and the
model, and warns about a mob from before it that has none.

```json
{
  "format": 3,
  "id": "bear",
  "size": { "length": 2.0, "height": 1.4, "width": 0.9 },
  "clips": {
    "walk": { "play": "gait", "length": 1.0, "loops": true, "parts": ["body", "head", "..."],
              "claims": ["body", "front_leg_left", "..."], "stride": 0.62 },
    "breathe": { "play": "ambient", "length": 4.0, "loops": true, "parts": ["body", "head"], "anchor": "body" },
    "graze": { "play": "action", "length": 6.0, "loops": false, "parts": ["head"], "claims": [],
               "loop": [1.6, 4.0], "with": ["walk"] },
    "sleep": { "play": "action", "length": 12.0, "loops": false, "parts": ["body", "..."], "claims": ["body", "..."],
               "loop": [3.0, 9.0], "with": [], "height": 0.9 },
    "ear_flick_right": { "of": "ear_flick", "play": "gesture", "length": 0.4, "loops": false,
                         "parts": ["ear_right"], "claims": ["ear_right"], "anchor": "ear_right", "every": [3, 10] }
  }
}
```

- `parts`: the parts with a key that leaves rest. The builder writes no
  channel that never leaves rest.
- `claims`: a gait's are generated: every leg (the outermost part with
  `leg` in its name and the parts inside it) and every part between a leg
  and the root, plus what `[play]` adds for that gait. An action's come
  from `[play]`, a gesture's are its `parts`; an ambient and a trim claim nothing.
- `stride`: blocks per cycle of a gait played by distance, read from the
  keys: while a foot is down its lowest corner moves back under the body
  as fast as the ground goes by (`gait.read_stride`). Its natural speed is
  `stride / length` blocks per second.
- `with`: on every action, the gaits whose claims it does not move: the
  mob may walk on while it plays (a graze that keys only the head). A
  preen that moves a wing has `walk` here, not `fly`.
- `anchor`: on a gesture or an ambient, its root-most part (the one the
  others hang from, else the first in the outliner); when a gait or an
  action claims it, the whole adder goes quiet.
- `of` is the vocabulary's name where the clip's differs (one side of a
  gesture); `from` and `to` appear where the vocabulary names them;
  `loop`, `marks`, `every`, `travel`, `hurry` and `height` as `[play]` says;
  `hit` with each part whole, its keys from `[hit]` where `[play]` leaves them out.
- `size`: the card's standing size, which the game sizes the mob's box
  and hit parts from.
- `hit`: the card's `[hit]` as it is, only when the card has one
  ([hitboxes](../../mobs/hitboxes.md)).
