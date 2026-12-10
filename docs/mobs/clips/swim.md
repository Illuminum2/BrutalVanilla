# swim

A gait through water, played by time ([vocabulary](../../../style/animations.toml),
[what a gait claims](../animating.md#what-a-gait-claims)). Draft,
2026-12-10: only the frog's kick is written here; add the fish and the
paddlers.

## What the animal does

A frog (general knowledge): legs stretched out behind in the glide; the
hind legs draw up and kick back together, the arms swept back along the
body or paddling a little.

## Shape

The common frog's, 1.4 s a loop:

- 0 to 0.35 s: the glide, hind legs stretched back (hip -165), arms swept
  back (-50).
- to 0.85 s: the hind legs draw up (hip -75, heel +20), the arms reach
  forward (+25), a little ahead of the legs.
- to 1.15 s: the kick, eased at both ends, the arms paddling back with it.
- to 1.4 s: the glide again.

The tadpole's tail waves (`wave(25, 0.7)` of yaw); the adult's tail
group is empty. The card claims `tail` for `swim`.

## What went wrong before

- A kick of 0.14 s, eased only at its end, read as abrupt; 0.3 s eased
  at both ends was asked for (common frog, note 16).
- Arms held still read as dead weight; the contributor wanted them to
  paddle with the kick.

## Examples

None the owner has called good yet.

A tadpole (common frog's young form, 2026-12): the body still, the tail
beating 25 degrees each way; its walk and run, which a form must carry,
are the same tail beat (0.6 s and 0.35 s a beat) at the adult's clip
lengths, since nothing hops in water. Clips it cannot do at all
(eat_ground, croak) are empty clips of the adult's lengths: the
contributor did not want rasping or tail flicks standing in for them.
