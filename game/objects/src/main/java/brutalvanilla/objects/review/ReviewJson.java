package brutalvanilla.objects.review;

import brutalvanilla.objects.Attachment;
import brutalvanilla.objects.Block;
import brutalvanilla.objects.Branch;
import brutalvanilla.objects.Condition;
import brutalvanilla.objects.Fields;
import brutalvanilla.objects.Form;
import brutalvanilla.objects.GeneratedObject;
import brutalvanilla.objects.GenerationRequest;
import brutalvanilla.objects.Generator;
import brutalvanilla.objects.ObjectException;
import brutalvanilla.objects.TreeStructure;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** The review boundary's JSON: generation inputs in, generated objects and errors out. Seeds are decimal strings. */
public final class ReviewJson {
	private static final Fields FIELDS = new Fields(ObjectException.INVALID_REQUEST);
	private static final Set<String> KEYS = Set.of("definition", "seed", "age", "environment", "form", "condition");
	private static final Pattern DECIMAL = Pattern.compile("-?[0-9]+");

	private ReviewJson() {
	}

	/** A generation input, as one line of {@code requests.jsonl}. */
	public static GenerationRequest request(JsonElement json) {
		JsonObject object = FIELDS.object(json, "");
		FIELDS.only(object, "", KEYS);
		String definition = FIELDS.string(FIELDS.required(object, "definition", ""), "definition");
		long seed = seed(FIELDS.required(object, "seed", ""));
		Double age = null;
		if (present(object, "age")) {
			age = new Fields(ObjectException.INVALID_AGE).number(object.get("age"), "age");
		}
		Map<String, String> environment = new TreeMap<>();
		if (present(object, "environment")) {
			JsonObject values = FIELDS.object(object.get("environment"), "environment");
			for (String key : values.keySet()) {
				environment.put(key, new Fields(ObjectException.INVALID_ENVIRONMENT).string(values.get(key),
						Fields.at("environment", key)));
			}
		}
		Form form = Form.STANDING;
		if (present(object, "form")) {
			String name = FIELDS.string(object.get("form"), "form");
			form = Form.byId(name);
			if (form == null) {
				throw FIELDS.error("form", "form is standing, fallen, stump or broken, got " + name);
			}
		}
		Condition condition = null;
		if (present(object, "condition")) {
			String name = FIELDS.string(object.get("condition"), "condition");
			condition = Condition.byId(name);
			if (condition == null) {
				throw FIELDS.error("condition", "condition is fresh, weathered or decayed, got " + name);
			}
		}
		return new GenerationRequest(definition, seed, age, environment, form, condition);
	}

	/** A signed 64-bit seed: a decimal string, or a whole JSON number (which JavaScript may already have rounded). */
	static long seed(JsonElement json) {
		String text = json.isJsonPrimitive() ? json.getAsString() : "";
		boolean number = json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber();
		boolean string = json.isJsonPrimitive() && json.getAsJsonPrimitive().isString();
		try {
			if (string && DECIMAL.matcher(text).matches()) {
				return Long.parseLong(text);
			}
			if (number) {
				return new BigDecimal(text).longValueExact();
			}
		} catch (NumberFormatException | ArithmeticException e) {
			throw new ObjectException(ObjectException.INVALID_SEED, "the seed must fit a signed 64-bit integer, got "
					+ text, "seed");
		}
		throw new ObjectException(ObjectException.INVALID_SEED, "the seed is a decimal string such as \"482917362\"",
				"seed");
	}

	/** {@code {"blocks", "branches", "foliage", "attachments", "meta"}}; the README describes each field. */
	public static JsonObject object(GeneratedObject object) {
		JsonArray blocks = new JsonArray();
		for (Block block : object.blocks()) {
			JsonArray entry = new JsonArray();
			entry.add(block.x());
			entry.add(block.y());
			entry.add(block.z());
			entry.add(block.role());
			entry.add(block.orientation().id());
			blocks.add(entry);
		}
		JsonArray branches = new JsonArray();
		JsonArray foliage = new JsonArray();
		TreeStructure tree = object.tree();
		if (tree != null) {
			for (Branch branch : tree.branches()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("id", branch.id());
				entry.add("parent", branch.parent() == null ? JsonNull.INSTANCE : new JsonPrimitive(branch.parent()));
				entry.add("blocks", integers(branch.blocks()));
				branches.add(entry);
			}
			foliage = integers(tree.foliage());
		}
		JsonArray attachments = new JsonArray();
		for (Attachment attachment : object.attachments()) {
			JsonObject entry = new JsonObject();
			JsonArray pos = new JsonArray();
			pos.add(attachment.x());
			pos.add(attachment.y());
			pos.add(attachment.z());
			entry.add("pos", pos);
			entry.addProperty("face", attachment.face().id());
			entry.addProperty("role", attachment.role());
			entry.add("branch", attachment.branch() == null ? JsonNull.INSTANCE
					: new JsonPrimitive(attachment.branch()));
			attachments.add(entry);
		}
		JsonObject json = new JsonObject();
		json.add("blocks", blocks);
		json.add("branches", branches);
		json.add("foliage", foliage);
		json.add("attachments", attachments);
		json.add("meta", meta(object));
		return json;
	}

	/** {@code {"code", "message", "path"}}. */
	public static JsonObject error(ObjectException error) {
		return error(error.code(), error.getMessage(), error.path());
	}

	static JsonObject error(String code, String message, String path) {
		JsonObject json = new JsonObject();
		json.addProperty("code", code);
		json.addProperty("message", message);
		json.addProperty("path", path);
		return json;
	}

	private static JsonObject meta(GeneratedObject object) {
		GenerationRequest request = object.request();
		JsonObject meta = new JsonObject();
		meta.addProperty("definition", request.definition());
		meta.addProperty("seed", Long.toString(request.seed()));
		meta.add("age", request.age() == null ? JsonNull.INSTANCE : new JsonPrimitive(request.age()));
		meta.addProperty("revision", Generator.REVISION);
		meta.addProperty("form", request.form().id());
		JsonObject environment = new JsonObject();
		new TreeMap<>(request.environment()).forEach(environment::addProperty);
		meta.add("environment", environment);
		meta.add("condition", object.condition() == null ? JsonNull.INSTANCE
				: new JsonPrimitive(object.condition().id()));
		JsonObject measures = new JsonObject();
		object.measures().forEach(measures::addProperty);
		meta.add("measures", measures);
		return meta;
	}

	private static JsonArray integers(Iterable<Integer> values) {
		JsonArray array = new JsonArray();
		values.forEach(array::add);
		return array;
	}

	private static boolean present(JsonObject object, String key) {
		return object.has(key) && !object.get(key).isJsonNull();
	}
}
