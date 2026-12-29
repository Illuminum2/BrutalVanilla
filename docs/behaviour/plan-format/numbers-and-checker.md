# Choosing numbers, and the checker

How to turn real figures into game values, and which command checks a plan.

## Choosing numbers

- **Mass**: the real animal's, in kilograms, adult and of the main form.
  Mark it `# estimate` unless `behaviour.md` or the card gives it.
- **Speeds** follow one rule for every mob, set in `[speed]` of
  [style/profile.toml](../../../style/profile.toml). Real speeds would make
  most mobs absurdly fast, so they are scaled against the player: state
  each mode's real top speed in m/s in `profile.top`, and give the mode's
  fastest gait the game speed the rule makes of it. A real 6.5 m/s is the
  player's sprint (5.6 blocks a second); slower, the scale is linear
  (`game = real * 5.6 / 6.5`); faster, it is compressed
  (`game = 5.6 * (real / 6.5) ** 0.5`, so 15 m/s is 8.5 and 22 m/s is
  10.3); no mob passes the cap of its mode (ground 12, swim 10, fly 16,
  climb 4). Round to 0.1, or to 0.01 below 1; the checker allows 5 %.
  The top is what the animal does in that mode as it is played: a bird
  that only walks on the ground states its walking speed there. Slower
  gaits are authored below the top, walk, trot and run in rising order;
  a stalk or crawl may sit anywhere below. A clip plays by distance
  travelled, so a game speed far from the clip's natural speed (`stride`
  over `length`) is no error: `speeds` lists the clips that need
  re-timing. The young run at 0.7 of the top.
- **Dives** follow one rule too, `[dive]` of the same file: state the real
  length of an ordinary feeding dive in `profile.dive`, not the record. Up
  to 40 s it lasts as long in the game; longer ones are compressed
  (`game = 40 * (real / 40) ** 0.4`, so 5 minutes are 90 s and an hour
  would be 4 minutes).
- **Senses**: pick classes, not ranges. Eyes `side` for prey with eyes on
  the side of the head, `front` for hunters and owls.
- **Bold**: about 0.1 for animals that always run, 0.5 for those that hold
  ground when cornered, 0.8 and above for those that come at a threat.
- **Times and distances** in behaviours: leave the template's defaults
  unless the animal clearly differs; numbers are tuned in play.

## The checker

```sh
python3 tools/behaviour_check.py check [<id> ...]   # all plans, or the named ones
python3 tools/behaviour_check.py web                # the derived food web
python3 tools/behaviour_check.py wishes             # the wish ledger
python3 tools/behaviour_check.py signals            # who reacts to which signal
python3 tools/behaviour_check.py speeds             # each mode's top gait against its clip
```

`check` prints one line per problem (`error:` or `warning:`, the file and
the key) and a summary; it exits non-zero when there is an error. A plan
is done when it has no errors. Warnings are for a person to read: a clip
no behaviour plays, a sound clip without its mark.

`speeds` prints one table: per mob and mode the top gait, the real and
the game speed, the clip's natural speed and the playback factor (game
over natural), largest factor first. A clip with a large factor plays
fast to keep its feet on the ground and may need re-timing; gaits without
a stride come last.

`check` checks that every key and name is in a vocabulary, required
profile fields and template slots are filled after the merge, every clip
exists with the right `play`, an action's gait is allowed by its `with`,
conditions take the right arguments, every card form is in the profile,
each mode's top gait matches its real top speed by the speed rule,
and a wish answered exists. It does not check whether the behaviours make
sense together (two behaviours that start on the same condition, a
behaviour that can never start), whether the numbers are realistic, or
whether `how` text matches the clip.
