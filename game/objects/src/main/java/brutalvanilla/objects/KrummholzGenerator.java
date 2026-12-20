package brutalvanilla.objects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Krummholz, the habit of a conifer in a wind-beaten place: a low, dense mat of needles on the ground over stems
 * that creep downwind, with a one-sided leader standing out of some of them.
 */
final class KrummholzGenerator {
	/** The branch of the mat's needles; the stems are {@code s<n>}. */
	private static final String MAT = "mat";
	private static final int LONGEST_FLAG = 3;

	private KrummholzGenerator() {
	}

	static GeneratedObject generate(Definition definition, KrummholzProportions tree, GenerationRequest request) {
		// The wood is bark all round: no end grain shines through the needles.
		String bark = definition.role("surface");
		String needles = definition.role("needles");
		Geometry geometry = new Geometry();

		List<Integer> trunk = new ArrayList<>();
		List<Integer> foliage = new ArrayList<>();
		if (tree.hasWood()) {
			int top = tree.leader;
			for (int y = 0; y <= top; y++) {
				trunk.add(geometry.add(0, y, 0, bark, Orientation.Y, TreeGenerator.TRUNK, bark));
			}
			needle(geometry, 0, top + 1, 0, needles, TreeGenerator.TRUNK, trunk, foliage);
			// The wind leaves a leader a thin coat of needles and a flag on its lee side, longest at its foot.
			for (int y = 1; y <= top; y++) {
				for (Face face : Face.HORIZONTAL) {
					needle(geometry, face.dx, y, face.dz, needles, TreeGenerator.TRUNK, trunk, foliage);
				}
				for (int x = 2; x <= Math.min(LONGEST_FLAG, top + 1 - y); x++) {
					needle(geometry, x, y, 0, needles, TreeGenerator.TRUNK, trunk, foliage);
				}
			}
		}
		List<Branch> branches = new ArrayList<>();
		List<List<TreeProportions.Column>> stems = tree.stems();
		for (int stem = 0; stem < stems.size(); stem++) {
			List<Integer> logs = new ArrayList<>();
			for (TreeProportions.Column column : stems.get(stem)) {
				int log = geometry.add(column.x(), 0, column.z(), bark, Orientation.X, "s" + stem, bark);
				if (log >= 0) {
					logs.add(log);
				}
			}
			branches.add(new Branch("s" + stem, TreeGenerator.TRUNK, List.copyOf(logs)));
		}
		List<Integer> mat = new ArrayList<>();
		tree.tops().forEach((column, top) -> {
			for (int y = -KrummholzProportions.skirt(column); y < top; y++) {
				needle(geometry, column.x(), y, column.z(), needles, MAT, mat, foliage);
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
