package brutalvanilla.objects;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stilt trees ({@code tree}, {@code stilt}): a short, crooked trunk raised on arching roots, with limbs that end in
 * leaf clumps. The trunk starts {@code base} blocks above the ground; roots leave it in generations, each later one
 * higher up and further out, and come down to the ground and into the bed. A buttressed species fills the space
 * under its roots instead. Limbs {@code b<i>} are anchored to heights from the trunk's base, roots
 * {@code r<generation>.<root>} appear at an age drawn once per seed, so an older tree keeps the trunk, every root and
 * every limb; limbs below the shed line keep their ID with no blocks.
 */
final class StiltGenerator {
	/** The share of a clump's radius inside which no leaf is left out. */
	private static final double SOLID = 0.6;
	/** How much less often a leaf is left out on the crown's upper side than on its underside. */
	private static final double UPPER_RAGGED = 0.3;

	private StiltGenerator() {
	}

	static GeneratedObject generate(Definition definition, StiltParameters p, GenerationRequest request,
			double age) {
		StiltProportions proportions = new StiltProportions(p, request, age);
		Tree tree = new Tree(definition, request.seed());
		tree.place(TreeGenerator.TRUNK, "trunk", proportions.trunk());
		for (StiltProportions.Root root : proportions.roots()) {
			tree.branches.put(root.id(), new ArrayList<>());
			tree.place(root.id(), "root", root.steps());
			if (p.buttress()) {
				tree.buttress(root.id());
			}
		}
		List<Pad> pads = new ArrayList<>();
		pads.add(new Pad(TreeGenerator.TRUNK, proportions.trunkClump()));
		for (StiltProportions.Limb limb : proportions.limbs()) {
			tree.branches.put(limb.id(), new ArrayList<>());
			tree.place(limb.id(), "branch", limb.steps());
			if (limb.clump() != null) {
				pads.add(new Pad(limb.id(), limb.clump()));
			}
		}
		tree.leaves(p, pads);

		Map<String, Integer> measures = tree.geometry.measures();
		measures.put("rise", proportions.base);
		return new GeneratedObject(request, tree.geometry.blocks(), tree.structure(), tree.geometry.attachments(),
				null, Geometry.frozen(measures));
	}

	/** A leaf clump and the branch that carries it. */
	private record Pad(String branch, TreeProportions.Clump clump) {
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
		 * The crown is the union of rounded clumps, the one over the trunk and one at each limb's tip, flattened to
		 * the species' height and made lumpy by a coarse noise. Leaves near a clump's surface are left out now and
		 * then, mostly underneath, and a few leaves hang below the underside. A leaf belongs to the clump it lies
		 * deepest in. Only leaves joined to wood through other leaves are kept, so nothing floats.
		 */
		void leaves(StiltParameters p, List<Pad> pads) {
			Map<Long, String> owner = new LinkedHashMap<>();
			Map<Long, Double> depth = new HashMap<>();
			Map<Long, int[]> cells = new LinkedHashMap<>();
			for (Pad held : pads) {
				TreeProportions.Clump pad = held.clump();
				double tall = Math.min(pad.radius(), p.padHeight() + 0.5);
				int across = (int) Math.ceil(pad.radius() * (1 + p.lumps()));
				int up = (int) Math.ceil(tall * (1 + p.lumps()));
				for (int y = (int) Math.floor(pad.y()) - up; y <= (int) Math.ceil(pad.y()) + up; y++) {
					for (int x = (int) pad.x() - across; x <= (int) pad.x() + across; x++) {
						for (int z = (int) pad.z() - across; z <= (int) pad.z() + across; z++) {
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
								owner.put(key, held.branch());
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

		/** Lays wood along steps; taken positions are passed through. */
		private void place(String branch, String slot, List<StiltProportions.Step> steps) {
			for (StiltProportions.Step step : steps) {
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
	}
}
