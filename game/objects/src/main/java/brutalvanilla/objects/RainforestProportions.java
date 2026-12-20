package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** One seed's rainforest tree at one age: its trunk, root foot and limbs, and the pads its canopy fuses from. */
final class RainforestProportions implements TreeProportions {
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

	final int height;
	/** The highest log; negative for a shoot of leaves alone. */
	final int top;
	/** The canopy's underside: the crown base, or above it if the limbs show bare; their tips reach above it. */
	final int floor;
	/** The last height of the thick trunk, -1 for a 1x1 trunk. */
	final int thickTop;
	private final RainforestParameters p;
	private final long seed;
	private final double age;
	private final double radius;
	private final double padRadius;
	private final int crownBase;
	private final boolean sapling;
	/** Whether the seed's trunk thickens when old. */
	private final boolean stoutSeed;
	private final boolean thick;
	private final boolean giant;
	/** The last height of a giant's 3x3 foot, centred on the leaning column, -1 for none. */
	private final int giantTop;
	private final int[][] column;
	/** The columns a thick trunk adds beside the leaning one, toward a quadrant the seed picks. */
	private final int[][] thickening;

	RainforestProportions(RainforestParameters p, GenerationRequest request, double age) {
		this.p = p;
		this.age = age;
		seed = request.seed();
		double depthFactor = p.stands().get(stand(p, request));
		// A seed whose trunk thickens when old is lower at every age, so its trunk keeps its logs as it grows.
		double stout = Rng.of(seed, "thick").nextDouble();
		stoutSeed = p.thickFrom() != null && stout < p.thickChance();
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(1 - p.spread(), 1 + p.spread()) * (stoutSeed ? THICK_HEIGHT : 1);
		double radiusScale = proportions.range(1 - p.spread(), 1 + p.spread());
		height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		sapling = age < p.saplingUntil() && height > 1;
		radius = p.radius().at(age) * radiusScale;
		double grown = Math.clamp(radius / Math.max(0.5, p.radius().at(1) * radiusScale), 0.0, 1.0);
		padRadius = p.padRadius().min() + (p.padRadius().max() - p.padRadius().min()) * grown;
		top = height - 2;
		crownBase = sapling ? Math.clamp(height - 2, 1, 2) : crownBase(p, height, p.crownDepth().at(age) * depthFactor);
		floor = Math.max(LOWEST_LEAF, Math.min(top, crownBase + p.bare()));

		// A thick trunk ends a little above the old tree's crown base, so its lowest limbs leave from it at every
		// age it is thick.
		int oldHeight = (int) Math.max(1, Math.round(p.height().at(1) * heightScale));
		int oldCrownBase = crownBase(p, oldHeight, p.crownDepth().at(1) * depthFactor);
		thick = stoutSeed && age >= p.thickFrom();
		giant = thick && p.giantFrom() != null && age >= p.giantFrom() && stout < p.giantChance();
		thickTop = thick ? Math.min(top - THICK_BELOW_TOP, oldCrownBase + THICK_INTO_CROWN) : -1;
		giantTop = giant ? GIANT_FOOT : -1;
		column = trunk(seed, p, top);
		Rng side = Rng.of(seed, "thick_side");
		int sx = side.chance(0.5) ? 1 : -1;
		int sz = side.chance(0.5) ? 1 : -1;
		thickening = new int[][] {{sx, 0}, {0, sz}, {sx, sz}};
	}

	/** A point of a limb's path, in corner coordinates: a block's centre is half a block past its position. */
	record Point(double x, double y, double z) {
	}

	/** A leaf pad: its centre, in corner coordinates, and its radius. */
	record Pad(double x, double y, double z, double radius) {
		Pad(Point centre, double radius) {
			this(centre.x, centre.y, centre.z, radius);
		}

		/** The distance of a column's middle from the pad's, in blocks. */
		double from(int column, int row) {
			return StrictMath.hypot(column + 0.5 - x, row + 0.5 - z);
		}
	}

	/**
	 * A main limb as drawn: the height it leaves the trunk at, the middle of the trunk there, how it reaches from it,
	 * and the pads it carries: at the tips and, for a long limb, an inner one halfway from the elbow to the tip.
	 *
	 * @param thick whether it is two logs high from the trunk to its elbow
	 * @param forkTip a fork's second tip, null for none
	 */
	record Limb(int tier, int slot, int y, double angle, boolean thick, Point origin, Point elbow, Point tip,
			@Nullable Point forkTip, List<Pad> pads) {
		/** Whether it reaches out of the trunk; one that does not keeps its ID alone. */
		boolean shows() {
			return !pads.isEmpty();
		}
	}

