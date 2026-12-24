/**
 * How a bird flies: the numbers of its wings ({@link brutalvanilla.flight.Airframe}), the physics
 * ({@link brutalvanilla.flight.Flyer}) and the steering ({@link brutalvanilla.flight.Pilot}). Plain Java, no Minecraft
 * classes, no random numbers and, but for looking ahead near an edge, no allocations per step. Blocks, seconds and
 * radians; a heading is Minecraft's yaw
 * (0 looks to +z, growing clockwise seen from above), a positive bank lowers the right wing. See
 * docs/behaviour/working/flight.md.
 */
@NullMarked
package brutalvanilla.flight;

import org.jspecify.annotations.NullMarked;
