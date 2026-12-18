package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The rainforest shape with the jungle tree: sizes by age, kept trunk and limbs, carried foliage, a data variant. */
class RainforestTest {
	private static final String JUNGLE = "aoa:jungle_tree";
	private static final String UNDERSTORY = "aoa:jungle_understory";
	/** The jungle tree's {@code trunk.thick_from}: limbs keep their start on either side of it, not across it. */
	private static final double THICK_FROM = 0.8;
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.1, 0.25, 0.45, 0.65, 0.85, 1.0};
	private static final Generator BUNDLED = new Generator(Definitions.bundled());

	@Test
	void replays() {
		Examples.checkReplayAges(JUNGLE, SEED);
		Examples.checkReplayAges(UNDERSTORY, SEED);
	}

	@Test
	void aPoleGrowsIntoACanopyTreeAndThenAnEmergentGiant() {
		for (long seed : SEEDS) {
			GeneratedObject young = tree(seed, 0.25, Map.of());
			GeneratedObject mature = tree(seed, 0.65, Map.of());
			GeneratedObject old = tree(seed, 1.0, Map.of());
			assertTrue(between(young.measures().get("height"), 6, 10), "young height, seed " + seed);
			assertTrue(young.measures().get("width") <= 7, "young width, seed " + seed);
			assertTrue(between(mature.measures().get("height"), 18, 24), "mature height, seed " + seed);
			assertTrue(between(mature.measures().get("width"), 11, 22), "mature width, seed " + seed);
			assertTrue(between(old.measures().get("height"), 28, 34), "old height, seed " + seed);
			assertTrue(between(old.measures().get("width"), 17, 28), "old width, seed " + seed);
			assertTrue(old.blocks().size() < 1000, "old block count " + old.blocks().size() + ", seed " + seed);
		}
		GeneratedObject shoot = tree(SEED, 0.0, Map.of());
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), shoot.blocks());
	}

	@Test
	void finsShowFromMidLifeAndOnlyOldTreesGetAThickTrunk() {
		for (long seed : SEEDS) {
			GeneratedObject young = tree(seed, 0.45, Map.of());
			assertFalse(hasRole(young, "root"), "young roots, seed " + seed);
			GeneratedObject mature = tree(seed, 0.65, Map.of());
			assertEquals(1, logsAt(mature, 1), "mature trunk at y = 1, seed " + seed);
			assertEquals(2, mature.tree().branches().stream().filter(b -> b.id().startsWith("root")).count(),
					"mature fins, seed " + seed);
			assertTrue(mature.blocks().stream().anyMatch(b -> b.role().equals("root") && b.y() == 1),
					"mature fins rise against the trunk, seed " + seed);
			GeneratedObject old = tree(seed, 1.0, Map.of());
			assertEquals(4, logsAt(old, 1), "old trunk at y = 1, seed " + seed);
			assertEquals(4, logsAt(old, old.measures().get("crown_base")), "old trunk at the crown base, seed "
					+ seed);
			assertTrue(old.tree().branches().stream().filter(b -> b.id().startsWith("root")).count() >= 3,
					"old fins, seed " + seed);
		}
	}

	@Test
	void olderTreesKeepTheTrunkAndTheStartOfEverySurvivingLimb() {
		for (long seed : SEEDS) {
			for (int i = 1; i < AGES.length; i++) {
				GeneratedObject younger = tree(seed, AGES[i - 1], Map.of());
				GeneratedObject older = tree(seed, AGES[i], Map.of());
				Map<Long, Block> olderBlocks = new HashMap<>();
				for (Block block : older.blocks()) {
					olderBlocks.put(Geometry.key(block.x(), block.y(), block.z()), block);
				}
				for (int index : younger.tree().branches().getFirst().blocks()) {
					Block log = younger.blocks().get(index);
					if (log.role().equals("wood")) {
						Block kept = olderBlocks.get(Geometry.key(log.x(), log.y(), log.z()));
						assertTrue(kept != null && kept.role().equals("wood"), "trunk log " + log + " at " + AGES[i]
								+ ", seed " + seed);
					}
				}
				Map<String, Branch> olderLimbs = new HashMap<>();
				for (Branch branch : older.tree().branches()) {
					olderLimbs.put(branch.id(), branch);
				}
				boolean thickens = AGES[i - 1] < THICK_FROM && AGES[i] >= THICK_FROM;
				for (Branch limb : younger.tree().branches()) {
					Branch kept = olderLimbs.get(limb.id());
					if (!thickens && limb.id().startsWith("b") && !limb.blocks().isEmpty() && kept != null
							&& !kept.blocks().isEmpty()) {
						assertEquals(younger.blocks().get(limb.blocks().getFirst()),
								older.blocks().get(kept.blocks().getFirst()), limb.id() + " at " + AGES[i] + ", seed "
										+ seed);
					}
				}
			}
		}
	}

	@Test
	void woodHangsTogetherAndCarriesEveryLeafCloseBy() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject tree = tree(seed, age, Map.of());
				Map<Long, Block> wood = new HashMap<>();
				Set<Long> all = new HashSet<>();
				for (Block block : tree.blocks()) {
					long key = Geometry.key(block.x(), block.y(), block.z());
					all.add(key);
					if (!block.role().equals("foliage")) {
						wood.put(key, block);
					}
				}
				Block foot = new Block(0, 0, 0, "wood", Orientation.Y);
				assertEquals(wood.size(), reach(foot, wood.keySet()).size(), "wood connected at " + age + ", seed "
						+ seed);
				assertEquals(all.size(), reach(foot, all).size(), "leaves connected at " + age + ", seed " + seed);
				for (int index : tree.tree().foliage()) {
					Block leaf = tree.blocks().get(index);
					boolean near = wood.values().stream().anyMatch(log -> Math.abs(log.x() - leaf.x()) <= 6
							&& Math.abs(log.z() - leaf.z()) <= 6 && Math.abs(log.y() - leaf.y()) <= 4);
					assertTrue(near, "leaf " + leaf + " far from wood at " + age + ", seed " + seed);
				}
			}
		}
	}

	@Test
	void everyBlockIsInOneBranchAndLimbsHangFromTheTrunk() {
		GeneratedObject old = tree(SEED, 1.0, Map.of());
		List<Branch> branches = old.tree().branches();
		assertEquals("trunk", branches.getFirst().id());
		Set<Integer> seen = new HashSet<>();
		for (Branch branch : branches) {
			if (branch != branches.getFirst()) {
				assertEquals("trunk", branch.parent());
			}
			for (int index : branch.blocks()) {
				assertTrue(seen.add(index), "block " + index + " in two branches");
			}
		}
		assertEquals(old.blocks().size(), seen.size());
	}

	@Test
	void aShelteredStandHoldsTheCrownHigher() {
		for (long seed : SEEDS) {
			int open = tree(seed, 1.0, Map.of()).measures().get("crown_base");
			int sheltered = tree(seed, 1.0, Map.of("stand", "sheltered_stand")).measures().get("crown_base");
			assertTrue(sheltered > open, "seed " + seed);
		}
		ObjectException e = assertThrows(ObjectException.class, () -> tree(SEED, 0.65, Map.of("slope", "steep")));
		assertEquals(ObjectException.INVALID_ENVIRONMENT, e.code());
		assertEquals("environment.slope", e.path());
	}

	@Test
	void theUnderstoryTreeIsASlenderLeaningTreeByData() {
		int leaning = 0;
		for (long seed : SEEDS) {
			GeneratedObject tree = BUNDLED.generate(new GenerationRequest(UNDERSTORY, seed, 1.0, Map.of(),
					Form.STANDING, null));
			assertTrue(between(tree.measures().get("height"), 8, 12), "height, seed " + seed);
			assertTrue(between(tree.measures().get("width"), 4, 8), "width, seed " + seed);
			assertEquals(1, logsAt(tree, 0), "seed " + seed);
			assertFalse(hasRole(tree, "root"), "seed " + seed);
			for (Block branch : tree.blocks()) {
				assertTrue(!branch.role().equals("branch") || tree.blocks().stream().anyMatch(b -> b.role().equals(
						"foliage") && b.x() == branch.x() && b.z() == branch.z() && b.y() > branch.y()),
						"bare branch " + branch + ", seed " + seed);
			}
			int top = tree.measures().get("height") - 2;
			if (tree.blocks().stream().anyMatch(b -> b.y() == top && b.role().equals("wood") && b.x() != 0
					|| b.y() == top && b.role().equals("wood") && b.z() != 0)) {
				leaning++;
			}
		}
		assertTrue(leaning >= SEEDS.length / 2, "leaning trees " + leaning);
	}

	@Test
	void parametersAreCheckedWithTheirPaths() {
		JsonObject json = jungle();
		json.getAsJsonObject("parameters").getAsJsonObject("crown").getAsJsonObject("stands").remove("open");
		ObjectException e = assertThrows(ObjectException.class, () -> DefinitionReader.read(json, ""));
		assertEquals("parameters.crown.stands.open", e.path());

		JsonObject extra = jungle();
		extra.getAsJsonObject("parameters").getAsJsonObject("limbs").addProperty("spin", 1);
		e = assertThrows(ObjectException.class, () -> DefinitionReader.read(extra, ""));
		assertEquals(ObjectException.INVALID_DEFINITION, e.code());

		JsonObject reach = jungle();
		reach.getAsJsonObject("parameters").getAsJsonObject("limbs").add("reach", JsonParser.parseString("[1, 0.5]"));
		e = assertThrows(ObjectException.class, () -> DefinitionReader.read(reach, ""));
		assertEquals("parameters.limbs.reach", e.path());
	}

	@Test
	void theFallenFormWorks() {
		GeneratedObject log = BUNDLED.generate(new GenerationRequest(JUNGLE, SEED, null, Map.of(), Form.FALLEN, null));
		assertFalse(log.blocks().isEmpty());
	}

	private static GeneratedObject tree(long seed, double age, Map<String, String> environment) {
		return BUNDLED.generate(new GenerationRequest(JUNGLE, seed, age, environment, Form.STANDING, null));
	}

	private static JsonObject jungle() {
		var stream = RainforestTest.class.getResourceAsStream("/brutalvanilla/objects/definitions/jungle_tree.json");
		return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static boolean between(int value, int min, int max) {
		return value >= min && value <= max;
	}

	private static long logsAt(GeneratedObject tree, int y) {
		return tree.blocks().stream().filter(b -> b.y() == y && b.role().equals("wood")).count();
	}

	private static boolean hasRole(GeneratedObject tree, String role) {
		return tree.blocks().stream().anyMatch(b -> b.role().equals(role));
	}

	/** The cells of {@code cells} face-connected to {@code from}. */
	private static Set<Long> reach(Block from, Set<Long> cells) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		open.add(new int[] {from.x(), from.y(), from.z()});
		reached.add(Geometry.key(from.x(), from.y(), from.z()));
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
