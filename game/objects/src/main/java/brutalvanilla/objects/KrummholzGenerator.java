package brutalvanilla.objects;

import brutalvanilla.objects.KrummholzProportions.Cell;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Krummholz, the habit of a conifer in a wind-beaten place: short stems that the wind has bent over to the east, with
 * their needles in the lee.
 */
final class KrummholzGenerator {
	/** The branch of the needles; the stems after the first are {@code s<n>}. */
	private static final String CROWN = "crown";

	private KrummholzGenerator() {
	}

	static GeneratedObject generate(Definition definition, KrummholzProportions tree, GenerationRequest request) {
		// The wood is bark all round: a stem that turns at every other block shows no end grain.
		String bark = definition.role("surface");
		Geometry geometry = new Geometry();

		List<Branch> branches = new ArrayList<>();
		List<List<Cell>> stems = tree.stems();
		for (int stem = 0; stem < stems.size(); stem++) {
			String branch = stem == 0 ? TreeGenerator.TRUNK : "s" + stem;
			List<Integer> logs = new ArrayList<>();
			Cell before = null;
			for (Cell cell : stems.get(stem)) {
				Orientation grain = before == null || before.y() < cell.y() ? Orientation.Y
						: before.x() < cell.x() ? Orientation.X : Orientation.Z;
				int log = geometry.add(cell.x(), cell.y(), cell.z(), bark, grain, branch, bark);
				if (log >= 0) {
					logs.add(log);
				}
				before = cell;
			}
			branches.add(new Branch(branch, stem == 0 ? null : TreeGenerator.TRUNK, List.copyOf(logs)));
		}

		String needles = definition.role("needles");
		String crown = stems.isEmpty() ? TreeGenerator.TRUNK : CROWN;
		List<Integer> foliage = new ArrayList<>();
		for (Cell cell : tree.needles()) {
			foliage.add(geometry.add(cell.x(), cell.y(), cell.z(), needles, Orientation.NONE, crown, null));
		}
		branches.add(new Branch(crown, stems.isEmpty() ? null : TreeGenerator.TRUNK, List.copyOf(foliage)));

		Map<String, Integer> measures = geometry.measures();
		measures.put("clearance", tree.crownBase());
		return new GeneratedObject(request, geometry.blocks(), new TreeStructure(branches, List.copyOf(foliage)),
				geometry.attachments(), null, Geometry.frozen(measures));
	}
}
