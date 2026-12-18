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
 * The domestic sheep's solitary routine (#271) from a repeatable start: fixed seed and drives, and day or night set by
 * the test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class DomesticSheepGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final double WALK = 0.7;
	private static final double SPEED_TOLERANCE = 0.25;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer sheep = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sheep.behaviour().equals("wander"),
						"not wandering: " + sheep.reason()))
				.thenExecuteAfter(10, () -> from[0] = sheep.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(sheep.getX() - from[0].x, sheep.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(sheep.gait().equals("walk"), "gait " + sheep.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer sheep = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(sheep) && sheep.isHeld()
						&& sheep.phase() == Phase.HOLD, "graze not held"))
				.thenExecute(() -> helper.assertTrue(sheep.mayMoveAt((float) WALK), "graze does not allow the walk"))
				.thenWaitUntil(() -> helper.assertTrue(sheep.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer sheep = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(sheep), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps; when the night ends, it is back at its standing height. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void sleepsAtNightAndStandsUpAfter(GameTestHelper helper) {
		Grazer sheep = spawn(helper, Blocks.STONE, "night");
		float standing = sheep.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isAsleep(sheep), "not asleep at night"))
				.thenExecute(() -> helper.assertTrue(sheep.getBbHeight() < standing, "unexpected sleep height " + sheep.getBbHeight()))
				.thenExecute(() -> sheep.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(sheep.action() == null && sheep.getBbHeight() == standing,
						"not standing again: " + sheep.action() + ", height " + sheep.getBbHeight()))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, CENTRE);
		sheep.automatic(setting);
		return sheep;
	}

	private static boolean isGrazing(Grazer sheep) {
		return sheep.action() != null && sheep.action().name().equals("graze");
	}

	private static boolean isAsleep(Grazer sheep) {
		return sheep.action() != null && sheep.action().name().equals("sleep") && sheep.phase() == Phase.HOLD;
	}
}
