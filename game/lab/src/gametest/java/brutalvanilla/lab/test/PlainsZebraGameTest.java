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
 * The plains zebra's solitary routine (#275) from a repeatable start: fixed seed and drives, and day or night set by
 * the test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class PlainsZebraGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 1.2;
	private static final double SPEED_TOLERANCE = 0.25;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer zebra = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(zebra.behaviour().equals("wander"),
						"not wandering: " + zebra.reason()))
				.thenExecuteAfter(10, () -> from[0] = zebra.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(zebra.getX() - from[0].x, zebra.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(zebra.gait().equals("walk"), "gait " + zebra.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer zebra = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(zebra) && zebra.isHeld()
						&& zebra.phase() == Phase.HOLD, "graze not held"))
				.thenExecute(() -> helper.assertTrue(zebra.mayMoveAt((float) WALK), "graze does not allow the walk"))
				.thenWaitUntil(() -> helper.assertTrue(zebra.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer zebra = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(zebra), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired, it sleeps at night and by day alike, and is back at its standing height after each. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void sleepsAtAnyHourAndStandsUpAfter(GameTestHelper helper) {
		Grazer zebra = spawn(helper, Blocks.STONE, "night");
		float standing = zebra.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(zebra), "not asleep at night"))
				.thenExecute(() -> helper.assertTrue(zebra.getBbHeight() == standing, "unexpected sleep height " + zebra.getBbHeight()))
				// No hour ends its rest, so the test does: set rested, then released.
				.thenExecute(() -> {
					zebra.automatic("morning");
					zebra.release();
				})
				.thenWaitUntil(() -> helper.assertTrue(zebra.action() == null && zebra.getBbHeight() == standing,
						"not standing again: " + zebra.action() + ", height " + zebra.getBbHeight()))
				.thenExecute(() -> zebra.automatic("tired"))
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(zebra), "not asleep by day"))
				.thenExecute(() -> helper.assertTrue(zebra.getBbHeight() == standing, "unexpected sleep height " + zebra.getBbHeight()))
				.thenExecute(() -> {
					zebra.automatic("morning");
					zebra.release();
				})
				.thenWaitUntil(() -> helper.assertTrue(zebra.action() == null && zebra.getBbHeight() == standing,
						"not standing again: " + zebra.action() + ", height " + zebra.getBbHeight()))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer zebra = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, CENTRE);
		zebra.automatic(setting);
		return zebra;
	}

	private static boolean isGrazing(Grazer zebra) {
		return zebra.action() != null && zebra.action().name().equals("graze");
	}

	private static boolean isAsleep(Grazer zebra) {
		return zebra.action() != null && zebra.action().name().equals("sleep") && zebra.phase() == Phase.HOLD;
	}
}
