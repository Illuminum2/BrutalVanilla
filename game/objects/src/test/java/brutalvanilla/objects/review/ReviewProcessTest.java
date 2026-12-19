package brutalvanilla.objects.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.objects.Definitions;
import brutalvanilla.objects.Examples;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** The review process: the committed batch and error examples, batches, and a real process round trip. */
class ReviewProcessTest {
	private final ReviewProcess process = new ReviewProcess(Definitions.bundled(),
			new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));

	@Test
	void examplesGiveTheCommittedResponses() {
		for (String name : List.of("batch", "errors")) {
			StringBuilder responses = new StringBuilder();
			for (String line : Examples.lines(name + ".jsonl")) {
				responses.append(process.handle(line)).append('\n');
			}
			Examples.check(name + ".responses.jsonl", responses.toString());
		}
	}

	@Test
	void aBatchGivesWhatEachRequestGivesAlone() {
		JsonArray requests = new JsonArray();
		Examples.lines("replay.jsonl").forEach(line -> requests.add(JsonParser.parseString(line)));
		requests.add(JsonParser.parseString("{\"definition\":\"aoa:fir\",\"seed\":\"5\",\"age\":2}"));
		JsonArray batch = results(process.handle(message("batch", requests)));
		assertEquals(requests.size(), batch.size());
		for (int i = 0; i < requests.size(); i++) {
			JsonArray single = new JsonArray();
			single.add(requests.get(i));
			JsonObject alone = results(process.handle(message("single", single))).get(0).getAsJsonObject();
			JsonObject inBatch = batch.get(i).getAsJsonObject();
			if (!alone.get("ok").getAsBoolean()) {
				String path = alone.getAsJsonObject("error").get("path").getAsString();
				assertEquals("requests[0].age", path);
				alone.getAsJsonObject("error").addProperty("path", "requests[" + i + "].age");
			}
			assertEquals(alone, inBatch, "request " + i);
		}
	}

	@Test
	void theProcessAnswersEveryLineAndSurvivesMalformedOnes() throws IOException, InterruptedException {
		String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
		Process child = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
				ReviewProcess.class.getName()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
		List<String> responses = new ArrayList<>();
		try (Writer in = new OutputStreamWriter(child.getOutputStream(), StandardCharsets.UTF_8);
				BufferedReader out = new BufferedReader(new InputStreamReader(child.getInputStream(),
						StandardCharsets.UTF_8))) {
			for (String line : List.of("{\"id\":\"a\",\"requests\":[" + Examples.lines("replay.jsonl").get(0) + "]}",
					"{\"id\":\"b\",\"requests\":[", "not json", "",
					"{\"id\":\"c\",\"requests\":[" + Examples.lines("replay.jsonl").get(3) + "]}")) {
				in.write(line + "\n");
				in.flush();
				if (!line.isEmpty()) {
					responses.add(out.readLine());
				}
			}
			in.close();
			assertEquals(null, out.readLine(), "nothing after the last answer");
		}
		assertTrue(child.waitFor(10, TimeUnit.SECONDS));
		assertEquals(0, child.exitValue());

		assertEquals(4, responses.size());
		JsonObject first = JsonParser.parseString(responses.get(0)).getAsJsonObject();
		assertEquals("a", first.get("id").getAsString());
		assertEquals(Examples.generate(Examples.lines("replay.jsonl").get(0)),
				first.getAsJsonArray("results").get(0).getAsJsonObject().get("object").toString());
		for (String malformed : responses.subList(1, 3)) {
			JsonObject response = JsonParser.parseString(malformed).getAsJsonObject();
			assertTrue(response.get("id").isJsonNull());
			assertEquals("malformed_json", response.getAsJsonObject("error").get("code").getAsString());
		}
		JsonObject last = JsonParser.parseString(responses.get(3)).getAsJsonObject();
		assertEquals("c", last.get("id").getAsString());
		assertEquals("9007199254740993", last.getAsJsonArray("results").get(0).getAsJsonObject()
				.getAsJsonObject("object").getAsJsonObject("meta").get("seed").getAsString());
	}

	private static String message(String id, JsonArray requests) {
		JsonObject message = new JsonObject();
		message.addProperty("id", id);
		message.add("requests", requests);
		return message.toString();
	}

	private static JsonArray results(String response) {
		return JsonParser.parseString(response).getAsJsonObject().getAsJsonArray("results");
	}
}
