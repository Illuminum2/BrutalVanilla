package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What is left standing of a broken tree, for every tree shape: the {@code stump} broken off near the ground and the
 * {@code broken} trunk that snapped higher up. Both are cut out of the species' own standing tree at a mature age, so
 * they keep its trunk thickness, lean and roots. One column of the trunk, the spine, reaches the break and the others
 * end lower, so a thick trunk thins towards a jagged top; a tree without a root foot of its own gets a small flare.
 * Fresh wood is bare only at the break, weathered wood loses its bark from the top down, and decayed wood is rotten.
 */
final class BrokenTreeGenerator {
	/** The age of the standing tree the remains come from. */
	private static final Range AGE = new Range(0.65, 1);
	/** A stump's height in blocks, from a slim trunk and from one that is thick or has a foot of its own. */
	private static final IntRange STUMP = new IntRange(1, 3);
	private static final IntRange THICK_STUMP = new IntRange(2, 4);
	/** The least height of a broken trunk, and the most as a share of the standing tree's height. */
	private static final int BROKEN_MIN = 3;
	private static final double BROKEN_MOST = 0.5;
	/** How high a thick trunk's outer columns reach at least, as a share of the height of the break. */
	private static final double OUTER_FROM = 0.35;
	/** How many blocks must touch the ground where the species stands on a foot of its own. */
	private static final int FOOTING = 3;
	/** More root blocks than this are a foot of the species' own, which needs no flare. */
	private static final int OWN_FOOT = 4;
	/** The chance of a flare on each side of a stump, and of a broken trunk. */
	private static final double STUMP_FLARE = 0.75;
	private static final double BROKEN_FLARE = 0.45;
	/** The chance a decayed stump is hollow. */
	private static final double HOLLOW = 0.5;
	/** Where stubs start, as a share of the height of the break, and their chance per log side. */
	private static final double STUBS_FROM = 0.4;
	private static final double FRESH_STUB = 0.2;
	private static final double WEATHERED_STUB = 0.12;
	/** The chance a weathered log is bare at the ground and at the break. */
	private static final Range EXPOSED = new Range(0.1, 0.8);

	private final Definition definition;
	private final GenerationRequest request;
	private final long seed;
	private final boolean stump;
	private final Condition condition;
	private final Geometry geometry = new Geometry();
	private final Map<Long, Block> trunk = new LinkedHashMap<>();
	private final Map<Long, Block> roots = new LinkedHashMap<>();

	private BrokenTreeGenerator(Definition definition, GeneratedObject standing, GenerationRequest request) {
		this.definition = definition;
		this.request = request;
		seed = request.seed();
		stump = request.form() == Form.STUMP;
		condition = request.condition() != null ? request.condition()
				: Condition.draw(definition.conditions(), Rng.of(seed, "broken condition").nextDouble());
		String root = definition.role("root");
		Set<Integer> foliage = new HashSet<>(standing.tree().foliage());
		Set<Integer> stem = new HashSet<>(standing.tree().branches().getFirst().blocks());
		for (int i = 0; i < standing.blocks().size(); i++) {
			Block block = standing.blocks().get(i);
			long key = Geometry.key(block.x(), block.y(), block.z());
			if (block.role().equals(root)) {
				roots.put(key, block);
			} else if (stem.contains(i) && !foliage.contains(i)) {
				trunk.put(key, block);
			}
		}
	}

	/** The request for the standing tree the remains of {@code seed} are cut out of. */
	static GenerationRequest standing(GenerationRequest request) {
		return GenerationRequest.of(request.definition(), request.seed(), Rng.of(request.seed(), "broken age").range(AGE));
	}

	/** The remains of {@code standing}, the object of {@link #standing(GenerationRequest)}. */
	static GeneratedObject generate(Definition definition, GeneratedObject standing, GenerationRequest request) {
		return new BrokenTreeGenerator(definition, standing, request).build(standing.measures().get("height"));
	}

