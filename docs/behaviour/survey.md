# Mob behaviour: survey of all mobs

**Status: 2026-12-14, worked from draft 1 of the [design](design.md).** A first pass over every
mob in `mobs/` (62), from each mob's `behaviour.md` summary and its card's animation list only;
models and scripts were not read. Archetypes are proposals (the draft's names where they fit, the
rest invented and listed below). Food is in the draft's classes; classes the draft lacks are in
*italics*. Masses of prey are estimates.

Special needs, as letters:

| Letter | Need |
|---|---|
| F | flight (take-off, flying, landing as modes) |
| P | perching or roosting off the ground (branch, ledge, ceiling) |
| W | fishing from the `water_catch` source |
| B | burrow or den (a place it goes into or digs) |
| K | carrying prey or food |
| C | climbing (trees or rock as a zone) |
| S | swimming or diving (water as a zone) |
| G | group hunting or a group that defends together |
| D | a display (rut, courtship, threat with its own clip) |
| R | riding, taming or a farm animal's vanilla duties |
| O | other: named in the row |

## Table

| id | archetype | zones; modes | social | eats | needs |
|---|---|---|---|---|---|
| addax | wary_herd_grazer | ground; ground | herd | grass, browse | O: seeks shade in heat |
| african_bush_elephant | bold_large_grazer | ground, shallows; ground | family herd | grass, browse | G, D (mock charge), O: trunk feeding |
| alpine_chamois | cliff_grazer | ground, rock; ground | herd | grass, browse | C (rock), O: escape uphill by leaps, whistle alarm |
| alpine_ibex | cliff_grazer | ground, rock; ground | herd | grass | C (rock), D (clash) |
| alpine_marmot | colony_burrower | ground, burrow; ground, burrow | colony | grass | B, O: sentry, hibernation |
| badger | nose_down_forager | ground, burrow; ground, burrow | family | *insects*, roots, fruit, animal 0.02 to 2 kg | B, O: digging for food |
| bear | bold_omnivore | ground, shallows, water, tree; ground, swim, climb | alone | water_catch, berries, grass, roots, carrion, animal 2 to 120 kg | W, K, C, S, D (rear), B (den), O: hibernation |
| bison | bold_large_grazer | ground; ground | herd | grass | G (herd defends), D (warn), O: wallow |
| brown_throated_sloth | tree_dweller | tree; climb, ground, swim | alone | browse | C, P (hangs), S, O: almost never on the ground |
| capybara | wary_herd_grazer | ground, shallows, water; ground, swim | herd | grass | S, O: flees into water, sits |
| cattle | farm_grazer | ground; ground | herd | grass | R (milk, breeding) |
| chicken | farm_grazer | ground; ground, flutter | flock | seeds, *insects* | R (eggs), O: flaps to slow a fall |
| common_frog | pond_hopper | ground, shallows, water; ground, swim | alone | *insects* | S, O: hops, croaks in chorus |
| common_hippopotamus | bold_large_grazer | water, shallows, ground; swim, ground | herd | grass (at night) | S, D (warn), O: day in water, night on land |
| common_ostrich | running_bird | ground; ground | small group | grass, seeds | D (warn), O: outruns, no flight despite a fly clip |
| common_pipistrelle | night_flier | air, perch; fly | colony | *insects* (in the air) | F, P (hangs from a ceiling), O: catching flying insects |
| crocodile | water_ambusher | water, shallows, ground; swim, ground | alone | animal 1 to 300 kg, carrion | S, K (drags into water), D (hiss), O: death roll, basking |
| domestic_cat | ambush_hunter | ground; ground | alone | animal 0.02 to 2 kg, fish (given) | R (tame), O: sits, grooms |
| domestic_sheep | farm_grazer | ground; ground | flock | grass | R (shearing, dyeing), G (flock) |
| donkey | farm_grazer | ground; ground | small herd | grass | R (ride, chest), D (bray), O: stands its ground |
| dromedary | farm_grazer | ground; ground | small herd | browse | R (two riders, kneels), O: dash |
| eurasian_beaver | bank_builder | ground, water; ground, swim | family | browse, *wood* | S, B (lodge), O: fells trees, tail-slap alarm |
| eurasian_lynx | ambush_hunter | ground, tree; ground | alone | animal 0.5 to 30 kg, carrion | K, C |
| eurasian_otter | water_hunter | ground, water; ground, swim | alone | water_catch, animal 0.1 to 2 kg | W (underwater), S, B (holt), O: eats on the bank |
| european_herring_gull | shore_scavenger | air, water, ground; fly, glide, swim | flock | water_catch, carrion, scraps | F, S (floats), W, O: comes to anyone who fishes, steals |
| european_rabbit | colony_burrower | ground, burrow; ground, burrow | colony | grass | B, O: zigzag flight, thump alarm |
| fennec_fox | nose_down_forager | ground, burrow; ground, burrow | family | *insects*, animal 0.02 to 0.5 kg, fruit | B (digs den), O: hunts by ear (pounce) |
| goblin | pack_raider | ground; ground | group (village) | carrion, scraps, meat held | G, O: a creature with villages and a club, not an animal |
| golden_eagle | soaring_raptor | air, perch, ground; fly, glide | pair | animal 0.5 to 6 kg, carrion | F, P, K, O: stoop, mantling over prey |
| great_white_shark | open_water_hunter | water, deep; swim | alone | animal 20 to 500 kg (seals) | S, O: rush from below, circling |
| green_sea_turtle | sea_grazer | water, ground (beach); swim, ground | alone | *seagrass* | S, B (nest digging), O: nesting on beaches |
| grey_seal | water_hunter | water, ground (shore); swim, ground | colony on haul-outs | water_catch | W, S, O: hauling out, basking |
| grey_wolf | pursuit_pack_hunter | ground; ground | pack | animal 2 to 250 kg, carrion | G, K, D (howl), R (tame, vanilla dog) |
| griffon_vulture | soaring_scavenger | air, perch; fly, glide | colony | carrion | F, P (cliff ledge), O: finds carcasses from the air |
| heron | wading_fisher | shallows, ground, air, perch; ground, fly | alone | water_catch, animal 0.01 to 0.5 kg | W, F, P (no clip) |
| horse | farm_grazer | ground; ground | herd | grass | R (tame, saddle, armour, ride), D (rear) |
| lion | ambush_hunter | ground; ground | pride | animal 20 to 500 kg, carrion | G, D (roar), K, C (low; cubs any tree) |
| moose | bold_large_grazer | ground, shallows, water; ground, swim (no clip) | alone | browse, *water plants* | D (warn, thrust), O: wading browser |
| musk_ox | bold_large_grazer | ground; ground | herd | grass, *lichen* | G (defensive ring) |
| northern_pike | water_ambusher | water; swim | alone | water_catch, animal 0.01 to 2 kg (fish, ducklings) | S, O: needs a fish mob or the source; lurking among weeds |
| ocelot | ambush_hunter | ground, tree; ground | alone | animal 0.05 to 5 kg (chickens) | C, R (vanilla trust) |
| orca | pod_hunter | water, deep; swim | pod | animal 50 to 2000 kg, water_catch | S, G, O: surfacing to breathe, breach, spyhop |
| parrot | perching_bird | perch, air, ground; fly, perch | flock | fruit, seeds | F, P, R (tame, shoulder), D (dance to music) |
| plains_zebra | wary_herd_grazer | ground; ground | harem herd | grass | G (stallion defends), O: no trot clip |
| platypus | nose_down_forager | water, ground, burrow; swim, ground | alone | *insects* (water bottom) | S, B, O: feeds under water, floats |
| polar_bear | bold_omnivore | ground (ice), water; ground, swim | alone (mother with cub) | animal 30 to 150 kg (seals), carrion | S, K, D (rear), O: defends cub, still-hunting at holes |
| red_deer | wary_herd_grazer | ground, shallows; ground | herd | grass, browse | D (roar, clash), O: rut, seasons |
| red_squirrel | tree_dweller | tree, ground; climb, ground | alone | seeds, fruit | C, O: caches (bury), eats held food |
| reindeer | wary_herd_grazer | ground; ground | herd | *lichen*, grass | O: digs through snow to feed, long migrations |
| reticulated_giraffe | wary_herd_grazer | ground; ground | loose herd | browse (high) | O: drinking splay, feeding height |
| sabre_toothed_tiger | ambush_hunter | ground; ground | alone or group (unknown) | animal 50 to 1000 kg | D (warn, roar), K, O: wrestles big prey |
| saiga_antelope | wary_herd_grazer | ground; ground | herd | grass | O: leaps in flight, migration |
| sand_cat | ambush_hunter | ground, burrow; ground | alone | animal 0.02 to 1 kg | B (dig, hide), O: listens for prey under sand |
| spotted_hyena | pursuit_pack_hunter | ground; ground | clan | animal 5 to 250 kg, carrion | G, K, D (whoop), O: steals kills |
| striped_skunk | nose_down_forager | ground, burrow; ground | alone | *insects*, fruit, animal 0.01 to 0.5 kg | B (den), D (warn), O: spray defence |
| three_banded_armadillo | nose_down_forager | ground; ground | alone | *insects* | O: rolls up as defence, digs |
| tiger | ambush_hunter | ground, water; ground, swim | alone | animal 20 to 300 kg | S, K, D (roar, rub, scratch marks), C (low; cubs any tree) |
| walrus | hauling_out_swimmer | water, ground (shore, ice); swim, ground | herd | *shellfish* (seabed) | S, D (warn, roar), O: hauls out, feeds on the bottom |
| western_capercaillie | ground_bird | ground, air, tree; ground, fly | alone; leks | browse (pine shoots), seeds | F (short burst), D (lek display), P (roosts in trees, no clip) |
| white_rhinoceros | bold_large_grazer | ground; ground | small group | grass | D (warn), O: charge, wallow |
| wild_boar | bold_omnivore | ground; ground | sounder | grass, roots, fruit, carrion | D (warn, charge), G (sounder defends), O: rooting, wallow |
| woolly_rhinoceros | bold_large_grazer | ground; ground | alone | grass (swept snow) | D (warn, charge), O: sweeps snow with the horn |

