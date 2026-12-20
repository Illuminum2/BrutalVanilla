package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The conifer species besides the fir: data only, told apart by size, each growing like the fir. */
class ConiferSpeciesTest {
	private static final List<String> SPECIES = List.of("aoa:spruce", "aoa:black_spruce", "aoa:white_spruce",
			"aoa:balsam_fir");
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};

	@Test
	void replaysAtTheThreeAges() {
		for (String species : SPECIES) {
			Examples.checkReplayAges(species, SEED);
		}
	}

	@Test
	void oldTreesRankByHeightAndTheBlackSpruceStaysSmall() {
		// Medians over the seeds at age 1: spruce > white spruce > fir > balsam fir > black spruce.
		List<String> ranked = List.of("aoa:spruce", "aoa:white_spruce", "aoa:fir", "aoa:balsam_fir",
				"aoa:black_spruce");
		for (int i = 1; i < ranked.size(); i++) {
			assertTrue(medianHeight(ranked.get(i - 1)) > medianHeight(ranked.get(i)), ranked.get(i - 1) + " over "
					+ ranked.get(i));
		}
		for (long seed : SEEDS) {
			assertTrue(tree("aoa:black_spruce", seed, 1.0).measures().get("height") < 12, "seed " + seed);
		}
	}

	@Test
	void olderTreesKeepTheTrunkAndEveryBoughOnItsTier() {
		for (String species : SPECIES) {
			for (long seed : SEEDS) {
				Set<Block> earlierLogs = Set.of();
				Map<String, Integer> earlierTiers = Map.of();
				for (double age : new double[] {0.25, 0.65, 1.0}) {
					GeneratedObject tree = tree(species, seed, age);
					Set<Block> logs = tree.blocks().stream().filter(block -> block.role().equals("wood"))
							.collect(Collectors.toSet());
					Map<String, Integer> tiers = tree.tree().branches().stream()
							.filter(branch -> !branch.blocks().isEmpty())
							.collect(Collectors.toMap(Branch::id, branch -> tree.blocks().get(branch.blocks()
									.getFirst()).y()));
					assertTrue(logs.containsAll(earlierLogs), species + " trunk at " + age + ", seed " + seed);
					for (var bough : earlierTiers.entrySet()) {
						if (!bough.getKey().equals(TreeGenerator.TRUNK) && tiers.containsKey(bough.getKey())) {
							assertTrue(tiers.get(bough.getKey()).equals(bough.getValue()), species + " " + bough
									.getKey() + " at " + age + ", seed " + seed);
						}
					}
					earlierLogs = logs;
					earlierTiers = tiers;
				}
			}
		}
	}

	@Test
	void theTipsOfSpruceAndBalsamFirAreCovered() {
		for (String species : List.of("aoa:spruce", "aoa:balsam_fir")) {
			for (long seed : SEEDS) {
				for (double age : new double[] {0.25, 0.65, 1.0}) {
					GeneratedObject tree = tree(species, seed, age);
					int height = tree.measures().get("height");
					assertTrue(tree.blocks().stream().filter(block -> block.y() == height - 2).count() == 5, species
							+ " at " + age + ", seed " + seed + ": a bare spike");
				}
			}
		}
	}

	@Test
	void aBlackSprucesTrunkIsMostlyCovered() {
		int sides = 0;
		int covered = 0;
		for (long seed : SEEDS) {
			GeneratedObject tree = tree("aoa:black_spruce", seed, 1.0);
			Set<Long> needles = tree.blocks().stream().filter(block -> block.role().equals("foliage"))
					.map(block -> Geometry.key(block.x(), block.y(), block.z())).collect(Collectors.toSet());
			for (Block log : tree.blocks()) {
				if (log.role().equals("wood") && log.y() >= tree.measures().get("clearance")) {
					for (Face face : Face.HORIZONTAL) {
						sides++;
						covered += needles.contains(Geometry.key(face.dx, log.y(), face.dz)) ? 1 : 0;
					}
				}
			}
		}
		// Not all of it: the gaps are what makes the spindle ragged.
		assertTrue(covered > 0.8 * sides && covered < sides, covered + " of " + sides + " sides");
	}

	@Test
	void everySpeciesFalls() {
		for (String species : SPECIES) {
			GeneratedObject log = Examples.BUNDLED.generate(new GenerationRequest(species, SEED, null, Map.of(),
					Form.FALLEN, null));
			assertFalse(log.blocks().isEmpty(), species);
		}
	}

	private static double medianHeight(String species) {
		int[] heights = Arrays.stream(SEEDS).mapToInt(seed -> tree(species, seed, 1.0).measures().get("height"))
				.sorted().toArray();
		return heights[heights.length / 2];
	}

	private static GeneratedObject tree(String species, long seed, double age) {
		return Examples.BUNDLED.generate(new GenerationRequest(species, seed, age, Map.of(), Form.STANDING, null));
	}
}
