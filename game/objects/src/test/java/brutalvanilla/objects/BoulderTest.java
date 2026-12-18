package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.objects.review.ReviewJson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The mixed boulder (080): one rounded, fractured piece of bed stone with a vein, and exact large seeds. */
class BoulderTest {
	@Test
	void aBoulderIsOneRoundedPieceOfBedWithAVein() {
		Set<String> rolesSeen = new HashSet<>();
		for (long seed = 1; seed <= 20; seed++) {
			GeneratedObject boulder = Examples.BUNDLED.generate(GenerationRequest.of("aoa:mixed_boulder", seed, null));
			assertNull(boulder.tree());
			Set<String> roles = new HashSet<>();
			boulder.blocks().forEach(block -> roles.add(block.role()));
			assertTrue(roles.contains("bed") && roles.contains("vein"), "bed and vein, seed " + seed);
			rolesSeen.addAll(roles);
			assertTrue(boulder.blocks().stream().allMatch(block -> block.y() >= 0 && block.orientation()
					== Orientation.NONE));
			assertTrue(boulder.blocks().size() >= 20, "a boulder, not a stone: seed " + seed);
			assertTrue(boulder.blocks().stream().anyMatch(block -> block.y() == 0), "rests on the ground");
			assertEquals(boulder.blocks().size(), piece(boulder.blocks()), "one piece, seed " + seed);
			assertTrue(boulder.attachments().stream().allMatch(a -> a.branch() == null && roles.contains(a.role())));
		}
		assertEquals(Set.of("bed", "vein", "inclusion"), rolesSeen);
	}

	@Test
	void seedsAboveTheJavaScriptSafeRangeSurviveExactly() {
		JsonObject line = JsonParser.parseString(Examples.lines("replay.jsonl").get(3)).getAsJsonObject();
		GenerationRequest request = ReviewJson.request(line);
		assertEquals(9007199254740993L, request.seed());
		JsonObject object = ReviewJson.object(Examples.BUNDLED.generate(request));
		assertEquals("9007199254740993", object.getAsJsonObject("meta").get("seed").getAsString());
		List<Block> below = Examples.BUNDLED.generate(GenerationRequest.of("aoa:mixed_boulder", 9007199254740992L,
				null)).blocks();
		assertNotEquals(below, Examples.BUNDLED.generate(request).blocks(), "2^53 and 2^53 + 1 are different seeds");
		assertEquals(Long.MIN_VALUE, ReviewJson.request(JsonParser.parseString(
				"{\"definition\":\"aoa:mixed_boulder\",\"seed\":\"-9223372036854775808\"}")).seed());
	}

	private static int piece(List<Block> blocks) {
		Set<Block> reached = new HashSet<>();
		List<Block> open = new java.util.ArrayList<>(List.of(blocks.getFirst()));
		reached.add(blocks.getFirst());
		while (!open.isEmpty()) {
			Block block = open.removeLast();
			for (Block next : blocks) {
				int distance = Math.abs(next.x() - block.x()) + Math.abs(next.y() - block.y())
						+ Math.abs(next.z() - block.z());
				if (distance == 1 && reached.add(next)) {
					open.add(next);
				}
			}
		}
		return reached.size();
	}
}
