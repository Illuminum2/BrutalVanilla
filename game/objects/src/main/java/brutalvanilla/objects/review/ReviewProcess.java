package brutalvanilla.objects.review;

import brutalvanilla.objects.Definition;
import brutalvanilla.objects.DefinitionReader;
import brutalvanilla.objects.Definitions;
import brutalvanilla.objects.Fields;
import brutalvanilla.objects.Generator;
import brutalvanilla.objects.ObjectException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The review bridge: a persistent process that reads one JSON request per stdin line and writes one JSON response
 * line per request to stdout, diagnostics to stderr only. A line it cannot use gets an error response and the process
 * keeps running; it ends at the end of stdin. The README describes the framing.
 *
 * <p>Usage: {@code java -jar objects-<version>-review.jar [--definitions <dir>]}; without a directory it serves the
 * definitions bundled with the library.
 */
public final class ReviewProcess {
	/** A bug in the library rather than in the request. */
	static final String INTERNAL_ERROR = "internal_error";

	private static final Fields FIELDS = new Fields(ObjectException.INVALID_REQUEST);
	private static final Set<String> KEYS = Set.of("id", "requests", "definitions");
	private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();

	private final Definitions definitions;
	private final PrintStream diagnostics;

	ReviewProcess(Definitions definitions, PrintStream diagnostics) {
		this.definitions = definitions;
		this.diagnostics = diagnostics;
	}

	public static void main(String[] args) throws IOException {
		Definitions definitions;
		try {
			definitions = definitions(args);
		} catch (IllegalArgumentException e) {
			System.err.println("objects: " + e.getMessage());
			System.err.println("usage: java -jar objects-review.jar [--definitions <dir>]");
			System.exit(2);
			return;
		} catch (ObjectException e) {
			System.err.println("objects: " + e.code() + " at " + e.path() + ": " + e.getMessage());
			System.exit(2);
			return;
		}
		System.err.println("objects: revision " + Generator.REVISION + ", definitions " + definitions.ids());
		BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
		PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8);
		new ReviewProcess(definitions, System.err).serve(in, out);
	}

	private static Definitions definitions(String[] args) throws IOException {
		if (args.length == 0) {
			return Definitions.bundled();
		}
		if (args.length == 2 && args[0].equals("--definitions")) {
			return Definitions.load(Path.of(args[1]));
		}
		throw new IllegalArgumentException("unknown arguments " + List.of(args));
	}

	/** Answers every non-blank line of {@code in} on {@code out} until the end of {@code in}. */
	void serve(BufferedReader in, PrintStream out) throws IOException {
		for (String line = in.readLine(); line != null; line = in.readLine()) {
			if (!line.isBlank()) {
				out.print(handle(line) + "\n");
				out.flush();
			}
		}
	}

	/**
	 * The response line to one request line: {@code {"id", "results"}}, or {@code {"id", "error"}} when the line as a
	 * whole cannot be used.
	 */
	String handle(String line) {
		JsonElement id = JsonNull.INSTANCE;
		try {
			JsonObject message = FIELDS.object(Fields.parse(new StringReader(line)), "");
			if (message.has("id")) {
				id = message.get("id");
				FIELDS.string(id, "id");
			}
			FIELDS.only(message, "", KEYS);
			FIELDS.string(FIELDS.required(message, "id", ""), "id");
			Generator generator = new Generator(definitions.with(inline(message)));
			JsonArray requests = FIELDS.array(FIELDS.required(message, "requests", ""), "requests");
			JsonArray results = new JsonArray();
			for (int i = 0; i < requests.size(); i++) {
				results.add(result(generator, requests.get(i), Fields.at("requests", i)));
			}
			JsonObject response = new JsonObject();
			response.add("id", id);
			response.add("results", results);
			return GSON.toJson(response);
		} catch (ObjectException e) {
			JsonObject response = new JsonObject();
			response.add("id", id.isJsonPrimitive() && id.getAsJsonPrimitive().isString() ? id : JsonNull.INSTANCE);
			response.add("error", ReviewJson.error(e));
			return GSON.toJson(response);
		}
	}

	private JsonObject result(Generator generator, JsonElement request, String path) {
		JsonObject result = new JsonObject();
		try {
			JsonObject object = ReviewJson.object(generator.generate(ReviewJson.request(request)));
			result.addProperty("ok", true);
			result.add("object", object);
		} catch (ObjectException e) {
			result.addProperty("ok", false);
			result.add("error", ReviewJson.error(e.within(path)));
		} catch (RuntimeException e) {
			e.printStackTrace(diagnostics);
			result.addProperty("ok", false);
			result.add("error", ReviewJson.error(INTERNAL_ERROR, e.toString(), path));
		}
		return result;
	}

	/** The line's {@code definitions}, keyed by their IDs, which serve this line only. */
	private static List<Definition> inline(JsonObject message) {
		List<Definition> definitions = new ArrayList<>();
		if (!message.has("definitions")) {
			return definitions;
		}
		JsonObject byId = new Fields(ObjectException.INVALID_DEFINITION).object(message.get("definitions"),
				"definitions");
		for (Map.Entry<String, JsonElement> entry : byId.entrySet()) {
			String path = Fields.at("definitions", entry.getKey());
			Definition definition = DefinitionReader.read(entry.getValue(), path);
			if (!definition.id().equals(entry.getKey())) {
				throw new ObjectException(ObjectException.INVALID_DEFINITION, "the definition's id " + definition.id()
						+ " differs from its key " + entry.getKey(), Fields.at(path, "id"));
			}
			definitions.add(definition);
		}
		return definitions;
	}
}
