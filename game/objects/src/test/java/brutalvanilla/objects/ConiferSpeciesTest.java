package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The conifer species besides the fir: data only, told apart by size and habit, each growing like the fir. */
class ConiferSpeciesTest {
	private static final List<String> SPECIES = List.of("aoa:spruce", "aoa:black_spruce", "aoa:white_spruce",
			"aoa:balsam_fir", "aoa:larch", "aoa:sitka_spruce", "aoa:western_hemlock", "aoa:douglas_fir",
			"aoa:siberian_larch");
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

	/** The Siberian larch shows more of its trunk between the boughs than the larch. */
	@Test
	void theSiberianLarchIsTheAirierLarch() {
		double siberian = shownTrunk("aoa:siberian_larch"), larch = shownTrunk("aoa:larch");
		assertTrue(siberian > larch + 0.1, () -> siberian + " of the trunk shows in the crown, a larch's " + larch);
	}

	/** The mean share of an old tree's trunk logs above its lowest needles without needles right in front. */
	private static double shownTrunk(String species) {
		double shown = 0;
		for (long seed = 0; seed < 64; seed++) {
			GeneratedObject tree = tree(species, seed, 1.0);
			Set<Integer> front = tree.tree().foliage().stream().map(tree.blocks()::get)
					.filter(leaf -> leaf.x() == 0 && leaf.z() > 0).map(Block::y).collect(Collectors.toSet());
			int lowest = tree.tree().foliage().stream().mapToInt(i -> tree.blocks().get(i).y()).min().orElseThrow();
			List<Integer> logs = tree.blocks().stream().filter(block -> block.role().equals("wood")
					&& block.y() >= lowest).map(Block::y).toList();
			shown += logs.stream().filter(y -> !front.contains(y)).count() / (double) logs.size();
		}
		return shown / 64;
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
			Set<Long> needles = needlePositions(tree);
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
	void theLarchesTrunkIsNeverBareWithinTheCrown() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.25, 0.45, 0.65, 1.0}) {
				GeneratedObject tree = tree("aoa:larch", seed, age);
				Set<Long> needles = needlePositions(tree);
				int crownBase = needles(tree).mapToInt(Block::y).min().orElseThrow();
				for (Block log : tree.blocks()) {
					if (log.role().equals("wood") && log.y() >= crownBase) {
						for (Face face : Face.HORIZONTAL) {
							assertTrue(needles.contains(Geometry.key(face.dx, log.y(), face.dz)), "bare " + face
									+ " at " + log.y() + ", age " + age + ", seed " + seed);
						}
					}
				}
			}
		}
	}

	@Test
	void theLarchIsNarrowAndAirierThanSpruceAndFir() {
		for (double age : new double[] {0.65, 1.0}) {
			double larch = needlesPerLayer("aoa:larch", age);
			for (String denser : List.of("aoa:spruce", "aoa:fir")) {
				assertTrue(larch < 0.85 * needlesPerLayer(denser, age), "against " + denser + " at " + age);
			}
			for (long seed : SEEDS) {
				assertTrue(needles(tree("aoa:larch", seed, age)).allMatch(block -> Math.max(Math.abs(block.x()),
						Math.abs(block.z())) <= 5), "at " + age + ", seed " + seed);
			}
		}
	}

	private static double needlesPerLayer(String species, double age) {
		double sum = 0;
		for (long seed : SEEDS) {
			GeneratedObject tree = tree(species, seed, age);
			sum += (double) needles(tree).count() / tree.measures().get("height");
		}
		return sum / SEEDS.length;
	}

	private static Set<Long> needlePositions(GeneratedObject tree) {
		return needles(tree).map(block -> Geometry.key(block.x(), block.y(), block.z())).collect(Collectors.toSet());
	}

	private static Stream<Block> needles(GeneratedObject tree) {
		return tree.blocks().stream().filter(block -> block.role().equals("foliage"));
	}

	@Test
	void someOldLarchesLoseTheirTopAndGrowNoHigher() {
		int broken = 0;
		for (long seed = 0; seed < 400; seed++) {
			assertFalse(hasBrokenTop(tree("aoa:larch", seed, 0.64)), "too young, seed " + seed);
			GeneratedObject tree = tree("aoa:larch", seed, 1.0);
			if (hasBrokenTop(tree)) {
				broken++;
				int percent = 65;
				while (!hasBrokenTop(tree("aoa:larch", seed, percent / 100.0))) {
					percent++;
				}
				assertTrue(tree.measures().get("height").equals(tree("aoa:larch", seed, percent
						/ 100.0).measures().get("height")), "seed " + seed);
			}
		}
		assertTrue(broken > 200 && broken < 280, broken + " of 400");
	}

	/** Whether the highest needle stands beside the trunk instead of on it. */
	private static boolean hasBrokenTop(GeneratedObject tree) {
		int top = tree.measures().get("height") - 1;
		return tree.blocks().stream().anyMatch(block -> block.y() == top && Math.abs(block.x()) + Math.abs(block.z())
				== 1);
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
