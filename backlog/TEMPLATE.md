# <Name>

Issue: <the idea's issue on GitHub; the Mob (owner) form writes this file and this line>

```toml
# Copy these into mobs/<id>/mob.toml when you claim the idea.
id = "<id>"                     # the name in snake_case; also the file name: backlog/<id>.md
name = "<Name>"                 # the species' full common name: "Eurasian lynx", not "Lynx" (docs/mobs/layout.md#names)
rig = "<rig>"                   # a file in rigs/
tier = "<tier>"                 # ambient | common | signature
real_animal = "<Common name (Latin name)>"
habitat = "<where it lives, in plain words>"
size = { length = 0.0, height = 0.0, width = 0.0 }   # blocks, standing
neighbours = ["<vanilla_mob>"]  # vanilla mobs it must look right next to

[planned]                       # optional: animations for later, beyond the first few; leave out if none
<animation> = "<what it is for>"

[forms]                         # suggestions: sex and age where they show (style/variants.toml); leave out if none
<form> = "<what differs, in plain words>"

[coats]                         # suggestions: colours; leave out if none
<coat> = "<what differs, and where or when it is seen, in plain words>"
```

## What it does

A few sentences: how it moves, what it does when left alone, how it reacts
to a player, anything special. The agent turns this into `behaviour.md`.
End with the animations wanted, in order of importance; the first three or
four are made first.

## References

- <link to footage of the animal moving>
- <link to photos from the side and the front>
- <link to an encyclopaedia page>
