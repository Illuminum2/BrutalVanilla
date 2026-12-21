package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** What sets the three giants of the wet coast apart: wide old trunks, wood in long boughs and a nodding tip. */
class CoastalConiferTest {
	private static final List<String> GIANTS = List.of("aoa:sitka_spruce", "aoa:douglas_fir");
	private static final int SEEDS = 100;

	@Test
	void aShareOfTheOldGiantsHasATrunkTwoLogsWide() {
		for (String species : GIANTS) {
			int wide = 0;
			for (long seed = 0; seed < SEEDS; seed++) {
				assertEquals(1, logs(tree(species, seed, 0.6), 4), species + " while young, seed " + seed);
				long logs = logs(tree(species, seed, 1.0), 4);
				assertTrue(logs == 1 || logs == 4, species + ": " + logs + " logs, seed " + seed);
				wide += logs == 4 ? 1 : 0;
			}
			assertTrue(wide > 0.35 * SEEDS && wide < 0.65 * SEEDS, species + ": " + wide + " wide");
		}
	}

	@Test
	void rootFlaresStandAgainstTheTrunk() {
		for (String species : GIANTS) {
			for (long seed = 0; seed < SEEDS; seed++) {
				GeneratedObject tree = tree(species, seed, 1.0);
				Set<Block> roots = tree.blocks().stream().filter(block -> block.role().equals("root"))
						.collect(Collectors.toSet());
				Set<Long> wood = tree.blocks().stream().filter(block -> block.role().equals("wood"))
						.map(CoastalConiferTest::key).collect(Collectors.toSet());
				for (Block root : roots) {
					assertTrue(List.of(Face.HORIZONTAL).stream().anyMatch(face -> wood.contains(Geometry.key(root.x()
							+ face.dx, root.y(), root.z() + face.dz))), species + " " + root + ", seed " + seed);
				}
			}
		}
	}

	@Test
	void longBoughsAreWoodUnderNeedles() {
		for (String species : GIANTS) {
			int branches = 0;
			for (long seed = 0; seed < SEEDS; seed++) {
				GeneratedObject tree = tree(species, seed, 1.0);
				Set<Long> blocks = tree.blocks().stream().map(CoastalConiferTest::key).collect(Collectors.toSet());
				for (Block block : tree.blocks()) {
					if (block.role().equals("branch") && Math.abs(block.x()) + Math.abs(block.z()) > 2) {
						branches++;
						assertTrue(blocks.contains(Geometry.key(block.x(), block.y() + 1, block.z())), species
								+ " bare " + block + ", seed " + seed);
					}
				}
			}
			assertTrue(branches > 5 * SEEDS, species + ": " + branches + " logs in all boughs");
		}
	}

	@Test
	void everyHemlockNodsToOneSideAtAnyAge() {
		Set<List<Integer>> sides = new HashSet<>();
		for (long seed = 0; seed < SEEDS; seed++) {
			List<Integer> side = null;
			for (double age : new double[] {0.25, 0.65, 1.0}) {
				GeneratedObject tree = tree("aoa:western_hemlock", seed, age);
				int top = tree.measures().get("height") - 1;
				List<Block> tip = tree.blocks().stream().filter(block -> block.y() == top && (block.x() != 0
						|| block.z() != 0)).toList();
				assertEquals(1, tip.size(), "seed " + seed + " at " + age);
				List<Integer> now = List.of(tip.getFirst().x(), tip.getFirst().z());
				assertTrue(side == null || side.equals(now), "seed " + seed + " turns its tip by " + age);
				side = now;
			}
			sides.add(side);
		}
		assertEquals(4, sides.size());
	}

	@Test
	void aStandClearsTheStemOfTheGiants() {
		for (String species : GIANTS) {
			for (long seed = 0; seed < SEEDS; seed++) {
				GeneratedObject tree = Examples.BUNDLED.generate(new GenerationRequest(species, seed, 1.0,
						Map.of("stand", "sheltered_stand"), Form.STANDING, null));
				assertTrue(tree.measures().get("clearance") >= 11, species + ", seed " + seed);
			}
		}
	}

	private static long logs(GeneratedObject tree, int y) {
		return tree.blocks().stream().filter(block -> block.y() == y && block.role().equals("wood")).count();
	}

	private static long key(Block block) {
		return Geometry.key(block.x(), block.y(), block.z());
	}

	private static GeneratedObject tree(String species, long seed, double age) {
		return Examples.BUNDLED.generate(new GenerationRequest(species, seed, age, Map.of(), Form.STANDING, null));
	}
}
