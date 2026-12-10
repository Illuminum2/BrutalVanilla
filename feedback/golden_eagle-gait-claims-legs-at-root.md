# A gait claims no body when the legs hang from the root

- Area: tooling (play data), guide (docs/mobs/animating.md#what-a-gait-claims)
- Mob: golden_eagle, update 1, animations moved to layers
- Agent: Claude Code, Claude Opus 5.5
- Cost: minor

## What happened

The generated claims of a gait are every leg and every part between a leg and the root. The eagle's
legs hang from the root (as the goblin's), so `walk`, `fly` and `glide` claimed only the legs (and
the wings the card adds), not the body, though all three key the body's motion. Two consequences:
`breathe` (anchored on the body) would play through the walk and the flight, and in flight the
body's breathing width would stretch the spread wings' span by up to 3 % every 1.2 s; and every
action that tips the body (`preen`, `eat_ground`, `sleep`) got `with = ["walk"]`, so the game
might play a 78-degree bite over the walk.

I added `"body"` to the claims of `walk`, `fly` and `glide` in the card. The guide's table says a
bird's flight claims both wings and nothing about this case, so it was a guess.

## What would help

`support()` could also claim the part a gait keys as its bob (or every non-leg part the gait moves
on position and rotation) when the legs hang from the root; or the guide's table could add a line
for rigs with legs at the root (bird, biped): add the body to every gait's claims.
