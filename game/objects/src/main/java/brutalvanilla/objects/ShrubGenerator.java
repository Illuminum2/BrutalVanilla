package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shrub trees ({@code tree}, {@code shrub}): a thicket of several thin stems of uneven height that stand close
 * together, lean outwards and end in small masses of leaves, with no main trunk ({@link ShrubProportions}).
 */
final class ShrubGenerator {
	private ShrubGenerator() {
	}

	static GeneratedObject generate(Definition definition, ShrubParameters p, GenerationRequest request, double age) {
		ShrubProportions shrub = new ShrubProportions(p, request, age);
		Geometry geometry = new Geometry();
		String leaves = definition.role("leaves");
		Map<String, List<Integer>> owned = new HashMap<>();
		List<Integer> foliage = new ArrayList<>();
		for (ShrubProportions.Stem stem : shrub.stems()) {
			owned.put(stem.id(), stem(geometry, stem, definition));
		}
		if (shrub.shoot()) {
			int shoot = geometry.add(0, 0, 0, leaves, Orientation.NONE, TreeGenerator.TRUNK, null);
			owned.get(TreeGenerator.TRUNK).add(shoot);
			foliage.add(shoot);
		} else {
			for (LeafCrown.Leaf leaf : shrub.leaves().leaves()) {
				int index = geometry.add(leaf.x(), leaf.y(), leaf.z(), leaves, Orientation.NONE, leaf.branch(), null);
				if (index >= 0) {
					owned.get(leaf.branch()).add(index);
					foliage.add(index);
				}
			}
		}
		List<Branch> branches = shrub.stems().stream().map(stem -> new Branch(stem.id(),
				stem.id().equals(TreeGenerator.TRUNK) ? null : TreeGenerator.TRUNK, List.copyOf(owned.get(stem.id()))))
				.toList();
		Map<String, Integer> measures = geometry.measures();
		measures.put("crown_base", shrub.crownBase());
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, List.copyOf(foliage)),
				geometry.attachments(), null, Geometry.frozen(measures));
	}

	/** Places a stem's logs, upright where it climbs and lying where it steps outwards. */
	private static List<Integer> stem(Geometry geometry, ShrubProportions.Stem stem, Definition definition) {
		boolean first = stem.id().equals(TreeGenerator.TRUNK);
		List<Integer> blocks = new ArrayList<>();
		int[] below = null;
		for (int[] cell : stem.path()) {
			Orientation grain = below == null || cell[1] > below[1] ? Orientation.Y
					: cell[0] != below[0] ? Orientation.X : Orientation.Z;
			int index = geometry.add(cell[0], cell[1], cell[2], definition.role(first ? "trunk" : "branch"), grain,
					stem.id(), definition.role("surface"));
			if (index >= 0) {
				blocks.add(index);
			}
			below = cell;
		}
		return blocks;
	}
}
