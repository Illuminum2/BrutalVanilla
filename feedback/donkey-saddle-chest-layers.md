# No way to make a mob's saddle or chest layer

- Area: definitions
- Mob: donkey, stage concept
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The donkey's idea says it "must still be tamed, saddled and ridden and
carry a chest as in vanilla: saddle and chest are layers of their own".
No guide, rig or `check` rule says what a layer is: an extra texture over
the coat, groups shown only when saddled (like a coat's `coat_<coat>_<part>`
groups), or a model of its own. The concept could only note it as open.

## What would help

A section in docs/mobs/layout.md on equipment layers (saddle, chest,
armour, harness): their group names, whether they are textures or parts,
whether forms need them (the foal does not), and whether `check` checks them.
