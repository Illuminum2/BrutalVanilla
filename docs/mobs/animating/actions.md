# Actions

Clips the mob is in for a while: how they start, hold, end and are hurried.

## Actions and loop sections

Many actions have a middle that could go on: chewing, sleeping, rubbing
in the dust, preening, keeping watch. Mark that middle as the action's
**loop section**, its hold, in the card
([the play table](../../reference/mob/play-table.md)). The section cuts the clip
into three parts: the **way in** from 0 to its start, the **hold**, and
the **way out** from its end to the clip's end. The game plays the way in
once, repeats the hold for as long as it holds the action, then plays the
way out.

Each part has one job:

- **The way in only gets the mob into the action**: lowering the head,
  lying down, rising, reaching the food. As quick as the real animal
  does it, no slower. Nothing of what the action is about happens here:
  no chewing, no first round of preening, no tearing. Something the
  animal does once before it starts may stay if it is short: a look
  round before lying down, a snort before it freezes.
- **The hold carries everything the action is about.** Ask: if the game
  held this action for a minute, what should the mob be seen doing? All
  of that is in the hold, and none of it outside. The heron's preen
  combs the breast, the left wing, the breast again and the right wing,
  all in a hold of 7.8 s. An eating clip has the tearing and the chewing
  in the hold, not 3.4 s of them on the way in and 0.4 s to repeat.
- **The way out only gets the mob back to rest**, with what the animal
  naturally does on leaving: the stretch, yawn and shake after sleep,
  the shake after a wallow, lifting the head and swallowing after eating.
  These take the time they need. Nothing new starts in the way out: a
  preen whose hold combs the neck does not comb a wing on its way out.

Sleep is the model of a long way out that is right. The bison settles in
3.3 s, its hold is 6 s, and waking, getting up and the shake take 8 s:
the stretches make sense after the sleep, not in it
([sleep](../clips/sleep.md)).

**Wait, then strike.** Where the hold is the wait before one payoff (a
heron poised over the water before its stab, a bear watching the water
before the pounce, a pike's `lurk`), the payoff is the way out. That is
right as it is: the wait is what the game holds, the strike happens
once.

How long each part is:

- The hold is at least one full round of everything that repeats, and at
  least 1 s. Do not repeat a round to fill time: the game repeats the
  hold itself, so two rounds of the same look like one. A hold is longer
  than a round only where its rounds differ (the heron's preen goes to
  one wing, then the other).
- A wait before a strike stays near that 1 s: the clip always plays its
  hold once, so every second of waiting is a second before the strike.
- There is no upper limit: the content decides. Never shorten a hold so
  the game can leave quickly; the game can leave any action at any
  moment ([below](#hurrying-an-action)).
- No way in or out takes longer than its motion needs.

```python
def graze(mob):
    anim = mob.animation("graze", 6.0, "once")
    t = Timeline(anim)
    t.at(0, REST).at(1.0, GRAZING, ease="in_out", lag={"beard": 0.15})   # the way in
    t.hold(until=4.6, lag={})
    t.at(5.5, REST, ease="in_out", lag={"beard": 0.15})                  # the way out
    t.add("head", "rotation", x=between(wave(3, 0.8), 1.0, 4.6))         # chewing nods, period 0.8 s
    t.write()
```

```toml
[play]
graze = { loop = [1.2, 4.4] }    # four chewing nods: the way in 1.2 s, the hold 3.2 s, the way out 1.6 s
```

- The pose and the motion must be the same at both ends. Put the ends
  where everything has arrived (after the longest lag) and any fade-in of
  a formula is over, a whole number of the formulas' periods apart.
- `python tools/assets.py measure <id> --animation graze` prints the
  split (way in, hold, way out, each with its span and length) and the
  seam: the jump between the two ends, which `check` limits, and the
  kink, the change of speed across it, which you judge on the review
  page.
- `check` warns about a hold under 1 s, or shorter than a third of the
  longer of the way in and the way out: most likely its content sits in
  a way, or it is a sliver.

An action without a loop section is played through once (`attack`, a
`leap`).

## Hurrying an action

The game can leave any action at any moment, wherever the clip stands.
When something must happen now (a hit), it **cuts** the action: it stops
it there and blends it out over a fraction of a second. That is the game
side's job, and nothing in the clip prepares for it.

When the game must end an action soon but has a moment (a threat to a
sleeping or wallowing animal), it **hurries** it instead: it plays a
**hurry stretch** of the way out faster, in the time it has but never
less than the card's `least`, crossfading into the stretch's start over
0.1 s and fading the action out over the stretch's last 0.15 s. Without
a `hurry` key the stretch is the whole way out. A lying action names the
part that only gets the animal up:

```toml
[play]
sleep = { loop = [4.0, 10.0], hurry = { from = 12.8, to = 16.6, least = 1.2 } }
```

- Build the way out as waking, getting up and the shake, one after the
  other: the stretch is the getting up alone, from where it begins to
  where the animal stands, before the shake.
- Its end is the rest pose, give or take what the fade hides (`check`
  allows 5 degrees, 0.5 texel); its start is close to the loop's poses,
  so the crossfade into it is small.
- `least` keeps it from being squeezed into a few frames: about a second
  for getting up, a number to tune in the game. Played faster, the poses
  are the same, so a stretch that keeps the feet out of the ground at
  normal speed does at any speed.
