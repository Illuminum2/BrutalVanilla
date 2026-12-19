package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Broadleaf trees: a trunk of logs up to a leader height, with tiers of limbs anchored to trunk heights from the
 * base. Each limb walks out from a trunk face along a fixed path that levels out as it goes and may fork once; one
 * leaf crown ({@link BroadleafCrown}) covers the leader's top and every living limb's end. A limb's path depends only on the seed and its
 * tier, and grows longer with age, so an older tree keeps the trunk and every surviving limb; limbs below the rising
 * clearance are shed.
 */
final class BroadleafGenerator {
	/** The golden angle: limb tiers turn by it so the limbs spread around the trunk. */
	private static final double GOLDEN = TreeGenerator.TAU * (1 - 1 / 1.618033988749895);
	/** How far a tier strays from the golden turn, and a limb from its slot, in slots. */
	private static final double JITTER = 0.12;
	/** Blocks a limb's walk advances per step. */
	private static final double STEP = 0.5;
	/** The age resolution at which a limb's longest past length is found. */
	private static final double AGE_STEP = 0.05;
	/** A fork's length as a share of the limb past the fork. */
	private static final double FORK_LENGTH = 0.8;
	/** The limb past a fork turns away from it by this share of the fork's angle. */
	private static final double FORK_TURN = 0.35;
	/** A dead limb is one of the main limbs this many tiers above the lowest living one. */
	private static final int DEAD_TIERS = 2;
	/** The fewest limbs from the trunk a tree has when it loses one, so that the crown does not shrink to a side. */
	private static final int DEAD_FEWEST_LIMBS = 4;
	/** How far above the top log a limb may rise: no limb stands out above the crown. */
	private static final int LOBE_RISE = 1;
	/** Once a crown is high enough to walk under, its leaves keep the species' gap above the lowest limbs. */
	private static final int WALK_HEIGHT = 3;
	/** The highest clearance as a share of the leader's height, so that a short old tree keeps a crown. */
	private static final double MAX_CLEARANCE = 0.8;
	/** The fewest layers of leaves left at and below the top log once the gap is kept. */
	private static final int GAP_LAYERS = 2;
	/** The age from which a crown has clefts between its lobes; a younger crown is one compact ball. */
	private static final double CLEFT_AGE = 0.5;
	/** Fewest face neighbours a leaf block needs: lone leaves read as noise. */
	private static final int LEAF_NEIGHBOURS = 2;

	private BroadleafGenerator() {
	}

