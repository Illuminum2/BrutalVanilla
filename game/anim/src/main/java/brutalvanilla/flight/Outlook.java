package brutalvanilla.flight;

import brutalvanilla.terrain.Terrain;
import org.jspecify.annotations.Nullable;

/**
 * How a flying animal finds its way past ground, trees and rock: a look every few ticks tells its {@link Pilot} how
 * steeply to climb over what stands there, and which way to fly where it has to go round.
 *
 * <p>A wide bird goes over a wood, by the heights of the columns before it; a small one goes through it, and so does a
 * wide one that is under the crowns already or whose goal is. Between the trees {@link Weave} finds the way.
 *
 * <p>A look reads about 40 heights in the open and up to about 3000 blocks in a dense wood.
 */
public final class Outlook {
	/** Where it wants to go. */
	public record Goal(double x, double y, double z) {}

	/** Seconds it looks ahead for what it has to climb over. */
	private static final double AHEAD = 2.5;
	/** It reads the ground at every block of the way, and at so many places at most. */
	private static final int STEPS = 20;
	/** Blocks it keeps over what it flies over. */
	private static final double CLEARANCE = 1.5;
	/** Seconds from seeing something in its way to being in the turn away from it. */
	private static final double REACTS = 0.9;
	/** Blocks round a goal that may be its own: the crown or the rock it lies on. */
	private static final double NEAR = 3;
	/** The span from which on a bird goes over a wood rather than through it (estimate). */
	private static final double WIDE = 1.3;
	/** How far to the side its goal may lie for it to get there on this pass, radians. */
	private static final double PASSES = 0.6;
	/** Looks without coming a block nearer to its goal after which it climbs over what stands there, a small bird too. */
	private static final int TRIES = 16;
	/** Blocks its goal jumps for it to be another one. */
	private static final double ANOTHER = 8;

	private final Flyer flyer;
	private final Pilot pilot;
	private final Weave weave;
	private final double tall;

	private Terrain terrain;
	private Envelope.Open open;
	private double x, y, z;
	/** Up to where what stands in its way is something to fly over. */
	private double highest;
	/** The nearest it came to its goal, as the crow flies, the looks since then, and whether it goes over now. */
	private double nearest = Double.POSITIVE_INFINITY;
	private int looks;
	private boolean overall;
	private @Nullable Goal last;

	/**
	 * @param width  how broad its body is without the wings, in blocks
	 * @param height how high it is
	 */
	public Outlook(Flyer flyer, Pilot pilot, double width, double height) {
		this.flyer = flyer;
		this.pilot = pilot;
		weave = new Weave(flyer, pilot, width, height);
		tall = height;
	}

	/** For a new flight. */
	public void anew() {
		weave.anew();
		pilot.weave(null, Double.POSITIVE_INFINITY);
	}

	/** Whether a bird of that span flies through a wood rather than over it. */
	public static boolean threads(double span) {
		return span < WIDE;
	}

	/** Whether it found no way and stands in the air on hard beats, turning to one that leads out. */
	public boolean flutters() {
		return weave.flutters();
	}

	/** Seconds until it would run into something on the way it is on, as far as it looks. */
	public double free() {
		return weave.free();
	}

	/**
	 * Looks ahead and tells its pilot which way to weave.
	 *
	 * @param x    the middle of its body, {@code y} its feet
	 * @param to   its goal, null while it circles
	 * @param room blocks of free air below it
	 * @param open the places it may fly over, as offsets from it
	 * @return the climb angle that clears what stands before it; negative infinity with nothing there
	 */
	public double look(Terrain terrain, Envelope.Open open, double x, double y, double z, @Nullable Goal to,
			double room) {
		this.terrain = terrain;
		this.open = open;
		this.x = x;
		this.y = y;
		this.z = z;
		if (pilot.settling()) {
			anew();
			return Double.NEGATIVE_INFINITY;
		}
		int footX = (int) Math.floor(x), footZ = (int) Math.floor(z);
		Terrain.Stuff at = terrain.at(footX, (int) Math.floor(y + 0.01), footZ);
		boolean covered = top(x, z) > y + tall;
		if (at == Terrain.Stuff.WATER) {
			// It comes up out of it first.
			anew();
			highest = Double.POSITIVE_INFINITY;
			if (covered) {
				return terrain.at(footX, (int) Math.floor(y + tall), footZ) == Terrain.Stuff.WATER ? Math.PI / 2
						: Double.NEGATIVE_INFINITY;
			}
			return climbOver(to);
		}
		if (at != Terrain.Stuff.OPEN) {
			// Off snow, a slab or a carpet: over the block that holds it.
			y = this.y = Math.floor(y + 0.01) + 1;
		}
		boolean nowhere = getsNowhere(to);
		boolean over = (!threads(flyer.frame().span()) || nowhere) && !covered && (to == null || !roofed(to));
		// Through a wood it goes only over what is no higher than itself: the ground, water, a step.
		highest = over ? Double.POSITIVE_INFINITY : y + tall;
		double climb = climbOver(to);
		if (pilot.descending() && climb > 0) {
			// On its way down it goes over nothing: it goes round in the free air it circles in.
			over = false;
			climb = Double.NEGATIVE_INFINITY;
		}
		if (over && !weave.stands() && climb < Math.min(flyer.climb(), pilot.ownClimb()) - 0.02) {
			// All that stands there lies below its way.
			anew();
			overall = false;
			return climb;
		}
		weave.look(terrain, open, x, y, z, to, room, climb, covered, over, nowhere);
		pilot.weave(weave.weaves() ? weave : null, weave.speed());
		return weave.weaves() ? Double.NEGATIVE_INFINITY : climb;
	}

