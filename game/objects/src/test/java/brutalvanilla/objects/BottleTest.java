package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The bottle shape through the baobab: a solid trunk that only grows, kept limbs, a wide flat crown of tufts. */
class BottleTest {
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.1, 0.25, 0.45, 0.55, 0.65, 0.75, 0.85, 0.95, 1.0};
	/** How far a pack looks for the foot of a tree from its origin. */
	private static final int FOOT_REACH = 4;

	@Test
	void replaysMatch() {
		Examples.checkReplayAges("aoa:baobab", SEED);
	}

	@Test
	void olderTreesKeepAllTheirWood() {
		for (long seed : SEEDS) {
			Set<Long> earlier = Set.of();
			Set<String> limbs = Set.of();
			for (double age : AGES) {
				GeneratedObject baobab = baobab(seed, age, Map.of());
				Set<Long> wood = wood(baobab);
				assertTrue(wood.containsAll(earlier), "wood kept at " + age + ", seed " + seed);
				Set<String> ids = baobab.tree().branches().stream().map(Branch::id).collect(Collectors.toSet());
				assertTrue(ids.containsAll(limbs), "limbs kept at " + age + ", seed " + seed);
				earlier = wood;
				limbs = ids;
			}
		}
	}

	@Test
	void woodIsOneConnectedPieceAndLeavesStayNearIt() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject baobab = baobab(seed, age, Map.of());
				String where = ", seed " + seed + " at " + age;
				Set<Long> wood = wood(baobab);
				assertEquals(wood, reach(wood), "wood connected" + where);
				for (int index : baobab.tree().foliage()) {
					Block leaf = baobab.blocks().get(index);
					assertTrue(baobab.blocks().stream().anyMatch(block -> !block.role().equals("foliage")
							&& Math.abs(block.x() - leaf.x()) <= 3 && Math.abs(block.z() - leaf.z()) <= 3
							&& Math.abs(block.y() - leaf.y()) <= 1), "leaf near wood at " + leaf + where);
				}
			}
		}
	}

	/** No layer of the trunk has a hole, and none reaches past the one below it, so it stands full on its foot. */
	@Test
	void theTrunkIsSolidAndStandsOnItsFoot() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject baobab = baobab(seed, age, Map.of());
				String where = ", seed " + seed + " at " + age;
				Set<Long> trunk = new HashSet<>();
				for (int index : baobab.tree().branches().getFirst().blocks()) {
					Block block = baobab.blocks().get(index);
					if (!block.role().equals("foliage")) {
						trunk.add(Geometry.key(block.x(), block.y(), block.z()));
						if (block.y() == 0) {
							assertTrue(Math.max(Math.abs(block.x()), Math.abs(block.z())) <= FOOT_REACH, "foot" + where);
						}
					}
				}
				for (int index : baobab.tree().branches().getFirst().blocks()) {
					Block block = baobab.blocks().get(index);
					if (block.role().equals("wood")) {
						assertTrue(block.y() == 0 || trunk.contains(Geometry.key(block.x(), block.y() - 1, block.z())),
								"carried at " + block + where);
						// Towards the middle every block has one beside it, so no groove cuts through.
						int x = block.x() - Integer.signum(block.x()), z = block.z() - Integer.signum(block.z());
						assertTrue(trunk.contains(Geometry.key(x, block.y(), z)), "solid at " + block + where);
					}
				}
			}
		}
	}

	@Test
	void youngIsASlimStemOldIsFarTooThickUnderAFlatCrown() {
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), baobab(SEED, 0, Map.of()).blocks());
		for (long seed : SEEDS) {
			GeneratedObject young = baobab(seed, 0.25, Map.of());
			assertTrue(young.tree().branches().stream().skip(1).allMatch(branch -> branch.blocks().isEmpty()),
					"no limb yet, seed " + seed);
			assertTrue(width(young, 1) <= 3, "slim, seed " + seed);

			GeneratedObject old = baobab(seed, 1.0, Map.of());
			int height = old.measures().get("height");
			int width = old.measures().get("width");
			assertTrue(height >= 17 && height <= 21, "old height " + height + ", seed " + seed);
			assertTrue(width >= 0.85 * height && width <= 1.25 * height, "as wide as tall, " + width + ", seed " + seed);
			assertTrue(width(old, 1) >= 5 && width(old, height / 2 - 1) >= 5, "thick all the way, seed " + seed);
			assertTrue(old.measures().get("crown_base") >= 0.7 * height, "flat crown, seed " + seed);
			assertTrue(old.blocks().size() < 1200, old.blocks().size() + " blocks, seed " + seed);
		}
	}

	/** The highest block of the crown is never wood, and the limbs' grown ends are covered. */
	@Test
	void everyEndCarriesATuft() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject baobab = baobab(seed, age, Map.of());
				Set<Long> leaves = new HashSet<>();
				baobab.tree().foliage().forEach(index -> leaves.add(FormerTree.key(baobab.blocks().get(index))));
				for (Branch limb : baobab.tree().branches()) {
					List<Block> own = limb.blocks().stream().map(baobab.blocks()::get).toList();
					int highest = own.stream().filter(block -> !block.role().equals("foliage")).mapToInt(Block::y).max()
							.orElse(-1);
					assertTrue(highest < baobab.measures().get("height") - 1, limb.id() + " covered");
					// A twig's end can lie inside a thick limb, whose wood it then is.
					if (highest >= 0 && own.stream().anyMatch(block -> block.role().equals("foliage"))) {
						assertTrue(own.stream().anyMatch(block -> block.y() == highest
								&& leaves.contains(Geometry.key(block.x(), highest + 1, block.z()))),
								limb.id() + " ends under leaves, seed " + seed + " at " + age);
					}
				}
			}
		}
	}

	@Test
	void aShelteredStandReachesLess() {
		for (long seed : SEEDS) {
			assertTrue(baobab(seed, 1.0, Map.of("stand", "sheltered_stand")).measures().get("width")
					< baobab(seed, 1.0, Map.of()).measures().get("width"));
		}
	}

	@Test
	void invalidParametersNameTheirPath() {
		expect(json -> part(json, "limbs").add("count", parse("[3, 9]")), "parameters.limbs.count[1]");
		expect(json -> part(json, "stands").remove("open"), "parameters.stands.open");
		expect(json -> part(json, "trunk").addProperty("lean", 1), "parameters.trunk.lean");
		expect(json -> part(json, "trunk").remove("bole"), "parameters.trunk.bole");
		expect(json -> part(json, "trunk").add("girth", parse("[[0, 1], [1, 0.5]]")), "parameters.trunk.girth[1][1]");
		expect(json -> part(json, "trunk").add("profile", parse("[[0, 0.5], [1, 1]]")),
				"parameters.trunk.profile[1][1]");
		expect(json -> part(json, "trunk").add("profile", parse("[[0, 1], [0.9, 1]]")), "parameters.trunk.profile");
		expect(json -> part(json, "tufts").add("radius", parse("[0.5, 2]")), "parameters.tufts.radius[0]");
	}

	private static JsonElement parse(String json) {
		return JsonParser.parseString(json);
	}

	private static JsonObject part(JsonObject json, String name) {
		return json.getAsJsonObject("parameters").getAsJsonObject(name);
	}

	private static void expect(Consumer<JsonObject> change, String path) {
		JsonObject json = definition();
		change.accept(json);
		ObjectException e = assertThrows(ObjectException.class, () -> DefinitionReader.read(json, ""), path);
		assertEquals(ObjectException.INVALID_DEFINITION, e.code(), e.getMessage());
		assertEquals(path, e.path(), e.getMessage());
	}

	private static JsonObject definition() {
		try (InputStream in = BottleTest.class.getResourceAsStream("/brutalvanilla/objects/definitions/baobab.json");
				Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static GeneratedObject baobab(long seed, double age, Map<String, String> environment) {
		return Examples.BUNDLED.generate(new GenerationRequest("aoa:baobab", seed, age, environment, Form.STANDING,
				null));
	}

	/** How wide the trunk is along x at height {@code y}. */
	private static int width(GeneratedObject object, int y) {
		Set<Integer> xs = object.tree().branches().getFirst().blocks().stream().map(object.blocks()::get)
				.filter(block -> block.y() == y).map(Block::x).collect(Collectors.toSet());
		return xs.size();
	}

	private static Set<Long> wood(GeneratedObject object) {
		return object.blocks().stream().filter(block -> !block.role().equals("foliage")).map(FormerTree::key)
				.collect(Collectors.toSet());
	}

	/** The cells of {@code cells} face-connected to the foot of the trunk. */
	private static Set<Long> reach(Set<Long> cells) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		if (cells.contains(Geometry.key(0, 0, 0))) {
			reached.add(Geometry.key(0, 0, 0));
			open.add(new int[3]);
		}
		while (!open.isEmpty()) {
			int[] cell = open.poll();
			for (Face face : Face.values()) {
				int[] next = {cell[0] + face.dx, cell[1] + face.dy, cell[2] + face.dz};
				long key = Geometry.key(next[0], next[1], next[2]);
				if (cells.contains(key) && reached.add(key)) {
					open.add(next);
				}
			}
		}
		return reached;
	}
}
