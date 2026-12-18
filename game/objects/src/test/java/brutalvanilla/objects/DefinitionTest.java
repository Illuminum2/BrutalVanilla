package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Definitions: role resolution and structured errors for invalid parameters. */
class DefinitionTest {
	@Test
	void materialsResolveSlotsToRoles() {
		Definition fir = Definitions.bundled().get("aoa:fir");
		assertEquals("wood", fir.role("trunk"));
		assertEquals("foliage", fir.role("needles"));

		Definition renamed = read(fir(), json -> json.getAsJsonObject("materials").addProperty("needles", "fir_needles"));
		GeneratedObject tree = new Generator(Definitions.of(List.of(renamed)))
				.generate(GenerationRequest.of("aoa:fir", 1, 1.0));
		Set<String> roles = tree.blocks().stream().map(Block::role).collect(Collectors.toSet());
		assertEquals(Set.of("wood", "fir_needles"), roles, "a definition may name a new role");

		Definition defaults = read(fir(), json -> json.remove("materials"));
		assertEquals("bark", defaults.role("surface"), "missing slots take the family's default role");
		assertEquals("rotten_wood", defaults.role("rotten"));
	}

	@Test
	void unknownSlotsAndBadRolesAreRejected() {
		expect(fir(), json -> json.getAsJsonObject("materials").addProperty("bark_colour", "wood"),
				ObjectException.INVALID_DEFINITION, "materials.bark_colour");
		expect(fir(), json -> json.getAsJsonObject("materials").addProperty("trunk", "Oak Log"),
				ObjectException.INVALID_DEFINITION, "materials.trunk");
	}

	@Test
	void invalidParametersGiveTheirPath() {
		expect(fir(), json -> json.addProperty("version", 2), ObjectException.INVALID_DEFINITION, "version");
		expect(fir(), json -> json.addProperty("shape", "palm"), ObjectException.UNSUPPORTED_SHAPE, "shape");
		expect(fir(), json -> boughs(json).add("reach", JsonParser.parseString("[1, 0.5]")),
				ObjectException.INVALID_DEFINITION, "parameters.boughs.reach");
		expect(fir(), json -> boughs(json).add("per_tier", JsonParser.parseString("[0, 3]")),
				ObjectException.INVALID_DEFINITION, "parameters.boughs.per_tier[0]");
		expect(fir(), json -> boughs(json).addProperty("spread", 2), ObjectException.INVALID_DEFINITION,
				"parameters.boughs.spread");
		expect(fir(), json -> json.getAsJsonObject("parameters").getAsJsonObject("needles").addProperty("max_width", 4),
				ObjectException.INVALID_DEFINITION, "parameters.needles.max_width");
		expect(fir(), json -> json.getAsJsonObject("parameters").getAsJsonArray("growth").get(2).getAsJsonObject()
				.addProperty("height", 3), ObjectException.INVALID_DEFINITION, "parameters.growth[2].height");
		expect(fir(), json -> json.getAsJsonObject("fallen").getAsJsonObject("variants").addProperty("rotten", 1),
				ObjectException.INVALID_DEFINITION, "fallen.variants.rotten");
		expect(fir(), json -> json.getAsJsonObject("fallen").add("length", JsonParser.parseString("[0, 10]")),
				ObjectException.INVALID_DEFINITION, "fallen.length[0]");
		expect(boulder(), json -> json.getAsJsonObject("parameters").addProperty("inclusions", 1.5),
				ObjectException.INVALID_DEFINITION, "parameters.inclusions");
		expect(boulder(), json -> json.add("fallen", fir().get("fallen")), ObjectException.INVALID_DEFINITION,
				"fallen");
	}

	private static JsonObject boughs(JsonObject json) {
		return json.getAsJsonObject("parameters").getAsJsonObject("boughs");
	}

	private static void expect(JsonObject json, Consumer<JsonObject> change, String code, String path) {
		ObjectException error = assertThrows(ObjectException.class, () -> read(json, change), path);
		assertEquals(code, error.code(), error.getMessage());
		assertEquals(path, error.path(), error.getMessage());
	}

	private static Definition read(JsonObject json, Consumer<JsonObject> change) {
		change.accept(json);
		return DefinitionReader.read(json, "");
	}

	static JsonObject fir() {
		return bundled("fir.json");
	}

	static JsonObject boulder() {
		return bundled("mixed_boulder.json");
	}

	private static JsonObject bundled(String file) {
		try (InputStream in = Definitions.class.getResourceAsStream("definitions/" + file)) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
