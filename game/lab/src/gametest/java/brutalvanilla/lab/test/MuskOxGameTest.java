package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The musk ox's solitary routine (#274) from a repeatable start: fixed seed and drives, and day or night set by the
 * test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class MuskOxGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 0.5;
	private static final double SPEED_TOLERANCE = 0.15;

	/** Rested and not hungry on grass, it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer ox = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ox.behaviour().equals("wander"),
						"not wandering: " + ox.reason()))
				.thenExecuteAfter(10, () -> from[0] = ox.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(ox.getX() - from[0].x, ox.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(ox.gait().equals("walk"), "gait " + ox.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer ox = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAction(ox, "graze") && ox.isHeld()
						&& ox.phase() == Phase.HOLD, "graze not held"))
				.thenWaitUntil(() -> helper.assertTrue(ox.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer ox = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isAction(ox, "graze"), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps (the plan holds 1 to 5 minutes), wakes once rested and is back at its standing height. */
	@GameTest(structure = PAD, maxTicks = 6600, padding = 32)
	public void sleepsAtNightAndStandsUpAfter(GameTestHelper helper) {
		sleepsAndStandsUp(helper, "night");
	}

	/** The plan rests at any hour: tired by day, it sleeps just the same. */
	@GameTest(structure = PAD, maxTicks = 6600, padding = 32)
	public void sleepsByDayAndStandsUpAfter(GameTestHelper helper) {
		sleepsAndStandsUp(helper, "tired");
	}

	private static void sleepsAndStandsUp(GameTestHelper helper, String setting) {
		Grazer ox = spawn(helper, Blocks.STONE, setting);
		float standing = ox.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAction(ox, "sleep") && ox.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> helper.assertTrue(ox.getBbHeight() < standing, "unexpected sleep height " + ox.getBbHeight()))
				.thenWaitUntil(() -> helper.assertTrue(ox.action() == null, "still asleep"))
				.thenWaitUntil(() -> helper.assertTrue(ox.getBbHeight() == standing,
						"height " + ox.getBbHeight() + " after waking, standing " + standing))
				.thenSucceed();
	}

	/** Only watching a wolf 11.5 blocks off, it lifts its head out of the grass in 0.6 s, not at a snap. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void liftsItsHeadWithoutASnapToWatch(GameTestHelper helper) {
		leavesGrazing(helper, 11.5, "alert", GrazeExit.ALERT);
	}

	/** The control: a wolf near enough to warn still gets its head up in 0.25 s. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void liftsItsHeadAtOnceToWarn(GameTestHelper helper) {
		leavesGrazing(helper, 6, "warn", GrazeExit.URGENT);
	}

	private static void leavesGrazing(GameTestHelper helper, double blocks, String behaviour, int ticks) {
		Grazer ox = spawn(helper, Blocks.GRASS_BLOCK, "day");
		GrazeExit exit = new GrazeExit(helper, ox);
		helper.startSequence()
				.thenWaitUntil(exit::assertHeadDown)
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, blocks)))
				.thenWaitUntil(() -> exit.assertLeaving(behaviour))
				.thenWaitUntil(() -> helper.assertFalse(isAction(ox, "graze"), "still grazing"))
				.thenExecuteAfter(1, () -> exit.assertTook(ticks))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, CENTRE);
		ox.automatic(setting);
		return ox;
	}

	private static boolean isAction(Grazer ox, String name) {
		return ox.action() != null && ox.action().name().equals(name);
	}
}
