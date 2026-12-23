package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Animals walk round powder snow, which they would sink into and freeze in (#385). */
public final class PowderSnowGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSheepWalksRoundPowderSnow(GameTestHelper helper) {
		walksRound(helper, Species.DOMESTIC_SHEEP);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aBearWalksRoundPowderSnow(GameTestHelper helper) {
		walksRound(helper, Species.BEAR);
	}

	/** A band of it lies across the pad but for a gap at one end, level with the grass: the way beyond leads through the gap. */
	private static void walksRound(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean snow = x >= 11 && x <= 13 && z < 19;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, snow ? Blocks.POWDER_SNOW : Blocks.STONE);
				helper.setBlock(x, 2, z, snow ? Blocks.POWDER_SNOW : Blocks.GRASS_BLOCK);
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, new Vec3(7.5, 3, 12.5));
		animal.manual();
		Vec3 to = helper.absoluteVec(new Vec3(17.5, 3, 12.5));
		helper.onEachTick(() -> helper.assertTrue(animal.getTicksFrozen() == 0,
				"in the powder snow at " + helper.relativeVec(animal.position())));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(animal.getNavigation().moveTo(to.x, to.y, to.z, 1), "no way"))
				.thenWaitUntil(() -> helper.assertTrue(animal.distanceToSqr(to) < 4,
						"not there: " + helper.relativeVec(animal.position())))
				.thenSucceed();
	}
}
