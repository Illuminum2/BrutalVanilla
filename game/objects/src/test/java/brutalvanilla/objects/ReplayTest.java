package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import brutalvanilla.objects.review.ReviewJson;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The Wave 1 replay cases (080) give exactly the committed objects, and every bundled definition gives the objects
 * whose digests are committed.
 */
class ReplayTest {
	private static final List<Long> SEEDS = List.of(482917362L, 9007199254740993L, -7L, 0L, 1L, 2L, 3L, 4L);

	@Test
	void replayCasesGiveTheCommittedObjects() {
		List<String> cases = Examples.lines("replay.jsonl");
		assertEquals(4, cases.size());
		for (String line : cases) {
			GenerationRequest request = ReviewJson.request(JsonParser.parseString(line));
			String name = request.definition().substring(request.definition().indexOf(':') + 1)
					+ (request.age() == null ? "" : "-" + request.age());
			Examples.check("replay/" + name + ".json", Examples.generate(line) + "\n");
		}
	}

	@Test
	void replayIsRepeatable() {
		for (String line : Examples.lines("replay.jsonl")) {
			assertEquals(Examples.generate(line), Examples.generate(line));
		}
	}

	@Test
	void everyDefinitionGivesTheCommittedDigests() {
		Definitions definitions = Definitions.bundled();
		StringBuilder digests = new StringBuilder();
		for (String id : definitions.ids().stream().sorted().toList()) {
			Definition definition = definitions.get(id);
			if (definition.family().equals("tree")) {
				for (Map<String, String> environment : Trees.STANDS) {
					String stand = environment.getOrDefault(TreeGenerator.STAND, "no stand");
					digests.append(digest(id + " standing, " + stand, Trees.standing(id, environment, SEEDS)));
				}
				if (definition.parameters() instanceof ConiferParameters conifer && conifer.krummholz() != null) {
					digests.append(digest(id + " standing, " + ConiferParameters.WIND_BEATEN, Trees.standing(id,
							Map.of(TreeGenerator.STAND, ConiferParameters.WIND_BEATEN), SEEDS)));
				}
				if (definition.hasTrunk()) {
					digests.append(digest(id + " stump", withoutAge(id, Form.STUMP)));
					digests.append(digest(id + " broken", withoutAge(id, Form.BROKEN)));
				}
				if (definition.fallen() != null) {
					digests.append(digest(id + " fallen", withoutAge(id, Form.FALLEN)));
				}
			} else {
				digests.append(digest(id, withoutAge(id, Form.STANDING)));
			}
		}
		Examples.check("digests.txt", digests.toString());
	}

	/** A line naming the requests and the digest of their whole objects, one after another. */
	private static String digest(String name, List<GenerationRequest> requests) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			for (GenerationRequest request : requests) {
				String object = Examples.GSON.toJson(ReviewJson.object(Examples.BUNDLED.generate(request)));
				digest.update(object.getBytes(StandardCharsets.UTF_8));
			}
			return name + ": " + HexFormat.of().formatHex(digest.digest()) + "\n";
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static List<GenerationRequest> withoutAge(String definition, Form form) {
		List<GenerationRequest> requests = new ArrayList<>();
		for (long seed : SEEDS) {
			requests.add(new GenerationRequest(definition, seed, null, Map.of(), form, null));
		}
		return requests;
	}
}
