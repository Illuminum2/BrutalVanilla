package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Rainforest trees ({@code tree}, {@code rainforest}): a tall bare bole under a high, flat crown. Limb tiers are
 * anchored to trunk heights from the base and drawn once per seed and tier, like the conifer's; the crown base rises
 * with age, so the old tree has shed its lowest limbs. Each limb climbs out from the trunk, flattens at an elbow and
 * ends near the crown top; long limbs may fork. The leaf pads at the limb tips, the elbows of long limbs and the trunk
 * top fuse into one canopy, deep where they overlap and thin at a ragged rim. From the middle of its life a root
 * collar rings the trunk and swells into a foot, its fins growing out of it; old trees can have a 2x2 trunk up into
 * the crown, the limbs leaving from it, and a few a 3x3 foot under a wider crown.
 */
final class RainforestGenerator {
	/** How far a pad's leaves reach, as a share of its radius, so that neighbouring pads fuse. */
	private static final double FUSE = 1.5;
	/** The pads' summed weight at the canopy's rim and where it is at its full depth. */
	private static final double EDGE = 0.12;
	private static final double FULL = 0.7;
	/** How near the middle of a thick trunk's top the canopy has no holes, in blocks. */
	private static final double CLOSED = 2;
	/** How many blocks the canopy's top rises over its pads where it is at its full depth. */
	private static final double LIFT = 1;
	/** The chance a canopy column rises one block above its neighbours. */
	private static final double BUMP = 0.15;
	/** How near the rim a column must be to hang lower (see {@code foliage.hang}). */
	private static final double HANG_FILL = 0.25;

	private RainforestGenerator() {
	}