	private GeneratedObject build(int standingHeight) {
		Rng rng = Rng.of(seed, stump ? "stump" : "broken");
		int foot = trunk.values().stream().mapToInt(Block::y).min().orElseThrow();
		boolean thick = trunk.values().stream().filter(block -> block.y() == foot).count() > 1;
		boolean ownFoot = roots.size() > OWN_FOOT;
		int height = stump ? rng.range(thick || ownFoot ? THICK_STUMP : STUMP)
				: rng.range(BROKEN_MIN, Math.max(BROKEN_MIN, (int) (standingHeight * BROKEN_MOST)));

		Map<Long, Block> kept = cut(height);
		// Stilt roots carry the trunk above the ground: the break lies above enough of them to stand on.
		while (grounded(kept) < (ownFoot ? FOOTING : 1) && height < standingHeight) {
			height++;
			kept = cut(height);
		}
		List<int[]> spine = spine(height);
		// On stilts the heart holds the roots together, so it stays.
		boolean hollow = stump && foot <= 0 && condition == Condition.DECAYED && rng.chance(HOLLOW);
		if (!ownFoot) {
			flare(kept, height, hollow);
		}
		if (hollow) {
			// The heart has rotted down to the ground inside the collar of the roots.
			kept.values().removeIf(block -> block.y() > 0
					&& trunk.containsKey(Geometry.key(block.x(), block.y(), block.z())));
		}
		List<Integer> blocks = place(kept, height);
		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(blocks)));
		if (!stump && condition != Condition.DECAYED) {
			stubs(spine, height, branches);
		}
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, List.of()),
				geometry.attachments(), condition, Geometry.frozen(geometry.measures()));
	}

	private static long grounded(Map<Long, Block> blocks) {
		return blocks.values().stream().filter(block -> block.y() <= 0).count();
	}

	/**
	 * The wood below a break at {@code height}: the spine up to it, the trunk's other columns each to a height of its
	 * own, and the roots, as far as they still hang together with the spine.
	 */
	private Map<Long, Block> cut(int height) {
		Map<Long, Block> below = new LinkedHashMap<>();
		List<int[]> spine = spine(height);
		for (int[] cell : spine) {
			below.put(Geometry.key(cell[0], cell[1], cell[2]),
					new Block(cell[0], cell[1], cell[2], definition.role("trunk"), Orientation.Y));
		}
		for (Map.Entry<Long, Block> entry : trunk.entrySet()) {
			Block block = entry.getValue();
			int least = Math.max(1, (int) Math.round(height * OUTER_FROM));
			int end = Rng.of(seed, "column", block.x(), block.z()).range(least, Math.max(least, height - 1));
			if (block.y() < end) {
				below.putIfAbsent(entry.getKey(), block);
			}
		}
		for (Map.Entry<Long, Block> entry : roots.entrySet()) {
			if (entry.getValue().y() < Math.max(1, height - 1)) {
				below.putIfAbsent(entry.getKey(), entry.getValue());
			}
		}
		Map<Long, Block> kept = new LinkedHashMap<>();
		ArrayDeque<Block> open = new ArrayDeque<>();
		int[] start = spine.getFirst();
		long startKey = Geometry.key(start[0], start[1], start[2]);
		kept.put(startKey, below.get(startKey));
		open.add(below.get(startKey));
		while (!open.isEmpty()) {
			Block block = open.poll();
			for (Face face : Face.values()) {
				long next = Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz);
				if (below.containsKey(next) && kept.putIfAbsent(next, below.get(next)) == null) {
					open.add(below.get(next));
				}
			}
		}
		return kept;
	}

	/**
	 * The shortest way up through the trunk from its foot to the block below {@code height}. Above a low fork one
	 * leader carries on straight up.
	 */
	private List<int[]> spine(int height) {
		Block foot = null;
		for (Block block : trunk.values()) {
			if (foot == null || block.y() < foot.y() || block.y() == foot.y()
					&& Math.abs(block.x()) + Math.abs(block.z()) < Math.abs(foot.x()) + Math.abs(foot.z())) {
				foot = block;
			}
		}
		Map<Long, Block> from = new HashMap<>();
		ArrayDeque<Block> open = new ArrayDeque<>(List.of(foot));
		from.put(Geometry.key(foot.x(), foot.y(), foot.z()), foot);
		Block top = foot;
		while (!open.isEmpty() && top.y() < height - 1) {
			Block block = open.poll();
			if (block.y() > top.y()) {
				top = block;
			}
			for (Face face : Face.values()) {
				Block next = trunk.get(Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz));
				if (next != null && from.putIfAbsent(Geometry.key(next.x(), next.y(), next.z()), block) == null) {
					open.add(next);
				}
			}
		}
		List<int[]> spine = new ArrayList<>();
		for (Block at = top; ; at = from.get(Geometry.key(at.x(), at.y(), at.z()))) {
			spine.addFirst(new int[] {at.x(), at.y(), at.z()});
			if (at == foot) {
				break;
			}
		}
		for (int y = top.y() + 1; y < height; y++) {
			spine.add(new int[] {top.x(), y, top.z()});
		}
		return spine;
	}

	/** Root flares against the sides of a foot without one, uneven in height; they ring a hollow stump. */
	private void flare(Map<Long, Block> kept, int height, boolean hollow) {
		for (Block block : List.copyOf(kept.values())) {
			if (block.y() != 0 || !trunk.containsKey(Geometry.key(block.x(), 0, block.z()))) {
				continue;
			}
			for (Face face : Face.HORIZONTAL) {
				Rng rng = Rng.of(seed, "flare", block.x(), block.z(), face.ordinal());
				if (!rng.chance(stump ? STUMP_FLARE : BROKEN_FLARE) && !hollow) {
					continue;
				}
				int x = block.x() + face.dx, z = block.z() + face.dz;
				int rise = hollow ? rng.range(1, 2) : rng.range(1, Math.clamp(height - 1, 1, 2));
				for (int y = 0; y < rise; y++) {
					kept.putIfAbsent(Geometry.key(x, y, z), new Block(x, y, z, definition.role("root"), Orientation.Y));
				}
			}
		}
	}

	/** Places the remains in the condition's materials; where nothing stands on a trunk log, its broken end is bare. */
	private List<Integer> place(Map<Long, Block> kept, int height) {
		String root = definition.role("root");
		List<Integer> blocks = new ArrayList<>();
		for (Block block : kept.values()) {
			boolean end = !block.role().equals(root)
					&& !kept.containsKey(Geometry.key(block.x(), block.y() + 1, block.z()));
			double share = Math.clamp((double) block.y() / Math.max(1, height - 1), 0, 1);
			boolean bare = end || condition == Condition.WEATHERED
					&& Rng.of(seed, "bark", block.x(), block.y(), block.z())
							.chance(EXPOSED.min() + (EXPOSED.max() - EXPOSED.min()) * share);
			String role = condition == Condition.DECAYED ? definition.role("rotten")
					: bare ? definition.role("exposed") : block.role();
			blocks.add(geometry.add(block.x(), block.y(), block.z(), role, block.orientation(), TreeGenerator.TRUNK,
					role.equals(block.role()) ? definition.role("surface") : role));
		}
		return blocks;
	}

	/** Bare broken branches on the upper part of the spine, at least one where a side is free, none at the break. */
	private void stubs(List<int[]> spine, int height, List<Branch> branches) {
		List<int[]> sides = new ArrayList<>();
		for (int[] cell : spine) {
			if (cell[1] < Math.max(1, Math.round(height * STUBS_FROM)) || cell[1] >= height - 1) {
				continue;
			}
			for (int side = 0; side < Face.HORIZONTAL.length; side++) {
				Face face = Face.HORIZONTAL[side];
				if (!geometry.occupied(cell[0] + face.dx, cell[1], cell[2] + face.dz)) {
					sides.add(new int[] {cell[0], cell[1], cell[2], side});
				}
			}
		}
		if (sides.isEmpty()) {
			return;
		}
		int sure = Rng.of(seed, "stubs").range(0, sides.size() - 1);
		for (int i = 0; i < sides.size(); i++) {
			int[] at = sides.get(i);
			Rng rng = Rng.of(seed, "stub", at[1], at[3]);
			if (!rng.chance(condition == Condition.FRESH ? FRESH_STUB : WEATHERED_STUB) && i != sure) {
				continue;
			}
			Face face = Face.HORIZONTAL[at[3]];
			String role = definition.role(condition == Condition.FRESH ? "trunk" : "exposed");
			String id = "stub" + at[1] + "." + at[3];
			int index = geometry.add(at[0] + face.dx, at[1], at[2] + face.dz, role,
					face.dx != 0 ? Orientation.X : Orientation.Z, id,
					condition == Condition.FRESH ? definition.role("surface") : role);
			branches.add(new Branch(id, TreeGenerator.TRUNK, List.of(index)));
		}
	}
}