	/** Whether it has come no nearer to its goal for a while, as in a yard, and has to go over what stands there. */
	private boolean getsNowhere(@Nullable Goal to) {
		boolean another = to == null || last == null || Math.hypot(to.x - last.x, to.z - last.z) > ANOTHER;
		last = to;
		double far = to == null ? Double.POSITIVE_INFINITY : Math.hypot(to.x - x, to.z - z);
		if (another || far < nearest - 1) {
			nearest = far;
			looks = 0;
			overall &= !another;
		} else if (++looks > TRIES) {
			overall = true;
			nearest = far;
			looks = 0;
		}
		return overall;
	}

	/** Whether something over a goal keeps it from being reached from above. */
	private boolean roofed(Goal to) {
		int roof = top(to.x, to.z);
		return roof > to.y + 1 && roof > y;
	}

	private int top(double x, double z) {
		return terrain.top((int) Math.floor(x), (int) Math.floor(z));
	}

	/** The climb angle that clears what stands on the curve it flies now and on the straight way to its goal. */
	private double climbOver(@Nullable Goal to) {
		double speed = Math.max(flyer.forward(), flyer.frame().stall());
		double turns = 1.5 * pilot.envelope().turningCircle(1) + REACTS * speed;
		if (to == null) {
			return climbOver(null, flyer.heading(), flyer.bend(), turns);
		}
		double far = Math.hypot(to.x - x, to.z - z);
		double course = far < 1 ? flyer.heading() : Math.atan2(x - to.x, to.z - z);
		// Its way ends at the goal only if it gets there on this pass: too high, it flies on over it.
		boolean arrives = Math.abs(Math.IEEEremainder(course - flyer.heading(), 2 * Math.PI)) < PASSES
				&& y - to.y < 0.5 * far + 0.5;
		double way = arrives ? Math.min(turns, far) : turns;
		return Math.max(climbOver(to, course, 0, Math.min(AHEAD * speed, far)),
				way < 1 ? Double.NEGATIVE_INFINITY : climbOver(to, flyer.heading(), flyer.bend(), way));
	}

	/** The climb angle that clears the ground, trees and roofs on a way that bends by so many radians a block. */
	private double climbOver(@Nullable Goal to, double heading, double bends, double far) {
		double most = Double.NEGATIVE_INFINITY;
		double course = heading;
		double atX = x, atZ = z;
		int steps = Math.clamp((int) Math.ceil(far), 1, STEPS);
		double step = far / steps;
		for (int i = 1; i <= steps && far > 0; i++) {
			double way = step * i;
			double bend = bends * step;
			atX -= Math.sin(course + bend / 2) * step;
			atZ += Math.cos(course + bend / 2) * step;
			course += bend;
			// What it may not fly over it goes round.
			if (!open.at(atX - x, atZ - z)) {
				break;
			}
			double top = top(atX, atZ);
			if (top > highest) {
				continue;
			}
			boolean at = to != null && Math.hypot(to.x - atX, to.z - atZ) < NEAR;
			if (!at || top > to.y + 0.2) {
				double over = at ? 0.3 : Math.min(CLEARANCE, 0.15 * way);
				most = Math.max(most, Math.atan2(top + over - y, way));
			}
		}
		return most;
	}
}
