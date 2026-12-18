package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rainforest trees ({@code tree}, {@code rainforest}): a tall bare bole under a high, flat crown. Limb tiers are
 * anchored to trunk heights from the base and drawn once per seed and tier, like the conifer's; the crown base rises
 * with age, so the old tree has shed its lowest limbs. Each limb climbs out from the trunk, flattens at an elbow and
 * ends in a two-layer leaf pad near the crown top; long limbs may fork and carry a lower pad at the elbow. Old trees
 * grow root fins and, for giants, a 2x2 base.
 */
final class RainforestGenerator {
	/** Turn between successive tiers: the golden angle, so limbs spiral without lining up. */
	private static final double GOLDEN = Math.PI * (3 - 2.23606797749979);
	/** How far a tier strays from the golden turn, in radians. */
	private static final double STAGGER = 0.35;
	/** How far a limb strays from its slot's angle, in slots. */
	private static final double JITTER = 0.12;
	/** Where a limb flattens: its share of the reach and of the rise. */
	private static final double ELBOW_OUT = 0.45;
	private static final double ELBOW_UP = 0.7;
	/** Limbs at least this long may fork or carry an elbow pad. */
	private static final double LONG = 4;
	/** The angle between a fork's tips, in radians. */
	private static final double FORK = 0.65;

	private RainforestGenerator() {
	}

	static GeneratedObject generate(Definition definition, RainforestParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		double depthFactor = p.stands().get(stand(p, request));
		Rng proportions = Rng.of(seed, "proportions");
		double heightScale = proportions.range(0.9, 1.1);
		double radiusScale = proportions.range(0.9, 1.1);
		int height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		double radius = p.radius().at(age) * radiusScale;
		double grown = Math.clamp(radius / Math.max(0.5, p.radius().at(1) * radiusScale), 0.0, 1.0);
		double padRadius = p.padRadius().min() + (p.padRadius().max() - p.padRadius().min()) * grown;
		int top = height - 2;
		int crownBase = (int) Math.max(p.limbStart(), Math.round(height * (1 - p.crownDepth().at(age) * depthFactor)));

		Builder b = new Builder(definition, seed, p.ragged(), trunk(seed, p, top));
		b.trunk(top, height);
		if (p.bole() != null && age >= p.bole().fromAge()) {
			b.bole(Math.round(crownBase * Rng.of(seed, "bole").range(p.bole().height())));
		}
		if (p.buttresses() != null && age >= p.buttresses().fromAge()) {
			RainforestParameters.Buttresses fins = p.buttresses();
			double t = fins.fromAge() >= 1 ? 1 : (age - fins.fromAge()) / (1 - fins.fromAge());
			b.buttresses(fins, Math.clamp(t, 0.0, 1.0));
		}

		Rng crown = Rng.of(seed, "crown");
		double asymmetry = crown.range(p.asymmetry());
		double heavySide = crown.nextDouble() * TreeGenerator.TAU;
		double rotation = crown.nextDouble() * TreeGenerator.TAU;
		List<Limb> limbs = new ArrayList<>();
		int y = p.limbStart();
		for (int tier = 0; y < top; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int count = tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			rotation += GOLDEN + tierRng.range(-STAGGER, STAGGER);
			if (y >= crownBase) {
				double level = (double) (y - crownBase) / Math.max(1, top - crownBase);
				for (int slot = 0; slot < count; slot++) {
					Rng limbRng = Rng.of(seed, "limb", tier, slot);
					double angle = rotation + (slot + limbRng.range(-JITTER, JITTER)) * TreeGenerator.TAU / count;
					double reach = radius * limbRng.range(p.reach()) * p.profile().at(level)
							* (1 + asymmetry * StrictMath.cos(angle - heavySide));
					boolean lower = limbRng.chance(0.5);
					boolean fork = limbRng.chance(p.forkChance());
					double forkSide = limbRng.chance(0.5) ? 1 : -1;
					double padJitter = limbRng.range(-0.3, 0.3);
					int tipY = Math.max(y, top - (int) Math.round(p.dome() * reach) - (lower ? 1 : 0));
					limbs.add(new Limb("b" + tier + "." + slot, y, angle, reach, tipY,
							fork ? angle + forkSide * FORK : Double.NaN, padRadius + padJitter));
				}
			}
			y += spacing;
		}

		List<Branch> branches = new ArrayList<>();
		for (Limb limb : limbs) {
			b.limbStart(limb);
		}
		for (Limb limb : limbs) {
			b.limbWood(limb);
		}
		if (top >= 0) {
			b.pad(TreeGenerator.TRUNK, b.trunkAt(top)[0], top, b.trunkAt(top)[1], padRadius * 0.9, b.trunkBlocks);
		}
		for (Limb limb : limbs) {
			for (double[] pad : limb.pads(p.innerPad())) {
				b.pad(limb.id, (int) Math.floor(pad[0]), (int) pad[1], (int) Math.floor(pad[2]), pad[3], limb.blocks);
			}
		}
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
		final List<Integer> blocks = new ArrayList<>();
		/** The points of its path: its first log, elbow, tip and, for a fork, its second tip; null if it has no room. */
		double[][] points;

		Limb(String id, int y, double angle, double reach, int tipY, double forkAngle, double padRadius) {
			this.id = id;
			this.y = y;
			this.angle = angle;
			this.reach = reach;
			this.tipY = tipY;
			this.forkAngle = reach >= LONG ? forkAngle : Double.NaN;
			this.padRadius = padRadius;
		}

		boolean shows() {
			return reach >= 1 && points != null;
		}

		/** The pads it carries: {@code [x, y, z, radius]} at the tips and, for a long limb, at the elbow. */
		List<double[]> pads(double innerPad) {
			List<double[]> pads = new ArrayList<>();
			if (!shows()) {
				return pads;
			}
			pads.add(withRadius(points[2], padRadius));
			if (points.length > 3) {
				pads.add(withRadius(points[3], padRadius * 0.85));
			}
			if (innerPad > 0 && reach >= LONG + 1 && points[1][1] <= tipY - 2) {
				pads.add(withRadius(points[1], padRadius * innerPad));
			}
			return pads;
		}

		private static double[] withRadius(double[] point, double radius) {
			return new double[] {point[0], point[1], point[2], radius};
		}
	}

