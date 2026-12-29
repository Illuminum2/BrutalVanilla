package brutalvanilla.flight;

import brutalvanilla.terrain.Terrain;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * Where a bird sits to look over the land: the top of a crag, the edge of a cliff, a tree over the others. It reads the
 * heights on a grid once and looks closer at the few places that stand out most, so it is for one look per landing and
 * not for every tick. Blocks; a place is a column and the height its feet are at there.
 */
public final class Perches {
	/**
	 * @param top   the height its feet stand at
	 * @param score how far it stands out, in blocks over the land round it, less what the way there costs
	 */
	public record Perch(int x, int top, int z, double score) {}

	/** Blocks between the columns of the grid. */
	private static final int STEP = 4;
	/** How far off it compares heights: the slope below it, and the land it looks over. */
	private static final int NEAR = 12, WIDE = 32;
	/** A drop counts for so many blocks at most: a mountain is no better a perch than a crag. */
	private static final int DEEP = 24;
	/** Places looked at more closely, and the blocks between two of them, at least. */
	private static final int CLOSER = 6, APART = 8;
	/** Blocks round one of them in which it looks for the very spot, and from there to where it should fall away. */
	private static final int SHIFTS = 3, EDGE = 3;
	/** Blocks of way that are worth one block of height. */
	private static final double WAY = 16;
	/** Blocks a perch stands out, at least, and how much better than its own place another has to be. */
	private static final double WORTH = 3, STAYS = 3;
	/** Sides next to each other to which it can leave, at least, and the blocks that have to be free for that. */
	private static final int SIDES = 3, LEAVES = 9;

	/** What a {@link Terrain} says of a column that is not loaded. */
	private static final int UNKNOWN = Integer.MAX_VALUE;

	private static final int[][] ROUND = {{0, 1}, {1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}};
	private static final double DIAGONAL = Math.sqrt(0.5);

	private final Terrain land;
	/** Columns to each side of its own that its open wings lie over. */
	private final int wings;

	/** @param span of its wings */
	public Perches(Terrain land, double span) {
		this.land = land;
		wings = Math.max(1, (int) Math.round(span / 2));
	}

	/**
	 * The best perch round a column, null where nothing stands out.
	 *
	 * @param within blocks to each side
	 * @param stands whether it stands on that column now: it stays unless another is clearly better
	 * @param goes   whether it goes to a perch at all
	 */
	public @Nullable Perch find(int x, int z, int within, boolean stands, Predicate<Perch> goes) {
		Perch best = stands ? judged(x, z, x, z, STAYS) : null;
		for (Perch rough : standOut(x, z, within, goes)) {
			int[] spot = spot(rough);
			Perch perch = spot == null ? null : judged(spot[0], spot[1], x, z, 0);
			if (perch != null && goes.test(perch) && (best == null || perch.score > best.score)) {
				best = perch;
			}
		}
		return best;
	}

	/** The columns of the grid that stand out most, the best first. */
	private List<Perch> standOut(int x, int z, int within, Predicate<Perch> goes) {
		int cells = within / STEP, side = 2 * cells + 1;
		int[] tops = new int[side * side];
		for (int i = 0; i < tops.length; i++) {
			tops[i] = land.top(x + (i % side - cells) * STEP, z + (i / side - cells) * STEP);
		}
		List<Perch> all = new ArrayList<>();
		for (int i = 0; i < tops.length; i++) {
			if (tops[i] == UNKNOWN) {
				continue;
			}
			int column = i % side, row = i / side;
			double drops = 0;
			int seen = 0;
			for (int[] way : ROUND) {
				for (int far : new int[] {NEAR, WIDE}) {
					int off = steps(way, far, STEP), c = column + way[0] * off, r = row + way[1] * off;
					if (c >= 0 && c < side && r >= 0 && r < side && tops[r * side + c] != UNKNOWN) {
						drops += drop(tops[i], tops[r * side + c]);
						seen++;
					}
				}
			}
			double score = (seen == 0 ? 0 : drops / seen)
					- STEP * Math.hypot(column - cells, row - cells) / WAY;
			// The grid may have missed the very top by a little.
			Perch perch = new Perch(x + (column - cells) * STEP, tops[i], z + (row - cells) * STEP, score);
			if (score > WORTH / 2 && goes.test(perch)) {
				all.add(perch);
			}
		}
		all.sort(Comparator.comparingDouble(p -> -p.score));
		List<Perch> best = new ArrayList<>();
		for (Perch perch : all) {
			if (best.stream().allMatch(p -> Math.max(Math.abs(p.x - perch.x), Math.abs(p.z - perch.z)) >= APART)) {
				best.add(perch);
				if (best.size() == CLOSER) {
					break;
				}
			}
		}
		return best;
	}

