package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A wide animal on a path round the end of a trench does not cut the corner and fall in (#385). */
public final class WideCornerGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GRASS_Y = 6;

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aRhinoTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.WHITE_RHINOCEROS);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aCrocodileTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.CROCODILE);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 16)
	public void aWalrusTurnsBeyondTheCorner(GameTestHelper helper) {
		walksRound(helper, Species.WALRUS);
	}

	private static void walksRound(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean trench = x >= 11 && x <= 12 && z < 15;
				for (int y = 0; y <= GRASS_Y; y++) {
					helper.setBlock(x, y, z, trench && y > 0 ? Blocks.AIR : y == GRASS_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, new Vec3(6.5, GRASS_Y + 1, 11.5));
		animal.manual();
		Vec3 to = helper.absoluteVec(new Vec3(18.5, GRASS_Y + 1, 11.5));
		helper.onEachTick(() -> helper.assertTrue(helper.relativeVec(animal.position()).y > GRASS_Y,
				"fell in at " + helper.relativeVec(animal.position())));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(
						animal.getNavigation().moveTo(to.x, to.y, to.z, animal.speedModifier(3)), "no way"))
				.thenWaitUntil(() -> helper.assertTrue(animal.distanceToSqr(to) < 6,
						"not there: " + helper.relativeVec(animal.position())))
				.thenSucceed();
	}
}
