package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Swimmers on their way back into water that is narrow or runs out beside them (#385, #448). */
public final class BackToTheWaterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;

	/** A stream's last, shallow end lies at the height of its feet: with its side in it, it goes on until it is in. */
	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 32)
	public void aPlatypusWadesIntoTheEndOfAStream(GameTestHelper helper) {
		ground(helper);
		for (int x = 2; x <= 22; x++) {
			for (int y = 2; y <= 4; y++) {
				helper.setBlock(x, y, 11, Blocks.STONE);
				helper.setBlock(x, y, 13, Blocks.STONE);
			}
		}
		helper.setBlock(3, 2, 12, Blocks.STONE);
		// It runs on for seven blocks, to x = 11.
		helper.setBlock(4, 2, 12, Blocks.WATER);
		helper.startSequence()
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					Grazer mob = helper.spawnWithNoFreeWill(Species.PLATYPUS, new Vec3(14.5, 2, 12.5));
					mob.automatic("day");
					helper.succeedWhen(() -> helper.assertTrue(
							mob.level().getFluidState(mob.blockPosition()).is(FluidTags.WATER),
							"at " + helper.relativeVec(mob.position()) + ", " + mob.behaviour() + ": " + mob.reason()));
				});
	}

	/** It is wider than the stream and lies across it: it looks for other water instead of staying there for good. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void aCrocodileLeavesAStreamTooNarrowForIt(GameTestHelper helper) {
		ground(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 12, 24, 1, 12)) {
			helper.setBlock(pos, Blocks.WATER);
		}
		Grazer mob = helper.spawnWithNoFreeWill(Species.CROCODILE, new Vec3(12.5, 2, 15.5));
		mob.automatic("day");
		Vec3[] lay = {null};
		helper.succeedWhen(() -> {
			Vec3 at = helper.relativeVec(mob.position());
			if (lay[0] == null && Math.abs(at.z - 12.5) < 0.5) {
				lay[0] = at;
			}
			helper.assertTrue(lay[0] != null && lay[0].distanceTo(at) > 3,
					"at " + at + ", over the stream at " + lay[0] + ", " + mob.behaviour() + ": " + mob.reason());
		});
	}

	private static void ground(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 24, 1, 24)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
		}
	}
}
