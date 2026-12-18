package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The stilt shape and the mangrove: raised trunk, arching roots into the bed, kept identities, carried leaves. */
class StiltTest {
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.25, 0.65, 1.0};

	@Test
	void replaysMatchTheCommittedExamples() {
		Examples.checkReplayAges("aoa:mangrove", SEED);
	}

	@Test
	void theTrunkStandsOnRootsThatReachIntoTheBed() {
		int[] heights = {7, 11, 14};
		for (int i = 0; i < AGES.length; i++) {
			assertEquals(heights[i], mangrove(SEED, AGES[i]).measures().get("height"), "height at " + AGES[i]);
		}
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject tree = mangrove(seed, age);
				int rise = tree.measures().get("rise");
				assertTrue(rise >= 1 && rise <= 2, "rise " + rise);
				Set<Block> trunk = blocks(tree, "trunk").stream().filter(block -> !block.role().equals("foliage"))
						.collect(Collectors.toSet());
				assertEquals(rise, trunk.stream().mapToInt(Block::y).min().orElseThrow());
				List<Branch> roots = tree.tree().branches().stream().filter(branch -> branch.id().startsWith("r"))
						.toList();
				int fewest = age < 0.5 ? 2 : age < 1 ? 3 : 4;
				assertTrue(roots.size() >= fewest && roots.size() <= 7, roots.size() + " roots at " + age);
				for (Branch root : roots) {
					assertTrue(root.blocks().stream().anyMatch(i -> tree.blocks().get(i).y() == -1),
							root.id() + " reaches the bed");
					assertTrue(root.blocks().stream().allMatch(i -> tree.blocks().get(i).role().equals("root")));
				}
				assertRootsApart(tree, roots);
			}
		}
	}

	/** Away from the trunk no root block touches another root's, not even at an edge or a corner. */
	private static void assertRootsApart(GeneratedObject tree, List<Branch> roots) {
		Map<Long, String> owner = new HashMap<>();
		for (Branch root : roots) {
			for (Block b : awayFromTheTrunk(tree, root)) {
				owner.put(Geometry.key(b.x(), b.y(), b.z()), root.id());
			}
		}
		for (Branch root : roots) {
			for (Block b : awayFromTheTrunk(tree, root)) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = -1; dy <= 1; dy++) {
						for (int dz = -1; dz <= 1; dz++) {
							String other = owner.get(Geometry.key(b.x() + dx, b.y() + dy, b.z() + dz));
							assertTrue(other == null || other.equals(root.id()), root.id() + " touches " + other);
						}
					}
				}
			}
		}
	}

	/** A root's blocks more than two blocks out from the origin, beyond where the trunk can wander. */
	private static List<Block> awayFromTheTrunk(GeneratedObject tree, Branch root) {
		return root.blocks().stream().map(tree.blocks()::get)
				.filter(b -> Math.max(Math.abs(b.x()), Math.abs(b.z())) > 2).toList();
	}

	@Test
	void olderTreesKeepTheTrunkTheRootsAndEveryBranch() {
		for (long seed : SEEDS) {
			GeneratedObject earlier = mangrove(seed, AGES[0]);
			for (int i = 1; i < AGES.length; i++) {
				GeneratedObject later = mangrove(seed, AGES[i]);
				Set<String> ids = later.tree().branches().stream().map(Branch::id).collect(Collectors.toSet());
				Set<Block> laterBlocks = Set.copyOf(later.blocks());
				for (Branch branch : earlier.tree().branches()) {
					assertTrue(ids.contains(branch.id()), branch.id() + " kept, seed " + seed);
					if (branch.id().equals("trunk") || branch.id().startsWith("r")) {
						for (int index : branch.blocks()) {
							Block block = earlier.blocks().get(index);
							assertTrue(block.role().equals("foliage") || laterBlocks.contains(block),
									branch.id() + " keeps " + block + " at " + AGES[i] + ", seed " + seed);
						}
					}
				}
				earlier = later;
			}
		}
	}

	@Test
	void woodIsOnePieceAndEveryLeafHangsOnIt() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject tree = mangrove(seed, age);
				Set<Long> foliage = cells(tree, tree.tree().foliage());
				Set<Long> wood = new HashSet<>();
				for (Block block : tree.blocks()) {
					if (!foliage.contains(key(block))) {
						wood.add(key(block));
					}
				}
				assertEquals(wood, reach(wood, Set.of(Geometry.key(0, tree.measures().get("rise"), 0))),
						"wood connected, seed " + seed);
				Set<Long> all = new HashSet<>(wood);
				all.addAll(foliage);
				assertEquals(all, reach(all, wood), "leaves carried, seed " + seed);
				for (int index : tree.tree().foliage()) {
					Block leaf = tree.blocks().get(index);
					assertTrue(near(leaf, wood, 4), "leaf " + leaf + " near wood, seed " + seed);
				}
			}
		}
	}

	@Test
	void everyBlockIsInOneBranch() {
		for (long seed : SEEDS) {
			GeneratedObject tree = mangrove(seed, 1.0);
			Set<Integer> seen = new HashSet<>();
			for (Branch branch : tree.tree().branches()) {
				assertTrue(branch.id().equals("trunk") == (branch.parent() == null));
				for (int index : branch.blocks()) {
					assertTrue(seen.add(index), "block " + index + " in one branch");
				}
			}
			assertEquals(tree.blocks().size(), seen.size());
			assertEquals("trunk", tree.tree().branches().getFirst().id());
		}
	}

	@Test
	void aButtressFillsUnderItsRoots() {
		Definition swamp = read(json -> json.getAsJsonObject("parameters").getAsJsonObject("roots")
				.addProperty("buttress", true));
		GeneratedObject tree = new Generator(Definitions.of(List.of(swamp)))
				.generate(GenerationRequest.of("aoa:mangrove", SEED, 1.0));
		Set<Long> occupied = cells(tree, IntStream.range(0, tree.blocks().size()).boxed().toList());
		for (Block block : tree.blocks()) {
			if (block.role().equals("root") && block.y() > 0) {
				assertTrue(occupied.contains(Geometry.key(block.x(), block.y() - 1, block.z())), "filled under "
						+ block);
			}
		}
	}

	@Test
	void standsAreAcceptedAndOtherKeysRejected() {
		GeneratedObject open = mangrove(SEED, 0.65);
		GeneratedObject sheltered = Examples.BUNDLED.generate(new GenerationRequest("aoa:mangrove", SEED, 0.65,
				Map.of("stand", "sheltered_stand"), Form.STANDING, null));
		assertEquals(open.blocks(), sheltered.blocks());
		ObjectException e = assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
				new GenerationRequest("aoa:mangrove", SEED, 0.65, Map.of("water", "deep"), Form.STANDING, null)));
		assertEquals(ObjectException.INVALID_ENVIRONMENT, e.code());
		assertEquals("environment.water", e.path());
	}

	@Test
	void invalidParametersNameTheirPath() {
		ObjectException e = assertThrows(ObjectException.class, () -> read(json -> json.getAsJsonObject(
				"parameters").getAsJsonObject("roots").getAsJsonArray("generations").get(1).getAsJsonObject()
				.add("spread", array(0.5, 2))));
		assertEquals("parameters.roots.generations[1].spread[0]", e.path());
		e = assertThrows(ObjectException.class, () -> read(json -> json.getAsJsonObject("parameters")
				.getAsJsonObject("limbs").addProperty("rise", 1)));
		assertEquals("parameters.limbs.rise", e.path());
	}

	private static GeneratedObject mangrove(long seed, double age) {
		GeneratedObject tree = Examples.BUNDLED.generate(GenerationRequest.of("aoa:mangrove", seed, age));
		assertNotNull(tree.tree());
		return tree;
	}

	private static List<Block> blocks(GeneratedObject tree, String branch) {
		return tree.tree().branches().stream().filter(b -> b.id().equals(branch)).findFirst().orElseThrow().blocks()
				.stream().map(tree.blocks()::get).toList();
	}

	private static Definition read(Consumer<JsonObject> change) {
		try (InputStream in = Definitions.class.getResourceAsStream("definitions/mangrove.json")) {
			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
					.getAsJsonObject();
			change.accept(json);
			return DefinitionReader.read(json, "");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static JsonArray array(double min, double max) {
		JsonArray array = new JsonArray();
		array.add(min);
		array.add(max);
		return array;
	}

	private static long key(Block block) {
		return Geometry.key(block.x(), block.y(), block.z());
	}

	private static Set<Long> cells(GeneratedObject tree, List<Integer> indices) {
		return indices.stream().map(i -> key(tree.blocks().get(i))).collect(Collectors.toSet());
	}

	/** The cells of {@code within} face-connected to {@code from}. */
	private static Set<Long> reach(Set<Long> within, Set<Long> from) {
		Set<Long> reached = new HashSet<>(from);
		ArrayDeque<Long> open = new ArrayDeque<>(from);
		while (!open.isEmpty()) {
			long cell = open.poll();
			int x = (int) (cell << 1 >> 43);
			int y = (int) (cell << 22 >> 43);
			int z = (int) (cell << 43 >> 43);
			for (Face face : Face.values()) {
				long next = Geometry.key(x + face.dx, y + face.dy, z + face.dz);
				if (within.contains(next) && reached.add(next)) {
					open.add(next);
				}
			}
		}
		return reached;
	}

	private static boolean near(Block leaf, Set<Long> wood, int distance) {
		for (int dx = -distance; dx <= distance; dx++) {
			for (int dy = -distance; dy <= distance; dy++) {
				for (int dz = -distance; dz <= distance; dz++) {
					if (wood.contains(Geometry.key(leaf.x() + dx, leaf.y() + dy, leaf.z() + dz))) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