	/**
	 * The root foot's columns.
	 *
	 * @param fins the side each fin points to
	 */
	record RootFoot(List<Root> columns, List<Face> fins) {
	}

	/** A column of the root foot, from the ground up: its height and the fin it belongs to, {@link #COLLAR} if none. */
	record Root(Column column, int height, int fin) {
		static final int COLLAR = -1;
	}

	@Override
	public int height() {
		return height;
	}

	/** A sapling's is the height of its bare stem. */
	@Override
	public int crownBase() {
		return crownBase;
	}

	/**
	 * The canopy's pads; its leaves reach past their radii by up to half where pads overlap. Whether a limb finds a
	 * free cell beside the trunk is known only while building: the pads of one that does not are listed though it
	 * grows nothing. No bundled tree has been seen with one.
	 */
	@Override
	public List<Clump> crown() {
		if (sapling) {
			return List.of(new Clump(0, crownBase, 0, 1));
		}
		List<Pad> pads = new ArrayList<>();
		if (top >= 0) {
			pads.add(trunkPad());
		}
		for (Limb limb : limbs()) {
			pads.addAll(limb.pads);
		}
		return pads.stream().map(pad -> new Clump(pad.x - 0.5, pad.y - 0.5, pad.z - 0.5, pad.radius)).toList();
	}

	@Override
	public Set<Column> foot() {
		Set<Column> foot = new HashSet<>();
		if (sapling) {
			foot.add(new Column(0, 0));
		} else if (top >= 0) {
			for (int[] cell : trunkCells(0)) {
				foot.add(new Column(cell[0], cell[1]));
			}
			RootFoot roots = roots();
			if (roots != null) {
				for (Root root : roots.columns) {
					foot.add(root.column);
				}
			}
		}
		return foot;
	}

	/** Whether it is still a bare stem with a tuft of leaves. */
	boolean sapling() {
		return sapling;
	}

	int[] trunkAt(int y) {
		return column[Math.clamp(y, 0, column.length - 1)];
	}