	/** Places the blocks of one tree. */
	private static final class Builder {
		final Geometry geometry = new Geometry();
		final List<Integer> trunkBlocks = new ArrayList<>();
		final List<Integer> foliage = new ArrayList<>();
		final List<Branch> roots = new ArrayList<>();
		private final Definition definition;
		private final long seed;
		private final double ragged;
		private final int[][] column;
		/** The trunk's footprint at the ground, for the root fins. */
		private final List<int[]> base = new ArrayList<>();

		Builder(Definition definition, long seed, double ragged, int[][] column) {
			this.definition = definition;
			this.seed = seed;
			this.ragged = ragged;
			this.column = column;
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
			base.add(trunkAt(0));
			for (int y = 0; y <= top; y++) {
				int[] cell = trunkAt(y);
				int[] below = trunkAt(y - 1);
				if (y > 0 && (cell[0] != below[0] || cell[1] != below[1])) {
					// A lean step: the log above the old cell, then sideways one axis at a time.
					log(TreeGenerator.TRUNK, below[0], y, below[1], Orientation.Y, trunkBlocks);
					log(TreeGenerator.TRUNK, cell[0], y, below[1], Orientation.Y, trunkBlocks);
				}
				log(TreeGenerator.TRUNK, cell[0], y, cell[1], Orientation.Y, trunkBlocks);
			}
		}

		/**
		 * Thickens the trunk to 2x2 towards a quadrant the seed picks. The three added columns end at different
		 * heights, the diagonal one lowest, so the base tapers into the 1x1 trunk instead of ending in a step.
		 */
		void bole(long top) {
			Rng rng = Rng.of(seed, "bole_side");
			int sx = rng.chance(0.5) ? 1 : -1;
			int sz = rng.chance(0.5) ? 1 : -1;
			boolean xTaller = rng.chance(0.5);
			int[][] columns = {{sx, 0, xTaller ? 100 : 80}, {0, sz, xTaller ? 80 : 100}, {sx, sz, 55}};
			for (int[] d : columns) {
				base.add(new int[] {trunkAt(0)[0] + d[0], trunkAt(0)[1] + d[1]});
				long end = Math.min(Math.round(top * d[2] / 100.0), column.length - 1);
				for (int y = 0; y <= end; y++) {
					int[] cell = trunkAt(y);
					log(TreeGenerator.TRUNK, cell[0] + d[0], y, cell[1] + d[1], Orientation.Y, trunkBlocks);
				}
			}
		}

