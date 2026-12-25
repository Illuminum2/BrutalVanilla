package brutalvanilla.kit;

import brutalvanilla.flight.Envelope;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Pilot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Looks out for a flying animal: how much air is below it, how steeply it must climb over what stands in its way, and
 * when it must turn away, from something it cannot get over or from the edge of the ticking chunks.
 */
final class Lookout {
	/** Blocks of free air ahead from which on it leaves a perch rather than the ground. */
	static final double LEDGE = 3;

	/** Ticks between two looks at what lies ahead. */
	private static final int LOOK = 5;
	/** Seconds it looks ahead. */
	private static final double AHEAD = 2.5;
	/** A look reads the ground at every block of the way, and at so many places at most. */
	private static final int STEPS = 20;
	/** Blocks it keeps over what it flies over. */
	private static final double CLEARANCE = 1.5;
	/** Seconds from seeing something in its way to being in the turn away from it. */
	private static final double REACTS = 0.9;
	/** The share of its steepest bank it turns away with where that is enough. */
	private static final double GENTLE = 0.65;
	/** Ticks it keeps turning to the side it once chose to get out of the way of something. */
	private static final int KEEPS_SIDE = 3 * Wings.SECOND;
	/** Ticks it must be able to fly straight on before it ends a turn away from the ticking edge. */
	private static final int OFF_EDGE = 15;
	/** Blocks ahead at which it looks for an edge to drop from, and past it over which it falls for its first speed. */
	private static final double EDGE = 2.5, DROPS_OVER = 8;
	/** Blocks past an edge at which it no longer stands on it. */
	private static final double FOOT = 0.4;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;
	private final Envelope envelope;
	private final AirSpace space;

	/** Where it last leapt off, and the blocks from there to the edge it dropped from. */
	private Vec3 perch = Vec3.ZERO;
	private double edge;

	private double room;
	private double leastClimb = Double.NEGATIVE_INFINITY;
	private double aside;
	private int asideLeft;
	private int side = 1;
	/** Whether it turns away from the ticking edge, see {@link #turnFromEdge}. */
	private boolean edging;
	/** The side it turns away from the edge to: right 1, left -1. */
	private int edgeSide;

	Lookout(AnimatedMob mob, Flyer flyer, Pilot pilot, AirSpace space) {
		this.mob = mob;
		this.flyer = flyer;
		this.pilot = pilot;
		envelope = pilot.envelope();
		this.space = space;
	}

	/** For a new flight from here: finds the edge ahead of what it stands on, and how far down it goes from there on. */
	void leave() {
		anew();
		perch = mob.position();
		double heading = mob.getYRot() * Mth.DEG_TO_RAD;
		edge = 0;
		while (edge < EDGE && depth(heading, edge + FOOT) < 1) {
			edge += 0.5;
		}
		room = Double.POSITIVE_INFINITY;
		for (double far = edge + FOOT; far <= edge + DROPS_OVER; far += 1.5) {
			room = Math.min(room, depth(heading, far));
		}
	}

	private double depth(double heading, double far) {
		return mob.getY() - space.height(mob.getX() - Math.sin(heading) * far, mob.getZ() + Math.cos(heading) * far);
	}

	/** For one that is in the air already. */
	void join() {
		anew();
		perch = Vec3.ZERO;
	}

	private void anew() {
		leastClimb = Double.NEGATIVE_INFINITY;
		aside = 0;
		asideLeft = 0;
		edging = false;
	}

	/** Blocks of free air below it, when it last looked. */
	double room() {
		return room;
	}

	/** The climb angle that clears what stands before it on its way; negative infinity with nothing there. */
	double leastClimb() {
		return leastClimb;
	}

	/** Blocks from where it leapt off to the edge there. */
	double edge() {
		return edge;
	}

	/** The side it circles on, and turns to out of the way: 1 right, -1 left, 0 not chosen. */
	int side() {
		return side;
	}

	void side(int side) {
		this.side = side;
	}

