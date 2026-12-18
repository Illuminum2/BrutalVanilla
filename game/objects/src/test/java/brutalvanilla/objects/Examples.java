package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import brutalvanilla.objects.review.ReviewJson;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The committed examples in {@code examples/}: inputs and their expected outputs. With {@code -PupdateExamples} the
 * tests write the outputs instead of comparing them.
 */
public final class Examples {
	public static final Gson GSON = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();
	public static final Generator BUNDLED = new Generator(Definitions.bundled());

	private Examples() {
	}

	public static Path dir() {
		return Path.of(System.getProperty("objects.examples", "examples"));
	}

	public static List<String> lines(String file) {
		try {
			return Files.readAllLines(dir().resolve(file), StandardCharsets.UTF_8).stream()
					.filter(line -> !line.isBlank()).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Compares {@code actual} with the expected output {@code file}, or writes it when updating. */
	public static void check(String file, String actual) {
		Path path = dir().resolve(file);
		try {
			if (Boolean.getBoolean("objects.updateExamples")) {
				Files.createDirectories(path.getParent());
				Files.writeString(path, actual, StandardCharsets.UTF_8);
			} else {
				assertEquals(Files.readString(path, StandardCharsets.UTF_8), actual, file);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The ages every standing tree is replayed at: young, mature and old. */
	public static final List<Double> REPLAY_AGES = List.of(0.25, 0.65, 1.0);

	/**
	 * Checks {@code definition} at {@code seed} (open stand) against {@code replay/<name>-<age>.json} at each replay
	 * age, where the name is the ID's path; a shape's own test calls it for its species.
	 */
	public static void checkReplayAges(String definition, long seed) {
		String name = definition.substring(definition.indexOf(':') + 1);
		for (double age : REPLAY_AGES) {
			String line = "{\"definition\":\"" + definition + "\",\"seed\":\"" + seed + "\",\"age\":" + age
					+ ",\"environment\":{}}";
			check("replay/" + name + "-" + age + ".json", generate(line) + "\n");
		}
	}

	/** The object of one generation input line, as compact JSON. */
	public static String generate(String requestLine) {
		return GSON.toJson(ReviewJson.object(BUNDLED.generate(ReviewJson.request(JsonParser.parseString(requestLine)))));
	}
}
