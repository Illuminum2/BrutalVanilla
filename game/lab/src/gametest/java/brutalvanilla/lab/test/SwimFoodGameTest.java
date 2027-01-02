package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The registered swimmers (#448) go to their own food and eat it: wool on the pool's floor marks the water above it
 * ({@link Marks}). The food lies in a corner, away from where they start.
 */
public final class SwimFoodGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	/** The pool: 13 by 13 blocks, 2 deep, as the deepest a lab scene can have. */
	private static final int POOL_FROM = 6, POOL_TO = 18, POOL_DEPTH = 2;
	/** The food: from here to the pool's far corner. */
	private static final int FOOD_FROM = 15;
	/** Ticks of a meal after which its body has come to rest at the bed. */
	private static final int SETTLED = 40;
	/** Blocks over the bed its mouth may stay: the game drops a motion under 0.003, so it stops a little over its aim. */
	private static final double STOPS_SHORT = 0.003;
	private static final Vec3 START = new Vec3(8.5, FLOOR_Y, 8.5);

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreenSeaTurtleGrazesSeagrass(GameTestHelper helper) {
		eats(helper, Species.GREEN_SEA_TURTLE, Blocks.WOOL.lime(), "seagrass", "graze");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreySealFishes(GameTestHelper helper) {
		eats(helper, Species.GREY_SEAL, Blocks.WOOL.lightBlue(), "water_catch", "eat_ground");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOtterFishes(GameTestHelper helper) {
		eats(helper, Species.EURASIAN_OTTER, Blocks.WOOL.lightBlue(), "water_catch", "eat_ground");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void thePlatypusEatsInsects(GameTestHelper helper) {
		eats(helper, Species.PLATYPUS, Blocks.WOOL.black(), "insects", "graze");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theWalrusEatsShellfish(GameTestHelper helper) {
		eats(helper, Species.WALRUS, Blocks.WOOL.magenta(), "shellfish", "eat_ground");
	}

	/** A young one is smaller, so its mouth reaches less far down. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theYoungPlatypusFeedsOffTheBed(GameTestHelper helper) {
		eats(helper, Species.PLATYPUS, "young", Blocks.WOOL.black(), "insects", "graze");
	}

	/** At the game's minimum scale a hatchling's beak reaches less than 0.003 blocks below its feet. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theYoungGreenSeaTurtleFeedsOffTheBed(GameTestHelper helper) {
		eats(helper, Species.GREEN_SEA_TURTLE, "young", Blocks.WOOL.lime(), "seagrass", "graze");
	}

	/** Food of another kind is not eaten: the turtle takes seagrass only. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void theGreenSeaTurtleLeavesShellfish(GameTestHelper helper) {
		pool(helper, Blocks.WOOL.magenta());
		Grazer turtle = helper.spawnWithNoFreeWill(Species.GREEN_SEA_TURTLE, START);
		turtle.automatic("day");
		helper.onEachTick(() -> helper.assertTrue(turtle.action() == null, "eats shellfish: " + turtle.reason()));
		helper.runAfterDelay(600, helper::succeed);
	}

	private static void eats(GameTestHelper helper, EntityType<Grazer> species, Block floor, String food, String clip) {
		eats(helper, species, AnimatedMob.MAIN, floor, food, clip);
	}

	/** It goes to the marked food and eats with its mouth at the bed: at most 2 pixels in it, and not above. */
	private static void eats(GameTestHelper helper, EntityType<Grazer> species, String form, Block floor, String food,
			String clip) {
		pool(helper, floor);
		BlockPos over = helper.absolutePos(new BlockPos(FOOD_FROM + 1, FLOOR_Y - POOL_DEPTH + 1, FOOD_FROM + 1));
		helper.assertTrue(Marks.SITE.food(helper.getLevel(), over).equals(Set.of(food)), "marked food is "
				+ Marks.SITE.food(helper.getLevel(), over));
		Grazer swimmer = helper.spawnWithNoFreeWill(species, START);
		swimmer.setForm(form);
		swimmer.automatic("day");
		double bed = helper.absoluteVec(new Vec3(0, FLOOR_Y - POOL_DEPTH + 1, 0)).y;
		int[] eating = {0};
		String[] lastMeal = {"never ate " + food};
		helper.succeedWhen(() -> {
			helper.assertTrue(swimmer.action() != null && swimmer.action().name().equals(clip),
					lastMeal[0] + ", now " + swimmer.behaviour() + ", " + swimmer.reason() + " at " + swimmer.position());
			helper.assertTrue(swimmer.isInWater() && Marks.SITE.food(helper.getLevel(), swimmer.blockPosition())
					.contains(food), "eats away from its food at " + swimmer.position());
			double mouth = swimmer.getY() - swimmer.shape().grub() * swimmer.getBbWidth() / swimmer.shape().side() - bed;
			lastMeal[0] = "ate " + food + " for " + ++eating[0] + " ticks, mouth " + mouth + " blocks above the bed";
			helper.assertTrue(eating[0] > SETTLED, "just began");
			helper.assertTrue(mouth <= STOPS_SHORT && mouth >= -2 / 16.0, lastMeal[0]);
		});
	}

	private static void pool(GameTestHelper helper, Block food) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : y == FLOOR_Y ? Blocks.GRASS_BLOCK : Blocks.DIRT);
				}
				helper.setBlock(x, FLOOR_Y - POOL_DEPTH, z,
						pool && x >= FOOD_FROM && z >= FOOD_FROM ? food : Blocks.DIRT);
			}
		}
	}
}
