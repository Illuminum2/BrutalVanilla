package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** What sets the three giants of the wet coast apart: their silhouettes, wide old trunks, wood in long boughs and a nodding tip. */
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

	/** The three are told apart by outline: a spire broad at the foot, a hanging curtain, a crown broad near its top. */
	@Test
	void smallOnesAreToldApart() {
		// The Douglas-fir's trunk shows between its boughs; the others' crowns are closed around it.
		double open = shownTrunk("aoa:douglas_fir");
		assertTrue(open > shownTrunk("aoa:sitka_spruce") + 0.1, "against the Sitka Spruce: " + open);
		assertTrue(open > shownTrunk("aoa:western_hemlock") + 0.1, "against the Western Hemlock: " + open);
	}

	/** The mean share of small trees' trunk sides within the crown that no needles cover. */
	private static double shownTrunk(String species) {
		int shown = 0, sides = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			List<Block> blocks = tree(species, seed, 0.3).blocks();
			Set<Long> keys = blocks.stream().map(CoastalConiferTest::key).collect(Collectors.toSet());
			int base = blocks.stream().filter(block -> block.role().equals("foliage")).mapToInt(Block::y).min()
					.orElseThrow();
			for (Block log : blocks) {
				if (log.role().equals("wood") && log.y() >= base) {
					for (Face face : Face.HORIZONTAL) {
						sides++;
						shown += keys.contains(Geometry.key(log.x() + face.dx, log.y(), log.z() + face.dz)) ? 0 : 1;
					}
				}
			}
		}
		return (double) shown / sides;
	}

	@Test
	void eachHasItsOwnSilhouette() {
		for (String stand : List.of("open", "sheltered_stand")) {
			double sitka = broadHeight("aoa:sitka_spruce", stand);
			double hemlock = broadHeight("aoa:western_hemlock", stand);
			double douglas = broadHeight("aoa:douglas_fir", stand);
			assertTrue(sitka + 0.05 < hemlock && hemlock + 0.1 < douglas, stand + ": " + sitka + " " + hemlock + " "
					+ douglas);
		}
	}

	@Test
	void theHemlocksBoughsHangAndTheDouglasFirsRise() {
		assertTrue(meanClimb("aoa:western_hemlock") < -1, "hemlock " + meanClimb("aoa:western_hemlock"));
		assertTrue(meanClimb("aoa:douglas_fir") > 0, "douglas-fir " + meanClimb("aoa:douglas_fir"));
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

	/** The mean over seeds of how far up its crown an old tree's leaves stand, those four blocks out or more. */
	private static double broadHeight(String species, String stand) {
		double sum = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject tree = Examples.BUNDLED.generate(new GenerationRequest(species, seed, 1.0,
					Map.of("stand", stand), Form.STANDING, null));
			int base = tree.measures().get("clearance");
			sum += tree.blocks().stream().filter(block -> Math.hypot(block.x(), block.z()) >= 4)
					.mapToDouble(block -> (double) (block.y() - base) / (tree.measures().get("height") - base))
					.average().orElseThrow();
		}
		return sum / SEEDS;
	}

	@Test
	void theHemlocksTipsBendByDifferentLengths() {
		Set<Integer> bends = new HashSet<>();
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject tree = tree("aoa:western_hemlock", seed, 1.0);
			Map<Integer, Branch> owners = new HashMap<>();
			tree.tree().branches().forEach(branch -> branch.blocks().forEach(index -> owners.put(index, branch)));
			int bend = 0;
			for (int i = 0; i < tree.blocks().size(); i++) {
				Block block = tree.blocks().get(i);
				if (owners.get(i).id().equals("trunk") && block.role().equals("foliage")) {
					bend = Math.max(bend, Math.abs(block.x()) + Math.abs(block.z()));
				}
			}
			bends.add(bend);
		}
		assertEquals(Set.of(3, 4, 5), bends);
	}

	/** By outline alone: the spruce narrows to a spire where the hemlock is still full. */
	@Test
	void anOldHemlockIsFullWhereASpruceIsASpire() {
		double hemlock = upperWidth("aoa:western_hemlock"), sitka = upperWidth("aoa:sitka_spruce");
		assertTrue(hemlock > sitka + 0.15, hemlock + " against " + sitka);
	}

	/** The mean width of old crowns between two and four fifths of their height, as a share of their widest. */
	private static double upperWidth(String species) {
		double sum = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject tree = tree(species, seed, 1.0);
			int base = tree.measures().get("clearance"), top = tree.measures().get("height");
			Map<Integer, IntSummaryStatistics> rows = tree.blocks().stream().filter(block -> block.y() >= base)
					.collect(Collectors.groupingBy(Block::y, Collectors.summarizingInt(Block::x)));
			int widest = rows.values().stream().mapToInt(row -> row.getMax() - row.getMin() + 1).max().orElseThrow();
			sum += rows.entrySet().stream().filter(row -> row.getKey() >= base + (top - base) * 0.4
					&& row.getKey() <= base + (top - base) * 0.8)
					.mapToInt(row -> row.getValue().getMax() - row.getValue().getMin() + 1).average().orElseThrow()
					/ widest;
		}
		return sum / SEEDS;
	}

	/** The mean height of old boughs' outermost blocks over the height at which they leave the trunk, in blocks. */
	private static double meanClimb(String species) {
		double sum = 0;
		int boughs = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject tree = tree(species, seed, 1.0);
			for (Branch bough : tree.tree().branches()) {
				List<Block> blocks = bough.blocks().stream().map(tree.blocks()::get).toList();
				if (!bough.id().equals("trunk") && !blocks.isEmpty()) {
					Block tip = blocks.stream().max(Comparator.comparingDouble(block -> Math.hypot(block.x(),
							block.z()))).orElseThrow();
					if (Math.hypot(tip.x(), tip.z()) >= 4) {
						sum += tip.y() - blocks.getFirst().y();
						boughs++;
					}
				}
			}
		}
		return sum / boughs;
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