	static GeneratedObject generate(Definition definition, RainforestParameters p, GenerationRequest request,
			double age) {
		RainforestProportions tree = new RainforestProportions(p, request, age);
		Builder b = new Builder(definition, request.seed(), tree);
		if (tree.sapling()) {
			return b.sapling(request);
		}
		b.trunk();
		b.roots();
		List<Limb> limbs = tree.limbs().stream().map(Limb::new).toList();
		for (Limb limb : limbs) {
			b.limbStart(limb);
		}
		for (Limb limb : limbs) {
			b.limbWood(limb);
		}
		List<Pad> pads = new ArrayList<>();
		if (tree.top >= 0) {
			pads.add(new Pad(tree.trunkPad(), TreeGenerator.TRUNK, b.trunkBlocks));
		}
		for (Limb limb : limbs) {
			pads.addAll(limb.pads());
		}
		b.canopy(pads, p);
		b.cover(limbs);
		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(b.trunkBlocks)));
		branches.addAll(b.roots);
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id, TreeGenerator.TRUNK, List.copyOf(limb.blocks)));
		}

		Map<String, Integer> measures = b.geometry.measures();
		measures.put("crown_base", tree.crownBase());
		return new GeneratedObject(request, b.geometry.blocks(), new TreeStructure(branches, b.foliage.stream()
				.sorted().toList()), b.geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** A main limb's blocks as they are placed. */
	private static final class Limb {
		final RainforestProportions.Limb path;
		final String id;
		final List<Integer> blocks = new ArrayList<>();
		/** Its first log, null if it does not show or has no room beside the trunk. */
		RainforestProportions.@Nullable Point start;

		Limb(RainforestProportions.Limb path) {
			this.path = path;
			id = "b" + path.tier() + "." + path.slot();
		}

		List<Pad> pads() {
			return start == null ? List.of() : path.pads().stream().map(pad -> new Pad(pad, id, blocks)).toList();
		}
	}

	/** A leaf pad and the branch whose leaves it holds. */
	private record Pad(RainforestProportions.Pad shape, String branch, List<Integer> blocks) {
	}

	/** A canopy cell before it is placed, with the pad that holds it. */
	private record Cell(int x, int y, int z, Pad pad) {
	}

	/** Places the blocks of one tree. */
	private static final class Builder {
		final Geometry geometry = new Geometry();
		final List<Integer> trunkBlocks = new ArrayList<>();
		final List<Integer> foliage = new ArrayList<>();
		final List<Branch> roots = new ArrayList<>();
		private final Definition definition;
		private final long seed;
		private final RainforestProportions tree;

		Builder(Definition definition, long seed, RainforestProportions tree) {
			this.definition = definition;
			this.seed = seed;
			this.tree = tree;
		}

		/**
		 * A sapling: a bare stem of one or two logs carrying a tuft of leaves, a plus on the stem's top and a cap, so
		 * every leaf touches the stem or another leaf by a face.
		 */
		GeneratedObject sapling(GenerationRequest request) {
			int stem = tree.crownBase();
			for (int y = 0; y < stem; y++) {
				log(TreeGenerator.TRUNK, 0, y, 0, Orientation.Y, trunkBlocks);
			}
			leaf(TreeGenerator.TRUNK, 0, stem, 0, trunkBlocks);
			for (Face face : Face.HORIZONTAL) {
				leaf(TreeGenerator.TRUNK, face.dx, stem, face.dz, trunkBlocks);
			}
			leaf(TreeGenerator.TRUNK, 0, stem + 1, 0, trunkBlocks);
			Map<String, Integer> measures = geometry.measures();
			measures.put("crown_base", stem);
			return new GeneratedObject(request, geometry.blocks(), new TreeStructure(
					List.of(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunkBlocks))), foliage.stream().sorted()
							.toList()), geometry.attachments(), null, Geometry.frozen(measures));
		}

		void trunk() {
			if (tree.top < 0) {
				// A shoot: leaves only.
				for (int y = 0; y < tree.height; y++) {
					leaf(TreeGenerator.TRUNK, 0, y, 0, trunkBlocks);
				}
				return;
			}
			for (int y = 0; y <= tree.top; y++) {
				int[] lean = tree.trunkAt(y);
				int[] leanBelow = tree.trunkAt(y - 1);
				for (int[] cell : tree.trunkCells(y)) {
					int bx = cell[0] - lean[0] + leanBelow[0];
					int bz = cell[1] - lean[1] + leanBelow[1];
					if (y > 0 && (cell[0] != bx || cell[1] != bz)) {
						// A lean step: the log above the old cell, then sideways one axis at a time.
						log(TreeGenerator.TRUNK, bx, y, bz, Orientation.Y, trunkBlocks);
						log(TreeGenerator.TRUNK, cell[0], y, bz, Orientation.Y, trunkBlocks);
					}
					log(TreeGenerator.TRUNK, cell[0], y, cell[1], Orientation.Y, trunkBlocks);
				}
			}
		}

		/** The root foot, with a branch for the collar and one for each fin. */
		void roots() {
			RainforestProportions.RootFoot foot = tree.roots();
			if (foot == null) {
				return;
			}
			List<Integer> collar = new ArrayList<>();
			List<List<Integer>> fins = new ArrayList<>();
			for (int i = 0; i < foot.fins().size(); i++) {
				fins.add(new ArrayList<>());
			}
			for (RainforestProportions.Root root : foot.columns()) {
				boolean inCollar = root.fin() == RainforestProportions.Root.COLLAR;
				Orientation axis = inCollar ? Orientation.Y
						: foot.fins().get(root.fin()).dx != 0 ? Orientation.X : Orientation.Z;
				String branch = inCollar ? "collar" : "root" + root.fin();
				for (int y = 0; y < root.height(); y++) {
					log(branch, root.column().x(), y, root.column().z(), axis, inCollar ? collar : fins.get(root.fin()),
							definition.role("root"));
				}
			}
			roots.add(new Branch("collar", TreeGenerator.TRUNK, List.copyOf(collar)));
			for (int i = 0; i < fins.size(); i++) {
				roots.add(new Branch("root" + i, TreeGenerator.TRUNK, List.copyOf(fins.get(i))));
			}
		}

		/**
		 * A limb's first log. It leaves the trunk sideways at the tier's height whatever the limb's slope, and every
		 * limb's is placed before any path, so a limb keeps its start as the crown above it rises (until the trunk
		 * thickens).
		 */
		void limbStart(Limb limb) {
			RainforestProportions.Limb path = limb.path;
			if (!path.shows()) {
				return;
			}
			double ux = StrictMath.cos(path.angle());
			double uz = StrictMath.sin(path.angle());
			// The free cell beside the trunk furthest along the limb's direction; a lean step or another limb may
			// have taken some. Boxed in, the limb keeps its ID and shows nothing.
			int[] first = null;
			double best = Double.NEGATIVE_INFINITY;
			for (int[] cell : tree.trunkCells(path.y())) {
				for (Face face : Face.HORIZONTAL) {
					int x = cell[0] + face.dx;
					int z = cell[1] + face.dz;
					double along = (x + 0.5 - path.origin().x()) * ux + (z + 0.5 - path.origin().z()) * uz;
					if (!geometry.occupied(x, path.y(), z) && along > best) {
						best = along;
						first = new int[] {x, z, face.dx};
					}
				}
			}
			if (first != null) {
				limb.start = new RainforestProportions.Point(first[0] + 0.5, path.y() + 0.5, first[1] + 0.5);
				log(limb.id, first[0], path.y(), first[1], first[2] != 0 ? Orientation.X : Orientation.Z, limb.blocks,
						definition.role("branch"));
			}
		}

		/** A limb's logs: up and out to the elbow, then flatter to the tip, and from the elbow to a fork's tip. */
		void limbWood(Limb limb) {
			if (limb.start == null) {
				return;
			}
			RainforestProportions.Limb path = limb.path;
			segment(limb, limb.start, path.elbow());
			if (path.thick()) {
				segment(limb, above(limb.start), above(path.elbow()));
			}
			segment(limb, path.elbow(), path.tip());
			if (path.forkTip() != null) {
				segment(limb, path.elbow(), path.forkTip());
			}
		}

		private static RainforestProportions.Point above(RainforestProportions.Point point) {
			return new RainforestProportions.Point(point.x(), point.y() + 1, point.z());
		}

		private void segment(Limb limb, RainforestProportions.Point from, RainforestProportions.Point to) {
			double dx = Math.abs(to.x() - from.x());
			double dy = Math.abs(to.y() - from.y());
			double dz = Math.abs(to.z() - from.z());
			Orientation axis = dy >= Math.max(dx, dz) ? Orientation.Y : dx >= dz ? Orientation.X : Orientation.Z;
			for (int[] c : line(from.x(), from.y(), from.z(), to.x(), to.y(), to.z())) {
				log(limb.id, c[0], c[1], c[2], axis, limb.blocks, definition.role("branch"));
			}
		}

		/** Whether a canopy column has no column beside it. */
		private static boolean alone(Pad[][] owners, int i, int k) {
			for (Face face : Face.HORIZONTAL) {
				int ni = i + face.dx;
				int nk = k + face.dz;
				if (ni >= 0 && ni < owners.length && nk >= 0 && nk < owners[ni].length && owners[ni][nk] != null) {
					return false;
				}
			}
			return true;
		}

		/**
		 * The crown's leaves: the pads fuse into one canopy. Each column under the pads is as deep as they overlap
		 * there, thick in the middle and one leaf at the rim; its top follows the pads' heights and domes where they
		 * overlap. The rim is ragged and hangs a block or two in places, and the thick of it has a few holes. Only
		 * the shell is placed, and the leaves around the wood inside it, so the canopy is hollow. Every choice is
		 * made by position, so the canopy keeps its outline as it grows.
		 */
		void canopy(List<Pad> pads, RainforestParameters p) {
			int minX = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE;
			int minZ = Integer.MAX_VALUE;
			int maxZ = Integer.MIN_VALUE;
			for (Pad held : pads) {
				RainforestProportions.Pad pad = held.shape();
				int reach = (int) Math.ceil(pad.radius() * FUSE);
				minX = Math.min(minX, (int) Math.floor(pad.x()) - reach);
				maxX = Math.max(maxX, (int) Math.floor(pad.x()) + reach);
				minZ = Math.min(minZ, (int) Math.floor(pad.z()) - reach);
				maxZ = Math.max(maxZ, (int) Math.floor(pad.z()) + reach);
			}
			int width = maxX - minX + 1;
			int depth = maxZ - minZ + 1;
			int[][] tops = new int[width][depth];
			int[][] bottoms = new int[width][depth];
			Pad[][] owners = new Pad[width][depth];
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					double weight = 0;
					double height = 0;
					double best = 0;
					Pad owner = null;
					for (Pad pad : pads) {
						double share = 1 - pad.shape().from(x, z) / (pad.shape().radius() * FUSE);
						if (share <= 0) {
							continue;
						}
						double w = share * share;
						weight += w;
						height += w * pad.shape().y();
						if (w > best) {
							best = w;
							owner = pad;
						}
					}
					Rng rng = Rng.of(seed, "canopy", x, z);
					if (owner == null || weight < EDGE * (1 + rng.range(-p.ragged(), p.ragged()))) {
						continue;
					}
					double fill = Math.clamp((weight - EDGE) / (FULL - EDGE), 0.0, 1.0);
					// No hole opens over a thick trunk, whose shoulder would show.
					if (fill >= 1 && rng.chance(p.holes()) && (tree.thickTop < 0
							|| pads.getFirst().shape().from(x, z) > CLOSED)) {
						continue;
					}
					// The column always takes in its pads' level, where their wood ends.
					int level = (int) Math.floor(height / weight);
					int top = (int) Math.floor(height / weight + LIFT * fill) + (rng.chance(BUMP) ? 1 : 0);
					int bottom = Math.min(level, top + 1 - (int) Math.max(1, Math.round(p.depth() * fill * fill)));
					if (fill < HANG_FILL && rng.chance(p.hang())) {
						bottom -= rng.chance(0.5) ? 2 : 1;
					}
					tops[x - minX][z - minZ] = top;
					bottoms[x - minX][z - minZ] = bottom;
					owners[x - minX][z - minZ] = owner;
				}
			}
			List<Cell> cells = new ArrayList<>();
			Set<Long> volume = new HashSet<>();
			for (int i = 0; i < width; i++) {
				for (int k = 0; k < depth; k++) {
					// A column that the ragged rim cut off is left out.
					if (owners[i][k] == null || alone(owners, i, k)) {
						continue;
					}
					// Down to the top of each lower neighbour, so the columns meet face to face at a step. A crown
					// that does not hang has no column reaching more than a block below all its neighbours.
					int bottom = bottoms[i][k];
					if (p.hang() == 0) {
						int lowest = Integer.MAX_VALUE;
						for (Face face : Face.HORIZONTAL) {
							int ni = i + face.dx;
							int nk = k + face.dz;
							if (ni >= 0 && ni < width && nk >= 0 && nk < depth && owners[ni][nk] != null) {
								lowest = Math.min(lowest, bottoms[ni][nk]);
							}
						}
						if (lowest != Integer.MAX_VALUE) {
							bottom = Math.max(bottom, Math.min(lowest - 1, tops[i][k]));
						}
					}
					for (Face face : Face.HORIZONTAL) {
						int ni = i + face.dx;
						int nk = k + face.dz;
						if (ni >= 0 && ni < width && nk >= 0 && nk < depth && owners[ni][nk] != null) {
							bottom = Math.min(bottom, tops[ni][nk]);
						}
					}
					for (int y = Math.max(bottom, tree.floor); y <= tops[i][k]; y++) {
						cells.add(new Cell(minX + i, y, minZ + k, owners[i][k]));
						volume.add(Geometry.key(minX + i, y, minZ + k));
					}
				}
			}
			List<Cell> shell = new ArrayList<>();
			for (Cell cell : cells) {
				if (onShell(cell, volume)) {
					shell.add(cell);
				}
			}
			for (Cell cell : shell) {
				leaf(cell.pad().branch(), cell.x(), cell.y(), cell.z(), cell.pad().blocks());
			}
		}

		/** Whether a canopy cell shows: it touches the outside by a face or an edge, or touches wood by a face. */
		private boolean onShell(Cell cell, Set<Long> volume) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						int steps = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
						if (steps == 3) {
							continue;
						}
						int x = cell.x() + dx;
						int y = cell.y() + dy;
						int z = cell.z() + dz;
						if (!volume.contains(Geometry.key(x, y, z)) || steps == 1 && geometry.occupied(x, y, z)) {
							return true;
						}
					}
				}
			}
			return false;
		}

		/** A leaf over every trunk or branch log with no leaf above it, so no bare wood shows from above. */
		void cover(List<Limb> limbs) {
			Map<Long, Integer> highestLeaf = new HashMap<>();
			for (Block block : geometry.blocks()) {
				if (block.role().equals(definition.role("leaves"))) {
					highestLeaf.merge(Geometry.key(block.x(), 0, block.z()), block.y(), Math::max);
				}
			}
			coverWood(TreeGenerator.TRUNK, trunkBlocks, highestLeaf);
			for (Limb limb : limbs) {
				coverWood(limb.id, limb.blocks, highestLeaf);
			}
		}

		private void coverWood(String branch, List<Integer> blocks, Map<Long, Integer> highestLeaf) {
			for (int index : List.copyOf(blocks)) {
				Block block = geometry.blocks().get(index);
				if ((block.role().equals(definition.role("branch")) || block.role().equals(definition.role("trunk")))
						&& highestLeaf.getOrDefault(Geometry.key(block.x(), 0, block.z()), Integer.MIN_VALUE)
								< block.y()) {
					int y = block.y() + 1;
					while (geometry.occupied(block.x(), y, block.z())) {
						y++;
					}
					leaf(branch, block.x(), y, block.z(), blocks);
					highestLeaf.put(Geometry.key(block.x(), 0, block.z()), y);
				}
			}
		}

		private void leaf(String branch, int x, int y, int z, List<Integer> blocks) {
			int index = geometry.add(x, y, z, definition.role("leaves"), Orientation.NONE, branch, null);
			if (index >= 0) {
				blocks.add(index);
				foliage.add(index);
			}
		}

		private void log(String branch, int x, int y, int z, Orientation axis, List<Integer> blocks) {
			log(branch, x, y, z, axis, blocks, definition.role("trunk"));
		}

		private void log(String branch, int x, int y, int z, Orientation axis, List<Integer> blocks, String role) {
			int index = geometry.add(x, y, z, role, axis, branch, definition.role("surface"));
			if (index >= 0) {
				blocks.add(index);
			}
		}
	}

	/** The cells a straight line passes through, face to face, from the cell of {@code a} to that of {@code b}. */
	static List<int[]> line(double ax, double ay, double az, double bx, double by, double bz) {
		double[] from = {ax, ay, az};
		double[] delta = {bx - ax, by - ay, bz - az};
		int[] cell = {(int) Math.floor(ax), (int) Math.floor(ay), (int) Math.floor(az)};
		int[] step = new int[3];
		double[] next = new double[3];
		double[] across = new double[3];
		for (int i = 0; i < 3; i++) {
			step[i] = delta[i] > 0 ? 1 : -1;
			across[i] = delta[i] == 0 ? Double.POSITIVE_INFINITY : 1 / Math.abs(delta[i]);
			double toEdge = delta[i] > 0 ? cell[i] + 1 - from[i] : from[i] - cell[i];
			next[i] = delta[i] == 0 ? Double.POSITIVE_INFINITY : toEdge * across[i];
		}
		List<int[]> cells = new ArrayList<>();
		cells.add(cell.clone());
		while (true) {
			int axis = next[0] <= next[1] && next[0] <= next[2] ? 0 : next[2] <= next[1] ? 2 : 1;
			if (next[axis] > 1) {
				return cells;
			}
			cell[axis] += step[axis];
			next[axis] += across[axis];
			cells.add(cell.clone());
		}
	}
}
