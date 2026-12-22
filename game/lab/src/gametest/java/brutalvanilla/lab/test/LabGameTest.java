package brutalvanilla.lab.test;

import brutalvanilla.anim.ActionState.Exit;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.MobAnimation.End;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server game tests of the game kit's server side, on the lab bison: one action at a time with one waiting, the ways
 * out (release, hurry, cut), the {@code with} rule between moves and actions, gait speeds, travel, marks, the body
 * turn and save. They run with {@code ./gradlew :lab:runGameTest}.
 *
 * <p>Only server classes here: the gametest source set sees the client classes too, but must not touch them.
 */
public final class LabGameTest {
	private static final Vec3 POS = new Vec3(2.5, 2.0, 2.5);
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_SIZE = 5;
	/** Floor of the movement tests: the whole 8 by 8 test area. */
	private static final int MOVE_FLOOR_SIZE = 8;
	/** Where the movement tests start the bison, facing south (+z) down the floor. */
	private static final Vec3 MOVE_START = new Vec3(4.0, 2.0, 1.5);
	private static final int SETTLE_TICKS = 5;
	/** A gait's speed is measured over 1.5 s from 0.3 s into a straight move, once it has reached its speed. */
	private static final int MEASURE_FROM = 6;
	private static final int MEASURE_TICKS = 30;
	private static final double SPEED_TOLERANCE = 0.1;
	private static final double MOVE_BLOCKS = 5.0;
	/** The gait tests' track, the pad's full size: a gallop must not arrive before the measurement ends. */
	private static final int GAIT_FLOOR_SIZE = 25;
	private static final double GAIT_BLOCKS = 20.0;
	/** Ticks of wallow before its loop section (4.25 s) is reached. */
	private static final int WALLOW_IN_LOOP = 100;
	/** Ticks a hurry of wallow from its loop section takes at least: its play data's {@code least}, 1.6 s. */
	private static final int WALLOW_LEAST = Math.round(BisonPlay.WALLOW.hurry().least() * 20);

