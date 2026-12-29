package brutalvanilla.terrain;

import brutalvanilla.terrain.Terrain.Stuff;
import java.util.HashMap;
import java.util.Map;

/**
 * How fast an animal may run on where the ground falls away. Off a step it flies on while it falls, and where it lands it
 * still slides on. So it goes only as fast as lets it come to rest unhurt if it brakes from the next tick on, over every
 * step it would still go down until then: at full pace down a slope, slowly over a rim with a narrow ledge under it, and not
 * at all over one that is too deep. All in blocks and ticks.
 *
 * <p>It follows the game's own movement tick by tick, for the animal's whole body, and reads each block once: on level
 * ground those under the few ticks it takes to stop, on a slope some 20 to 90.
 */
public final class Downhill {
	/** The shares of its pace it tries, fastest first. */
	private static final double[] SHARES = {1, 0.85, 0.7, 0.55, 0.4, 0.25, 0.12, 0.05, 0};
	/** What the game's pull adds to the speed of a fall in a tick, and what the air leaves of that. */
	private static final double PULL = 0.08, FALL_DRAG = 0.98;
	/** What the ground and the air leave of its speed forward in a tick. */
	private static final double SLIDES = 0.546, DRAG = 0.91;
	/** What it gains in a tick in the air for the square root of its pace: the game's 0.02 of its speed. */
	private static final double STEERS = 0.0133;
	/** Slower than this it gets over no step any more, and slides on by that much of its last movement in all. */
	private static final double SLOW = 0.01, SLIDES_ON = SLIDES / (1 - SLIDES);
	/** What is left to an edge it slides towards: the game's movement differs from this by some thousandths of a block. */
	private static final double SPARE = 0.03;
	/** How far into a block a body may reach before it is in it. */
	private static final double EDGE = 1.0E-4;

	/**
	 * An animal on the move.
	 *
	 * @param velX   what it has left of its last tick's movement, after the ground's friction
	 * @param headX  where it steers, a unit vector with {@code headZ}
	 * @param pace   the speed it wants to run at on level ground
	 * @param half   half its body's width: it leaves a step only once all of it is past the edge
	 * @param fallen blocks it has fallen already, 0 on the ground
	 * @param fall   blocks it falls unhurt
	 * @param keeps  whether it keeps its pace in the air
	 */
	public record Mover(double x, double y, double z, double velX, double velY, double velZ, double headX, double headZ,
			double pace, double half, boolean onGround, double fallen, int fall, boolean keeps) {}

	private final Terrain terrain;
	private final Mover mover;
	/** The highest block it reads: that before its feet. */
	private final int from;
	/** The blocks it read: how high each column stands, or how far down it is open. */
	private final Map<Long, Integer> heights = new HashMap<>(), open = new HashMap<>();
	private double x, y, z, velX, velY, velZ, top;
	private boolean onGround;

	private Downhill(Terrain terrain, Mover mover) {
		this.terrain = terrain;
		this.mover = mover;
		// On the ground as its way counts it: on a slab it stands a block higher, on a carpet or thin snow in that block.
		from = mover.onGround ? Sight.floor(mover.y + 0.5) : (int) Math.ceil(mover.y - 0.01);
	}

	/** The share of its pace to run at now, from 0 to 1. */
	public static double share(Terrain terrain, Mover mover) {
		Downhill down = new Downhill(terrain, mover);
		for (double share : SHARES) {
			if (down.stops(share)) {
				return share;
			}
		}
		// It falls whatever it does: back, if it already turns that way.
		return mover.velX * mover.headX + mover.velZ * mover.headZ < 0 ? 1 : 0;
	}

	/** Whether it comes to rest unhurt if it brakes from now on. */
	public static boolean rests(Terrain terrain, Mover mover) {
		return new Downhill(terrain, mover).stops(0);
	}

	/** Whether it comes to rest unhurt if it goes on at this share of its pace for a tick and then brakes. */
	private boolean stops(double share) {
		x = mover.x;
		y = mover.onGround ? from : mover.y;
		z = mover.z;
		velX = mover.velX;
		velY = mover.onGround ? -PULL * FALL_DRAG : mover.velY;
		velZ = mover.velZ;
		onGround = mover.onGround;
		top = y + mover.fallen;
		double pace = share * mover.pace;
		while (true) {
			boolean grips = onGround;
			double gains = grips ? (1 - SLIDES) * pace
					: mover.keeps && velY < 0 ? (1 - DRAG) * pace : STEERS * Math.sqrt(pace);
			velX += gains * mover.headX;
			velZ += gains * mover.headZ;
			pace = 0;
			if (!moves()) {
				return false;
			}
			double speed = Math.hypot(velX, velZ);
			if (onGround && speed < SLOW) {
				// The rest of its slide at once; if that takes it over an edge, it falls straight down from there.
				double onX = speed == 0 ? 0 : SLIDES_ON * velX + SPARE * (velX / speed);
				double onZ = speed == 0 ? 0 : SLIDES_ON * velZ + SPARE * (velZ / speed);
				if (highest(x + onX, z + onZ) >= y) {
					return true;
				}
				x += onX;
				z += onZ;
				velX = velZ = 0;
			}
			double left = grips ? SLIDES : DRAG;
			velX *= left;
			velZ *= left;
			velY = (velY - PULL) * FALL_DRAG;
		}
	}

	/** A tick of its movement, first down and then to either side, as the game does it. False once its fall is too deep. */
	private boolean moves() {
		int ground = highest(x, z);
		double low = y + velY;
		onGround = low <= ground;
		if (onGround) {
			if (top - ground > mover.fall) {
				return false;
			}
			y = top = ground;
			velY = 0;
		} else {
			y = low;
			top = Math.max(top, y);
			if (top - y > mover.fall) {
				return false;
			}
		}
		if (blocked(x + velX, z)) {
			velX = 0;
		}
		x += velX;
		if (blocked(x, z + velZ)) {
			velZ = 0;
		}
		z += velZ;
		if (onGround && highest(x, z) > y) {
			y = top = highest(x, z);
		}
		return true;
	}

	/** Whether something stands there that it does not get up: more than a step from the ground, anything in the air. */
	private boolean blocked(double toX, double toZ) {
		return highest(toX, toZ) > y + (onGround ? 1 : 0);
	}

	/** The highest ground under its body, as far down as its fall may take it. */
	private int highest(double atX, double atZ) {
		double reach = mover.half - EDGE;
		int highest = Integer.MIN_VALUE;
		for (int column = Sight.floor(atX - reach); column <= Sight.floor(atX + reach); column++) {
			for (int row = Sight.floor(atZ - reach); row <= Sight.floor(atZ + reach); row++) {
				highest = Math.max(highest, height(column, row));
			}
		}
		return highest;
	}

	/** The height a column carries it at, the lowest number where it is open for as far as it may fall. */
	private int height(int column, int row) {
		long key = (long) column << 32 | row & 0xFFFFFFFFL;
		Integer known = heights.get(key);
		if (known != null) {
			return known;
		}
		int down = (int) Math.floor(top) - mover.fall - 1;
		for (int at = open.getOrDefault(key, from); at >= down; at--) {
			Stuff stuff = terrain.at(column, at, row);
			if (stuff != Stuff.OPEN) {
				int height = stuff == Stuff.WATER ? Math.min(from, at + 1)	// it wades in water at its feet
						: stuff == Stuff.SOLID && terrain.low(column, at, row) ? at : at + 1;
				heights.put(key, height);
				return height;
			}
			open.put(key, at - 1);
		}
		return Integer.MIN_VALUE;
	}
}
