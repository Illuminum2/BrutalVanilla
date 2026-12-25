package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.function.IntFunction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Animals walk up a slope under snow of changing depth, and a wide one up a grown slope from any side (#385). */
public final class SlopeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The snow on each block of a step of the slope. From its deep snow to the thin snow of the next step it is 0.75 up. */
	private static final int[] LAYERS = {3, 3, 5};
	private static final float SPEED = 1.5F;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aWolfWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, Species.GREY_WOLF, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBeaverWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, Species.EURASIAN_BEAVER, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpGrassEastward(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.EAST, SlopeGameTest::grass);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpGrassWestward(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.WEST, SlopeGameTest::grass);
	}

	/** At full gallop from level ground over the edge of a slope of three down in two: it slows and lands unhurt. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aZebraGallopsDownASlopeUnhurt(GameTestHelper helper) {
		for (int x = -8; x < 26; x++) {
			for (int z = 9; z < 16; z++) {
				for (int y = 0; y <= down(x); y++) {
					helper.setBlock(x, y, z, Blocks.GRASS_BLOCK);
				}
			}
		}
		LabAnimal zebra = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, new Vec3(-7, down(-7) + 1, 12.5));
		zebra.manual();
		Vec3 foot = helper.absoluteVec(new Vec3(32.5, 2, 12.5));
		double[] deepest = new double[1];
		helper.onEachTick(() -> {
			zebra.getMoveControl().setWantedPosition(foot.x, foot.y, foot.z, zebra.speedModifier(10));
			deepest[0] = Math.max(deepest[0], zebra.fallDistance);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.relativeVec(zebra.position()).x > 24, "got only to " + helper.relativeVec(zebra.position()));
			helper.assertTrue(zebra.getHealth() == zebra.getMaxHealth(), "hurt by a fall of " + deepest[0]);
		});
	}

	private static int down(int x) {
		return 24 - 3 * Math.clamp(x, 0, 15) / 2;
	}

	private static BlockState snow(int step) {
		return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, LAYERS[step]);
	}

	private static BlockState grass(int step) {
		return Blocks.SHORT_GRASS.defaultBlockState();
	}

	/** @param cover what lies on each block of a step, counted from its lower end */
	private static void walksUp(GameTestHelper helper, EntityType<? extends LabAnimal> species, Direction up,
			IntFunction<BlockState> cover) {
		for (int along = 0; along < PAD_SIZE; along++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				int x = up == Direction.EAST ? along : PAD_SIZE - 1 - along;
				for (int y = 0; y <= ground(along); y++) {
					helper.setBlock(x, y, z, Blocks.GRASS_BLOCK);
				}
				helper.setBlock(x, ground(along) + 1, z, cover.apply(along % LAYERS.length));
			}
		}
		LabAnimal mob = helper.spawnWithNoFreeWill(species, on(4, up));
		mob.manual();
		Vec3 top = helper.absoluteVec(on(19, up));
		helper.onEachTick(() -> {
			if (mob.getNavigation().isDone()) {
				mob.getNavigation().moveTo(top.x, top.y, top.z, mob.speedModifier(SPEED));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(mob.position().distanceTo(top) < 2.5,
				"got only to " + helper.relativeVec(mob.position())));
	}

	private static Vec3 on(int along, Direction up) {
		double x = along + 0.5;
		return new Vec3(up == Direction.EAST ? x : PAD_SIZE - x, ground(along) + 1.25, 12.5);
	}

	private static int ground(int along) {
		return 1 + along / LAYERS.length;
	}
}
