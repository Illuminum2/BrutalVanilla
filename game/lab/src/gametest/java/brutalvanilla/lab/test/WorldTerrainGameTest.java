package brutalvanilla.lab.test;

import brutalvanilla.kit.WorldTerrain;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** What an animal reads of the terrain is what lies there, at once after a block has changed. */
public final class WorldTerrainGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SIDE = 12, READS = 400_000;
	private static final Block[] BLOCKS = {Blocks.STONE, Blocks.OAK_LEAVES, Blocks.SHORT_GRASS, Blocks.OAK_FENCE, Blocks.AIR,
			Blocks.STONE_SLAB};

	@GameTest(structure = PAD)
	public void readsWhatLiesThere(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WorldTerrain terrain = WorldTerrain.of(level);
		Random random = new Random(1);
		for (int i = 0; i < 1500; i++) {
			BlockPos at = helper.absolutePos(new BlockPos(random.nextInt(SIDE), 1 + random.nextInt(SIDE), random.nextInt(SIDE)));
			level.setBlock(at, BLOCKS[random.nextInt(BLOCKS.length)].defaultBlockState(), Block.UPDATE_CLIENTS);
			boolean stops = !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
			helper.assertTrue(terrain.at(at.getX(), at.getY(), at.getZ()) == (stops ? Stuff.SOLID : Stuff.OPEN),
					"wrong at " + level.getBlockState(at));
			helper.assertTrue(terrain.top(at.getX(), at.getZ())
					== level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), "wrong height");
		}
		BlockPos from = helper.absolutePos(BlockPos.ZERO);
		int[] places = random.ints(3 * 4096, 0, SIDE).toArray();
		for (int round = 0; round < 4; round++) {
			int solid = 0;
			long start = System.nanoTime();
			for (int i = 0; i < READS; i++) {
				int p = i % 4096 * 3;
				solid += terrain.solid(from.getX() + places[p], from.getY() + places[p + 1], from.getZ() + places[p + 2]) ? 1 : 0;
			}
			long mid = System.nanoTime();
			for (int i = 0; i < READS; i++) {
				int p = i % 4096 * 3;
				solid += terrain.top(from.getX() + places[p], from.getZ() + places[p + 2]) & 1;
			}
			System.out.printf("Terrain: %.1f ns a block, %.1f ns a height (%d)%n", (mid - start) / (double) READS,
					(System.nanoTime() - mid) / (double) READS, solid);
		}
		helper.succeed();
	}
}
