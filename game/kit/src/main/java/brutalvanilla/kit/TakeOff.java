package brutalvanilla.kit;

import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Pilot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Gets an animal off its feet: it turns to where the air is free, crouches, and leaps from the ground or off an edge. */
final class TakeOff {
	/** Ticks a take-off may wait for the animal to get out of what it does. */
	private static final int READY = 3 * Wings.SECOND;
	/** Blocks ahead that are free where it takes off to, if any way is. */
	private static final int CLIMB_OUT = 12;
	/** Degrees a tick it turns towards its goal before it leaps. */
	private static final float TURN = 14;
	/** Cosine of the turn of its goal (45 degrees) after which it looks for a new way to leap. */
	private static final double SAME_WAY = 0.7;
	/** Leaps in blocks per second, forward and up: from the ground, to a hop from a perch, and to drop off one. */
	private static final double[] FROM_GROUND = {2.6, 3.1}, FROM_PERCH = {2.2, 1.5}, TO_DROP = {2.2, 0.8};
	/** A bird that stalls at this speed or a faster one leaps with those; a slower and smaller one in proportion. */
	private static final double FULL_LEAP = 4.4;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;
	private final AirSpace space;
	private final Lookout lookout;
	private final FlightClips clips;

	/** Ticks since it was to take off. */
	private int waited;
	/** The heading to its goal for which it chose {@link #faces}. */
	private double bound;
	/** The heading it leaps in, degrees. */
	private float faces;

	TakeOff(AnimatedMob mob, Flyer flyer, Pilot pilot, AirSpace space, Lookout lookout, FlightClips clips) {
		this.mob = mob;
		this.flyer = flyer;
		this.pilot = pilot;
		this.space = space;
		this.lookout = lookout;
		this.clips = clips;
	}

	/** @param push at most how many seconds it takes to leave the ground */
	void begin(float push) {
		anew();
		mob.stopMove();
		mob.getNavigation().stop();
		clips.takeOff(push);
	}

	/** It chooses the way it leaps anew. */
	void anew() {
		waited = 0;
	}

	/** Gets ready for a leap towards a place. Whether it is. */
	boolean ready(Vec3 to) {
		double way = space.headingTo(to);
		if (waited == 0 || Math.cos(way - bound) < SAME_WAY) {
			bound = way;
			faces = Mth.wrapDegrees((float) Math.toDegrees(free(way, to)));
		}
		boolean leaving = clips.takingOff();
		boolean busy = mob.action() != null && !leaving;
		mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
		if (!busy) {
			Wings.face(mob, Mth.approachDegrees(mob.getYRot(), faces, TURN));
		}
		boolean faced = Math.abs(Mth.degreesDifference(mob.getYRot(), faces)) < 1;
		if (++waited < READY && (busy || leaving && !clips.leaves() || !faced)) {
			return false;
		}
		if (leaving) {
			mob.cut();
		}
		return true;
	}

	/** Leaps towards a place, the way it faces. */
	void leap(Vec3 to) {
		lookout.leave();
		pilot.surroundings(0, lookout.room(), Double.NEGATIVE_INFINITY, 0);
		double[] leap = lookout.room() < Lookout.LEDGE ? FROM_GROUND
				: pilot.drops() || to.y < mob.getY() - 1 ? TO_DROP : FROM_PERCH;
		double share = Math.min(1, flyer.frame().stall() / FULL_LEAP);
		pilot.leap(mob.getYRot() * Mth.DEG_TO_RAD, leap[0] * share, leap[1] * share, to.y - mob.getY(),
				Math.hypot(to.x - mob.getX(), to.z - mob.getZ()), lookout.edge());
	}

	/**
	 * The nearest heading to this one with air for its leap and its first beats, up to what a near goal stands on;
	 * without one, that with the most.
	 */
	private double free(double heading, Vec3 to) {
		AABB body = mob.getBoundingBox();
		double needed = Math.min(CLIMB_OUT, Math.hypot(to.x - mob.getX(), to.z - mob.getZ()) - AirSpace.NEAR);
		double best = heading;
		int most = 0;
		for (int i = 0; i < 8; i++) {
			double turned = heading + AirSpace.turn(i);
			int way = 0;
			while (way < needed && mob.level().noCollision(mob, body.move(-Math.sin(turned) * (way + 1),
					Math.min(0.6 + 0.2 * way, 3), Math.cos(turned) * (way + 1)))) {
				way++;
			}
			if (way > most) {
				most = way;
				best = turned;
			}
		}
		return best;
	}
}
