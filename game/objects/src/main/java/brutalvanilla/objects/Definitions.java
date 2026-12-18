package brutalvanilla.objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** The definitions requests can name, by ID. */
public final class Definitions {
	private static final String BUNDLED = "definitions/";

	private final Map<String, Definition> byId;

	private Definitions(Map<String, Definition> byId) {
		this.byId = byId;
	}

	/** These definitions; two with one ID are an error. */
	public static Definitions of(Collection<Definition> definitions) {
		Map<String, Definition> byId = new LinkedHashMap<>();
		for (Definition definition : definitions) {
			if (byId.putIfAbsent(definition.id(), definition) != null) {
				throw new ObjectException(ObjectException.INVALID_DEFINITION, "two definitions have the ID "
						+ definition.id(), "id");
			}
		}
		return new Definitions(byId);
	}

	/** The definitions in the library's resources, listed in {@code definitions/index.json}. */
	public static Definitions bundled() {
		Fields fields = new Fields(ObjectException.INVALID_DEFINITION);
		JsonArray index = fields.array(resource("index.json"), "index.json");
		List<Definition> definitions = new ArrayList<>();
		for (int i = 0; i < index.size(); i++) {
			String file = fields.string(index.get(i), Fields.at("index.json", i));
			definitions.add(DefinitionReader.read(resource(file), file));
		}
		return of(definitions);
	}

	/** Every {@code *.json} file in {@code directory}, one definition each; error paths start with the file name. */
	public static Definitions load(Path directory) throws IOException {
		List<Path> files;
		try (Stream<Path> listing = Files.list(directory)) {
			files = listing.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().toList();
		}
		List<Definition> definitions = new ArrayList<>();
		for (Path file : files) {
			String name = file.getFileName().toString();
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				definitions.add(DefinitionReader.read(Fields.parse(reader), name));
			} catch (ObjectException e) {
				throw e.within(name);
			}
		}
		return of(definitions);
	}

	/** These definitions with {@code overrides} in place of any with the same ID. */
	public Definitions with(Collection<Definition> overrides) {
		Map<String, Definition> merged = new LinkedHashMap<>(byId);
		overrides.forEach(definition -> merged.put(definition.id(), definition));
		return new Definitions(merged);
	}

	/** The definition {@code id}; an unknown ID is an error at the request's {@code definition} field. */
	public Definition get(String id) {
		Definition definition = byId.get(id);
		if (definition == null) {
			throw new ObjectException(ObjectException.UNKNOWN_DEFINITION, "no definition " + id + "; loaded: "
					+ byId.keySet(), "definition");
		}
		return definition;
	}

	public Set<String> ids() {
		return byId.keySet();
	}

	private static JsonElement resource(String file) {
		try (InputStream in = Definitions.class.getResourceAsStream(BUNDLED + file)) {
			if (in == null) {
				throw new IllegalStateException("the library has no resource " + BUNDLED + file);
			}
			try {
				return Fields.parse(new InputStreamReader(in, StandardCharsets.UTF_8));
			} catch (ObjectException e) {
				throw e.within(file);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
