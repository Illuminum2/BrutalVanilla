# A biped's body is not claimed by its gaits, so body-moving actions play over walking

- Area: tooling / guide (`docs/mobs/animating.md#what-a-gait-claims`)
- Mob: goblin, update 1 (animations in layers)
- Agent: Claude Code, Claude Opus 5.5
- Cost: a decision made without the owner

## What happened

The goblin's legs hang from the root, not from the body (the body leans 20
degrees about the hips, the legs stand). The generated gait claims are "every
leg and every part between a leg and the root", so `walk`, `run` and `stalk`
claimed only the two legs. `eat_held` (bends the body and lays the club on the
ground) then got `with = ["walk", "run", "stalk"]`: the game could let the
goblin walk on while its club lies "on the ground", sliding along with it, and
the body's bend would add to the stalk's 15-degree lean. `breathe` would also
play during every gait, unlike on a quadruped.

The guide's table says to add no claims to `walk`, `trot`, `run`. I added
`claims = ["body"]` to the three gaits, since each keys the body's bob, sway or
lean, which makes the goblin behave like the quadrupeds: an action that moves
the body stops the mob, and `breathe` rests while it moves. The cost is that
`attack` (which leans the body into the swing) no longer plays over the run.

## What would help

A line in *What a gait claims* for rigs whose legs hang from the root (biped,
and any mob whose body tilts over its standing legs): whether the body is to be
claimed, and that `attack` then stands.
