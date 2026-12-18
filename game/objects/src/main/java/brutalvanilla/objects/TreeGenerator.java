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

	private static final double TAU = 2 * Math.PI;
	/** How far a tier's rotation strays from half a slot past the tier below, in slots. */
	private static final double STAGGER = 0.2;
	/** How far a bough strays from its slot's angle, in slots. */
	private static final double JITTER = 0.15;
	/** Half a fan's width where it is narrow: one block straight out, a stair of two on a diagonal. */
	private static final double NARROW = 0.75;
	/** Fans at least this long widen in the middle and may lift their tip. */
	private static final int LONG = 3;

	private TreeGenerator() {
	}

	static GeneratedObject generate(Definition definition, ConiferParameters p, GenerationRequest request,
			double age) {
		long seed = request.seed();
		int height = (int) Math.max(1, Math.round(p.height().at(age)));
		double radius = p.radius().at(age);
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
		branches.add(new Branch(TRUNK, null, List.copyOf(trunk)));

		double rotation = Rng.of(seed, "rotation").nextDouble() * TAU;
		int y = p.clearance().get(ConiferParameters.OPEN);
		for (int tier = 0; y <= trunkTop; tier++) {
			Rng tierRng = Rng.of(seed, "tier", tier);
			int boughs = tierRng.range(p.perTier());
			int spacing = tierRng.range(p.tierSpacing());
			rotation += (0.5 + tierRng.range(-STAGGER, STAGGER)) * TAU / boughs;
			if (y >= clearance) {
				double crown = (double) (y - clearance) / Math.max(1, height - 1 - clearance);
				double local = radius * p.profile().at(crown);
				List<Bough> tierBoughs = new ArrayList<>();
				for (int slot = 0; slot < boughs; slot++) {
					Rng boughRng = Rng.of(seed, "bough", tier, slot);
					double reach = boughRng.range(p.reach());
					double angle = rotation + (slot + boughRng.range(-JITTER, JITTER)) * TAU / boughs;
					boolean lift = boughRng.chance(p.liftChance());
					int length = radius < 0.5 ? 0 : (int) Math.max(1, Math.round(reach * local));
					tierBoughs.add(new Bough("b" + tier + "." + slot, angle, length, lift,
							(p.maxWidth() - 1) / 2.0 + 0.25));
				}
				addTier(geometry, p, y, tierBoughs, needles);
				for (Bough bough : tierBoughs) {
					branches.add(new Branch(bough.id, TRUNK, List.copyOf(bough.blocks)));
					foliage.addAll(bough.blocks);
				}
			}
			y += spacing;
		}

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

	/** Blocks below the lowest needles: young trees keep the open skirt, which rises in a stand as they mature. */
	private static int clearance(ConiferParameters p, String stand, double age) {
		int open = p.clearance().get(ConiferParameters.OPEN);
		double t = (age - p.skirtRise().min()) / (p.skirtRise().max() - p.skirtRise().min());
		t = Math.clamp(t, 0.0, 1.0);
		return (int) Math.round(open + (p.clearance().get(stand) - open) * t);
	}

	/**
	 * One tier's flat needle fans at height {@code y}, each out from the trunk along its bough's angle: first every
	 * bough's spine, one block across (a stair of two on a diagonal) and a single block at the tip, then the widening
	 * in the middle of long fans, which keeps a gap to the other fans of the tier so wedges of air stay between them.
	 * Each of the four blocks beside the trunk starts the bough nearest in angle, so every block has a face-connected
	 * path through its own fan to the trunk. A bough that gets none of them keeps its identity but shows nothing.
	 */
	private static void addTier(Geometry geometry, ConiferParameters p, int y, List<Bough> boughs, String role) {
		Map<Long, Bough> owners = new HashMap<>();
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
			if (nearest != null) {
				roots.computeIfAbsent(nearest, bough -> new ArrayList<>()).add(new int[] {face.dx, face.dz});
			}
		}
		for (Bough bough : boughs) {
			grow(geometry, owners, bough, roots.getOrDefault(bough, List.of()), y, role, false);
		}
		for (Bough bough : boughs) {
			List<int[]> cells = new ArrayList<>();
			for (int index : bough.blocks) {
				Block block = geometry.block(index);
				cells.add(new int[] {block.x(), block.z()});
			}
			grow(geometry, owners, bough, cells, y, role, true);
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
	}

	/**
	 * Grows {@code bough} from {@code starts} through free cells of its spine or, when {@code widening}, of its wide
	 * part, where a cell beside another bough's fan stays empty.
	 */
	private static void grow(Geometry geometry, Map<Long, Bough> owners, Bough bough, List<int[]> starts, int y,
			String role, boolean widening) {
		ArrayDeque<int[]> open = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		for (int[] start : starts) {
			seen.add(Geometry.key(start[0], 0, start[1]));
			if (widening) {
				open.add(start);
			} else if (!geometry.occupied(start[0], y, start[1])) {
				place(geometry, owners, bough, start, y, role);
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
				boolean fits = widening ? bough.wide(next[0], next[1]) && !besideOther(owners, bough, next)
						: bough.spine(next[0], next[1]);
				if (fits) {
					place(geometry, owners, bough, next, y, role);
					open.add(next);
				}
			}
		}
	}

	private static void place(Geometry geometry, Map<Long, Bough> owners, Bough bough, int[] cell, int y, String role) {
		bough.blocks.add(geometry.add(cell[0], y, cell[1], role, Orientation.NONE, bough.id, null));
		owners.put(Geometry.key(cell[0], 0, cell[1]), bough);
	}

	private static boolean besideOther(Map<Long, Bough> owners, Bough bough, int[] cell) {
		for (Face face : Face.HORIZONTAL) {
			Bough other = owners.get(Geometry.key(cell[0] + face.dx, 0, cell[1] + face.dz));
			if (other != null && other != bough) {
				return true;
			}
		}
		return false;
	}

	/** The angle between two directions, in [0, pi]. */
	private static double angleBetween(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, TAU));
	}

	/**
	 * One bough of a tier and the cells its fan may fill, by their distance along the bough and across it: the spine is
	 * one block across ({@link #NARROW}) and a single block at the tip; a long fan widens to {@code wide} on either side
	 * in the middle.
	 */
	private static final class Bough {
		final String id;
		final double angle;
		final int length;
		final boolean lift;
		final double wide;
		/** Its block indices as they are placed. */
		final List<Integer> blocks = new ArrayList<>();
		private final double ux;
		private final double uz;

		Bough(String id, double angle, int length, boolean lift, double wide) {
			this.id = id;
			this.angle = angle;
			this.length = length;
			this.lift = lift;
			this.wide = wide;
			this.ux = StrictMath.cos(angle);
			this.uz = StrictMath.sin(angle);
		}

		double along(int x, int z) {
			return x * ux + z * uz;
		}

		private double across(int x, int z) {
			return Math.abs(z * ux - x * uz);
		}

		boolean spine(int x, int z) {
			double along = along(x, z);
			if (along <= 0.5 || along > length + 0.5) {
				return false;
			}
			boolean tip = along > 1.5 && along > length - 0.5;
			return across(x, z) <= (tip ? 0.5 : NARROW);
		}

		boolean wide(int x, int z) {
			double along = along(x, z);
			return length >= LONG && along >= 1.5 && along <= length - 0.5 && across(x, z) <= wide;
		}
	}
}
