<!--
A mob's or an item's pull request is opened and filled by the tools (`claim`, `ship`): leave this text to them.
For anything else (tools, guides, behaviour plans, game code), fill in the parts below and delete what does not apply.
Everything here is English.
-->

## What changes

<!-- Two or three sentences: what is different after the merge, and for whom. -->

## Kind

- [ ] Tools, tests or CI
- [ ] Guides
- [ ] Behaviour plans, their format or checker (`mobs/*/behaviour.toml`, `tools/behaviour_check.py`)
- [ ] Game code (`game/`, the generators)

## Checked

<!-- The commands you ran and their last line. Keep the ones that apply. -->

- [ ] `python -m unittest discover -s tests`
- [ ] `python tools/assets.py check --all`
- [ ] `python tools/behaviour_check.py check`
- [ ] `cd game && ./gradlew :anim:test :lab:test :lab:runGameTest`

## Not checked

<!-- What nobody has run or looked at: in the game, on another system, by a person. "Nothing" is an answer. -->

## Issues

<!-- "Closes #n" for what this finishes; "Follow-up: #n" for what it leaves open. -->
