package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Only an animal that stands off the grass, such as a bird on its roost, walks to grass one block lower (#385); on grass
 * it keeps its height, or every slope would lead it down. {@link FoodAndPlaceGameTest} has the way down from a roost.
 */
public final class WanderGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;

	/** On a 5 by 5 grass plateau one block above more grass, cattle walk about for a minute and never step off. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void cattleStayOnTheirPlateau(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				if (Math.abs(x - 12) <= 2 && Math.abs(z - 12) <= 2) {
					helper.setBlock(x, FLOOR_Y + 1, z, Blocks.GRASS_BLOCK);
				}
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(12.5, 3.0, 12.5));
		cow.automatic("morning");
		double top = cow.getY();
		boolean[] walked = {false};
		helper.onEachTick(() -> {
			walked[0] |= cow.behaviour().equals("wander");
			helper.assertTrue(cow.getY() > top - 0.5, "stepped off after " + cow.tickCount + " ticks: " + cow.reason());
		});
		helper.runAfterDelay(1200, () -> {
			helper.assertTrue(walked[0], "never walked: " + cow.reason());
			helper.succeed();
		});
	}
}
