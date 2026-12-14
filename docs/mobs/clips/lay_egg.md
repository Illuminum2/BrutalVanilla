# lay_egg

An action: settling onto the belly, straining while the egg comes,
standing and calling; the egg is the game's
([vocabulary](../../../style/animations.toml)). Draft, 2026-12-10.

## What the animal does

A hen sits in the nest, strains with the tail pumping, stands and gives
a short loud cackle, the egg song (from memory; a real hen sits much
longer).

## Shape

The chicken's (`mobs/chicken/build.py`, `lay_egg`), 6.4 s, loop section
1.0 to 3.4 s, claims `body`, `head`, `tail`, `leg_right`, `leg_left`:

- 0 to 0.9 s: onto the belly as in `sleep`: the body down by the height
  of its lowest box, the legs drawn up by the same and 1 texel inwards so
  the feet end inside the body.
- 1.0 to 3.4 s: strained, the body 0.4 texel forward; three pumps of
  0.8 s, tail `-10 * sin(pi * c / 0.8) ** 2` and body `-3 * ...` with the
  same phase.
- 3.6 to 4.4 s: up to rest.
- 4.7 to 5.7 s: the cackle, the head 16 degrees up and 0.4 texel higher,
  jerking `-7 * |sin(pi * (t - 4.7) / 0.33)|`; back to rest at 6.3 s.

## What went wrong before

- Chicken (2026-12): a lag on a pose that is followed by another pose
  0.1 s later makes the timeline refuse ("would arrive before leaving");
  leave the lag off there.

## Examples

None yet.
