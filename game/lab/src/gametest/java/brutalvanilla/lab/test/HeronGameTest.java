package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The heron's own plan in its ground routine (#450): it fishes as its only feed, with its belly dry. The pool is one block
 * deep, over its back, with the lab's {@code water_catch} mark on its floor, so it fishes that from the bank; in thinner
 * water it stands as on land. {@link StrikeGameTest} has the fishing itself.
 */
public final class HeronGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int POOL_FROM = 10, POOL_TO = 14;
	private static final Vec3 IN_POOL = new Vec3(12.5, FLOOR_Y, 12.5);
	private static final Vec3 ON_LAND = new Vec3(5.5, FLOOR_Y + 1.0, 12.5);
	private static final Vec3 ON_BANK = new Vec3(9.5, FLOOR_Y + 1.0, 12.5);
	private static final int HILL_X = 8;
	private static final BlockPos ROOST = new BlockPos(18, FLOOR_Y + 2, 12);

	/** Hungry on the bank: it waits over the water, strikes, eats its catch and is fed, all with dry feet. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 32)
	public void fishesFromTheBank(GameTestHelper helper) {
		fishesDry(helper, heron(helper, ON_BANK, "day"));
	}

	/** A young one too, which is a little lower than the water is deep. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 32)
	public void aYoungOneFishesFromTheBank(GameTestHelper helper) {
		Grazer young = heron(helper, ON_BANK, "day");
		young.setForm(LabAnimal.YOUNG);
		fishesDry(helper, young);
	}

	private static void fishesDry(GameTestHelper helper, Grazer heron) {
		helper.onEachTick(() -> helper.assertFalse(heron.isInWater(), "in the water: " + state(heron)));
		feeds(helper, heron);
	}

	/** In water over its back it does not stay to fish: it gets out and fishes from the bank. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32, skyAccess = true)
	public void leavesDeepWaterToFish(GameTestHelper helper) {
		Grazer heron = heron(helper, IN_POOL, "day");
		helper.onEachTick(() -> helper.assertFalse(heron.isInWater() && acts(heron, "strike"), state(heron)));
		feeds(helper, heron);
	}

	/** Wherever it came from, its bill is over the water while it waits and strikes, not over the grass. */
	private static void strikesIntoWater(GameTestHelper helper, Grazer heron) {
		helper.onEachTick(() -> {
			Vec3 ahead = heron.position().add(Vec3.directionFromRotation(0, heron.yBodyRot)).add(0, -0.5, 0);
			helper.assertTrue(!acts(heron, "strike") || !heron.behaviour().equals("feed")
					|| heron.level().getFluidState(BlockPos.containing(ahead)).is(FluidTags.WATER),
					"faces " + heron.yBodyRot + ", away from the water: " + state(heron));
		});
	}

	private static void feeds(GameTestHelper helper, Grazer heron) {
		strikesIntoWater(helper, heron);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "strike") && heron.behaviour().equals("feed"),
						state(heron)))
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "eat_ground"), state(heron)))
				.thenWaitUntil(() -> helper.assertTrue(heron.needs() != null && heron.needs().hunger() < 0.3 && !heron.behaviour().equals("feed"),
						state(heron)))
				.thenSucceed();
	}

	/** Hungry on land: it takes off, flies to the water, lands dry beside it and fishes there. */
	@GameTest(structure = PAD, maxTicks = 2200, padding = 32, skyAccess = true)
	public void fliesToTheWaterToFish(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "day");
		strikesIntoWater(helper, heron);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heron.behaviour().equals("fly_to_water") && !heron.onGround(),
						state(heron)))
				.thenWaitUntil(() -> helper.assertTrue(heron.onGround() && !heron.behaviour().equals("fly_to_water"),
						state(heron)))
				.thenExecute(() -> helper.assertFalse(heron.isInWater(), "landed in the water"))
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "strike"), state(heron)))
				.thenSucceed();
	}

	/** Over a hill two blocks high on its way, of full snow: it crosses it instead of bumping into its top for good. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32, skyAccess = true)
	public void fliesOverAHillOfFullSnow(GameTestHelper helper) {
		fliesOverASnowyHill(helper, Blocks.SNOW_BLOCK.defaultBlockState(), 0);
	}

	/** The same with three layers of snow on the ground and on the hill. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32, skyAccess = true)
	public void fliesOverAHillUnderSnowLayers(GameTestHelper helper) {
		fliesOverASnowyHill(helper, Blocks.DIRT.defaultBlockState(), 3);
	}

	private static void fliesOverASnowyHill(GameTestHelper helper, BlockState hill, int layers) {
		Grazer heron = heron(helper, ON_LAND.add(0, layers == 0 ? 0 : (layers - 1) / 8.0, 0), "day");
		for (int x = 0; x < POOL_FROM; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				int top = FLOOR_Y;
				if (x == HILL_X) {
					helper.setBlock(x, ++top, z, hill);
					helper.setBlock(x, ++top, z, hill);
				}
				if (layers > 0) {
					helper.setBlock(x, top + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
				}
			}
		}
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (heron.tickCount % 10 == 0) {
				trace.add(String.format(Locale.ROOT, "%d %s %s%s", heron.tickCount, helper.relativeVec(heron.position()),
						heron.isNoGravity() ? "aloft " : "", heron.reason()));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(heron.onGround() && !heron.isNoGravity()
				&& helper.relativeVec(heron.position()).x > HILL_X + 1, trace.toString()));
	}

	/** Low walls round it, as the way over them always was. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 48, skyAccess = true)
	public void fliesOutOfALowHollow(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "day");
		hollow(helper, 6);
		landsAtAPool(helper, heron);
	}

	/** Higher than the 8 blocks a short flight tries first: it crosses at the height the ridge asks for. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48, skyAccess = true)
	public void fliesOverARidge(GameTestHelper helper) {
		fliesOverARidge(helper, 12);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void fliesOverAHighRidge(GameTestHelper helper) {
		fliesOverARidge(helper, 30);
	}

	/** On a cliff above the pool. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48, skyAccess = true)
	public void fliesDownFromACliff(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND.add(0, 20, 0), "day");
		for (int x = 0; x < HILL_X; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 20; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		landsAtAPool(helper, heron);
	}

	/** No room to climb in circles: it stays on the ground instead of flying about between the walls. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void staysInANarrowGorge(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "day");
		hollow(helper, 30);
		helper.onEachTick(() -> helper.assertFalse(heron.isNoGravity(), "flies: " + state(heron)));
		helper.runAfterDelay(300, helper::succeed);
	}

	private static void fliesOverARidge(GameTestHelper helper, int height) {
		Walls.open(helper);
		Grazer heron = heron(helper, ON_LAND, "day");
		for (int z = 0; z < PAD_SIZE; z++) {
			for (int y = FLOOR_Y + 1; y <= FLOOR_Y + height; y++) {
				helper.setBlock(HILL_X, y, z, Blocks.STONE);
			}
		}
		landsAtAPool(helper, heron);
	}

	private static void hollow(GameTestHelper helper, int height) {
		for (int x = 0; x <= HILL_X; x++) {
			for (int z = 5; z <= 19; z++) {
				if (x == 0 || x == HILL_X || z == 5 || z == 19) {
					for (int y = FLOOR_Y + 1; y <= FLOOR_Y + height; y++) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
	}

	/** A pool behind a ridge and one farther off with an open way: it takes the open way. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 48, skyAccess = true)
	public void takesTheLowWayToOtherWater(GameTestHelper helper) {
		Walls.open(helper);
		Grazer heron = heron(helper, ON_LAND, "day");
		for (int z = POOL_FROM; z < PAD_SIZE; z++) {
			for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 30; y++) {
				helper.setBlock(HILL_X, y, z, Blocks.STONE);
			}
		}
		for (int x = POOL_FROM; x <= POOL_TO; x++) {
			for (int z = 1; z <= 5; z++) {
				helper.setBlock(x, FLOOR_Y - 1, z, Blocks.WOOL.lightBlue());
				helper.setBlock(x, FLOOR_Y, z, Blocks.WATER);
			}
		}
		helper.succeedWhen(() -> {
			Vec3 at = helper.relativeVec(heron.position());
			helper.assertTrue(heron.onGround() && !heron.isNoGravity() && at.x > HILL_X + 1, at + " " + state(heron));
			helper.assertTrue(at.z < POOL_FROM - 2, "went to the pool behind the ridge: " + at);
		});
	}

	/** It comes down on the far side of the hill, at the water. */
	private static void landsAtAPool(GameTestHelper helper, Grazer heron) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (heron.tickCount % 20 == 0) {
				trace.add(String.format(Locale.ROOT, "%d %s %s%s", heron.tickCount, helper.relativeVec(heron.position()),
						heron.isNoGravity() ? "aloft " : "", heron.reason()));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue((heron.onGround() || heron.isInWater()) && !heron.isNoGravity()
				&& helper.relativeVec(heron.position()).x > HILL_X + 1, trace.toString()));
	}

	/** Fed on land, it does not fly to the water. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void staysOnLandWhenFed(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "idle");
		helper.onEachTick(() -> helper.assertFalse(heron.behaviour().equals("fly_to_water"), state(heron)));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Fed, it stands in thin water as on land: it preens there and is not broken off by the water. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void preensInTheShallows(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "idle");
		// A brook from its source, thinner by a ninth of a block with every block.
		for (int x = 2; x < 10; x++) {
			helper.setBlock(x, FLOOR_Y, 5, x == 2 ? Blocks.WATER : Blocks.AIR);
		}
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					Vec3 brook = helper.absoluteVec(new Vec3(8.5, FLOOR_Y, 5.5));
					heron.cut();
					heron.snapTo(brook.x, brook.y, brook.z);
				})
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "preen") && heron.isInWater(), state(heron)))
				.thenExecuteFor(60, () -> helper.assertTrue(acts(heron, "preen") && heron.isInWater(), state(heron)))
				.thenSucceed();
	}

	/** Tired while it waits for a catch, it leaves the bank for its roost and sleeps there. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void leavesTheWaterForItsRoost(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_BANK, "day");
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				helper.setBlock(ROOST.offset(x, -1, z), Blocks.OAK_LOG);
				helper.setBlock(ROOST.offset(x, 0, z), Blocks.CARPET.purple());
			}
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "strike"), state(heron)))
				.thenExecute(() -> heron.automatic("night"))
				.thenWaitUntil(() -> helper.assertTrue(acts(heron, "sleep"), state(heron)))
				.thenExecute(() -> helper.assertTrue(heron.blockPosition().closerThan(helper.absolutePos(ROOST), 2),
						"sleeps at " + helper.relativeVec(heron.position())))
				.thenSucceed();
	}

	/** Very hungry with a frog beside it: it takes that before it waits for a catch, and eats it. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void takesAFrogBesideIt(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_BANK, "morning");
		Grazer frog = frog(helper, ON_BANK.add(0, 0, 1.2));
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = heron.behaviour() + ": " + heron.reason() + " / frog " + (frog.isAlive() ? "alive" : "dead");
			if (trace.isEmpty() || !trace.getLast().equals(now)) {
				trace.add(now);
			}
		});
		helper.startSequence()
				.thenIdle(5) // both have landed
				.thenExecute(() -> heron.automatic("day"))
				.thenWaitUntil(() -> helper.assertTrue(heron.behaviour().equals("hunt") && acts(heron, "strike"), trace.toString()))
				.thenWaitUntil(() -> helper.assertFalse(frog.isAlive(), trace.toString()))
				.thenWaitUntil(() -> helper.assertTrue(heron.behaviour().equals("hunt") && acts(heron, "eat_ground"), trace.toString()))
				.thenWaitUntil(() -> helper.assertFalse(heron.behaviour().equals("hunt"), trace.toString()))
				.thenExecute(() -> helper.assertTrue(heron.needs().hunger() < 0.5, "still hungry: " + trace.toString()))
				.thenSucceed();
	}

	/** On land too, it takes the frog beside it before it flies to the water. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32, skyAccess = true)
	public void takesAFrogOnLandBeforeItFlies(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_LAND, "day");
		Grazer frog = frog(helper, ON_LAND.add(1.2, 0, 0));
		helper.onEachTick(() -> helper.assertFalse(frog.isAlive() && heron.behaviour().equals("fly_to_water"), state(heron)));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(frog.isAlive(), state(heron)))
				.thenWaitUntil(() -> helper.assertTrue(heron.behaviour().equals("hunt") && acts(heron, "eat_ground"), state(heron)))
				.thenSucceed();
	}

	/** One further off than it can strike does not draw it from its fishing. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void leavesAFrogOutOfItsStrike(GameTestHelper helper) {
		Grazer heron = heron(helper, ON_BANK, "day");
		Grazer frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, ON_BANK.add(0, 0, -3.5));
		frog.manual();
		helper.onEachTick(() -> helper.assertFalse(heron.behaviour().equals("hunt"), state(heron)));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(heron.behaviour().equals("feed") && acts(heron, "strike"), state(heron)))
				.thenExecute(() -> helper.assertTrue(frog.isAlive(), "took the frog"))
				.thenSucceed();
	}

	private static boolean acts(Grazer heron, String clip) {
		return heron.action() != null && heron.action().name().equals(clip);
	}

	private static String state(Grazer heron) {
		return heron.behaviour() + ": " + heron.reason() + ", " + heron.needs();
	}

	/** Every lab animal has the health of a bison; one stab kills a frog. */
	private static Grazer frog(GameTestHelper helper, Vec3 at) {
		Grazer frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, at);
		frog.manual();
		frog.setHealth(1);
		return frog;
	}

	private static Grazer heron(GameTestHelper helper, Vec3 at, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				helper.setBlock(x, FLOOR_Y - 1, z, pool ? Blocks.WOOL.lightBlue() : Blocks.DIRT);
				helper.setBlock(x, FLOOR_Y, z, pool ? Blocks.WATER : Blocks.GRASS_BLOCK);
			}
		}
		Grazer heron = helper.spawnWithNoFreeWill(Species.HERON, at);
		heron.automatic(setting);
		return heron;
	}
}
