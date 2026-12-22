package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * An animal whose plan has {@code cross_water} swims a channel to the food on its far bank and walks out; one without
 * it stays on its side; one put in the middle of a pool swims to land (#375). The channel runs across the whole pad, so
 * there is no way round it. A hippo frightened on land runs for the water and stays in it ({@code back_to_water}).
 */
public final class CrossWaterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass is the pad's block at this height, a stone under it; the channel is 6 wide and 2 deep, level with it. */
	private static final int GRASS_Y = 2;
	private static final int CHANNEL_FROM = 12, CHANNEL_TO = 17;
	private static final Block FRUIT = Blocks.CARPET.red();
	private static final Block BROWSE = Blocks.CARPET.green();

	/** The bear is hungry for fruit that lies across the channel: it swims there and eats it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void bearSwimsAChannelToItsFruitAndEats(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, 8.5, FRUIT);
		int[] swum = {0};
		String[] gaits = {""};
		helper.onEachTick(() -> {
			Vec3 at = helper.relativeVec(bear.position());
			if (bear.isInWater() && at.x > CHANNEL_FROM + 1 && at.x < CHANNEL_TO) {
				swum[0]++;
				gaits[0] = bear.gait() + "/" + bear.behaviour();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.action() != null && bear.action().name().equals("eat_ground")
						&& bear.phase() == Phase.HOLD, "not eating after " + bear.tickCount + ": " + bear.reason()
						+ " at " + helper.relativeVec(bear.position())))
				.thenExecute(() -> {
					helper.assertTrue(helper.relativeVec(bear.position()).x > CHANNEL_TO + 1 && !bear.isInWater(),
							"ate on the wrong side: " + helper.relativeVec(bear.position()));
					helper.assertTrue(swum[0] > 20, "barely swam: " + swum[0] + " ticks");
					helper.assertTrue(gaits[0].equals("swim/cross"), "in the water it showed " + gaits[0]);
				})
				.thenSucceed();
	}

	/** In the middle of a pool with no walk, it swims to the nearest land instead of standing there. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void bearInTheMiddleOfAPoolGetsOut(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, 2.5, Blocks.AIR);
		for (int x = 8; x <= 16; x++) {
			for (int z = 8; z <= 16; z++) {
				water(helper, x, z);
			}
		}
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, GRASS_Y + 0.5, 12.5));
		bear.snapTo(middle.x, middle.y, middle.z);
		boolean[] swum = {false};
		helper.onEachTick(() -> swum[0] |= bear.isInWater() && bear.gait().equals("swim"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!bear.isInWater() && bear.onGround(), "still in the water after "
						+ bear.tickCount + ": " + bear.reason() + " at " + helper.relativeVec(bear.position())))
				.thenExecute(() -> {
					helper.assertTrue(swum[0], "never swam");
					Vec3 at = helper.relativeVec(bear.position());
					helper.assertTrue(at.x < 9 || at.x > 16 || at.z < 9 || at.z > 16, "on the pool's floor: " + at);
				})
				.thenSucceed();
	}

	/** Without cross_water the giraffe stays on its side of the channel, hungry for browse across it. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void giraffeDoesNotEnterTheChannel(GameTestHelper helper) {
		Grazer giraffe = spawn(helper, Species.RETICULATED_GIRAFFE, 8.5, BROWSE);
		helper.onEachTick(() -> {
			helper.assertFalse(giraffe.isInWater(), "entered the water at " + helper.relativeVec(giraffe.position())
					+ ": " + giraffe.reason());
			helper.assertTrue(helper.relativeVec(giraffe.position()).x < CHANNEL_FROM, "crossed: " + giraffe.reason());
		});
		helper.runAfterDelay(900, helper::succeed);
	}

	/**
	 * A wolf right beside the hippo frightens it past its {@code fear_above} of 0.7: on land it runs into the channel, not
	 * away from the wolf, and stays in the water there for at least its shortest {@code stay}, less a little.
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void hippoFrightenedOnLandRunsIntoTheWater(GameTestHelper helper) {
		Grazer hippo = spawn(helper, Species.COMMON_HIPPOPOTAMUS, 8.5, Blocks.AIR);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(6.5, GRASS_Y + 1, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hiding(hippo), "not in the water after " + hippo.tickCount + ": "
						+ hippo.behaviour() + ", " + hippo.reason() + " at " + helper.relativeVec(hippo.position())))
				.thenExecuteFor(200, () -> {
					helper.assertTrue(hiding(hippo), "left the water: " + hippo.behaviour() + ", " + hippo.reason());
					// Afloat it bobs at the surface, so the game's isInWater flickers; its refuge holds by the water under it.
					Vec3 at = helper.relativeVec(hippo.position());
					helper.assertTrue(at.x > CHANNEL_FROM && at.x < CHANNEL_TO + 1, "out of the channel at " + at);
				})
				.thenSucceed();
	}

	private static boolean hiding(Grazer animal) {
		return animal.behaviour().equals("back_to_water") && animal.reason().contains("hiding in its water");
	}

	private static void water(GameTestHelper helper, int x, int z) {
		helper.setBlock(x, GRASS_Y, z, Blocks.WATER);
		helper.setBlock(x, GRASS_Y - 1, z, Blocks.WATER);
		helper.setBlock(x, GRASS_Y - 2, z, Blocks.STONE);
	}

	/** Grass over stone, the channel across it, the hungry animal at {@code x} and food in a patch beyond the channel. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, double x, Block food) {
		for (int px = 0; px < PAD_SIZE; px++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(px, GRASS_Y - 1, z, Blocks.STONE);
				helper.setBlock(px, GRASS_Y, z, Blocks.GRASS_BLOCK);
				if (px >= CHANNEL_FROM && px <= CHANNEL_TO) {
					water(helper, px, z);
				}
			}
		}
		for (int px = 19; px <= 21; px++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(px, GRASS_Y + 1, z, food);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, GRASS_Y + 1, 12.5));
		mob.automatic("day");
		return mob;
	}
}
