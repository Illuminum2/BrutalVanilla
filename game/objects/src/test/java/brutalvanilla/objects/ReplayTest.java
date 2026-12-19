package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import brutalvanilla.objects.review.ReviewJson;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The Wave 1 replay cases (080) give exactly the committed objects. */
class ReplayTest {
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
}
