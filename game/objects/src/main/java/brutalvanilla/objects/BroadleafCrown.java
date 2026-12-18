package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.List;

/**
 * A broadleaf tree's leaf crown: one envelope around the leader's top and the limb ends, whose outline has a lobe at
 * each limb end and a bay between them, and whose top rises a little over each limb end. Its leaves are a shell, a
 * few blocks thick on the top and sides and open underneath, so the limbs show from below. A crown of low fusion
 * loses clumps of its shell and reads as loose masses with sky between.
 */
final class BroadleafCrown {
	/** How far the outline sinks between limb ends: the share it loses facing directly away from a limb end. */
	private static final double BAY = 0.35;
	/** Blocks the top rises over a limb end at most, before the rise that keeps the limb end covered. */
	private static final double LOBE_UP = 1.5;
	/** Blocks of leaves on the crown's top and sides. */
	private static final int SHELL = 2;
	/** Blocks of leaves over each limb end and the leader's top, so no wood shows from above. */
	private static final int COVER = 2;
	/** The most a lobe's top may rise to cover its limb end. */
	private static final int MOST_RISE = 3;
	/** The fewest layers a crown has, so a young crown is a ball rather than a plate. */
	private static final int MIN_LAYERS = 3;
	/** How far the crown's centre moves from the leader's top toward the limb ends' middle. */
	private static final double OFFSET = 0.25;
	/** The share of two-block clumps a crown of fusion 0 has lost. */
	private static final double GAPS = 0.7;
	/** The share of its roughness at which an outermost leaf is missing. */
	private static final double RAGGED = 0.5;

	/** A place the crown must cover: a limb's end or the leader's top, and how far the crown reaches past it. */
	record Tip(int x, int y, int z, String branch, double reach) {
	}

	/** A leaf the crown places, owned by the branch whose tip is nearest. */
	record Leaf(int x, int y, int z, String branch) {
	}

	private final BroadleafParameters p;
	private final long seed;
	private final List<Tip> tips;
	private final double cx;
	private final double cz;
	private final double[] lobes;
	private final double[] rises;
	private final int bottom;
	private final int top;

	/**
	 * @param tips the living limbs' ends
	 * @param leader the leader's top
	 * @param floor the lowest height a leaf may have
	 */
	BroadleafCrown(BroadleafParameters p, long seed, List<Tip> tips, Tip leader, int floor) {
		this.p = p;
		this.seed = seed;
		this.tips = new ArrayList<>(tips);
		this.tips.add(leader);
		double mx = 0;
		double mz = 0;
		int lowest = leader.y();
		int highest = leader.y();
		for (Tip tip : tips) {
			mx += tip.x();
			mz += tip.z();
			lowest = Math.min(lowest, tip.y());
			highest = Math.max(highest, tip.y());
		}
		cx = tips.isEmpty() ? leader.x() : leader.x() + OFFSET * (mx / tips.size() - leader.x());
		cz = tips.isEmpty() ? leader.z() : leader.z() + OFFSET * (mz / tips.size() - leader.z());
		lobes = new double[this.tips.size()];
		double widest = 0;
		for (int i = 0; i < this.tips.size(); i++) {
			Tip tip = this.tips.get(i);
			lobes[i] = Math.hypot(tip.x() - cx, tip.z() - cz) + tip.reach();
			widest = Math.max(widest, lobes[i]);
		}
		// The crown hangs from just over its highest tip down to its proportion's depth, no lower than the lowest
		// limb end and the floor.
		top = highest + COVER;
		int layers = Math.max(MIN_LAYERS, (int) Math.round(p.proportion() * 2 * widest));
		bottom = Math.max(floor, Math.min(top - layers + 1, lowest - 1));
		rises = new double[this.tips.size()];
		for (int i = 0; i < this.tips.size(); i++) {
			Tip tip = this.tips.get(i);
			rises[i] = tip == leader ? 0 : LOBE_UP * Rng.of(seed, "lobe", tip.branch().hashCode()).range(0.5, 1.5);
			while (!inside(tip.x(), tip.y() + COVER, tip.z(), 0) && rises[i] < MOST_RISE) {
				rises[i]++;
			}
		}
	}

