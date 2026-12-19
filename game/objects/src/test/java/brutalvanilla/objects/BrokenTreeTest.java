package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The stump and the broken trunk of every bundled tree: size, reach, one piece, and what each condition looks like. */
class BrokenTreeTest {
	private static final int SEEDS = 120;
	private static final List<Definition> TREES = Definitions.bundled().ids().stream().sorted()
			.map(Definitions.bundled()::get)
			.filter(definition -> definition.family().equals("tree")).toList();

	@Test
	void everyTreeBreaksWithinItsOwnReachInOnePiece() {
		assertTrue(TREES.size() >= 15);
		for (Definition tree : TREES) {
			for (long seed = 0; seed < SEEDS; seed++) {
				GeneratedObject standing = Examples.BUNDLED.generate(
						BrokenTreeGenerator.standing(request(tree, seed, Form.STUMP, null)));
				for (Form form : List.of(Form.STUMP, Form.BROKEN)) {
					GeneratedObject object = broken(tree, seed, form, null);
					String name = tree.id() + " " + form.id() + " " + seed;
					assertEquals(object, broken(tree, seed, form, null), name);
					assertTrue(reach(object) <= reach(standing), name + " reaches no further than the tree");
					int top = object.blocks().stream().mapToInt(Block::y).max().orElseThrow() + 1;
					if (form == Form.STUMP) {
						assertTrue(top >= 1 && top <= 7, name + " is " + top + " high");
					} else {
						assertTrue(top >= 3 && top <= Math.max(7, standing.measures().get("height") / 2),
								name + " is " + top + " high");
					}
					assertTrue(object.blocks().stream().anyMatch(block -> block.y() <= 0), name + " stands");
					assertTrue(object.tree().foliage().isEmpty(), name + " is bare");
					assertOnePiece(object, name);
				}
			}
		}
	}

	@Test
	void conditionsDifferInTheirWood() {
		for (Definition tree : TREES) {
			Set<String> bark = Set.of(tree.role("trunk"), tree.role("root"));
			for (Form form : List.of(Form.STUMP, Form.BROKEN)) {
				for (long seed = 0; seed < 30; seed++) {
					GeneratedObject fresh = broken(tree, seed, form, Condition.FRESH);
					Set<String> roles = roles(fresh);
					assertTrue(roles.remove(tree.role("exposed")), "the break shows bare wood");
					assertTrue(bark.containsAll(roles), roles.toString());
					GeneratedObject decayed = broken(tree, seed, form, Condition.DECAYED);
					assertEquals(Set.of(tree.role("rotten")), roles(decayed));
					assertEquals(Condition.DECAYED, decayed.condition());
					Set<String> weathered = roles(broken(tree, seed, form, Condition.WEATHERED));
					assertTrue(weathered.contains(tree.role("exposed")) && !weathered.contains(tree.role("rotten")));
				}
			}
		}
	}

	@Test
	void brokenTrunksKeepStubsUntilTheyRot() {
		for (Definition tree : TREES) {
			int stubs = 0;
			for (long seed = 0; seed < 30; seed++) {
				GeneratedObject fresh = broken(tree, seed, Form.BROKEN, Condition.FRESH);
				stubs += fresh.tree().branches().size() > 1 ? 1 : 0;
				assertEquals(1, broken(tree, seed, Form.BROKEN, Condition.DECAYED).tree().branches().size());
			}
			assertTrue(stubs >= 25, tree.id() + " keeps stubs unless its root foot reaches the break: " + stubs);
		}
	}

	@Test
	void onlyTreesBreakAndTheyTakeNoAge() {
		for (Form form : List.of(Form.STUMP, Form.BROKEN)) {
			assertEquals("form", assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
					new GenerationRequest("aoa:mixed_boulder", 1, null, Map.of(), form, null))).path());
			assertEquals("age", assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
					new GenerationRequest("aoa:fir", 1, 0.5, Map.of(), form, null))).path());
		}
	}

	private static GenerationRequest request(Definition tree, long seed, Form form, Condition condition) {
		return new GenerationRequest(tree.id(), seed, null, Map.of(), form, condition);
	}

	private static GeneratedObject broken(Definition tree, long seed, Form form, Condition condition) {
		return Examples.BUNDLED.generate(request(tree, seed, form, condition));
	}

	private static Set<String> roles(GeneratedObject object) {
		return object.blocks().stream().map(Block::role).collect(Collectors.toSet());
	}

	private static int reach(GeneratedObject object) {
		return object.blocks().stream().mapToInt(block -> Math.max(Math.abs(block.x()), Math.abs(block.z()))).max()
				.orElseThrow();
	}

	private static void assertOnePiece(GeneratedObject object, String name) {
		Set<Long> left = new HashSet<>();
		object.blocks().forEach(block -> left.add(Geometry.key(block.x(), block.y(), block.z())));
		assertEquals(object.blocks().size(), left.size(), name);
		Block first = object.blocks().getFirst();
		ArrayDeque<int[]> open = new ArrayDeque<>(List.of(new int[] {first.x(), first.y(), first.z()}));
		left.remove(Geometry.key(first.x(), first.y(), first.z()));
		while (!open.isEmpty()) {
			int[] at = open.poll();
			for (Face face : Face.values()) {
				int[] next = {at[0] + face.dx, at[1] + face.dy, at[2] + face.dz};
				if (left.remove(Geometry.key(next[0], next[1], next[2]))) {
					open.add(next);
				}
			}
		}
		assertTrue(left.isEmpty(), name + " is in one piece");
	}
}