	/** Whether it looks ahead at that tick of its flight. */
	boolean looks(int age) {
		return (age + mob.getId()) % LOOK == 0;
	}

	/** Looks only at the air below, for one that dives. */
	void lookDown() {
		room = space.below();
		aside = 0;
	}

	/**
	 * Looks round itself, anew every few ticks.
	 *
	 * @param to its goal, null while it circles
	 * @param age ticks it has flown for
	 * @return how hard it must turn out of the way now, as a share of its steepest bank: to the right positive, else 0
	 */
	double look(@Nullable Vec3 to, int age) {
		boolean gone = goneFrom();
		if (looks(age) || age <= 1) {
			if (gone) {
				room = space.below();
			}
			if (gone || room < LEDGE) {
				lookAhead(to);
			}
		}
		boolean turnsBack = (gone || room < LEDGE) && turnFromEdge();
		if (asideLeft > 0) {
			asideLeft--;
		}
		return turnsBack ? side : aside;
	}

	/** Whether it is off the place it stood on. */
	private boolean goneFrom() {
		return mob.position().subtract(perch).horizontalDistance() > edge + FOOT;
	}

	private void lookAhead(@Nullable Vec3 to) {
		double far = to == null ? Double.POSITIVE_INFINITY : Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
		double heading = flyer.heading();
		double speed = Math.max(flyer.forward(), flyer.frame().stall());
		boolean covered = space.covered() || to != null && space.roofed(to);
		leastClimb = covered || to == null ? Double.NEGATIVE_INFINITY
				: climbOver(to, space.headingTo(to), 0, 0, Math.min(AHEAD * speed, far));

		// What it would run into on the curve it flies while it can still turn away.
		aside = 0;
		double turns = 1.5 * envelope.turningCircle(Wings.HARD) + REACTS * speed;
		// Its way ends at the goal only if it gets there on this pass: too high, it flies on over it.
		boolean arrives = to != null && Math.abs(off(to)) < 0.6 && mob.getY() - to.y < 0.5 * far + 0.5;
		double way = arrives ? Math.min(turns, far) : turns;
		double bent = flyer.bend();
		if (pilot.settling() || way < 1) {
			return;
		}
		double ahead = covered ? inside(heading, bent, way) : climbOver(to, heading, bent, bent, way);
		// On its way down it goes over nothing: it stays in the free air it circles in.
		double most = pilot.descending() ? 0 : envelope.steepestClimb(Wings.HARD);
		if (ahead <= most) {
			leastClimb = Math.max(leastClimb, ahead);
			return;
		}
		if (asideLeft == 0) {
			double right = around(to, 1, covered, turns), left = around(to, -1, covered, turns);
			// Where neither side is better, the goal's.
			side = Math.abs(right - left) > 0.05 ? right < left ? 1 : -1 : to != null && off(to) < 0 ? -1 : 1;
		} else if (around(to, side, covered, turns) > most && around(to, -side, covered, turns) <= most) {
			side = -side;
		}
		asideLeft = KEEPS_SIDE;
		// No harder than it must: a steep bank costs it the height it could win meanwhile.
		aside = around(to, side * GENTLE, covered, turns) <= most ? side * GENTLE : side;
	}

