# The exemplar plans in draft 2: check, web and signals

A dated study: the checker's output on the five plans in draft 2.

## check

```
warning: mobs/alpine_marmot/behaviour.toml sounds.alarm.clip: whistle has no mark sound yet; it sounds at the clip's start
warning: mobs/bear/behaviour.toml sounds.threat.clip: rear has no mark sound yet; it sounds at the clip's start
warning: mobs/bear/behaviour.toml sounds.eat.clip: eat_ground has no mark sound yet; it sounds at the clip's start
warning: mobs/bear/behaviour.toml sounds.splash.clip: pounce has no mark sound yet; it sounds at the clip's start
warning: mobs/eurasian_lynx/behaviour.toml sounds.eat.clip: eat_ground has no mark sound yet; it sounds at the clip's start
warning: mobs/heron/behaviour.toml sounds.alarm.clip: take_off has no mark sound yet; it sounds at the clip's start
warning: mobs/heron/behaviour.toml sounds.wingbeat.clip: take_off has no mark sound yet; it sounds at the clip's start
warning: mobs/heron/behaviour.toml sounds.splash.clip: strike has no mark sound yet; it sounds at the clip's start
warning: mobs/red_deer/behaviour.toml sounds.alarm.clip: alert has no mark sound yet; it sounds at the clip's start
warning: mobs/red_deer/behaviour.toml sounds.roar.clip: roar has no mark sound yet; it sounds at the clip's start
warning: mobs/red_deer/behaviour.toml sounds.eat.clip: graze has no mark sound yet; it sounds at the clip's start
5 plans: 0 errors, 11 warnings
```

The warnings are all sound clips without a mark `sound` (none exists yet).
No clip is unplayed: every action, gesture and gait of the five cards is in
some behaviour or in `moves`.

## web

| Prey row (kg) | bear | eurasian_lynx | heron | player |
|---|---|---|---|---|
| alpine_marmot (5) | rush, yes (ground) | ambush, yes (ground) | - | shoot, yes (ground) |
| alpine_marmot.young (1) | rush, yes (ground) | ambush, yes (ground) | strike, yes (ground) | shoot, yes (ground) |
| bear (250) | - | - | - | shoot, low (ground, shallows, tree, water) |
| bear.old (300) | - | - | - | shoot, low (ground, shallows, tree, water) |
| bear.young (10) | - | - | - | shoot, yes (ground, shallows, tree, water) |
| eurasian_lynx (22) | never caught (ground) | - | - | shoot, yes (ground) |
| eurasian_lynx.young (2) | rush, yes (ground) | - | - | shoot, yes (ground) |
| heron (1.5) | never caught (ground, shallows) | ambush, yes (ground) | - | shoot, yes (air, ground, shallows) |
| heron.young (1) | never caught (ground, shallows) | ambush, yes (ground) | - | shoot, yes (air, ground, shallows) |
| red_deer (190) | never caught (ground, shallows) | - | - | shoot, hungry only (ground, shallows) |
| red_deer.female (100) | never caught (ground, shallows) | - | - | shoot, low (ground, shallows) |
| red_deer.old (220) | never caught (ground, shallows) | - | - | shoot, hungry only (ground, shallows) |
| red_deer.young (15) | never caught (ground, shallows) | ambush, yes (ground) | - | shoot, yes (ground, shallows) |
| player (70) | never caught (ground, shallows) | - | - | - |

Odd pairs (rules: a pair in range that is never caught; prey heavier than the hunter with appeal yes; a carnivore as prey; two that can take each other; a hunter that takes the player; a hunter that takes nothing):

- bear takes eurasian_lynx by mass and zone (ground) but never catches it by rush
- bear takes eurasian_lynx.young, a carnivore
- bear takes heron by mass and zone (ground, shallows) but never catches it by rush
- bear takes heron.young by mass and zone (ground, shallows) but never catches it by rush
- bear takes red_deer by mass and zone (ground, shallows) but never catches it by rush
- bear takes red_deer.female by mass and zone (ground, shallows) but never catches it by rush
- bear takes red_deer.old by mass and zone (ground, shallows) but never catches it by rush
- bear takes red_deer.young by mass and zone (ground, shallows) but never catches it by rush
- bear takes player by mass and zone (ground, shallows) but never catches it by rush

## signals

Rows are only reactions other than ignore. In brackets: the relation the
reaction came from, then the species the signal is about (for alarm and
distress, every hunter that can take the sender).

