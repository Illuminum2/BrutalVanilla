# The exemplar plans in draft 2: wishes and what is still wrong

A dated study: the wishes, and the gaps draft 2 left.

## wishes

### archetype burrower: fits alpine_marmot

- **bear.dig_out**: Digs marmots out of their burrows (template dig_out); there is no dig clip, so this waits for one (open)

### archetype herd_grazer: fits red_deer

- **eurasian_lynx.stare_back**: A grazer that stares at a stalker it spotted makes it give up: the alarm's about_me give_up does this; check it holds (open)

### archetype pack_hunter: fits no plan yet

- **red_deer.bunch_and_run**: The herd bunches and runs together; the hunters single out the slowest or a calf (open)

### archetype raptor: fits no plan yet

- **alpine_marmot.eagle_or_fox**: One whistle for a threat from the air, a series for one on the ground; the colony flees into burrows from either (alarm kind aerial or ground) (open)

### archetype stalker: fits eurasian_lynx

- **red_deer.stare_down**: Hunted mostly as calves and hinds; a deer that has spotted a stalker stares at it and stamps, and the stalker gives up (the alarm is about the hunter) (open)

### kind fish: fits no plan yet

- **bear.salmon_run**: Waits at a rapid for leaping fish in autumn; needs a fish mob or the water_catch source to come in runs (open)

### kind hoofed: fits red_deer

- **alpine_marmot.whistle_heard**: Grazers near a colony take the marmot's whistle as their own warning (answered by red_deer: taken up, By the general rule: the marmot's alarm is about a threat that can take the deer too, so the deer alerts)

### mob bear: fits bear

- **bear.charge_speed**: A bear charges at about 13 m/s over a short distance; its run clip's natural speed is 1.9 blocks a second, so it catches nothing that runs. Needs a faster run or a charge gait (open)

### mob heron: fits heron

- **heron.walk_and_peer**: A slow wading walk with the neck forward, peering down: there is no such clip, so the heron feeds only by standing and striking (open)

### mob red_deer: fits red_deer

- **eurasian_lynx.kill_under_cover**: A hind or calf taken drags the kill a short way and covers it; the herd moves off, not the hunter (the carry here is a start) (answered by bear: taken up, The bear's carrion diet and the food signal (eats_it, heavier) bring it to a lynx's kill, and the lynx gives way)
- **red_deer.harem**: In the rut a stag keeps a group of hinds together, walking round it and roaring; needs an interaction with several others (open)

## Still wrong

Pairs in the web:

- **The bear catches nothing that runs.** Its run clip's natural speed is
  1.9 blocks a second against the hind's 5.6, so every deer row and the
  lynx are "never caught". A real bear charges at about 13 m/s (estimate).
  Kept honest in the plan and raised as the bear's wish `charge_speed`:
  it needs a faster run clip or a charge gait, not a made-up speed.
- **The bear takes marmots in the open** (rush, 1.9 against 1.5 x 1.2, the
  burrow counted as a refuge). Real bears mostly dig marmots out; that
  needs a dig clip (wish `dig_out`).
- **The bear takes the lynx's kittens**: allowed by mass, real but rare;
  the odd-pair rule flags it as a carnivore taken. Left as is.
- **The lynx takes the hind no more.** Its prey mass is now 1 to 60 kg, so
  calves are its red deer; real lynx take hinds now and then, but with
  120 kg it also took the 70 kg player. The web has no way to say "rarely"
  short of the appeal; the player row is the reason for the lower bound.
- **The player row's appeal** (hungry only for a stag) means nothing for
  the player; it is shown only because the player is a hunter row too.
- **Young rows move at 0.7 of the adult** (an estimate in the checker, not
  a plan field), and a fledgling heron is taken to fly.

Reactions:

- **Threat by mass alone.** `give_way_or_answer` compares masses, so a
  red deer "answers" a marmot's or a lynx's threat. A shy deer (bold 0.2)
  would give way; the rule should weigh `bold` too.
- **Same-species food.** A bear "stays away" from its own kill's food
  signal because it is not heavier than itself; the sender should be left
  out of its own signal.
- **Distress brings the lighter hunters.** A hurt marmot brings the bear
  and the lynx (`come`, i_can_take_it) and the heron about the young; real
  enough for the bear, but the heron answers as if it could take an adult.
  The relation is by species, not by the row (adult or young) that calls.
- **Alarm as give_up.** A lynx that is the subject of a deer's or heron's
  alarm gives up (`about_me`): that is the `stare_down` wish working by the
  default rule. The marmot's colony now flees on its alarm (its plan's
  `group = "flee"` wins over the default `it_can_take_me = alert`, see the
  rule in the plan format).
