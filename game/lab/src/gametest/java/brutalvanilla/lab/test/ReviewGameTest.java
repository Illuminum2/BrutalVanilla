package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.gen.BisonPlay;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * The lab's review interface, driven by its commands as a tester or a script would: a round sets the bison up and
 * asks, and {@code /lab answer} appends records with the bison's state. The records go to the game directory of the
 * test run ({@code lab/build/run/gameTest/lab-feedback/}), never to a tester's.
 */
public final class ReviewGameTest {
	private static final Vec3 POS = new Vec3(2.5, 2.0, 2.5);
	private static final int FLOOR_SIZE = 5;
	private static final int FLOOR_Y = 1;
	private static final double EPSILON = 1e-3;

	/**
	 * A round on the animation topic runs the first question's setup (sleep starts) and asks it at once; an answer
	 * moves on to the next, which is asked only once its setup's wait for the hold is over.
	 */
	@GameTest(maxTicks = 700)
	public void roundRunsTheSetupAndAsks(GameTestHelper helper) {
		Bison bison = spawn(helper);
		List<String> said = new ArrayList<>();
		CommandSourceStack tester = tester(helper, bison, "round-tester", said);
		run(helper, tester, "lab review animation");
		helper.assertTrue(said.stream().anyMatch(s -> s.startsWith("Question 1/")), "not asked: " + said);
		helper.assertTrue(bison.action() != null && bison.action().name().equals("sleep"), "sleep not started");
		run(helper, tester, "lab answer animation.sleep-in yes");
		helper.assertFalse(said.stream().anyMatch(s -> s.startsWith("Question 2/")), "asked before the hold");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(said.stream().anyMatch(s -> s.startsWith("Question 2/")),
						"question 2 not asked"))
				.thenExecute(() -> {
					helper.assertTrue(bison.phase() == Phase.HOLD, "asked in " + bison.phase() + ", not the hold");
					run(helper, tester, "lab review stop");
					helper.assertTrue(said.getLast().startsWith("Review round over: 1 of 3"), said.getLast());
				})
				.thenSucceed();
	}

	/** An answer is appended with the question as asked, who answered, and the bison's state at that moment. */
	@GameTest(maxTicks = 400)
	public void answerAppendsARecordWithTheState(GameTestHelper helper) {
		Bison bison = spawn(helper);
		CommandSourceStack tester = tester(helper, bison, "answer-tester", new ArrayList<>());
		bison.start("sleep");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bison.phase() == Phase.HOLD, "sleep not held"))
				.thenExecute(() -> {
					int before = records().size();
					run(helper, tester, "lab answer hitbox.sleep no the box stays too high");
					List<JsonObject> records = records();
					helper.assertTrue(records.size() == before + 1, "not one record appended");
					JsonObject record = records.getLast();
					helper.assertValueEqual(text(record, "question"), "hitbox.sleep", "question");
					helper.assertValueEqual(text(record, "topic"), "hitbox", "topic");
					helper.assertTrue(text(record, "text").startsWith("The bison is lying asleep"), "text");
					helper.assertValueEqual(text(record, "answer"), "no", "answer");
					helper.assertValueEqual(text(record, "note"), "the box stays too high", "note");
					helper.assertValueEqual(text(record, "player"), "answer-tester", "player");
					helper.assertFalse(text(record, "time").isEmpty(), "time");
					JsonObject state = record.getAsJsonObject("state");
					helper.assertValueEqual(text(state, "action"), "sleep", "action");
					helper.assertValueEqual(text(state, "phase"), "hold", "phase");
					helper.assertValueEqual(text(state, "gait"), "stand", "gait");
					helper.assertTrue(Math.abs(state.get("boxHeight").getAsDouble()
							- Bison.SHAPE.holdHeight("sleep")) < EPSILON, "box height " + state.get("boxHeight"));
					helper.assertTrue(state.get("hitParts").getAsBoolean(), "hit parts");
					helper.assertValueEqual(state.get("playFormat").getAsInt(), BisonPlay.FORMAT, "play format");
					helper.assertFalse(text(state, "labVersion").isEmpty(), "lab version");
				})
				.thenSucceed();
	}

	/** A second answer to the same question is appended after the first, which stays as it was. */
	@GameTest
	public void secondAnswerDoesNotOverwriteTheFirst(GameTestHelper helper) {
		Bison bison = spawn(helper);
		CommandSourceStack tester = tester(helper, bison, "twice-tester", new ArrayList<>());
		int before = records().size();
		run(helper, tester, "lab answer hitbox.stand-side yes");
		JsonObject first = records().getLast();
		run(helper, tester, "lab answer hitbox.stand-side no second thoughts");
		List<JsonObject> records = records();
		helper.assertTrue(records.size() == before + 2, "not two records appended");
		helper.assertValueEqual(records.get(before), first, "first record");
		helper.assertValueEqual(text(first, "answer"), "yes", "first answer");
		helper.assertValueEqual(text(records.getLast(), "note"), "second thoughts", "second note");
		helper.succeed();
	}

	private static Bison spawn(GameTestHelper helper) {
		for (int x = 0; x < FLOOR_SIZE; x++) {
			for (int z = 0; z < FLOOR_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		return helper.spawnWithNoFreeWill(LabMod.BISON, POS);
	}

	/** A command source at the bison under its own name, so its round and answers are its own; keeps what it is told. */
	private static CommandSourceStack tester(GameTestHelper helper, Bison bison, String name, List<String> said) {
		CommandSource output = new CommandSource() {
			@Override
			public void sendSystemMessage(Component message) {
				said.add(message.getString());
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		return new CommandSourceStack(output, bison.position(), Vec2.ZERO, helper.getLevel(),
				PermissionSet.NO_PERMISSIONS, Component.literal(name), helper.getLevel().getServer());
	}

	private static void run(GameTestHelper helper, CommandSourceStack source, String command) {
		helper.getLevel().getServer().getCommands().performPrefixedCommand(source, command);
	}

	private static List<JsonObject> records() {
		Path file = FabricLoader.getInstance().getGameDir().resolve("lab-feedback").resolve(BisonPlay.ID + ".jsonl");
		try {
			return Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8).stream()
					.map(line -> JsonParser.parseString(line).getAsJsonObject()).toList() : List.of();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String text(JsonObject object, String field) {
		return object.get(field).getAsString();
	}
}
