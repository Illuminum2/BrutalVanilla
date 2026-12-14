package brutalvanilla.lab;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * The review's files for an agent, in one folder ({@code lab-review/} under the game directory): the testers' answers,
 * notes and ships in {@code feedback.jsonl} (one JSON object per line, only ever appended), the review's state now in
 * {@code state.json} (replaced whole), and the agent's scenes in {@code scenes.json}, which replace the lab's own.
 */
final class ReviewFolder {
	static final String NAME = "lab-review";
	private static final Gson LINE = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();
	private static final Gson PRETTY = new GsonBuilder().serializeNulls().disableHtmlEscaping().setPrettyPrinting()
			.create();

	private final Path dir;

	ReviewFolder(Path dir) {
		this.dir = dir;
	}

	Path scenes() {
		return dir.resolve("scenes.json");
	}

	Path feedback() {
		return dir.resolve("feedback.jsonl");
	}

	Path state() {
		return dir.resolve("state.json");
	}

	/** Appends one record to the feedback file. */
	void append(Object entry) throws IOException {
		Files.createDirectories(dir);
		Files.writeString(feedback(), LINE.toJson(entry) + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
				StandardOpenOption.APPEND);
	}

	/** Replaces the state file in one move, so a reader never sees half of it. */
	void writeState(JsonElement state) throws IOException {
		Files.createDirectories(dir);
		Path next = dir.resolve("state.json.next");
		Files.writeString(next, PRETTY.toJson(state) + "\n", StandardCharsets.UTF_8);
		Files.move(next, state(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}

	static JsonElement tree(Object value) {
		return LINE.toJsonTree(value);
	}
}
