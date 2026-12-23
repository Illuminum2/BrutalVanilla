# Cross-mob pass over the 62 plans

This page records what the plans show once they are read together, and
what has to change in the format before the cross-mob interactions are
planned. It is a list of findings for the owner's review, not an accepted
design. The plans were written against [draft 2](design.md) and the
[plan format](plan-format.md).

## What was checked

| Check | Result |
|---|---|
| `tools/behaviour_check.py check` | 62 plans, 0 errors, 130 warnings |
| Warnings | 125 sound clips without a `sound` mark; 4 card actions no behaviour plays (dromedary `dash`, horse `leap`, parrot `dance` and `perch`); the ostrich's `fly` gait is in no move mode |
| `web` | 164 prey rows against 23 hunters and the player |
| `signals` | 9420 sender, receiver and reaction rows |
| `wishes` | 257 wishes, 255 open |

Not checked: whether the behaviours inside one plan compete sensibly, and
anything in play. Masses, senses, group sizes, diet ranges and most speeds
in the 57 new plans are estimates and marked `# estimate`.

## The derived food web

The web works as a mechanism: nobody wrote a list of who eats whom, and
most rows read right. These rows are wrong, each for a reason that can be
fixed in one place.

1. **Clip speeds decide catches, and many are too slow.** A hunter
   "never catches" what its real animal runs down. The bear never catches
   60 rows, the spotted hyena 57, the goblin 34, the wolf 27, the badger
   20. The crocodile never catches a grazer at the water's edge and the
   orca never catches the shark. The plans take speeds from the clips'
   natural speeds, which were authored for looks (bear run 1.9 against a
   hind's 5.6; rabbit run 2.6 against about 10). Proposed: a plan states
   the speeds the animal is meant to have, and the lab reports clips whose
   natural speed is far from it. Until then the web cannot be tuned.
   *Resolved 2026-12-14:* plans state real top speeds (`profile.top`),
   scaled by one rule against the player; `speeds` lists the clips to re-time.
2. **Where animals live is not in the web.** The tiger takes 76
   rows, the polar bear 70, the ocelot 53, the golden eagle 50. Spawning is separate by
   decision, so in play most of these pairs never meet. The report should
   take a habitat column from the spawning definition once it exists, only
   to filter what it prints.
3. **A flier is never caught on the ground.** Chicken and capercaillie
   count as safe from every ground hunter because they have a `fly` mode.
   Proposed: a move mode can be marked as an escape only (short, low).
   *Resolved 2026-12-14:* `profile.escape`, set for both.
4. **Threats are weighed by mass only.** A skunk or badger gives way to
   anything heavier although its `bold` says otherwise. Proposed: weigh
   `bold` and defences into who gives way.
   *Resolved 2026-12-15:* a receiver no heavier than the sender still answers when it
   is at least as bold and has a defence besides `group`.
5. **The player cannot be left out of a diet.** `never` names mob
   folders, so the shark takes the player by default.
   *Resolved 2026-12-15:* `never` takes `{ mob = "player" }`; the shark uses it.
6. **A water-only hunter takes land animals standing in the shallows.**
   The orca's plan removed shallows by hand; the checker should flag it.
   *Resolved 2026-12-15:* the checker flags `ground` or `shallows` in the diet of a
   hunter with no ground mode. An ambush in the shallows counts the
   hunter's swim speed, so the crocodile takes a deer at the water's edge.
7. **Rows no mob hunts:** elephant, giraffe and both rhinos as adults,
   orca, shark, the pipistrelle and frog spawn. The first six are meant.
   The last two are too light for any diet range; bats and tadpoles need a
   hunter or a decision that they have none.

## Signals

Nearly all of the 9420 rows come from four defaults: `distress` to alert
(3438), `alarm` to alert (2424), `threat` to give way (1336) or answer
(1104). Findings:

- ~~A sender reacts to its own signal.~~ The sender is skipped; its own
  species in the report means its other members.
- ~~`distress` relations are judged by species, not by row.~~ The report
  gives `distress` per row, so a calf's reads unlike a bull's.
- Alarms cross species through the default only. Mixed herds (zebra with
  ostrich and giraffe) and the beaver's tail slap for other bank dwellers
  are wishes, and want an `alarm` rule by archetype.
- A territorial roar has no signal; lion, tiger and sabre-tooth use
  `courting` for it.
- `food` reaches 16 blocks by sight, far too short for vultures watching
  each other come down.

## Specific interactions the plans ask for

Five wishes name another mob outright, and they are the first candidates
for hand-written interactions:

| From | With | What |
|---|---|---|
| lion | spotted hyena | drive each other off a kill, by numbers |
| spotted hyena | lion | mob a kill together |
| polar bear | grey seal | wait at a breathing hole, which needs such a place |
| walrus | polar bear | the colony stampedes into the water, the bear takes a calf, the bulls hold close up |
| lynx | red deer | drags a hind or calf under cover; the herd moves off (answered in part by the bear's plan) |

Wishes addressed to a kind or archetype ask for the same few things many
times: stealing food from a hunter (gull, hyena, vulture waiting at a
kill), young dug out of burrows (badger, bear), ground birds crouching at
an alarm from the air, and smaller bold grazers giving way at water.

## Gaps in the format, by how many plans hit them

**Many plans**

- ~~The player as owner: taming, riding, breeding, commands, shoulder,
  brushing.~~ Answered by `[owner]`; the game runs only `tempt`, for animals on the ground and in the water, and
  an owner's following, `sit`, `greet`, defence and riding, on the ground. Eggs, a
  coop, a harness and a herder stay wishes.
- Clips described on cards but missing from play data.
- No template changes blocks: dams and lodges, digging a burrow, rooting,
  laying an egg, burying food.
- ~~`flee.move` is one gait.~~ `flee.then` names the gait in the `into`
  zone: run, then swim. The squirrel's climb waits with climbing.
- ~~`profile.young` must follow a parent.~~ Answered by `young.care`
  (`follow`, `carried`, `none`); not yet rendered or run in the game.
- No thirst and no water as a goal; no shade, mud wallow or midden place.
- Group shapes: a ring round the calves, a line, milling.

**A few plans**

- ~~`wait_and_strike` wants one clip.~~ It has a `strike` slot; the pike
  uses `lurk` and `attack`.
- `soar` and `stoop` have no take-off and no landing; `soar` takes one
  gait; nothing brings a bird down to a carcass.
- `alert` has one slot; a random gesture cannot be tied to a behaviour or
  a season. (`rest` now says `hold` for its time, and `lie` for its clip.)
- No condition for health, sex, falling, or the threat's zone (fleeing
  into water from a crocodile).
- Fish: no rule for keeping moving or for being out of water; fleeing
  "into water" does nothing for an animal already in it.
- No short winter torpor; no burrow dug by another animal.
- No kind for monsters or people (the goblin is a `mammal`).

## Set aside by the owner

- **Climbing** is not fully expressible yet: the run to the tree, the way
  down, holding at a height, leaping between crowns, places in a tree.
  This also holds for the cats. It waits for the project's own trees.
- **The skunk's spray** (a strike at range) is skipped for now.

## Proposed order

1. Stated speeds per plan, and the lab's report of clips that miss them.
   Everything in the web depends on it.
2. The small fixes: sender skips its own signal, distress by row, the
   player in `never`, the escape-only flight mode, `bold` in threats,
   `rest.hold`, a `strike` slot, two-gait `flee`. *Done 2026-12-15.*
3. Young that live apart or are carried.
4. The five named interactions and the kill-stealing rule, as the first
   hand-written and emergent cross-mob cases.
5. The player as owner, as its own slice. *Done 2026-12-16.*
6. Block-changing templates, with the burrows slice.
