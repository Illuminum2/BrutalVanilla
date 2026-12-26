package brutalvanilla.terrain;

import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Terrain.Stuff;
import org.jspecify.annotations.Nullable;

/**
 * Where an animal afloat gets out of the water, away from a hunter that takes nothing on land: a point far enough up the
 * bank that nothing snatches it from the water. It looks straight over the water along its bearings, some 700 blocks at
 * most.
 *
 * @param y     the height its feet stand at there
 * @param ahead seconds it is at the bank before the hunter, below 0 behind it
 */
public record Shore(double x, int y, double z, double ahead) {
	private static final int BEARINGS = 16;
	/** Blocks of water it looks over, and blocks up the bank it goes. */
	private static final int FAR = 24, INLAND = 4;
	/** Blocks up from the water or from one step to the next that it climbs. */
	private static final int STEP = 1;
	/** What a bearing meets that is neither water nor ground to stand on. */
	private static final int NONE = Integer.MIN_VALUE;

	/**
	 * The nearest shore it reaches before the threat, or with none that where the threat is the least ahead; null with no
	 * shore in reach.
	 *
	 * @param surface the height of the water's surface
	 * @param speed   blocks per second it swims at
	 */
	public static @Nullable Shore plan(Terrain terrain, double x, int surface, double z, double speed, Threat threat) {
		// One that has only just turned to it is as fast as it is itself, at least.
		double after = Math.max(speed, Math.hypot(threat.wayX(), threat.wayZ()));
		Shore best = null;
		double most = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < BEARINGS; i++) {
			double angle = 2 * Math.PI * i / BEARINGS;
			double wayX = Math.cos(angle), wayZ = Math.sin(angle);
			int water = 1;
			while (water <= FAR && terrain.at(floor(x + wayX * water), surface - 1, floor(z + wayZ * water)) == Stuff.WATER) {
				water++;
			}
			double swims = water / speed;
			double ahead = Math.hypot(x + wayX * water - threat.x(), z + wayZ * water - threat.z()) / after - swims;
			Shore shore = water > FAR ? null : inland(terrain, x, surface, z, wayX, wayZ, water, ahead);
			if (shore == null) {
				continue;
			}
			// Any it is first at is better than any it is not, and of those the nearest.
			double worth = ahead > 0 ? 1 / swims : ahead;
			if (worth > most) {
				most = worth;
				best = shore;
			}
		}
		return best;
	}

	/** Up the bank from its first block, null where the way ends before it is far enough from the water. */
	private static @Nullable Shore inland(Terrain terrain, double x, int surface, double z, double wayX, double wayZ,
			int bank, double ahead) {
		int y = surface;
		for (int blocks = bank; blocks <= bank + INLAND; blocks++) {
			y = stands(terrain, floor(x + wayX * blocks), y, floor(z + wayZ * blocks));
			if (y == NONE || y < surface) {
				return null;
			}
		}
		return new Shore(floor(x + wayX * (bank + INLAND)) + 0.5, y, floor(z + wayZ * (bank + INLAND)) + 0.5,
				ahead);
	}

	/** The height it stands at in that column, a step from this one at most. */
	private static int stands(Terrain terrain, int x, int y, int z) {
		for (int feet = y + STEP; feet >= y - STEP; feet--) {
			if (terrain.solid(x, feet - 1, z) && !terrain.fence(x, feet - 1, z)) {
				return terrain.at(x, feet, z) == Stuff.OPEN && terrain.at(x, feet + 1, z) == Stuff.OPEN ? feet : NONE;
			}
		}
		return NONE;
	}

	private static int floor(double value) {
		return Sight.floor(value);
	}
}
