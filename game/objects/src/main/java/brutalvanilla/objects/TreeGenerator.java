package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conifers (083): a straight column of bark-sided logs under a needle leader, with tiers of flat needle fans. Tiers
 * are anchored to trunk heights from the base and drawn once per seed and tier, so a tree keeps its trunk and the
 * identity of its surviving boughs as it ages; a stand sheds its low boughs as the skirt rises.
 */
final class TreeGenerator {
	/** The trunk's branch ID; boughs are {@code b<tier>.<slot>}, tiers counted from the lowest. */
	static final String TRUNK = "trunk";
	/** The environment key naming the stand, one of the definition's clearance keys. */
	static final String STAND = "stand";

	static final double TAU = 2 * Math.PI;
	/** How far a tier's rotation strays from half a slot past the tier below, in slots. */
	private static final double STAGGER = 0.1;
	/** How far a bough strays from its slot's angle, in slots. */
	private static final double JITTER = 0.05;
	/** Half a fan's width where it is narrow: one block straight out, a stair of two on a diagonal. */
	private static final double NARROW = 0.75;
	/** Fans at least this long may lift or hang their tip. */
	private static final double LONG = 2.5;

	private TreeGenerator() {
	}

	static GeneratedObject generate(Definition definition, ConiferParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		Rng proportions = Rng.of(seed, "proportions");
		double radius = p.radius().at(age) * proportions.range(p.radiusSpread());
		double heightScale = proportions.range(p.heightSpread());
		int height = (int) Math.max(1, Math.round(p.height().at(age) * heightScale));
		int clearance = clearance(p, stand(p, request), age);
		String needles = definition.role("needles");

		Geometry geometry = new Geometry();
		List<Integer> trunk = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		int trunkTop = height - 1 - p.leader();
		for (int y = 0; y <= trunkTop; y++) {
			trunk.add(geometry.add(0, y, 0, definition.role("trunk"), Orientation.Y, TRUNK,
					definition.role("surface")));
		}
		for (int y = Math.max(0, trunkTop + 1); y < height; y++) {
			int leader = geometry.add(0, y, 0, needles, Orientation.NONE, TRUNK, null);
			trunk.add(leader);
			foliage.add(leader);
		}
		List<Branch> branches = new ArrayList<>();
		// The seed's weak side, where boughs fall short of the profile.
		double weak = Rng.of(seed, "asymmetry").range(p.asymmetry());
		double weakSide = Rng.of(seed, "asymmetry side").nextDouble() * TAU;
		double grown = p.height().at(1) * heightScale;
		boolean topTier = false;

		double rotation = Rng.of(seed, "rotation").nextDouble() * TAU;
		int nextWide = 1;
		int y = p.clearance().get(ConiferParameters.OPEN);
		for (int tier = 0; y <= trunkTop; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int boughs = tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			if (p.spacing() != null) {
				spacing = (int) Math.max(1, Math.round(spacing * p.spacing().at(y / grown)));
			}
			rotation += (0.5 + tierRng.range(-STAGGER, STAGGER)) * TAU / boughs;
			boolean wide = tier == nextWide;
			if (wide) {
				nextWide += tier == 1 ? p.broadGap().min() : tierRng.range(p.broadGap());
			}
			if (y >= clearance) {
				double crown = (double) (y - clearance) / Math.max(1, height - 1 - clearance);
				double local = radius * p.profile().at(crown);
				double width = p.width() == null ? p.maxWidth() : p.width().at(crown);
				// Short fans between the broad ones keep the trunk covered without closing the outer gaps.
				if (y == trunkTop) {
					// Only the four roots touch the leader, leaving its corners open.
					local = 0;
					topTier = true;
				} else if (!wide) {
					local *= nextWide - tier == 2 ? p.betweenReach() : tierRng.range(p.shortReach());
				}
				List<Bough> tierBoughs = new ArrayList<>();
				for (int slot = 0; slot < boughs; slot++) {
					Rng boughRng = Rng.of(seed, "bough", tier, slot);
					double reach = boughRng.range(p.reach());
					double angle = rotation + (slot + boughRng.range(-JITTER, JITTER)) * TAU / boughs;
					boolean lift = boughRng.chance(p.liftChance());
					double shortfall = weak * (1 + StrictMath.cos(angle - weakSide)) / 2;
					double length = radius < 0.5 ? 0 : reach * local * (1 - shortfall) + 0.5;
					int droop = p.droop() > 0 && Rng.of(seed, "droop", tier, slot).chance(p.droopChance()) ? p.droop()
							: 0;
					tierBoughs.add(new Bough("b" + tier + "." + slot, angle, length, lift, (width - 1) / 2.0 + 0.25,
							droop));
				}
				addTier(geometry, p, y, tierBoughs, needles);
				for (Bough bough : tierBoughs) {
					branches.add(new Branch(bough.id, TRUNK, List.copyOf(bough.blocks)));
					foliage.addAll(bough.blocks);
				}
			}
			y += spacing;
		}
		if (p.collar() && !topTier && trunkTop >= clearance && radius >= 0.5) {
			// No tier reached the top log: give it the needles a tier would, so no bare log shows under the leader.
			for (Face face : Face.HORIZONTAL) {
				int collar = geometry.add(face.dx, trunkTop, face.dz, needles, Orientation.NONE, TRUNK, null);
				if (collar >= 0) {
					trunk.add(collar);
					foliage.add(collar);
				}
			}
		}
		branches.addFirst(new Branch(TRUNK, null, List.copyOf(trunk)));

		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", clearance);
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** The stand the environment names, {@code open} if none. */
	private static String stand(ConiferParameters p, GenerationRequest request) {
		for (String key : request.environment().keySet()) {
			if (!key.equals(STAND)) {
				throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "a conifer reads only " + STAND
						+ " from the environment", Fields.at("environment", key));
			}
		}
		String stand = request.environment().getOrDefault(STAND, ConiferParameters.OPEN);
		if (!p.clearance().containsKey(stand)) {
			throw new ObjectException(ObjectException.INVALID_ENVIRONMENT, "unknown stand " + stand + "; stands: "
					+ p.clearance().keySet().stream().sorted().toList(), Fields.at("environment", STAND));
		}
		return stand;
	}

