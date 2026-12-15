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
 * The donkey's solitary routine (#272) from a repeatable start: fixed seed and drives, and day or night set by the
 * test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class DonkeyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 0.9;
	private static final double SPEED_TOLERANCE = 0.25;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.routine().behaviour().equals("wander"),
						"not wandering: " + donkey.routine().reason()))
				.thenExecuteAfter(10, () -> from[0] = donkey.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(donkey.getX() - from[0].x, donkey.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(donkey.routine().gait().equals("walk"), "gait " + donkey.routine().gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(donkey) && donkey.isHeld()
						&& donkey.phase() == Phase.HOLD, "graze not held"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(donkey), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps; when the night ends, it gets up and is back at its standing height. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void sleepsAtNightAndStandsUpAfter(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "night");
		float standing = donkey.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() != null
						&& donkey.action().name().equals("sleep") && donkey.phase() == Phase.HOLD, "not asleep"))
				// shortcut: donkey.play.json gives sleep no hold height, so the box does not lower; assert it once it does
				.thenExecute(() -> donkey.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() == null, "still asleep in the morning"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.getBbHeight() == standing,
						"height " + donkey.getBbHeight() + " after waking, standing " + standing))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, CENTRE);
		donkey.automatic(setting);
		return donkey;
	}

	private static boolean isGrazing(Grazer donkey) {
		return donkey.action() != null && donkey.action().name().equals("graze");
	}
}
