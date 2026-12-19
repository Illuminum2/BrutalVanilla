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

/**
 * The rainforest shape with the kapok: sizes by age, root foot, kept trunk and limbs, carried foliage; cacao as a data
 * variant.
 */
class RainforestTest {
	private static final String KAPOK = "aoa:kapok";
	private static final String CACAO = "aoa:cacao";
	/** The kapok's {@code trunk.thick_from}: limbs keep their start on either side of it, not across it. */
	private static final double THICK_FROM = 0.85;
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
			assertTrue(between(mature.measures().get("height"), 16, 24), "mature height, seed " + seed);
			assertTrue(between(mature.measures().get("width"), 11, 22), "mature width, seed " + seed);
			assertTrue(between(old.measures().get("height"), 24, 34), "old height, seed " + seed);
			assertTrue(between(old.measures().get("width"), 17, 28), "old width, seed " + seed);
			assertTrue(old.blocks().size() < 1200, "old block count " + old.blocks().size() + ", seed " + seed);
		}
		GeneratedObject shoot = tree(SEED, 0.0, Map.of());
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), shoot.blocks());
	}

	@Test
	void aCollarGrowsIntoFinsAndSomeOldTreesGetAThickOrGiantTrunk() {
		int thick = 0;
		for (long seed : SEEDS) {
			GeneratedObject young = tree(seed, 0.45, Map.of());
			assertTrue(hasRole(young, "root"), "young collar, seed " + seed);
			assertTrue(young.blocks().stream().noneMatch(b -> b.role().equals("root") && b.y() > 0),
					"the young collar is one high, seed " + seed);
			GeneratedObject mature = tree(seed, 0.65, Map.of());
			assertEquals(1, logsAt(mature, 1), "mature trunk at y = 1, seed " + seed);
			assertTrue(fins(mature) >= 2, "mature fins, seed " + seed);
			GeneratedObject aged = tree(seed, 0.85, Map.of());
			long agedTrunk = logsAt(aged, 1);
			assertTrue(agedTrunk == 1 || agedTrunk == 4, "trunk at 0.85, seed " + seed);
			assertEquals(4L, fins(aged), "fins at 0.85, seed " + seed);
			assertTrue(aged.blocks().stream().anyMatch(b -> b.role().equals("root") && b.y() == 2),
					"the foot at 0.85 at least three high, seed " + seed);
			GeneratedObject old = tree(seed, 1.0, Map.of());
			long trunk = logsAt(old, 1);
			assertTrue(trunk == 1 || trunk == 4 || trunk == 9, "old trunk at y = 1, seed " + seed);
			if (trunk > 1) {
				thick++;
				// Four logs, or six where the leaning trunk steps across.
				assertTrue(logsAt(old, old.measures().get("crown_base")) >= 4, "old thick trunk at the crown base, "
						+ "seed " + seed);
			}
			assertEquals(4L, fins(old), "old fins, seed " + seed);
		}
		assertTrue(thick > 0 && thick < SEEDS.length, "thick old trunks " + thick);
	}

	@Test
	void aboutHalfTheOldTreesAreThickAndAFewGiant() {
		int thick = 0;
		int giant = 0;
		for (long seed = 0; seed < 200; seed++) {
			long trunk = logsAt(tree(seed, 1.0, Map.of()), 1);
			thick += trunk == 4 ? 1 : 0;
			giant += trunk == 9 ? 1 : 0;
		}
		assertTrue(between(thick + giant, 70, 130), "thick or giant " + (thick + giant) + " of 200");
		assertTrue(between(giant, 6, 30), "giant " + giant + " of 200");
	}

	@Test
	void aboutAThirdOfTheSlimTreesHaveASmallFootAndAThirdAMediumOneWhileThickTreesKeepAFullOne() {
		int[] slim = new int[3];
		for (long seed = 0; seed < 300; seed++) {
			GeneratedObject tree = tree(seed, 1.0, Map.of());
			int reach = 0;
			int high = 0;
			for (Block block : tree.blocks()) {
				if (block.role().equals("root")) {
					reach = Math.max(reach, Math.max(Math.abs(block.x()), Math.abs(block.z())));
					high = Math.max(high, block.y() + 1);
				}
			}
			if (logsAt(tree, 1) > 1) {
				assertTrue(reach >= 4, "a thick tree's full foot, seed " + seed);
				continue;
			}
			int size = reach <= 2 ? 0 : reach == 3 ? 1 : 2;
			slim[size]++;
			if (size == 0) {
				assertTrue(high <= 2 && fins(tree) <= 2, "a small foot: a low collar and two stubs, seed " + seed);
			}
		}
		int total = slim[0] + slim[1] + slim[2];
		for (int size = 0; size < 3; size++) {
			assertTrue(slim[size] > total / 5 && slim[size] < total / 2, "foot size " + size + ": " + slim[size]
					+ " of " + total);
		}
	}

	@Test
	void halfASlimTreesLimbsShowUnderTheCanopyAndAThickTreeHasAFewThickOnes() {
		for (long seed = 0; seed < 40; seed++) {
			for (double age : new double[] {0.85, 1.0}) {
				GeneratedObject tree = tree(seed, age, Map.of());
				Map<Long, Integer> bottom = new HashMap<>();
				for (Block block : tree.blocks()) {
					if (block.role().equals("foliage")) {
						bottom.merge(Geometry.key(block.x(), 0, block.z()), block.y(), Math::min);
					}
				}
				int limbs = 0;
				int shown = 0;
				for (Branch branch : tree.tree().branches()) {
					if (!branch.id().startsWith("b") || branch.blocks().isEmpty()) {
						continue;
					}
					limbs++;
					int bare = 0;
					for (int index : branch.blocks()) {
						Block log = tree.blocks().get(index);
						boolean under = false;
						for (int dx = -1; dx <= 1; dx++) {
							for (int dz = -1; dz <= 1; dz++) {
								under |= bottom.getOrDefault(Geometry.key(log.x() + dx, 0, log.z() + dz),
										Integer.MAX_VALUE) <= log.y();
							}
						}
						bare += under ? 0 : 1;
					}
					shown += bare >= 3 ? 1 : 0;
				}
				if (logsAt(tree, 1) == 1) {
					assertTrue(between(limbs, 3, 10), limbs + " limbs, seed " + seed + " at " + age);
					assertTrue(shown * 2 >= limbs, shown + " of " + limbs + " limbs show three logs, seed " + seed + " at " + age);
				} else {
					assertTrue(between(limbs, 3, 4), limbs + " thick limbs, seed " + seed + " at " + age);
				}
			}
		}
	}

	@Test
	void aYoungCacaoIsAStemInACompactTuft() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.25, 0.35}) {
				GeneratedObject tree = BUNDLED.generate(new GenerationRequest(CACAO, seed, age, Map.of(),
						Form.STANDING, null));
				Set<Long> cells = new HashSet<>();
				int logs = 0;
				for (Block block : tree.blocks()) {
					cells.add(Geometry.key(block.x(), block.y(), block.z()));
					assertTrue(Math.abs(block.x()) <= 1 && Math.abs(block.z()) <= 1, "3 wide, seed " + seed);
					if (!block.role().equals("foliage")) {
						assertTrue(block.x() == 0 && block.z() == 0, "the stem, seed " + seed);
						logs++;
					}
				}
				assertTrue(between(logs, 1, 2), logs + " stem logs, seed " + seed);
				assertTrue(between(tree.measures().get("height"), 3, 4), "height, seed " + seed);
				for (Block block : tree.blocks()) {
					boolean touches = false;
					for (Face face : Face.values()) {
						touches |= cells.contains(Geometry.key(block.x() + face.dx, block.y() + face.dy,
								block.z() + face.dz));
					}
					assertTrue(touches, "every block touches another by a face: " + block + ", seed " + seed);
				}
			}
		}
	}

	@Test
	void theCollarRingsTheFootAndEveryFinGrowsOutOfIt() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.65, 0.85, 1.0}) {
				GeneratedObject tree = tree(seed, age, Map.of());
				int[] foot = foot(tree);
				Set<Long> roots = new HashSet<>();
				Set<Long> collar = new HashSet<>();
				for (Block block : tree.blocks()) {
					if (block.role().equals("root")) {
						long key = Geometry.key(block.x(), block.y(), block.z());
						roots.add(key);
						if (block.y() == 0 && outside(foot, block.x(), block.z()) == 1) {
							collar.add(key);
						}
					}
				}
				for (int x = foot[0] - 1; x <= foot[1] + 1; x++) {
					for (int z = foot[2] - 1; z <= foot[3] + 1; z++) {
						if (outside(foot, x, z) == 1) {
							assertTrue(collar.contains(Geometry.key(x, 0, z)), "collar gap at " + x + ", " + z + " at "
									+ age + ", seed " + seed);
						}
					}
				}
				Set<Long> reached = new HashSet<>();
				for (long key : collar) {
					reached.addAll(reach(key, roots));
				}
				assertEquals(roots.size(), reached.size(), "detached root at " + age + ", seed " + seed);
			}
		}
	}

	@Test
	void finsOnAThickTrunkAreTwoWideAtTheStem() {
		int checked = 0;
		for (long seed = 0; seed < 40; seed++) {
			GeneratedObject tree = tree(seed, 0.85, Map.of());
			if (logsAt(tree, 1) != 4) {
				continue;
			}
			int[] foot = foot(tree);
			Map<Long, Block> roots = new HashMap<>();
			for (Block block : tree.blocks()) {
				if (block.role().equals("root") && block.y() == 0) {
					roots.put(Geometry.key(block.x(), 0, block.z()), block);
				}
			}
			for (Branch fin : tree.tree().branches()) {
				if (!fin.id().startsWith("root")) {
					continue;
				}
				Block tip = fin.blocks().stream().map(tree.blocks()::get)
						.max((a, c) -> Integer.compare(outside(foot, a.x(), a.z()), outside(foot, c.x(), c.z())))
						.orElseThrow();
				int stem = 0;
				for (int along = 0; along < 2; along++) {
					int x = tip.x() > foot[1] ? foot[1] + 2 : tip.x() < foot[0] ? foot[0] - 2 : foot[0] + along;
					int z = tip.z() > foot[3] ? foot[3] + 2 : tip.z() < foot[2] ? foot[2] - 2 : foot[2] + along;
					stem += roots.containsKey(Geometry.key(x, 0, z)) ? 1 : 0;
				}
				assertEquals(2, stem, fin.id() + " at the stem, seed " + seed);
				checked++;
			}
		}
		assertTrue(checked > 20, "fins checked " + checked);
	}

	@Test
	void oldLimbsShowBareBelowAFlatCanopyThatHidesTheWood() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.65, 0.85, 1.0}) {
				GeneratedObject tree = tree(seed, age, Map.of());
				Map<Long, Block> topmost = new HashMap<>();
				for (Block block : tree.blocks()) {
					if (block.role().equals("root")) {
						continue;
					}
					topmost.merge(Geometry.key(block.x(), 0, block.z()), block, (a, c) -> a.y() >= c.y() ? a : c);
				}
				for (Block top : topmost.values()) {
					assertEquals("foliage", top.role(), "wood " + top + " seen from above at " + age + ", seed " + seed);
				}
				Block any = topmost.values().iterator().next();
				assertEquals(topmost.size(), reach(Geometry.key(any.x(), 0, any.z()), topmost.keySet()).size(),
						"the canopy is one piece from above at " + age + ", seed " + seed);
				if (age < 0.85) {
					continue;
				}
				int lowestLimb = tree.blocks().stream().filter(b -> b.role().equals("branch")).mapToInt(Block::y)
						.min().orElseThrow();
				int lowestLeaf = tree.blocks().stream().filter(b -> b.role().equals("foliage")
						&& Math.max(Math.abs(b.x()), Math.abs(b.z())) <= 3).mapToInt(Block::y).min().orElseThrow();
				assertTrue(lowestLeaf - lowestLimb >= 2, "bare limb " + (lowestLeaf - lowestLimb) + " at " + age
						+ ", seed " + seed);
			}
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
	void theCacaoIsASmallRoundHeadOnAShortStemByData() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.85, 1.0}) {
				GeneratedObject tree = BUNDLED.generate(new GenerationRequest(CACAO, seed, age, Map.of(),
						Form.STANDING, null));
				int height = tree.measures().get("height");
				int width = tree.measures().get("width");
				assertTrue(between(height, 6, 15), "height " + height + ", seed " + seed);
				assertTrue(between(width, 6, 10), "width " + width + ", seed " + seed);
				assertTrue(tree.measures().get("crown_base") <= 3, "the stem forks low, seed " + seed);
				assertEquals(1, logsAt(tree, 0), "seed " + seed);
				assertFalse(hasRole(tree, "root"), "seed " + seed);
				Map<Long, Integer> bottom = new HashMap<>();
				for (Block leaf : tree.blocks()) {
					if (leaf.role().equals("foliage")) {
						bottom.merge(Geometry.key(leaf.x(), 0, leaf.z()), leaf.y(), Math::min);
					}
				}
				int lowest = bottom.values().stream().mapToInt(Integer::intValue).min().orElseThrow();
				assertTrue(lowest >= 2, "lowest leaf " + lowest + ", seed " + seed);
				double ratio = (height - lowest) / (double) width;
				assertTrue(ratio >= 0.6 && ratio <= 1.3, "crown height to width " + ratio + ", seed " + seed);
				for (Map.Entry<Long, Integer> column : bottom.entrySet()) {
					int x = unpackX(column.getKey());
					int z = unpackZ(column.getKey());
					int[][] around = {{x + 1, z}, {x - 1, z}, {x, z + 1}, {x, z - 1}};
					int higher = 0;
					int neighbours = 0;
					for (int[] cell : around) {
						Integer next = bottom.get(Geometry.key(cell[0], 0, cell[1]));
						if (next != null) {
							neighbours++;
							higher += next >= column.getValue() + 2 ? 1 : 0;
						}
					}
					assertTrue(neighbours == 0 || higher < neighbours, "a leaf column hangs at " + x + ", "
							+ column.getValue() + ", " + z
							+ ", seed " + seed);
				}
				for (Block wood : tree.blocks()) {
					assertTrue(wood.role().equals("foliage") || tree.blocks().stream()
							.anyMatch(b -> b.role().equals("foliage") && b.x() == wood.x() && b.z() == wood.z()
									&& b.y() > wood.y()), "bare wood " + wood + ", seed " + seed);
				}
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

		JsonObject giant = kapok();
		giant.getAsJsonObject("parameters").getAsJsonObject("trunk").remove("thick_from");
		e = assertThrows(ObjectException.class, () -> DefinitionReader.read(giant, ""));
		assertEquals(ObjectException.INVALID_DEFINITION, e.code());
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

	/** The trunk's footprint at the ground: min x, max x, min z, max z. */
	private static int[] foot(GeneratedObject tree) {
		int[] foot = {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE};
		for (Block log : tree.blocks()) {
			if (log.y() == 0 && log.role().equals("wood")) {
				foot[0] = Math.min(foot[0], log.x());
				foot[1] = Math.max(foot[1], log.x());
				foot[2] = Math.min(foot[2], log.z());
				foot[3] = Math.max(foot[3], log.z());
			}
		}
		return foot;
	}

	/** How many cells outside the footprint {@code (x, z)} lies, counted like a king's moves. */
	private static int outside(int[] foot, int x, int z) {
		return Math.max(Math.max(foot[0] - x, x - foot[1]), Math.max(foot[2] - z, z - foot[3]));
	}

	/** The axes of a {@link Geometry#key}, sign-extended from 21 bits. */
	private static int unpackX(long key) {
		return (int) (key << 1 >> 43);
	}

	private static int unpackY(long key) {
		return (int) (key << 22 >> 43);
	}

	private static int unpackZ(long key) {
		return (int) (key << 43 >> 43);
	}

	private static Set<Long> reach(Block from, Set<Long> cells) {
		return reach(Geometry.key(from.x(), from.y(), from.z()), cells);
	}

	/** The cells of {@code cells} face-connected to {@code from}. */
	private static Set<Long> reach(long from, Set<Long> cells) {
		Set<Long> reached = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		open.add(new int[] {unpackX(from), unpackY(from), unpackZ(from)});
		reached.add(from);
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
