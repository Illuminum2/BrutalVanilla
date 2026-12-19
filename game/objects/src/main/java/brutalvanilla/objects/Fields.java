package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Reads typed JSON fields; every failure is an {@link ObjectException} with one error code and the field's path. */
public final class Fields {
	private final String code;

	public Fields(String code) {
		this.code = code;
	}

	/** Parses one JSON value strictly: no comments, no unquoted names, nothing after the value. */
	public static JsonElement parse(Reader reader) {
		JsonReader json = new JsonReader(reader);
		json.setStrictness(Strictness.STRICT);
		try {
			JsonElement value = JsonParser.parseReader(json);
			if (json.peek() != JsonToken.END_DOCUMENT) {
				throw new ObjectException(ObjectException.MALFORMED_JSON, "unexpected data after the JSON value", "");
			}
			return value;
		} catch (JsonParseException | IOException e) {
			String message = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
			throw new ObjectException(ObjectException.MALFORMED_JSON, message, "");
		}
	}

	/** The path of {@code key} inside {@code path}. */
	public static String at(String path, String key) {
		if (key.isEmpty()) {
			return path;
		}
		return path.isEmpty() ? key : path + "." + key;
	}

	/** The path of element {@code index} of the array at {@code path}. */
	public static String at(String path, int index) {
		return path + "[" + index + "]";
	}

	public ObjectException error(String path, String message) {
		return new ObjectException(code, message, path);
	}

	/** The field {@code key} of {@code object}, which must be present. */
	public JsonElement required(JsonObject object, String key, String path) {
		JsonElement value = object.get(key);
		if (value == null || value.isJsonNull()) {
			throw error(at(path, key), "missing field " + key);
		}
		return value;
	}

	/** Rejects every field of {@code object} that is not one of {@code keys}. */
	public void only(JsonObject object, String path, Set<String> keys) {
		for (String key : object.keySet()) {
			if (!keys.contains(key)) {
				throw error(at(path, key), "unknown field " + key);
			}
		}
	}

	public JsonObject object(@Nullable JsonElement value, String path) {
		if (value == null || !value.isJsonObject()) {
			throw error(path, "expected an object");
		}
		return value.getAsJsonObject();
	}

	public JsonArray array(@Nullable JsonElement value, String path) {
		if (value == null || !value.isJsonArray()) {
			throw error(path, "expected an array");
		}
		return value.getAsJsonArray();
	}

	public String string(@Nullable JsonElement value, String path) {
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
			throw error(path, "expected a string");
		}
		return value.getAsString();
	}

	public boolean bool(@Nullable JsonElement value, String path) {
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
			throw error(path, "expected true or false");
		}
		return value.getAsBoolean();
	}

	/** A finite number. */
	public double number(@Nullable JsonElement value, String path) {
		if (!isNumber(value)) {
			throw error(path, "expected a number");
		}
		double number = value.getAsDouble();
		if (!Double.isFinite(number)) {
			throw error(path, "expected a finite number");
		}
		return number;
	}

	/** A number in [{@code min}, {@code max}]. */
	public double number(@Nullable JsonElement value, String path, double min, double max) {
		double number = number(value, path);
		if (number < min || number > max) {
			throw error(path, "expected a number in [" + min + ", " + max + "], got " + number);
		}
		return number;
	}

	/** A whole number in [{@code min}, {@code max}]. */
	public int integer(@Nullable JsonElement value, String path, int min, int max) {
		if (!isNumber(value)) {
			throw error(path, "expected a whole number");
		}
		BigDecimal number = value.getAsBigDecimal();
		if (number.stripTrailingZeros().scale() > 0) {
			throw error(path, "expected a whole number, got " + number);
		}
		if (number.compareTo(BigDecimal.valueOf(min)) < 0 || number.compareTo(BigDecimal.valueOf(max)) > 0) {
			throw error(path, "expected a whole number in [" + min + ", " + max + "], got " + number);
		}
		return number.intValueExact();
	}

	/** A pair {@code [min, max]} of numbers in [{@code low}, {@code high}] with min &lt;= max. */
	public Range range(@Nullable JsonElement value, String path, double low, double high) {
		JsonArray pair = pair(value, path);
		double min = number(pair.get(0), at(path, 0), low, high);
		double max = number(pair.get(1), at(path, 1), low, high);
		if (min > max) {
			throw error(path, "min " + min + " is greater than max " + max);
		}
		return new Range(min, max);
	}

	/** A pair {@code [min, max]} of whole numbers in [{@code low}, {@code high}] with min &lt;= max. */
	public IntRange intRange(@Nullable JsonElement value, String path, int low, int high) {
		JsonArray pair = pair(value, path);
		int min = integer(pair.get(0), at(path, 0), low, high);
		int max = integer(pair.get(1), at(path, 1), low, high);
		if (min > max) {
			throw error(path, "min " + min + " is greater than max " + max);
		}
		return new IntRange(min, max);
	}

	private JsonArray pair(@Nullable JsonElement value, String path) {
		JsonArray pair = array(value, path);
		if (pair.size() != 2) {
			throw error(path, "expected [min, max]");
		}
		return pair;
	}

	private static boolean isNumber(@Nullable JsonElement value) {
		return value != null && value.isJsonPrimitive() && ((JsonPrimitive) value).isNumber();
	}
}
