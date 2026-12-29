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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The broadleaf shape with the oaks: kept trunk and limbs across ages, connected wood and leaves, the clearance. */
class BroadleafTest {
	private static final String OAK = "aoa:white_oak";
	private static final List<String> OAKS = List.of(OAK, "aoa:english_oak", "aoa:swamp_oak");
	private static final List<String> SPECIES = List.of(OAK, "aoa:english_oak", "aoa:swamp_oak", "aoa:silver_birch",
			"aoa:aspen", "aoa:poplar", "aoa:southern_magnolia", "aoa:japanese_mountain_cherry",
			"aoa:darwin_woollybutt");
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.25, 0.45, 0.65, 0.85, 1.0};
	private static final Set<String> WOOD = Set.of("wood", "branch", "root", "exposed_wood");

	@Test
	void replaysMatch() {
		Examples.checkReplayAges(OAK, SEED);
		Examples.checkReplayAges("aoa:english_oak", SEED);
		Examples.checkReplayAges("aoa:swamp_oak", SEED);
		Examples.checkReplayAges("aoa:silver_birch", SEED);
		Examples.checkReplayAges("aoa:aspen", SEED);
		Examples.checkReplayAges("aoa:poplar", SEED);
		Examples.checkReplayAges("aoa:southern_magnolia", SEED);
		Examples.checkReplayAges("aoa:japanese_mountain_cherry", SEED);
		Examples.checkReplayAges("aoa:darwin_woollybutt", SEED);
	}

	@Test
	void aShootIsOneLeaf() {
		GeneratedObject shoot = oak(SEED, 0, Map.of());
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), shoot.blocks());
	}

	/** This aspen is so short for its age that the clearance once left no room for its crown. */
	@Test
	void aShortOldTreeKeepsACrown() {
		for (String stand : List.of("open", "sheltered_stand")) {
			long leaves = leaves("aoa:aspen", 1902156788610811387L, 0.988, stand);
			assertTrue(leaves >= 30, () -> leaves + " leaves in " + stand);
		}
	}

	@Test
	void everySeedHasLeavesAtEveryAge() {
		int draws = 3000;
		for (String species : SPECIES) {
			for (int i = 0; i <= draws; i++) {
				long seed = i * 0x9E3779B97F4A7C15L;
				double age = (double) i / draws;
				String stand = i % 2 == 0 ? "open" : "sheltered_stand";
				assertTrue(leaves(species, seed, age, stand) > 0,
						() -> species + " at " + age + ", " + stand + ", seed " + seed);
			}
		}
	}

	private static long leaves(String species, long seed, double age, String stand) {
		return Examples.BUNDLED.generate(new GenerationRequest(species, seed, age, Map.of("stand", stand),
				Form.STANDING, null)).blocks().stream().filter(block -> block.role().equals("foliage")).count();
	}

	@Test
	void olderTreesKeepTheTrunkAndEveryLimbAboveTheClearance() {
		for (long seed : SEEDS) {
			for (int i = 0; i + 1 < AGES.length; i++) {
				GeneratedObject young = oak(seed, AGES[i], Map.of());
				GeneratedObject old = oak(seed, AGES[i + 1], Map.of());
				String at = " from " + AGES[i] + " to " + AGES[i + 1] + ", seed " + seed;
				assertTrue(wood(old, branch(old, "trunk").blocks()).containsAll(wood(young,
						branch(young, "trunk").blocks())), "trunk kept" + at);
				int clearance = old.measures().get("clearance");
				Set<Long> oldWood = wood(old, all(old));
				Map<String, Branch> oldBranches = byId(old);
				for (Branch limb : byId(young).values()) {
					if (limb.id().equals("trunk") || limb.blocks().isEmpty()
							|| base(young, mainLimb(young, limb)) < clearance) {
						continue;
					}
					assertTrue(oldBranches.containsKey(limb.id()), limb.id() + " kept" + at);
					if (oldBranches.get(limb.id()).blocks().isEmpty()) {
						Branch parent = oldBranches.get(limb.parent());
						assertEquals("exposed_wood", old.blocks().get(parent.blocks().getFirst()).role(),
								"only the fork of a dead limb breaks off" + at);
						continue;
					}
					if (old.blocks().get(oldBranches.get(limb.id()).blocks().getFirst()).role().equals("exposed_wood")) {
						continue; // a dead limb has broken off to a stub
					}
					// A cell may pass to another limb when a lower limb is shed, so the positions are checked as a whole.
					assertTrue(oldWood.containsAll(wood(young, limb.blocks())), limb.id() + " grows on" + at);
				}
			}
		}
	}

	@Test
	void everyBlockIsConnectedToTheTrunkAndWoodThroughWood() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject oak = oak(seed, age, Map.of());
				Set<Long> wood = wood(oak, all(oak));
				Set<Long> trunk = wood(oak, branch(oak, "trunk").blocks());
				assertEquals(wood, reach(trunk, wood), "wood connected at " + age + ", seed " + seed);
				Set<Long> everything = TreeGrowthTest.cells(oak, all(oak));
				assertEquals(everything, reach(trunk, everything), "leaves connected at " + age + ", seed " + seed);
			}
		}
	}

	@Test
	void leavesAreFoliageAboveTheClearanceAndEveryBlockHasOneBranch() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject oak = oak(seed, age, Map.of());
				Set<Integer> foliage = new HashSet<>(oak.tree().foliage());
				int clearance = oak.measures().get("clearance");
				for (int i = 0; i < oak.blocks().size(); i++) {
					Block block = oak.blocks().get(i);
					if (foliage.contains(i)) {
						assertEquals("foliage", block.role());
						assertTrue(block.y() >= clearance, "no leaves below the clearance");
					} else {
						assertTrue(WOOD.contains(block.role()), block.role());
					}
				}
				List<Integer> listed = all(oak);
				assertEquals(oak.blocks().size(), listed.size());
				assertEquals(oak.blocks().size(), new HashSet<>(listed).size(), "every block in one branch");
			}
		}
	}

	@Test
	void matureOaksAreWalkableUnder() {
		for (String species : OAKS) {
			for (long seed : SEEDS) {
				assertTrue(generate(species, seed, 0.65).measures().get("clearance") >= 3, species + " seed " + seed);
			}
		}
	}

	@Test
	void eachSpeciesKeepsItsCrownProportion() {
		// The leaf crown's height over the tree's width, the median of many old trees: a ball, a dome, a low dome, an
		// upright ellipse, an ovoid, a column and a broad cone.
		Map<String, double[]> bounds = Map.of(OAK, new double[] {0.7, 0.95}, "aoa:english_oak",
				new double[] {0.35, 0.55}, "aoa:swamp_oak", new double[] {0.3, 0.5},
				"aoa:silver_birch", new double[] {1.6, 2.5}, "aoa:aspen", new double[] {1.1, 1.6}, "aoa:poplar", new double[] {2.8, 4.5},
				"aoa:southern_magnolia", new double[] {1.05, 1.5});
		for (Map.Entry<String, double[]> entry : bounds.entrySet()) {
			double[] ratios = new double[30];
			for (int i = 0; i < ratios.length; i++) {
				GeneratedObject tree = generate(entry.getKey(), SEED + i, 1.0);
				int low = Integer.MAX_VALUE;
				int high = Integer.MIN_VALUE;
				for (Block block : tree.blocks()) {
					if (block.role().equals("foliage")) {
						low = Math.min(low, block.y());
						high = Math.max(high, block.y());
					}
				}
				ratios[i] = (high - low + 1.0) / tree.measures().get("width");
			}
			java.util.Arrays.sort(ratios);
			double median = ratios[ratios.length / 2];
			assertTrue(median >= entry.getValue()[0] && median <= entry.getValue()[1],
					entry.getKey() + ": median crown proportion " + median);
		}
	}

	@Test
	void mostOldOaksHaveAtLeastTwoClefts() {
		for (String species : OAKS) {
			JsonObject json = bundled(species);
			json.getAsJsonObject("parameters").getAsJsonObject("crown").add("clefts",
					JsonParser.parseString("[0, 0]"));
			Generator uncut = new Generator(Definitions.of(List.of(DefinitionReader.read(json, ""))));
			int cleft = 0;
			int trees = 0;
			for (int i = 0; i < 20; i++) {
				for (double age : new double[] {0.85, 1.0}) {
					Set<Long> removed = leaves(uncut.generate(
							new GenerationRequest(species, SEED + i, age, Map.of(), Form.STANDING, null)));
					removed.removeAll(leaves(generate(species, SEED + i, age)));
					// A cleft is a run of missing leaves; a single block is not one.
					int clefts = 0;
					Set<Long> rest = new HashSet<>(removed);
					while (!rest.isEmpty()) {
						Set<Long> run = reach(Set.of(rest.iterator().next()), removed);
						rest.removeAll(run);
						if (run.size() >= 6) {
							clefts++;
						}
					}
					trees++;
					if (clefts >= 2) {
						cleft++;
					}
				}
			}
			assertTrue(cleft >= trees * 0.8, species + ": " + cleft + " of " + trees + " old trees have two clefts");
		}
	}

	@Test
	void anOpenStandOaksLeavesStayHighEnoughToWalkUnder() {
		Map<Double, Integer> lowest = Map.of(0.65, 3, 0.85, 3, 1.0, 4);
		for (String species : OAKS) {
			for (long seed : SEEDS) {
				for (Map.Entry<Double, Integer> entry : lowest.entrySet()) {
					for (Block block : generate(species, seed, entry.getKey()).blocks()) {
						if (block.role().equals("foliage")) {
							assertTrue(block.y() >= entry.getValue(), species + " seed " + seed + " at "
									+ entry.getKey() + ": leaf at y " + block.y());
						}
					}
				}
			}
		}
	}

	@Test
	void noLivingWoodShowsFromAbove() {
		for (String species : SPECIES) {
			for (int i = 0; i < 20; i++) {
				for (double age : AGES) {
					GeneratedObject object = generate(species, SEED + i, age);
					Map<Long, Block> tops = new HashMap<>();
					for (Block block : object.blocks()) {
						tops.merge(Geometry.key(block.x(), 0, block.z()), block, (a, b) -> a.y() >= b.y() ? a : b);
					}
					for (Block top : tops.values()) {
						// Dead wood may stick out, and flare roots lie on the ground beside the trunk.
						assertTrue(Set.of("foliage", "exposed_wood", "root").contains(top.role()),
								species + " seed " + (SEED + i) + " at " + age + ": " + top + " shows from above");
					}
				}
			}
		}
	}

	@Test
	void anOaksCrownSeenFromAboveIsOneBlobWithFewHoles() {
		// Notches at the clefts open to the rim and are no holes; the wider English oak may enclose a few more gaps.
		Map<String, Integer> most = Map.of(OAK, 2, "aoa:english_oak", 4, "aoa:swamp_oak", 4);
		for (String species : OAKS) {
			for (int i = 0; i < 20; i++) {
				for (double age : new double[] {0.65, 0.85, 1.0}) {
					Set<Long> columns = new HashSet<>();
					for (Block block : generate(species, SEED + i, age).blocks()) {
						if (block.role().equals("foliage")) {
							columns.add(Geometry.key(block.x(), 0, block.z()));
						}
					}
					int[] box = {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE};
					for (long key : columns) {
						box[0] = Math.min(box[0], unpack(key, 42) - 1);
						box[1] = Math.max(box[1], unpack(key, 42) + 1);
						box[2] = Math.min(box[2], unpack(key, 0) - 1);
						box[3] = Math.max(box[3], unpack(key, 0) + 1);
					}
					Set<Long> empty = new HashSet<>();
					for (int x = box[0]; x <= box[1]; x++) {
						for (int z = box[2]; z <= box[3]; z++) {
							long key = Geometry.key(x, 0, z);
							if (!columns.contains(key)) {
								empty.add(key);
							}
						}
					}
					String where = species + " seed " + (SEED + i) + " at " + age;
					assertEquals(columns, reach(Set.of(columns.iterator().next()), columns),
							where + ": crown in pieces");
					int holes = empty.size() - reach(Set.of(Geometry.key(box[0], 0, box[2])), empty).size();
					assertTrue(holes <= most.get(species), where + ": " + holes + " holes");
				}
			}
		}
	}

	@Test
	void anOaksLeavesAreOneMassWithoutAFloatingTier() {
		for (String species : OAKS) {
			for (int i = 0; i < 20; i++) {
				for (double age : AGES) {
					Set<Long> leaves = leaves(generate(species, SEED + i, age));
					// A few leaves may sit apart on a limb under the crown; a tier would be dozens.
					Set<Long> rest = new HashSet<>(leaves);
					while (!rest.isEmpty()) {
						Set<Long> mass = reach(Set.of(rest.iterator().next()), leaves);
						rest.removeAll(mass);
						assertTrue(mass.size() < 10 || mass.size() >= leaves.size() * 0.98, species + " seed "
								+ (SEED + i) + " at " + age + ": a separate mass of " + mass.size() + " leaves");
					}
				}
			}
		}
	}

	@Test
	void noLivingOakLimbReachesOutUnderTheCrown() {
		for (String species : OAKS) {
			for (int i = 0; i < 50; i++) {
				for (double age : AGES) {
					GeneratedObject object = generate(species, SEED + i, age);
					int lowest = object.blocks().stream().filter(block -> block.role().equals("foliage"))
							.mapToInt(Block::y).min().orElseThrow();
					for (Block block : object.blocks()) {
						assertTrue(!block.role().equals("branch") || block.y() >= lowest
								|| Math.max(Math.abs(block.x()), Math.abs(block.z())) <= 2, species + " seed "
								+ (SEED + i) + " at " + age + ": bare limb at " + block);
					}
				}
			}
		}
	}

	@Test
	void anOldOaksLowestLimbsLeaveTheTrunkOneByOne() {
		for (String species : OAKS) {
			for (int i = 0; i < 50; i++) {
				GeneratedObject object = generate(species, SEED + i, 1.0);
				int lowest = leaves(object).stream().mapToInt(key -> unpack(key, 21)).min().orElseThrow();
				Set<Integer> heights = new HashSet<>();
				for (Branch limb : object.tree().branches()) {
					if ("trunk".equals(limb.parent()) && !limb.blocks().isEmpty()) {
						int from = base(object, limb);
						assertTrue(from > lowest || heights.add(from), species + " seed " + (SEED + i)
								+ ": two limbs leave the trunk at y " + from);
					}
				}
			}
		}
	}

	@Test
	void aFewLeafMassesHangInAnOaksHollowMostlyNearTheShell() {
		for (String species : OAKS) {
			JsonObject json = bundled(species);
			json.getAsJsonObject("parameters").getAsJsonObject("crown").remove("under");
			Generator empty = new Generator(Definitions.of(List.of(DefinitionReader.read(json, ""))));
			// The hollow's cells and how many are filled, by blocks from the shell.
			int[] cells = new int[32];
			int[] filled = new int[32];
			for (int i = 0; i < 20; i++) {
				GenerationRequest request = GenerationRequest.of(species, SEED + i, 1.0);
				GeneratedObject bare = empty.generate(request);
				Set<Long> wood = wood(bare, all(bare));
				Set<Long> leaves = leaves(Examples.BUNDLED.generate(request));
				Map<Long, Integer> distances = hollow(leaves(bare));
				for (Map.Entry<Long, Integer> cell : distances.entrySet()) {
					if (!wood.contains(cell.getKey())) {
						cells[cell.getValue()]++;
						filled[cell.getValue()] += leaves.contains(cell.getKey()) ? 1 : 0;
					}
				}
			}
			double share = (double) IntStream.of(filled).sum() / IntStream.of(cells).sum();
			assertTrue(share > 0.1 && share < 0.35, species + ": " + share + " of the hollow is filled");
			for (int distance = 1; distance < 4; distance++) {
				double near = (double) filled[distance] / cells[distance];
				double far = (double) filled[distance + 1] / cells[distance + 1];
				assertTrue(far < 0.85 * near, species + ": " + near + " filled " + distance + " from the shell, "
						+ far + " one further");
			}
		}
	}

	/** The cells under a shell of leaves, each with its distance from the shell in blocks. */
	private static Map<Long, Integer> hollow(Set<Long> shell) {
		int lowest = shell.stream().mapToInt(key -> unpack(key, 21)).min().orElseThrow();
		Set<Long> under = new HashSet<>();
		for (long key : shell) {
			for (int y = unpack(key, 21) - 1; y >= lowest; y--) {
				under.add(Geometry.key(unpack(key, 42), y, unpack(key, 0)));
			}
		}
		under.removeAll(shell);
		Map<Long, Integer> distances = new HashMap<>();
		shell.forEach(key -> distances.put(key, 0));
		ArrayDeque<Long> open = new ArrayDeque<>(shell);
		while (!open.isEmpty()) {
			long key = open.remove();
			for (Face face : Face.values()) {
				long next = Geometry.key(unpack(key, 42) + face.dx, unpack(key, 21) + face.dy,
						unpack(key, 0) + face.dz);
				if (under.contains(next) && distances.putIfAbsent(next, distances.get(key) + 1) == null) {
					open.add(next);
				}
			}
		}
		distances.keySet().removeAll(shell);
		return distances;
	}

	@Test
	void aSwampOakIsLowerAndBroaderThanTheOtherOaks() {
		for (String species : List.of(OAK, "aoa:english_oak")) {
			int lower = 0;
			int broader = 0;
			int seeds = 30;
			for (int i = 0; i < seeds; i++) {
				Map<String, Integer> swamp = generate("aoa:swamp_oak", SEED + i, 1.0).measures();
				Map<String, Integer> other = generate(species, SEED + i, 1.0).measures();
				lower += swamp.get("height") < other.get("height") ? 1 : 0;
				broader += swamp.get("width") > other.get("width") ? 1 : 0;
			}
			assertTrue(lower >= 0.8 * seeds, species + ": lower at " + lower + " of " + seeds + " seeds");
			assertTrue(broader >= 0.8 * seeds, species + ": broader at " + broader + " of " + seeds + " seeds");
		}
	}

	@Test
	void aSwampOaksBaseSwellsOnEverySideAndOnlyGrows() {
		Set<Integer> heights = new HashSet<>();
		for (int i = 0; i < 20; i++) {
			Set<Long> younger = Set.of();
			for (double age : AGES) {
				GeneratedObject object = generate("aoa:swamp_oak", SEED + i, age);
				Set<Long> roots = new HashSet<>();
				for (Block block : object.blocks()) {
					if (block.role().equals("root")) {
						roots.add(Geometry.key(block.x(), block.y(), block.z()));
					}
				}
				assertTrue(roots.containsAll(younger), "seed " + (SEED + i) + ": a root is lost by " + age);
				younger = roots;
				for (Face face : Face.HORIZONTAL) {
					int height = 0;
					while (roots.contains(Geometry.key(face.dx, height, face.dz))) {
						height++;
					}
					assertEquals(age >= 0.5, height > 0, "seed " + (SEED + i) + " at " + age + ", " + face);
					if (age == 1) {
						heights.add(height);
					}
				}
			}
		}
		assertEquals(Set.of(1, 2, 3), heights);
	}

	@Test
	void aMagnoliaIsDenseToLowDownInTheOpenAndNarrowOverAHighStemInAStand() {
		for (int i = 0; i < 30; i++) {
			for (double age : new double[] {0.65, 0.85, 1.0}) {
				GeneratedObject open = generate("aoa:southern_magnolia", SEED + i, age);
				GeneratedObject stand = Examples.BUNDLED.generate(new GenerationRequest("aoa:southern_magnolia",
						SEED + i, age, Map.of("stand", "sheltered_stand"), Form.STANDING, null));
				String where = "seed " + (SEED + i) + " at " + age;
				assertTrue(lowestLeaf(open) <= 2, where);
				assertTrue(lowestLeaf(stand) >= 4, where);
				assertTrue(stand.measures().get("width") <= 0.9 * open.measures().get("width"), where);
			}
		}
	}

	@Test
	void aSpreadNamesAStandWithAClearance() {
		JsonObject magnolia = bundled("aoa:southern_magnolia");
		magnolia.getAsJsonObject("parameters").getAsJsonObject("crown").getAsJsonObject("spread")
				.addProperty("windswept", 0.8);
		ObjectException error = assertThrows(ObjectException.class, () -> DefinitionReader.read(magnolia, ""));
		assertEquals("parameters.crown.spread.windswept", error.path());
	}

	private static int lowestLeaf(GeneratedObject object) {
		return object.blocks().stream().filter(block -> block.role().equals("foliage")).mapToInt(Block::y).min()
				.orElseThrow();
	}

	@Test
	void poplarsDifferFromSeedToSeed() {
		Set<Integer> widths = new HashSet<>();
		Set<Integer> starts = new HashSet<>();
		Set<Integer> heights = new HashSet<>();
		for (int i = 0; i < 50; i++) {
			Set<Long> leaves = leaves(generate("aoa:poplar", SEED + i, 1.0));
			widths.add(2 * leaves.stream().mapToInt(key -> unpack(key, 42)).max().orElseThrow() + 1);
			starts.add(leaves.stream().mapToInt(key -> unpack(key, 21)).min().orElseThrow());
			heights.add(leaves.stream().mapToInt(key -> unpack(key, 21)).max().orElseThrow());
		}
		assertEquals(Set.of(3, 5), widths, "widths");
		assertTrue(starts.size() >= 3, "crowns start at " + starts);
		assertTrue(heights.size() >= 6, "tops at " + heights);
	}

	@Test
	void aPoplarIsAClosedRoundColumn() {
		for (int i = 0; i < 50; i++) {
			for (double age : AGES) {
				GeneratedObject object = generate("aoa:poplar", SEED + i, age);
				String where = "seed " + (SEED + i) + " at " + age;
				Set<Long> leaves = leaves(object);
				Set<Long> wood = wood(object, all(object));
				for (long key : leaves) {
					// The same a quarter turn round the trunk, unless a limb stands there.
					long turned = Geometry.key(-unpack(key, 0), unpack(key, 21), unpack(key, 42));
					assertTrue(leaves.contains(turned) || wood.contains(turned), where + ": uneven at y "
							+ unpack(key, 21));
				}
				int lowest = leaves.stream().mapToInt(key -> unpack(key, 21)).min().orElseThrow();
				for (Block log : object.blocks()) {
					if (!WOOD.contains(log.role()) || log.y() < lowest) {
						continue;
					}
					for (Face face : Face.HORIZONTAL) {
						boolean covered = false;
						for (int out = 1; out <= 4; out++) {
							covered |= leaves.contains(Geometry.key(log.x() + out * face.dx, log.y(),
									log.z() + out * face.dz));
						}
						assertTrue(covered, where + ": " + log + " shows");
					}
				}
			}
		}
	}

	@Test
	void aStandRaisesTheCrownAndUnknownEnvironmentsFail() {
		GeneratedObject stand = oak(SEED, 0.65, Map.of("stand", "sheltered_stand"));
		assertTrue(stand.measures().get("clearance") > oak(SEED, 0.65, Map.of()).measures().get("clearance"));
		ObjectException e = assertThrows(ObjectException.class, () -> oak(SEED, 0.65, Map.of("light", "dim")));
		assertEquals(ObjectException.INVALID_ENVIRONMENT, e.code());
		assertEquals("environment.light", e.path());
	}

	@Test
	void aFallingClearanceIsRejectedWithItsPath() {
		JsonObject json = bundled(OAK);
		json.getAsJsonObject("parameters").getAsJsonObject("crown").getAsJsonObject("clearance")
				.add("open", JsonParser.parseString("[[0, 2], [1, 1]]"));
		ObjectException e = assertThrows(ObjectException.class, () -> DefinitionReader.read(json, ""));
		assertEquals(ObjectException.INVALID_DEFINITION, e.code());
		assertEquals("parameters.crown.clearance.open[1][1]", e.path());
	}

	private static GeneratedObject oak(long seed, double age, Map<String, String> environment) {
		return Examples.BUNDLED.generate(new GenerationRequest(OAK, seed, age, environment, Form.STANDING, null));
	}

	private static GeneratedObject generate(String species, long seed, double age) {
		return Examples.BUNDLED.generate(new GenerationRequest(species, seed, age, Map.of(), Form.STANDING, null));
	}

	private static JsonObject bundled(String species) {
		String path = "/brutalvanilla/objects/definitions/" + species.substring(species.indexOf(':') + 1) + ".json";
		try (var in = BroadleafTest.class.getResourceAsStream(path)) {
			return JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(in), StandardCharsets.UTF_8))
					.getAsJsonObject();
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static Map<String, Branch> byId(GeneratedObject object) {
		Map<String, Branch> branches = new HashMap<>();
		for (Branch branch : object.tree().branches()) {
			branches.put(branch.id(), branch);
		}
		return branches;
	}

	private static Branch branch(GeneratedObject object, String id) {
		return byId(object).get(id);
	}

	/** The limb a fork grows from, or the limb itself. */
	private static Branch mainLimb(GeneratedObject object, Branch limb) {
		return limb.parent().equals("trunk") ? limb : branch(object, limb.parent());
	}

	/** The height where a limb leaves the trunk. */
	private static int base(GeneratedObject object, Branch limb) {
		return object.blocks().get(limb.blocks().getFirst()).y();
	}

	/** The cells of the foliage. */
	private static Set<Long> leaves(GeneratedObject object) {
		Set<Long> cells = new HashSet<>();
		for (Block block : object.blocks()) {
			if (block.role().equals("foliage")) {
				cells.add(Geometry.key(block.x(), block.y(), block.z()));
			}
		}
		return cells;
	}

	private static List<Integer> all(GeneratedObject object) {
		return object.tree().branches().stream().flatMap(branch -> branch.blocks().stream()).toList();
	}

	/** The cells of the wood among {@code blocks}. */
	private static Set<Long> wood(GeneratedObject object, List<Integer> blocks) {
		Set<Long> cells = new HashSet<>();
		for (int index : blocks) {
			Block block = object.blocks().get(index);
			if (WOOD.contains(block.role())) {
				cells.add(Geometry.key(block.x(), block.y(), block.z()));
			}
		}
		return cells;
	}

	/** A crown of tufts shows sky between its leaves from the side, which a closed crown does not. */
	@Test
	void aCrownOfTuftsIsOpen() {
		double closed = gaps("aoa:silver_birch");
		for (String species : List.of("aoa:japanese_mountain_cherry", "aoa:darwin_woollybutt")) {
			double open = gaps(species);
			assertTrue(closed < 0.5 && open > 1, () -> species + " has " + open + " gaps, a birch " + closed);
		}
	}

	@Test
	void aWoollybuttsTuftsStandApart() {
		int apart = 0;
		for (long seed = 0; seed < 64; seed++) {
			Set<Long> left = leaves(generate("aoa:darwin_woollybutt", seed, 1.0));
			int tufts = 0;
			while (!left.isEmpty()) {
				left.removeAll(reach(Set.of(left.iterator().next()), left));
				tufts++;
			}
			apart += tufts >= 2 ? 1 : 0;
		}
		assertTrue(apart >= 56, apart + " of 64 crowns in separate tufts");
	}

	/** Rough bark below and smooth above, changing at one height for life. */
	@Test
	void aWoollybuttsBarkTurnsSmoothPartWayUp() {
		for (long seed = 0; seed < 64; seed++) {
			int smooth = smoothFrom(seed, 1.0);
			assertTrue(smooth >= 4 && smooth <= 10, "seed " + seed + " turns smooth at " + smooth);
			assertEquals(smooth, smoothFrom(seed, 0.65), "seed " + seed);
		}
	}

	/** The lowest smooth log of a woollybutt's trunk, with nothing rough above it. */
	private static int smoothFrom(long seed, double age) {
		GeneratedObject tree = generate("aoa:darwin_woollybutt", seed, age);
		List<Block> logs = branch(tree, "trunk").blocks().stream().map(tree.blocks()::get).toList();
		int smooth = logs.stream().filter(log -> log.role().equals("branch")).mapToInt(Block::y).min().orElseThrow();
		assertTrue(logs.stream().noneMatch(log -> log.role().equals("wood") && log.y() >= smooth), "seed " + seed);
		return smooth;
	}

	/** The mean number of places in an old tree's crown, seen from the south, where neither leaf nor wood is. */
	private static double gaps(String species) {
		int gaps = 0;
		for (long seed = 0; seed < 64; seed++) {
			Map<Integer, Set<Integer>> rows = new HashMap<>();
			Examples.BUNDLED.generate(GenerationRequest.of(species, seed, 1.0)).blocks()
					.forEach(block -> rows.computeIfAbsent(block.y(), y -> new HashSet<>()).add(block.x()));
			gaps += rows.values().stream().mapToInt(row -> Collections.max(row) - Collections.min(row) + 1 - row.size())
					.sum();
		}
		return gaps / 64.0;
	}

	/** The cells of {@code within} face-connected to {@code from} through {@code within}. */
	private static Set<Long> reach(Set<Long> from, Set<Long> within) {
		Map<Long, int[]> positions = new HashMap<>();
		for (long key : within) {
			positions.put(key, new int[] {unpack(key, 42), unpack(key, 21), unpack(key, 0)});
		}
		Set<Long> reached = new HashSet<>(from);
		ArrayDeque<Long> open = new ArrayDeque<>(from);
		while (!open.isEmpty()) {
			int[] p = positions.get(open.poll());
			for (Face face : Face.values()) {
				long next = Geometry.key(p[0] + face.dx, p[1] + face.dy, p[2] + face.dz);
				if (within.contains(next) && reached.add(next)) {
					open.add(next);
				}
			}
		}
		return reached;
	}

	private static int unpack(long key, int shift) {
		return (int) (key << (43 - shift) >> 43);
	}
}
