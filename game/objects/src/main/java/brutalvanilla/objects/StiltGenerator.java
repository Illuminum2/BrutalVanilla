package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;

/**
 * Stilt trees ({@code tree}, {@code stilt}): a short, crooked trunk raised on arching roots, with limbs that end in
 * leaf clumps. The trunk starts {@code base} blocks above the ground; roots leave it in generations, each later one
 * higher up and further out, and come down to the ground and into the bed. A buttressed species fills the space
 * under its roots instead. Limbs {@code b<i>} are anchored to heights from the trunk's base, roots
 * {@code r<generation>.<root>} appear at an age drawn once per seed, so an older tree keeps the trunk, every root and
 * every limb; limbs below the shed line keep their ID with no blocks.
 */
final class StiltGenerator {
	/** The turn between successive limbs or roots, which puts each new one into the widest gap. */
	private static final double GOLDEN = TreeGenerator.TAU * (2 - (1 + StrictMath.sqrt(5)) / 2);
	/** How far a limb strays from its golden-angle direction, in radians. */
	private static final double LIMB_JITTER = 0.35;
	/** How far a root strays from its golden-angle direction, in radians. */
	private static final double ROOT_JITTER = 0.25;
	/** How far a root turns sideways along its length, in radians. */
	private static final double ROOT_BEND = 0.4;
	/** How often a crook steps towards the tree's lean rather than any side. */
	private static final double LEAN_STEP = 0.65;
	/** The leaf clump's underside, as a share of its radius. */
	private static final double UNDERSIDE = 0.6;
	/** The share of a clump's radius from which its rim may be ragged. */
	private static final double SOLID = 0.5;
	/** The stands a request may name; the tree is the same in each. */
	private static final List<String> STANDS = List.of(ConiferParameters.OPEN, "sheltered_stand");
	/** Path samples per block of a path's extent. */
	private static final int SAMPLES = 6;

	private StiltGenerator() {
	}

	static GeneratedObject generate(Definition definition, StiltParameters p, GenerationRequest request,
			double age) {
		checkEnvironment(request);
		long seed = request.seed();
		Rng proportions = Rng.of(seed, "proportions");
		double radius = p.radius().at(age) * proportions.range(0.9, 1.1);
		double heightScale = proportions.range(0.9, 1.1);
		int base = Rng.of(seed, "base").range(p.base());
		int crown = (int) Math.ceil(p.padHeight());
		int height = Math.max(base + 2, (int) Math.round(p.height().at(age) * heightScale));
		int trunkTop = Math.max(base, height - 1 - crown);
		double lean = Rng.of(seed, "lean").nextDouble() * TreeGenerator.TAU;

		Tree tree = new Tree(definition, seed);
		List<int[]> column = tree.trunk(p, base, trunkTop, lean);
		tree.roots(p, age, base, trunkTop, column);
		List<Pad> pads = new ArrayList<>();
		int[] top = column.getLast();
		pads.add(new Pad(TreeGenerator.TRUNK, top[0], trunkTop, top[1], p.padRadius().at(age)));
		tree.limbs(p, age, radius, base, trunkTop, height, lean, column, pads);
		tree.leaves(p, age, height, pads);

		Map<String, Integer> measures = tree.geometry.measures();
		measures.put("rise", base);
		return new GeneratedObject(request, tree.geometry.blocks(), tree.structure(), tree.geometry.attachments(),
				null, Geometry.frozen(measures));
	}

