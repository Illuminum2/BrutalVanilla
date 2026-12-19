package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.objects.TreeProportions.Clump;
import brutalvanilla.objects.TreeProportions.Column;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** Conifers in a wind-beaten stand: low mats trailing downwind, the same in the proportions and the object. */
class KrummholzTest {
	private static final List<String> SPECIES = List.of("aoa:fir", "aoa:spruce");
	private static final Map<String, String> WIND_BEATEN = Map.of("stand", "wind_beaten");
	private static final List<Long> SEEDS = LongStream.concat(LongStream.range(0, 60), LongStream.of(482917362L, -7,
			Long.MIN_VALUE, Long.MAX_VALUE)).boxed().toList();
	private static final double[] AGES = {0, 0.1, 0.25, 0.45, 0.65, 0.85, 1.0};

	@Test
	void aSpeciesWithoutTheBlockRefuses() {
		GenerationRequest request = request("aoa:white_spruce", 1, 1);
		ObjectException error = assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(request));
		assertEquals("aoa:white_spruce does not grow as krummholz: its definition has no krummholz block",
				error.getMessage());
		assertEquals(error.getMessage(), assertThrows(ObjectException.class,
				() -> Examples.BUNDLED.proportions(request)).getMessage());
	}

	@Test
	void theProportionsAreTheObjects() {
		everyMat((request, object) -> {
			TreeProportions tree = Examples.BUNDLED.proportions(request).orElseThrow();
			assertEquals(object.measures().get("height"), tree.height(), () -> "height, " + request);
			assertEquals(0, tree.crownBase());
			Set<Column> foot = object.blocks().stream().filter(block -> block.y() == 0 && isWood(block))
					.map(block -> new Column(block.x(), block.z())).collect(Collectors.toSet());
			assertEquals(foot, tree.foot(), () -> "foot, " + request);
			for (int index : object.tree().foliage()) {
				Block leaf = object.blocks().get(index);
				assertTrue(tree.crown().stream().anyMatch(clump -> beside(leaf, clump) <= clump.radius() + 1),
						() -> leaf + " lies outside the crown, " + request);
			}
		});
	}

	@Test
	void theMatHangsTogetherOnTheGround() {
		everyMat((request, object) -> {
			Set<List<Integer>> cells = object.blocks().stream().map(block -> List.of(block.x(), block.y(), block.z()))
					.collect(Collectors.toSet());
			assertEquals(cells.size(), reached(cells).size(), () -> "a loose block, " + request);
			assertTrue(object.blocks().stream().allMatch(block -> block.y() >= 0));
		});
	}

	@Test
	void theMatIsRaggedWithoutAFlatTop() {
		everyMat((request, object) -> {
			Map<Column, Integer> tops = tops(object);
			boolean cushion = object.blocks().stream().noneMatch(KrummholzTest::isWood);
			for (Column corner : tops.keySet()) {
				assertTrue(cushion || Set.of(new Column(2, 1), new Column(1, 2)).stream().noneMatch(far -> level(tops,
						corner, far)), () -> "a flat top at " + corner + ", " + request);
			}
			long peaks = tops.values().stream().filter(top -> top > 2).count();
			assertTrue(peaks <= 7, () -> peaks + " columns over two blocks, " + request);
		});
	}

	@Test
	void theWindBaresSomeWoodAndMostOfItUpwind() {
		for (String species : SPECIES) {
			int wood = 0;
			int bare = 0;
			int lee = 0;
			for (long seed : SEEDS) {
				GeneratedObject object = Examples.BUNDLED.generate(request(species, seed, 1));
				Map<Column, Integer> tops = tops(object);
				for (Block log : object.blocks().stream().filter(block -> block.y() == 0 && isWood(block)).toList()) {
					wood++;
					if (tops.get(new Column(log.x(), log.z())) == 1) {
						bare++;
						lee += log.x() > 0 ? 1 : 0;
					}
				}
			}
			String counts = species + ": " + bare + " of " + wood + " bare, " + lee + " downwind";
			assertTrue(bare > wood / 20 && bare < wood / 3 && lee < bare / 2, counts);
		}
	}

	@Test
	void anOldMatIsLowWideAndTrailsDownwind() {
		for (String species : SPECIES) {
			int lee = 0;
			for (long seed : SEEDS) {
				GeneratedObject object = Examples.BUNDLED.generate(request(species, seed, 1));
				List<Block> mat = object.blocks().stream().filter(block -> block.y() == 0).toList();
				int length = extent(mat, Block::x);
				int height = object.measures().get("height");
				assertTrue(length >= 5 && length <= 9, species + " is " + length + " long, seed " + seed);
				assertTrue(height >= 2 && height <= 5, species + " is " + height + " high, seed " + seed);
				lee += mat.stream().mapToInt(Block::x).max().orElseThrow()
						+ mat.stream().mapToInt(Block::x).min().orElseThrow();
			}
			assertTrue(lee >= SEEDS.size(), species + " trails " + lee + " blocks over all seeds");
		}
	}

	@Test
	void someOldMatsHaveALeader() {
		Map<String, Long> leaders = SPECIES.stream().collect(Collectors.toMap(species -> species, species -> SEEDS
				.stream().filter(seed -> Examples.BUNDLED.generate(request(species, seed, 1)).blocks().stream()
						.anyMatch(block -> isWood(block) && block.y() > 0)).count()));
		assertTrue(leaders.get("aoa:fir") > 0 && leaders.get("aoa:fir") < leaders.get("aoa:spruce"),
				leaders.toString());
		assertTrue(leaders.get("aoa:spruce") < SEEDS.size() / 2, leaders.toString());
	}

	@Test
	void anOlderMatKeepsTheYoungerOnesWood() {
		for (String species : SPECIES) {
			for (long seed : SEEDS) {
				Set<Block> earlier = Set.of();
				for (double age : AGES) {
					Set<Block> wood = Examples.BUNDLED.generate(request(species, seed, age)).blocks().stream()
							.filter(KrummholzTest::isWood).collect(Collectors.toSet());
					assertTrue(wood.containsAll(earlier), species + " at " + age + ", seed " + seed);
					earlier = wood;
				}
			}
		}
	}

	private interface Check {
		void accept(GenerationRequest request, GeneratedObject object);
	}

	private static void everyMat(Check check) {
		for (String species : SPECIES) {
			for (long seed : SEEDS) {
				for (double age : AGES) {
					GenerationRequest request = request(species, seed, age);
					check.accept(request, Examples.BUNDLED.generate(request));
				}
			}
		}
	}

	private static GenerationRequest request(String species, long seed, double age) {
		return new GenerationRequest(species, seed, age, WIND_BEATEN, Form.STANDING, null);
	}

	/** The blocks on every column. */
	private static Map<Column, Integer> tops(GeneratedObject object) {
		Map<Column, Integer> tops = new HashMap<>();
		object.blocks().forEach(block -> tops.merge(new Column(block.x(), block.z()), block.y() + 1, Math::max));
		return tops;
	}

	/** Whether the patch from {@code corner} to {@code far} beyond it has one height. */
	private static boolean level(Map<Column, Integer> tops, Column corner, Column far) {
		for (int dx = 0; dx <= far.x(); dx++) {
			for (int dz = 0; dz <= far.z(); dz++) {
				if (!tops.get(corner).equals(tops.get(new Column(corner.x() + dx, corner.z() + dz)))) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean isWood(Block block) {
		return block.role().equals("wood");
	}

	private static double beside(Block leaf, Clump clump) {
		return Math.hypot(leaf.x() - clump.x(), leaf.z() - clump.z());
	}

	private static int extent(List<Block> blocks, ToIntFunction<Block> axis) {
		return blocks.stream().mapToInt(axis).max().orElseThrow() - blocks.stream().mapToInt(axis).min().orElseThrow()
				+ 1;
	}

	/** The cells reached from the trunk's foot through faces. */
	private static Set<List<Integer>> reached(Set<List<Integer>> cells) {
		Set<List<Integer>> reached = new HashSet<>(Set.of(List.of(0, 0, 0)));
		ArrayDeque<List<Integer>> open = new ArrayDeque<>(reached);
		while (!open.isEmpty()) {
			List<Integer> cell = open.poll();
			for (Face face : Face.values()) {
				List<Integer> next = List.of(cell.get(0) + face.dx, cell.get(1) + face.dy, cell.get(2) + face.dz);
				if (cells.contains(next) && reached.add(next)) {
					open.add(next);
				}
			}
		}
		return reached;
	}
}