	/**
	 * Blocks below the lowest needles: young trees keep the open skirt, which rises in a stand as they mature and,
	 * with {@code prune}, in the open as they age.
	 */
	private static int clearance(ConiferParameters p, String stand, double age) {
		int open = p.clearance().get(ConiferParameters.OPEN);
		double t = (age - p.skirtRise().min()) / (p.skirtRise().max() - p.skirtRise().min());
		t = Math.clamp(t, 0.0, 1.0);
		int clearance = (int) Math.round(open + (p.clearance().get(stand) - open) * t);
		if (p.prune() != null) {
			// Old trees shed their lowest boughs in the open too.
			clearance = Math.max(clearance, open + (int) Math.round(p.prune().at(age)));
		}
		return clearance;
	}

	/**
	 * Grow all spines before widening the fans so a neighbour cannot take a bough's centre line.
	 * Each of the four blocks beside the trunk starts the bough nearest in angle, so every block has a face-connected
	 * path through its own fan to the trunk. A bough that gets none of them keeps its identity but shows nothing.
	 */
	private static void addTier(Geometry geometry, ConiferParameters p, int y, List<Bough> boughs, String role) {
		Map<Bough, List<int[]>> roots = new HashMap<>();
		for (Face face : Face.HORIZONTAL) {
			Bough nearest = null;
			double best = Double.MAX_VALUE;
			for (Bough bough : boughs) {
				double gap = angleBetween(StrictMath.atan2(face.dz, face.dx), bough.angle);
				if (bough.length > 0 && gap < best) {
					nearest = bough;
					best = gap;
				}
			}
			if (nearest != null && (!p.ownRoots() || best <= TAU / 8 + 1e-9)) {
				roots.computeIfAbsent(nearest, bough -> new ArrayList<>()).add(new int[] {face.dx, face.dz});
			}
		}
		for (Bough bough : boughs) {
			grow(geometry, bough, roots.getOrDefault(bough, List.of()), y, role, false);
		}
		for (Bough bough : boughs) {
			List<int[]> cells = new ArrayList<>();
			for (int index : bough.blocks) {
				Block block = geometry.block(index);
				cells.add(new int[] {block.x(), block.z()});
			}
			grow(geometry, bough, cells, y, role, true);
		}
		for (Bough bough : boughs) {
			if (bough.lift && bough.length >= LONG && !bough.blocks.isEmpty()) {
				Block tip = null;
				for (int index : bough.blocks) {
					Block block = geometry.block(index);
					if (tip == null || bough.along(block.x(), block.z()) > bough.along(tip.x(), tip.z())) {
						tip = block;
					}
				}
				for (int up = 1; up <= p.tipLift() && !geometry.occupied(tip.x(), y + up, tip.z()); up++) {
					bough.blocks.add(geometry.add(tip.x(), y + up, tip.z(), role, Orientation.NONE, bough.id,
							null));
				}
			}
		}
		for (Bough bough : boughs) {
			droop(geometry, bough, y, role);
		}
	}