	/**
	 * The trunk's cells at a height: the leaning column and, up to its top, the thick trunk's three more, or up to
	 * a giant's foot top the eight around it. The giant's foot steps down away from the thick trunk above it: the
	 * cells beside the thick trunk reach the foot top, those at the ends of the step a block lower and the far
	 * corner two lower, so it shows no flat ledge.
	 */
	List<int[]> trunkCells(int y) {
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

	/** The pad on the trunk top. */
	Pad trunkPad() {
		int[] cell = trunkAt(top);
		double core = radius * (thick ? THICK_CORE : CORE);
		return new Pad(cell[0] + 0.5, top + 0.5, cell[1] + 0.5, Math.max(padRadius * 0.9, core));
	}

	/** The limbs above the crown base, tier by tier. */
	List<Limb> limbs() {
		List<Limb> limbs = new ArrayList<>();
		Rng crown = Rng.of(seed, "crown");
		double asymmetry = crown.range(p.asymmetry());
		double heavySide = crown.nextDouble() * TreeGenerator.TAU;
		double rotation = crown.nextDouble() * TreeGenerator.TAU;
		int lowestTip = p.bare() > 0 ? floor + 1 : 0;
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
					limbs.add(limb(tier, slot, y, angle, reach, tipY, fork ? angle + forkSide * FORK : Double.NaN,
							padRadius + padJitter));
				}
			}
			y += spacing;
		}
		return limbs;
	}

	private Limb limb(int tier, int slot, int y, double angle, double reach, int tipY, double forkAngle,
			double padRadius) {
		List<int[]> cells = trunkCells(y);
		double ox = 0;
		double oz = 0;
		for (int[] cell : cells) {
			ox += cell[0] + 0.5;
			oz += cell[1] + 0.5;
		}
		ox /= cells.size();
		oz /= cells.size();
		double ux = StrictMath.cos(angle);
		double uz = StrictMath.sin(angle);
		Point elbow = new Point(ox + ux * reach * p.elbowOut(), y + 0.5 + (tipY - y) * p.elbowUp(),
				oz + uz * reach * p.elbowOut());
		Point tip = new Point(ox + ux * reach, tipY + 0.5, oz + uz * reach);
		Point forkTip = null;
		if (reach >= LONG && !Double.isNaN(forkAngle)) {
			double rest = reach * (1 - p.elbowOut()) * 0.8;
			forkTip = new Point(elbow.x + StrictMath.cos(forkAngle) * rest, Math.max(elbow.y, tip.y - 1),
					elbow.z + StrictMath.sin(forkAngle) * rest);
		}
		List<Pad> pads = new ArrayList<>();
		if (reach >= 1) {
			pads.add(new Pad(tip, padRadius));
			if (forkTip != null) {
				pads.add(new Pad(forkTip, padRadius * 0.85));
			}
			if (p.innerPad() > 0 && reach >= LONG + 1 && elbow.y <= tipY - 2) {
				pads.add(new Pad((elbow.x + tip.x) / 2, (elbow.y + tip.y) / 2, (elbow.z + tip.z) / 2,
						padRadius * p.innerPad()));
			}
		}
		return new Limb(tier, slot, y, angle, thick, new Point(ox, y + 0.5, oz), elbow, tip, forkTip, pads);
	}

	/**
	 * The root foot: a collar of root around the trunk at the ground, and fins growing out of it. The collar first
	 * shows on the trunk's sides, then closes into a ring, and on old trees its sides against the trunk rise to
	 * two high, tapering to one at the corners and further out. Each fin
	 * runs straight out to its own side of the compass, as wide as the trunk at the stem and one block at the tip,
	 * falling in steps from its height at the trunk to one block; flanks that fall away to either side merge it
	 * into the collar, so the foot reads as one swollen cone. As {@code grown} goes from 0 to 1 the first two fins
	 * show small, grow to full size, and the others join them. A {@code scale} below 1 makes the foot smaller: a
	 * small foot keeps a one-high collar and at most two stubs. Null for a shoot or a tree too young to have one.
	 */
	@Nullable RootFoot roots() {
		RainforestParameters.Buttresses fins = p.buttresses();
		if (fins == null || age < fins.fromAge() || top < 0) {
			return null;
		}
		double span = fins.fullAge() - fins.fromAge();
		double grown = span <= 0 ? 1 : Math.clamp((age - fins.fromAge()) / span, 0.0, 1.0);
		double scale = stoutSeed ? 1 : foot(seed, fins);
		int minX = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (int[] cell : trunkCells(0)) {
			minX = Math.min(minX, cell[0]);
			maxX = Math.max(maxX, cell[0]);
			minZ = Math.min(minZ, cell[1]);
			maxZ = Math.max(maxZ, cell[1]);
		}
		int width = maxX - minX + 1;
		Map<Column, Root> foot = new LinkedHashMap<>();
		int ring = (width + 1) / 2;
		for (int x = minX - ring; x <= maxX + ring; x++) {
			for (int z = minZ - ring; z <= maxZ + ring; z++) {
				int out = Math.max(Math.max(minX - x, x - maxX), Math.max(minZ - z, z - maxZ));
				boolean beside = x >= minX && x <= maxX || z >= minZ && z <= maxZ;
				if (out <= 0 || !beside && grown < COLLAR_RING) {
					continue;
				}
				int h = out == 1 && beside && grown >= COLLAR_HIGH && scale > SMALL_FOOT ? 2 : 1;
				raise(foot, x, z, h, Root.COLLAR);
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
		List<Face> sides = new ArrayList<>();
		for (int i = 0; i < shown; i++) {
			Rng fin = Rng.of(seed, "fin", i);
			Face side = AROUND[(turn + i) % AROUND.length];
			sides.add(side);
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
		return new RootFoot(List.copyOf(foot.values()), sides);
	}

	/** Raises a foot column to a height, giving it to the fin that raised it highest. */
	private static void raise(Map<Column, Root> foot, int x, int z, int height, int fin) {
		Column column = new Column(x, z);
		Root root = foot.get(column);
		if (root == null || height > root.height) {
			foot.put(column, new Root(column, height, fin));
		}
	}

	/**
	 * The size of a slim tree's root foot, drawn per seed: small, medium or full by the shares of the buttresses.
	 */
	private static double foot(long seed, RainforestParameters.Buttresses fins) {
		double draw = Rng.of(seed, "foot").nextDouble();
		return draw < fins.small() ? SMALL_FOOT : draw < fins.small() + fins.medium() ? MEDIUM_FOOT : 1;
	}

	private static int crownBase(RainforestParameters p, int height, double depth) {
		return (int) Math.max(p.limbStart(), Math.round(height * (1 - depth)));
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
}
