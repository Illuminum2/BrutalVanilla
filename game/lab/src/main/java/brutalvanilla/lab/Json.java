package brutalvanilla.lab;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Strict reading of the lab's data files: every problem throws {@link IllegalArgumentException} with a message that
 * starts with where it is ({@code at}), so a tester or an agent can find it.
 */
final class Json {
	/** Ids are single words. */
	static final String WORD = "[a-z0-9_.-]+";
	private static final TypeAdapter<JsonElement> ELEMENT = new Gson().getAdapter(JsonElement.class);

	private Json() {
	}

	/** Reads strict JSON, a single value and nothing after it, as {@code tools/lab.py} does. */
	static JsonElement parse(Reader reader, String at) {
		try {
			JsonReader json = new JsonReader(reader);
			json.setStrictness(Strictness.STRICT);
			JsonElement element = ELEMENT.read(json);
			if (json.peek() != JsonToken.END_DOCUMENT) {
				throw new IllegalArgumentException(at + ": not JSON: more after the value");
			}
			return element;
		} catch (IOException | JsonParseException e) {
			throw new IllegalArgumentException(at + ": not JSON: " + e.getMessage(), e);
		}
	}

	/** The element as an object with no fields but {@code fields}. */
	static JsonObject object(JsonElement element, String at, Set<String> fields) {
		if (!element.isJsonObject()) {
			throw new IllegalArgumentException(at + ": must be an object");
		}
		JsonObject object = element.getAsJsonObject();
		for (String field : object.keySet()) {
			if (!fields.contains(field)) {
				throw new IllegalArgumentException(at + ": unknown field " + field + "; fields are " + fields);
			}
		}
		return object;
	}

	/** A required text field. */
	static String text(JsonObject object, String field, String at) {
		return text(object.get(field), at + ": " + field);
	}

	static String text(JsonElement element, String what) {
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()
				|| element.getAsString().isBlank()) {
			throw new IllegalArgumentException(what + " must be a text");
		}
		return element.getAsString();
	}

	/** A required text field that is one word of {@value #WORD}. */
	static String word(JsonObject object, String field, String at) {
		String text = text(object, field, at);
		if (!text.matches(WORD)) {
			throw new IllegalArgumentException(at + ": " + field + " '" + text + "' must be one word of " + WORD);
		}
		return text;
	}

	/** A number field, {@code fallback} without it. */
	static double number(JsonObject object, String field, String at, double fallback) {
		JsonElement element = object.get(field);
		if (element == null) {
			return fallback;
		}
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			throw new IllegalArgumentException(at + ": " + field + " must be a number");
		}
		return element.getAsDouble();
	}

	/** A list field, each entry read with its position; empty without the field unless {@code required}. */
	static <T> List<T> list(JsonObject object, String field, String at, boolean required,
			BiFunction<JsonElement, String, T> read) {
		JsonElement element = object.get(field);
		if (element == null && !required) {
			return List.of();
		}
		if (element == null || !element.isJsonArray() || element.getAsJsonArray().isEmpty() && required) {
			throw new IllegalArgumentException(at + ": " + field + " must be a list" + (required ? " of at least one"
					: ""));
		}
		List<T> items = new ArrayList<>();
		for (JsonElement item : element.getAsJsonArray()) {
			items.add(read.apply(item, at + ", " + field + " " + (items.size() + 1)));
		}
		return List.copyOf(items);
	}
}
