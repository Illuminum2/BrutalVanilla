package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The fir across ages (081, 083): kept trunk, kept bough identities, connected fans, the preview's proportions. */
class TreeGrowthTest {
	private static final long SEED = 482917362L;
	private static final long[] SEEDS = {SEED, 1, 2, 3, 42, -7, 9007199254740993L, Long.MIN_VALUE, Long.MAX_VALUE};
	private static final double[] AGES = {0.25, 0.65, 1.0};
	private static final Map<String, String> SHELTERED = Map.of("stand", "sheltered_stand");

	@Test
	void sizesFollowTheGrowthCurve() {
		int[] heights = {6, 13, 16};
		int[] widths = {3, 7, 7};
		for (int i = 0; i < AGES.length; i++) {
			GeneratedObject fir = fir(SEED, AGES[i], Map.of());
			assertEquals(heights[i], fir.measures().get("height"), "height at " + AGES[i]);
			assertTrue(fir.measures().get("width") <= widths[i], "width at " + AGES[i]);
			assertEquals(1, fir.measures().get("clearance"));
		}
		GeneratedObject shoot = fir(SEED, 0.0, Map.of());
		assertEquals(List.of(new Block(0, 0, 0, "foliage", Orientation.NONE)), shoot.blocks());
	}

	@Test
	void fansCoverTheTrunkAndLeaveTheTopCornersOpen() {
		for (long seed : SEEDS) {
			for (double age : AGES) {
				GeneratedObject fir = fir(seed, age, Map.of());
				Set<Long> needles = cells(fir, fir.tree().foliage());
				int top = fir.measures().get("height") - 3;
				for (int y = fir.measures().get("clearance"); y <= top; y++) {
					for (Face face : Face.HORIZONTAL) {
						assertTrue(needles.contains(Geometry.key(face.dx, y, face.dz)));
					}
				}
				assertEquals(5, fir.blocks().stream().filter(block -> block.y() == top).count());
			}
		}
	}

	@Test
	void olderTreesKeepTheTrunk() {
		for (long seed : SEEDS) {
			for (Map<String, String> stand : List.of(Map.<String, String>of(), SHELTERED)) {
				Set<Block> earlier = Set.of();
				for (double age : AGES) {
					Set<Block> logs = fir(seed, age, stand).blocks().stream()
							.filter(block -> block.role().equals("wood")).collect(Collectors.toSet());
					assertTrue(logs.containsAll(earlier), "trunk kept at " + age + ", seed " + seed);
					assertTrue(logs.stream().allMatch(block -> block.x() == 0 && block.z() == 0
							&& block.orientation() == Orientation.Y), "one straight column");
					earlier = logs;
				}
			}
		}
	}

	@Test
	void openTreesKeepEveryBoughWithItsTier() {
		for (long seed : SEEDS) {
			Map<String, Integer> earlier = Map.of();
			for (double age : AGES) {
				GeneratedObject fir = fir(seed, age, Map.of());
				Map<String, Integer> tiers = tiers(fir);
				for (Map.Entry<String, Integer> bough : earlier.entrySet()) {
					assertTrue(tiers.containsKey(bough.getKey()), bough.getKey() + " kept at " + age);
					assertEquals(bough.getValue(), tiers.get(bough.getKey()), bough.getKey() + " stays on its tier");
				}
				earlier = tiers;
			}
		}
	}

	@Test
	void standsShedLowBoughsAndKeepTheRest() {
		int shed = 0;
		for (long seed : SEEDS) {
			Map<String, Integer> young = tiers(fir(seed, 0.25, SHELTERED));
			GeneratedObject old = fir(seed, 1.0, SHELTERED);
			Map<String, Integer> kept = tiers(old);
			int clearance = old.measures().get("clearance");
			assertEquals(3, clearance);
			for (Map.Entry<String, Integer> bough : young.entrySet()) {
				if (kept.containsKey(bough.getKey())) {
					assertEquals(bough.getValue(), kept.get(bough.getKey()));
				} else {
					assertTrue(bough.getValue() < clearance, bough.getKey() + " lost only below the skirt");
					shed++;
				}
			}
			assertTrue(kept.values().stream().allMatch(y -> y >= clearance), "no needles below the skirt");
		}
		assertTrue(shed > 0, "some stand trees shed boughs");
	}

