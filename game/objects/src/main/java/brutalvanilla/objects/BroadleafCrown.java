package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A broadleaf tree's leaf crown: one envelope around the leader's top and the limb ends, whose outline has a lobe at
 * each limb end and a bay between them, and whose top rises a little over each limb end. Its leaves are a shell, a
 * few blocks thick on the top and sides and open underneath, so the limbs show from below. An old crown has a few
 * deep clefts in from the rim between its lobes, lined with leaves and roofed over near the top, so it reads as
 * several rounded masses. A crown of low fusion loses clumps of its shell and reads as loose masses with sky between.
 * A few smaller leaf masses can hang in the hollow, more of them the nearer the shell. A round crown has no lobes and
 * no hollow: it is the same closed shape all round the trunk.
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
	/** The grid of places under the shell, each with at most one leaf mass, in blocks across and up. */
	private static final int MASS_ACROSS = 3;
	private static final int MASS_UP = 2;
	/** A leaf mass's radius in blocks, and its height as a share of its width. */
	private static final Range MASS_RADIUS = new Range(1, 2);
	private static final double MASS_FLAT = 0.75;
	/** Blocks of open air at least between the crown's lowest layer and a mass's middle. */
	private static final int MASS_ABOVE = 2;
	/** The radius of the mass that wraps a limb's end at the shell, and deeper, where it only covers the end. */
	private static final double WRAP_RADIUS = 1.7;
	private static final double DEEP_WRAP_RADIUS = 1.45;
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
	/** The direction from the centre toward each tip, as a unit vector; (0, 0) for a tip at the centre. */
	private final double[] towardX;
	private final double[] towardZ;
	private final double[] lobes;
	private final double[] rises;
	private final boolean round;
	/** The exponent on a height's share of the crown that brings the envelope's middle to where the seed has it. */
	private final double stretch;
	/** {@link #BAY}, or 0 for a round crown. */
	private final double bay;
	private final List<Cleft> clefts;
	private final int bottom;
	private final int top;

	/**
	 * @param tips the living limbs' ends
	 * @param leader the leader's top
	 * @param floor the lowest height a leaf may have
	 * @param cleft whether the crown is old enough to have clefts
	 * @param middle the share of the crown's height at which the envelope's middle lies
	 */
	BroadleafCrown(BroadleafParameters p, long seed, List<Tip> tips, Tip leader, int floor, boolean cleft,
			double middle) {
		this.p = p;
		this.seed = seed;
		round = p.round() != null;
		stretch = StrictMath.log(0.5) / StrictMath.log(middle);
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
		// A round crown stands on the leader's own column, so that it is as wide on every side.
		boolean onLeader = tips.isEmpty() || round;
		cx = onLeader ? leader.x() : leader.x() + OFFSET * (mx / tips.size() - leader.x());
		cz = onLeader ? leader.z() : leader.z() + OFFSET * (mz / tips.size() - leader.z());
		lobes = new double[this.tips.size()];
		towardX = new double[this.tips.size()];
		towardZ = new double[this.tips.size()];
		double widest = 0;
		for (int i = 0; i < this.tips.size(); i++) {
			Tip tip = this.tips.get(i);
			double out = distance(tip.x(), tip.z());
			if (out > 0) {
				towardX[i] = (tip.x() - cx) / out;
				towardZ[i] = (tip.z() - cz) / out;
			}
			lobes[i] = out + tip.reach();
			widest = Math.max(widest, lobes[i]);
		}
		bay = round ? 0 : BAY;
		// The crown hangs from just over its highest tip down to its proportion's depth, no lower than the lowest
		// limb end and the floor.
		top = highest + COVER;
		int layers = Math.max(MIN_LAYERS, (int) Math.round(p.proportion() * 2 * widest));
		bottom = round ? floor : Math.max(floor, Math.min(top - layers + 1, lowest - 1));
		rises = new double[this.tips.size()];
		for (int i = 0; i < this.tips.size(); i++) {
			Tip tip = this.tips.get(i);
			if (round) {
				continue;
			}
			rises[i] = tip == leader ? 0 : Rng.of(seed, "lobe", tip.branch().hashCode()).range(LOBE_UP);
			while (!inside(tip.x(), tip.y() + COVER, tip.z()) && rises[i] < MOST_RISE) {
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

	/**
	 * The crown as clumps: its body, as wide as the outline is square to the widest lobe, and a lobe around each place
	 * it covers.
	 */
	List<TreeProportions.Clump> clumps() {
		List<TreeProportions.Clump> clumps = new ArrayList<>();
		clumps.add(new TreeProportions.Clump(cx, (bottom + top) / 2.0, cz, (1 - bay) * max(lobes)));
		for (Tip tip : tips) {
			clumps.add(new TreeProportions.Clump(tip.x(), tip.y(), tip.z(), tip.reach()));
		}
		return clumps;
	}

	/** The highest the crown reaches over the places it covers. */
	int highest() {
		int highest = bottom;
		for (int i = 0; i < tips.size(); i++) {
			Tip tip = tips.get(i);
			int y = top + (int) Math.ceil(rises[i]);
			while (y > highest && !inside(tip.x(), y, tip.z())) {
				y--;
			}
			highest = Math.max(highest, y);
		}
		return highest;
	}

	/** The crown's leaves, outermost first missing by roughness and, for a crown of low fusion, in clumps. */
	List<Leaf> leaves() {
		int reach = (int) Math.ceil(max(lobes)) + 1;
		int above = (int) Math.ceil(max(rises));
		int minX = (int) Math.floor(cx) - reach;
		int minZ = (int) Math.floor(cz) - reach;
		int width = (int) Math.ceil(cx) + reach - minX + 1;
		int depth = (int) Math.ceil(cz) + reach - minZ + 1;
		int layers = top + above - bottom + 1;
		// How far inside the envelope each cell lies, column by column, since a column shares its outline and rise.
		double[] margins = new double[width * depth * (layers + SHELL)];
		double[] rise = new double[width * depth];
		boolean[] slot = new boolean[width * depth];
		boolean[] lining = new boolean[width * depth];
		double[] flat = new double[layers + SHELL];
		for (int layer = 0; layer < flat.length; layer++) {
			flat[layer] = envelope(bottom + layer, 0);
		}
		for (int column = 0; column < width * depth; column++) {
			int x = minX + column / depth;
			int z = minZ + column % depth;
			rise[column] = rise(x, z);
			slot[column] = inSlot(x, z);
			lining[column] = !slot[column] && (inSlot(x - 1, z) || inSlot(x + 1, z) || inSlot(x, z - 1)
					|| inSlot(x, z + 1));
			double outline = outline(x, z);
			double distance = distance(x, z);
			for (int layer = 0; layer < flat.length; layer++) {
				double envelope = rise[column] == 0 ? flat[layer] : envelope(bottom + layer, rise[column]);
				double radius = outline * envelope;
				if (round && bottom + layer <= tips.getLast().y()) {
					// However slim it is, a round crown covers the leader on every side.
					radius = Math.max(1, radius);
				}
				margins[layer * width * depth + column] = radius - distance;
			}
		}

		boolean[] masses = p.under() == null ? new boolean[margins.length]
				: masses(margins, minX, minZ, width, depth, layers);
		double gaps = (1 - p.fusion()) * GAPS;
		List<Leaf> leaves = new ArrayList<>();
		for (int layer = 0; layer < layers; layer++) {
			int y = bottom + layer;
			for (int column = 0; column < width * depth; column++) {
				int cell = layer * width * depth + column;
				double margin = margins[cell];
				// The crown is hollow, but a cleft is lined with leaves, so that it shows neither the hollow nor the trunk.
				boolean hollow = !round && margin >= SHELL && margins[cell + SHELL * width * depth] >= 0
						&& !(lining[column] && belowRoof(y, rise[column]));
				if (!(margin >= 0) || hollow) {
					if (masses[cell]) {
						int x = minX + column / depth;
						int z = minZ + column % depth;
						leaves.add(new Leaf(x, y, z, nearest(x, y, z)));
					}
					continue;
				}
				int x = minX + column / depth;
				int z = minZ + column % depth;
				if (!covers(x, y, z)) {
					if (slot[column] && belowRoof(y, rise[column])) {
						continue;
					}
					boolean outermost = margin < 1 || !(margins[cell + width * depth] >= 0);
					if (outermost && Rng.of(seed, "leaf", x, y, z).nextDouble() < p.roughness() * RAGGED) {
						continue;
					}
					if (gaps > 0 && Rng.of(seed, "gap", Math.floorDiv(x, 2), Math.floorDiv(y, 2),
							Math.floorDiv(z, 2)).nextDouble() < gaps) {
						continue;
					}
				}
				leaves.add(new Leaf(x, y, z, nearest(x, y, z)));
			}
		}
		return leaves;
	}

	/**
	 * The cells of the leaf masses under the shell, on the grid of {@link #leaves}: one around each living limb's end,
	 * so that no limb ends bare, and others by chance, from the species' own right under the shell down to none at its
	 * depth below it.
	 */
	private boolean[] masses(double[] margins, int minX, int minZ, int width, int depth, int layers) {
		int floor = width * depth;
		boolean[] masses = new boolean[margins.length];
		for (Tip tip : tips) {
			if (!tip.branch().equals(TreeGenerator.TRUNK)) {
				int x = tip.x() - minX;
				int y = tip.y() - bottom;
				int z = tip.z() - minZ;
				// A limb that ends under the lowest leaves has no cell of its own to measure from.
				double radius = y < 0 || belowShell(margins, y, x * depth + z, floor) < 1 ? WRAP_RADIUS : DEEP_WRAP_RADIUS;
				mass(masses, x, y, z, radius, width, depth, layers);
			}
		}
		for (int gx = Math.floorDiv(minX, MASS_ACROSS); gx * MASS_ACROSS < minX + width; gx++) {
			for (int gz = Math.floorDiv(minZ, MASS_ACROSS); gz * MASS_ACROSS < minZ + depth; gz++) {
				for (int gy = Math.floorDiv(bottom, MASS_UP); gy * MASS_UP < bottom + layers; gy++) {
					Rng rng = Rng.of(seed, "mass", gx, gy, gz);
					int x = gx * MASS_ACROSS + rng.range(0, MASS_ACROSS - 1) - minX;
					int y = gy * MASS_UP + rng.range(0, MASS_UP - 1) - bottom;
					int z = gz * MASS_ACROSS + rng.range(0, MASS_ACROSS - 1) - minZ;
					double radius = rng.range(MASS_RADIUS);
					double draw = rng.nextDouble();
					if (x < 0 || x >= width || z < 0 || z >= depth || y < MASS_ABOVE || y >= layers) {
						continue;
					}
					int column = x * depth + z;
					double margin = margins[y * floor + column];
					if (!(margin >= 1 && margins[(y + 1) * floor + column] >= 0)) {
						continue;
					}
					// A mass in the shell itself bulges from it.
					double near = Math.max(0, 1 - belowShell(margins, y, column, floor) / p.under().depth());
					if (draw < p.under().chance() * near * near) {
						mass(masses, x, y, z, radius, width, depth, layers);
					}
				}
			}
		}
		return masses;
	}

	/** The way from a cell to the shell in blocks, straight up or out to the side; 0 in the shell. */
	private static double belowShell(double[] margins, int y, int column, int floor) {
		int up = 0;
		while (margins[(y + up + SHELL) * floor + column] >= 0) {
			up++;
		}
		return Math.max(0, Math.min(up, margins[y * floor + column] - SHELL));
	}

	/** Marks the cells of one flattened ball of leaves, in the grid's own coordinates. */
	private static void mass(boolean[] masses, int x, int y, int z, double radius, int width, int depth, int layers) {
		int across = (int) radius;
		for (int dy = -across; dy <= across; dy++) {
			for (int dx = -across; dx <= across; dx++) {
				for (int dz = -across; dz <= across; dz++) {
					double up = dy / MASS_FLAT;
					if (dx * dx + dz * dz + up * up <= radius * radius && y + dy >= 0 && y + dy < layers && x + dx >= 0
							&& x + dx < width && z + dz >= 0 && z + dz < depth) {
						masses[((y + dy) * width + x + dx) * depth + z + dz] = true;
					}
				}
			}
		}
	}

	/** Whether a cell lies in the envelope. */
	private boolean inside(int x, int y, int z) {
		return distance(x, z) <= outline(x, z) * envelope(y, rise(x, z));
	}

	/**
	 * The crown's radius at a height, as a share of its outline, by the envelope curve; NaN above the crown's top,
	 * which stands {@code rise} higher, and below its bottom.
	 */
	private double envelope(int y, double rise) {
		double h = (y - bottom - rise) / Math.max(1, top - bottom);
		return y < bottom || h > 1 ? Double.NaN : p.envelope().at(StrictMath.pow(Math.max(0, h), stretch));
	}

	private double distance(double x, double z) {
		return Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
	}

	/** The outline's radius toward a cell: largest toward a limb end, sinking into a bay between limb ends. */
	private double outline(double x, double z) {
		double distance = distance(x, z);
		double ux = distance > 0 ? (x - cx) / distance : 1;
		double uz = distance > 0 ? (z - cz) / distance : 0;
		double radius = 0;
		for (int i = 0; i < lobes.length; i++) {
			boolean centred = towardX[i] == 0 && towardZ[i] == 0;
			double facing = centred ? 1 : ux * towardX[i] + uz * towardZ[i];
			radius = Math.max(radius, lobes[i] * (1 - bay * (1 - facing)));
		}
		return radius;
	}

	/** How far the top rises at a column: most over a limb end, nothing beyond its reach. */
	private double rise(int x, int z) {
		double rise = 0;
		for (int i = 0; i < rises.length; i++) {
			Tip tip = tips.get(i);
			double dx = x - tip.x();
			double dz = z - tip.z();
			double reach = Math.max(1, tip.reach());
			rise = Math.max(rise, rises[i] * (1 - (dx * dx + dz * dz) / (reach * reach)));
		}
		return rise;
	}

	/** Whether a column lies in a cleft's slot, out from where it starts. */
	private boolean inSlot(int x, int z) {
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

	/** Whether a height is below the closed top over the clefts, in a column where the crown's top rises. */
	private boolean belowRoof(int y, double rise) {
		return y - bottom - rise <= CLEFT_TOP * (top - bottom);
	}

	/** Whether a cell lies within a few blocks of a cleft, where the cleft and the thinning after it cut leaves off. */
	boolean nearCleft(int x, int y, int z) {
		for (int nx = x - NEAR_CLEFT; nx <= x + NEAR_CLEFT; nx++) {
			for (int nz = z - NEAR_CLEFT; nz <= z + NEAR_CLEFT; nz++) {
				if (inSlot(nx, nz) && belowRoof(y - NEAR_CLEFT, rise(nx, nz))) {
					return true;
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
