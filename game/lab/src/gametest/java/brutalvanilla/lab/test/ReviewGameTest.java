package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.Review;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

/**
 * The review on its own pad (the test structure {@code pad}, as large as a stage) and in its own folder under the
 * test run's game directory ({@code lab/build/run/gameTest/lab-review-test/<test>/}): scenes build their stage and set
 * up the bison, answers, notes and ships are appended with the bison's state, the state file follows, and a changed
 * scene file is picked up while a broken one is reported and ignored. The review is ticked by hand, so each test runs
 * in one tick.
 */
public final class ReviewGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** The pad's centre grass block, in the structure. */
	private static final BlockPos CENTRE = new BlockPos(12, 2, 12);
	/** Ticks the review needs to look at its scene file and write its state again. */
	private static final int CHECK_TICKS = 21;
	private static final String TWO_SCENES = """
			[
			  {"id": "pooled", "title": "Pooled", "what": "In a pool under a roof.",
			   "stage": [{"piece": "pool", "size": 3, "depth": 2}, {"piece": "roof", "height": 1.5}],
			   "setup": ["stand", "start sleep"], "questions": [{"id": "q", "text": "Fine?"}]},
			  {"id": "plain", "title": "Plain", "what": "On grass.", "questions": [{"id": "q", "text": "Fine?"}]}
			]
			""";

	/**
	 * The first scene builds its pool and roof and starts the bison's sleep; the next scene clears them and has one
	 * fresh bison, standing.
	 */
	@GameTest(structure = PAD)
	public void sceneBuildsItsStageAndSetupAndTheNextClearsThem(GameTestHelper helper) {
		Path folder = folder("stage");
		write(folder.resolve("scenes.json"), TWO_SCENES);
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		helper.assertBlockPresent(Blocks.WATER, CENTRE);
		helper.assertBlockPresent(Blocks.WATER, CENTRE.below());
		helper.assertBlockPresent(Blocks.GRASS_BLOCK, CENTRE.offset(2, 0, 0));
		helper.assertBlockProperty(CENTRE.above(2), SlabBlock.TYPE, SlabType.TOP);
		Clip action = only(helper).action();
		helper.assertTrue(action != null && action.name().equals("sleep"), "sleep not started");
		review.next();
		helper.assertValueEqual(review.view().scene().id(), "plain", "scene");
		helper.assertBlockPresent(Blocks.GRASS_BLOCK, CENTRE);
		helper.assertBlockPresent(Blocks.AIR, CENTRE.above(2));
		helper.assertTrue(only(helper).action() == null, "the bison of the scene before");
		review.close();
		helper.succeed();
	}

	/**
	 * An answer and a note are appended with the question's text and the bison's state, the answer moves on to the
	 * next question, and the state file says so.
	 */
	@GameTest(structure = PAD)
	public void answerAndNoteAreRecordedWithTheState(GameTestHelper helper) {
		Path folder = folder("answer");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		review.join(helper.makeMockServerPlayerInLevel());
		review.answer(true);
		review.note("The tail clips.");
		List<JsonObject> lines = feedback(folder);
		helper.assertValueEqual(lines.size(), 2, "feedback lines");
		JsonObject answer = lines.get(0);
		helper.assertValueEqual(answer.get("kind").getAsString(), "answer", "kind");
		helper.assertValueEqual(answer.get("scene").getAsString(), "standing", "scene");
		helper.assertValueEqual(answer.get("question").getAsString(), "box-side", "question");
		helper.assertTrue(answer.get("text").getAsString().startsWith("Seen from the side"), "question text");
		helper.assertValueEqual(answer.get("answer").getAsString(), "yes", "answer");
		helper.assertValueEqual(answer.getAsJsonObject("mob").get("gait").getAsString(), "stand", "gait");
		helper.assertTrue(answer.getAsJsonObject("mob").get("boxHeight").getAsDouble() > 1.0, "box height");
		JsonObject note = lines.get(1);
		helper.assertValueEqual(note.get("kind").getAsString(), "note", "kind");
		helper.assertValueEqual(note.get("question").getAsString(), "box-front", "noted question");
		helper.assertValueEqual(note.get("note").getAsString(), "The tail clips.", "note");
		helper.assertTrue(note.get("answer").isJsonNull(), "a note has no answer");
		tick(review);
		JsonObject state = json(folder.resolve("state.json"));
		helper.assertValueEqual(state.getAsJsonObject("scene").get("id").getAsString(), "standing", "state scene");
		helper.assertValueEqual(state.getAsJsonObject("question").get("number").getAsInt(), 2, "state question");
		helper.assertValueEqual(state.get("answered").getAsInt(), 1, "answered");
		helper.assertTrue(state.getAsJsonObject("tester").get("present").getAsBoolean(), "tester present");
		helper.assertValueEqual(state.getAsJsonObject("scenes").get("source").getAsString(), "default", "source");
		helper.assertTrue(state.has("updated") && state.has("open") && state.has("mob"), "state fields");
		review.close();
		helper.succeed();
	}

	/** A changed scene file starts a new round with its scenes; a broken one is reported and the scenes stay. */
	@GameTest(structure = PAD)
	public void changedSceneFileIsPickedUpAndBrokenOneKept(GameTestHelper helper) {
		Path folder = folder("reload");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		int defaults = review.view().scene().count();
		write(folder.resolve("scenes.json"), TWO_SCENES);
		tick(review);
		helper.assertValueEqual(review.view().scene().count(), 2, "scenes after the change");
		helper.assertTrue(review.view().scenes().source().endsWith("scenes.json"), "source");
		write(folder.resolve("scenes.json"), "[{\"id\": \"broken\"}]");
		tick(review);
		helper.assertValueEqual(review.view().scene().count(), 2, "scenes kept");
		helper.assertTrue(review.view().scenes().error() != null, "error not reported");
		helper.assertTrue(json(folder.resolve("state.json")).getAsJsonObject("scenes").get("error").getAsString()
				.contains("title"), "error not in the state file");
		delete(folder.resolve("scenes.json"));
		tick(review);
		helper.assertValueEqual(review.view().scene().count(), defaults, "the lab's own scenes again");
		review.close();
		helper.succeed();
	}

	/** Shipping is appended to the feedback and shown in the state. */
	@GameTest(structure = PAD)
	public void shipIsRecorded(GameTestHelper helper) {
		Path folder = folder("ship");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		review.ship();
		helper.assertValueEqual(feedback(folder).getLast().get("kind").getAsString(), "ship", "kind");
		tick(review);
		helper.assertTrue(json(folder.resolve("state.json")).get("shipped").getAsBoolean(), "not shipped in state");
		review.close();
		helper.succeed();
	}

	private static Bison only(GameTestHelper helper) {
		BlockPos from = helper.absolutePos(BlockPos.ZERO);
		BlockPos to = helper.absolutePos(new BlockPos(24, 12, 24));
		AABB pad = new AABB(from.getX(), from.getY(), from.getZ(), to.getX() + 1, to.getY() + 1, to.getZ() + 1);
		List<Bison> bison = helper.getLevel().getEntitiesOfClass(Bison.class, pad, b -> !b.isRemoved());
		helper.assertValueEqual(bison.size(), 1, "bison on the pad");
		return bison.getFirst();
	}

	private static void tick(Review review) {
		for (int i = 0; i < CHECK_TICKS; i++) {
			review.tick();
		}
	}

	/** An empty folder for one test. */
	private static Path folder(String test) {
		Path folder = FabricLoader.getInstance().getGameDir().resolve("lab-review-test").resolve(test);
		try {
			if (Files.exists(folder)) {
				try (Stream<Path> files = Files.walk(folder)) {
					for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
						Files.delete(file);
					}
				}
			}
			Files.createDirectories(folder);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return folder;
	}

	private static void write(Path file, String text) {
		try {
			Files.writeString(file, text, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void delete(Path file) {
		try {
			Files.delete(file);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<JsonObject> feedback(Path folder) {
		try {
			return Files.readAllLines(folder.resolve("feedback.jsonl"), StandardCharsets.UTF_8).stream()
					.map(line -> JsonParser.parseString(line).getAsJsonObject()).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static JsonObject json(Path file) {
		try {
			return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
