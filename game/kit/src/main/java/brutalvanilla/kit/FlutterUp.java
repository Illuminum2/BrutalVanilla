package brutalvanilla.kit;

import brutalvanilla.flight.Airframe;
import brutalvanilla.flight.FlightSignal;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A few hard beats up onto a perch close by, along one smooth arc: too steep for a flight, which would circle up round
 * it and miss it. Not for a soarer, whose wings are too long for that.
 */
final class FlutterUp {
	/** Blocks up and across to the perch (estimate: what one burst of beats takes it to). */
	private static final double LEAST_UP = 1, MOST_UP = 5.5, ACROSS = 8;
	/** Blocks its arc bulges over a straight rise, so that it comes down onto the perch. */
	private static final double OVER = 0.6;
	/** How late it goes across, tried one after another: the later, the nearer it stands under the perch's edge. */
	private static final double[] LATE = {1, 2, 4};
	/** The share of its muscles' climb and of its cruise that it makes on the way. */
	private static final double LIFTS = 0.7, GOES = 0.6;
	/** Places on the arc at which its body must be free. */
	private static final int LOOKS = 10;
	/** Blocks off its arc from which something is in its way. */
	private static final double PUSHED = 0.3;
	/** Blocks from the perch it set out for to one it still turns to. */
	private static final double ASIDE = 5;
	private static final float TURN = 20;

	private final AnimatedMob mob;
	private final Airframe frame;

	private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
	private double late;
	private int ticks, tick;
	private boolean goes;

	FlutterUp(AnimatedMob mob, Airframe frame) {
		this.mob = mob;
		this.frame = frame;
	}

	/** Whether a perch is so close above it that it flutters up to it or not at all. */
	boolean isNear(Vec3 perch) {
		double up = perch.y - mob.getY();
		return frame.style() != Airframe.Style.SOARER && up >= LEAST_UP && up <= MOST_UP
				&& Math.hypot(perch.x - mob.getX(), perch.z - mob.getZ()) <= ACROSS;
	}

	/** Whether an arc from where it stands to a near perch is free; it takes that one if it {@link #begin}s now. */
	boolean finds(Vec3 perch) {
		from = mob.position();
		to = perch;
		for (double tried : LATE) {
			late = tried;
			if (free()) {
				return true;
			}
		}
		return false;
	}

	private boolean free() {
		AABB body = mob.getBoundingBox().move(from.scale(-1));
		for (int i = 1; i <= LOOKS; i++) {
			// Its feet may touch the perch.
			if (!mob.level().noCollision(mob, body.move(at((double) i / LOOKS)).move(0, 0.05, 0))) {
				return false;
			}
		}
		return true;
	}

	void begin() {
		double up = to.y - from.y, across = Math.hypot(to.x - from.x, to.z - from.z);
		double seconds = Math.max(up / (LIFTS * frame.climbPower()), across / (GOES * frame.cruise()));
		ticks = Math.max(1, Mth.ceil(seconds * Wings.SECOND));
		tick = 0;
		goes = true;
	}

	boolean goes() {
		return goes;
	}

	void end() {
		goes = false;
	}

	/** Whether it still is on its arc to that perch. */
	boolean leadsTo(Vec3 perch) {
		return to.distanceToSqr(perch) < 0.01 && mob.position().distanceTo(at((double) tick / ticks)) < PUSHED;
	}

	/** Goes on to another perch from its arc, such as one beside a taken one. False if it was pushed or cannot. */
	boolean turnsTo(Vec3 perch) {
		if (mob.position().distanceTo(at((double) tick / ticks)) >= PUSHED || to.distanceToSqr(perch) > ASIDE * ASIDE
				|| !finds(perch)) {
			return false;
		}
		begin();
		return true;
	}

	boolean arrived() {
		return tick >= ticks;
	}

	void step() {
		tick++;
		mob.setDeltaMovement(at((double) tick / ticks).subtract(mob.position()));
		double x = to.x - mob.getX(), z = to.z - mob.getZ();
		if (x * x + z * z > 0.1) {
			Wings.face(mob, Mth.approachDegrees(mob.getYRot(), (float) Math.toDegrees(Math.atan2(-x, z)), TURN));
		}
		mob.flightSignal(FlightSignal.fluttering(mob.getYRot() * Mth.DEG_TO_RAD));
	}

	/** Where it is after a share of its way: it rises first, goes across later, and does both to a gentle stop. */
	private Vec3 at(double share) {
		double across = Math.pow(share * share * (3 - 2 * share), late);
		double up = (to.y - from.y) * Math.sin(share * Math.PI / 2) + OVER * 4 * share * (1 - share);
		return new Vec3(Mth.lerp(across, from.x, to.x), from.y + up, Mth.lerp(across, from.z, to.z));
	}
}