	/** The crown's leaves, outermost first missing by roughness and, for a crown of low fusion, in clumps. */
	List<Leaf> leaves() {
		int reach = (int) Math.ceil(max(lobes)) + 1;
		int above = (int) Math.ceil(max(rises));
		List<Leaf> leaves = new ArrayList<>();
		for (int y = bottom; y <= top + above; y++) {
			for (int x = (int) Math.floor(cx) - reach; x <= (int) Math.ceil(cx) + reach; x++) {
				for (int z = (int) Math.floor(cz) - reach; z <= (int) Math.ceil(cz) + reach; z++) {
					if (!inside(x, y, z, 0) || inside(x, y + SHELL, z, 0) && inside(x, y, z, SHELL)) {
						continue;
					}
					if (covers(x, y, z)) {
						leaves.add(new Leaf(x, y, z, nearest(x, y, z)));
						continue;
					}
					boolean outermost = !inside(x, y + 1, z, 0) || !inside(x, y, z, 1);
					if (outermost && Rng.of(seed, "leaf", x, y, z).nextDouble() < p.roughness() * RAGGED) {
						continue;
					}
					if (Rng.of(seed, "gap", Math.floorDiv(x, 2), Math.floorDiv(y, 2), Math.floorDiv(z, 2))
							.nextDouble() < (1 - p.fusion()) * GAPS) {
						continue;
					}
					leaves.add(new Leaf(x, y, z, nearest(x, y, z)));
				}
			}
		}
		return leaves;
	}

	/**
	 * Whether a cell lies in the envelope, its outline drawn {@code shrink} blocks in. The top rises over each limb
	 * end; the outline's radius at a height follows the envelope curve.
	 */
	private boolean inside(int x, int y, int z, double shrink) {
		double h = (y - bottom - rise(x, z)) / Math.max(1, top - bottom);
		if (y < bottom || h > 1) {
			return false;
		}
		double radius = outline(x, z) * p.envelope().at(Math.max(0, h)) - shrink;
		return Math.hypot(x - cx, z - cz) <= radius;
	}

	/** The outline's radius toward a cell: largest toward a limb end, sinking into a bay between limb ends. */
	private double outline(double x, double z) {
		double angle = Math.atan2(z - cz, x - cx);
		double radius = 0;
		for (int i = 0; i < tips.size(); i++) {
			Tip tip = tips.get(i);
			double dx = tip.x() - cx;
			double dz = tip.z() - cz;
			double facing = dx == 0 && dz == 0 ? 1 : StrictMath.cos(angle - Math.atan2(dz, dx));
			radius = Math.max(radius, lobes[i] * (1 - BAY * (1 - facing)));
		}
		return radius;
	}

	/** How far the top rises at a column: most over a limb end, nothing beyond its reach. */
	private double rise(int x, int z) {
		double rise = 0;
		for (int i = 0; i < tips.size(); i++) {
			Tip tip = tips.get(i);
			double d = Math.hypot(x - tip.x(), z - tip.z()) / Math.max(1, tip.reach());
			rise = Math.max(rise, rises[i] * Math.max(0, 1 - d * d));
		}
		return rise;
	}

	/** Whether a cell is one of the leaves straight over a tip that keep its wood hidden from above. */
	private boolean covers(int x, int y, int z) {
		for (Tip tip : tips) {
			if (tip.x() == x && tip.z() == z && y > tip.y() && y <= tip.y() + COVER) {
				return true;
			}
		}
		return false;
	}

	private String nearest(int x, int y, int z) {
		String branch = null;
		double best = Double.MAX_VALUE;
		for (Tip tip : tips) {
			double dx = x - tip.x();
			double dy = y - tip.y();
			double dz = z - tip.z();
			double d = dx * dx + dy * dy + dz * dz;
			if (d < best) {
				best = d;
				branch = tip.branch();
			}
		}
		return branch;
	}

	private static double max(double[] values) {
		double max = 0;
		for (double value : values) {
			max = Math.max(max, value);
		}
		return max;
	}
}