	/** Hang a long drooping fan's outer edge: the tip by the full droop, each block further in by one less. */
	private static void droop(Geometry geometry, Bough bough, int y, String role) {
		if (bough.droop == 0 || bough.length < LONG) {
			return;
		}
		for (int index : List.copyOf(bough.blocks)) {
			Block block = geometry.block(index);
			int hang = block.y() != y ? 0 : bough.droop - (int) (bough.length - bough.along(block.x(), block.z()));
			for (int down = 1; down <= hang && y - down >= 0 && !geometry.occupied(block.x(), y - down, block.z()); down++) {
				bough.blocks.add(geometry.add(block.x(), y - down, block.z(), role, Orientation.NONE, bough.id,
						null));
			}
		}
	}

	/**
	 * Grow from the trunk faces first, then from the spine through the rest of the fan. */
	private static void grow(Geometry geometry, Bough bough, List<int[]> starts, int y, String role, boolean widening) {
		ArrayDeque<int[]> open = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		for (int[] start : starts) {
			seen.add(Geometry.key(start[0], 0, start[1]));
			if (widening) {
				open.add(start);
			} else if (!geometry.occupied(start[0], y, start[1])) {
				place(geometry, bough, start, y, role);
				open.add(start);
			}
		}
		while (!open.isEmpty()) {
			int[] cell = open.poll();
			for (Face face : Face.HORIZONTAL) {
				int[] next = {cell[0] + face.dx, cell[1] + face.dz};
				if (!seen.add(Geometry.key(next[0], 0, next[1])) || geometry.occupied(next[0], y, next[1])) {
					continue;
				}
				if (bough.fits(next[0], next[1], widening ? bough.wide : NARROW)) {
					place(geometry, bough, next, y, role);
					open.add(next);
				}
			}
		}
	}

	private static void place(Geometry geometry, Bough bough, int[] cell, int y, String role) {
		bough.blocks.add(geometry.add(cell[0], y, cell[1], role, Orientation.NONE, bough.id, null));
	}

	/** The angle between two directions, in [0, pi]. */
	static double angleBetween(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, TAU));
	}

	private static final class Bough {
		final String id;
		final double angle;
		final double length;
		final boolean lift;
		final double wide;
		/** Blocks its outer edge hangs. */
		final int droop;
		/** Its block indices as they are placed. */
		final List<Integer> blocks = new ArrayList<>();
		private final double ux;
		private final double uz;

		Bough(String id, double angle, double length, boolean lift, double wide, int droop) {
			this.id = id;
			this.angle = angle;
			this.length = length;
			this.lift = lift;
			this.wide = wide;
			this.droop = droop;
			this.ux = StrictMath.cos(angle);
			this.uz = StrictMath.sin(angle);
		}

		double along(int x, int z) {
			return x * ux + z * uz;
		}

		private double across(int x, int z) {
			return Math.abs(z * ux - x * uz);
		}

		boolean fits(int x, int z, double halfWidth) {
			// Leave all four trunk faces to their assigned boughs.
			return Math.abs(x) + Math.abs(z) > 1 && x * x + z * z <= length * length
					&& along(x, z) > 0 && across(x, z) <= halfWidth;
		}
	}
}
