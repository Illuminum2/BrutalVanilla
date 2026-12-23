# The food web

Who hunts whom is worked out from diets and profiles, never listed.

## 4. The food web is derived

*(Proposal. The owner asked whether this can be resolved without a fixed
hierarchy.)* No mob lists the species it eats, and there is no global
ranking. A mob states **what it can take**, in classes:

```toml
[[diet]]
takes = "animal"
mass = [0.3, 25]              # kilograms of the prey
where = ["ground", "shallows"]  # zones it can take prey in
how = "ambush"                # rush, ambush, pursuit, stoop, dig, strike

[[diet]]
source = "carrion"
```

From every pair of rows the library works out a table once, when the game
loads: for A and B, can A take B, and how attractive is it. The rule:

1. B is not A's own species, unless A's plan says so.
2. B's mass lies in one of A's ranges, and B uses a zone A takes prey in.
3. **A can catch B** by its `how`: `rush` and `pursuit` need A faster than
   B over the distance that matters; `ambush` needs a hidden approach;
   `stoop` needs B in the open; `dig` reaches into a `burrow`.
4. B's `defence` and group size lower the appeal. A pair with low appeal
   stays in the table but is hunted only by a very hungry animal.

At run time a predator looks the pair up and adds only what changes: is B
in a reachable zone *now*, what is B doing, how hungry is A.

So water, land and air need no separate hierarchies. A beaver in the
water is out of a lynx's reach and on the bank it is not; an eagle takes a
marmot from the ground but not from its burrow, and a bear digs it out.
The cost at run time is a table lookup, the same as a hierarchy's.

`check` writes the whole web out as a table for review: who can take
whom, and every pair that looks wrong. A plan may correct a pair
(`never = [{ defence = "armour" }]`, `prefers = [{ mob = "european_rabbit" }]`).
The hierarchy is a result that is reviewed, not an input that is
maintained.

**Food that is not a mob** is a *source* from `style/sources.toml`:
`grass`, `browse`, `fruit`, `roots`, `water_plants`, `seagrass`, `lichen`,
`wood`, `insects`, `shellfish`, `carrion`, `water_catch`. A place gives
food at a rate, with no animal behind it. A bear fishing, a heron striking
and an eagle taking a fish from the surface all use `water_catch`, which
works like the game's own fishing: the water's size and the time waited
decide the catch, and the catch is drawn as a held object. No fish is
looked for *(owner)*. Taking a real small animal, such as an eagle a
rabbit, is predation.
