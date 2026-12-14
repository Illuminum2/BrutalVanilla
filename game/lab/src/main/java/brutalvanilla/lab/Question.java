package brutalvanilla.lab;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * A review question for a tester in the game: what to look at ({@code text}), how to put the bison in the state it is
 * about ({@code setup}, lab steps) and the answers it takes besides {@value #SKIP} (yes and no unless it says).
 * The lab's questions are data, in {@code questions.json} next to this class.
 */
record Question(String id, String topic, String text, List<Step> setup, List<String> answers) {
	/** The answer every question takes: not answered. */
	static final String SKIP = "skip";
	private static final String FILE = "questions.json";
	private static final Set<String> FIELDS = Set.of("id", "topic", "text", "setup", "answers");
	private static final List<String> YES_NO = List.of("yes", "no");
	/** Ids, topics and answers are single command words. */
	private static final String WORD = "[a-z0-9_.-]+";

	/** The lab's questions; throws {@link IllegalArgumentException} for a broken file. */
	static List<Question> load() {
		try (InputStream in = Question.class.getResourceAsStream(FILE)) {
			if (in == null) {
				throw new IllegalArgumentException(FILE + " is missing");
			}
			return parse(new InputStreamReader(in, StandardCharsets.UTF_8), FILE);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Reads a question file, a list of questions; throws {@link IllegalArgumentException} naming what is wrong. */
	static List<Question> parse(Reader reader, String where) {
		JsonElement root;
		try {
			root = JsonParser.parseReader(reader);
		} catch (JsonParseException e) {
			throw new IllegalArgumentException(where + ": not JSON: " + e.getMessage(), e);
		}
		if (!root.isJsonArray()) {
			throw new IllegalArgumentException(where + ": must be a list of questions");
		}
		List<Question> questions = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		for (JsonElement element : root.getAsJsonArray()) {
			String at = where + " question " + (questions.size() + 1);
			Question question = question(element, at);
			if (!ids.add(question.id)) {
				throw new IllegalArgumentException(at + ": id " + question.id + " is used twice");
			}
			questions.add(question);
		}
		return List.copyOf(questions);
	}

	private static Question question(JsonElement element, String at) {
		if (!element.isJsonObject()) {
			throw new IllegalArgumentException(at + ": must be an object");
		}
		JsonObject object = element.getAsJsonObject();
		for (String field : object.keySet()) {
			if (!FIELDS.contains(field)) {
				throw new IllegalArgumentException(at + ": unknown field " + field + "; fields are " + FIELDS);
			}
		}
		String id = word(object, "id", at);
		at += " (" + id + ")";
		String topic = word(object, "topic", at);
		String text = string(object.get("text"), at + ": text");
		List<Step> setup = list(object, "setup", at, Step::parse);
		List<String> answers = object.has("answers") ? list(object, "answers", at, a -> word(a, "answers")) : YES_NO;
		if (answers.isEmpty() || answers.contains(SKIP) || Set.copyOf(answers).size() < answers.size()) {
			throw new IllegalArgumentException(at + ": answers must be distinct, at least one, and not " + SKIP);
		}
		return new Question(id, topic, text, setup, answers);
	}

	private static String word(JsonObject object, String field, String at) {
		return word(string(object.get(field), at + ": " + field), at);
	}

	private static String word(String text, String at) {
		if (!text.matches(WORD)) {
			throw new IllegalArgumentException(at + ": '" + text + "' must be one word of " + WORD);
		}
		return text;
	}

	private static String string(JsonElement element, String what) {
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()
				|| element.getAsString().isBlank()) {
			throw new IllegalArgumentException(what + " must be a text");
		}
		return element.getAsString();
	}

	private static <T> List<T> list(JsonObject object, String field, String at, Function<String, T> read) {
		JsonElement element = object.get(field);
		if (element == null) {
			return List.of();
		}
		if (!element.isJsonArray()) {
			throw new IllegalArgumentException(at + ": " + field + " must be a list");
		}
		JsonArray array = element.getAsJsonArray();
		List<T> items = new ArrayList<>();
		for (JsonElement item : array) {
			try {
				items.add(read.apply(string(item, field + " entry")));
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException(at + ": " + e.getMessage(), e);
			}
		}
		return List.copyOf(items);
	}
}