	/** The highest column round there with room for its wings, of equal ones the one at the edge; null with none. */
	private int @Nullable [] spot(Perch rough) {
		int reach = SHIFTS + Math.max(EDGE, wings), side = 2 * reach + 1;
		int[] tops = new int[side * side];
		for (int i = 0; i < tops.length; i++) {
			tops[i] = land.top(rough.x + i % side - reach, rough.z + i / side - reach);
		}
		int[] best = null;
		double most = Double.NEGATIVE_INFINITY;
		for (int dz = -SHIFTS; dz <= SHIFTS; dz++) {
			for (int dx = -SHIFTS; dx <= SHIFTS; dx++) {
				int at = (dz + reach) * side + dx + reach, top = tops[at];
				if (top == UNKNOWN || !roomy(tops, side, at)) {
					continue;
				}
				double falls = 0;
				for (int[] way : ROUND) {
					falls += Math.clamp((double) top - tops[at + EDGE * (way[1] * side + way[0])], 0, EDGE);
				}
				double score = top + falls / ROUND.length - 0.01 * Math.hypot(dx, dz);
				if (score > most) {
					most = score;
					best = new int[] {rough.x + dx, rough.z + dz};
				}
			}
		}
		return best;
	}

	private boolean roomy(int[] tops, int side, int at) {
		for (int dz = -wings; dz <= wings; dz++) {
			for (int dx = -wings; dx <= wings; dx++) {
				if (tops[at + dz * side + dx] > tops[at]) {
					return false;
				}
			}
		}
		return true;
	}

	/** A column as a perch for one that comes from {@code fromX, fromZ}, null if it is none. */
	private @Nullable Perch judged(int x, int z, int fromX, int fromZ, double bonus) {
		int top = land.top(x, z);
		if (top == UNKNOWN || !leaves(x, top, z) || land.at(x, top - 1, z) != Stuff.SOLID) {
			return null;
		}
		double drops = 0;
		int seen = 0;
		for (int[] way : ROUND) {
			for (int far : new int[] {NEAR, WIDE}) {
				int off = steps(way, far, 1), other = land.top(x + way[0] * off, z + way[1] * off);
				if (other != UNKNOWN) {
					drops += drop(top, other);
					seen++;
				}
			}
		}
		double stands = seen == 0 ? 0 : drops / seen;
		return stands < WORTH ? null
				: new Perch(x, top, z, stands + bonus - Math.hypot(x - fromX, z - fromZ) / WAY);
	}

	/** Whether nothing rises over it for a few blocks to some sides next to each other: there it comes and goes. */
	private boolean leaves(int x, int top, int z) {
		int free = 0;
		// On past the last side to the first ones again.
		for (int i = 0; i < ROUND.length + SIDES - 1; i++) {
			int[] way = ROUND[i % ROUND.length];
			boolean open = true;
			for (int far = LEAVES / 3; far <= LEAVES && open; far += LEAVES / 3) {
				int off = steps(way, far, 1);
				open = land.top(x + way[0] * off, z + way[1] * off) <= top;
			}
			free = open ? free + 1 : 0;
			if (free == SIDES) {
				return true;
			}
		}
		return false;
	}

	/** Steps along each axis to a side that come to so many blocks, also across the corner. */
	private static int steps(int[] way, int far, int step) {
		return (int) Math.round(far * (way[0] != 0 && way[1] != 0 ? DIAGONAL : 1) / step);
	}

	private static double drop(int top, int other) {
		return Math.clamp((double) top - other, -DEEP, DEEP);
	}
}
