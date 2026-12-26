package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.GRAVITY;
import static brutalvanilla.flight.Airframe.square;

import java.util.ArrayList;
import java.util.List;

/**
 * Steeply down on hard beats to a place that a glide does not get to, between crowns or into a yard: straight there, or by
 * a place in the gap beside it and from there in under what is over it. It flies the whole way ahead in its head before
 * it sets out, and then the very same way.
 *
 * <p>Places are offsets from the one it comes down to.
 */
public final class DropIn {
	/** Blocks across and up from which it may drop in (estimate). */
	private static final double ACROSS = 9, LEAST_UP = -1, MOST_UP = 14;
	/** Blocks it climbs at most to a place beside its goal (estimate). */
	private static final double CLIMBS = 2;
	/** Its speed on the way, blocks per second, and how hard it brakes for it and then for its place (estimates). */
	private static final double GOES = 3.5, BRAKES = 1.2 * GRAVITY, SETTLES = 4;
	/** Its speed at the very end. */
	private static final double TOUCHES = 0.4;
	/** The places beside its goal it may go by too: so far off and so high, on 8 sides, and how near it comes to them. */
	private static final double[] BESIDE = {3, 6}, HIGH = {1.5, 3.5};
	private static final double BY = 0.6;
	/** Blocks right above its goal from which it drops straight down into a narrow yard (estimate). */
	private static final double OVER = 5;
	/** Seconds it takes at most, steps between two looks at whether its body has room, and blocks between them on a line. */
	private static final double LONGEST = 8, APART = 0.4;
	private static final int LOOKS = 2;

	private final double dt;
	/** Where it is, and its speed. */
	private double x, y, z, east, up, south;
	/** The place it goes by, null once it is past it. */
	private double[] by;
	/** Those from which its goal has a free way in; null until it has looked. */
	private List<double[]> gaps;
	private boolean goes;

	public DropIn(double dt) {
		this.dt = dt;
	}

	/** For another goal. */
	public void anew() {
		gaps = null;
		goes = false;
	}

	/** Whether it is near enough to its goal, beside or above it. */
	public static boolean isNear(double x, double y, double z) {
		return y >= LEAST_UP && y <= MOST_UP && square(x) + square(z) <= square(ACROSS);
	}

	/**
	 * Sets out from a place at a speed if there is a way.
	 *
	 * @param room where its body has room
	 */
	public boolean begin(double x, double y, double z, double east, double up, double south, Pilot.Room room) {
		if (gaps == null) {
			gaps = gaps(room);
		}
		goes = flies(null, x, y, z, east, up, south, room);
		for (int i = 0; i < gaps.size() && !goes; i++) {
			goes = gaps.get(i)[1] < y + CLIMBS && flies(gaps.get(i), x, y, z, east, up, south, room);
		}
		return goes;
	}

	private boolean flies(double[] gap, double x, double y, double z, double east, double up, double south, Pilot.Room room) {
		start(gap, x, y, z, east, up, south);
		int most = (int) (LONGEST / dt);
		for (int i = 1; i <= most; i++) {
			step();
			if (i % LOOKS == 0 && !room.at(this.x, this.y, this.z)) {
				return false;
			}
			if (arrived()) {
				start(gap, x, y, z, east, up, south);
				return true;
			}
		}
		return false;
	}

	private void start(double[] gap, double x, double y, double z, double east, double up, double south) {
		by = gap;
		this.x = x;
		this.y = y;
		this.z = z;
		this.east = east;
		this.up = up;
		this.south = south;
	}

	private static List<double[]> gaps(Pilot.Room room) {
		List<double[]> gaps = new ArrayList<>();
		double[] above = {0, OVER, 0};
		if (isFree(above, room)) {
			gaps.add(above);
		}
		for (double far : BESIDE) {
			for (double high : HIGH) {
				for (int side = 0; side < 8; side++) {
					double[] gap = {far * Math.cos(side * Math.PI / 4), high, far * Math.sin(side * Math.PI / 4)};
					if (isFree(gap, room)) {
						gaps.add(gap);
					}
				}
			}
		}
		return gaps;
	}

	private static boolean isFree(double[] from, Pilot.Room room) {
		int steps = (int) Math.ceil(Math.sqrt(square(from[0]) + square(from[1]) + square(from[2])) / APART);
		for (int i = 0; i <= steps; i++) {
			double share = (double) i / steps;
			if (!room.at(from[0] * share, from[1] * share, from[2] * share)) {
				return false;
			}
		}
		return true;
	}

	/** Goes on by a step. */
	public void step() {
		double toX = by == null ? -x : by[0] - x, toY = by == null ? -y : by[1] - y, toZ = by == null ? -z : by[2] - z;
		double far = Math.sqrt(square(toX) + square(toY) + square(toZ));
		if (by != null && far < BY) {
			by = null;
			step();
			return;
		}
		double speed = by != null ? GOES : Math.min(GOES, Math.sqrt(2 * SETTLES * far) + TOUCHES);
		speed = Math.min(speed, far / dt);
		double share = far < 1e-6 ? 0 : speed / far;
		double moreEast = toX * share - east, moreUp = toY * share - up, moreSouth = toZ * share - south;
		double more = Math.sqrt(square(moreEast) + square(moreUp) + square(moreSouth));
		double takes = more > BRAKES * dt ? BRAKES * dt / more : 1;
		east += moreEast * takes;
		up += moreUp * takes;
		south += moreSouth * takes;
		x += east * dt;
		y += up * dt;
		z += south * dt;
	}

	/** Whether it is on its way down. */
	public boolean goes() {
		return goes;
	}

	public void end() {
		goes = false;
	}

	public boolean arrived() {
		return by == null && square(x) + square(y) + square(z) < 0.01;
	}

	public double x() {
		return x;
	}

	public double y() {
		return y;
	}

	public double z() {
		return z;
	}
}
