package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The fir's fallen tree (084): length, condition weights and what each condition looks like. */
class FallenTreeTest {
	private static final int SEEDS = 4000;

	@Test
	void lengthsAndConditionsFollowTheSpecies() {
		Map<Condition, Integer> counts = new EnumMap<>(Condition.class);
		int shortest = Integer.MAX_VALUE, longest = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject log = fallen(seed, null);
			int length = log.measures().get("length");
			shortest = Math.min(shortest, length);
			longest = Math.max(longest, length);
			counts.merge(log.condition(), 1, Integer::sum);
		}
		assertEquals(4, shortest);
		assertEquals(10, longest);
		Map<Condition, Double> weights = Map.of(Condition.FRESH, 0.25, Condition.WEATHERED, 0.5, Condition.DECAYED,
				0.25);
		for (Condition condition : Condition.values()) {
			double share = counts.getOrDefault(condition, 0) / (double) SEEDS;
			assertEquals(weights.get(condition), share, 0.03, condition.id());
		}
	}

	@Test
	void conditionsDifferInBarkStubsAndFragments() {
		for (long seed = 0; seed < 50; seed++) {
			GeneratedObject fresh = fallen(seed, Condition.FRESH);
			assertTrue(fresh.blocks().stream().allMatch(b -> Set.of("wood", "foliage").contains(b.role())));
			assertTrue(fresh.attachments().stream().allMatch(a -> a.role().equals("bark")));

			GeneratedObject weathered = fallen(seed, Condition.WEATHERED);
			assertTrue(weathered.blocks().stream().allMatch(b -> Set.of("wood", "exposed_wood").contains(b.role())));

			GeneratedObject decayed = fallen(seed, Condition.DECAYED);
			assertTrue(decayed.blocks().stream().allMatch(b -> b.role().equals("rotten_wood")));
			assertEquals(1, decayed.tree().branches().size(), "no branches left on a decayed log");
			assertTrue(decayed.blocks().size() < decayed.measures().get("length"), "a decayed log is fragmented");
			assertEquals(Condition.DECAYED, decayed.condition());

			for (GeneratedObject log : List.of(fresh, weathered, decayed)) {
				assertTrue(log.blocks().stream().allMatch(b -> b.y() >= 0 && b.y() <= 3), "lies on the ground; an upward stub and its needles reach y 3");
				Set<Long> trunk = TreeGrowthTest.cells(log, log.tree().branches().getFirst().blocks());
				for (Branch stub : log.tree().branches().subList(1, log.tree().branches().size())) {
					Block first = log.blocks().get(stub.blocks().getFirst());
					boolean touches = false;
					for (Face face : Face.values()) {
						touches |= trunk.contains(Geometry.key(first.x() + face.dx, first.y() + face.dy,
								first.z() + face.dz));
					}
					assertTrue(touches, stub.id() + " grows from the trunk");
				}
			}
		}
		long stubs = java.util.stream.LongStream.range(0, 50)
				.map(seed -> fallen(seed, Condition.FRESH).tree().branches().size() - 1).sum();
		assertTrue(stubs > 0, "fresh logs keep some broken branches");
	}

	@Test
	void onlyASpeciesWithAFallenFormFalls() {
		ObjectException error = assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
				new GenerationRequest("aoa:mixed_boulder", 1, null, Map.of(), Form.FALLEN, null)));
		assertEquals(ObjectException.INVALID_REQUEST, error.code());
		assertEquals("form", error.path());
	}

	private static GeneratedObject fallen(long seed, Condition condition) {
		return Examples.BUNDLED.generate(new GenerationRequest("aoa:fir", seed, null, Map.of(), Form.FALLEN,
				condition));
	}
}
