package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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
	private static final double ROOT_BEND = 0.2;
	/** The smallest turn between two roots, in radians. */
	private static final double ROOT_GAP = TreeGenerator.TAU / 10;
	/** How often a crook steps towards the tree's lean rather than any side. */
	private static final double LEAN_STEP = 0.65;
	/** The shortest limb in radii of its clump, so the clump stands apart from the one over the trunk. */
	private static final double APART = 2;
	/** How far the second leader of a forked trunk reaches out, as a share of the crown's radius. */
	private static final double FORK_REACH = 0.6;
	/** The share of a clump's radius inside which no leaf is left out. */
	private static final double SOLID = 0.6;
	/** How much less often a leaf is left out on the crown's upper side than on its underside. */
	private static final double UPPER_RAGGED = 0.3;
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
		int crown = (int) Math.ceil(p.padHeight() + p.lift() - 0.5);
		int height = Math.max(base + 2, (int) Math.round(p.height().at(age) * heightScale));
		int trunkTop = Math.max(base, height - 1 - crown);
		int highestRoot = base;
		for (StiltParameters.RootGeneration generation : p.generations()) {
			highestRoot = Math.max(highestRoot, base + generation.emerge().max());
		}
		double lean = Rng.of(seed, "lean").nextDouble() * TreeGenerator.TAU;

		Tree tree = new Tree(definition, seed);
		List<int[]> column = tree.trunk(p, base, trunkTop, Math.max(trunkTop, highestRoot), lean);
		tree.roots(p, age, base, trunkTop, column);
		double padRadius = p.padRadius().at(age);
		int[] top = column.get(trunkTop - base);
		List<Pad> pads = new ArrayList<>();
		pads.add(new Pad(TreeGenerator.TRUNK, top[0], trunkTop + p.lift(), top[1],
				Math.max(padRadius, p.crown() * radius)));
		tree.fork(p, radius, padRadius, base, trunkTop, lean, column, pads);
		tree.limbs(p, age, radius, base, trunkTop, height, lean, column, pads);
		tree.leaves(p, pads);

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

	/** A leaf clump around a point, carried by a branch; its height is the clump's centre. */
	private record Pad(String branch, int x, double y, int z, double radius) {
	}

	/** A root as drawn for a seed, before it is checked against the roots that came before it. */
	private record Root(String id, int order, double appear, int emerge, double spread, double angle, double bend) {
	}

	/** One wood block of a path, lying along the axis of the step that reached it. */
	private record Step(int x, int y, int z, Orientation axis) {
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
		 * Each crook is drawn for its height alone, so a taller tree keeps the trunk below. The column is followed
		 * up to {@code limit} without wood above the trunk's top, so roots can be laid out before the trunk reaches
		 * their height.
		 *
		 * @return the position {x, z} of the upright log at each height from the base
		 */
		List<int[]> trunk(StiltParameters p, int base, int trunkTop, int limit, double lean) {
			Face leanFace = nearest(lean);
			List<int[]> column = new ArrayList<>();
			int x = 0;
			int z = 0;
			for (int y = base; y <= limit; y++) {
				column.add(new int[] {x, z});
				if (y <= trunkTop) {
					add(x, y, z, "trunk", Orientation.Y, TreeGenerator.TRUNK);
				}
				Rng rng = Rng.of(seed, "crook", y);
				if (y > base && rng.chance(p.crook())) {
					Face face = rng.chance(LEAN_STEP) ? leanFace : Face.HORIZONTAL[rng.range(0, 3)];
					int nx = x + face.dx;
					int nz = z + face.dz;
					if (Math.abs(nx) <= p.wander() && Math.abs(nz) <= p.wander()) {
						if (y < trunkTop) {
							add(nx, y, nz, "trunk", face.dx != 0 ? Orientation.X : Orientation.Z,
									TreeGenerator.TRUNK);
						}
						x = nx;
						z = nz;
					}
				}
			}
			return column;
		}

		/**
		 * Each root leaves the trunk at its height, arches out and down to the ground at its spread and goes on into
		 * the bed. Roots are taken in the order they appear; one that would turn too close to an earlier root or lie
		 * against it away from the trunk is never grown, so the roots stay single arches with air between them. A
		 * root that has appeared but whose height the trunk has not reached yet shows nothing.
		 */
		void roots(StiltParameters p, double age, int base, int trunkTop, List<int[]> column) {
			double angle0 = Rng.of(seed, "roots").nextDouble() * TreeGenerator.TAU;
			List<Root> drawn = new ArrayList<>();
			for (int k = 0, n = 0; k < p.generations().size(); k++) {
				StiltParameters.RootGeneration generation = p.generations().get(k);
				int count = Rng.of(seed, "generation", k).range(generation.count());
				for (int j = 0; j < count; j++, n++) {
					Rng rng = Rng.of(seed, "root", k, j);
					double appear = rng.range(generation.age());
					int emerge = base + rng.range(generation.emerge());
					double spread = rng.range(generation.spread());
					double angle = angle0 + n * GOLDEN + rng.range(-ROOT_JITTER, ROOT_JITTER);
					double bend = rng.range(-ROOT_BEND, ROOT_BEND);
					drawn.add(new Root("r" + k + "." + j, n, appear, emerge, spread, angle, bend));
				}
			}
			drawn.sort(Comparator.comparingDouble(Root::appear).thenComparingInt(Root::order));
			List<Root> grown = new ArrayList<>();
			Set<Long> near = new HashSet<>();
			for (Root root : drawn) {
				if (root.appear() > age) {
					break;
				}
				if (grown.stream().anyMatch(other -> TreeGenerator.angleBetween(other.angle(), root.angle())
						< ROOT_GAP)) {
					continue;
				}
				int[] start = column.get(root.emerge() - base);
				List<Step> steps = trace(new int[] {start[0], root.emerge(), start[1]}, t -> {
					double a = root.angle() + root.bend() * t;
					return new double[] {start[0] + StrictMath.cos(a) * root.spread() * t,
							root.emerge() * (1 - StrictMath.pow(t, p.arch())),
							start[1] + StrictMath.sin(a) * root.spread() * t};
				}, root.spread() + root.emerge());
				Step foot = steps.getLast();
				for (int down = 1; down <= p.rootDepth(); down++) {
					steps.add(new Step(foot.x(), -down, foot.z(), Orientation.Y));
				}
				List<Step> free = steps.stream()
						.filter(s -> Math.max(Math.abs(s.x() - start[0]), Math.abs(s.z() - start[1])) > 1).toList();
				if (free.stream().anyMatch(s -> near.contains(Geometry.key(s.x(), s.y(), s.z())))) {
					continue;
				}
				grown.add(root);
				for (Step s : free) {
					for (int dx = -1; dx <= 1; dx++) {
						for (int dy = -1; dy <= 1; dy++) {
							for (int dz = -1; dz <= 1; dz++) {
								near.add(Geometry.key(s.x() + dx, s.y() + dy, s.z() + dz));
							}
						}
					}
				}
				branches.put(root.id(), new ArrayList<>());
				if (root.emerge() <= trunkTop) {
					place(root.id(), "root", steps);
					if (p.buttress()) {
						buttress(root.id());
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
		 * A forked trunk sends a second leader up and away from the lean, from a height drawn once per seed, to the
		 * trunk's top, where it carries its own clump. The fork shows once the trunk has grown past it.
		 */
		void fork(StiltParameters p, double radius, double padRadius, int base, int trunkTop, double lean, List<int[]> column,
				List<Pad> pads) {
			Rng rng = Rng.of(seed, "fork");
			if (!rng.chance(p.fork())) {
				return;
			}
			int y0 = base + rng.range(p.forkHeight());
			double angle = lean + TreeGenerator.TAU / 2 + rng.range(-LIMB_JITTER, LIMB_JITTER);
			branches.put("fork", new ArrayList<>());
			if (y0 >= trunkTop - 1) {
				return;
			}
			int[] start = column.get(y0 - base);
			double length = FORK_REACH * radius;
			int rise = trunkTop - y0;
			List<Step> steps = trace(new int[] {start[0], y0, start[1]}, t -> new double[] {
					start[0] + StrictMath.cos(angle) * length * t, y0 + rise * t,
					start[1] + StrictMath.sin(angle) * length * t}, length + rise);
			place("fork", "branch", steps);
			Step tip = steps.getLast();
			pads.add(new Pad("fork", tip.x(), tip.y() + p.lift(), tip.z(), padRadius));
		}

		/**
		 * Limbs from the lowest up, one per height, turning by the golden angle. A limb rises as it reaches out and
		 * levels off, or sinks at its tip by the droop; its clump sits on the tip, clear of the one over the trunk.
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
				double pad = padRadius * padScale;
				double length = Math.max(APART * pad,
						reach * radius * p.profile().at((double) (y - base) / Math.max(1, trunkTop - base)));
				if (y >= shed) {
					int[] start = column.get(y - base);
					int y0 = y;
					double gain = Math.clamp(tipY - y0, 0, trunkTop - y0);
					List<Step> steps = trace(new int[] {start[0], y0, start[1]}, t -> {
						double out = length * t;
						return new double[] {start[0] + StrictMath.cos(angle) * out,
								y0 + gain * (1 - (1 - t) * (1 - t)) - p.droop() * t * t * t,
								start[1] + StrictMath.sin(angle) * out};
					}, length + gain + p.droop());
					place(id, "branch", steps);
					Step tip = steps.getLast();
					pads.add(new Pad(id, tip.x(), tip.y() + p.lift(), tip.z(), pad));
				}
				y += spacing;
			}
		}

		/**
		 * The crown is the union of rounded clumps, the one over the trunk and one at each limb's tip, flattened to
		 * the species' height and made lumpy by a coarse noise. Leaves near a clump's surface are left out now and
		 * then, mostly underneath, and a few leaves hang below the underside. A leaf belongs to the clump it lies
		 * deepest in. Only leaves joined to wood through other leaves are kept, so nothing floats.
		 */
		void leaves(StiltParameters p, List<Pad> pads) {
			Map<Long, String> owner = new LinkedHashMap<>();
			Map<Long, Double> depth = new HashMap<>();
			Map<Long, int[]> cells = new LinkedHashMap<>();
			for (Pad pad : pads) {
				double tall = Math.min(pad.radius(), p.padHeight() + 0.5);
				int across = (int) Math.ceil(pad.radius() * (1 + p.lumps()));
				int up = (int) Math.ceil(tall * (1 + p.lumps()));
				for (int y = (int) Math.floor(pad.y()) - up; y <= (int) Math.ceil(pad.y()) + up; y++) {
					for (int x = pad.x() - across; x <= pad.x() + across; x++) {
						for (int z = pad.z() - across; z <= pad.z() + across; z++) {
							if (y < 0 || geometry.occupied(x, y, z)) {
								continue;
							}
							double dx = (x - pad.x()) / pad.radius();
							double dz = (z - pad.z()) / pad.radius();
							double dy = (y - pad.y()) / tall;
							double bump = 1 + p.lumps() * (2 * Rng.of(seed, "lump", Math.floorDiv(x, 2),
									Math.floorDiv(y, 2), Math.floorDiv(z, 2)).nextDouble() - 1);
							double extent = StrictMath.sqrt(dx * dx + dy * dy + dz * dz) / bump;
							if (extent > 1) {
								continue;
							}
							double rim = (extent - SOLID) / (1 - SOLID);
							double ragged = p.ragged() * rim * (y < pad.y() ? 1 : UPPER_RAGGED);
							if (rim > 0 && Rng.of(seed, "leaf", x, y, z).chance(ragged)) {
								continue;
							}
							long key = Geometry.key(x, y, z);
							if (extent < depth.getOrDefault(key, Double.MAX_VALUE)) {
								depth.put(key, extent);
								owner.put(key, pad.branch());
							}
							cells.putIfAbsent(key, new int[] {x, y, z});
						}
					}
				}
			}
			hang(p, owner, cells);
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

		/** Now and then a short strand of leaves hangs from a leaf with air below it. */
		private void hang(StiltParameters p, Map<Long, String> owner, Map<Long, int[]> cells) {
			Map<Long, int[]> strands = new LinkedHashMap<>();
			for (Map.Entry<Long, int[]> cell : cells.entrySet()) {
				int[] c = cell.getValue();
				if (cells.containsKey(Geometry.key(c[0], c[1] - 1, c[2]))) {
					continue;
				}
				Rng rng = Rng.of(seed, "hang", c[0], c[1], c[2]);
				if (!rng.chance(p.hangChance())) {
					continue;
				}
				int length = rng.range(p.hangLength());
				for (int y = c[1] - 1; y >= Math.max(0, c[1] - length); y--) {
					long key = Geometry.key(c[0], y, c[2]);
					if (geometry.occupied(c[0], y, c[2]) || cells.containsKey(key)) {
						break;
					}
					strands.putIfAbsent(key, new int[] {c[0], y, c[2]});
					owner.putIfAbsent(key, owner.get(cell.getKey()));
				}
			}
			cells.putAll(strands);
		}

		/**
		 * The blocks along a curve from the block {@code from}, sampled finely and joined face to face. Each step goes
		 * along one axis: sideways first on the way down, so a root bows outwards, and upwards first on the way up,
		 * so a limb climbs before it levels.
		 *
		 * @param extent the curve's rough length in blocks, which sets the sampling
		 */
		private static List<Step> trace(int[] from, DoubleFunction<double[]> curve, double extent) {
			List<Step> steps = new ArrayList<>();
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
					} else {
						at[2] += Integer.signum(dz);
						axis = Orientation.Z;
					}
					steps.add(new Step(at[0], at[1], at[2], axis));
				}
			}
			return steps;
		}

		/** Lays wood along steps; taken positions are passed through. */
		private void place(String branch, String slot, List<Step> steps) {
			for (Step step : steps) {
				add(step.x(), step.y(), step.z(), slot, step.axis(), branch);
			}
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
