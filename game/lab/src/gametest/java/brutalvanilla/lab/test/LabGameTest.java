package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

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
	/** Ticks of wallow before its loop section (4.25 s) is reached. */
	private static final int WALLOW_IN_LOOP = 100;
	/** Ticks a hurry of wallow from its loop section takes at least: its play data's {@code least}, 1.6 s. */
	private static final int WALLOW_LEAST = Math.round(BisonPlay.WALLOW.hurry().least() * 20);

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

	@GameTest(maxTicks = 60)
	public void walksAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "walk");
	}

	@GameTest(maxTicks = 60)
	public void trotsAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "trot");
	}

	@GameTest(maxTicks = 60)
	public void runsAtItsNaturalSpeed(GameTestHelper helper) {
		measureGait(helper, "run");
	}

	/** A straight move at the gait's natural speed covers it within {@value #SPEED_TOLERANCE} of that speed. */
	private static void measureGait(GameTestHelper helper, String gait) {
		Bison bison = spawnForMove(helper);
		float expected = bison.gaitSpeed(gait);
		Vec3[] from = new Vec3[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE_TICKS, () -> moveAhead(bison, expected))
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
		bison.onMark((action, mark) -> hits.add(helper.getLevel().getGameTime() - startTick(bison)));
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

	private static boolean is(Bison bison, String action) {
		Clip clip = bison.action();
		return clip != null && clip.name().equals(action);
	}

	private static long startTick(Bison bison) {
		return Math.round(bison.actionState().start() * 20);
	}

	private static void moveAhead(Bison bison, float blocksPerSecond) {
		bison.move(bison.position().add(bison.heading().scale(MOVE_BLOCKS)), blocksPerSecond);
	}

	private static Bison spawn(GameTestHelper helper) {
		placeFloor(helper, FLOOR_SIZE);
		return helper.spawnWithNoFreeWill(LabMod.BISON, POS);
	}

	/** The bison on the movement floor, facing south (+z). */
	private static Bison spawnForMove(GameTestHelper helper) {
		placeFloor(helper, MOVE_FLOOR_SIZE);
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