	@Test
	void everyBoughIsConnectedToTheTrunkThroughItsOwnBlocks() {
		for (long seed : SEEDS) {
			for (double age : new double[] {0.1, 0.25, 0.4, 0.65, 0.8, 1.0}) {
				GeneratedObject fir = fir(seed, age, Map.of());
				List<Branch> branches = fir.tree().branches();
				Branch trunk = branches.getFirst();
				assertEquals("trunk", trunk.id());
				Set<Long> trunkCells = cells(fir, trunk.blocks());
				for (Branch bough : branches.subList(1, branches.size())) {
					assertEquals("trunk", bough.parent());
					assertTrue(connected(fir, bough.blocks(), trunkCells), bough.id() + " at " + age + ", seed "
							+ seed);
				}
			}
		}
	}

	@Test
	void needlesAreFoliageAndOnlyTheTrunkIsWood() {
		GeneratedObject fir = fir(SEED, 0.65, Map.of());
		Set<Integer> foliage = new HashSet<>(fir.tree().foliage());
		for (int i = 0; i < fir.blocks().size(); i++) {
			Block block = fir.blocks().get(i);
			assertEquals(foliage.contains(i) ? "foliage" : "wood", block.role());
		}
		Set<Integer> listed = new HashSet<>();
		fir.tree().branches().forEach(branch -> listed.addAll(branch.blocks()));
		assertEquals(fir.blocks().size(), listed.size(), "every block belongs to exactly one branch");
	}

	@Test
	void barkFacesOfTheTrunkAreAttachmentCandidates() {
		GeneratedObject fir = fir(SEED, 0.65, Map.of());
		Set<Long> occupied = cells(fir, java.util.stream.IntStream.range(0, fir.blocks().size()).boxed().toList());
		assertFalse(fir.attachments().isEmpty());
		for (Attachment attachment : fir.attachments()) {
			assertEquals("bark", attachment.role());
			assertEquals("trunk", attachment.branch());
			assertFalse(attachment.face() == Face.DOWN && attachment.y() == 0, "the ground is no attachment");
			assertFalse(occupied.contains(Geometry.key(attachment.x() + attachment.face().dx,
					attachment.y() + attachment.face().dy, attachment.z() + attachment.face().dz)), "face exposed");
		}
	}

	/** Each bough with blocks and the height of its tier. */
	private static Map<String, Integer> tiers(GeneratedObject fir) {
		Map<String, Integer> tiers = new HashMap<>();
		for (Branch branch : fir.tree().branches()) {
			if (!branch.id().equals("trunk") && !branch.blocks().isEmpty()) {
				tiers.put(branch.id(), branch.blocks().stream().mapToInt(i -> fir.blocks().get(i).y()).min()
						.getAsInt());
			}
		}
		return tiers;
	}

	private static boolean connected(GeneratedObject object, List<Integer> blocks, Set<Long> anchor) {
		Set<Long> own = cells(object, blocks);
		Set<Long> reached = new HashSet<>();
		ArrayDeque<Block> open = new ArrayDeque<>();
		for (int index : blocks) {
			Block block = object.blocks().get(index);
			for (Face face : Face.values()) {
				if (anchor.contains(Geometry.key(block.x() + face.dx, block.y() + face.dy, block.z() + face.dz))
						&& reached.add(Geometry.key(block.x(), block.y(), block.z()))) {
					open.add(block);
				}
			}
		}
		while (!open.isEmpty()) {
			Block block = open.poll();
			for (int index : blocks) {
				Block next = object.blocks().get(index);
				long key = Geometry.key(next.x(), next.y(), next.z());
				int distance = Math.abs(next.x() - block.x()) + Math.abs(next.y() - block.y())
						+ Math.abs(next.z() - block.z());
				if (distance == 1 && own.contains(key) && reached.add(key)) {
					open.add(next);
				}
			}
		}
		return reached.size() == own.size();
	}

	static Set<Long> cells(GeneratedObject object, List<Integer> blocks) {
		Set<Long> cells = new HashSet<>();
		for (int index : blocks) {
			Block block = object.blocks().get(index);
			cells.add(Geometry.key(block.x(), block.y(), block.z()));
		}
		return cells;
	}

	static GeneratedObject fir(long seed, double age, Map<String, String> environment) {
		GeneratedObject fir = Examples.BUNDLED.generate(new GenerationRequest("aoa:fir", seed, age, environment,
				Form.STANDING, null));
		assertNotNull(fir.tree());
		return fir;
	}
}