	@GameTest(maxTicks = 450)
	public void cattleStartTheirOwnRoutine(GameTestHelper helper) {
		helper.setBlock(2, FLOOR_Y, 2, Blocks.GRASS_BLOCK);
		var cow = helper.spawnWithNoFreeWill(Species.CATTLE, POS);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.action() != null
						&& (cow.action().name().equals("graze") || cow.action().name().equals("sleep")),
						"cattle did not start feeding or resting"))
				.thenSucceed();
	}

	/** A generated animal's threat plan runs to the end: its alarm, its warning and a charge whose strike lands. */
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1200, padding = 32)
	public void muskOxStrikesAThreatThatStays(GameTestHelper helper) {
		BlockPos centre = new BlockPos(12, 3, 12);
		var ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, centre);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, centre.south(6));
		boolean[] warned = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					warned[0] |= ox.action() != null && ox.action().name().equals("warn");
					helper.assertTrue(wolf.getHealth() < wolf.getMaxHealth(), "the strike has not landed");
				})
				.thenExecute(() -> helper.assertTrue(warned[0], "struck without a warning"))
				.thenSucceed();
	}

	/** A held action released plays on to its end (from its play data), and clears there, not before. */
	@GameTest(maxTicks = 300)
	public void heldActionReleasesPlaysOutAndClears(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("graze");
		long[] end = {-1};
		helper.startSequence()
				.thenExecuteAfter(10, () -> helper.assertTrue(is(bison, "graze") && bison.isHeld(), "graze not held"))
				.thenExecuteAfter(10, () -> {
					bison.release();
					helper.assertFalse(bison.isHeld(), "graze still held after its release");
					end[0] = (long) Math.ceil(bison.actionState().endsAt() * 20);
				})
				.thenWaitUntil(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() >= end[0] - 2, "before the end");
					helper.assertTrue(is(bison, "graze"), "graze cleared before its end at " + end[0]);
				})
				.thenExecuteAfter(4, () -> helper.assertTrue(bison.action() == null,
						"graze not cleared after its end at tick " + end[0]))
				.thenSucceed();
	}

	/**
	 * Wallow held 5 s (in its loop section), hurried with a 0.4 s budget: its play data's least (1.6 s) wins, so it
	 * clears after max(budget, least), not before.
	 */
	@GameTest(maxTicks = 180)
	public void hurriedActionClearsAfterMaxOfBudgetAndLeast(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("wallow");
		helper.startSequence()
				.thenExecuteAfter(100, () -> bison.hurry(0.4F))
				.thenExecuteAfter(WALLOW_LEAST - 2, () -> helper.assertTrue(is(bison, "wallow"),
						"hurried wallow cleared before its least"))
				.thenExecuteAfter(4, () -> helper.assertTrue(bison.action() == null,
						"hurried wallow not cleared 0.1 s after its least"))
				.thenSucceed();
	}

	/**
	 * One action at a time: an action asked for while another is held hurries that one out and waits; a newer request
	 * replaces the waiting one; it starts once the old one has played out, on a later tick than the hurry. Asking for
	 * the action already held changes nothing.
	 */
	@GameTest(maxTicks = 200)
	public void queuesTheNextActionBehindTheHurriedOne(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("wallow");
		long[] hurry = {-1};
		long[] start = {-1};
		helper.startSequence()
				.thenExecuteAfter(WALLOW_IN_LOOP, () -> {
					long held = startTick(bison);
					bison.start("wallow");
					helper.assertTrue(startTick(bison) == held && bison.isHeld() && !bison.hasWaiting(),
							"asking for the held wallow again changed it");
					bison.start("graze");
					helper.assertTrue(is(bison, "wallow") && bison.hasWaiting(), "graze did not wait behind the wallow");
					helper.assertFalse(Double.isNaN(bison.actionState().hurry()), "the wallow was not hurried");
					hurry[0] = helper.getLevel().getGameTime();
					bison.start("alert");
				})
				.thenWaitUntil(() -> {
					helper.assertFalse(is(bison, "wallow"), "wallow still on");
					start[0] = startTick(bison);
				})
				.thenExecute(() -> {
					helper.assertTrue(is(bison, "alert"), "the newer request did not replace graze: " + bison.action());
					helper.assertTrue(start[0] - hurry[0] >= WALLOW_LEAST, "alert started " + (start[0] - hurry[0])
							+ " ticks after the hurry, before the wallow had played out");
				})
				.thenSucceed();
	}

	/**
	 * A hurry that leaves nothing to play (a held attack past its end) clears the action in its own tick; the waiting
	 * action still starts a tick later, so every client sees the hurry first.
	 */
	@GameTest(maxTicks = 80)
	public void startsTheWaitingActionOnALaterTickThanTheHurry(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("attack");
		long[] hurry = {-1};
		helper.startSequence()
				.thenExecuteAfter(40, () -> {
					bison.start("graze");
					hurry[0] = Math.round(bison.actionState().hurry() * 20);
				})
				.thenWaitUntil(() -> helper.assertTrue(is(bison, "graze"), "graze not started"))
				.thenExecute(() -> helper.assertTrue(startTick(bison) > hurry[0], "graze started at tick "
						+ startTick(bison) + ", the attack was hurried at " + hurry[0]))
				.thenSucceed();
	}

	/** An action that allows no gait, started during a move, ends the move; the move does not hurry it out. */
	@GameTest(maxTicks = 80)
	public void actionWithoutTheMovesGaitEndsTheMove(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		Vec3[] at = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> moveAhead(bison, bison.gaitSpeed("walk")))
				.thenExecuteAfter(10, () -> bison.start("wallow"))
				.thenExecuteAfter(10, () -> at[0] = bison.position())
				.thenExecuteAfter(30, () -> {
					helper.assertTrue(is(bison, "wallow") && bison.isHeld(), "the wallow started during the move is "
							+ bison.action() + ", hurry " + bison.actionState().hurry());
					helper.assertFalse(bison.isMoving(), "the move outlived the wallow's start");
					double moved = horizontal(bison.position().subtract(at[0]));
					helper.assertTrue(moved < 0.01, "moved " + moved + " blocks while wallowing");
				})
				.thenSucceed();
	}

	/** A move asked for during wallow, which allows no gait: the bison stays put while the wallow is hurried out. */
	@GameTest(maxTicks = WALLOW_IN_LOOP + 120)
	public void moveHurriesOutAnActionWithoutItsGait(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		bison.start("wallow");
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(WALLOW_IN_LOOP, () -> {
					from[0] = bison.position();
					moveAhead(bison, bison.gaitSpeed("walk"));
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(is(bison, "wallow")
						&& !Double.isNaN(bison.actionState().hurry()), "wallow not hurried by the move"))
				.thenExecuteAfter(WALLOW_LEAST - 4, () -> {
					helper.assertTrue(is(bison, "wallow"), "wallow gone before its hurry ended");
					double moved = horizontal(bison.position().subtract(from[0]));
					helper.assertTrue(moved < 0.01, "moved " + moved + " blocks during wallow");
				})
				.thenExecuteAfter(40, () -> {
					helper.assertTrue(bison.action() == null, "wallow still on: " + bison.action());
					double moved = horizontal(bison.position().subtract(from[0]));
					helper.assertTrue(moved > 0.5, "did not walk after the wallow: " + moved + " blocks");
				})
				.thenSucceed();
	}

	/** Graze allows the walk: a walk asked for during it goes on with the graze held. */
	@GameTest(maxTicks = 60)
	public void moveKeepsAnActionThatAllowsItsGait(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		bison.start("graze");
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> {
					from[0] = bison.position();
					moveAhead(bison, bison.gaitSpeed("walk"));
				})
				.thenExecuteAfter(30, () -> {
					helper.assertTrue(is(bison, "graze") && bison.isHeld(), "graze not held during the walk");
					double moved = horizontal(bison.position().subtract(from[0]));
					helper.assertTrue(moved > 0.5, "did not walk while grazing: " + moved + " blocks");
				})
				.thenSucceed();
	}

	/**
	 * No vanilla body turn under an action whose {@code with} is empty. With the head held 120 degrees off, a standing
	 * bison turns its body after it; a sleeping one does not.
	 */
	@GameTest(maxTicks = 80)
	public void lyingDoesNotTurnItsBodyAfterItsHead(GameTestHelper helper) {
		placeFloor(helper, MOVE_FLOOR_SIZE);
		Bison sleeping = helper.spawnWithNoFreeWill(LabMod.BISON, new Vec3(2.0, 2.0, 2.0));
		Bison standing = helper.spawnWithNoFreeWill(LabMod.BISON, new Vec3(6.0, 2.0, 6.0));
		for (Bison b : new Bison[] {sleeping, standing}) {
			b.setYRot(0.0F);
			b.setYBodyRot(0.0F);
		}
		sleeping.start("sleep");
		helper.onEachTick(() -> {
			sleeping.setYHeadRot(120.0F);
			standing.setYHeadRot(120.0F);
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(sleeping.yBodyRot == 0.0F, "a sleeping bison turned its body to " + sleeping.yBodyRot);
			helper.assertTrue(standing.yBodyRot > 10.0F, "the standing control did not turn: " + standing.yBodyRot);
			helper.succeed();
		});
	}

	@GameTest
	public void cutStopsTheActionAtOnce(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.start("wallow");
		helper.assertTrue(bison.isHeld(), "wallow not held");
		bison.cut();
		helper.assertTrue(bison.action() == null, "cut left action " + bison.action());
		helper.succeed();
	}

	@GameTest
	public void startRejectsAClipThatIsNoAction(GameTestHelper helper) {
		Bison bison = spawn(helper);
		try {
			bison.start("walk");
		} catch (IllegalArgumentException expected) {
			helper.succeed();
			return;
		}
		helper.fail("a gait was started as an action");
	}

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 60, padding = 32)
	public void walksAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "walk");
	}

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 60, padding = 32)
	public void trotsAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "trot");
	}

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 60, padding = 32)
	public void runsAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "run");
	}

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 200, padding = 32)
	public void aStalkCoversItsSpeed(GameTestHelper helper) {
		measureSlow(helper, 0.1F, 0);
	}

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 200, padding = 32)
	public void aSlowGaitCoversItsSpeedDiagonally(GameTestHelper helper) {
		measureSlow(helper, 0.2F, 30);
	}

	/** Gaits so slow that the game drops what is left of their movement each tick; it stands still once it stops. */
	private static void measureSlow(GameTestHelper helper, float expected, float turn) {
		Bison bison = spawnForMove(helper, GAIT_FLOOR_SIZE);
		Vec3[] at = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> bison.move(bison.position().add(bison.heading()
						.yRot(turn * Mth.DEG_TO_RAD).scale(GAIT_BLOCKS)), expected))
				.thenExecuteAfter(MEASURE_FROM, () -> at[0] = bison.position())
				.thenExecuteAfter(100, () -> {
					double measured = horizontal(bison.position().subtract(at[0])) / 5;
					helper.assertTrue(Math.abs(measured - expected) <= SPEED_TOLERANCE * expected,
							"measured " + measured + " blocks/s, not " + expected);
					bison.stopMove();
				})
				.thenExecuteAfter(10, () -> at[0] = bison.position())
				.thenExecuteAfter(20, () -> helper.assertTrue(horizontal(bison.position().subtract(at[0])) < 1e-6,
						"still drifts after its move"))
				.thenSucceed();
	}

	/** A straight move at the gait's natural speed covers it within {@value #SPEED_TOLERANCE} of that speed. */
	private static void measureGait(GameTestHelper helper, String gait) {
		Bison bison = spawnForMove(helper, GAIT_FLOOR_SIZE);
		float expected = bison.gaitSpeed(gait);
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> moveAhead(bison, GAIT_BLOCKS, expected))
				.thenExecuteAfter(MEASURE_FROM, () -> from[0] = bison.position())
				.thenExecuteAfter(MEASURE_TICKS, () -> {
					double measured = horizontal(bison.position().subtract(from[0])) / (MEASURE_TICKS / 20.0);
					LabMod.LOGGER.info("Bison {}: measured {} blocks/s, natural speed {}", gait,
							String.format(Locale.ROOT, "%.3f", measured), String.format(Locale.ROOT, "%.3f", expected));
					helper.assertTrue(Math.abs(measured - expected) <= SPEED_TOLERANCE * expected,
							gait + " measured " + measured + " blocks/s, natural speed " + expected);
				})
				.thenSucceed();
	}

	/** The attack's travel, made by the server in its window, moves the bison about its 1 block forward. */
	@GameTest(maxTicks = 60)
	public void attackTravelsItsDistance(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		Clip attack = bison.rig().clip("attack");
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> {
					from[0] = bison.position();
					bison.play("attack");
				})
				.thenExecuteAfter(AnimatedMob.ticks(attack.length()) + 2, () -> {
					Vec3 moved = bison.position().subtract(from[0]);
					float forward = attack.travel().forward();
					helper.assertTrue(Math.abs(moved.z - forward) < 0.1 && Math.abs(moved.x) < 0.05,
							"attack travelled " + moved + ", play data says " + forward + " forward");
				})
				.thenSucceed();
	}

	/** The attack's {@code hit} mark reaches the listener once, on the tick its clip time passes 0.5 s. */
	@GameTest(maxTicks = 60)
	public void attackDeliversItsHitMarkOnce(GameTestHelper helper) {
		Bison bison = spawn(helper);
		List<Long> hits = new ArrayList<>();
		bison.listen(new MobAnimation.ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				hits.add(helper.getLevel().getGameTime() - startTick(bison));
			}
		});
		bison.play("attack");
		float at = bison.rig().clip("attack").mark("hit");
		helper.runAfterDelay(AnimatedMob.ticks(bison.rig().clip("attack").length()) + 2, () -> {
			helper.assertTrue(hits.size() == 1, "hit delivered " + hits.size() + " times");
			helper.assertTrue(hits.getFirst() == AnimatedMob.ticks(at), "hit at tick " + hits.getFirst()
					+ " of the attack, play data says " + at + " s");
			helper.succeed();
		});
	}

	/** A held action with a loop section is saved and, loaded, held on in its loop section from the first tick. */
	@GameTest(maxTicks = 40)
	public void savedHeldActionHoldsOnAfterLoad(GameTestHelper helper) {
		Bison bison = spawn(helper);
		ServerLevel level = helper.getLevel();
		bison.start("sleep");
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
							level.registryAccess());
					bison.saveWithoutId(output);
					bison.discard();
					Bison copy = LabMod.BISON.create(level, EntitySpawnReason.LOAD);
					helper.assertTrue(copy != null, "could not create a bison to load into");
					copy.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
							output.buildResult()));
					helper.assertTrue(is(copy, "sleep") && copy.isHeld(), "loaded bison does not sleep before its"
							+ " first tick: " + copy.action());
					level.addFreshEntity(copy);
				})
				.thenExecuteAfter(2, () -> {
					Bison copy = helper.findOneEntity(LabMod.BISON);
					helper.assertTrue(is(copy, "sleep") && copy.isHeld(), "loaded bison does not sleep: "
							+ copy.action());
					double into = level.getGameTime() / 20.0 - copy.actionState().start();
					helper.assertTrue(into >= copy.rig().clip("sleep").loopStart(),
							"sleep restarted from its beginning: " + into + " s in");
				})
				.thenSucceed();
	}

	// --- Phases and early exits, on sleep (loop section 4 to 10 s, hurry stretch 12.8 to 16.6 s, least 1.2 s) -----

	/** Held, sleep reports in, hold at its loop section's start, out at the release and none when it has played out. */
	@GameTest(maxTicks = 500)
	public void phasesOfStartHoldAndRelease(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Clip sleep = bison.rig().clip("sleep");
		Events events = Events.on(bison, helper);
		long start = now(helper);
		bison.start("sleep");
		long[] end = {-1};
		helper.startSequence()
				.thenExecuteAfter(ticksIntoHold(sleep), () -> {
					helper.assertTrue(bison.phase() == Phase.HOLD, "not holding: " + bison.phase());
					end[0] = now(helper) + Math.round(bison.secondsLeftIfReleased() * 20);
					bison.release();
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> {
					events.expect(helper, 0, start, Phase.NONE, Phase.IN, null);
					events.expect(helper, 1, start + AnimatedMob.ticks(sleep.loopStart()), Phase.IN, Phase.HOLD, null);
					events.expect(helper, 2, start + ticksIntoHold(sleep), Phase.HOLD, Phase.OUT, null);
					events.expect(helper, 3, end[0], Phase.OUT, Phase.NONE, End.PLAYED_OUT);
					events.count(helper, 4);
				})
				.thenSucceed();
	}

	/** Hurried from the hold, sleep ends within max(budget, least), as the query said, with its phases in order. */
	@GameTest(maxTicks = 300)
	public void hurryFromTheHoldEndsWithinMaxOfBudgetAndLeast(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Clip sleep = bison.rig().clip("sleep");
		float budget = 0.4F;
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		long[] hurry = {-1};
		long[] end = {-1};
		helper.startSequence()
				.thenExecuteAfter(ticksIntoHold(sleep), () -> {
					helper.assertTrue(bison.mayHurry(), "a held sleep may not be hurried");
					hurry[0] = now(helper);
					end[0] = hurry[0] + Math.round(bison.secondsLeftIfHurried(budget) * 20);
					bison.hurry(budget);
					helper.assertFalse(bison.mayHurry(), "a hurried sleep may be hurried again");
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> {
					events.expect(helper, 2, hurry[0], Phase.HOLD, Phase.HURRIED, null);
					events.expect(helper, 3, end[0], Phase.HURRIED, Phase.NONE, End.HURRIED);
					long took = end[0] - hurry[0];
					helper.assertTrue(took <= AnimatedMob.ticks(Math.max(budget, sleep.hurryLeast())) + 1,
							"the hurry took " + took + " ticks");
				})
				.thenSucceed();
	}

	/**
	 * Hurried on the way in, at half its loop section's start, sleep plays the way in backwards: it ends after
	 * max(budget, least) * t / loop start, its clip time going down from where it was.
	 */
	@GameTest(maxTicks = 200)
	public void hurryOnTheWayInTakesTheBackwardWay(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Clip sleep = bison.rig().clip("sleep");
		float budget = 0.4F;
		int into = AnimatedMob.ticks(sleep.loopStart()) / 2;
		float t = into / 20.0F;
		long backward = Math.round(Math.min(t, Math.max(budget, sleep.hurryLeast()) * t / sleep.loopStart()) * 20);
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		long[] hurry = {-1};
		long[] predicted = {-1};
		float[] times = new float[2];
		float[] weights = new float[2];
		helper.startSequence()
				.thenExecuteAfter(into, () -> {
					helper.assertTrue(bison.phase() == Phase.IN, "not on the way in: " + bison.phase());
					hurry[0] = now(helper);
					predicted[0] = Math.round(bison.secondsLeftIfHurried(budget) * 20);
					bison.hurry(budget);
				})
				.thenExecuteAfter(Math.max(1, (int) backward / 2), () -> {
					int n = bison.actionState().sample(now(helper) / 20.0, times, weights);
					helper.assertTrue(n == 1 && times[0] < t, "not playing backwards: clip time " + times[0]
							+ ", hurried at " + t);
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> {
					events.expect(helper, 1, hurry[0], Phase.IN, Phase.HURRIED, null);
					events.expect(helper, 2, hurry[0] + backward, Phase.HURRIED, Phase.NONE, End.HURRIED);
					helper.assertTrue(Math.abs(predicted[0] - backward) <= 1, "the query said " + predicted[0]
							+ " ticks, the backward way takes " + backward);
				})
				.thenSucceed();
	}

	/** A second hurry, with a shorter budget, changes nothing: the first stands. */
	@GameTest(maxTicks = 300)
	public void aSecondHurryDoesNotShortenTheFirst(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Clip sleep = bison.rig().clip("sleep");
		bison.start("sleep");
		helper.startSequence()
				.thenExecuteAfter(ticksIntoHold(sleep), () -> {
					bison.hurry(3.0F);
					float left = bison.secondsLeftIfHurried(0.1F);
					double endsAt = bison.actionState().endsAt();
					bison.hurry(0.1F);
					helper.assertTrue(bison.actionState().endsAt() == endsAt, "the second hurry changed the end");
					helper.assertTrue(Math.abs(left - (endsAt - now(helper) / 20.0)) < 1e-3,
							"the query did not keep the first hurry: " + left);
				})
				.thenSucceed();
	}

	/** Asked for on the way in, graze waits behind the hurried sleep and starts once sleep's end is reported. */
	@GameTest(maxTicks = 200)
	public void aWaitingActionStartsAfterAnEarlyExit(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Clip sleep = bison.rig().clip("sleep");
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		helper.startSequence()
				.thenExecuteAfter(AnimatedMob.ticks(sleep.loopStart()) / 2, () -> {
					bison.start("graze");
					helper.assertTrue(bison.phase() == Phase.HURRIED && bison.hasWaiting(), "graze is not waiting");
				})
				.thenWaitUntil(() -> helper.assertTrue(is(bison, "graze"), "graze not started"))
				.thenExecute(() -> {
					events.count(helper, 4);
					Event ended = events.get(2);
					Event started = events.get(3);
					helper.assertTrue(ended.action().equals("sleep") && ended.end() == End.HURRIED, "not " + ended);
					helper.assertTrue(started.action().equals("graze") && started.to() == Phase.IN
							&& started.tick() >= ended.tick(), "graze " + started + " after " + ended);
				})
				.thenSucceed();
	}

	/** A cut reports the action's end in the call itself. */
	@GameTest
	public void cutReportsTheEndAtOnce(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		bison.cut();
		events.expect(helper, 1, now(helper), Phase.IN, Phase.NONE, End.CUT);
		helper.assertTrue(bison.phase() == Phase.NONE, "phase after the cut: " + bison.phase());
		helper.succeed();
	}

	/** A played action is out from its start: it never reports the way in or the hold. */
	@GameTest(maxTicks = 200)
	public void aPlayedActionIsOutFromItsStart(GameTestHelper helper) {
		Bison bison = spawn(helper);
		Events events = Events.on(bison, helper);
		bison.play("graze");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "graze still on"))
				.thenExecute(() -> {
					events.count(helper, 2);
					helper.assertTrue(events.get(0).to() == Phase.OUT && events.get(1).end() == End.PLAYED_OUT,
							"played graze reported " + events.get(0) + ", " + events.get(1));
				})
				.thenSucceed();
	}

	/** A move asked for during sleep's way in hurries it out backwards; the bison walks only once it is over. */
	@GameTest(maxTicks = 200)
	public void moveOnTheWayInHurriesTheActionOut(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		moveDuring(helper, bison, AnimatedMob.ticks(bison.rig().clip("sleep").loopStart()) / 2, false);
	}

	/** A move asked for while sleep plays out after its release hurries it out; the bison walks once it is over. */
	@GameTest(maxTicks = 300)
	public void moveOnTheWayOutHurriesTheActionOut(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		moveDuring(helper, bison, ticksIntoHold(bison.rig().clip("sleep")), true);
	}

	/**
	 * Starts sleep, after {@code ticks} (releasing it first, if {@code release}) asks for a walk: sleep allows no gait,
	 * so it is hurried, the bison stays put until it is over and then walks.
	 */
	private static void moveDuring(GameTestHelper helper, Bison bison, int ticks, boolean release) {
		bison.start("sleep");
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(ticks, () -> {
					if (release) {
						bison.release();
					}
					from[0] = bison.position();
					moveAhead(bison, bison.gaitSpeed("walk"));
				})
				.thenExecuteAfter(1, () -> helper.assertTrue(bison.phase() == Phase.HURRIED,
						"the move did not hurry sleep: " + bison.phase()))
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> helper.assertTrue(horizontal(bison.position().subtract(from[0])) < 0.01,
						"moved during the hurry"))
				.thenExecuteAfter(30, () -> helper.assertTrue(horizontal(bison.position().subtract(from[0])) > 0.5,
						"did not walk after sleep"))
				.thenSucceed();
	}

	// --- Direct exits (a variant to compare, see ActionState.Exit) --------------------------------------------

	/** Hurried from the hold in direct_hurry, sleep blends out in max(budget, least), as the query said. */
	@GameTest(maxTicks = 300)
	public void directHurryFromTheHoldTakesMaxOfBudgetAndLeast(GameTestHelper helper) {
		directHurry(helper, Exit.DIRECT_HURRY, false);
	}

	/** Hurried on the way in in direct_hurry, sleep blends out in max(budget, least), not the backward way. */
	@GameTest(maxTicks = 200)
	public void directHurryOnTheWayInTakesMaxOfBudgetAndLeast(GameTestHelper helper) {
		directHurry(helper, Exit.DIRECT_HURRY, true);
	}

	/** As {@link #directHurryFromTheHoldTakesMaxOfBudgetAndLeast}, in direct_all. */
	@GameTest(maxTicks = 300)
	public void directAllHurryFromTheHoldTakesMaxOfBudgetAndLeast(GameTestHelper helper) {
		directHurry(helper, Exit.DIRECT_ALL, false);
	}

	/** As {@link #directHurryOnTheWayInTakesMaxOfBudgetAndLeast}, in direct_all. */
	@GameTest(maxTicks = 200)
	public void directAllHurryOnTheWayInTakesMaxOfBudgetAndLeast(GameTestHelper helper) {
		directHurry(helper, Exit.DIRECT_ALL, true);
	}

	/**
	 * Sleep in {@code exit}, hurried with a 0.4 s budget half way through its way in or a second into its hold: it ends
	 * max(budget, least) later, within a tick of the query, and meanwhile shows the pose it was hurried in, frozen,
	 * with its weight falling.
	 */
	private static void directHurry(GameTestHelper helper, Exit exit, boolean onTheWayIn) {
		Bison bison = spawn(helper);
		bison.setExit(exit);
		Clip sleep = bison.rig().clip("sleep");
		int ticks = onTheWayIn ? AnimatedMob.ticks(sleep.loopStart()) / 2 : ticksIntoHold(sleep);
		float budget = 0.4F;
		int takes = AnimatedMob.ticks(Math.max(budget, sleep.hurryLeast()));
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		long[] hurry = {-1};
		float[] at = {Float.NaN};
		float[] times = new float[2];
		float[] weights = new float[2];
		helper.startSequence()
				.thenExecuteAfter(ticks, () -> {
					hurry[0] = now(helper);
					at[0] = bison.actionState().playTime(hurry[0] / 20.0);
					long predicted = Math.round(bison.secondsLeftIfHurried(budget) * 20);
					helper.assertTrue(Math.abs(predicted - takes) <= 1, "the query said " + predicted + " ticks, not "
							+ takes);
					bison.hurry(budget);
				})
				.thenExecuteAfter(takes / 2, () -> {
					int n = bison.actionState().sample(now(helper) / 20.0, times, weights);
					helper.assertTrue(n == 1 && times[0] == at[0] && weights[0] > 0 && weights[0] < 1,
							"not blending from the frozen pose at " + at[0] + ": " + n + " samples, clip time "
									+ times[0] + ", weight " + weights[0]);
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> {
					events.expect(helper, events.size() - 2, hurry[0], onTheWayIn ? Phase.IN : Phase.HOLD,
							Phase.HURRIED, null);
					events.expect(helper, events.size() - 1, hurry[0] + takes, Phase.HURRIED, Phase.NONE, End.HURRIED);
				})
				.thenSucceed();
	}

	/**
	 * Released from the hold in direct_all, sleep ends after its way out (loop end to length) from the release, without
	 * finishing the loop round, as the query said.
	 */
	@GameTest(maxTicks = 400)
	public void directReleaseEndsAfterTheWayOut(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.setExit(Exit.DIRECT_ALL);
		Clip sleep = bison.rig().clip("sleep");
		int wayOut = AnimatedMob.ticks(sleep.length() - sleep.loopEnd());
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		long[] release = {-1};
		helper.startSequence()
				.thenExecuteAfter(ticksIntoHold(sleep), () -> {
					release[0] = now(helper);
					long predicted = Math.round(bison.secondsLeftIfReleased() * 20);
					helper.assertTrue(Math.abs(predicted - wayOut) <= 1, "the query said " + predicted + " ticks, not "
							+ wayOut);
					bison.release();
				})
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "sleep still on"))
				.thenExecute(() -> {
					events.expect(helper, 2, release[0], Phase.HOLD, Phase.OUT, null);
					events.expect(helper, 3, release[0] + wayOut, Phase.OUT, Phase.NONE, End.PLAYED_OUT);
					events.count(helper, 4);
				})
				.thenSucceed();
	}

	/** In direct_hurry, graze asked for during sleep's hold waits and starts once sleep has blended out. */
	@GameTest(maxTicks = 300)
	public void directHurryWaitingActionStartsWhenTheExitIsOver(GameTestHelper helper) {
		Bison bison = spawn(helper);
		bison.setExit(Exit.DIRECT_HURRY);
		Clip sleep = bison.rig().clip("sleep");
		int takes = AnimatedMob.ticks(Math.max(MobAnimation.DEFAULT_HURRY, sleep.hurryLeast()));
		Events events = Events.on(bison, helper);
		bison.start("sleep");
		long[] asked = {-1};
		helper.startSequence()
				.thenExecuteAfter(ticksIntoHold(sleep), () -> {
					asked[0] = now(helper);
					bison.start("graze");
					helper.assertTrue(bison.phase() == Phase.HURRIED && bison.hasWaiting(), "graze is not waiting");
				})
				.thenWaitUntil(() -> helper.assertTrue(is(bison, "graze"), "graze not started"))
				.thenExecute(() -> {
					events.expect(helper, 3, asked[0] + takes, Phase.HURRIED, Phase.NONE, End.HURRIED);
					Event started = events.get(4);
					helper.assertTrue(started.action().equals("graze") && started.to() == Phase.IN
							&& started.tick() >= events.get(3).tick(), "graze " + started + " after " + events.get(3));
				})
				.thenSucceed();
	}

	/** In direct_hurry, a walk asked for during sleep's hold hurries it; the bison walks once it has blended out. */
	@GameTest(maxTicks = 300)
	public void directHurryWaitingMoveStartsWhenTheExitIsOver(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		bison.setExit(Exit.DIRECT_HURRY);
		moveDuring(helper, bison, ticksIntoHold(bison.rig().clip("sleep")), false);
	}

	/** Hurried in direct_hurry before its travel and its hit mark, the attack neither travels nor hits. */
	@GameTest(maxTicks = 60)
	public void directHurryStopsTravelAndMarks(GameTestHelper helper) {
		Bison bison = spawnForMove(helper);
		bison.setExit(Exit.DIRECT_HURRY);
		List<String> marks = new ArrayList<>();
		bison.listen(new MobAnimation.ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				marks.add(mark);
			}
		});
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> {
					from[0] = bison.position();
					bison.play("attack");
				})
				.thenExecuteAfter(2, () -> bison.hurry(MobAnimation.DEFAULT_HURRY))
				.thenWaitUntil(() -> helper.assertTrue(bison.action() == null, "attack still on"))
				.thenExecute(() -> {
					helper.assertTrue(marks.isEmpty(), "marks after the hurry: " + marks);
					helper.assertTrue(horizontal(bison.position().subtract(from[0])) < 0.05,
							"travelled after the hurry: " + bison.position().subtract(from[0]));
				})
				.thenSucceed();
	}

	/** A second into sleep's loop section. */
	private static int ticksIntoHold(Clip sleep) {
		return AnimatedMob.ticks(sleep.loopStart()) + 20;
	}

	private static long now(GameTestHelper helper) {
		return helper.getLevel().getGameTime();
	}

	private record Event(long tick, String action, Phase from, Phase to, @Nullable End end) {
	}

	/** Records an animated mob's phase changes with their game ticks. */
	private static final class Events implements MobAnimation.ActionListener {
		private final List<Event> events = new ArrayList<>();
		private final GameTestHelper helper;

		private Events(GameTestHelper helper) {
			this.helper = helper;
		}

		static Events on(Bison bison, GameTestHelper helper) {
			Events events = new Events(helper);
			bison.listen(events);
			return events;
		}

		@Override
		public void phase(Clip action, Phase from, Phase to, @Nullable End end) {
			events.add(new Event(now(helper), action.name(), from, to, end));
		}

		int size() {
			return events.size();
		}

		Event get(int i) {
			return events.get(i);
		}

		void count(GameTestHelper helper, int n) {
			helper.assertTrue(events.size() == n, "phase events: " + events);
		}

		/** Event {@code i} is that change, within one tick of {@code tick}. */
		void expect(GameTestHelper helper, int i, long tick, Phase from, Phase to, @Nullable End end) {
			helper.assertTrue(events.size() > i, "no event " + i + ": " + events);
			Event e = events.get(i);
			helper.assertTrue(e.from() == from && e.to() == to && e.end() == end && Math.abs(e.tick() - tick) <= 1,
					"event " + i + " is " + e + ", expected " + from + " -> " + to + " " + end + " at " + tick
							+ " (all: " + events + ")");
		}
	}

	private static boolean is(Bison bison, String action) {
		Clip clip = bison.action();
		return clip != null && clip.name().equals(action);
	}

	private static long startTick(Bison bison) {
		return Math.round(bison.actionState().start() * 20);
	}

	private static void moveAhead(Bison bison, float blocksPerSecond) {
		moveAhead(bison, MOVE_BLOCKS, blocksPerSecond);
	}

	private static void moveAhead(Bison bison, double blocks, float blocksPerSecond) {
		bison.move(bison.position().add(bison.heading().scale(blocks)), blocksPerSecond);
	}

	private static Bison spawn(GameTestHelper helper) {
		placeFloor(helper, FLOOR_SIZE);
		return helper.spawnWithNoFreeWill(LabMod.BISON, POS);
	}

	/** The bison on the movement floor, facing south (+z). */
	private static Bison spawnForMove(GameTestHelper helper) {
		return spawnForMove(helper, MOVE_FLOOR_SIZE);
	}

	private static Bison spawnForMove(GameTestHelper helper, int floorSize) {
		placeFloor(helper, floorSize);
		Bison bison = helper.spawnWithNoFreeWill(LabMod.BISON, MOVE_START);
		Vec3 at = helper.absoluteVec(MOVE_START);
		bison.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		bison.setYBodyRot(0.0F);
		bison.setYHeadRot(0.0F);
		return bison;
	}

	private static double horizontal(Vec3 v) {
		return Math.hypot(v.x, v.z);
	}

	/** A stone floor, so the test does not depend on what the structure has below it. */
	private static void placeFloor(GameTestHelper helper, int size) {
		for (int x = 0; x < size; x++) {
			for (int z = 0; z < size; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
	}
}
