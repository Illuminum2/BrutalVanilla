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
 * The horse's solitary routine (#273) from a repeatable start: fixed seed and drives, and day or night set by the
 * test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class HorseGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 1.0;
	private static final double SPEED_TOLERANCE = 0.25;
	private static final float SLEEP_HEIGHT = 1.3F;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer horse = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(horse.behaviour().equals("wander"),
						"not wandering: " + horse.reason()))
				.thenExecuteAfter(10, () -> from[0] = horse.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(horse.getX() - from[0].x, horse.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(horse.gait().equals("walk"), "gait " + horse.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes where it stands, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassWithoutSteppingThenReleases(GameTestHelper helper) {
		Grazer horse = spawn(helper, Blocks.GRASS_BLOCK, "day");
		Vec3[] at = {null};
		helper.onEachTick(() -> {
			if (at[0] != null && isGrazing(horse)) {
				helper.assertTrue(horse.position().subtract(at[0]).horizontalDistance() < 0.05, "stepped while grazing");
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(horse) && horse.isHeld()
						&& horse.phase() == Phase.HOLD, "graze not held"))
				.thenExecute(() -> at[0] = horse.position())
				.thenWaitUntil(() -> helper.assertTrue(horse.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer horse = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(horse), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/**
	 * Tired at night, it sleeps, and morning does not end it: its rest time is any hour, so it gets up when the hold
	 * runs out and is back at its standing height. Asleep, its box is lowered to the card's sleep height.
	 */
	@GameTest(structure = PAD, maxTicks = 3200, padding = 32)
	public void sleepsAnyHourAndStandsUpAfter(GameTestHelper helper) {
		Grazer horse = spawn(helper, Blocks.STONE, "night");
		float standing = horse.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isSleeping(horse) && horse.phase() == Phase.HOLD, "not asleep"))
				.thenWaitUntil(() -> helper.assertTrue(Math.abs(horse.getBbHeight() - SLEEP_HEIGHT) < 1e-3,
						"height " + horse.getBbHeight() + " asleep, the card's sleep height " + SLEEP_HEIGHT))
				.thenExecute(() -> horse.automatic("morning"))
				.thenExecuteAfter(20, () -> helper.assertTrue(isSleeping(horse), "morning woke it"))
				.thenWaitUntil(() -> helper.assertTrue(horse.action() == null, "still asleep"))
				.thenWaitUntil(() -> helper.assertTrue(horse.getBbHeight() == standing,
						"height " + horse.getBbHeight() + " after waking, standing " + standing))
				.thenSucceed();
	}

	/** Tired by day, it sleeps too: its rest time is any hour. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void tiredByDaySleeps(GameTestHelper helper) {
		Grazer horse = spawn(helper, Blocks.STONE, "tired");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isSleeping(horse) && horse.phase() == Phase.HOLD, "not asleep by day"))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer horse = helper.spawnWithNoFreeWill(Species.HORSE, CENTRE);
		horse.automatic(setting);
		return horse;
	}

	private static boolean isGrazing(Grazer horse) {
		return horse.action() != null && horse.action().name().equals("graze");
	}

	private static boolean isSleeping(Grazer horse) {
		return horse.action() != null && horse.action().name().equals("sleep");
	}
}
