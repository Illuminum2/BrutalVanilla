package brutalvanilla.kit;

import brutalvanilla.flight.Envelope;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Outlook;
import brutalvanilla.flight.Pilot;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How a flying animal comes in to the spot it lands on: at what height, and from which side. */
final class Approach {
	/** Where it comes in to a spot from if something stands in the direct way: so far off, at one of these slopes. */
	private static final double COMES_FROM = 6;
	private static final double[] SLOPES = {0.5, 0.15, 1.2};
	/** Between things that stand round its landing place it comes in from so many turning circles off, at this slope. */
	private static final double COMES_ROUND = 2, GLIDES_IN = 0.3;
	/** Blocks from the place it comes round by at which it is there. */
	private static final double THERE = 3;

	/** Ways shorter than this it flies straight; on longer ones it travels so high for their length, within bounds. */
	private static final double HOP = 12, HEIGHT_FOR_WAY = 0.12, TRAVELS_LEAST = 3, TRAVELS_MOST = 15;
	/** Up to so far a small bird flies through a wood rather than over it. */
	private static final double THROUGH = 32;
	/** Blocks between two looks at the ground along its way, and how many at most. */
	private static final double APART = 4;
	private static final int STEPS = 20;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Envelope envelope;
	private final AirSpace space;

	/** The place it first flies to, to come in to its landing from a free side. */
	private @Nullable Vec3 gate;
	/** The place it comes round by to its landing, from the side that is open. */
	private @Nullable Vec3 again;
	private double travels = Double.NEGATIVE_INFINITY;

	Approach(AnimatedMob mob, Flyer flyer, Pilot pilot, AirSpace space) {
		this.mob = mob;
		this.flyer = flyer;
		envelope = pilot.envelope();
		this.space = space;
	}

	/** For a new flight. */
	void anew() {
		gate = null;
	}

	/** For a new goal in the same flight. */
	void newGoal() {
		again = null;
	}

	/**
	 * Finds its way in to a spot.
	 *
	 * @param looks whether it looks round the spot in this step
	 * @return false where nothing leads there
	 */
	boolean findsWay(Vec3 spot, boolean looks) {
		if (again != null && across(again) >= THERE) {
			return true;
		}
		again = null;
		if (looks) {
			if (across(spot) > 2 * COMES_FROM || space.seen(mob.position(), spot)) {
				gate = null;
			} else if (gate == null) {
				gate = gate(spot);
				return gate != null;
			}
		}
		return true;
	}

	/** The place it flies to before the spot; null when it is on its way in. */
	@Nullable Vec3 by() {
		return again != null ? again : gate;
	}

	boolean comesRound() {
		return again != null;
	}

	/** The height it travels at on its way to the spot; negative infinity straight to it. */
	double travels() {
		return travels;
	}

	/** Whether it is too near a spot to win height on its way in. */
	boolean isNear(Vec3 spot) {
		return across(spot) < COMES_ROUND * envelope.turningCircle(0);
	}

	/** From here on it may run into what stands round the spot: it comes round to it from the side that is open. */
	void comeRound(Vec3 spot) {
		again = openSide(spot);
	}

	private double across(Vec3 place) {
		return Math.hypot(place.x - mob.getX(), place.z - mob.getZ());
	}

	/**
	 * Looks along its way for the height to travel at: the farther, the higher over the highest thing there.
	 *
	 * @param way blocks to the spot when it set out for it
	 */
	void survey(Vec3 to, double way) {
		double dx = to.x - mob.getX(), dz = to.z - mob.getZ();
		double left = Math.hypot(dx, dz);
		if (left < HOP || space.roofed(to) || space.covered()) {
			travels = Double.NEGATIVE_INFINITY;
			return;
		}
		double top = to.y;
		boolean crowns = false;
		int steps = Math.min(STEPS, (int) (left / APART));
		for (int i = 0; i < steps; i++) {
			double x = mob.getX() + dx * i * APART / left, z = mob.getZ() + dz * i * APART / left;
			int height = space.height(x, z);
			top = Math.max(top, height);
			crowns |= height > space.ground(x, z);
		}
		if (crowns && left < THROUGH && Outlook.threads(flyer.frame().span())) {
			travels = Double.NEGATIVE_INFINITY;
			return;
		}
		travels = top + Math.clamp(HEIGHT_FOR_WAY * way, TRAVELS_LEAST, TRAVELS_MOST);
	}

	/** A place with a free way down to a spot, the one nearest to the side it is on; null with none. */
	private @Nullable Vec3 gate(Vec3 spot) {
		double from = space.headingTo(spot) + Math.PI;
		for (double slope : SLOPES) {
			for (int i = 0; i < 8; i++) {
				double side = from + AirSpace.turn(i);
				Vec3 place = spot.add(-Math.sin(side) * COMES_FROM, slope * COMES_FROM, Math.cos(side) * COMES_FROM);
				if (space.seen(place, spot)) {
					return place;
				}
			}
		}
		return null;
	}

	/**
	 * A place to glide in to a spot from with nothing under the way, of several the one most nearly ahead; null with
	 * none, and where every side is open.
	 */
	private @Nullable Vec3 openSide(Vec3 spot) {
		double far = COMES_ROUND * envelope.turningCircle(0);
		double high = Math.max(1, Math.min(mob.getY() - spot.y, GLIDES_IN * far));
		Vec3 best = null;
		int open = 0;
		for (int i = 0; i < 8; i++) {
			double side = i * Math.PI / 4;
			if (opens(spot, side, far)) {
				open++;
				Vec3 place = spot.add(-Math.sin(side) * far, high, Math.cos(side) * far);
				best = best == null || turnTo(place) < turnTo(best) ? place : best;
			}
		}
		return open < 8 ? best : null;
	}

	/** Whether it can glide in to a spot from every side. */
	boolean isOpen(Vec3 spot) {
		for (int i = 0; i < 8; i++) {
			if (!opens(spot, i * Math.PI / 4, COMES_ROUND * envelope.turningCircle(0))) {
				return false;
			}
		}
		return true;
	}

	/** How far it has to turn to face a place, radians. */
	private double turnTo(Vec3 place) {
		return Math.abs(space.off(place, flyer.heading()));
	}

	private boolean opens(Vec3 spot, double side, double far) {
		for (double way = 2; way <= far; way++) {
			double x = spot.x - Math.sin(side) * way, z = spot.z + Math.cos(side) * way;
			if (!space.ticks(x, z) || space.height(x, z) >= spot.y + GLIDES_IN * way) {
				return false;
			}
		}
		return true;
	}
}
