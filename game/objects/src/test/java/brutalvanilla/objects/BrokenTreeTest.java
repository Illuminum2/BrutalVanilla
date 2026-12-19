package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/**
 * The stump and the broken trunk of every bundled tree: size, reach, one piece, a foot like the standing tree's, and
 * what each condition looks like.
 */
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
				GeneratedObject standing = standing(tree, seed);
				for (Form form : List.of(Form.STUMP, Form.BROKEN)) {
					GeneratedObject object = broken(tree, seed, form, null);
					String name = tree.id() + " " + form.id() + " " + seed;
					assertEquals(object, broken(tree, seed, form, null), name);
					assertTrue(reach(object) <= reach(standing), name + " reaches no further than the tree");
					int top = object.blocks().stream().mapToInt(Block::y).max().orElseThrow() + 1;
					if (form == Form.STUMP) {
						assertTrue(top >= 1 && top <= 7, name + " is " + top + " high");
					} else {
						assertTrue(top >= 3 && top <= Math.max(7, standing.measures().get("height") * 0.6),
								name + " is " + top + " high");
					}
					assertTrue(object.blocks().stream().anyMatch(block -> block.y() <= 0), name + " stands");
					int shoot = tree.parameters() instanceof ConiferParameters || form == Form.BROKEN ? 0 : 2;
					assertTrue(object.tree().foliage().size() <= shoot, name + " is bare but for a shoot");
					assertOnePiece(object, name);
				}
			}
		}
	}

	@Test
	void conditionsDifferInTheirWood() {
		for (Definition tree : TREES) {
			Set<String> bark = new HashSet<>(List.of(tree.role("trunk"), tree.role("root"), tree.role("branch"),
					tree.role("leaves")));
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
					if (form == Form.BROKEN) {
						assertTrue(weathered.contains(tree.role("exposed")));
						assertFalse(weathered.contains(tree.role("rotten")));
					} else {
						assertTrue(weathered.contains(tree.role("exposed")) || weathered.contains(tree.role("rotten")));
					}
				}
			}
		}
	}

	@Test
	void mostBrokenTrunksKeepStubsUntilTheyRot() {
		for (Definition tree : TREES) {
			int bare = 0, splintered = 0, seeds = 200;
			Set<Integer> counts = new HashSet<>();
			for (long seed = 0; seed < seeds; seed++) {
				GeneratedObject fresh = broken(tree, seed, Form.BROKEN, Condition.FRESH);
				List<String> ids = fresh.tree().branches().stream().map(Branch::id).toList();
				int stubs = (int) ids.stream().filter(id -> id.startsWith("stub") || id.equals("top")).count();
				counts.add(stubs);
				bare += stubs == 0 ? 1 : 0;
				splintered += ids.contains("splinter") ? 1 : 0;
				assertTrue(broken(tree, seed, Form.BROKEN, Condition.DECAYED).tree().branches().stream()
						.noneMatch(branch -> branch.id().startsWith("stub") || branch.id().equals("top")));
			}
			assertTrue(bare > 0.2 * seeds && bare < 0.5 * seeds, tree.id() + " bare: " + bare);
			assertTrue(counts.size() > 2, tree.id() + " stubs: " + counts);
			assertTrue(splintered < 0.4 * seeds, tree.id() + " splintered: " + splintered);
		}
	}

	/** A stump is as wide as the standing tree's foot, where that has roots, and mostly as its trunk elsewhere. */
	@Test
	void stumpsAreNoWiderThanTheirTree() {
		for (Definition tree : TREES) {
			int slim = 0, asWide = 0;
			for (long seed = 0; seed < SEEDS; seed++) {
				GeneratedObject stump = broken(tree, seed, Form.STUMP, null);
				Set<Long> foot = foot(stump);
				Set<Long> own = foot(standing(tree, seed));
				if (own.size() > 1) {
					assertTrue(own.containsAll(foot), tree.id() + " " + seed + " stands on its own foot");
				} else {
					slim++;
					asWide += foot.equals(own) ? 1 : 0;
					assertTrue(foot.size() <= 4, tree.id() + " " + seed + " is wider by " + (foot.size() - 1));
				}
			}
			assertTrue(asWide >= 0.5 * slim, tree.id() + ": " + asWide + " of " + slim + " are as wide as the trunk");
		}
	}

	@Test
	void remainsTakeTheAgeOfTheTreeOrDrawAnOldOne() {
		List<Double> ages = LongStream.range(0, 1000)
				.mapToObj(seed -> FormerTree.standing(request(TREES.getFirst(), seed, Form.STUMP, null)).age())
				.sorted().toList();
		assertTrue(ages.getFirst() >= 0.6 && ages.getLast() <= 1 && ages.get(500) > 0.8, "median " + ages.get(500));
		for (Definition tree : TREES) {
			for (Form form : tree.fallen() == null ? List.of(Form.STUMP, Form.BROKEN)
					: List.of(Form.STUMP, Form.BROKEN, Form.FALLEN)) {
				GenerationRequest drawn = request(tree, 5, form, null);
				GenerationRequest given = new GenerationRequest(tree.id(), 5,
						FormerTree.standing(drawn).age(), Map.of(), form, null);
				assertEquals(Examples.BUNDLED.generate(drawn).blocks(), Examples.BUNDLED.generate(given).blocks());
				for (double age : new double[] {0, 0.3, 1}) {
					GenerationRequest aged = new GenerationRequest(tree.id(), 5, age, Map.of(), form, null);
					assertFalse(Examples.BUNDLED.generate(aged).blocks().isEmpty(),
							tree.id() + " " + form.id() + " at " + age);
				}
				assertEquals("age", assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
						new GenerationRequest(tree.id(), 5, 1.5, Map.of(), form, null))).path());
			}
		}
	}

	@Test
	void onlyTreesBreak() {
		for (Form form : List.of(Form.STUMP, Form.BROKEN)) {
			assertEquals("form", assertThrows(ObjectException.class, () -> Examples.BUNDLED.generate(
					new GenerationRequest("aoa:mixed_boulder", 1, null, Map.of(), form, null))).path());
		}
	}

	/** The tree whose remains a request without an age gives. */
	private static GeneratedObject standing(Definition tree, long seed) {
		return Examples.BUNDLED.generate(FormerTree.standing(request(tree, seed, Form.STUMP, null)));
	}

	/** The columns that the object's wood stands on at the ground. */
	private static Set<Long> foot(GeneratedObject object) {
		Set<Integer> foliage = new HashSet<>(object.tree().foliage());
		Set<Long> cells = new HashSet<>();
		for (int i = 0; i < object.blocks().size(); i++) {
			Block block = object.blocks().get(i);
			if (block.y() <= 0 && !foliage.contains(i)) {
				cells.add(Geometry.key(block.x(), 0, block.z()));
			}
		}
		return cells;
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
