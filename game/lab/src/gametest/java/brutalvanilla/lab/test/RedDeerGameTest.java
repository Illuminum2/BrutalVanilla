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
 * The red deer's solitary routine (#276) from a repeatable start: fixed seed and drives, and day or night set by
 * the test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class RedDeerGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 1.1;
	private static final double SPEED_TOLERANCE = 0.25;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer deer = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.behaviour().equals("wander"),
						"not wandering: " + deer.reason()))
				.thenExecuteAfter(10, () -> from[0] = deer.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(deer.getX() - from[0].x, deer.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(deer.gait().equals("walk"), "gait " + deer.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer deer = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(deer) && deer.isHeld()
						&& deer.phase() == Phase.HOLD, "graze not held"))
				.thenExecute(() -> helper.assertTrue(deer.mayMoveAt((float) WALK), "graze does not allow the walk"))
				.thenWaitUntil(() -> helper.assertTrue(deer.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer deer = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(deer), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired, it stays up at night and sleeps by day; when night falls, it is back at its standing height. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void sleepsOnlyByDayAndStandsUpAfter(GameTestHelper helper) {
		Grazer deer = spawn(helper, Blocks.STONE, "night");
		float standing = deer.getBbHeight();
		helper.assertTrue(deer.hitParts().stream().anyMatch(part -> part.maxY > deer.getY() + 2.0),
				"no part reaches the raised head");
		helper.startSequence()
				.thenExecuteAfter(100, () -> {
					helper.assertTrue(deer.action() == null, "asleep at night");
					deer.automatic("tired");
				})
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(deer), "not asleep by day"))
				.thenExecute(() -> helper.assertTrue(deer.getBbHeight() < standing, "unexpected sleep height " + deer.getBbHeight()))
				.thenExecute(() -> {
					helper.assertTrue(deer.hitParts().stream().allMatch(part -> part.maxY <= deer.getY() + deer.getBbHeight()),
							"a part is still above the sleeping deer");
					deer.automatic("night");
				})
				.thenWaitUntil(() -> helper.assertTrue(deer.action() == null && deer.getBbHeight() == standing,
						"not standing again: " + deer.action() + ", height " + deer.getBbHeight()))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer deer = helper.spawnWithNoFreeWill(Species.RED_DEER, CENTRE);
		deer.automatic(setting);
		return deer;
	}

	private static boolean isGrazing(Grazer deer) {
		return deer.action() != null && deer.action().name().equals("graze");
	}

	private static boolean isAsleep(Grazer deer) {
		return deer.action() != null && deer.action().name().equals("sleep") && deer.phase() == Phase.HOLD;
	}
}
