package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Tied to a post, an animal that flees runs from the threat, within the 5 blocks round its post that the game leaves a tied
 * animal (#385); before, it ran on the spot.
 */
public final class TiedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final BlockPos POST = new BlockPos(12, 2, 10);
	/** 2.5 blocks from the post, the wolf 5 blocks from it on the post's side. */
	private static final Vec3 START = new Vec3(12.5, 2.0, 13.0);
	private static final Vec3 WOLF = new Vec3(14.5, 2.0, 8.5);

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aTiedSheepRunsFromAWolf(GameTestHelper helper) {
		runs(helper, Species.DOMESTIC_SHEEP);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aTiedRedDeerRunsFromAWolf(GameTestHelper helper) {
		runs(helper, Species.RED_DEER);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aTiedHorseRunsFromAWolf(GameTestHelper helper) {
		runs(helper, Species.HORSE);
	}

	private static void runs(GameTestHelper helper, EntityType<Grazer> species) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		helper.setBlock(POST, Blocks.OAK_FENCE);
		Grazer animal = helper.spawnWithNoFreeWill(species, START);
		animal.automatic("day");
		var knot = LeashFenceKnotEntity.getOrCreateKnot(helper.getLevel(), helper.absolutePos(POST));
		animal.setLeashedTo(knot, true);
		helper.runAfterDelay(40, () -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF));
		Vec3 start = animal.position();
		boolean[] fled = {false};
		double[] went = {0};
		helper.onEachTick(() -> {
			fled[0] |= animal.flight() != null;
			went[0] = Math.max(went[0], animal.position().subtract(start).horizontalDistance());
			helper.assertTrue(animal.isLeashed(), "its lead broke");
		});
		helper.succeedWhen(() -> helper.assertTrue(fled[0] && went[0] > 1.5, (fled[0] ? "fled, " : "did not flee, ")
				+ went[0] + " from where it stood: " + animal.behaviour() + ", " + animal.reason()));
	}
}
