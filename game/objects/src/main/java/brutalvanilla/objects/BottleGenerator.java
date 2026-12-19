package brutalvanilla.objects;

import brutalvanilla.objects.BottleProportions.Limb;
import brutalvanilla.objects.BottleProportions.Tuft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bottle trees ({@code tree}, {@code bottle}): a solid, fluted trunk far too thick for its height ends abruptly in a
 * few thick limbs, which fork into a wide, flat and open crown of small separate tufts. The old tree's skeleton is
 * drawn once per seed, and a younger tree shows the part of it below its crown ({@link BottleProportions}).
 */
final class BottleGenerator {
	/** How much narrower than its middle a tuft's top and its skirt are, in blocks. */
	private static final double TOP_INSET = 0.8;
	private static final double SKIRT_INSET = 0.6;

	private BottleGenerator() {
	}

	static GeneratedObject generate(Definition definition, BottleParameters p, GenerationRequest request, double age) {
		BottleProportions tree = new BottleProportions(p, request, age);
		Geometry geometry = new Geometry();
		String wood = definition.role("trunk");
		String surface = definition.role("surface");
		String leaves = definition.role("leaves");
		List<Integer> foliage = new ArrayList<>();
		if (tree.shoot()) {
			int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
			foliage.add(shoot);
			return result(request, tree, geometry, List.of(new Branch(TreeGenerator.TRUNK, null, List.of(shoot))), foliage);
		}

		Map<String, List<Integer>> owned = new HashMap<>();
		List<Integer> trunk = new ArrayList<>();
		for (int y = 0; y < tree.bole(); y++) {
			for (int[] cell : tree.layer(y)) {
				trunk.add(geometry.add(cell[0], y, cell[1], wood, Orientation.Y, TreeGenerator.TRUNK, surface));
			}
		}
		for (int[] cell : tree.roots()) {
			trunk.add(geometry.add(cell[0], 0, cell[1], definition.role("root"), Orientation.Y, TreeGenerator.TRUNK,
					surface));
		}
		owned.put(TreeGenerator.TRUNK, trunk);
		List<Limb> limbs = tree.limbs();
		for (Limb limb : limbs) {
			owned.put(limb.id(), limb(geometry, limb, wood, surface));
		}
		for (Tuft tuft : tree.tufts(limbs)) {
			tuft(geometry, tuft, leaves, owned.get(tuft.branch()), foliage);
		}

		List<Branch> branches = new ArrayList<>();
		branches.add(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));
		for (Limb limb : limbs) {
			branches.add(new Branch(limb.id(), limb.parent(), List.copyOf(owned.get(limb.id()))));
		}
		return result(request, tree, geometry, branches, foliage);
	}

	/** Places the part of a limb outside the trunk, two blocks wide and deep along its thick part. */
	private static List<Integer> limb(Geometry geometry, Limb limb, String wood, String surface) {
		List<Integer> blocks = new ArrayList<>();
		int besideX = limb.orientation() == Orientation.X ? 0 : 1;
		for (int i = 0; i < limb.path().size(); i++) {
			int[] cell = limb.path().get(i);
			int wide = i < limb.thick() ? 1 : 0;
			for (int side = 0; side <= wide; side++) {
				for (int down = 0; down <= wide; down++) {
					int index = geometry.add(cell[0] + side * besideX, cell[1] - down, cell[2] + side * (1 - besideX), wood,
							limb.orientation(), limb.id(), surface);
					if (index >= 0) {
						blocks.add(index);
					}
				}
			}
		}
		return blocks;
	}

	/** A flat cushion of leaves around an end: a full layer level with it and a smaller one on top. */
	private static void tuft(Geometry geometry, Tuft tuft, String leaves, List<Integer> blocks, List<Integer> foliage) {
		double radius = tuft.clump().radius();
		int y = tuft.end()[1];
		layer(geometry, tuft, y, radius, leaves, blocks, foliage);
		layer(geometry, tuft, y + 1, radius - TOP_INSET, leaves, blocks, foliage);
		if (tuft.skirt()) {
			layer(geometry, tuft, y - 1, radius - SKIRT_INSET, leaves, blocks, foliage);
		}
	}

	private static void layer(Geometry geometry, Tuft tuft, int y, double radius, String leaves, List<Integer> blocks,
			List<Integer> foliage) {
		int[] end = tuft.end();
		int span = (int) Math.ceil(Math.max(0, radius)) + 1;
		for (int x = end[0] - span; x <= end[0] + span; x++) {
			for (int z = end[2] - span; z <= end[2] + span; z++) {
				boolean over = x == end[0] && z == end[2];
				if (over || Math.hypot(x - tuft.clump().x(), z - tuft.clump().z()) <= radius) {
					int index = geometry.add(x, y, z, leaves, Orientation.NONE, tuft.branch(), null);
					if (index >= 0) {
						blocks.add(index);
						foliage.add(index);
					}
				}
			}
		}
	}

	private static GeneratedObject result(GenerationRequest request, BottleProportions tree, Geometry geometry,
			List<Branch> branches, List<Integer> foliage) {
		Map<String, Integer> measures = geometry.measures();
		measures.put("crown_base", tree.crownBase());
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}
}
