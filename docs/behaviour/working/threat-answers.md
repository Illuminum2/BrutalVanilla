# Escapes, distress and noise

Other answers to a threat: into water, near a place, as steps, by a short flight; then death, distress and the noise of a hunt.

## Into the water

An animal that also crosses water (`cross_water`: the hippo, capybara,
beaver and frog) may flee `into = "water"`: its refuge is then any water
deeper than it stands (one block for an animal lower than the water in it),
which the game shows without a mark. It goes in at the nearest it can get to, then swims
out until it has four blocks of water on every side, or to the middle of
smaller water, always to a place nearer to it than to the danger. There its
`arrive` action plays, and it stays afloat for its `stay`: no ground animal
dives yet. A `then` must name the gait of its `cross_water`. Of the zones
a threat response's `starts` tests only `in_zone = "water"`, so the hippo
runs for the water only while on land.
A flight into water by an animal that does not swim stays deferred.

## Near or far from a place

`place_within` and `place_beyond` in those `starts` ask whether a marked
place of that kind lies within the blocks given, at most 16. So the badger
goes to a den that is near and else holds its ground, and the armadillo
runs to cover within 6 blocks and else rolls up.

## Answers as steps

Two answers written as `steps` run beside these. An action to its end and
then a gait for some blocks, in the state `fleeing`, is a second flight
that opens with that action (the saiga's `spring_up`, `after` its alert):
its blocks run as the time they take. One action until `threat_gone`, in
the state `hiding`, holds that action where the animal stands (the
armadillo's `roll_up`) and comes before every other response. Any other
`steps` at a threat is deferred by its key (#385).

## Short flights

A ground animal may also take short flights (`AirEscape`,
`tools/air_escape_plan.py`): a `flee` whose gait is a `fly` move (parrot, gull,
capercaillie) and a `fly_to` that starts within `threat_within` (the
chicken's `flutter_up`, before its run), `now_and_then` (`fly_about`) or
hungry outside a zone (the heron's `fly_to_water`): that one lands in the
zone or on the bank beside it, as near as it lies (provisional: no plan names the place).
Only when no such place has a way over at most 8 blocks above the higher
end does it cross above whatever ridge or wood lies between, and only from
where it has room for a circle, as it climbs in circles: at the bottom of a
narrow gorge it stays. The others never go higher than those 8 blocks for a way.
A `soar` that starts `hunger_above` with a `time_is` is a patrol (the gull's
`patrol_shore`): where it would only walk about, it takes off, glides a ring
of 16 blocks round its spawn point, `height` over the ground or water, for
its `time`, then lands on ground within 16 blocks. A flight a threat starts
takes over from it. It is not for a young one, and no patrol starts within
2 minutes of a flight (the ring, landing distance and pause are provisional).
The ring does not follow the shore.
It plays `leave`, flies without gravity up, across and down to a point
`distance` off and further from the threat, plays `arrive`, and watches as
after a run. A flight `into` a tree takes a treetop, a bough or
tier of leaves up to 12 blocks below it, or a roost in reach, else ground.
It starts only when the whole way is clear; from or to a place under a crown
the way may lead out to a side; up to a perch close above it, it
[flutters](home-rest-and-time.md#rest-and-waking) instead. With no such point
`distance` off (a small island, a clearing, below a closed canopy) it takes
the farthest one it can reach short of that, at least 4 blocks off and also
on the ground below the canopy (provisional); with none of those it stays
and says there is no landing point. Once calm, a bird left in a tree (not
on a roost it wants to [rest on](home-rest-and-time.md#rest-and-waking)) flies
back down, and so does one on a rock or another small
height that it cannot walk or swim off, with none of its marked places on
it; no plan says so yet. It takes the ground near by that it glides down to
with the least turning, at 3 blocks over the ground for each one down. One
whose `fly_to` goes `into` a tree `now_and_then` (the parrot's `fly_about`)
lives up there: it flies from crown to crown and comes down when it wants
food, not for want of another tree. When its next such flight is due is drawn
ahead: between two actions it may be free for a tick only. If its landing place is taken or it cannot get to it, it picks anew
from the air: on its way to a roost another roost once, then a tree if it
flies into trees, else the ground near by. A flight by air comes
before every other response, so a plan with a `warn` or `defend` beside it,
or a refuge on foot, is deferred. Of a flee's `distance` range on foot it
runs to the most.

## Boldness and defence

The profile's `bold` and `defence` do not change which response a grown one chooses yet
(design §14 leaves `bold` open); of the defences, only [armour](#armour) keeps off a blow. Those of `[profile.young]` decide whether a
young animal on the ground, in the water or in the crowns warns and defends as its plan's
`warn` and `defend` say (`GroundPlan.Young.Stand`):

- `defence = []`, no `defence` at all, or `bold` of 0.1 and less (animals that always run): never,
  also when it is hit or its group calls in distress;
- `defence = ["group"]`: while it sees a grown one of its kind within 32
  blocks, since alone it has no group to stand with (provisional);
- any other `defence`: as the grown.

One that may not does what else its plan has: it flees, climbs a tree or
watches (`YoungDefenceGameTest`). A `bold` above 0.1 is named as deferred, and
so are both keys for fliers, whose young display over their food as the grown do
(the eagle's and the vulture's, whose plans say they may). The rule ends when it is grown.

What a strike deals and how much health one has is the game's: AOA goes by the mass
of the form it has now, so a cub is weak; the lab gives every animal the same.

## Armour

An animal whose plan has `armour` in the `defence` of the form it has now wears the game's own armour
(`AnimatedMob.wearArmour`), so the game weighs each blow: what passes a player's armour passes this too (a fall,
drowning, magic, burning). Every other defence only lowers the appeal to hunters.

| | Armour points | An iron sword's 6 becomes |
|---|---|---|
| A hide, a carapace, or an open shell | 11, the game's for armadillo scutes on a wolf | 4.1 |
| Closed, while the action of its `hiding` steps holds | 20, the game's for a closed shulker | 1.9 |

While it is closed, an animal's own strike does nothing at all, also a vanilla one's: no damage, no push, no lameness,
only the thud on a shield. Its hunter leaves it after three strikes in a row on the closed shell (`ShutOut`, provisional) for the
30 seconds of any [prey it gave up](hunting.md#ambush-pursuit-and-kill). While it closes or opens it is not closed yet, and a young one whose
`defence` is `[]` has no armour. Tests: `ArmourGameTest`.

Sight angles, hearing, dulled senses while asleep,
and the `threat` signal are not modelled either. A plan's `hurt`
may be at most 5 seconds, because the game forgets the attacker then.

## A hit by its own kind

It is answered as the plan's `hurt` says, but calls nobody: `distress` is
sent only for another species. A hit that is itself such an answer is
forgotten by the one it strikes (`AnimatedMob.hurtServer`), so an accident
in a pride costs one blow back and no fight (`OwnKindGameTest`). Once it has
answered, the other is no threat to it any more, also without an `alert`. Rut and
squabble are pastimes and hurt nobody.

## Death

An animal that dies stops where it is: its action is cut and its routine ends
(`DeathGameTest`).

## Distress

Every animal hit by another species sends `distress`, heard 16 blocks
around (`AnimatedMob.hurtServer`). A member of its group whose `defend`
starts on it (wolf, hyena, lion) takes the attacker as its own threat for
5 seconds, unless it is hunting that one. Any other animal that hears
alarms (but not one about itself or its own kind, so a hunter goes on when its
prey warns of it) is alarmed when one of its species is hurt, or anyone by something
in `brutalvanilla-kit:threats`; one whose flee has a `group_state` runs from
the attacker of its own kind at once.

## Hunters come to distress

A ground hunter comes to the call of a hurt animal its diet takes and that
cannot take it, when it is hungry and has nothing to do (`come`): it walks
there in its wander's gait, stops 3 blocks short, and gives up after 15 s
(provisional). Its hunt starts as it always does. A water hunter does the same
in its water, at its wander's speed: the crocodile hears 16 blocks and notices
prey only within 8. Carrion eaters, diggers and fliers do not come.

## The noise of a hunt

A hunt that `sends = "noise"` is heard 8 blocks around while it chases
(`HuntDriver`). It starts an alert that has `{ signal = "noise" }` among
its starts (ocelot, otter), but raises no fear, so it wakes no sleeper. What
the animal hunts itself, unless a threat, starts none: it only looks. A
plan's own `[reactions.noise]` alarms it as a neighbour's alarm does: any
noise the rhinos (`other`), only a threat's the red deer (`it_can_take_me`).
A dig (`DigOutDriver`) is heard the same way while it digs, unless its plan
`sends` `""`. Any other ground animal only looks (`look`) at the noise of a
threat or of what it hunts: its head turns for 2 s (provisional) and it gets
a little fear, which wakes no sleeper and breaks off nothing. Swimmers and
fliers look the same way (`Glance`, without the fear) as they swim or fly on;
a flier only at a threat. Any animal that goes into water at more than 4
blocks a second (provisional: at a run, or falling in) or takes off (its
`take_off`) is heard the same way, whatever its plan says.
