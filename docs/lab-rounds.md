# Quick lab rounds

Run from the root with Java 25 and Python 3.11+. Use a separate checkout
if someone is already reviewing here. Installing scenes starts a new round.

```sh
mkdir -p game/lab/build
python3 tools/lab_round.py behaviour > game/lab/build/ai.json
python3 tools/lab.py run game/lab/build/ai.json --verbose
python3 tools/lab.py scenes game/lab/build/ai.json
(cd game && ./gradlew :lab:runClient)
```

The first eight ground animals and the reference bison choose how to
feed and rest. Check each outcome and the decision log. A green Gradle
build alone does not establish that the scene expectations passed.
The short round stops at sleep. Use the [full scenarios](behaviour/working.md#reproduce-a-decision)
for waking, threats and other decisions.

For boxes and movement, keep the client open. In a second terminal run

```sh
python3 tools/lab_round.py art > game/lab/build/poses.json
python3 tools/lab.py scenes game/lab/build/poses.json
```

Append mob ids after `art` or `behaviour` to narrow either round, for
example `art donkey bison`. Inspect standing from the front and side,
running, the grazing head, sleep, eyes, wallow where present and rising.
H toggles the boxes. N records a problem before Up or Down answers yes
or no. Left and Right move between scenes. R replays. Enter twice ends
the round. Read `python3 tools/lab.py notes` and report the revision,
mob, scene, verdict and any screenshot on [#302](https://github.com/Illuminum2/BrutalVanilla/issues/302).
Restore the defaults with `python3 tools/lab.py scenes --default`.

A forced pose tests presentation. It does not show that the AI chose it.
Check [hitboxes](mobs/hitboxes.md) against the held pose before changing
a card. A standing sleeper may legitimately keep its height. Blinking
while awake and staying closed during sleep are separate observations.

## Check pose coverage before a review

Run `python3 tools/lab.py shapes` for all exported play files, even for
mobs without playable AI. Heights include the 0.5 block minimum.
`sleep=standing` or `wallow=standing` means the box will not lower.
`parts=automatic` means the game derives the ends from the size.
Check these against the model and document intentional exceptions.
The art round checks declared hold heights in game with `expect`.
It cannot tell whether the declaration fits the model.
