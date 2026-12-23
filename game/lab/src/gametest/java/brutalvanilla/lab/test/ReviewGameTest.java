package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Review;
import brutalvanilla.lab.Species;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The review on its own pad (the test structure {@code pad}, as large as a stage) and in its own folder under the
 * test run's game directory ({@code lab/build/run/gameTest/lab-review-test/<test>/}): scenes build their stage and set
 * up the bison, answers, notes and ships are appended with the bison's state, the state file follows, and a changed
 * scene file is picked up while a broken one is reported and ignored. The review is ticked by hand, so each test runs
 * in one tick except for the routine, which needs the entity's own ticks.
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

	/** Runs the very same scene as the panel twice, with a fresh animal on replay. */
	@GameTest(structure = PAD, maxTicks = 3800)
	public void autonomousRoutine(GameTestHelper helper) {
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder("routine"));
		for (int left = review.view().scene().count(); left > 0 && !review.view().scene().id().equals("routine"); left--) {
			review.previous();
		}
		helper.assertValueEqual(review.view().scene().id(), "routine", "scene");
		Bison first = only(helper);
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> {
					review.replay();
					helper.assertTrue(first.isRemoved() && !review.view().setUp(), "replay kept the old scene");
				})
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(review::close)
				.thenSucceed();
	}

	// --- Threats: the lab's own scenes, spaced so no stand-in strays into another test's pad ----------------------

	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void neighbourIsNoThreat(GameTestHelper helper) {
		runScene(helper, "neighbour", bison -> {});
	}

	/** Alert, then a warning, then a charge whose strike lands. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = THREAT_PADDING)
	public void threatApproachingWhileGrazingIsWarnedThenCharged(GameTestHelper helper) {
		runScene(helper, "threat-approaches", bison -> {
			Wolf wolf = wolf(helper, bison);
			helper.assertTrue(wolf.getHealth() < wolf.getMaxHealth(), "the strike has not landed");
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void hitIsAnsweredAtOnce(GameTestHelper helper) {
		runScene(helper, "threat-hits", bison -> {});
	}

	/** The warning ends when the wolf leaves, is never started again, and grazing comes back. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = THREAT_PADDING)
	public void retreatEndsTheWarningAndGrazingResumes(GameTestHelper helper) {
		int[] warnings = {0};
		boolean[] warning = {false};
		runScene(helper, "threat-retreats", bison -> {}, bison -> {
			boolean now = bison.action() != null && bison.action().name().equals("warn");
			if (now && !warning[0]) {
				warnings[0]++;
			}
			warning[0] = now;
			helper.assertTrue(warnings[0] <= 1, "the warning started again");
		});
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = THREAT_PADDING)
	public void vanishedThreatLeavesNothingStuck(GameTestHelper helper) {
		boolean[] said = {false};
		runScene(helper, "threat-vanishes", bison -> helper.assertTrue(said[0], "never said it sees no threat"),
				bison -> said[0] |= bison.reason().equals("watching, no threat in sight"));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = THREAT_PADDING)
	public void nearThreatWakesTheSleeper(GameTestHelper helper) {
		runScene(helper, "threat-wakes", bison -> {});
	}

	/** A wolf to its side: the body turns to it before the warning starts. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void turnsToFaceTheThreatBeforeWarning(GameTestHelper helper) {
		Path folder = folder("facing");
		write(folder.resolve("scenes.json"), """
				[{"id":"side", "title":"Side", "what":"A wolf", "setup":["auto day", "expect graze", "threat 12"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		Bison bison = only(helper);
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> {
					Wolf wolf = wolf(helper, bison);
					Vec3 side = bison.position().add(bison.heading().yRot((float) Math.PI / 2).scale(7));
					wolf.setPos(side.x, wolf.getY(), side.z);
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() != null
						&& bison.action().name().equals("warn"), "no warning: " + bison.reason()))
				.thenExecute(() -> {
					Wolf wolf = wolf(helper, bison);
					double bearing = Math.toDegrees(Math.atan2(wolf.getZ() - bison.getZ(), wolf.getX() - bison.getX()))
							- 90;
					double off = Math.abs(Mth.wrapDegrees(bearing - bison.getYRot()));
					helper.assertTrue(off <= 25, "warns " + off + " degrees off the wolf");
					review.close();
				})
				.thenSucceed();
	}

	/** A sleeper sleeps through its own alarm and gets up to a neighbour's (fear 0.75 above wake_above 0.6). */
	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void neighboursAlarmWakesTheSleeper(GameTestHelper helper) {
		Path folder = folder("alarm-wakes");
		write(folder.resolve("scenes.json"), """
				[{"id":"asleep", "title":"Asleep", "what":"Sleeping", "setup":["auto night", "expect sleep"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		Bison bison = only(helper);
		Sheep neighbour = helper.spawn(EntityTypes.SHEEP, CENTRE.above().north(4));
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> bison.hear("alarm", bison))
				.thenIdle(40)
				.thenExecute(() -> {
					helper.assertValueEqual(bison.behaviour(), "sleep", "after its own alarm");
					bison.hear("alarm", neighbour);
				})
				.thenWaitUntil(() -> helper.assertValueEqual(bison.behaviour(), "alert", "after a neighbour's alarm"))
				.thenExecute(review::close)
				.thenSucceed();
	}

	/** #251: a mob does not answer its own alarm, but a neighbour's alerts it until the threat is long gone. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void ownAlarmIsIgnoredANeighboursIsHeard(GameTestHelper helper) {
		Path folder = folder("alarm");
		write(folder.resolve("scenes.json"), """
				[{"id":"calm", "title":"Calm", "what":"Grazing", "setup":["auto day", "expect graze"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		Bison bison = only(helper);
		Sheep neighbour = helper.spawn(EntityTypes.SHEEP, CENTRE.above().north(4));
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> bison.hear("alarm", bison))
				.thenIdle(40)
				.thenExecute(() -> {
					helper.assertValueEqual(bison.behaviour(), "graze", "after its own alarm");
					bison.hear("alarm", neighbour);
				})
				.thenWaitUntil(() -> helper.assertValueEqual(bison.behaviour(), "alert", "after a neighbour's alarm"))
				.thenWaitUntil(() -> helper.assertValueEqual(bison.behaviour(), "graze", "after the alarm faded"))
				.thenExecute(review::close)
				.thenSucceed();
	}

	/**
	 * Runs the scene file named by {@value #SCENES_ENV}, every scene to the end of its setup, and writes the outcomes
	 * next to the decision log for {@code tools/lab.py run}. Without a file there is nothing to check.
	 * A failed setup fails the test after recording all outcomes.
	 */
	@GameTest(structure = PAD, maxTicks = 100_000, padding = THREAT_PADDING)
	public void givenScenes(GameTestHelper helper) {
		String file = System.getenv(SCENES_ENV);
		if (file == null || file.isEmpty()) {
			helper.succeed();
			return;
		}
		openWalls(helper);
		Path folder = folder("given");
		write(folder.resolve("scenes.json"), read(Path.of(file)));
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		helper.assertTrue(review.view().scenes().error() == null, "scene file: " + review.view().scenes().error());
		StringBuilder outcomes = new StringBuilder();
		StringBuilder failures = new StringBuilder();
		helper.onEachTick(() -> {
			review.tick();
			Review.View view = review.view();
			if (!view.setUp() && review.failure() == null) {
				return;
			}
			JsonObject outcome = new JsonObject();
			outcome.addProperty("scene", view.scene().id());
			outcome.addProperty("mob", view.mob().mob());
			outcome.addProperty("failure", review.failure());
			if (review.failure() != null) {
				failures.append(review.failure()).append('\n');
			}
			outcomes.append(outcome).append('\n');
			if (view.scene().number() < view.scene().count()) {
				review.next();
				return;
			}
			write(folder.resolve("outcomes.jsonl"), outcomes.toString());
			review.close();
			helper.assertTrue(failures.isEmpty(), failures.toString());
			helper.succeed();
		});
	}

	/** A step the setup gives up on is a failure to whoever runs the scenes, and a summoned animal stays. */
	@GameTest(structure = PAD, maxTicks = 800)
	public void reportsStepsGivenUpAndLeavesSummonedAnimals(GameTestHelper helper) {
		Path folder = folder("given-up");
		write(folder.resolve("scenes.json"), """
				[{"id":"stuck", "title":"Stuck", "what":"Nothing starts", "setup":["stand", "wait hold"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		LabAnimal summoned = helper.spawn(Species.CATTLE, CENTRE.above().east(3));
		helper.onEachTick(review::tick);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(review.failure() != null, "no failure yet"))
				.thenExecute(() -> {
					helper.assertTrue(review.failure().contains("wait hold"), review.failure());
					helper.assertFalse(summoned.isRemoved(), "the summoned animal was removed");
					review.close();
				})
				.thenSucceed();
	}

	/** Another mob than the bison goes through a scene: the musk ox, which has no clip for being alert. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = THREAT_PADDING)
	public void muskOxAnswersTheWolfInAScene(GameTestHelper helper) {
		openWalls(helper);
		Path folder = folder("musk-ox");
		write(folder.resolve("scenes.json"), """
				[{"id":"wolf", "title":"Wolf", "what":"A wolf comes", "mob":"musk_ox",
				  "setup":["auto day", "expect graze", "threat 20", "approach 7", "expect warn", "expect attack"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> {
					helper.assertValueEqual(review.view().mob().mob(), "musk_ox", "mob");
					List<String> chosen = read(folder.resolve("decisions.jsonl")).lines()
							.map(line -> JsonParser.parseString(line).getAsJsonObject().get("behaviour").getAsString())
							.toList();
					helper.assertTrue(chosen.indexOf("graze") >= 0 && chosen.indexOf("graze") < chosen.indexOf("warn")
							&& chosen.indexOf("warn") < chosen.indexOf("defend"), "decision log: " + chosen);
					review.close();
				})
				.thenSucceed();
	}

	/** Cattle's flight from a wolf this near is their {@code panic}: a scene waits for its end as for a {@code flee}'s. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = THREAT_PADDING)
	public void aSceneTakesAFlightOfAnyNameForNoCalm(GameTestHelper helper) {
		openWalls(helper);
		Path folder = folder("panic");
		write(folder.resolve("scenes.json"), """
				[{"id":"panic", "title":"Panic", "what":"A wolf appears", "mob":"cattle",
				  "setup":["auto day", "expect graze", "threat 2", "behaves panic", "remove", "expect calm"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(() -> {
					List<String> chosen = read(folder.resolve("decisions.jsonl")).lines()
							.map(line -> JsonParser.parseString(line).getAsJsonObject().get("behaviour").getAsString())
							.toList();
					helper.assertFalse(List.of("panic", "alert").contains(chosen.getLast()), "not calm yet: " + chosen);
					review.close();
				})
				.thenSucceed();
	}

	/**
	 * The zebra and the horse (rest at any hour) and the red deer (by day) have their own scenes: {@code routine} rests
	 * at night.
	 */
	@GameTest(structure = PAD, maxTicks = 9600, padding = THREAT_PADDING)
	public void zebraHorseAndDeerRestAtTheirOwnHours(GameTestHelper helper) {
		Path folder = folder("rest-hours");
		try (InputStream scenes = ReviewGameTest.class.getResourceAsStream("rest-hours-scenes.json")) {
			Files.copy(scenes, folder.resolve("scenes.json"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		helper.assertTrue(review.view().scenes().error() == null, "scene file: " + review.view().scenes().error());
		helper.onEachTick(() -> {
			review.tick();
			Review.View view = review.view();
			helper.assertTrue(review.failure() == null, "given up: " + review.failure());
			if (!view.setUp()) {
				return;
			}
			if (view.scene().number() < view.scene().count()) {
				review.next();
				return;
			}
			review.close();
			helper.succeed();
		});
	}

	private static final String SCENES_ENV = "LAB_SCENES";
	private static final int THREAT_PADDING = 32;

	@SafeVarargs
	private static void runScene(GameTestHelper helper, String id, Consumer<Bison> after, Consumer<Bison>... each) {
		openWalls(helper);
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder(id));
		for (int left = review.view().scene().count(); left > 0 && !review.view().scene().id().equals(id); left--) {
			review.previous();
		}
		helper.assertValueEqual(review.view().scene().id(), id, "scene");
		Bison bison = only(helper);
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (Consumer<Bison> check : each) {
						check.accept(bison);
					}
					awaitRoutine(helper, review);
				})
				.thenWaitUntil(() -> after.accept(bison))
				.thenExecute(review::close)
				.thenSucceed();
	}

	/** Takes down the test's barrier walls, which would hide a stand-in beyond the pad from the bison. */
	private static void openWalls(GameTestHelper helper) {
		BlockPos.betweenClosedStream(helper.getBounds().inflate(1))
				.filter(pos -> helper.getLevel().getBlockState(pos).is(Blocks.BARRIER))
				.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
	}

	private static Wolf wolf(GameTestHelper helper, Bison bison) {
		List<Wolf> wolves = helper.getLevel().getEntitiesOfClass(Wolf.class, bison.getBoundingBox().inflate(26));
		helper.assertTrue(wolves.size() == 1, "wolves: " + wolves.size());
		return wolves.getFirst();
	}

	private static void awaitRoutine(GameTestHelper helper, Review review) {
		review.tick();
		Review.View view = review.view();
		helper.assertTrue(view.setUp(), view.notice() == null ? view.mob().line() : view.notice());
	}

	/** Moving, a voluntary pastime and taking control back while the shape is low. */
	@GameTest(structure = PAD, maxTicks = 400)
	public void wanderAndWallow(GameTestHelper helper) {
		Path folder = folder("wander");
		write(folder.resolve("scenes.json"), """
				[{"id":"wander", "title":"Walk", "what":"Grass", "setup":["auto morning"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		Bison bison = only(helper);
		var start = bison.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bison.position().distanceTo(start) > 0.3,
						"wander: " + bison.reason() + " " + bison.position() + " " + bison.getRemovalReason()))
				.thenExecute(() -> {
					bison.manual();
					bison.automatic("idle");
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.behaviour().equals("wallow")
						&& bison.getBbHeight() < Bison.SHAPE.height(), "wallow: " + bison.reason() + " " + bison.getRemovalReason()))
				.thenExecute(() -> {
					bison.manual();
					helper.assertTrue(bison.action() == null && !bison.isMoving()
							&& Math.abs(bison.getBbHeight() - Bison.SHAPE.height()) < 0.001, "manual takeover");
					review.close();
				})
				.thenSucceed();
	}

	/** On a mark it stands on top of the carpet, so its first step off it is no jump (#385). */
	@GameTest(structure = PAD, maxTicks = 1200)
	public void walksOffItsMarkWithoutAJump(GameTestHelper helper) {
		Path folder = folder("mark");
		write(folder.resolve("scenes.json"), """
				[{"id":"den", "title":"Den", "what":"On a den", "mob":"badger", "stage":[{"piece":"den"}],
				  "setup":["auto morning", "behaves wander", "wait 60"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		LabAnimal badger = helper.getLevel().getEntitiesOfClass(LabAnimal.class,
				new AABB(helper.absolutePos(CENTRE.above())).inflate(1)).getFirst();
		double carpet = helper.absolutePos(CENTRE).getY() + 1 + 1 / 16.0;
		helper.onEachTick(() -> helper.assertTrue(badger.getY() <= carpet + 0.001, "jumped to "
				+ (badger.getY() - carpet) + " above the carpet: " + badger.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> awaitRoutine(helper, review))
				.thenExecute(review::close)
				.thenSucceed();
	}

	/** An impossible expectation stops the setup and leaves a diagnostic until replay. */
	@GameTest(structure = PAD)
	public void failedExpectation(GameTestHelper helper) {
		Path folder = folder("expectation");
		write(folder.resolve("scenes.json"), """
				[{"id":"wrong", "title":"Wrong", "what":"Standing", "setup":["stand", "expect sleep", "start sleep"],
				  "questions":[{"id":"q", "text":"Fine?"}]}]
				""");
		Review review = new Review(helper.getLevel(), helper.absolutePos(CENTRE), folder);
		for (int i = 0; i < 610; i++) {
			review.tick();
		}
		Review.View view = review.view();
		String failure = view.notice();
		helper.assertTrue(!view.setUp() && view.mob().action() == null && failure != null
				&& failure.contains("wrong tick") && failure.contains("expect sleep") && failure.contains("manual"),
				"missing diagnostic: " + failure);
		review.replay();
		helper.assertTrue(review.view().notice() == null, "stale failure");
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

	private static String read(Path file) {
		try {
			return Files.readString(file, StandardCharsets.UTF_8);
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
