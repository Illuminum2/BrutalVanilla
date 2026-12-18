package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A broadleaf tree's leaf crown: one envelope around the leader's top and the limb ends, whose outline has a lobe at
 * each limb end and a bay between them, and whose top rises a little over each limb end. Its leaves are a shell, a
 * few blocks thick on the top and sides and open underneath, so the limbs show from below. An old crown has a few
 * deep clefts in from the rim between its lobes, roofed over near the top, so it reads as several rounded masses
 * with limbs showing between them. A crown of low fusion loses clumps of its shell and reads as loose masses with sky
 * between.
 */
final class BroadleafCrown {
	/** How far the outline sinks between limb ends: the share it loses facing directly away from a limb end. */
	private static final double BAY = 0.35;
	/** Blocks the top rises over a limb end, before the rise that keeps the limb end covered. */
	private static final Range LOBE_UP = new Range(1, 3);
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
	/** Blocks a cleft runs in from the rim, at most this share of the crown's radius. */
	private static final Range CLEFT_DEPTH = new Range(3, 5);
	private static final double CLEFT_MOST_DEPTH = 0.4;
	/** Half a cleft's width in blocks: two or three blocks wide, at most this share of the crown's radius. */
	private static final Range CLEFT_HALF_WIDTH = new Range(0.8, 1.3);
	private static final double CLEFT_MOST_HALF_WIDTH = 0.13;
	/** The share of the crown's height up to which a cleft runs; above it the crown closes over the cleft. */
	private static final double CLEFT_TOP = 0.8;
	/** The least angle between two clefts, so that two never close a wedge of leaves off between them. */
	private static final double CLEFT_APART = Math.PI / 3;
	private static final int NEAR_CLEFT = 2;
	/** A limb end at least this share of the widest lobe out forms a lobe of the outline that clefts lie between. */
	private static final double OUTER_LOBE = 0.5;

	/** A place the crown must cover: a limb's end or the leader's top, and how far the crown reaches past it. */
	record Tip(int x, int y, int z, String branch, double reach) {
	}

	/** A leaf the crown places, owned by the branch whose tip is nearest. */
	record Leaf(int x, int y, int z, String branch) {
	}

	/** A cleft: a slot along a direction from the centre, from {@code from} blocks out to the rim. */
	private record Cleft(double ux, double uz, double from, double halfWidth) {
	}

	private final BroadleafParameters p;
	private final long seed;
	private final List<Tip> tips;
	private final double cx;
	private final double cz;
	private final double[] lobes;
	private final double[] rises;
	private final List<Cleft> clefts;
	private final int bottom;
	private final int top;

	/**
	 * @param tips the living limbs' ends
	 * @param leader the leader's top
	 * @param floor the lowest height a leaf may have
	 * @param cleft whether the crown is old enough to have clefts
	 */
	BroadleafCrown(BroadleafParameters p, long seed, List<Tip> tips, Tip leader, int floor, boolean cleft) {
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
			rises[i] = tip == leader ? 0 : Rng.of(seed, "lobe", tip.branch().hashCode()).range(LOBE_UP);
			while (!inside(tip.x(), tip.y() + COVER, tip.z(), 0) && rises[i] < MOST_RISE) {
				rises[i]++;
			}
		}
		clefts = cleft ? clefts(widest) : List.of();
	}

	/**
	 * The clefts of a wide crown: one each in the widest gaps between its outer lobes, as many as the seed draws, each
	 * running a few blocks in from the rim.
	 */
	private List<Cleft> clefts(double widest) {
		List<Double> angles = new ArrayList<>();
		for (int i = 0; i < tips.size(); i++) {
			Tip tip = tips.get(i);
			if (lobes[i] >= OUTER_LOBE * widest && (tip.x() != cx || tip.z() != cz)) {
				angles.add(Math.atan2(tip.z() - cz, tip.x() - cx));
			}
		}
		if (angles.isEmpty()) {
			return List.of();
		}
		angles.sort(Comparator.naturalOrder());
		// Each gap runs from an outer lobe to the next one round; its middle is where a cleft goes.
		List<double[]> gaps = new ArrayList<>();
		for (int i = 0; i < angles.size(); i++) {
			double from = angles.get(i);
			double to = i + 1 < angles.size() ? angles.get(i + 1) : angles.getFirst() + TreeGenerator.TAU;
			gaps.add(new double[] {to - from, from + (to - from) / 2});
		}
		gaps.sort(Comparator.comparingDouble((double[] gap) -> -gap[0]));
		int count = Rng.of(seed, "clefts").range(p.clefts());
		List<Cleft> clefts = new ArrayList<>();
		List<Double> taken = new ArrayList<>();
		for (double[] gap : gaps) {
			double angle = gap[1];
			if (clefts.size() == count) {
				break;
			}
			if (taken.stream().anyMatch(a -> TreeGenerator.angleBetween(a, angle) < CLEFT_APART)) {
				continue;
			}
			taken.add(angle);
			Rng rng = Rng.of(seed, "cleft", clefts.size());
			double ux = StrictMath.cos(angle);
			double uz = StrictMath.sin(angle);
			double depth = Math.min(rng.range(CLEFT_DEPTH), CLEFT_MOST_DEPTH * widest);
			clefts.add(new Cleft(ux, uz, outline(cx + ux, cz + uz) - depth, Math.min(rng.range(CLEFT_HALF_WIDTH),
					CLEFT_MOST_HALF_WIDTH * widest)));
		}
		return clefts;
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
					if (inCleft(x, y, z)) {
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

	/** Whether a cell lies in a cleft: in its slot, out from where it starts and below the crown's closed top. */
	private boolean inCleft(int x, int y, int z) {
		if (y - bottom - rise(x, z) > CLEFT_TOP * (top - bottom)) {
			return false;
		}
		double dx = x - cx;
		double dz = z - cz;
		for (Cleft cleft : clefts) {
			double along = dx * cleft.ux() + dz * cleft.uz();
			if (along > cleft.from() && Math.abs(dz * cleft.ux() - dx * cleft.uz()) <= cleft.halfWidth()) {
				return true;
			}
		}
		return false;
	}

	/** Whether a cell lies within a few blocks of a cleft, where the cleft and the thinning after it cut leaves off. */
	boolean nearCleft(int x, int y, int z) {
		for (int dx = -NEAR_CLEFT; dx <= NEAR_CLEFT; dx++) {
			for (int dy = -NEAR_CLEFT; dy <= NEAR_CLEFT; dy++) {
				for (int dz = -NEAR_CLEFT; dz <= NEAR_CLEFT; dz++) {
					if (inCleft(x + dx, y + dy, z + dz)) {
						return true;
					}
				}
			}
		}
		return false;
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