		/** Root fins: plates that run out from the trunk's foot and fall from their height at the trunk to one. */
		void buttresses(RainforestParameters.Buttresses fins, double grown) {
			Rng rng = Rng.of(seed, "buttresses");
			int count = rng.range(fins.count());
			double rotation = rng.nextDouble() * TreeGenerator.TAU;
			double cx = 0;
			double cz = 0;
			for (int[] cell : base) {
				cx += cell[0] + 0.5;
				cz += cell[1] + 0.5;
			}
			cx /= base.size();
			cz /= base.size();
			for (int i = 0; i < count; i++) {
				Rng fin = Rng.of(seed, "fin", i);
				double angle = rotation + (i + fin.range(-0.2, 0.2)) * TreeGenerator.TAU / count;
				int length = (int) Math.max(1, Math.round(fin.range(fins.length()) * grown));
				int rise = (int) Math.max(1, Math.round(fin.range(fins.height()) * grown));
				String id = "root" + i;
				List<Integer> blocks = new ArrayList<>();
				double dx = StrictMath.cos(angle);
				double dz = StrictMath.sin(angle);
				Orientation axis = Math.abs(dx) >= Math.abs(dz) ? Orientation.X : Orientation.Z;
				int k = 0;
				for (int[] cell : line(cx, 0.5, cz, cx + dx * (length + 3), 0.5, cz + dz * (length + 3))) {
					if (k == length) {
						break;
					}
					if (geometry.occupied(cell[0], 0, cell[2])) {
						continue;
					}
					int h = (int) Math.max(1, Math.round(rise * (1 - (double) k / length)));
					for (int y = 0; y < h; y++) {
						int index = geometry.add(cell[0], y, cell[2], definition.role("root"), axis, id,
								definition.role("surface"));
						if (index >= 0) {
							blocks.add(index);
						}
					}
					k++;
				}
				roots.add(new Branch(id, TreeGenerator.TRUNK, List.copyOf(blocks)));
			}
		}

		/**
		 * A limb's first log and the points of its path. The first log leaves the trunk sideways at the tier's height
		 * whatever the limb's slope, and every limb's is placed before any path, so a limb keeps its start as the
		 * crown above it rises.
		 */
		void limbStart(Limb limb) {
			int[] cell = trunkAt(limb.y);
			double ox = cell[0] + 0.5;
			double oz = cell[1] + 0.5;
			double ux = StrictMath.cos(limb.angle);
			double uz = StrictMath.sin(limb.angle);
			// The trunk face nearest the limb's direction that a lean step or the base has not taken.
			Face side = null;
			for (Face face : Face.HORIZONTAL) {
				if (!geometry.occupied(cell[0] + face.dx, limb.y, cell[1] + face.dz) && (side == null
						|| face.dx * ux + face.dz * uz > side.dx * ux + side.dz * uz)) {
					side = face;
				}
			}
			if (side == null) {
				// Boxed in by the trunk: the limb keeps its ID and shows nothing.
				return;
			}
			int fx = cell[0] + side.dx;
			int fz = cell[1] + side.dz;
			double[] start = {fx + 0.5, limb.y + 0.5, fz + 0.5};
			double[] elbow = {ox + ux * limb.reach * ELBOW_OUT, limb.y + 0.5 + (limb.tipY - limb.y) * ELBOW_UP,
					oz + uz * limb.reach * ELBOW_OUT};
			double[] tip = {ox + ux * limb.reach, limb.tipY + 0.5, oz + uz * limb.reach};
			if (Double.isNaN(limb.forkAngle)) {
				limb.points = new double[][] {start, elbow, tip};
			} else {
				double rest = limb.reach * (1 - ELBOW_OUT) * 0.8;
				double[] second = {elbow[0] + StrictMath.cos(limb.forkAngle) * rest, Math.max(elbow[1], tip[1] - 1),
						elbow[2] + StrictMath.sin(limb.forkAngle) * rest};
				limb.points = new double[][] {start, elbow, tip, second};
			}
			if (limb.shows()) {
				log(limb.id, fx, limb.y, fz, side.dx != 0 ? Orientation.X : Orientation.Z, limb.blocks,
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

		/**
		 * A flat pad of leaves: a wide layer level with the wood and a narrower one above, both grown out from the
		 * centre so the pad hangs together. The rim is ragged by position, so a pad keeps its outline as it ages.
		 */
		void pad(String branch, int x, int y, int z, double radius, List<Integer> blocks) {
			layer(branch, x, y, z, radius, blocks);
			layer(branch, x, y + 1, z, radius - 1, blocks);
		}

		private void layer(String branch, int x, int y, int z, double radius, List<Integer> blocks) {
			if (radius < 0.5) {
				return;
			}
			ArrayDeque<int[]> open = new ArrayDeque<>();
			Set<Long> seen = new HashSet<>();
			open.add(new int[] {x, z});
			seen.add(Geometry.key(x, 0, z));
			leaf(branch, x, y, z, blocks);
			while (!open.isEmpty()) {
				int[] cell = open.poll();
				for (Face face : Face.HORIZONTAL) {
					int nx = cell[0] + face.dx;
					int nz = cell[1] + face.dz;
					if (!seen.add(Geometry.key(nx, 0, nz))) {
						continue;
					}
					double edge = radius + Rng.of(seed, "leaf", nx, y, nz).range(-ragged, ragged);
					if (StrictMath.hypot(nx - x, nz - z) <= edge && !geometry.occupied(nx, y, nz)) {
						leaf(branch, nx, y, nz, blocks);
						open.add(new int[] {nx, nz});
					}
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
