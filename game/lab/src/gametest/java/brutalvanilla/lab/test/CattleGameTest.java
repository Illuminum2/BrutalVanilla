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
 * The cattle's solitary routine (#270) from a repeatable start: fixed seed and drives, and day or night set by
 * the test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class CattleGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 0.6;
	private static final double SPEED_TOLERANCE = 0.25;
	private static final float SLEEP_HEIGHT = 0.75F;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer cow = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.behaviour().equals("wander"),
						"not wandering: " + cow.reason()))
				.thenExecuteAfter(10, () -> from[0] = cow.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(cow.getX() - from[0].x, cow.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(cow.gait().equals("walk"), "gait " + cow.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer cow = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(cow) && cow.isHeld()
						&& cow.phase() == Phase.HOLD, "graze not held"))
				.thenExecute(() -> helper.assertTrue(cow.mayMoveAt((float) WALK), "graze does not allow the walk"))
				.thenWaitUntil(() -> helper.assertTrue(cow.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer cow = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(cow), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps with its box at the card's sleep height; when the night ends, it stands up again. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void sleepsAtNightAndStandsUpAfter(GameTestHelper helper) {
		Grazer cow = spawn(helper, Blocks.STONE, "night");
		float standing = cow.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(cow), "not asleep at night"))
				.thenWaitUntil(() -> helper.assertTrue(Math.abs(cow.getBbHeight() - SLEEP_HEIGHT) < 1e-3,
						"height " + cow.getBbHeight() + " asleep, the card's sleep height " + SLEEP_HEIGHT))
				.thenExecute(() -> cow.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(cow.action() == null && cow.getBbHeight() == standing,
						"not standing again: " + cow.action() + ", height " + cow.getBbHeight()))
				.thenSucceed();
	}

	/** Tired by day, it stays up: it rests only at night. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void tiredByDayStaysUp(GameTestHelper helper) {
		Grazer cow = spawn(helper, Blocks.STONE, "tired");
		helper.onEachTick(() -> helper.assertFalse(cow.action() != null && cow.action().name().equals("sleep"),
				"slept by day"));
		helper.runAfterDelay(200, helper::succeed);
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, CENTRE);
		cow.automatic(setting);
		return cow;
	}

	private static boolean isGrazing(Grazer cow) {
		return cow.action() != null && cow.action().name().equals("graze");
	}

	private static boolean isAsleep(Grazer cow) {
		return cow.action() != null && cow.action().name().equals("sleep") && cow.phase() == Phase.HOLD;
	}
}
