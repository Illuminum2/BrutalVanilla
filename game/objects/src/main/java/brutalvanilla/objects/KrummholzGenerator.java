package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Krummholz, the habit of a conifer in a wind-beaten place: a low, ragged mat of needles on the ground over stems
 * that creep downwind, with a one-sided leader standing out of some of them.
 */
final class KrummholzGenerator {
	/** The branch of the mat's needles; the stems are {@code s<n>}. */
	private static final String MAT = "mat";

	private KrummholzGenerator() {
	}

	static GeneratedObject generate(Definition definition, KrummholzProportions tree, GenerationRequest request) {
		String wood = definition.role("trunk");
		String surface = definition.role("surface");
		String needles = definition.role("needles");
		Geometry geometry = new Geometry();

		List<Integer> trunk = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		if (tree.hasWood()) {
			int top = tree.leader;
			for (int y = 0; y <= top; y++) {
				trunk.add(geometry.add(0, y, 0, wood, Orientation.Y, TreeGenerator.TRUNK, surface));
			}
			needle(geometry, 0, top + 1, 0, needles, TreeGenerator.TRUNK, trunk, foliage);
			// The wind leaves a leader needles on its lee side only, longest at its top.
			for (int y = 2; y <= top; y++) {
				needle(geometry, 1, y, 0, needles, TreeGenerator.TRUNK, trunk, foliage);
			}
			if (top > 1) {
				needle(geometry, 2, top, 0, needles, TreeGenerator.TRUNK, trunk, foliage);
			}
		}
		List<Branch> branches = new ArrayList<>();
		List<List<TreeProportions.Column>> stems = tree.stems();
		for (int stem = 0; stem < stems.size(); stem++) {
			List<Integer> logs = new ArrayList<>();
			TreeProportions.Column before = new TreeProportions.Column(0, 0);
			for (TreeProportions.Column column : stems.get(stem)) {
				int log = geometry.add(column.x(), 0, column.z(), wood, column.x() == before.x() ? Orientation.Z
						: Orientation.X, "s" + stem, surface);
				if (log >= 0) {
					logs.add(log);
				}
				before = column;
			}
			branches.add(new Branch("s" + stem, TreeGenerator.TRUNK, List.copyOf(logs)));
		}
		List<Integer> mat = new ArrayList<>();
		// Where a stem is the column's only block it shows bare.
		tree.tops().entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<TreeProportions.Column, Integer>
				top) -> top.getKey().x()).thenComparingInt(top -> top.getKey().z())).forEach(top -> {
			for (int y = 0; y < top.getValue(); y++) {
				needle(geometry, top.getKey().x(), y, top.getKey().z(), needles, MAT, mat, foliage);
			}
		});
		if (tree.hasWood()) {
			branches.add(new Branch(MAT, TreeGenerator.TRUNK, List.copyOf(mat)));
		} else {
			trunk.addAll(mat);
		}
		branches.addFirst(new Branch(TreeGenerator.TRUNK, null, List.copyOf(trunk)));

		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", tree.crownBase());
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, foliage.stream().sorted()
				.toList()), geometry.attachments(), null, Geometry.frozen(measures));
	}

	private static void needle(Geometry geometry, int x, int y, int z, String role, String branch,
			List<Integer> blocks, List<Integer> foliage) {
		int needle = geometry.add(x, y, z, role, Orientation.NONE, branch, null);
		if (needle >= 0) {
			blocks.add(needle);
			foliage.add(needle);
		}
	}
}
