package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
	/** Turn between successive tiers: the golden angle, so limbs spiral without lining up. */
	private static final double GOLDEN = Math.PI * (3 - 2.23606797749979);
	/** How far a tier strays from the golden turn, in radians. */
	private static final double STAGGER = 0.35;
	/** How far a limb strays from its slot's angle, in slots. */
	private static final double JITTER = 0.12;
	/** Limbs at least this long may fork or carry an elbow pad. */
	private static final double LONG = 4;
	/** The angle between a fork's tips, in radians. */
	private static final double FORK = 0.65;
	/** The radius of the pad on the trunk top as a share of the crown radius, so the limbs' pads fuse around it. */
	private static final double CORE = 0.5;
	/** A thick tree's share, which fills the gaps between its few limbs. */
	private static final double THICK_CORE = 0.65;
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
	/** No leaf hangs lower than this, so a low crown's rim stops short of the ground. */
	private static final int LOWEST_LEAF = 1;
	/** The trunk's sides in turn around the compass, for fins that point different ways. */
	private static final Face[] AROUND = {Face.NORTH, Face.EAST, Face.SOUTH, Face.WEST};
	/** How grown the root foot is when its collar closes into a ring, when the first fins show, and their size then. */
	private static final double COLLAR_RING = 0.5;
	private static final double FIN_FROM = 0.3;
	private static final double FIN_START = 0.4;
	/** How far a fin's flanks reach to either side of it, falling away one block per step. */
	private static final int FLANK = 2;
	/** How far a thick trunk reaches above the old tree's crown base, and how near the top it may come. */
	private static final int THICK_INTO_CROWN = 2;
	private static final int THICK_BELOW_TOP = 3;
	/** The last height of a giant's 3x3 foot, above which its trunk goes on 2x2. */
	private static final int GIANT_FOOT = 4;
	/** How much further a giant's limbs reach than another tree's of its age. */
	private static final double GIANT_SPREAD = 1.15;
	/** A thick tree's height as a share of a slim one's, at every age: the stoutest trees are the lower ones. */
	private static final double THICK_HEIGHT = 0.88;
	/** A thick crown's limbs: this many tiers from its crown base, with this many limbs each. */
	private static final int THICK_TIERS = 2;
	private static final int THICK_PER_TIER = 2;
	/** The size of a small and a medium foot's fins as a share of a full foot's. */
	private static final double SMALL_FOOT = 0.35;
	private static final double MEDIUM_FOOT = 0.65;
	/** How grown the root foot is when the collar's sides against the trunk rise to two high. */
	private static final double COLLAR_HIGH = 0.75;

	private RainforestGenerator() {
	}

	static GeneratedObject generate(Definition definition, RainforestParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		double depthFactor = p.stands().get(stand(p, request));
		// A seed whose trunk thickens when old is lower at every age, so its trunk keeps its logs as it grows.
		double stout = Rng.of(seed, "thick").nextDouble();
		boolean stoutSeed = p.thickFrom() != null && stout < p.thickChance();
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(1 - p.spread(), 1 + p.spread()) * (stoutSeed ? THICK_HEIGHT : 1);
		double radiusScale = proportions.range(1 - p.spread(), 1 + p.spread());
		int height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		if (age < p.saplingUntil() && height > 1) {
			return sapling(definition, request, height);
		}
		double radius = p.radius().at(age) * radiusScale;
		double grown = Math.clamp(radius / Math.max(0.5, p.radius().at(1) * radiusScale), 0.0, 1.0);
		double padRadius = p.padRadius().min() + (p.padRadius().max() - p.padRadius().min()) * grown;
		int top = height - 2;
		int crownBase = (int) Math.max(p.limbStart(), Math.round(height * (1 - p.crownDepth().at(age) * depthFactor)));
		// The canopy's underside: the crown base, or above it if the limbs show bare; their tips reach above it.
		int floor = Math.max(LOWEST_LEAF, Math.min(top, crownBase + p.bare()));
		int lowestTip = p.bare() > 0 ? floor + 1 : 0;

		// A thick trunk ends a little above the old tree's crown base, so its lowest limbs leave from it at every
		// age it is thick.
		int oldHeight = (int) Math.max(1, Math.round(p.height().at(1) * heightScale));
		int oldCrownBase = (int) Math.max(p.limbStart(),
				Math.round(oldHeight * (1 - p.crownDepth().at(1) * depthFactor)));
		boolean thick = stoutSeed && age >= p.thickFrom();
		boolean giant = thick && p.giantFrom() != null && age >= p.giantFrom() && stout < p.giantChance();
		int thickTop = thick ? Math.min(top - THICK_BELOW_TOP, oldCrownBase + THICK_INTO_CROWN) : -1;
		Builder b = new Builder(definition, seed, trunk(seed, p, top), thickTop, giant ? GIANT_FOOT : -1);
		b.trunk(top, height);
		if (p.buttresses() != null && age >= p.buttresses().fromAge()) {
			RainforestParameters.Buttresses fins = p.buttresses();
			double t = fins.fullAge() <= fins.fromAge() ? 1 : (age - fins.fromAge()) / (fins.fullAge() - fins.fromAge());
			b.roots(fins, Math.clamp(t, 0.0, 1.0), stoutSeed ? 1 : foot(seed, fins));
		}

		Rng crown = Rng.of(seed, "crown");
		double asymmetry = crown.range(p.asymmetry());
		double heavySide = crown.nextDouble() * TreeGenerator.TAU;
		double rotation = crown.nextDouble() * TreeGenerator.TAU;
		List<Limb> limbs = new ArrayList<>();
		int y = p.limbStart();
		// A thick crown has a few thick limbs from its lowest tiers; the trunk-top pad fills between them.
		int tiers = 0;
		for (int tier = 0; y < top; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int count = thick ? THICK_PER_TIER : tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			rotation += GOLDEN + tierRng.range(-STAGGER, STAGGER);
			if (y >= crownBase && (!thick || tiers++ < THICK_TIERS)) {
				double level = (double) (y - crownBase) / Math.max(1, top - crownBase);
				for (int slot = 0; slot < count; slot++) {
					Rng limbRng = Rng.of(seed, "limb", tier, slot);
					double angle = rotation + (slot + limbRng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
					double reach = radius * (giant ? GIANT_SPREAD : 1) * limbRng.range(p.reach()) * p.profile().at(level)
							* (1 + asymmetry * StrictMath.cos(angle - heavySide));
					boolean lower = limbRng.chance(0.5);
					boolean fork = limbRng.chance(p.forkChance());
					double forkSide = limbRng.chance(0.5) ? 1 : -1;
					double padJitter = limbRng.range(-0.3, 0.3);
					int tipY = Math.max(Math.max(y, lowestTip),
							top - (int) Math.round(p.dome() * reach) - (lower ? 1 : 0));
					limbs.add(new Limb("b" + tier + "." + slot, y, angle, reach, tipY,
							fork ? angle + forkSide * FORK : Double.NaN, padRadius + padJitter, thick));
				}
			}
			y += spacing;
		}

		List<Branch> branches = new ArrayList<>();
		for (Limb limb : limbs) {
			b.limbStart(limb, p);
		}
		for (Limb limb : limbs) {
			b.limbWood(limb);
		}
		List<Pad> pads = new ArrayList<>();
		if (top >= 0) {
			int[] cell = b.trunkAt(top);
			double core = radius * (thick ? THICK_CORE : CORE);
			pads.add(new Pad(cell[0] + 0.5, top + 0.5, cell[1] + 0.5, Math.max(padRadius * 0.9, core),
					TreeGenerator.TRUNK, b.trunkBlocks));
		}
		for (Limb limb : limbs) {
			pads.addAll(limb.pads(p.innerPad()));
		}
		b.canopy(pads, p, floor);
		b.cover(limbs);
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(b.trunkBlocks)));
		branches.addAll(b.roots);
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id, TreeGenerator.TRUNK, List.copyOf(limb.blocks)));
		}

		Map<String, Integer> measures = b.geometry.measures();
		measures.put("crown_base", crownBase);
		return new GeneratedObject(request, b.geometry.blocks(), new TreeStructure(branches, b.foliage.stream()
				.sorted().toList()), b.geometry.attachments(), null, Geometry.frozen(measures));
	}

	/**
	 * The size of a slim tree's root foot, drawn per seed: small, medium or full by the shares of the buttresses.
	 */
	private static double foot(long seed, RainforestParameters.Buttresses fins) {
		double draw = Rng.of(seed, "foot").nextDouble();
		return draw < fins.small() ? SMALL_FOOT : draw < fins.small() + fins.medium() ? MEDIUM_FOOT : 1;
	}

	/**
	 * A sapling: a bare stem of one or two logs carrying a tuft of leaves, a plus on the stem's top and a cap, so
	 * every leaf touches the stem or another leaf by a face.
	 */
	private static GeneratedObject sapling(Definition definition, GenerationRequest request, int height) {
		Builder b = new Builder(definition, request.seed(), new int[][] {{0, 0}}, -1, -1);
		int stem = Math.clamp(height - 2, 1, 2);
		for (int y = 0; y < stem; y++) {
			b.log(TreeGenerator.TRUNK, 0, y, 0, Orientation.Y, b.trunkBlocks);
		}
		b.leaf(TreeGenerator.TRUNK, 0, stem, 0, b.trunkBlocks);
		for (Face face : Face.HORIZONTAL) {
			b.leaf(TreeGenerator.TRUNK, face.dx, stem, face.dz, b.trunkBlocks);
		}
		b.leaf(TreeGenerator.TRUNK, 0, stem + 1, 0, b.trunkBlocks);
		Map<String, Integer> measures = b.geometry.measures();
		measures.put("crown_base", stem);
		return new GeneratedObject(request, b.geometry.blocks(), new TreeStructure(
				List.of(new Branch(TreeGenerator.TRUNK, null, List.copyOf(b.trunkBlocks))), b.foliage.stream().sorted()
						.toList()), b.geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(RainforestParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(TreeGenerator.STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a rainforest tree reads only "
						+ TreeGenerator.STAND + " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(TreeGenerator.STAND, RainforestParameters.OPEN);
		if (!p.stands().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.stands().keySet().stream().sorted().toList(), Fields.at("environment", TreeGenerator.STAND));
		}
		return stand;
	}

	/** The trunk's column at each height: a seed's lean drifts it sideways with height, never with age. */
	private static int[][] trunk(long seed, RainforestParameters p, int top) {
		Rng lean = Rng.of(seed, "lean");
		double amount = lean.range(p.lean());
		double direction = lean.nextDouble() * TreeGenerator.TAU;
		int[][] cells = new int[Math.max(1, top + 1)][];
		for (int y = 0; y < cells.length; y++) {
			cells[y] = new int[] {(int) Math.round(StrictMath.cos(direction) * amount * y),
					(int) Math.round(StrictMath.sin(direction) * amount * y)};
		}
		return cells;
	}

	/** A main limb: where it leaves the trunk, where it reaches, and its blocks as they are placed. */
	private static final class Limb {
		final String id;
		final int y;
		final double angle;
		final double reach;
		final int tipY;
		/** The fork's second direction, NaN for none. */
		final double forkAngle;
		final double padRadius;
		/** Whether it is two logs high from the trunk to its elbow. */
		final boolean thick;
		final List<Integer> blocks = new ArrayList<>();
		/** The points of its path: its first log, elbow, tip and, for a fork, its second tip; null if it has no room. */
		double[][] points;

		Limb(String id, int y, double angle, double reach, int tipY, double forkAngle, double padRadius,
				boolean thick) {
			this.id = id;
			this.y = y;
			this.angle = angle;
			this.reach = reach;
			this.tipY = tipY;
			this.forkAngle = reach >= LONG ? forkAngle : Double.NaN;
			this.padRadius = padRadius;
			this.thick = thick;
		}

		boolean shows() {
			return reach >= 1 && points != null;
		}

		/** The pads it carries: at the tips and, for a long limb, an inner one halfway from the elbow to the tip. */
		List<Pad> pads(double innerPad) {
			List<Pad> pads = new ArrayList<>();
			if (!shows()) {
				return pads;
			}
			pads.add(pad(points[2], padRadius));
			if (points.length > 3) {
				pads.add(pad(points[3], padRadius * 0.85));
			}
			if (innerPad > 0 && reach >= LONG + 1 && points[1][1] <= tipY - 2) {
				double[] inner = {(points[1][0] + points[2][0]) / 2, (points[1][1] + points[2][1]) / 2,
						(points[1][2] + points[2][2]) / 2};
				pads.add(pad(inner, padRadius * innerPad));
			}
			return pads;
		}

		private Pad pad(double[] point, double radius) {
			return new Pad(point[0], point[1], point[2], radius, id, blocks);
		}
	}

	/** A leaf pad: its centre, its radius, and the branch whose leaves it holds. */
	private record Pad(double x, double y, double z, double radius, String branch, List<Integer> blocks) {
		/** The distance of a column's middle from the pad's, in blocks. */
		double from(int column, int row) {
			return StrictMath.hypot(column + 0.5 - x, row + 0.5 - z);
		}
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
		private final int[][] column;
		/** The columns a thick trunk adds beside the leaning one, toward a quadrant the seed picks. */
		private final int[][] thickening;
		/** The last height of the thick trunk, -1 for a 1x1 trunk. */
		private final int thickTop;
		/** The last height of a giant's 3x3 foot, centred on the leaning column, -1 for none. */
		private final int giantTop;
		/** The trunk's footprint at the ground, for the root fins. */
		private final List<int[]> base = new ArrayList<>();

		Builder(Definition definition, long seed, int[][] column, int thickTop, int giantTop) {
			this.definition = definition;
			this.seed = seed;
			this.column = column;
			this.thickTop = thickTop;
			this.giantTop = giantTop;
			Rng side = Rng.of(seed, "thick_side");
			int sx = side.chance(0.5) ? 1 : -1;
			int sz = side.chance(0.5) ? 1 : -1;
			this.thickening = new int[][] {{sx, 0}, {0, sz}, {sx, sz}};
		}

		int[] trunkAt(int y) {
			return column[Math.clamp(y, 0, column.length - 1)];
		}

		void trunk(int top, int height) {
			if (top < 0) {
				// A shoot: leaves only.
				for (int y = 0; y < height; y++) {
					leaf(TreeGenerator.TRUNK, 0, y, 0, trunkBlocks);
				}
				return;
			}
			base.addAll(trunkCells(0));
			for (int y = 0; y <= top; y++) {
				int[] lean = trunkAt(y);
				int[] leanBelow = trunkAt(y - 1);
				for (int[] cell : trunkCells(y)) {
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

		/**
		 * The trunk's cells at a height: the leaning column and, up to its top, the thick trunk's three more, or up to
		 * a giant's foot top the eight around it. The giant's foot steps down away from the thick trunk above it: the
		 * cells beside the thick trunk reach the foot top, those at the ends of the step a block lower and the far
		 * corner two lower, so it shows no flat ledge.
		 */
		private List<int[]> trunkCells(int y) {
			int[] cell = trunkAt(y);
			List<int[]> cells = new ArrayList<>();
			cells.add(cell);
			if (y <= giantTop) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						if ((dx != 0 || dz != 0) && y <= giantTop - footStep(dx, dz)) {
							cells.add(new int[] {cell[0] + dx, cell[1] + dz});
						}
					}
				}
			} else if (y <= thickTop) {
				for (int[] d : thickening) {
					cells.add(new int[] {cell[0] + d[0], cell[1] + d[1]});
				}
			}
			return cells;
		}

		/** How many blocks below the giant's foot top the cell at an offset from the column ends. */
		private int footStep(int dx, int dz) {
			int sx = thickening[2][0];
			int sz = thickening[2][1];
			int away = (dx == -sx ? 1 : 0) + (dz == -sz ? 1 : 0);
			int along = (dx == sx ? 1 : 0) + (dz == sz ? 1 : 0);
			return away == 2 ? 2 : away == 1 && along == 1 ? 1 : 0;
		}

		/**
		 * The root foot: a collar of root around the trunk at the ground, and fins growing out of it. The collar first
		 * shows on the trunk's sides, then closes into a ring, and on old trees its sides against the trunk rise to
		 * two high, tapering to one at the corners and further out. Each fin
		 * runs straight out to its own side of the compass, as wide as the trunk at the stem and one block at the tip,
		 * falling in steps from its height at the trunk to one block; flanks that fall away to either side merge it
		 * into the collar, so the foot reads as one swollen cone. As {@code grown} goes from 0 to 1 the first two fins
		 * show small, grow to full size, and the others join them. A {@code scale} below 1 makes the foot smaller: a
		 * small foot keeps a one-high collar and at most two stubs.
		 */
		void roots(RainforestParameters.Buttresses fins, double grown, double scale) {
			int minX = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE;
			int minZ = Integer.MAX_VALUE;
			int maxZ = Integer.MIN_VALUE;
			for (int[] cell : base) {
				minX = Math.min(minX, cell[0]);
				maxX = Math.max(maxX, cell[0]);
				minZ = Math.min(minZ, cell[1]);
				maxZ = Math.max(maxZ, cell[1]);
			}
			int width = maxX - minX + 1;
			// Each foot column's height and owner: -1 for the collar, else the fin's number.
			Map<Long, int[]> foot = new LinkedHashMap<>();
			int ring = (width + 1) / 2;
			for (int x = minX - ring; x <= maxX + ring; x++) {
				for (int z = minZ - ring; z <= maxZ + ring; z++) {
					int out = Math.max(Math.max(minX - x, x - maxX), Math.max(minZ - z, z - maxZ));
					boolean beside = x >= minX && x <= maxX || z >= minZ && z <= maxZ;
					if (out <= 0 || !beside && grown < COLLAR_RING) {
						continue;
					}
					int h = out == 1 && beside && grown >= COLLAR_HIGH && scale > SMALL_FOOT ? 2 : 1;
					raise(foot, x, z, h, -1);
				}
			}
			Rng rng = Rng.of(seed, "buttresses");
			int count = rng.range(fins.count());
			int turn = (int) (rng.nextDouble() * AROUND.length);
			double finGrown = (grown - FIN_FROM) / (1 - FIN_FROM);
			int shown = finGrown < 0 ? 0 : Math.min(scale > SMALL_FOOT ? count : 2,
					2 + (int) Math.floor(finGrown * (count - 1)));
			double size = (FIN_START + (1 - FIN_START) * finGrown) * scale;
			int shortest = scale < 1 ? 1 : 2;
			for (int i = 0; i < shown; i++) {
				Rng fin = Rng.of(seed, "fin", i);
				Face side = AROUND[(turn + i) % AROUND.length];
				int length = (int) Math.max(shortest, Math.round(fin.range(fins.length()) * size));
				int rise = (int) Math.max(2, Math.round(fin.range(fins.height()) * size));
				// Along the fin from the trunk's edge on its side; across it over the trunk's span, the tip on the
				// young trunk's line.
				int edge = side.dx > 0 ? maxX : side.dx < 0 ? minX : side.dz > 0 ? maxZ : minZ;
				int low = side.dx != 0 ? minZ : minX;
				int line = side.dx != 0 ? column[0][1] : column[0][0];
				for (int k = 1; k <= length; k++) {
					int h = length == 1 ? rise : (int) Math.round(rise - (rise - 1) * (double) (k - 1) / (length - 1));
					int core = Math.max(1, width - (k - 1) * width / length);
					int from = Math.clamp(line - (core - 1) / 2, low, low + width - core);
					for (int across = from - FLANK; across < from + core + FLANK; across++) {
						int off = Math.max(from - across, across - (from + core - 1));
						int fh = off <= 0 ? h : h - 1 - off;
						int along = edge + (side.dx + side.dz) * k;
						if (fh > 0) {
							raise(foot, side.dx != 0 ? along : across, side.dx != 0 ? across : along, fh, i);
						}
					}
				}
			}
			List<List<Integer>> blocks = new ArrayList<>();
			for (int i = 0; i <= shown; i++) {
				blocks.add(new ArrayList<>());
			}
			for (int[] cell : foot.values()) {
				int owner = cell[1];
				int x = cell[2];
				int z = cell[3];
				Orientation axis = owner < 0 ? Orientation.Y
						: AROUND[(turn + owner) % AROUND.length].dx != 0 ? Orientation.X : Orientation.Z;
				for (int y = 0; y < cell[0]; y++) {
					int index = geometry.add(x, y, z, definition.role("root"), axis, owner < 0 ? "collar" : "root" + owner,
							definition.role("surface"));
					if (index >= 0) {
						blocks.get(owner + 1).add(index);
					}
				}
			}
			roots.add(new Branch("collar", TreeGenerator.TRUNK, List.copyOf(blocks.getFirst())));
			for (int i = 0; i < shown; i++) {
				roots.add(new Branch("root" + i, TreeGenerator.TRUNK, List.copyOf(blocks.get(i + 1))));
			}
		}

		/** Raises a foot column to a height, giving it to the owner that raised it highest. */
		private static void raise(Map<Long, int[]> foot, int x, int z, int height, int owner) {
			int[] column = foot.get(Geometry.key(x, 0, z));
			if (column == null || height > column[0]) {
				foot.put(Geometry.key(x, 0, z), new int[] {height, owner, x, z});
			}
		}

		/**
		 * A limb's first log and the points of its path. The first log leaves the trunk sideways at the tier's height
		 * whatever the limb's slope, and every limb's is placed before any path, so a limb keeps its start as the
		 * crown above it rises (until the trunk thickens).
		 */
		void limbStart(Limb limb, RainforestParameters p) {
			List<int[]> cells = trunkCells(limb.y);
			double ox = 0;
			double oz = 0;
			for (int[] cell : cells) {
				ox += cell[0] + 0.5;
				oz += cell[1] + 0.5;
			}
			ox /= cells.size();
			oz /= cells.size();
			double ux = StrictMath.cos(limb.angle);
			double uz = StrictMath.sin(limb.angle);
			// The free cell beside the trunk furthest along the limb's direction; a lean step or another limb may
			// have taken some.
			int[] first = null;
			double best = Double.NEGATIVE_INFINITY;
			for (int[] cell : cells) {
				for (Face face : Face.HORIZONTAL) {
					int x = cell[0] + face.dx;
					int z = cell[1] + face.dz;
					double along = (x + 0.5 - ox) * ux + (z + 0.5 - oz) * uz;
					if (!geometry.occupied(x, limb.y, z) && along > best) {
						best = along;
						first = new int[] {x, z, face.dx};
					}
				}
			}
			if (first == null) {
				// Boxed in by the trunk: the limb keeps its ID and shows nothing.
				return;
			}
			int fx = first[0];
			int fz = first[1];
			double[] start = {fx + 0.5, limb.y + 0.5, fz + 0.5};
			double[] elbow = {ox + ux * limb.reach * p.elbowOut(), limb.y + 0.5 + (limb.tipY - limb.y) * p.elbowUp(),
					oz + uz * limb.reach * p.elbowOut()};
			double[] tip = {ox + ux * limb.reach, limb.tipY + 0.5, oz + uz * limb.reach};
			if (Double.isNaN(limb.forkAngle)) {
				limb.points = new double[][] {start, elbow, tip};
			} else {
				double rest = limb.reach * (1 - p.elbowOut()) * 0.8;
				double[] second = {elbow[0] + StrictMath.cos(limb.forkAngle) * rest, Math.max(elbow[1], tip[1] - 1),
						elbow[2] + StrictMath.sin(limb.forkAngle) * rest};
				limb.points = new double[][] {start, elbow, tip, second};
			}
			if (limb.shows()) {
				log(limb.id, fx, limb.y, fz, first[2] != 0 ? Orientation.X : Orientation.Z, limb.blocks,
						definition.role("branch"));
			}
		}

		/** A limb's logs: up and out to the elbow, then flatter to the tip, and from the elbow to a fork's tip. */
		void limbWood(Limb limb) {
			if (!limb.shows()) {
				return;
			}
			double[][] points = limb.points;
			segment(limb, points[0], points[1]);
			if (limb.thick) {
				segment(limb, new double[] {points[0][0], points[0][1] + 1, points[0][2]},
						new double[] {points[1][0], points[1][1] + 1, points[1][2]});
			}
			segment(limb, points[1], points[2]);
			if (points.length > 3) {
				segment(limb, points[1], points[3]);
			}
		}

		private void segment(Limb limb, double[] from, double[] to) {
			double dx = Math.abs(to[0] - from[0]);
			double dy = Math.abs(to[1] - from[1]);
			double dz = Math.abs(to[2] - from[2]);
			Orientation axis = dy >= Math.max(dx, dz) ? Orientation.Y : dx >= dz ? Orientation.X : Orientation.Z;
			for (int[] c : line(from[0], from[1], from[2], to[0], to[1], to[2])) {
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
		void canopy(List<Pad> pads, RainforestParameters p, int floor) {
			int minX = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE;
			int minZ = Integer.MAX_VALUE;
			int maxZ = Integer.MIN_VALUE;
			for (Pad pad : pads) {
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
						double share = 1 - pad.from(x, z) / (pad.radius() * FUSE);
						if (share <= 0) {
							continue;
						}
						double w = share * share;
						weight += w;
						height += w * pad.y();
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
					if (fill >= 1 && rng.chance(p.holes()) && (thickTop < 0 || pads.getFirst().from(x, z) > CLOSED)) {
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
					for (int y = Math.max(bottom, floor); y <= tops[i][k]; y++) {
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
