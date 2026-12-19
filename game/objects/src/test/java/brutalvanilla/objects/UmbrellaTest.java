package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** The umbrella shape through the acacia: a kept skeleton, connected wood, one round disc, an open underside. */
class UmbrellaTest {
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.25, 0.45, 0.65, 0.85, 1.0};

	@Test
	void replaysMatch() {
		Examples.checkReplayAges("aoa:acacia", SEED);
	}

	@Test
	void olderTreesKeepTheTrunkAndEveryLimb() {
		for (long seed : SEEDS) {
			Map<String, Set<Block>> earlier = Map.of();
			for (double age : AGES) {
				Map<String, Set<Block>> wood = woodByBranch(acacia(seed, age, Map.of()));
				for (Map.Entry<String, Set<Block>> branch : earlier.entrySet()) {
					assertTrue(wood.getOrDefault(branch.getKey(), Set.of()).containsAll(branch.getValue()),
							branch.getKey() + " kept at " + age + ", seed " + seed);
				}
				earlier = wood;
			}
		}
	}

	@Test
	void woodIsOneConnectedPieceAndLeavesStayNearIt() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject acacia = acacia(seed, age, Map.of());
				Set<Long> wood = new HashSet<>();
				for (Block block : acacia.blocks()) {
					if (block.role().equals("wood")) {
						wood.add(Geometry.key(block.x(), block.y(), block.z()));
					}
				}
				assertEquals(wood, reach(wood, 0, 0, 0), "wood connected, seed " + seed + " at " + age);
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					assertEquals("foliage", leaf.role());
					assertTrue(nearWood(acacia, leaf, 5), "leaf near wood at " + leaf + ", seed " + seed);
				}
			}
		}
	}

	@Test
	void youngIsOneStemOldIsAWideOpenUmbrella() {
		for (long seed : SEEDS) {
			GeneratedObject young = acacia(seed, 0.25, Map.of());
			for (Branch branch : young.tree().branches()) {
				if (!branch.id().equals(TreeGenerator.TRUNK)) {
					assertTrue(branch.blocks().isEmpty(), "no limb yet: " + branch.id() + ", seed " + seed);
				}
			}
			GeneratedObject old = acacia(seed, 1.0, Map.of());
			int height = old.measures().get("height");
			assertTrue(height >= 13 && height <= 16, "old height " + height + ", seed " + seed);
			assertTrue(old.measures().get("width") >= height, "at least as wide as tall, seed " + seed);
			assertTrue(old.measures().get("clearance") >= 5, "walkable under the disc, seed " + seed);
		}
		GeneratedObject shoot = acacia(SEED, 0.0, Map.of());
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), shoot.blocks());
	}

	@Test
	void aShelteredStandReachesLess() {
		GeneratedObject open = acacia(SEED, 1.0, Map.of());
		GeneratedObject sheltered = acacia(SEED, 1.0, Map.of("stand", "sheltered_stand"));
		assertTrue(sheltered.measures().get("width") < open.measures().get("width"));
		ObjectException e = assertThrows(ObjectException.class, () -> acacia(SEED, 1.0, Map.of("stand", "forest")));
		assertEquals(ObjectException.INVALID_ENVIRONMENT, e.code());
		e = assertThrows(ObjectException.class, () -> acacia(SEED, 1.0, Map.of("moisture", "dry")));
		assertEquals("environment.moisture", e.path());
	}

	@Test
	void fromAboveTheCanopyIsOneRoundDiscWithoutHoles() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.65, 0.85, 1.0}) {
				String where = ", seed " + seed + " at " + age;
				GeneratedObject acacia = acacia(seed, age, Map.of());
				Set<Long> shade = new HashSet<>();
				int minX = Integer.MAX_VALUE;
				int maxX = Integer.MIN_VALUE;
				int minZ = Integer.MAX_VALUE;
				int maxZ = Integer.MIN_VALUE;
				double sumX = 0;
				double sumZ = 0;
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					if (shade.add(Geometry.key(leaf.x(), 0, leaf.z()))) {
						sumX += leaf.x();
						sumZ += leaf.z();
					}
					minX = Math.min(minX, leaf.x());
					maxX = Math.max(maxX, leaf.x());
					minZ = Math.min(minZ, leaf.z());
					maxZ = Math.max(maxZ, leaf.z());
				}
				Block first = acacia.blocks().get(acacia.tree().foliage().getFirst());
				assertEquals(shade, reach(shade, first.x(), 0, first.z()), "one piece" + where);

				// A hole is an open cell in the bounding box that no open path reaches from the box's border.
				Set<Long> open = new HashSet<>();
				for (int x = minX - 1; x <= maxX + 1; x++) {
					for (int z = minZ - 1; z <= maxZ + 1; z++) {
						if (!shade.contains(Geometry.key(x, 0, z))) {
							open.add(Geometry.key(x, 0, z));
						}
					}
				}
				assertEquals(open, reach(open, minX - 1, 0, minZ - 1), "no holes" + where);

				double ratio = (maxX - minX + 1.0) / (maxZ - minZ + 1.0);
				assertTrue(ratio >= 0.75 && ratio <= 1.33, "round, width to depth " + ratio + where);
				double centreX = sumX / shade.size();
				double centreZ = sumZ / shade.size();
				double radius = 0;
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					radius = Math.max(radius, Math.hypot(leaf.x() - centreX, leaf.z() - centreZ) + 0.5);
				}
				double filled = shade.size() / (Math.PI * radius * radius);
				assertTrue(filled >= 0.7, "fills its circle, " + filled + where);
			}
		}
	}

	@Test
	void noWoodShowsFromAboveAndTheLimbsShowFromTheSide() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject acacia = acacia(seed, age, Map.of());
				Map<Long, Integer> canopyTop = new HashMap<>();
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					canopyTop.merge(Geometry.key(leaf.x(), 0, leaf.z()), leaf.y(), Math::max);
				}
				for (Block block : acacia.blocks()) {
					if (block.role().equals("wood")) {
						assertTrue(canopyTop.getOrDefault(Geometry.key(block.x(), 0, block.z()), -1) > block.y(),
								"wood under leaves at " + block + ", seed " + seed + " at " + age);
					}
				}
			}
			GeneratedObject old = acacia(seed, 1.0, Map.of());
			int clearance = old.measures().get("clearance");
			long limbs = old.tree().branches().stream().filter(branch -> branch.id().startsWith("b0.")).count();
			assertTrue(limbs >= 4 && limbs <= 6, limbs + " limbs, seed " + seed);
			for (Branch branch : old.tree().branches()) {
				if (branch.id().startsWith("b0.")) {
					long below = branch.blocks().stream().filter(index -> old.blocks().get(index).y() < clearance)
							.count();
					assertTrue(below >= 2, branch.id() + " shows under the disc, seed " + seed);
				}
			}
		}
	}

	@Test
	void aFanOfLimbsShowsUnderAThinCanopy() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.85, 1.0}) {
				GeneratedObject acacia = acacia(seed, age, Map.of());
				String where = ", seed " + seed + " at " + age;
				int fork = acacia.tree().branches().getFirst().blocks().stream()
						.mapToInt(index -> acacia.blocks().get(index).y()).max().orElseThrow();
				Map<Long, Integer> bottom = new HashMap<>();
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					bottom.merge(Geometry.key(leaf.x(), 0, leaf.z()), leaf.y(), Math::min);
				}
				Map<Integer, Integer> undersides = new HashMap<>();
				bottom.values().forEach(y -> undersides.merge(y, 1, Integer::sum));
				int underside = undersides.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow()
						.getKey();
				assertTrue(underside - fork - 1 >= 4, "blocks of limb fan between fork " + fork + " and canopy "
						+ underside + where);
				// The outer half of the crown, past the pads that hang along the limbs towards the fork.
				Map<Long, int[]> columns = new HashMap<>();
				for (int index : acacia.tree().foliage()) {
					Block leaf = acacia.blocks().get(index);
					columns.computeIfAbsent(Geometry.key(leaf.x(), 0, leaf.z()),
							key -> new int[] {leaf.x(), leaf.z(), 0})[2]++;
				}
				double centreX = columns.values().stream().mapToInt(column -> column[0]).average().orElseThrow();
				double centreZ = columns.values().stream().mapToInt(column -> column[1]).average().orElseThrow();
				double reach = columns.values().stream()
						.mapToDouble(column -> Math.hypot(column[0] - centreX, column[1] - centreZ)).max().orElseThrow();
				List<int[]> outer = columns.values().stream()
						.filter(column -> Math.hypot(column[0] - centreX, column[1] - centreZ) > reach / 2).toList();
				double thickness = outer.stream().mapToInt(column -> column[2]).average().orElseThrow();
				assertTrue(thickness <= 2.2, "mean thickness of the outer crown " + thickness + where);
			}
		}
	}

	@Test
	void invalidParametersNameTheirPath() {
		expect(json -> limbs(json).add("count", JsonParser.parseString("[3, 7]")), "parameters.limbs.count[1]");
		expect(json -> json.getAsJsonObject("parameters").getAsJsonObject("stands").remove("open"),
				"parameters.stands.open");
		expect(json -> limbs(json).addProperty("spread", 1), "parameters.limbs.spread");
		expect(json -> json.getAsJsonObject("parameters").getAsJsonObject("disc").addProperty("bays", 4),
				"parameters.disc.bays");
		expect(json -> json.getAsJsonObject("parameters").getAsJsonObject("disc").remove("pull"),
				"parameters.disc.pull");
		expect(json -> json.getAsJsonObject("parameters").getAsJsonObject("disc").add("crest",
				JsonParser.parseString("[0.4, 0.9]")), "parameters.disc.crest[1]");
	}

	private static JsonObject limbs(JsonObject json) {
		return json.getAsJsonObject("parameters").getAsJsonObject("limbs");
	}

	private static void expect(Consumer<JsonObject> change, String path) {
		JsonObject json = definition();
		change.accept(json);
		ObjectException e = assertThrows(ObjectException.class, () -> DefinitionReader.read(json, ""), path);
		assertEquals(ObjectException.INVALID_DEFINITION, e.code(), e.getMessage());
		assertEquals(path, e.path(), e.getMessage());
	}

	private static JsonObject definition() {
		try (InputStream in = UmbrellaTest.class.getResourceAsStream("/brutalvanilla/objects/definitions/acacia.json");
				Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static GeneratedObject acacia(long seed, double age, Map<String, String> environment) {
		GeneratedObject acacia = Examples.BUNDLED.generate(new GenerationRequest("aoa:acacia", seed, age,
				environment, Form.STANDING, null));
		assertNotNull(acacia.tree());
		return acacia;
	}

	private static Map<String, Set<Block>> woodByBranch(GeneratedObject object) {
		Map<String, Set<Block>> wood = new HashMap<>();
		for (Branch branch : object.tree().branches()) {
			Set<Block> blocks = new HashSet<>();
			for (int index : branch.blocks()) {
				Block block = object.blocks().get(index);
				if (block.role().equals("wood")) {
					blocks.add(block);
				}
			}
			wood.put(branch.id(), blocks);
		}
		return wood;
	}

	/** The cells face-connected to {@code start} within {@code cells}. */
	private static Set<Long> reach(Set<Long> cells, int x, int y, int z) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		long start = Geometry.key(x, y, z);
		if (cells.contains(start)) {
			reached.add(start);
			open.add(new int[] {x, y, z});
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

	private static boolean nearWood(GeneratedObject object, Block leaf, int distance) {
		for (Block block : object.blocks()) {
			if (block.role().equals("wood") && Math.abs(block.x() - leaf.x()) <= distance
					&& Math.abs(block.z() - leaf.z()) <= distance && Math.abs(block.y() - leaf.y()) <= 3) {
				return true;
			}
		}
		return false;
	}
}
