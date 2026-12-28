# Clips, templates and archetypes of the exemplar plans

A dated study: which clips and behaviour templates five plans used.

## Clips and behaviours, per mob

Ambients (`breathe`, `sway`) and random gestures (`ear_flick`, `tail_swish`) are left out: the
game plays them on its own, so the draft's "every clip played by some behaviour" must exclude
them or every plan fails.

| Mob | Clips no behaviour plays | Behaviours that would need a clip the card lacks |
|---|---|---|
| red_deer | none (`trot` only as the herd's catch-up gait) | drinking (`drink`), swimming across water (`swim`), lying up to chew the cud without sleeping, wallowing in the rut (`wallow`), the calf following its mother (a young form) |
| eurasian_lynx | none | sitting to watch (`sit`; behaviour.md describes it, the card has none), warning (`warn` or `hiss`), climbing (`climb`), covering a cached kill (`bury`), the late-winter call |
| alpine_marmot | none (`walk` only after adding a wander behaviour for it) | digging the burrow (`dig`), going in and out of the burrow (no clip; it vanishes at the hole), greeting and play-fighting, basking (`bask`) |
| heron | none | the alarm croak and neck-stretched threat (`call` or `warn`), perching or roosting in a tree (`perch`, `roost`), gliding in to land (`glide`) |
| bear | none (`climb` has no reason to start; `rare = true` is a placeholder) | sniffing (`sniff`; the summary says it "stops to sniff"), the bluff charge (`charge`), digging for roots and marmots (`dig`), grazing grass in spring (`graze`), sitting, cubs |

## Templates and archetypes used

From the draft: `feed_at_source`, `flee`; archetypes `wary_herd_grazer`, `ambush_hunter`,
`colony_burrower`, `wading_fisher`. Invented here, consistently across the five:

| Archetype | What it must do |
|---|---|
| `wary_herd_grazer` | Graze and wander with the herd, freeze at a threat, flee together, rest by day |
| `ambush_hunter` | Watch, stalk unseen, pounce from close, eat at and come back to the kill; give up when spotted |
| `colony_burrower` | Graze near its burrow, keep a sentry, whistle, dash into the burrow and stay there a while |
| `wading_fisher` | Wade slowly in shallows, wait and strike at the `water_catch` source, fly off at a threat |
| `bold_omnivore` *(new)* | Forage many sources, warn before it fights, take over kills, hunt only what is close |

| Template | What it must do |
|---|---|
| `feed_at_source` | Go to a food source, play the feeding action, step on while feeding when the clip allows |
| `flee` | Run from a threat to a distance or for a time, with the herd |
| `wander` *(new)* | Move about at walking pace inside a home range or zone list |
| `follow_group` *(new)* | Keep within a distance of the group, hurrying with a faster gait when left behind |
| `freeze_and_watch` *(new)* | Stand still facing a threat, send alarm, then relax or hand over to flee |
| `rest` *(new)* | Sleep or lie up by time of day and tiredness, with the clip's hurry when woken |
| `call_out` *(new)* | Play a call action at intervals by urge and time of day, sending its signal |
| `sit_and_watch` *(new)* | Hold still at a vantage point, looking about (no clip needed) |
| `stalk_and_pounce` *(new)* | Approach seen prey in the stalk gait, pounce from close, chase briefly, finish with attack |
| `rush_prey` *(new)* | A short charge at close prey, ending in attack; no stalk |
| `eat_kill` *(new)* | Eat at a carcass for a time, come back to it later, send `food` |
| `eat_catch` *(new)* | Eat a caught water_catch item on the ground |
| `carry_prey` *(new)* | Carry a kill or catch to a place (cover, bank) in the `carrying` state |
| `fish_at_source` *(new)* | Stand at the `water_catch` source in the waiting loop; the source decides when the strike or pounce catches |
| `sentry` *(new)* | One of the group holds the lookout action while the others feed |
| `raise_alarm` *(new)* | Play an alarm gesture over whatever is playing and send alarm |
| `flee_to_refuge` *(new)* | Run to a refuge zone (burrow) and stay inside for a time |
| `hibernate` *(new)* | Stay asleep in a den or burrow for a season |
| `groom` *(new)* | Play a grooming action when idle and fed |
| `change_mode` *(new)* | Play a transition action between two movement modes (take_off, land) |
| `fly_to` *(new)* | Fly to a target place and land there |
| `warn_display` *(new)* | Play a threat display at a threat and send `threat` |
| `defend` *(new)* | Charge and attack a threat that stayed after the warning or hurt it |
| `mark_at_tree` *(new)* | Rub at a tree trunk when idle |
| `climb_tree` *(new)* | Climb a trunk in the climb mode |
| `cross_water` *(new)* | Swim when the path goes through water |

Also invented: the food sources `browse`, `berries`, `roots`; the diet `how` names `ambush`,
`rush`, `wait_and_strike`, `wait_and_pounce`; the places `burrow` (as a refuge), `den`, `cover`,
`bank`, `tree_trunk`; and about thirty condition keys (next section).