## Counts

Archetypes (62 mobs, 27 archetypes):

| Archetype | Mobs |
|---|---|
| wary_herd_grazer | 7 (addax, capybara, plains_zebra, red_deer, reindeer, reticulated_giraffe, saiga_antelope; and the farm grazers share most of it) |
| bold_large_grazer | 7 (elephant, bison, hippo, moose, musk_ox, white and woolly rhino) |
| ambush_hunter | 7 (domestic_cat, lynx, lion, ocelot, sabre-tooth, sand_cat, tiger) |
| farm_grazer | 6 (cattle, chicken, sheep, donkey, dromedary, horse) |
| nose_down_forager | 5 (badger, fennec_fox, platypus, striped_skunk, armadillo) |
| bold_omnivore | 3 (bear, polar_bear, wild_boar) |
| colony_burrower | 2 (alpine_marmot, european_rabbit) |
| cliff_grazer, pursuit_pack_hunter, water_ambusher, water_hunter, tree_dweller | 2 each |
| wading_fisher, soaring_raptor, soaring_scavenger, shore_scavenger, perching_bird, ground_bird, running_bird, night_flier, pond_hopper, bank_builder, open_water_hunter, sea_grazer, hauling_out_swimmer, pod_hunter, pack_raider | 1 each |

The 15 archetypes with one mob each say that the archetype list is too fine or that most mobs
are an archetype plus a mode: by what the library must build they fall into about five families,
grazers and browsers, land hunters, water mobs, birds and bats, and small foragers and burrowers.

