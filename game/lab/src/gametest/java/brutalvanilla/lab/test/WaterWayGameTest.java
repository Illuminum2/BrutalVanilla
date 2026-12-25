package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A hungry swimmer finds its way round a wall between it and its only food (#385, #448). */
public final class WaterWayGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, POOL_FROM = 5, POOL_TO = 19, TOP = 4, WALL = 12;
	private static final Vec3 START = new Vec3(8.5, TOP, 7.5);

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theSealSwimsRoundAWall(GameTestHelper helper) {
		gapAtTheEnd(helper, Blocks.WOOL.lightBlue());
		eats(helper, Species.GREY_SEAL, "eat_ground");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOtterSwimsRoundAWall(GameTestHelper helper) {
		gapAtTheEnd(helper, Blocks.WOOL.lightBlue());
		// At its cruise the way takes longer than its breath, and the wall rises above the water.
		eats(helper, Species.EURASIAN_OTTER, "eat_ground", START, true);
	}

	/** The wall is open only at the surface, and the food at the floor behind it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theTurtleSwimsOverAWall(GameTestHelper helper) {
		pool(helper, Blocks.WOOL.lime());
		for (int z = POOL_FROM; z <= POOL_TO; z++) {
			for (int y = 1; y < TOP; y++) {
				helper.setBlock(WALL, y, z, Blocks.STONE);
			}
		}
		eats(helper, Species.GREEN_SEA_TURTLE, "graze");
	}

	/** Its side is 5 cm behind the end of the wall, which it would only scrape along for good. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theSharkGetsClearOfACorner(GameTestHelper helper) {
		pool(helper, Blocks.WOOL.lightBlue());
		for (int z = POOL_FROM; z < 8; z++) {
			for (int y = 1; y <= TOP; y++) {
				helper.setBlock(WALL, y, z, Blocks.STONE);
			}
		}
		eats(helper, Species.GREAT_WHITE_SHARK, "attack", new Vec3(8.5, 2.25, 8.4));
	}

	/** Over the wall is water one block deep, less than it floats in: it swims round by the gap at the wall's end. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theSharkSwimsRoundAShelf(GameTestHelper helper) {
		gapAtTheEnd(helper, Blocks.WOOL.lightBlue());
		for (int z = POOL_FROM; z <= POOL_TO; z++) {
			if (helper.getBlockState(new BlockPos(WALL, TOP, z)).is(Blocks.STONE)) {
				helper.setBlock(WALL, TOP, z, Blocks.WATER);
				helper.setBlock(WALL, TOP + 1, z, Blocks.AIR);
				helper.setBlock(WALL, TOP + 2, z, Blocks.AIR);
			}
		}
		eats(helper, Species.GREAT_WHITE_SHARK, "attack");
	}

	private static void eats(GameTestHelper helper, EntityType<Grazer> species, String clip) {
		eats(helper, species, clip, START);
	}

	private static void eats(GameTestHelper helper, EntityType<Grazer> species, String clip, Vec3 start) {
		eats(helper, species, clip, start, false);
	}

	private static void eats(GameTestHelper helper, EntityType<Grazer> species, String clip, Vec3 start, boolean breathes) {
		Grazer swimmer = helper.spawnWithNoFreeWill(species, start);
		swimmer.automatic("day");
		var seen = new LinkedHashSet<String>();
		boolean[] there = {false};
		helper.onEachTick(() -> {
			seen.add(swimmer.behaviour() + ": " + swimmer.reason());
			there[0] |= swimmer.action() != null && swimmer.action().name().equals(clip);
			// Wandering or up for air, it may come past the wall by chance.
			helper.assertTrue(there[0] || !swimmer.behaviour().equals("wander")
							&& (breathes || !swimmer.behaviour().equals("surface")),
					"gave its way up at " + helper.relativeVec(swimmer.position()) + ": " + seen);
		});
		helper.succeedWhen(() -> helper.assertTrue(swimmer.action() != null && swimmer.action().name().equals(clip)
				&& helper.relativeVec(swimmer.position()).x > WALL + 1,
				"does not eat, at " + helper.relativeVec(swimmer.position()) + ": " + seen));
	}

	private static void gapAtTheEnd(GameTestHelper helper, Block food) {
		pool(helper, food);
		for (int z = POOL_FROM; z <= POOL_TO - 3; z++) {
			for (int y = 1; y <= TOP + 2; y++) {
				helper.setBlock(WALL, y, z, Blocks.STONE);
			}
		}
	}

	/** 4 deep, with this food's mark on the floor of its far corner. */
	private static void pool(GameTestHelper helper, Block food) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				helper.setBlock(x, 0, z, pool && x > POOL_TO - 4 && z < POOL_FROM + 4 ? food : Blocks.DIRT);
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}
}
