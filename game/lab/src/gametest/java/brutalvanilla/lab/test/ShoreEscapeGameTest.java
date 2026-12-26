package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Prey in the water gets ashore from a hunter that takes nothing on land, each on its own plan. */
public final class ShoreEscapeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25;
	/** The first row of the land, which is level with the water, and the height of both. */
	private static final int LAND = 15, TOP = 5;
	/** How far up the bank nothing snatches it from the water. */
	private static final int OUT_OF_REACH = LAND + 3;

	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealGetsAshoreFromAnOrca(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(14.5, TOP, 9.5));
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(3.5, TOP, 6.5));
		getsAshore(helper, seal, orca);
	}

	/** Its refuge is the water, but not from what hunts there. Straight away from the otter is along the bank. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aFrogLeavesTheWaterToAnOtter(GameTestHelper helper) {
		pool(helper);
		LabAnimal frog = animal(helper, Species.COMMON_FROG, new Vec3(12.5, TOP, 13.5));
		LabAnimal otter = animal(helper, Species.EURASIAN_OTTER, new Vec3(4.5, TOP, 13.5));
		getsAshore(helper, frog, otter);
	}

	/** Ashore from the orca it does not wait there for a bear: what comes over the land is its threat then. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealAshoreLeavesItToABear(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(14.5, TOP, 9.5));
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(3.5, TOP, 6.5));
		orca.drives(0.9, 0, false);
		LabAnimal[] bear = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ashore(helper, seal), state(helper, seal)))
				.thenIdle(SECOND)
				.thenExecute(() -> {
					helper.assertTrue(seal.reason().contains("orca"), "not from the orca: " + state(helper, seal));
					bear[0] = animal(helper, Species.POLAR_BEAR, helper.relativeVec(seal.position()).add(-4, 0, 2));
					bear[0].setTarget(seal);
				})
				.thenIdle(2 * SECOND)
				.thenExecute(() -> helper.assertTrue(
						seal.behaviour().equals("flee") && seal.reason().contains("polar_bear"),
						"does not mind the bear: " + state(helper, seal)))
				.thenSucceed();
	}

	/** Bitten where it lies ashore it goes farther up the land, not back in to the orca. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealBittenAshoreGoesFartherUp(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(14.5, TOP, 9.5));
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(3.5, TOP, 6.5));
		orca.drives(0.9, 0, false);
		double[] from = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ashore(helper, seal), state(helper, seal)))
				.thenIdle(SECOND)
				.thenExecute(() -> {
					from[0] = helper.relativeVec(seal.position()).z;
					seal.hurtServer(helper.getLevel(), seal.damageSources().mobAttack(orca), 1);
				})
				.thenIdle(3 * SECOND)
				.thenExecute(() -> helper.assertTrue(helper.relativeVec(seal.position()).z > from[0] + 1,
						"stays, from " + from[0] + ": " + state(helper, seal)))
				.thenSucceed();
	}

	private static boolean ashore(GameTestHelper helper, LabAnimal seal) {
		return seal.onGround() && !seal.isInWater() && helper.relativeVec(seal.position()).z > OUT_OF_REACH;
	}

	private static String state(GameTestHelper helper, LabAnimal animal) {
		return "at " + helper.relativeVec(animal.position()) + ", " + animal.behaviour() + ": " + animal.reason();
	}

	/** It flees, is out of reach within the time and stays there for a while. A bite on the way is fair. */
	private static void getsAshore(GameTestHelper helper, LabAnimal prey, LabAnimal hunter) {
		hunter.drives(0.9, 0, false);
		int[] ashore = {0};
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			fled[0] |= prey.behaviour().equals("flee");
			boolean safe = fled[0] && prey.onGround() && helper.relativeVec(prey.position()).z > OUT_OF_REACH;
			ashore[0] = safe ? ashore[0] + 1 : 0;
		});
		helper.succeedWhen(() -> helper.assertTrue(ashore[0] >= 3 * SECOND && prey.isAlive(),
				"fled " + fled[0] + ", at " + helper.relativeVec(prey.position()) + " with " + prey.getHealth() + ", "
						+ prey.behaviour() + ": " + prey.reason() + " | " + hunter.behaviour() + ": " + hunter.reason()));
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<? extends LabAnimal> species, Vec3 at) {
		LabAnimal animal = helper.spawnWithNoFreeWill(species, at);
		animal.automatic("day");
		animal.drives(0, 0, false);
		return animal;
	}

	private static void pool(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, TOP - 1, PAD_SIZE - 1)) {
			boolean wall = pos.getX() == 0 || pos.getX() == PAD_SIZE - 1 || pos.getZ() == 0;
			helper.setBlock(pos, pos.getY() == 0 || wall || pos.getZ() >= LAND ? Blocks.GRASS_BLOCK : Blocks.WATER);
		}
	}
}
