package brutalvanilla.terrain;

import brutalvanilla.terrain.Terrain.Stuff;

/**
 * How fast an animal may run where the ground falls away before it. Off a step it flies on while it falls, and down a
 * steep slope the ground falls away under it almost as fast, so that a fast one comes down several steps lower. It runs no
 * faster than lets it land after a fall it takes unhurt. All in blocks and ticks.
 *
 * <p>On level ground it reads two blocks for each column of its next few ticks; over a slope some sixty in all.
 */
public final class Downhill {
	/** Ticks of its run in which it can brake: it looks at the steps it leaves in them. */
	private static final int AHEAD = 3;
	/** The shares of its speed it tries, fastest first; the last is for a drop that is too deep at any speed. */
	private static final double[] SHARES = {1, 0.85, 0.7, 0.55, 0.4, 0.2};
	/** At this speed a fall down any slope ends soon enough; it is not asked for a slower one. */
	private static final double SLOW = 0.2;
	/** Half of what the game's pull adds to the speed of a fall in a tick, after its drag. */
	private static final double PULL = 0.039;
	/** What the air leaves of its speed forward in a tick. */
	private static final double DRAG = 0.91;
	/** How much of the speed it means to run at the ground gives it in a tick; it keeps the rest of what it has. */
	private static final double GRIP = 0.454;

	private Downhill() {
	}

	/**
	 * Its speed in this direction, a unit vector, of the one it would run at.
	 *
	 * @param kept  the speed it has left of its last tick, after the ground's friction
	 * @param half  half its body's width: it leaves a step only once all of it is past the edge
	 * @param fall  blocks it falls unhurt
	 * @param keeps whether it keeps in the air the pace it was to leave at
	 */
	public static double speed(Terrain terrain, double x, double y, double z, double wayX, double wayZ, double kept,
			double speed, double half, int fall, boolean keeps) {
		if (speed <= SLOW) {
			return speed;
		}
		double fromX = x - half * wayX, fromZ = z - half * wayZ, ahead = half + AHEAD * speed;
		int foot = Sight.floor(y + 0.01);
		for (int i = 1; i <= Math.ceil(ahead); i++) {
			double edge = Math.min(i, ahead);
			int next = ground(terrain, fromX + edge * wayX, foot, fromZ + edge * wayZ, fall);
			if (next < foot) {
				double from = Math.max(0, edge - 1);
				for (double share : SHARES) {
					double off = Math.min(speed, kept + GRIP * share * speed);
					if (lands(terrain, fromX + from * wayX, foot, fromZ + from * wayZ, off * wayX, off * wayZ,
							(edge - from + 1) / off, fall, keeps ? share * speed / off : 0)) {
						return share * speed;
					}
				}
				return SHARES[SHARES.length - 1] * speed;
			}
			foot = next;
		}
		return speed;
	}

	/**
	 * Whether the flight off a step ends no more than that much lower.
	 *
	 * @param most  ticks on the ground after which it is past the step: its line only clipped a corner of what is lower
	 * @param air   the pace it keeps up in the air, as a share of that at which it leaves, 0 for none
	 */
	private static boolean lands(Terrain terrain, double x, int foot, double z, double byX, double byZ, double most,
			int fall, double air) {
		int falls = 0;
		double flown = 0, share = 1;
		while (true) {
			flown += share;
			int below = ground(terrain, x + flown * byX, foot, z + flown * byZ, fall);
			if (falls == 0 && below >= foot) {
				if (flown > most) {
					return true;
				}
				continue;	// not past the edge yet
			}
			falls++;
			share = falls > 1 ? air + DRAG * (share - air) : share;	// the tick that takes it over the edge begins on the ground
			double fallen = PULL * falls * (falls - 1);
			if (foot - below <= fallen) {
				return foot - below <= fall;
			}
			if (fallen > fall) {
				return false;
			}
		}
	}

	/** The height of the feet in a column: a step up at most, and one block deeper than it falls unhurt at least. */
	private static int ground(Terrain terrain, double x, int foot, double z, int fall) {
		int atX = Sight.floor(x), atZ = Sight.floor(z);
		for (int y = foot; y >= foot - fall - 1; y--) {
			Stuff stuff = terrain.at(atX, y, atZ);
			if (stuff != Stuff.OPEN) {
				return stuff == Stuff.WATER ? foot : y + 1;	// water breaks its fall
			}
		}
		return foot - fall - 1;
	}
}
