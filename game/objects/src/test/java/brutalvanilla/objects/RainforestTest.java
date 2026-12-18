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

/** The rainforest shape with the kapok: sizes by age, kept trunk and limbs, carried foliage; cacao as a data variant. */
class RainforestTest {
	private static final String KAPOK = "aoa:kapok";
	private static final String CACAO = "aoa:cacao";
	/** The kapok's {@code trunk.thick_from}: limbs keep their start on either side of it, not across it. */
	private static final double THICK_FROM = 0.95;
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.1, 0.25, 0.45, 0.65, 0.85, 1.0};
	private static final Generator BUNDLED = new Generator(Definitions.bundled());

	@Test
	void replays() {
		Examples.checkReplayAges(KAPOK, SEED);
		Examples.checkReplayAges(CACAO, SEED);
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
	void finsShowFromMidLifeAndOnlySomeOldTreesGetAThickTrunk() {
		int thick = 0;
		for (long seed : SEEDS) {
			GeneratedObject young = tree(seed, 0.45, Map.of());
			assertFalse(hasRole(young, "root"), "young roots, seed " + seed);
			GeneratedObject mature = tree(seed, 0.65, Map.of());
			assertEquals(1, logsAt(mature, 1), "mature trunk at y = 1, seed " + seed);
			assertTrue(fins(mature) >= 2, "mature fins, seed " + seed);
			assertTrue(mature.blocks().stream().anyMatch(b -> b.role().equals("root") && b.y() == 1),
					"mature fins rise against the trunk, seed " + seed);
			GeneratedObject aged = tree(seed, 0.85, Map.of());
			assertEquals(1, logsAt(aged, 1), "trunk at 0.85, seed " + seed);
			assertEquals(4L, fins(aged), "fins at 0.85, seed " + seed);
			assertTrue(aged.blocks().stream().anyMatch(b -> b.role().equals("root") && b.y() == 3),
					"fins at 0.85 at least four high, seed " + seed);
			GeneratedObject old = tree(seed, 1.0, Map.of());
			long trunk = logsAt(old, 1);
			assertTrue(trunk == 1 || trunk == 4, "old trunk at y = 1, seed " + seed);
			if (trunk == 4) {
				thick++;
				assertEquals(4, logsAt(old, old.measures().get("crown_base")), "old thick trunk at the crown base, "
						+ "seed " + seed);
			}
			assertEquals(4L, fins(old), "old fins, seed " + seed);
		}
		assertTrue(thick > 0 && thick < SEEDS.length, "thick old trunks " + thick);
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
	void theCacaoIsALowSpreadingTreeByDataWithNoBareLimbOnTop() {
		for (long seed : SEEDS) {
			GeneratedObject tree = BUNDLED.generate(new GenerationRequest(CACAO, seed, 1.0, Map.of(),
					Form.STANDING, null));
			assertTrue(between(tree.measures().get("height"), 6, 9), "height, seed " + seed);
			assertTrue(between(tree.measures().get("width"), 7, 11), "width, seed " + seed);
			assertTrue(tree.measures().get("crown_base") <= 3, "the stem forks low, seed " + seed);
			assertEquals(1, logsAt(tree, 0), "seed " + seed);
			assertFalse(hasRole(tree, "root"), "seed " + seed);
			for (Block wood : tree.blocks()) {
				assertTrue(wood.role().equals("foliage") || wood.role().equals("root") || tree.blocks().stream()
						.anyMatch(b -> b.role().equals("foliage") && b.x() == wood.x() && b.z() == wood.z()
								&& b.y() > wood.y()), "bare wood " + wood + ", seed " + seed);
			}
		}
	}

	@Test
	void parametersAreCheckedWithTheirPaths() {
		JsonObject json = kapok();
		json.getAsJsonObject("parameters").getAsJsonObject("crown").getAsJsonObject("stands").remove("open");
		ObjectException e = assertThrows(ObjectException.class, () -> DefinitionReader.read(json, ""));
		assertEquals("parameters.crown.stands.open", e.path());

		JsonObject extra = kapok();
		extra.getAsJsonObject("parameters").getAsJsonObject("limbs").addProperty("spin", 1);
		e = assertThrows(ObjectException.class, () -> DefinitionReader.read(extra, ""));
		assertEquals(ObjectException.INVALID_DEFINITION, e.code());

		JsonObject reach = kapok();
		reach.getAsJsonObject("parameters").getAsJsonObject("limbs").add("reach", JsonParser.parseString("[1, 0.5]"));
		e = assertThrows(ObjectException.class, () -> DefinitionReader.read(reach, ""));
		assertEquals("parameters.limbs.reach", e.path());
	}

	@Test
	void theFallenFormWorks() {
		GeneratedObject log = BUNDLED.generate(new GenerationRequest(KAPOK, SEED, null, Map.of(), Form.FALLEN, null));
		assertFalse(log.blocks().isEmpty());
	}

	private static GeneratedObject tree(long seed, double age, Map<String, String> environment) {
		return BUNDLED.generate(new GenerationRequest(KAPOK, seed, age, environment, Form.STANDING, null));
	}

	private static JsonObject kapok() {
		var stream = RainforestTest.class.getResourceAsStream("/brutalvanilla/objects/definitions/kapok.json");
		return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static long fins(GeneratedObject tree) {
		return tree.tree().branches().stream().filter(b -> b.id().startsWith("root")).count();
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
