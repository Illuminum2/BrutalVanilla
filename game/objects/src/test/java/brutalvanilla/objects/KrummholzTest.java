package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.objects.TreeProportions.Clump;
import brutalvanilla.objects.TreeProportions.Column;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** Conifers in a wind-beaten stand: short stems bent downwind, the same in the proportions and the object. */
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
		everyTree((request, object) -> {
			TreeProportions tree = Examples.BUNDLED.proportions(request).orElseThrow();
			assertEquals(object.measures().get("height"), tree.height(), () -> "height, " + request);
			int lowest = object.tree().foliage().stream().mapToInt(index -> object.blocks().get(index).y()).min()
					.orElseThrow();
			assertEquals(lowest, tree.crownBase(), () -> "crown base, " + request);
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
	void theTreeHangsTogetherAboveTheGround() {
		everyTree((request, object) -> {
			Set<List<Integer>> cells = cells(object.blocks());
			assertEquals(cells.size(), reached(cells).size(), () -> "a loose block, " + request);
			assertTrue(cells.stream().allMatch(cell -> cell.get(1) >= 0), () -> "below the ground, " + request);
		});
	}

	@Test
	void theStemsRiseFromOneRootAndBendDownwind() {
		everyTree((request, object) -> {
			List<Block> wood = object.blocks().stream().filter(KrummholzTest::isWood).toList();
			Set<List<Integer>> cells = cells(wood);
			for (Block log : wood) {
				assertTrue(log.y() > 0 || log.x() == 0 && log.z() == 0, () -> log + " lies on the ground, " + request);
				assertTrue(log.y() == 0 || Set.of(List.of(log.x(), log.y() - 1, log.z()), List.of(log.x() - 1, log.y(),
						log.z()), List.of(log.x(), log.y(), log.z() - 1), List.of(log.x(), log.y(), log.z() + 1))
						.stream().anyMatch(cells::contains), () -> log + " rises from nothing upwind, " + request);
			}
		});
	}

	@Test
	void anOldTreeEndsWellDownwindOfItsRoot() {
		for (String species : SPECIES) {
			for (long seed : SEEDS) {
				GeneratedObject object = Examples.BUNDLED.generate(request(species, seed, 1));
				String tree = species + ", seed " + seed;
				List<Block> wood = object.blocks().stream().filter(KrummholzTest::isWood).toList();
				int top = wood.stream().mapToInt(Block::y).max().orElseThrow();
				int tip = wood.stream().mapToInt(Block::x).max().orElseThrow();
				assertTrue(top >= 2 && tip >= top, tree + ": the stem rises " + top + " and leans " + tip);
				int height = object.measures().get("height");
				assertTrue(height >= 4 && height <= 6, tree + " is " + height + " high");
				int length = extent(object.blocks(), Block::x);
				assertTrue(length >= 5 && length <= 8, tree + " is " + length + " long");
			}
		}
	}

	@Test
	void theNeedlesGrowInTheLee() {
		for (String species : SPECIES) {
			for (long seed : SEEDS) {
				GeneratedObject object = Examples.BUNDLED.generate(request(species, seed, 1));
				String tree = species + ", seed " + seed;
				assertTrue(object.tree().foliage().stream().map(object.blocks()::get).allMatch(leaf -> leaf.x() >= 0),
						tree + " has needles upwind of its root");
				Set<List<Integer>> cells = cells(object.blocks());
				assertTrue(!cells.contains(List.of(0, 0, -1)) && !cells.contains(List.of(0, 0, 1)),
						tree + " hides its root");
			}
		}
	}

	@Test
	void anOlderTreeKeepsTheYoungerOnesWood() {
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

	private static void everyTree(Check check) {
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

	private static Set<List<Integer>> cells(List<Block> blocks) {
		return blocks.stream().map(block -> List.of(block.x(), block.y(), block.z())).collect(Collectors.toSet());
	}

	private static boolean isWood(Block block) {
		return block.role().equals("bark");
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
