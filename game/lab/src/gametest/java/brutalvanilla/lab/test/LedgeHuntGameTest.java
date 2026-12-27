package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.DoubleStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A hunter does not trade its health for its prey: it jumps off no ledge that it would not go down without one. */
public final class LedgeHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	/** The first block past the ledge, from which the way round leads down along one side. */
	private static final int EDGE = 7;
	private static final int WAY_WIDTH = 3;
	/** How high the rim is over the pad, too deep to fall from. */
	private static final int RIM = 20;

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 40, skyAccess = true)
	public void staysUpOnSixBlocks(GameTestHelper helper) {
		staysUp(helper, 6);
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 40, skyAccess = true)
	public void staysUpOnEightBlocks(GameTestHelper helper) {
		staysUp(helper, 8);
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 40, skyAccess = true)
	public void staysUpOnTenBlocks(GameTestHelper helper) {
		staysUp(helper, 10);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40, skyAccess = true)
	public void takesTheWayRound(GameTestHelper helper) {
		ledge(helper, 8);
		for (int x = EDGE; x < EDGE + 7; x++) {
			for (int z = 0; z < WAY_WIDTH; z++) {
				for (int y = 1; y < 8 - (x - EDGE); y++) {
					helper.setBlock(x, y + 1, z, Blocks.STONE);
				}
			}
		}
		Grazer prey = prey(helper);
		Grazer wolf = wolf(helper, 8, 12.5);
		helper.onEachTick(() -> assertUnhurt(helper, wolf));
		helper.succeedWhen(() -> helper.assertTrue(prey.getHealth() < prey.getMaxHealth(),
				"not at its prey but at " + helper.relativeVec(wolf.position()) + ": " + wolf.reason()));
	}

	/**
	 * Its prey runs over a rim onto a ledge one block wide, and it strikes at it on the run, each from another distance, as
	 * where it is in its run when it strikes hangs on that.
	 */
	@GameTest(structure = PAD, maxTicks = 20 * SECOND, padding = 40, skyAccess = true)
	public void aStrikeOnTheRunEndsOnTheLedge(GameTestHelper helper) {
		for (int x = -9; x <= EDGE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = 1; y <= (x < EDGE ? RIM : RIM - 2); y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		List<Grazer> prey = new ArrayList<>(), wolves = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			double z = 2.5 + 5 * i;
			Grazer runs = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, new Vec3(1, RIM + 1, z));
			runs.manual();
			prey.add(runs);
			Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, new Vec3(-2 - 1.3 * i, RIM + 1, z));
			wolf.automatic("morning");
			wolf.drives(0.9, 0, false);
			wolves.add(wolf);
			helper.onEachTick(() -> {
				if (runs.isAlive()) {
					double x = Math.min(1 + 0.2 * runs.tickCount, EDGE + 0.5);
					runs.setPos(helper.absoluteVec(new Vec3(x, x < EDGE ? RIM + 1 : RIM - 1, z)));
				}
			});
		}
		helper.onEachTick(() -> wolves.forEach(wolf -> assertUnhurt(helper, wolf)));
		helper.runAfterDelay(15 * SECOND, () -> {
			helper.assertTrue(prey.stream().anyMatch(runs -> runs.getHealth() < runs.getMaxHealth()),
					"none struck: " + wolves.stream().map(Grazer::reason).toList());
			helper.succeed();
		});
	}

	/** Three of them, along the ledge: each hunts, gives the prey up and is still up there, unhurt. */
	private static void staysUp(GameTestHelper helper, int height) {
		ledge(helper, height);
		prey(helper);
		List<Grazer> wolves = DoubleStream.of(6.5, 12.5, 18.5).mapToObj(z -> wolf(helper, height, z)).toList();
		Set<Grazer> hunted = new HashSet<>();
		Set<Grazer> gaveUp = new HashSet<>();
		helper.onEachTick(() -> wolves.forEach(wolf -> {
			assertUnhurt(helper, wolf);
			if (wolf.getTarget() != null) {
				hunted.add(wolf);
			} else if (hunted.contains(wolf)) {
				gaveUp.add(wolf);
			}
		}));
		helper.runAfterDelay(35 * SECOND, () -> {
			helper.assertTrue(gaveUp.size() == wolves.size(), hunted.size() + " hunted, " + gaveUp.size() + " gave up: "
					+ wolves.stream().map(Grazer::reason).toList());
			helper.succeed();
		});
	}

	private static void assertUnhurt(GameTestHelper helper, Grazer wolf) {
		helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(),
				"hurt at " + helper.relativeVec(wolf.position()) + ": " + wolf.reason());
	}

	private static Grazer wolf(GameTestHelper helper, int height, double z) {
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, new Vec3(EDGE - 0.7, height + 1, z));
		wolf.automatic("morning");
		wolf.drives(0.9, 0, false);
		return wolf;
	}

	/** One that stands in sight from up there. */
	private static Grazer prey(GameTestHelper helper) {
		Grazer prey = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, new Vec3(21.5, 2, 12.5));
		prey.manual();
		return prey;
	}

	/** Level ground so many blocks above the rest of the pad, which has a floor. */
	private static void ledge(GameTestHelper helper, int height) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = 1; y <= (x < EDGE ? height : 1); y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
	}
}
