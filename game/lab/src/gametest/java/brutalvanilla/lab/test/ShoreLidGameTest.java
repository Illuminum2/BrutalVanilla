package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Food in the shallows under ice is none for an animal that floats or wades there: it neither goes in under the ice nor
 * swims against its edge, and eats what lies in open water farther off.
 */
public final class ShoreLidGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25;
	/** The bed of the shallows, one block of water over it, and the ice on that, level with the bank. */
	private static final int BED = 1, WATER = 2, ICE = 3;
	/** Under the ice the food lies from x = 5 to 11, with a hole of two blocks at its side; in open water from 19 on. */
	private static final int ICE_FROM = 5, ICE_TO = 11, HOLE_X = 7, HOLE_Z = 14, OPEN_FROM = 19, OPEN_TO = 22;

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aGullOnTheIceLeavesTheShellfishUnderIt(GameTestHelper helper) {
		eatsInTheOpen(helper, Species.EUROPEAN_HERRING_GULL, Blocks.WOOL.magenta(), new Vec3(8.5, ICE + 1, 10.5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aGullInTheHoleComesOutOfIt(GameTestHelper helper) {
		eatsInTheOpen(helper, Species.EUROPEAN_HERRING_GULL, Blocks.WOOL.magenta(), new Vec3(8, WATER + 0.7, 14.5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aGullBesideTheHoleDoesNotGoIn(GameTestHelper helper) {
		eatsInTheOpen(helper, Species.EUROPEAN_HERRING_GULL, Blocks.WOOL.magenta(), new Vec3(8.5, ICE + 1, 16.5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aCapybaraLeavesThePlantsUnderTheIce(GameTestHelper helper) {
		eatsInTheOpen(helper, Species.CAPYBARA, Blocks.WOOL.green(), new Vec3(8.5, ICE + 1, 17.5));
	}

	private static void eatsInTheOpen(GameTestHelper helper, EntityType<Grazer> species, Block food, Vec3 at) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean hole = z == HOLE_Z && (x == HOLE_X || x == HOLE_X + 1);
				boolean ice = !hole && x >= ICE_FROM && x <= ICE_TO && z >= 5 && z < HOLE_Z;
				boolean open = x >= OPEN_FROM && x <= OPEN_TO && z >= 8 && z <= 16;
				boolean water = hole || ice || open;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, BED, z, ice || open ? food : Blocks.STONE);
				helper.setBlock(x, WATER, z, water ? Blocks.WATER : Blocks.STONE);
				helper.setBlock(x, ICE, z, ice ? Blocks.ICE : water ? Blocks.AIR : Blocks.STONE);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(species, at);
		mob.automatic("day");
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (mob.tickCount % SECOND == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.behaviour() + ", " + mob.reason());
			}
			helper.assertTrue(!mob.level().getBlockState(BlockPos.containing(mob.getEyePosition()).above()).is(Blocks.ICE)
					|| !mob.isInWater(), "went under the ice: " + trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(
				mob.needs().hunger() < 0.3 && helper.relativeVec(mob.position()).x > OPEN_FROM - 2,
				"has not eaten in the open, hunger " + mob.needs().hunger() + ": " + trace));
	}
}
