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

	/** The object of one generation input line, as compact JSON. */
	public static String generate(String requestLine) {
		return GSON.toJson(ReviewJson.object(BUNDLED.generate(ReviewJson.request(JsonParser.parseString(requestLine)))));
	}
}
