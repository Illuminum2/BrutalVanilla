package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Fallen trees (084): length, condition weights, what each condition looks like, and how they fit their species. */
class FallenTreeTest {
	private static final int SEEDS = 4000;
	private static final List<Definition> FALLING = Definitions.bundled().ids().stream().sorted()
			.map(Definitions.bundled()::get).filter(definition -> definition.fallen() != null).toList();

	@Test
	void lengthsAndConditionsFollowTheSpecies() {
		Map<Condition, Integer> counts = new EnumMap<>(Condition.class);
		int shortest = Integer.MAX_VALUE, longest = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject log = fallen("aoa:fir", seed, null);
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
		int bare = 0, stubbed = 0, plates = 0, leafy = 0, offset = 0;
		for (Definition tree : FALLING) {
			Set<String> fresh = new HashSet<>(List.of(tree.role("trunk"), tree.role("branch"), tree.role("root"),
					tree.role("exposed"), tree.role("needles"), tree.role("leaves")));
			Set<String> weathered = Set.of(tree.role("trunk"), tree.role("root"), tree.role("exposed"));
			for (long seed = 0; seed < 50; seed++) {
				for (Condition condition : Condition.values()) {
					GeneratedObject log = fallen(tree.id(), seed, condition);
					String name = tree.id() + " " + seed + " " + condition.id();
					List<Branch> branches = log.tree().branches();
					Set<String> roles = log.blocks().stream().map(Block::role).collect(Collectors.toSet());
					long stubs = branches.stream().filter(branch -> branch.id().startsWith("stub")).count();
					assertTrue(stubs <= log.measures().get("length") / 2 + 1, name + " has " + stubs + " stubs");
					switch (condition) {
						case FRESH -> {
							assertTrue(fresh.containsAll(roles), name + roles);
							leafy += log.tree().foliage().isEmpty() ? 0 : 1;
							bare += stubs == 0 ? 1 : 0;
							stubbed += stubs > 0 ? 1 : 0;
							plates += branches.stream().anyMatch(branch -> branch.id().equals("roots")) ? 1 : 0;
						}
						case WEATHERED -> {
							assertTrue(weathered.containsAll(roles), name + roles);
							assertTrue(log.tree().foliage().isEmpty(), name + " has no leaves");
						}
						case DECAYED -> {
							assertEquals(Set.of(tree.role("rotten")), roles, name);
							assertEquals(0, stubs, name);
							Set<Integer> along = new HashSet<>(), across = new HashSet<>();
							for (int index : branches.getFirst().blocks()) {
								along.add(log.blocks().get(index).x());
								across.add(log.blocks().get(index).z());
							}
							assertTrue(Math.max(along.size(), across.size()) < log.measures().get("length"),
									name + " is fragmented");
							offset += along.size() == 2 || across.size() == 2 ? 1 : 0;
						}
					}
					assertLies(tree, log, name);
				}
			}
		}
		int logs = 50 * FALLING.size();
		assertTrue(bare > logs / 20 && Stream.of(stubbed, plates, leafy, offset).allMatch(count -> count > logs / 8),
				"logs vary: " + List.of(logs, bare, stubbed, plates, leafy, offset));
	}

	/** On the ground, within the reach of the species' longest log, and every limb and root hangs on the trunk. */
	private static void assertLies(Definition tree, GeneratedObject log, String name) {
		int reach = tree.fallen().length().max() / 2 + 1;
		// The thickest trunk is a bottle tree's, with the roots around its end.
		int top = tree.parameters() instanceof BottleParameters ? 7 : 5;
		assertTrue(log.blocks().stream().allMatch(b -> b.y() >= 0 && b.y() <= top
				&& Math.abs(b.x()) <= reach && Math.abs(b.z()) <= reach), name + " stays in its place");
		List<Branch> branches = log.tree().branches();
		Set<Long> trunk = TreeGrowthTest.cells(log, branches.getFirst().blocks());
		assertTrue(log.condition() == Condition.DECAYED || trunk.contains(Geometry.key(0, 0, 0)),
				name + " lies on its origin");
		for (Branch branch : branches.subList(1, branches.size())) {
			Set<Long> hung = new HashSet<>(trunk);
			for (int index : branch.blocks()) {
				Block block = log.blocks().get(index);
				boolean touches = false;
				for (Face face : Face.values()) {
					touches |= hung.contains(Geometry.key(block.x() + face.dx, block.y() + face.dy,
							block.z() + face.dz));
				}
				assertTrue(touches, name + ": " + branch.id() + " hangs on the trunk");
				hung.add(FormerTree.key(block));
			}
		}
	}

	@Test
	void onlyASpeciesWithAFallenFormFalls() {
		ObjectException error = assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
				new GenerationRequest("aoa:mixed_boulder", 1, null, Map.of(), Form.FALLEN, null)));
		assertEquals(ObjectException.INVALID_REQUEST, error.code());
		assertEquals("form", error.path());
	}

	private static GeneratedObject fallen(String definition, long seed, Condition condition) {
		return Examples.BUNDLED.generate(new GenerationRequest(definition, seed, null, Map.of(), Form.FALLEN,
				condition));
	}
}
