# Signals and sounds

What a mob sends, who takes it up, and what is heard.

## 5. Signals and sounds

A **signal** is what the library sends from one mob to those around it. A
**sound** is what the player hears. Behaviour reacts only to the signal.
No mob listens to audio, so a mob's sounds may be missing and its
behaviour is complete *(owner: sounds are placeholders until a sound
system exists)*.

A signal has a sender, a channel (`heard` reaches everything in range,
`seen` needs a line of sight), a range, and:

- `about`: the mob or player it concerns, if any. An alarm is about the
  threat; distress is about the attacker.
- `kind`, for alarms only: `ground` or `aerial`.

**Who reacts is decided per receiver from the pair table**, not from a
role a mob has. A lynx is prey to a bear and a hunter to a marmot. The
receiver's relation is one of:

| Relation | Meaning |
|---|---|
| `about_me` | The signal is about the receiver |
| `it_can_take_me` | What it is about can take the receiver |
| `i_can_take_it` | The receiver can take the sender |
| `group` | Sender is in the receiver's group |
| `kin` | Same species, another group |
| `other` | None of these |

`style/signals.toml`, the fixed list with the default reactions:

| Signal | Sent when | Default reaction |
|---|---|---|
| `alarm` | A threat was noticed | `it_can_take_me`: alert, then look where the sender looks, flee if near. `about_me`: the hunter knows it is seen and gives up a stalk |
| `threat` | A warning display, aimed at one mob | `about_me`: give way or answer, by mass, `bold` and defence |
| `distress` | Caught or hurt | `group`: flee, or defend if `defence` has `group`. `i_can_take_it` and carrion eaters: come |
| `contact` | Keeping a group together | `group`: move nearer |
| `courting` | Calling for a mate or a rival | `kin`: rivals come or answer |
| `food` | A carcass or a kill | Those that eat it come; the lighter give way |
| `noise` | Moving fast, digging, splashing | `it_can_take_me` and `i_can_take_it`: look |

`style/sounds.toml` names the kinds of sound the way
`style/animations.toml` names clips: one table per name with `means`, the
signal it carries **by default**, and a `loud` class that gives the range
(`quiet` 8 blocks, `normal` 16, `loud` 32, `far` 64). A kind names what
the sound is for, not how it sounds; that is the mob's own line. The list:

`call` (the ordinary voice), `alarm`, `threat`, `roar`, `hurt`, `death`,
`contact`, `court`, `eat`, `step`, `splash`, `wingbeat`, `dig`, `sleep`.

A mob lists the kinds it has. The game's sound id is `<mob>.<kind>`.

```toml
[sounds]
roar   = { how = "Two or three deep bellows, each falling", clip = "roar", signal = "courting" }
alarm  = { how = "One short hoarse bark", clip = "alert" }
step   = { how = "Light hoof on earth" }
```

The moment inside the clip is the clip's mark `sound`, which belongs to
the card's play data and is set when the clip is made; a clip without the
mark sounds at its start. So sound, signal and motion start together and
no time is typed into a plan.

Until there is audio, a sound plays nothing. In the lab every sound and
signal shows as a caption and a ring of its range, so a tester sees what
would be heard and who reacted *(owner: testers must be able to see it)*.
