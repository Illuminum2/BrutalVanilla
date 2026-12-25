package brutalvanilla.flight;

import java.util.Arrays;

/**
 * From which sides a stoop can come down on its prey: those with nothing on the way in and on the slant down from there.
 * On a slope that is from the valley or along it, in a wood from over a clearing, if at all.
 *
 * <p>One {@link #look} takes one side in turn and asks for its body at 30 places for a stoop from 18 blocks, less where
 * something stands by the prey.
 */
public final class RunIn {
	public static final int SIDES = 8;
	/** Rounds without a free side after which there is none. */
	private static final int ROUNDS = 3;

	/** Blocks above its prey it dives from, how far across from it, and from where on it has to be on its way in. */
	private final double height, across, from;
	private final boolean[] free = new boolean[SIDES];
	private int next;
	/** Sides in a row that were blocked. */
	private int blocked;

	/**
	 * @param height blocks above its prey it dives from
	 * @param slant  blocks across for each block down
	 * @param from   how far across it has to face its prey, in heights
	 */
	public RunIn(double height, double slant, double from) {
		this.height = height;
		across = slant * height;
		this.from = from * height;
	}

	/** On new prey: looks to all sides at once. False when it can come from none. */
	public boolean anew(Pilot.Room room) {
		next = 0;
		blocked = 0;
		Arrays.fill(free, false);
		for (int i = 0; i < SIDES; i++) {
			look(room);
		}
		return blocked < SIDES;
	}

	/** @param room whether its body has room so far from its prey */
	public void look(Pilot.Room room) {
		free[next] = isFree(2 * Math.PI * next / SIDES, room);
		blocked = free[next] ? 0 : blocked + 1;
		next = (next + 1) % SIDES;
	}

	/** Whether it has found no free side for a while. */
	public boolean hopeless() {
		return blocked >= ROUNDS * SIDES;
	}

	/** The free side nearest to where it is, as an angle from the x axis to the z axis; its own if that is free. */
	public double side(double x, double z) {
		double own = Math.atan2(z, x), side = own, least = Double.POSITIVE_INFINITY;
		for (int i = 0; i < SIDES; i++) {
			double off = Math.abs(Math.IEEEremainder(2 * Math.PI * i / SIDES - own, 2 * Math.PI));
			if (free[i] && off < least) {
				least = off;
				side = off <= Math.PI / SIDES ? own : 2 * Math.PI * i / SIDES;
			}
		}
		return side;
	}

	private boolean isFree(double side, Pilot.Room room) {
		double east = Math.cos(side), south = Math.sin(side);
		for (double way = 1; way < across; way++) {
			if (!room.at(east * way, height * way / across, south * way)) {
				return false;
			}
		}
		for (double way = across; way <= from; way += 2) {
			if (!room.at(east * way, height, south * way)) {
				return false;
			}
		}
		return true;
	}
}
