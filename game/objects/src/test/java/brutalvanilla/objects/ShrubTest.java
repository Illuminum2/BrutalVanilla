package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The shrub shape through the Gambel Oak: several uneven stems under one broken crown, no main trunk. */
class ShrubTest {
	private static final long SEED = 482917362L;
	private static final int SEEDS = 100;
	private static final double[] AGES = {0.1, 0.25, 0.45, 0.65, 0.85, 1.0};
	private static final List<String> STANDS = List.of("open", "sheltered_stand", "wind_beaten");

	@Test
	void replaysMatch() {
		Examples.checkReplayAges("aoa:gambel_oak", SEED);
	}

	@Test
	void olderShrubsKeepAllTheirWoodAndStems() {
		for (String stand : STANDS) {
			for (long seed = 0; seed < SEEDS; seed++) {
				Set<Long> earlier = Set.of();
				List<String> ids = shrub(seed, 0, stand).tree().branches().stream().map(Branch::id).toList();
				for (double age : AGES) {
					GeneratedObject shrub = shrub(seed, age, stand);
					Set<Long> wood = wood(shrub);
					assertTrue(wood.containsAll(earlier), "wood kept at " + age + ", seed " + seed);
					assertEquals(ids, shrub.tree().branches().stream().map(Branch::id).toList());
					earlier = wood;
				}
			}
		}
	}

	/** Every stem stands on the ground by itself, is one piece and ends under leaves. */
	@Test
	void everyStemStandsOnItsOwnFoot() {
		for (String stand : STANDS) {
			for (long seed = 0; seed < SEEDS; seed++) {
				for (double age : AGES) {
					GeneratedObject shrub = shrub(seed, age, stand);
					Set<Integer> foliage = new HashSet<>(shrub.tree().foliage());
					Set<Long> all = shrub.blocks().stream().map(FormerTree::key).collect(Collectors.toSet());
					for (Branch stem : shrub.tree().branches()) {
						List<Block> logs = stem.blocks().stream().filter(index -> !foliage.contains(index))
								.map(shrub.blocks()::get).toList();
						if (logs.isEmpty()) {
							continue;
						}
						String where = stem.id() + " at " + age + ", seed " + seed + " " + stand;
						assertEquals(0, logs.getFirst().y(), where);
						for (int i = 1; i < logs.size(); i++) {
							Block a = logs.get(i - 1), b = logs.get(i);
							assertEquals(1, Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) + Math.abs(a.z() - b.z()),
									"one piece, " + where);
						}
						Block end = logs.getLast();
						assertTrue(all.contains(Geometry.key(end.x(), end.y() + 1, end.z())), "covered, " + where);
					}
				}
			}
		}
	}

	@Test
	void anOldThicketHasSeveralStemsOfUnevenHeight() {
		int uneven = 0, grounded = 0, shown = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject shrub = shrub(seed, 1, "open");
			Set<Integer> foliage = new HashSet<>(shrub.tree().foliage());
			List<Integer> tops = shrub.tree().branches().stream().map(stem -> stem.blocks().stream()
					.filter(index -> !foliage.contains(index)).mapToInt(index -> shrub.blocks().get(index).y()).max()
					.orElseThrow()).toList();
			assertTrue(tops.size() >= 3, tops.size() + " stems, seed " + seed);
			uneven += tops.stream().distinct().count() > 1 ? 1 : 0;
			// Leaves reach the ground in places, and stems show between them.
			List<Block> low = shrub.blocks().stream().filter(block -> block.y() == 0).toList();
			grounded += low.stream().anyMatch(block -> block.role().equals("foliage")) ? 1 : 0;
			Set<Long> leaves = foliage.stream().map(index -> FormerTree.key(shrub.blocks().get(index)))
					.collect(Collectors.toSet());
			shown += low.stream().filter(block -> !block.role().equals("foliage")).anyMatch(block -> Stream.of(
					Face.HORIZONTAL).anyMatch(face -> !leaves.contains(Geometry.key(block.x() + face.dx, 0,
							block.z() + face.dz)))) ? 1 : 0;
		}
		assertTrue(uneven > 0.8 * SEEDS, uneven + " uneven");
		assertTrue(grounded > 0.6 * SEEDS, grounded + " with leaves on the ground");
		assertTrue(shown > 0.9 * SEEDS, shown + " with a stem that shows");
	}

	@Test
	void windKeepsItLow() {
		for (long seed = 0; seed < SEEDS; seed++) {
			assertTrue(shrub(seed, 1, "wind_beaten").measures().get("height") < shrub(seed, 1, "open").measures()
					.get("height"), "seed " + seed);
		}
	}

	@Test
	void aThicketLeavesNoStumpOrBrokenTrunk() {
		for (Form form : List.of(Form.STUMP, Form.BROKEN, Form.FALLEN)) {
			assertEquals(ObjectException.INVALID_REQUEST, assertThrows(ObjectException.class,
					() -> Examples.BUNDLED.generate(new GenerationRequest("aoa:gambel_oak", 1, 1.0, Map.of(), form, null)))
					.code());
		}
	}

	@Test
	void anUnknownStandIsAnError() {
		assertEquals(ObjectException.INVALID_ENVIRONMENT,
				assertThrows(ObjectException.class, () -> shrub(1, 1, "swamp")).code());
	}

	private static Set<Long> wood(GeneratedObject shrub) {
		Set<Integer> foliage = new HashSet<>(shrub.tree().foliage());
		Set<Long> wood = new HashSet<>();
		for (int i = 0; i < shrub.blocks().size(); i++) {
			if (!foliage.contains(i)) {
				wood.add(FormerTree.key(shrub.blocks().get(i)));
			}
		}
		return wood;
	}

	private static GeneratedObject shrub(long seed, double age, String stand) {
		return Examples.BUNDLED.generate(new GenerationRequest("aoa:gambel_oak", seed, age, Map.of("stand", stand),
				Form.STANDING, null));
	}
}
