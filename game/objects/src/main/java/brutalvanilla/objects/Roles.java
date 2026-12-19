package brutalvanilla.objects;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Material slots and their default roles per family, from {@code roles.json}. Geometry assigns a slot's role;
 * consumers resolve roles to blocks through species, geology and palettes. A definition may map a slot to any role,
 * which extends the vocabulary.
 */
final class Roles {
	private static final Pattern ROLE = Pattern.compile("[a-z][a-z0-9_]*");
	private static final Map<String, Map<String, String>> SLOTS = load();

	private Roles() {
	}

	/** The family's slots with the definition's {@code materials} over the defaults. */
	static Map<String, String> resolve(Fields fields, String family, @Nullable JsonObject materials, String path) {
		Map<String, String> defaults = SLOTS.get(family);
		Map<String, String> roles = new LinkedHashMap<>(defaults);
		if (materials == null) {
			return roles;
		}
		for (Map.Entry<String, JsonElement> entry : materials.entrySet()) {
			String slotPath = Fields.at(path, entry.getKey());
			if (!defaults.containsKey(entry.getKey())) {
				throw fields.error(slotPath, "unknown material slot " + entry.getKey() + " for family " + family
						+ "; slots: " + defaults.keySet());
			}
			String role = fields.string(entry.getValue(), slotPath);
			if (!ROLE.matcher(role).matches()) {
				throw fields.error(slotPath, "a role is lower case letters, digits and _, got " + role);
			}
			roles.put(entry.getKey(), role);
		}
		return roles;
	}

	private static Map<String, Map<String, String>> load() {
		try (InputStream in = Roles.class.getResourceAsStream("roles.json")) {
			if (in == null) {
				throw new IllegalStateException("roles.json is missing from the library");
			}
			JsonObject families = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
					.getAsJsonObject().getAsJsonObject("slots");
			Map<String, Map<String, String>> slots = new LinkedHashMap<>();
			for (Map.Entry<String, JsonElement> family : families.entrySet()) {
				Map<String, String> roles = new LinkedHashMap<>();
				family.getValue().getAsJsonObject().entrySet()
						.forEach(slot -> roles.put(slot.getKey(), slot.getValue().getAsString()));
				slots.put(family.getKey(), Map.copyOf(roles));
			}
			return Map.copyOf(slots);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
