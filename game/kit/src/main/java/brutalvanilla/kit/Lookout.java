package brutalvanilla.kit;

import brutalvanilla.flight.Envelope;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Outlook;
import brutalvanilla.flight.Pilot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Looks out for a flying animal: how much air is below it, its way over and between what stands before it
 * ({@link Outlook}), and when it must turn away from the edge of the ticking chunks.
 */
final class Lookout {
	/** Blocks of free air ahead from which on it leaves a perch rather than the ground. */
	static final double LEDGE = 3;

	/** Ticks between two looks at what lies ahead. */
	private static final int LOOK = 5;
	/** Seconds from seeing the edge to being in the turn away from it. */
	private static final double REACTS = 0.9;
	/** Blocks its goal moves for it to look at once. */
	private static final double ANOTHER = 3;
	/** Ticks it must be able to fly straight on before it ends a turn away from the ticking edge. */
	private static final int OFF_EDGE = 15;
	/** Blocks ahead at which it looks for an edge to drop from, and past it over which it falls for its first speed. */
	private static final double EDGE = 2.5, DROPS_OVER = 8;
	/** Blocks past an edge at which it no longer stands on it. */
	private static final double FOOT = 0.4;
	/** Blocks over it from which on the ground below counts, also where it still is above it. */
	private static final double UP = 1;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;
	private final Envelope envelope;
	private final AirSpace space;
	private Outlook outlook;

	/** Where it last leapt off, and the blocks from there to the edge it dropped from. */
	private Vec3 perch = Vec3.ZERO;
	private double edge;

	private double room;
	private double leastClimb = Double.NEGATIVE_INFINITY;
	/** Where it flew to when it last looked, null for a circle. */
	private @Nullable Vec3 seen;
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
		outlook = outlook();
	}

	/** For its body as it is now: it may have grown. */
	private Outlook outlook() {
		return new Outlook(flyer, pilot, mob.getBbWidth(), mob.getBbHeight());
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
		edging = false;
		seen = null;
		outlook = outlook();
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

	/** Whether it stands in the air on hard beats, with no free way before it. */
	boolean flutters() {
		return outlook.flutters();
	}

	/** Whether it looks ahead at that tick of its flight. */
	boolean looks(int age) {
		return (age + mob.getId()) % LOOK == 0;
	}

	/** Looks only at the air below, for one that dives. */
	void lookDown() {
		room = space.below();
		seen = null;
		outlook.anew();
	}

	/**
	 * Looks round itself, anew every few ticks.
	 *
	 * @param to its goal, null while it circles
	 * @param age ticks it has flown for
	 * @return how hard it must turn away from the edge now, as a share of its steepest bank: to the right positive, else 0
	 */
	double look(@Nullable Vec3 to, int age) {
		boolean gone = goneFrom();
		boolean another = to != null && (seen == null || seen.distanceToSqr(to) > ANOTHER * ANOTHER);
		if (looks(age) || age <= 1 || another) {
			if (gone) {
				room = space.below();
			}
			if (gone || room < LEDGE) {
				seen = to;
				leastClimb = outlook.look(WorldTerrain.of((ServerLevel) mob.level()), this::lives, mob.getX(), mob.getY(),
						mob.getZ(), to == null ? null : new Outlook.Goal(to.x, to.y, to.z), room);
			}
		}
		return (gone || room < LEDGE) && turnFromEdge() ? side : 0;
	}

	/** Whether it is off the place it stood on, or up from it. */
	private boolean goneFrom() {
		Vec3 way = mob.position().subtract(perch);
		return way.horizontalDistance() > edge + FOOT || way.y > UP;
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
		boolean began = !edging;
		edging = Math.max(right, left) < Integer.MAX_VALUE;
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
		pilot.comeRound(side);
		return true;
	}

	private boolean lives(double x, double z) {
		return space.ticks(mob.getX() + x, mob.getZ() + z);
	}
}
