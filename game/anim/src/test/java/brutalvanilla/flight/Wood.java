package brutalvanilla.flight;

import brutalvanilla.terrain.Terrain;
import java.util.Arrays;
import java.util.Random;
import java.util.function.IntBinaryOperator;

/** A made-up wood on made-up ground, of blocks in an array: as quick to read as the game's own. */
final class Wood implements Terrain {
	/** Blocks it goes to each side of the middle, and up. */
	static final int REACH = 96, HIGH = 80;
	private static final int SIDE = 2 * REACH;

	private final boolean[] solid = new boolean[SIDE * SIDE * HIGH];
	private final int[] top = new int[SIDE * SIDE];
	private final int[] ground = new int[SIDE * SIDE];

	Wood(IntBinaryOperator height) {
		for (int x = -REACH; x < REACH; x++) {
			for (int z = -REACH; z < REACH; z++) {
				int foot = height.applyAsInt(x, z);
				ground[column(x, z)] = foot;
				top[column(x, z)] = foot;
				for (int y = 0; y < foot; y++) {
					solid[column(x, z) * HIGH + y] = true;
				}
			}
		}
	}

	/** A wood of trees at least so far apart, as close as they get at random. */
	Wood trees(double apart, long seed) {
		var random = new Random(seed);
		int most = 40000;
		var at = new int[most][2];
		int trees = 0;
		for (int i = 0; i < most; i++) {
			int x = random.nextInt(SIDE - 10) - REACH + 5, z = random.nextInt(SIDE - 10) - REACH + 5;
			boolean free = true;
			for (int k = 0; k < trees && free; k++) {
				free = Math.hypot(at[k][0] - x, at[k][1] - z) >= apart;
			}
			if (free) {
				at[trees++] = new int[] {x, z};
				tree(x, z, 5 + random.nextInt(3), 2);
			}
		}
		return this;
	}

	Wood tree(int x, int z, int trunk, int crown) {
		int foot = ground[column(x, z)];
		for (int y = 0; y < trunk + crown; y++) {
			set(x, foot + y, z);
		}
		for (int dx = -crown; dx <= crown; dx++) {
			for (int dy = -crown; dy <= crown; dy++) {
				for (int dz = -crown; dz <= crown; dz++) {
					if (dx * dx + dy * dy + dz * dz <= crown * crown + 1) {
						set(x + dx, foot + trunk + crown + dy, z + dz);
					}
				}
			}
		}
		return this;
	}

	/** An oak, or a spruce with its skirt of leaves near the ground; an oak lacks some leaves at its rims. */
	Wood ragged(int x, int z, Random random) {
		int foot = ground[column(x, z)];
		boolean spruce = random.nextInt(3) == 0;
		int tall = spruce ? 7 + random.nextInt(3) : 4 + random.nextInt(3);
		for (int y = 0; y < tall; y++) {
			set(x, foot + y, z);
		}
		for (int y = spruce ? 1 + random.nextInt(2) : tall - 3; y <= tall; y++) {
			int wide = spruce ? (tall - y) % 3 : y >= tall - 1 ? 1 : 2;
			for (int dx = -wide; dx <= wide; dx++) {
				for (int dz = -wide; dz <= wide; dz++) {
					boolean rim = wide > 0 && Math.abs(dx) + Math.abs(dz) == 2 * wide;
					if (!rim || random.nextBoolean() && !spruce) {
						set(x + dx, foot + y, z + dz);
					}
				}
			}
		}
		return this;
	}

	Wood set(int x, int y, int z) {
		solid[column(x, z) * HIGH + y] = true;
		top[column(x, z)] = Math.max(top[column(x, z)], y + 1);
		return this;
	}

	private static int column(int x, int z) {
		return Math.clamp(x + REACH, 0, SIDE - 1) * SIDE + Math.clamp(z + REACH, 0, SIDE - 1);
	}

	@Override
	public Stuff at(int x, int y, int z) {
		return y < 0 || y < HIGH && solid[column(x, z) * HIGH + y] ? Stuff.SOLID : Stuff.OPEN;
	}

	@Override
	public int top(int x, int z) {
		return top[column(x, z)];
	}

	@Override
	public int ground(int x, int z) {
		return ground[column(x, z)];
	}

	/** Whether a body with its feet there is in something. */
	boolean takes(double x, double y, double z, double width, double height) {
		double half = width / 2;
		for (int atX = (int) Math.floor(x - half); atX < x + half; atX++) {
			for (int atZ = (int) Math.floor(z - half); atZ < z + half; atZ++) {
				for (int atY = (int) Math.floor(y); atY < y + height; atY++) {
					if (at(atX, atY, atZ) != Stuff.OPEN) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
