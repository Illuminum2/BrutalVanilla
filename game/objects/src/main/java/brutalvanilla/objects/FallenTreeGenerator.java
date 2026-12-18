package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A species' fallen tree (084): a log lying on the ground along x or z in the species' materials, in a condition drawn
 * from the species' weights. A fresh log keeps its bark, some broken branches and a few needles; a weathered one has
 * patches of exposed wood and short stubs; a decayed one is rotten and broken into fragments, and a missing fragment
 * offers no support.
 */
final class FallenTreeGenerator {
	/** Where along the log, from its base, the fallen crown starts: stubs grow only beyond it. */
	private static final double CROWN_START = 0.4;
	/** The chance of a stub on each side (left, right, up) of a crown block, fresh and weathered. */
	private static final double FRESH_STUB = 0.35;
	private static final double WEATHERED_STUB = 0.2;
	/** The chance a fresh stub keeps a needle block at its end. */
	private static final double NEEDLES = 0.3;
	/** The share of a weathered log's blocks that have lost their bark. */
	private static final double EXPOSED = 0.35;

	private FallenTreeGenerator() {
	}

	static GeneratedObject generate(Definition definition, FallenParameters f, GenerationRequest request) {
		long seed = request.seed();
		Rng rng = Rng.of(seed, "fallen");
		double draw = rng.nextDouble();
		Condition condition = request.condition() != null ? request.condition() : condition(f, draw);
		int length = rng.range(f.length());
		boolean alongX = rng.chance(0.5);
		Set<Integer> gaps = condition == Condition.DECAYED ? gaps(rng, length) : Set.of();
		Orientation axis = alongX ? Orientation.X : Orientation.Z;
		int start = -(length / 2);

		Geometry geometry = new Geometry();
		List<Integer> trunk = new ArrayList<>();
		for (int i = 0; i < length; i++) {
			if (gaps.contains(i)) {
				continue;
			}
			String role = switch (condition) {
				case FRESH -> definition.role("trunk");
				case WEATHERED -> Rng.of(seed, "bark", i).chance(EXPOSED) ? definition.role("exposed")
						: definition.role("trunk");
				case DECAYED -> definition.role("rotten");
			};
			String surface = role.equals(definition.role("trunk")) ? definition.role("surface") : role;
			trunk.add(geometry.add(alongX ? start + i : 0, 0, alongX ? 0 : start + i, role, axis,
					TreeGenerator.TRUNK, surface));
		}
		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));

		List<Integer> foliage = new ArrayList<>();
		if (f.brokenBranches() && condition != Condition.DECAYED) {
			for (int i = (int) Math.ceil(length * CROWN_START); i < length; i++) {
				for (int side = 0; side < 3; side++) {
					Rng stub = Rng.of(seed, "stub", i, side);
					if (!stub.chance(condition == Condition.FRESH ? FRESH_STUB : WEATHERED_STUB)) {
						continue;
					}
					String id = "stub" + i + "." + side;
					branches.add(new Branch(id, TreeGenerator.TRUNK, stub(geometry, definition, stub, condition,
							alongX, start + i, side, id, foliage)));
				}
			}
		}

		Map<String, Integer> measures = geometry.measures();
		measures.put("length", length);
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage),
				geometry.attachments(), condition, Geometry.frozen(measures));
	}

	/**
	 * A broken branch on side {@code side} (0 and 1 sideways, 2 up) of the log block at {@code along}: one or two
	 * blocks of wood across the log, fresh ones with an occasional needle block beyond the break.
	 */
	private static List<Integer> stub(Geometry geometry, Definition definition, Rng rng, Condition condition,
			boolean alongX, int along, int side, String id, List<Integer> foliage) {
		int dx = side == 2 ? 0 : alongX ? 0 : side == 0 ? -1 : 1;
		int dy = side == 2 ? 1 : 0;
		int dz = side == 2 ? 0 : alongX ? side == 0 ? -1 : 1 : 0;
		Orientation orientation = side == 2 ? Orientation.Y : alongX ? Orientation.Z : Orientation.X;
		String role = definition.role(condition == Condition.FRESH ? "trunk" : "exposed");
		String surface = condition == Condition.FRESH ? definition.role("surface") : role;
		int stubLength = condition == Condition.FRESH ? rng.range(1, 2) : 1;
		int x = alongX ? along : 0, z = alongX ? 0 : along;
		List<Integer> blocks = new ArrayList<>();
		for (int step = 1; step <= stubLength; step++) {
			int index = geometry.add(x + dx * step, dy * step, z + dz * step, role, orientation, id, surface);
			if (index < 0) {
				return blocks;
			}
			blocks.add(index);
		}
		if (condition == Condition.FRESH && rng.chance(NEEDLES)) {
			int step = stubLength + 1;
			int index = geometry.add(x + dx * step, dy * step, z + dz * step, definition.role("needles"),
					Orientation.NONE, id, null);
			if (index >= 0) {
				blocks.add(index);
				foliage.add(index);
			}
		}
		return blocks;
	}

	/** The condition {@code draw} in [0, 1) falls on, conditions in order with the species' weights. */
	private static Condition condition(FallenParameters f, double draw) {
		double total = 0;
		for (Condition condition : Condition.values()) {
			total += f.weight(condition);
		}
		double position = draw * total;
		Condition last = null;
		for (Condition condition : Condition.values()) {
			if (f.weight(condition) <= 0) {
				continue;
			}
			last = condition;
			position -= f.weight(condition);
			if (position < 0) {
				return condition;
			}
		}
		return last;
	}

	/** One or two missing fragments inside a decayed log, never at its ends. */
	private static Set<Integer> gaps(Rng rng, int length) {
		Set<Integer> gaps = new HashSet<>();
		if (length < 3) {
			return gaps;
		}
		int count = length >= 6 ? rng.range(1, 2) : 1;
		while (gaps.size() < count) {
			gaps.add(rng.range(1, length - 2));
		}
		return gaps;
	}
}
