package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The umbrella shape: registered, not built yet. */
class UmbrellaTest {
	@Test
	void theShapeIsRegisteredButNotBuilt() {
		String json = "{\"version\": 1, \"id\": \"test:umbrella\", \"family\": \"tree\", "
				+ "\"shape\": \"umbrella\", \"parameters\": {}}";
		Definition definition = DefinitionReader.read(JsonParser.parseString(json), "");
		Generator generator = new Generator(Definitions.of(List.of(definition)));
		ObjectException e = assertThrows(ObjectException.class,
				() -> generator.generate(GenerationRequest.of("test:umbrella", 1, 0.65)));
		assertEquals(ObjectException.UNSUPPORTED_SHAPE, e.code());
	}
}