Special needs (a mob counts once per need):

| Need | Mobs | Count |
|---|---|---|
| D display | elephant, ibex, bear, bison, crocodile, donkey, hippo, ostrich, wolf, horse, lion, moose, parrot, polar_bear, red_deer, sabre-tooth, hyena, skunk, tiger, walrus, capercaillie, white rhino, wild_boar, woolly rhino | 24 |
| S swim or dive | bear, sloth, capybara, frog, hippo, crocodile, beaver, otter, gull, shark, turtle, seal, orca, pike, platypus, polar_bear, tiger, walrus, moose (no clip) | 19 |
| B burrow or den | marmot, badger, bear, beaver, otter, rabbit, fennec_fox, turtle (nest), platypus, sand_cat, skunk | 11 |
| G group hunting or defence | elephant, bison, sheep, goblin, wolf, lion, musk_ox, orca, zebra, hyena, wild_boar | 11 |
| K carrying prey | bear, crocodile, lynx, golden_eagle, wolf, lion, polar_bear, sabre-tooth, hyena, tiger | 10 |
| F flight | pipistrelle, gull, golden_eagle, griffon_vulture, heron, parrot, capercaillie (chicken flutters, ostrich does not fly) | 7 |
| R riding, taming, farm duties | cattle, chicken, cat, sheep, donkey, dromedary, wolf, horse, ocelot, parrot | 10 |
| P perching | sloth (hangs), pipistrelle, golden_eagle, griffon_vulture, heron, parrot, capercaillie | 7 |
| C climbing (tree or rock) | chamois, ibex, bear, sloth, domestic_cat, lynx, lion, ocelot, red_squirrel, tiger | 10 |
| W fishing (`water_catch`) | bear, otter, gull, seal, heron, pike, orca | 7 |

