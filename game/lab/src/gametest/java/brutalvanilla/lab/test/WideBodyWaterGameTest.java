package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An animal wider than a block gets into the water on whichever side of it that lies: a path's node covers the blocks
 * its body needs to the east and south of it, so a pool to the west or north has another edge than one opposite.
 */
public final class WideBodyWaterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass is at this height; the pool is 2 deep and level with it. */
	private static final int GRASS_Y = 2;
	private static final BlockPos MIDDLE = new BlockPos(12, GRASS_Y, 12);
	/** The pool begins this many blocks off, ends at this many and reaches so far to both sides. */
	private static final int POOL_FROM = 4, POOL_TO = 11, POOL_SIDE = 6;
	/** Blocks back or aside that a frightened one still goes straight in, and past which it runs over land. */
	private static final double ASIDE = 2;

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void frightenedItRunsIntoWaterToTheNorth(GameTestHelper helper) {
		runsIn(helper, Direction.NORTH);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void frightenedItRunsIntoWaterToTheWest(GameTestHelper helper) {
		runsIn(helper, Direction.WEST);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void frightenedItRunsIntoWaterToTheSouth(GameTestHelper helper) {
		runsIn(helper, Direction.SOUTH);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void frightenedItRunsIntoWaterToTheEast(GameTestHelper helper) {
		runsIn(helper, Direction.EAST);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void byDayItWalksIntoWaterToTheNorth(GameTestHelper helper) {
		walksIn(helper, Direction.NORTH);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void byDayItWalksIntoWaterToTheWest(GameTestHelper helper) {
		walksIn(helper, Direction.WEST);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void byDayItWalksIntoWaterToTheSouth(GameTestHelper helper) {
		walksIn(helper, Direction.SOUTH);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void byDayItWalksIntoWaterToTheEast(GameTestHelper helper) {
		walksIn(helper, Direction.EAST);
	}

	/** From a wolf on its other side it runs straight into the pool, not away over land. */
	private static void runsIn(GameTestHelper helper, Direction side) {
		Grazer hippo = hippoBesideAPool(helper, side);
		Vec3 behind = Vec3.atBottomCenterOf(MIDDLE.above().relative(side.getOpposite(), 2));
		// Not at once: in its first tick it is not on the ground yet, from where alone it finds a way.
		helper.runAfterDelay(5, () -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, behind));
		Vec3 start = helper.relativeVec(hippo.position());
		helper.onEachTick(() -> helper.assertTrue(hippo.isInWater() || along(helper, hippo, side, start) > -ASIDE
				&& Math.abs(along(helper, hippo, side.getClockWise(), start)) < ASIDE, "ran over land: " + state(helper, hippo)));
		helper.succeedWhen(() -> helper.assertTrue(hippo.behaviour().equals("back_to_water")
				&& hippo.reason().contains("hiding in its water"), state(helper, hippo)));
	}

	/** Its day in the water starts with the walk there. */
	private static void walksIn(GameTestHelper helper, Direction side) {
		Grazer hippo = hippoBesideAPool(helper, side);
		Vec3 start = helper.relativeVec(hippo.position());
		helper.succeedWhen(() -> helper.assertTrue(hippo.isInWater() && hippo.behaviour().equals("day_in_water")
				&& along(helper, hippo, side, start) > POOL_FROM, state(helper, hippo)));
	}

	/** Blocks it has gone towards that side. */
	private static double along(GameTestHelper helper, Grazer mob, Direction side, Vec3 start) {
		return helper.relativeVec(mob.position()).subtract(start).dot(Vec3.atLowerCornerOf(side.getUnitVec3i()));
	}

	private static Grazer hippoBesideAPool(GameTestHelper helper, Direction side) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, GRASS_Y - 2, z, Blocks.STONE);
				helper.setBlock(x, GRASS_Y - 1, z, Blocks.STONE);
				helper.setBlock(x, GRASS_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		for (int out = POOL_FROM; out <= POOL_TO; out++) {
			for (int across = -POOL_SIDE; across <= POOL_SIDE; across++) {
				BlockPos top = MIDDLE.relative(side, out).relative(side.getClockWise(), across);
				helper.setBlock(top, Blocks.WATER);
				helper.setBlock(top.below(), Blocks.WATER);
			}
		}
		Grazer hippo = helper.spawnWithNoFreeWill(Species.COMMON_HIPPOPOTAMUS, Vec3.atBottomCenterOf(MIDDLE.above()));
		hippo.automatic("day");
		return hippo;
	}

	private static String state(GameTestHelper helper, Grazer mob) {
		return mob.behaviour() + ": " + mob.reason() + " at " + helper.relativeVec(mob.position());
	}
}
