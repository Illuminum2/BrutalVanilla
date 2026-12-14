package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.lab.gen.BisonPlay;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * The testers' answers, kept for an agent to read: one JSON object per line in {@code lab-feedback/<mob>.jsonl} under
 * the game directory, only ever appended. Each holds the question as asked, the answer and note, who answered when,
 * and the mob's state at that moment.
 */
final class Feedback {
	/** The answer of a record that adds a note to the question answered before it. */
	static final String NOTE = "note";
	private static final String FOLDER = "lab-feedback";
	private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();
	private static final double BOX_PRECISION = 1000.0;

	private Feedback() {
	}

	/** The bison's feedback file. */
	static Path file() {
		return FabricLoader.getInstance().getGameDir().resolve(FOLDER).resolve(BisonPlay.ID + ".jsonl");
	}

	/** Server: appends one answer to a question, with the bison's state now; returns the file. */
	static Path append(Bison bison, Question question, String answer, @Nullable String note, String player)
			throws IOException {
		JsonObject record = new JsonObject();
		record.addProperty("question", question.id());
		record.addProperty("topic", question.topic());
		record.addProperty("text", question.text());
		record.addProperty("answer", answer);
		record.addProperty("note", note);
		record.addProperty("time", Instant.now().toString());
		record.addProperty("player", player);
		record.add("state", state(bison));
		Path file = file();
		Files.createDirectories(file.getParent());
		Files.writeString(file, GSON.toJson(record) + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
				StandardOpenOption.APPEND);
		return file;
	}

	private static JsonObject state(Bison bison) {
		Clip action = bison.action();
		JsonObject state = new JsonObject();
		state.addProperty("action", action == null ? null : action.name());
		state.addProperty("phase", bison.phase().name().toLowerCase(Locale.ROOT));
		state.addProperty("gait", bison.gait());
		state.addProperty("boxHeight", Math.round(bison.getBbHeight() * BOX_PRECISION) / BOX_PRECISION);
		state.addProperty("hitParts", !bison.hitParts().isEmpty());
		state.addProperty("playFormat", BisonPlay.FORMAT);
		state.addProperty("labVersion", FabricLoader.getInstance().getModContainer(LabMod.MOD_ID).orElseThrow()
				.getMetadata().getVersion().getFriendlyString());
		return state;
	}

	/** The records of the bison's file, oldest first; none without a file. */
	static List<JsonObject> read() throws IOException {
		Path file = file();
		if (!Files.exists(file)) {
			return List.of();
		}
		return Files.readAllLines(file, StandardCharsets.UTF_8).stream().filter(line -> !line.isBlank())
				.map(line -> JsonParser.parseString(line).getAsJsonObject()).toList();
	}
}
