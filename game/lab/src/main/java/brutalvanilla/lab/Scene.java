package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.phys.Vec3;

/**
 * A scene of a review: the animal in one situation on its stage, and the yes / no questions a tester answers about it.
 * {@code what} tells the tester what they are looking at; {@code setup} (lab steps) puts the animal in the situation;
 * {@code camera} is where the tester is placed, seen from the animal. The lab's scenes are data: its own in
 * {@code scenes.json} next to this class, or an agent's file that replaces them.
 *
 * @param id        one word, unique in the file
 * @param title     a few words, shown at the top of the panel
 * @param what      what to look at, shown under the title
 * @param stage     the pieces on the flat grass, none for just grass
 * @param setup     the steps that put the animal in the situation, in order
 * @param questions at least one; answered in order
 * @param camera    where the tester starts watching from
 * @param mob       the id of the lab's mob it shows, the animal without one
 */
record Scene(String id, String title, String what, List<Stage.Piece> stage, List<Step> setup,
		List<Scene.Question> questions, Camera camera, String mob) {
	private static final String FILE = "scenes.json";
	private static final Set<String> FIELDS = Set.of("id", "title", "what", "stage", "setup", "questions", "camera", "mob");
	private static final Set<String> QUESTION_FIELDS = Set.of("id", "text");

	/** A yes / no question about a scene, its id unique in the scene. */
	record Question(String id, String text) {
	}

	/** Where the tester stands, from the animal (which faces +x): beside it, ahead of it, behind it, or above. */
	enum Camera {
		SIDE(0, 0, -8), FRONT(8, 0, 0), BACK(-8, 0, 0), ABOVE(-6, 5, -6);

		final Vec3 offset;

		Camera(double x, double y, double z) {
			offset = new Vec3(x, y, z);
		}
	}

	/** The lab's own scenes. */
	static List<Scene> defaults() {
		try (InputStream in = Scene.class.getResourceAsStream(FILE)) {
			if (in == null) {
				throw new IllegalStateException(FILE + " is missing");
			}
			return parse(new InputStreamReader(in, StandardCharsets.UTF_8), FILE);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Reads a scene file, a list of scenes; throws {@link IllegalArgumentException} naming what is wrong and where. */
	static List<Scene> parse(Reader reader, String where) {
		JsonElement root = Json.parse(reader, where);
		if (!root.isJsonArray() || root.getAsJsonArray().isEmpty()) {
			throw new IllegalArgumentException(where + ": must be a list of at least one scene");
		}
		List<Scene> scenes = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		for (JsonElement element : root.getAsJsonArray()) {
			Scene scene = scene(element, where + ", scene " + (scenes.size() + 1));
			if (!ids.add(scene.id)) {
				throw new IllegalArgumentException(where + ", scene " + (scenes.size() + 1) + ": id " + scene.id
						+ " is used twice");
			}
			scenes.add(scene);
		}
		return List.copyOf(scenes);
	}

	private static Scene scene(JsonElement element, String at) {
		JsonObject object = Json.object(element, at, FIELDS);
		String id = Json.word(object, "id", at);
		at += " (" + id + ")";
		String title = Json.text(object, "title", at);
		String what = Json.text(object, "what", at);
		List<Stage.Piece> stage = Json.list(object, "stage", at, false, Stage::piece);
		String mob = object.has("mob") ? Json.word(object, "mob", at) : LabMobs.DEFAULT;
		AnimRig rig;
		try {
			rig = LabMobs.rig(mob);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException(at + ": " + e.getMessage(), e);
		}
		List<Step> setup = Json.list(object, "setup", at, false, (item, where) -> {
			try {
				return Step.parse(Json.text(item, where), rig);
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException(where + ": " + e.getMessage(), e);
			}
		});
		List<Question> questions = Json.list(object, "questions", at, true, Scene::question);
		Set<String> questionIds = new HashSet<>();
		for (Question question : questions) {
			if (!questionIds.add(question.id)) {
				throw new IllegalArgumentException(at + ": question id " + question.id + " is used twice");
			}
		}
		return new Scene(id, title, what, stage, setup, questions, camera(object, at), mob);
	}

	private static Question question(JsonElement element, String at) {
		JsonObject object = Json.object(element, at, QUESTION_FIELDS);
		return new Question(Json.word(object, "id", at), Json.text(object, "text", at));
	}

	private static Camera camera(JsonObject object, String at) {
		if (!object.has("camera")) {
			return Camera.SIDE;
		}
		String name = Json.text(object, "camera", at);
		List<String> names = Arrays.stream(Camera.values()).map(c -> c.name().toLowerCase(Locale.ROOT)).toList();
		if (!names.contains(name)) {
			throw new IllegalArgumentException(at + ": camera must be one of " + names + ", was " + name);
		}
		return Camera.valueOf(name.toUpperCase(Locale.ROOT));
	}
}