	static GeneratedObject generate(Definition definition, BroadleafParameters p, GenerationRequest request,
			double age) {
		Tree tree = new Tree(p, request.seed(), p.clearance().get(stand(p, request)));
		return tree.build(definition, request, age);
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(BroadleafParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a broadleaf tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, BroadleafParameters.OPEN);
		if (!p.clearance().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.clearance().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}

	/** One seed's tree: its proportions by age, independent of the age asked for. */
	private static final class Tree {
		final BroadleafParameters p;
		final long seed;
		final Curve clearanceCurve;
		final double heightScale;
		final double radiusScale;
		final double leaderScale;
		final double leanX;
		final double leanZ;
		/** The height the lean starts from: the old tree's clearance, so a trunk's step hides in the crown. */
		final int leanFrom;

		Tree(BroadleafParameters p, long seed, Curve clearanceCurve) {
			this.p = p;
			this.seed = seed;
			this.clearanceCurve = clearanceCurve;
			Rng proportions = Rng.of(seed, "proportions");
			heightScale = proportions.range(1 - p.heightSpread(), 1 + p.heightSpread());
			radiusScale = proportions.range(0.88, 1.1);
			leaderScale = proportions.range(0.9, 1.1);
			Rng lean = Rng.of(seed, "lean");
			double direction = lean.nextDouble() * TreeGenerator.TAU;
			double slope = lean.nextDouble() * p.lean();
			leanX = slope * StrictMath.cos(direction);
			leanZ = slope * StrictMath.sin(direction);
			leanFrom = clearance(1);
		}

		int height(double age) {
			return (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		}

		double radius(double age) {
			return p.radius().at(age) * radiusScale;
		}

		int clearance(double age) {
			return clearance(age, top(age));
		}

		/** The clearance at an age where {@link #top} is {@code top}: a short tree's crown starts lower. */
		private int clearance(double age, int top) {
			return (int) Math.min(Math.round(clearanceCurve.at(age)), Math.round(top * MAX_CLEARANCE));
		}

		/** The top log: the highest the leader reached at any age so far, so the trunk never shrinks. */
		int top(double age) {
			int top = 0;
			for (double a : agesUpTo(age)) {
				top = Math.max(top, leader(a));
			}
			return top;
		}

		/** How high the leader reaches at an age, apart from younger ages. */
		private int leader(double age) {
			int height = height(age);
			int leader = (int) Math.round(height * Math.min(1, p.leader().at(age) * leaderScale)) - 1;
			return Math.clamp(leader, 0, Math.max(0, height - 2));
		}

		int trunkX(int y) {
			return (int) Math.round(leanX * Math.max(0, y - leanFrom));
		}

		int trunkZ(int y) {
			return (int) Math.round(leanZ * Math.max(0, y - leanFrom));
		}

		/**
		 * A limb's length at the last of the {@code stages}: its reach of the local crown radius, never less than it was at a younger
		 * age, so a limb only grows.
		 */
		double limbLength(int y, double reach, List<Stage> stages) {
			double length = 0;
			for (Stage stage : stages) {
				if (y > stage.top) {
					continue;
				}
				double crown = Math.clamp((double) (y - stage.clearance)
						/ Math.max(1, stage.height - stage.clearance), 0, 1);
				length = Math.max(length, reach * stage.radius * p.profile().at(crown));
			}
			return length;
		}

		/** The tree's proportions at every age step up to {@code age}. */
		private List<Stage> stages(double age) {
			List<Stage> stages = new ArrayList<>();
			int top = 0;
			for (double a : agesUpTo(age)) {
				top = Math.max(top, leader(a));
				stages.add(new Stage(height(a), radius(a), clearance(a, top), top));
			}
			return stages;
		}

		GeneratedObject build(Definition definition, GenerationRequest request, double age) {
			Geometry geometry = new Geometry();
			String leaves = definition.role("leaves");
			int height = height(age);
			if (height <= 1) {
				int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
				return result(request, geometry, List.of(new Branch(TreeGenerator.TRUNK, null, List.of(shoot))),
						List.of(shoot), 0);
			}
			int top = top(age);
			int clearance = clearance(age);
			String surface = definition.role("surface");

			List<Integer> trunk = new ArrayList<>();
			int px = 0;
			int pz = 0;
			for (int y = 0; y <= top; y++) {
				int x = trunkX(y);
				int z = trunkZ(y);
				// A lean steps sideways through face-connected logs.
				if (x != px || z != pz) {
					addTo(trunk, geometry.add(px, y, pz, definition.role("trunk"), Orientation.Y, TreeGenerator.TRUNK,
							surface));
					if (x != px && z != pz) {
						addTo(trunk, geometry.add(x, y, pz, definition.role("trunk"), Orientation.Y,
								TreeGenerator.TRUNK, surface));
					}
				}
				addTo(trunk, geometry.add(x, y, z, definition.role("trunk"), Orientation.Y, TreeGenerator.TRUNK,
						surface));
				px = x;
				pz = z;
			}
			if (age >= p.flareAge()) {
				addFlare(definition, geometry, trunk, surface);
			}

			List<Limb> limbs = limbs(age, top, clearance);
			// The gap never squeezes the crown below its fewest layers on a short tree.
			int floor = clearance >= WALK_HEIGHT ? Math.max(clearance, Math.min(clearance + p.gap(), top - GAP_LAYERS))
					: clearance;
			Limb dead = age >= p.deadAge() ? deadLimb(limbs, floor) : null;
			for (Limb limb : limbs) {
				// A dead limb is bare weathered wood; its fork has broken off and keeps only its ID.
				limb.bare = dead != null && (limb == dead || limb.parentLimb == dead);
				if (limb.parentLimb == dead && dead != null) {
					continue;
				}
				String role = definition.role(limb.bare ? "exposed" : "branch");
				for (Cell cell : limb == dead ? stub(dead) : limb.cells) {
					addTo(limb.blocks, geometry.add(cell.x, cell.y, cell.z, role, cell.axis, limb.id,
							limb.bare ? role : surface));
				}
			}

			// One crown around the leader's top and the living limbs' ends.
			double leafRadius = p.leafRadius().at(age);
			List<BroadleafCrown.Tip> tips = new ArrayList<>();
			for (Limb limb : limbs) {
				if (!limb.bare && !limb.cells.isEmpty()) {
					Cell tip = limb.cells.getLast();
					tips.add(new BroadleafCrown.Tip(tip.x, tip.y, tip.z, limb.id, leafRadius * limb.massScale));
				}
			}
			BroadleafCrown crown = new BroadleafCrown(p, seed, tips,
					new BroadleafCrown.Tip(trunkX(top), top, trunkZ(top), TreeGenerator.TRUNK, leafRadius), floor,
					age >= CLEFT_AGE);
			Map<String, List<Integer>> owned = new LinkedHashMap<>();
			owned.put(TreeGenerator.TRUNK, trunk);
			for (Limb limb : limbs) {
				owned.put(limb.id, limb.blocks);
			}
			LeafBox box = new LeafBox(crown.leaves(), geometry);
			box.keepSupported(dead == null ? List.of() : stub(dead));
			box.keepAttached();
			box.dropCutOff(crown);
			List<Integer> foliage = new ArrayList<>();
			for (BroadleafCrown.Leaf leaf : box.kept()) {
				int index = geometry.add(leaf.x(), leaf.y(), leaf.z(), leaves, Orientation.NONE, leaf.branch(),
						null);
				owned.get(leaf.branch()).add(index);
				foliage.add(index);
			}
			// No living log shows from straight above: one whose column is open gets a leaf on top. Flare roots lie on
			// the ground and stay as they are.
			List<Integer> living = new ArrayList<>(trunk);
			for (Limb limb : limbs) {
				if (!limb.bare) {
					living.addAll(limb.blocks);
				}
			}
			int crownHeight = geometry.measures().get("height");
			for (int i : living) {
				Block log = geometry.block(i);
				if (log.y() == 0 || !open(geometry, log.x(), log.y() + 1, log.z(), crownHeight)) {
					continue;
				}
				String branch = geometry.branch(i);
				int index = geometry.add(log.x(), log.y() + 1, log.z(), leaves, Orientation.NONE, branch, null);
				owned.get(branch).add(index);
				foliage.add(index);
			}

			List<Branch> branches = new ArrayList<>();
			branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));
			for (Limb limb : limbs) {
				branches.add(new Branch(limb.id, limb.parent, List.copyOf(limb.blocks)));
			}
			return result(request, geometry, branches, foliage, clearance);
		}

		/**
		 * What is left of a dead limb: a straight stub of a few logs out from the trunk face it grew from. Its
		 * crooked outer part has broken off.
		 */
		private List<Cell> stub(Limb dead) {
			Cell base = dead.cells.getFirst();
			int dx = base.x - trunkX(base.y);
			int dz = base.z - trunkZ(base.y);
			int length = Rng.of(seed, "stub").range(p.stub());
			List<Cell> cells = new ArrayList<>();
			for (int i = 0; i < length; i++) {
				cells.add(new Cell(base.x + i * dx, base.y, base.z + i * dz, dx != 0 ? Orientation.X : Orientation.Z));
			}
			return cells;
		}

		/** Root flares on a few sides of the base, drawn once per seed. */
		private void addFlare(Definition definition, Geometry geometry, List<Integer> trunk, String surface) {
			Rng rng = Rng.of(seed, "flare");
			int roots = rng.range(p.flareRoots());
			List<Face> faces = new ArrayList<>(List.of(Face.HORIZONTAL));
			for (int i = 0; i < roots; i++) {
				Face face = faces.remove(rng.range(0, faces.size() - 1));
				addTo(trunk, geometry.add(face.dx, 0, face.dz, definition.role("root"),
						face.dx != 0 ? Orientation.X : Orientation.Z, TreeGenerator.TRUNK, surface));
			}
		}

		/** The limbs alive at {@code age}, tier by tier from the lowest, each fork after its limb. */
		private List<Limb> limbs(double age, int top, int clearance) {
			List<Limb> limbs = new ArrayList<>();
			double rotation = Rng.of(seed, "rotation").nextDouble() * TreeGenerator.TAU;
			int finalClearance = clearance(1);
			int finalTop = Math.max(finalClearance + 1, top(1));
			// Limbs level out just above the old tree's top log; the old tree's figure keeps a limb's path the same at
			// every age.
			double ceiling = top(1) + LOBE_RISE;
			List<Stage> stages = stages(age);
			int y = p.lowest();
			int index = 0;
			for (int tier = 0; y <= top; tier++) {
				Rng tierRng = Rng.of(seed, "tier", tier);
				int count = tierRng.range(p.perTier());
				int spacing = tierRng.range(p.tierSpacing());
				if (y >= clearance) {
					// Where the limb sits in the old tree's crown sets how steeply it rises, for good.
					double crown = Math.clamp((double) (y - finalClearance) / (finalTop - finalClearance), 0, 1);
					List<Face> free = new ArrayList<>(List.of(Face.HORIZONTAL));
					for (int slot = 0; slot < count; slot++) {
						Rng rng = Rng.of(seed, "limb", tier, slot);
						// Each limb turns a golden angle on from the one before, so no limb stands over another.
						double theta = rotation + (index + slot + rng.range(-JITTER, JITTER)) * GOLDEN;
						double rise = p.rise().min() + (p.rise().max() - p.rise().min()) * crown
								+ rng.range(-p.riseJitter(), p.riseJitter());
						double length = limbLength(y, rng.range(p.reach()), stages);
						double splitAt = rng.range(p.splitAt());
						double splitAngle = StrictMath.toRadians(rng.range(p.splitAngle()))
								* (rng.chance(0.5) ? 1 : -1);
						double massScale = rng.range(0.85, 1.15);
						Face face = nearest(free, theta);
						if (length < 1 || face == null) {
							continue;
						}
						free.remove(face);
						String id = "b" + tier + "." + slot;
						Walker walker = new Walker(trunkX(y) + face.dx, y, trunkZ(y) + face.dz, theta,
								StrictMath.toRadians(Math.clamp(rise, 0, 80)), StrictMath.toRadians(p.bend()), ceiling);
						walker.to(Math.min(length, splitAt));
						Limb limb = new Limb(id, TreeGenerator.TRUNK, null, tier, slot, walker.cells, massScale);
						limbs.add(limb);
						if (length > splitAt) {
							Walker fork = walker.fork(theta + splitAngle);
							walker.theta -= splitAngle * FORK_TURN;
							walker.to(length);
							fork.to(splitAt + (length - splitAt) * FORK_LENGTH);
							if (!fork.cells.isEmpty()) {
								limbs.add(new Limb(id + ".1", id, limb, tier, slot, fork.cells, massScale));
							}
						}
					}
				}
				y += spacing;
				index += count;
			}
			return limbs;
		}

		/** The face nearest in angle to {@code theta} among those left, or null if none. */
		private static Face nearest(List<Face> faces, double theta) {
			Face nearest = null;
			double best = Double.MAX_VALUE;
			for (Face face : faces) {
				double gap = TreeGenerator.angleBetween(StrictMath.atan2(face.dz, face.dx), theta);
				if (gap < best) {
					nearest = face;
					best = gap;
				}
			}
			return nearest;
		}

		/** The limb an old tree has lost, if the seed gives it one and the crown has limbs to spare. */
		private Limb deadLimb(List<Limb> limbs, int floor) {
			long main = limbs.stream().filter(limb -> limb.parentLimb == null).count();
			if (main < DEAD_FEWEST_LIMBS || !Rng.of(seed, "dead").chance(p.deadChance())) {
				return null;
			}
			// A low limb, in the shade of the crown above it, leaving the trunk below the crown.
			int lowestTier = limbs.stream().mapToInt(limb -> limb.tier).min().orElse(0);
			Limb dead = null;
			double best = -1;
			for (Limb limb : limbs) {
				if (limb.parentLimb != null || limb.tier > lowestTier + DEAD_TIERS || limb.cells.getFirst().y >= floor) {
					continue;
				}
				double draw = Rng.of(seed, "dead", limb.tier, limb.slot).nextDouble();
				if (draw > best) {
					dead = limb;
					best = draw;
				}
			}
			return dead;
		}

		/** Whether nothing stands in the column at or above {@code y}, up to the object's height. */
		private static boolean open(Geometry geometry, int x, int y, int z, int height) {
			for (int above = y; above <= height; above++) {
				if (geometry.occupied(x, above, z)) {
					return false;
				}
			}
			return true;
		}

		private static GeneratedObject result(GenerationRequest request, Geometry geometry, List<Branch> branches,
				List<Integer> foliage, int clearance) {
			Map<String, Integer> measures = geometry.measures();
			measures.put("clearance", clearance);
			return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream()
					.sorted().toList()), geometry.attachments(), null, Geometry.frozen(measures));
		}

		/** Ages from 0 in steps up to {@code age}, ending with {@code age} itself. */
		private static List<Double> agesUpTo(double age) {
			List<Double> ages = new ArrayList<>();
			for (int k = 0; k * AGE_STEP < age; k++) {
				ages.add(k * AGE_STEP);
			}
			ages.add(age);
			return ages;
		}
	}

	private static void addTo(List<Integer> blocks, int index) {
		if (index >= 0) {
			blocks.add(index);
		}
	}

	/** A tree's proportions at one age; {@code top} is its highest log, reached then or before. */
	private record Stage(int height, double radius, int clearance, int top) {
	}

	/** A limb or a limb's fork: its path, and its blocks as they are placed. */
	private static final class Limb {
		final String id;
		final String parent;
		final Limb parentLimb;
		final int tier;
		final int slot;
		final List<Cell> cells;
		final double massScale;
		final List<Integer> blocks = new ArrayList<>();
		boolean bare;

		Limb(String id, String parent, Limb parentLimb, int tier, int slot, List<Cell> cells, double massScale) {
			this.id = id;
			this.parent = parent;
			this.parentLimb = parentLimb;
			this.tier = tier;
			this.slot = slot;
			this.cells = cells;
			this.massScale = massScale;
		}
	}

	private record Cell(int x, int y, int z, Orientation axis) {
	}

	/**
	 * The leaves a crown would place, on a grid with the wood among them, so that their neighbours are found fast;
	 * each step takes some away.
	 */
	private static final class LeafBox {
		private static final int EMPTY = 0;
		private static final int WOOD = -1;

		private final List<BroadleafCrown.Leaf> leaves = new ArrayList<>();
		private final boolean[] kept;
		/** Per cell {@link #EMPTY}, {@link #WOOD} or a leaf's number plus one; the outermost layer is empty or wood. */
		private final int[] cells;
		/** Each leaf's cell. */
		private final int[] at;
		/** The step from a cell to its neighbour at each face. */
		private final int[] steps = new int[Face.values().length];
		private int minX = Integer.MAX_VALUE;
		private int minY = Integer.MAX_VALUE;
		private int minZ = Integer.MAX_VALUE;
		private int maxX = Integer.MIN_VALUE;
		private int maxY = Integer.MIN_VALUE;
		private int maxZ = Integer.MIN_VALUE;
		private final int depth;
		private final int layer;

		LeafBox(List<BroadleafCrown.Leaf> crown, Geometry geometry) {
			for (BroadleafCrown.Leaf leaf : crown) {
				if (geometry.occupied(leaf.x(), leaf.y(), leaf.z())) {
					continue;
				}
				leaves.add(leaf);
				minX = Math.min(minX, leaf.x() - 1);
				minY = Math.min(minY, leaf.y() - 1);
				minZ = Math.min(minZ, leaf.z() - 1);
				maxX = Math.max(maxX, leaf.x() + 1);
				maxY = Math.max(maxY, leaf.y() + 1);
				maxZ = Math.max(maxZ, leaf.z() + 1);
			}
			kept = new boolean[leaves.size()];
			at = new int[leaves.size()];
			depth = leaves.isEmpty() ? 0 : maxZ - minZ + 1;
			layer = leaves.isEmpty() ? 0 : depth * (maxX - minX + 1);
			cells = new int[leaves.isEmpty() ? 0 : layer * (maxY - minY + 1)];
			for (Face face : Face.values()) {
				steps[face.ordinal()] = face.dy * layer + face.dx * depth + face.dz;
			}
			for (int i = 0; i < geometry.size(); i++) {
				Block wood = geometry.block(i);
				if (contains(wood.x(), wood.y(), wood.z())) {
					cells[cell(wood.x(), wood.y(), wood.z())] = WOOD;
				}
			}
			for (int i = 0; i < at.length; i++) {
				BroadleafCrown.Leaf leaf = leaves.get(i);
				at[i] = cell(leaf.x(), leaf.y(), leaf.z());
				cells[at[i]] = i + 1;
			}
		}

		private boolean contains(int x, int y, int z) {
			return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
		}

		private int cell(int x, int y, int z) {
			return (y - minY) * layer + (x - minX) * depth + z - minZ;
		}

		/** Keeps the leaves with enough neighbours, and none on a dead stub, which stays bare. */
		void keepSupported(List<Cell> stub) {
			for (int i = 0; i < at.length; i++) {
				int count = 0;
				for (int step : steps) {
					count += cells[at[i] + step] == EMPTY ? 0 : 1;
				}
				kept[i] = count >= LEAF_NEIGHBOURS;
			}
			for (Cell log : stub) {
				if (contains(log.x, log.y + 1, log.z) && cells[cell(log.x, log.y + 1, log.z)] > EMPTY) {
					kept[cells[cell(log.x, log.y + 1, log.z)] - 1] = false;
				}
			}
		}

		/** Keeps the leaves that touch the wood, directly or through other kept leaves. */
		void keepAttached() {
			boolean[] reached = new boolean[at.length];
			int[] queue = new int[at.length];
			int count = 0;
			for (int i = 0; i < at.length; i++) {
				for (int step : steps) {
					if (kept[i] && !reached[i] && cells[at[i] + step] == WOOD) {
						reached[i] = true;
						queue[count++] = i;
					}
				}
			}
			spread(queue, 0, count, reached);
			System.arraycopy(reached, 0, kept, 0, kept.length);
		}

		/** Drops the pieces a cleft cut off from the crown's main mass, which is the largest piece. */
		void dropCutOff(BroadleafCrown crown) {
			boolean[] seen = new boolean[at.length];
			// The pieces one after the other, each from its start to the next one's.
			int[] order = new int[at.length];
			List<Integer> starts = new ArrayList<>();
			int count = 0;
			for (int i = 0; i < at.length; i++) {
				if (kept[i] && !seen[i]) {
					starts.add(count);
					seen[i] = true;
					order[count] = i;
					count = spread(order, count, count + 1, seen);
				}
			}
			starts.add(count);
			int main = 0;
			for (int piece = 1; piece + 1 < starts.size(); piece++) {
				if (starts.get(piece + 1) - starts.get(piece) > starts.get(main + 1) - starts.get(main)) {
					main = piece;
				}
			}
			for (int piece = 0; piece + 1 < starts.size(); piece++) {
				int[] members = Arrays.copyOfRange(order, starts.get(piece), starts.get(piece + 1));
				if (piece != main && Arrays.stream(members).mapToObj(leaves::get)
						.anyMatch(leaf -> crown.nearCleft(leaf.x(), leaf.y(), leaf.z()))) {
					for (int member : members) {
						kept[member] = false;
					}
				}
			}
		}

		/**
		 * Spreads through touching kept leaves from those in {@code queue} between {@code from} and {@code count},
		 * appending and marking each leaf met; returns the new count.
		 */
		private int spread(int[] queue, int from, int count, boolean[] met) {
			int end = count;
			for (int next = from; next < end; next++) {
				for (int step : steps) {
					int leaf = cells[at[queue[next]] + step] - 1;
					if (leaf >= 0 && kept[leaf] && !met[leaf]) {
						met[leaf] = true;
						queue[end++] = leaf;
					}
				}
			}
			return end;
		}

		/** The leaves still there, in the crown's order. */
		List<BroadleafCrown.Leaf> kept() {
			List<BroadleafCrown.Leaf> left = new ArrayList<>();
			for (int i = 0; i < kept.length; i++) {
				if (kept[i]) {
					left.add(leaves.get(i));
				}
			}
			return left;
		}
	}

	/**
	 * Walks a limb out in half-block steps from a trunk face, levelling out by {@code bend} per block and flat at
	 * the ceiling, and lays a face-connected path of log cells. The path depends only on where it starts and its angles, so a longer walk
	 * extends a shorter one.
	 */
	private static final class Walker {
		double x;
		double y;
		double z;
		double theta;
		double phi;
		double length;
		final double bend;
		final double ceiling;
		int cx;
		int cy;
		int cz;
		final List<Cell> cells;

		Walker(int x, int y, int z, double theta, double phi, double bend, double ceiling) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.theta = theta;
			this.phi = phi;
			this.bend = bend;
			this.ceiling = ceiling;
			this.cx = x;
			this.cy = y;
			this.cz = z;
			this.length = 1;
			this.cells = new ArrayList<>(List.of(new Cell(x, y, z, axis())));
		}

		private Walker(Walker from, double theta) {
			x = from.x;
			y = from.y;
			z = from.z;
			this.theta = theta;
			phi = from.phi;
			length = from.length;
			bend = from.bend;
			ceiling = from.ceiling;
			cx = from.cx;
			cy = from.cy;
			cz = from.cz;
			cells = new ArrayList<>();
		}

		/** A walker leaving this one's position in direction {@code theta}, with no cells yet. */
		Walker fork(double theta) {
			return new Walker(this, theta);
		}

		/** Walks on until the limb is {@code length} long. */
		void to(double target) {
			while (length + STEP <= target + 1e-9) {
				if (y + STEP * StrictMath.sin(phi) > ceiling) {
					phi = 0;
				}
				double level = StrictMath.cos(phi);
				x += STEP * level * StrictMath.cos(theta);
				y += STEP * StrictMath.sin(phi);
				z += STEP * level * StrictMath.sin(theta);
				length += STEP;
				phi = Math.max(0, phi - bend * STEP);
				connect((int) Math.round(x), (int) Math.round(y), (int) Math.round(z));
			}
		}

		/** Steps to the cell one axis at a time, the axis furthest off first. */
		private void connect(int nx, int ny, int nz) {
			while (cx != nx || cy != ny || cz != nz) {
				int ax = Math.abs(nx - cx);
				int ay = Math.abs(ny - cy);
				int az = Math.abs(nz - cz);
				if (ax >= ay && ax >= az) {
					cx += Integer.signum(nx - cx);
				} else if (az >= ay) {
					cz += Integer.signum(nz - cz);
				} else {
					cy += Integer.signum(ny - cy);
				}
				cells.add(new Cell(cx, cy, cz, axis()));
			}
		}

		/** The log axis along the limb's present direction. */
		private Orientation axis() {
			if (phi > Math.PI / 4) {
				return Orientation.Y;
			}
			return Math.abs(StrictMath.cos(theta)) >= Math.abs(StrictMath.sin(theta)) ? Orientation.X : Orientation.Z;
		}
	}
}