	/**
	 * At the last moment at which it still gets round short of the ticking edge it turns away, at its steepest: to the
	 * side on which it does, and from two of them to the one it leans to.
	 */
	private boolean turnFromEdge() {
		double reach = 2 * envelope.turningCircle(Wings.HARD) + 2 * REACTS * flyer.forward() + AirSpace.SHORT_OF;
		if (space.ticks(mob.getX() + reach, mob.getZ() + reach) && space.ticks(mob.getX() + reach, mob.getZ() - reach)
				&& space.ticks(mob.getX() - reach, mob.getZ() + reach) && space.ticks(mob.getX() - reach, mob.getZ() - reach)) {
			return edging = false;
		}
		// Once it turns away it goes on until it could fly straight on for a while.
		int later = edging ? OFF_EDGE : LOOK;
		double meanwhile = edging ? 0 : flyer.bank();
		int right = envelope.turnsAway(1, later, meanwhile, this::lives);
		int left = envelope.turnsAway(-1, later, meanwhile, this::lives);
		int turning = (int) Math.signum(aside);
		boolean began = !edging;
		edging = !(turning == 0 ? Math.max(right, left) == Integer.MAX_VALUE
				: (turning > 0 ? right : left) == Integer.MAX_VALUE);
		if (!edging) {
			return false;
		}
		right = envelope.turnsAway(1, 0, 0, this::lives);
		left = envelope.turnsAway(-1, 0, 0, this::lives);
		// Into a corner neither side may get round: were it to choose anew at every tick, it would lean to none.
		if (began || Math.max(right, left) == Integer.MAX_VALUE && (edgeSide > 0 ? right : left) < Integer.MAX_VALUE) {
			edgeSide = right != left ? right > left ? 1 : -1 : flyer.bank() < 0 ? -1 : 1;
		}
		side = edgeSide;
		asideLeft = KEEPS_SIDE;
		pilot.comeRound(side);
		return true;
	}

	private double off(Vec3 to) {
		return space.off(to, flyer.heading());
	}

	private boolean lives(double x, double z) {
		return space.ticks(mob.getX() + x, mob.getZ() + z);
	}

	/** The climb angle that clears a turn at a share of its steepest bank, right positive. */
	private double around(@Nullable Vec3 to, double share, boolean covered, double far) {
		double bent = 0.85 * Math.signum(share) / envelope.turningCircle(Wings.HARD, Math.abs(share));
		return covered ? inside(flyer.heading(), bent, far) : climbOver(to, flyer.heading(), flyer.bend(), bent, far);
	}

	/**
	 * The climb angle that clears the ground, trees and roofs on a way that bends by so many radians a block: by
	 * {@code now} at first and, once it has rolled into the turn, by {@code then}.
	 */
	private double climbOver(@Nullable Vec3 to, double heading, double now, double then, double far) {
		double most = Double.NEGATIVE_INFINITY;
		double rolling = REACTS * Math.max(flyer.forward(), 1);
		double course = heading;
		double x = mob.getX(), z = mob.getZ();
		int steps = Math.clamp((int) Math.ceil(far), 1, STEPS);
		double step = far / steps;
		for (int i = 1; i <= steps && far > 0; i++) {
			double way = step * i;
			double rolled = Math.min(1, way / rolling);
			double bend = (now + (then - now) * rolled) * step;
			x -= Math.sin(course + bend / 2) * step;
			z += Math.cos(course + bend / 2) * step;
			course += bend;
			boolean lives = space.ticks(x - Math.sin(course) * AirSpace.SHORT_OF, z + Math.cos(course) * AirSpace.SHORT_OF);
			double top = lives ? space.height(x, z) : Double.POSITIVE_INFINITY;
			boolean at = to != null && Math.hypot(to.x - x, to.z - z) < AirSpace.NEAR;
			if (!at || top > to.y + 0.2) {
				double over = at ? 0.3 : Math.min(CLEARANCE, 0.15 * way);
				most = Math.max(most, Math.atan2(top + over - mob.getY(), way));
			}
		}
		return most;
	}

	/** The same under a roof or a crown: straight up with something ahead, else none. */
	private double inside(double heading, double bent, double far) {
		Vec3 from = mob.getBoundingBox().getCenter();
		double climb = Math.clamp(flyer.climb(), -0.5, 0.5);
		double course = heading + Math.clamp(bent * far / 2, -1.2, 1.2);
		Vec3 on = from.add(-Math.sin(course) * far, Math.tan(climb) * far, Math.cos(course) * far);
		return space.clear(from, on) ? Double.NEGATIVE_INFINITY : Math.PI / 2;
	}
}