Other needs that recur: seasons (rut, hibernation, migration, nesting: at least 8 mobs), a held or
carried food object (eat_held: beaver, squirrel, parrot, goblin), surfacing to breathe (orca,
hippo, seal, walrus), basking or hauling out (crocodile, seal, walrus, vulture), sitting
(capybara, cat, wolf), and food classes the draft lacks: *insects* (8 mobs), *lichen*, *shellfish*,
*seagrass*, *wood*, *water plants*.

## Order of library features by mobs unlocked

Counted by how many mobs could run a full plan once the feature exists on top of the ones before.
A mob needs every one of its needs met; the figure is cumulative and rough (a hand count, each mob
put at the first step that completes it; displays that are only an action count as step 2).

| Step | Feature | Mobs complete after it |
|---|---|---|
| 1 | One mob alone on the ground: drives, selector, wander, graze/browse, rest, flee, freeze and watch, general alarm | 9 (addax, cattle, reindeer, giraffe, saiga, zebra, armadillo, woolly rhino, white rhino without the charge) |
| 2 | Threat display and defence (warn, charge, attack), the group defends | 20 (+ elephant, bison, musk_ox, moose on land, ostrich, wild_boar, sheep, donkey, red_deer without the rut, skunk spray as an action, sabre-tooth without carrying) |
| 3 | Predation on the derived web: stalk, rush, pounce, kill, eat at the kill, carry | 28 (+ lynx, cat, ocelot without climbing, lion, sand_cat without the den, tiger on land, hyena, wolf) |
| 4 | Burrows and dens as places (go in, stay, come out, dig) | 32 (+ marmot, rabbit, badger, fennec_fox; sand_cat and skunk get their dens) |
| 5 | Water: swim mode, shallows, surfacing, the `water_catch` source | 45 (+ capybara, hippo, crocodile, beaver, otter, seal, walrus, turtle, frog, pike, shark, orca, platypus; the bear needs step 7 too) |
| 6 | Flight: take-off, fly, glide, land, perch | 52 (+ heron, gull, eagle, vulture, parrot, capercaillie, pipistrelle) |
| 7 | Climbing as a zone (trees and rock ledges) | 57 (+ chamois, ibex, red_squirrel, sloth, bear) |
| 8 | Riding and taming as vanilla does it | 60 (+ horse, dromedary, polar_bear's cub defence needs the mother-and-young interaction; cattle, sheep and chicken already run as plain grazers) |

Seasons (rut, hibernation, migration) and named interactions (clash, harem, mother and young)
improve about 15 of these mobs but complete none on their own; they can come after step 5. The
goblin (villages, a held club, raids) needs work of its own and is not counted; the pipistrelle
is counted at step 6 although catching insects in the air is a source the draft does not have.
Water before flight is the larger gain (13 mobs against 7), and burrows are cheap and unlock 7.