	/**
	 * A stilt tree takes the conifer's {@code stand} key so tools can ask every tree alike, but grows the same in
	 * either stand.
	 */
	private static void checkEnvironment(GenerationRequest request) {
		for (Map.Entry<String, String> entry : request.environment().entrySet()) {
			if (!entry.getKey().equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a stilt tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", entry.getKey()));
			}
			if (!STANDS.contains(entry.getValue())) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + entry.getValue()
						+ "; stands: " + STANDS, Fields.at("environment", TreeGenerator.STAND));
			}
		}
	}

	/** A leaf clump around a point, carried by a branch. */
	private record Pad(String branch, int x, int y, int z, double radius) {
	}

	/** The tree as it is built: its blocks, and each branch's blocks in the order the branches were made. */
	private static final class Tree {
		final Geometry geometry = new Geometry();
		final Definition definition;
		final long seed;
		final Map<String, List<Integer>> branches = new LinkedHashMap<>();
		final List<Integer> foliage = new ArrayList<>();

		Tree(Definition definition, long seed) {
			this.definition = definition;
			this.seed = seed;
			branches.put(TreeGenerator.TRUNK, new ArrayList<>());
		}

		/**
		 * The trunk from its base up; a crook steps one block sideways, mostly towards the lean, along a lying log.
		 * Each crook is drawn for its height alone, so a taller tree keeps the trunk below.
		 *
		 * @return the position {x, z} of the upright log at each height from the base
		 */
		List<int[]> trunk(StiltParameters p, int base, int trunkTop, double lean) {
			Face leanFace = nearest(lean);
			List<int[]> column = new ArrayList<>();
			int x = 0;
			int z = 0;
			for (int y = base; y <= trunkTop; y++) {
				column.add(new int[] {x, z});
				add(x, y, z, "trunk", Orientation.Y, TreeGenerator.TRUNK);
				Rng rng = Rng.of(seed, "crook", y);
				if (y > base && y < trunkTop && rng.chance(p.crook())) {
					Face face = rng.chance(LEAN_STEP) ? leanFace : Face.HORIZONTAL[rng.range(0, 3)];
					int nx = x + face.dx;
					int nz = z + face.dz;
					if (Math.abs(nx) <= p.wander() && Math.abs(nz) <= p.wander()) {
						add(nx, y, nz, "trunk", face.dx != 0 ? Orientation.X : Orientation.Z, TreeGenerator.TRUNK);
						x = nx;
						z = nz;
					}
				}
			}
			return column;
		}

		/**
		 * Each root leaves the trunk at its height, arches out and down to the ground at its spread and goes on into
		 * the bed. A root that has appeared but whose height the trunk has not reached yet shows nothing.
		 */
		void roots(StiltParameters p, double age, int base, int trunkTop, List<int[]> column) {
			double angle0 = Rng.of(seed, "roots").nextDouble() * TreeGenerator.TAU;
			int n = 0;
			for (int k = 0; k < p.generations().size(); k++) {
				StiltParameters.RootGeneration generation = p.generations().get(k);
				int count = Rng.of(seed, "generation", k).range(generation.count());
				for (int j = 0; j < count; j++, n++) {
					Rng rng = Rng.of(seed, "root", k, j);
					double appear = rng.range(generation.age());
					int emerge = base + rng.range(generation.emerge());
					double spread = rng.range(generation.spread());
					double angle = angle0 + n * GOLDEN + rng.range(-ROOT_JITTER, ROOT_JITTER);
					double bend = rng.range(-ROOT_BEND, ROOT_BEND);
					if (age < appear) {
						continue;
					}
					String id = "r" + k + "." + j;
					branches.put(id, new ArrayList<>());
					if (emerge > trunkTop) {
						continue;
					}
					int[] start = column.get(emerge - base);
					int[] foot = path(id, "root", new int[] {start[0], emerge, start[1]}, t -> {
						double a = angle + bend * t;
						return new double[] {start[0] + StrictMath.cos(a) * spread * t,
								emerge * (1 - StrictMath.pow(t, p.arch())), start[1] + StrictMath.sin(a) * spread * t};
					}, spread + emerge);
					for (int down = 1; down <= p.rootDepth(); down++) {
						add(foot[0], -down, foot[2], "root", Orientation.Y, id);
					}
					if (p.buttress()) {
						buttress(id);
					}
				}
			}
		}

		/** Fills the space under a root's blocks down to the ground. */
		private void buttress(String id) {
			for (int index : List.copyOf(branches.get(id))) {
				Block block = geometry.block(index);
				for (int y = block.y() - 1; y >= 0; y--) {
					add(block.x(), y, block.z(), "root", Orientation.Y, id);
				}
			}
		}

		/**
		 * Limbs from the lowest up, one per height, turning by the golden angle. A limb rises as it reaches out and
		 * levels off, or sinks at its tip by the droop; its clump sits at the tip.
		 */
		void limbs(StiltParameters p, double age, double radius, int base, int trunkTop, int height, double lean,
				List<int[]> column, List<Pad> pads) {
			double rotation = Rng.of(seed, "limbs").nextDouble() * TreeGenerator.TAU;
			double shed = base + p.shed().at(age) * (trunkTop - base);
			double padRadius = p.padRadius().at(age);
			int y = base + Rng.of(seed, "first limb").range(p.firstLimb());
			for (int i = 0; y < trunkTop; i++) {
				Rng rng = Rng.of(seed, "limb", i);
				int spacing = rng.range(p.limbSpacing());
				double angle = rotation + i * GOLDEN + rng.range(-LIMB_JITTER, LIMB_JITTER);
				double reach = rng.range(p.limbReach()) * (1 + p.asymmetry() * StrictMath.cos(angle - lean));
				double tipY = rng.range(p.limbTip()) * height;
				double padScale = rng.range(0.8, 1.15);
				String id = "b" + i;
				branches.put(id, new ArrayList<>());
				double length = reach * radius * p.profile().at((double) (y - base) / Math.max(1, trunkTop - base));
				if (y >= shed && length >= 1) {
					int[] start = column.get(y - base);
					int y0 = y;
					double gain = Math.clamp(tipY - y0, 0, height - 2 - y0);
					int[] tip = path(id, "branch", new int[] {start[0], y0, start[1]}, t -> {
						double out = length * t;
						return new double[] {start[0] + StrictMath.cos(angle) * out,
								y0 + gain * (1 - (1 - t) * (1 - t)) - p.droop() * t * t * t,
								start[1] + StrictMath.sin(angle) * out};
					}, length + gain + p.droop());
					pads.add(new Pad(id, tip[0], tip[1], tip[2], padRadius * padScale));
				}
				y += spacing;
			}
		}

		/**
		 * Clumps are flattened domes over their branch with a narrower underside and, where the species hangs, a
		 * ragged rim below; a cell belongs to the first clump that reaches it. Only cells joined to wood through other
		 * leaves are kept, so nothing floats.
		 */
		void leaves(StiltParameters p, double age, int height, List<Pad> pads) {
			double hang = p.hang().at(age);
			double tall = p.padHeight() + 0.5;
			Map<Long, String> owner = new LinkedHashMap<>();
			Map<Long, int[]> cells = new LinkedHashMap<>();
			for (Pad pad : pads) {
				int reach = (int) Math.ceil(pad.radius);
				for (int dy = -1 - (int) Math.ceil(hang); dy <= Math.ceil(p.padHeight()); dy++) {
					for (int dx = -reach; dx <= reach; dx++) {
						for (int dz = -reach; dz <= reach; dz++) {
							int x = pad.x + dx;
							int y = pad.y + dy;
							int z = pad.z + dz;
							double out = StrictMath.sqrt(dx * dx + dz * dz) / Math.max(0.5, pad.radius);
							double extent;
							if (dy >= 0) {
								extent = StrictMath.sqrt(out * out + (dy / tall) * (dy / tall));
							} else if (dy == -1 && out <= UNDERSIDE) {
								extent = out / UNDERSIDE;
							} else if (-1 - dy < hang && out > UNDERSIDE && out <= 1) {
								extent = out;
							} else {
								continue;
							}
							if (extent > 1 || y < 0 || y >= height || geometry.occupied(x, y, z)) {
								continue;
							}
							double rim = (extent - SOLID) / (1 - SOLID);
							if (rim > 0 && Rng.of(seed, "leaf", x, y, z).chance(p.ragged() * rim)) {
								continue;
							}
							long key = Geometry.key(x, y, z);
							owner.putIfAbsent(key, pad.branch);
							cells.putIfAbsent(key, new int[] {x, y, z});
						}
					}
				}
			}
			ArrayDeque<int[]> open = new ArrayDeque<>();
			Set<Long> kept = new LinkedHashSet<>();
			for (Map.Entry<Long, int[]> cell : cells.entrySet()) {
				int[] c = cell.getValue();
				for (Face face : Face.values()) {
					if (geometry.occupied(c[0] + face.dx, c[1] + face.dy, c[2] + face.dz)) {
						kept.add(cell.getKey());
						open.add(c);
						break;
					}
				}
			}
			while (!open.isEmpty()) {
				int[] c = open.poll();
				for (Face face : Face.values()) {
					long next = Geometry.key(c[0] + face.dx, c[1] + face.dy, c[2] + face.dz);
					if (cells.containsKey(next) && kept.add(next)) {
						open.add(cells.get(next));
					}
				}
			}
			String role = definition.role("leaves");
			for (Map.Entry<Long, int[]> cell : cells.entrySet()) {
				if (kept.contains(cell.getKey())) {
					int[] c = cell.getValue();
					String branch = owner.get(cell.getKey());
					int index = geometry.add(c[0], c[1], c[2], role, Orientation.NONE, branch, null);
					branches.get(branch).add(index);
					foliage.add(index);
				}
			}
		}

		/**
		 * Wood along a curve from the block {@code from}, sampled finely and joined face to face. Each step goes along
		 * one axis: sideways first on the way down, so a root bows outwards, and upwards first on the way up, so a
		 * limb climbs before it levels. Taken positions are passed through.
		 *
		 * @param extent the curve's rough length in blocks, which sets the sampling
		 * @return the last position reached
		 */
		private int[] path(String branch, String slot, int[] from, DoubleFunction<double[]> curve, double extent) {
			int[] at = from.clone();
			int samples = (int) Math.ceil(extent * SAMPLES) + 1;
			for (int s = 1; s <= samples; s++) {
				double[] point = curve.apply((double) s / samples);
				int[] target = {(int) Math.round(point[0]), (int) Math.round(point[1]), (int) Math.round(point[2])};
				while (at[0] != target[0] || at[1] != target[1] || at[2] != target[2]) {
					int dx = target[0] - at[0];
					int dy = target[1] - at[1];
					int dz = target[2] - at[2];
					Orientation axis;
					if (dy > 0 || (dy < 0 && dx == 0 && dz == 0)) {
						at[1] += Integer.signum(dy);
						axis = Orientation.Y;
					} else if (Math.abs(dx) >= Math.abs(dz) && dx != 0) {
						at[0] += Integer.signum(dx);
						axis = Orientation.X;
					} else if (dz != 0) {
						at[2] += Integer.signum(dz);
						axis = Orientation.Z;
					} else {
						at[1] += Integer.signum(dy);
						axis = Orientation.Y;
					}
					add(at[0], at[1], at[2], slot, axis, branch);
				}
			}
			return at;
		}

		/** Adds a wood block of a slot; below the ground it offers no surface. */
		private void add(int x, int y, int z, String slot, Orientation orientation, String branch) {
			String surface = y < 0 ? null : definition.role(slot.equals("trunk") ? "surface" : slot);
			int index = geometry.add(x, y, z, definition.role(slot), orientation, branch, surface);
			if (index >= 0) {
				branches.get(branch).add(index);
			}
		}

		TreeStructure structure() {
			List<Branch> list = new ArrayList<>();
			for (Map.Entry<String, List<Integer>> branch : branches.entrySet()) {
				String parent = branch.getKey().equals(TreeGenerator.TRUNK) ? null : TreeGenerator.TRUNK;
				list.add(new Branch(branch.getKey(), parent, List.copyOf(branch.getValue())));
			}
			return new TreeStructure(list, foliage.stream().sorted().toList());
		}

		private static Face nearest(double angle) {
			Face best = Face.EAST;
			for (Face face : Face.HORIZONTAL) {
				if (TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), angle)
						< TreeGenerator.angleBetween(StrictMath.atan2(best.dz, best.dx), angle)) {
					best = face;
				}
			}
			return best;
		}
	}
}
