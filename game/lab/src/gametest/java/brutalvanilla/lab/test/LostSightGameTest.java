package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An animal on its way back to its group keeps to it through a dip that hides it (#385, #327): two sheep 22 blocks
 * apart, with a dip four blocks deep between them. The other one stands still.
 */
public final class LostSightGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The height of the ground on both sides of the dip. */
	private static final int RIM = 5;

	/** It loses sight of the other in the dip, and still goes on until it is within its {@code keep_within} (6). */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void itGoesOnThroughADip(GameTestHelper helper) {
		Grazer other = other(helper);
		Grazer sheep = sheep(helper);
		boolean[] hidden = {false};
		helper.onEachTick(() -> hidden[0] |= sheep.behaviour().equals("follow_herd") && !sheep.hasLineOfSight(other));
		helper.succeedWhen(() -> {
			helper.assertTrue(sheep.distanceTo(other) <= 6.5,
					"still " + sheep.distanceTo(other) + " away: " + sheep.behaviour() + ", " + sheep.reason());
			helper.assertTrue(hidden[0], "the dip never hid the other from it");
		});
	}

	/** When the one it goes to is gone, it stops. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void itStopsWhenTheOtherIsGone(GameTestHelper helper) {
		Grazer other = other(helper);
		Grazer sheep = sheep(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sheep.behaviour().equals("follow_herd") && !sheep.hasLineOfSight(other),
						"not on its way in the dip: " + sheep.behaviour() + ", " + sheep.reason()))
				.thenExecute(other::discard)
				.thenIdle(15)
				.thenExecute(() -> helper.assertFalse(sheep.behaviour().equals("follow_herd"),
						"it goes on: " + sheep.reason()))
				.thenSucceed();
	}

	private static Grazer sheep(GameTestHelper helper) {
		Grazer sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, new Vec3(1.5, RIM + 1, 12.5));
		sheep.automatic("morning");
		return sheep;
	}

	private static Grazer other(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			int top = Math.clamp(Math.abs(x - 12) - 1, 1, RIM);
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = 1; y <= top; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		Grazer other = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, new Vec3(23.5, RIM + 1, 12.5));
		other.manual();
		return other;
	}
}
