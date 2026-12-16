package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The woolly rhinoceros's solitary routine (#277) from a repeatable start: fixed seed and drives, and day or night
 * set by the test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class WoollyRhinocerosGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 0.4;
	private static final double SPEED_TOLERANCE = 0.15;

	/** Rested and not hungry on grass, it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rhino.behaviour().equals("wander"),
						"not wandering: " + rhino.reason()))
				.thenExecuteAfter(10, () -> from[0] = rhino.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(rhino.getX() - from[0].x, rhino.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(rhino.gait().equals("walk"), "gait " + rhino.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isDoing(rhino, "graze") && rhino.isHeld()
						&& rhino.phase() == Phase.HOLD, "graze not held"))
				.thenWaitUntil(() -> helper.assertTrue(rhino.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isDoing(rhino, "graze"), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void sleepsAtNight(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Blocks.STONE, "night");
		helper.succeedWhen(() -> helper.assertTrue(isAsleep(rhino), "not asleep at night"));
	}

	/**
	 * Tired by day, it sleeps too (any time of day, so the morning does not wake it); its sleep hold ends it, and it
	 * is back at its standing height.
	 */
	@GameTest(structure = PAD, maxTicks = 6600, padding = 32)
	public void sleepsByDayAndStandsUpAfter(GameTestHelper helper) {
		Grazer rhino = spawn(helper, Blocks.STONE, "tired");
		float standing = rhino.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(rhino), "not asleep by day"))
				.thenExecute(() -> helper.assertTrue(rhino.getBbHeight() < standing, "unexpected sleep height " + rhino.getBbHeight()))
				.thenWaitUntil(() -> helper.assertTrue(rhino.action() == null, "sleep hold did not end"))
				.thenWaitUntil(() -> helper.assertTrue(rhino.getBbHeight() == standing,
						"height " + rhino.getBbHeight() + " after waking, standing " + standing))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer rhino = helper.spawnWithNoFreeWill(Species.WOOLLY_RHINOCEROS, CENTRE);
		rhino.automatic(setting);
		return rhino;
	}

	private static boolean isAsleep(Grazer rhino) {
		return isDoing(rhino, "sleep") && rhino.phase() == Phase.HOLD;
	}

	private static boolean isDoing(Grazer rhino, String action) {
		return rhino.action() != null && rhino.action().name().equals(action);
	}
}