| Sender, signal (from) | Receiver | Reaction (relation; about) |
|---|---|---|
| alpine_marmot distress (hurt (the library)) | alpine_marmot | alert (it_can_take_me; bear, eurasian_lynx, heron, player) |
| alpine_marmot distress (hurt (the library)) | bear | come (i_can_take_it; bear, eurasian_lynx, heron); alert (it_can_take_me; player) |
| alpine_marmot distress (hurt (the library)) | eurasian_lynx | alert (it_can_take_me; bear, player); come (i_can_take_it; eurasian_lynx, heron) |
| alpine_marmot distress (hurt (the library)) | heron | come (i_can_take_it; bear, heron); alert (it_can_take_me; eurasian_lynx, player) |
| alpine_marmot distress (hurt (the library)) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| alpine_marmot alarm (behaviour alert) | alpine_marmot | flee (group; bear, eurasian_lynx, heron, player) |
| alpine_marmot alarm (behaviour alert) | bear | give_up (about_me; bear); alert (it_can_take_me; player) |
| alpine_marmot alarm (behaviour alert) | eurasian_lynx | alert (it_can_take_me; bear, player); give_up (about_me; eurasian_lynx) |
| alpine_marmot alarm (behaviour alert) | heron | alert (it_can_take_me; eurasian_lynx, player); give_up (about_me; heron) |
| alpine_marmot alarm (behaviour alert) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| alpine_marmot contact (sound contact) | alpine_marmot | move_nearer (group) |
| alpine_marmot threat (sound threat) | bear | answers (heavier) (about_me; bear) |
| alpine_marmot threat (sound threat) | eurasian_lynx | answers (heavier) (about_me; eurasian_lynx) |
| alpine_marmot threat (sound threat) | heron | gives way (not heavier) (about_me; heron) |
| alpine_marmot threat (sound threat) | red_deer | answers (heavier) (about_me; red_deer) |
| alpine_marmot noise (sound dig) | bear | look (i_can_take_it) |
| alpine_marmot noise (sound dig) | eurasian_lynx | look (i_can_take_it) |
| alpine_marmot noise (sound dig) | heron | look (i_can_take_it) |
| bear distress (hurt (the library)) | alpine_marmot | alert (it_can_take_me; player) |
| bear distress (hurt (the library)) | bear | alert (it_can_take_me; player) |
| bear distress (hurt (the library)) | eurasian_lynx | alert (it_can_take_me; player) |
| bear distress (hurt (the library)) | heron | alert (it_can_take_me; player) |
| bear distress (hurt (the library)) | red_deer | alert (it_can_take_me; player) |
| bear food (behaviour eat_kill) | bear | stays away (not heavier) (eats_it) |
| bear threat (behaviour warn) | alpine_marmot | gives way (not heavier) (about_me; alpine_marmot) |
| bear threat (behaviour warn) | eurasian_lynx | gives way (not heavier) (about_me; eurasian_lynx) |
| bear threat (behaviour warn) | heron | gives way (not heavier) (about_me; heron) |
| bear threat (behaviour warn) | red_deer | gives way (not heavier) (about_me; red_deer) |
| eurasian_lynx distress (hurt (the library)) | alpine_marmot | alert (it_can_take_me; bear, player) |
| eurasian_lynx distress (hurt (the library)) | bear | come (i_can_take_it; bear); alert (it_can_take_me; player) |
| eurasian_lynx distress (hurt (the library)) | eurasian_lynx | alert (it_can_take_me; bear, player) |
| eurasian_lynx distress (hurt (the library)) | heron | alert (it_can_take_me; player) |
| eurasian_lynx distress (hurt (the library)) | red_deer | alert (it_can_take_me; player) |
| eurasian_lynx noise (behaviour hunt) | bear | look (i_can_take_it) |
| eurasian_lynx food (behaviour eat_kill) | bear | comes (heavier) (eats_it) |
| eurasian_lynx threat (sound threat) | alpine_marmot | gives way (not heavier) (about_me; alpine_marmot) |
| eurasian_lynx threat (sound threat) | bear | answers (heavier) (about_me; bear) |
| eurasian_lynx threat (sound threat) | heron | gives way (not heavier) (about_me; heron) |
| eurasian_lynx threat (sound threat) | red_deer | answers (heavier) (about_me; red_deer) |
| eurasian_lynx courting (sound court) | eurasian_lynx | answer (kin) |
| heron distress (hurt (the library)) | alpine_marmot | alert (it_can_take_me; eurasian_lynx, player) |
| heron distress (hurt (the library)) | bear | alert (it_can_take_me; player) |
| heron distress (hurt (the library)) | eurasian_lynx | come (i_can_take_it; eurasian_lynx); alert (it_can_take_me; player) |
| heron distress (hurt (the library)) | heron | alert (it_can_take_me; eurasian_lynx, player) |
| heron distress (hurt (the library)) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| heron alarm (behaviour alert) | alpine_marmot | alert (it_can_take_me; eurasian_lynx, player) |
| heron alarm (behaviour alert) | bear | alert (it_can_take_me; player) |
| heron alarm (behaviour alert) | eurasian_lynx | give_up (about_me; eurasian_lynx); alert (it_can_take_me; player) |
| heron alarm (behaviour alert) | heron | alert (it_can_take_me; eurasian_lynx, player) |
| heron alarm (behaviour alert) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| heron threat (sound threat) | alpine_marmot | answers (heavier) (about_me; alpine_marmot) |
| heron threat (sound threat) | bear | answers (heavier) (about_me; bear) |
| heron threat (sound threat) | eurasian_lynx | answers (heavier) (about_me; eurasian_lynx) |
| heron threat (sound threat) | red_deer | answers (heavier) (about_me; red_deer) |
| heron noise (sound wingbeat) | eurasian_lynx | look (i_can_take_it) |
| red_deer distress (hurt (the library)) | alpine_marmot | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer distress (hurt (the library)) | bear | alert (it_can_take_me; player) |
| red_deer distress (hurt (the library)) | eurasian_lynx | come (i_can_take_it; eurasian_lynx); alert (it_can_take_me; player) |
| red_deer distress (hurt (the library)) | heron | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer distress (hurt (the library)) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer alarm (behaviour alert) | alpine_marmot | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer alarm (behaviour alert) | bear | alert (it_can_take_me; player) |
| red_deer alarm (behaviour alert) | eurasian_lynx | give_up (about_me; eurasian_lynx); alert (it_can_take_me; player) |
| red_deer alarm (behaviour alert) | heron | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer alarm (behaviour alert) | red_deer | alert (it_can_take_me; eurasian_lynx, player) |
| red_deer courting (behaviour roar) | red_deer | answer (group) |
| red_deer contact (sound contact) | red_deer | move_nearer (group) |
