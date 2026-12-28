package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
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

	/** Driven into the water by a bear it minds the orca that bites it there. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealDrivenInMindsAnOrcasBite(GameTestHelper helper) {
		LabAnimal seal = drivenIn(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wellIn(helper, seal), state(helper, seal)))
				.thenExecute(() -> seal.hurtServer(helper.getLevel(), seal.damageSources().mobAttack(
						animal(helper, Species.ORCA, new Vec3(3.5, TOP - 2, 3.5))), 1))
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(fleesFrom(seal, "orca"), "not from the orca: " + state(helper, seal)))
				.thenSucceed();
	}

	/** Nor does it take a bite: one much nearer than the bear is enough, and it does not turn back and forth. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealDrivenInMindsAnOrcaBesideIt(GameTestHelper helper) {
		LabAnimal seal = drivenIn(helper);
		List<String> reasons = new ArrayList<>();
		helper.onEachTick(() -> {
			if (reasons.isEmpty() || !reasons.getLast().equals(seal.reason())) {
				reasons.add(seal.reason());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wellIn(helper, seal), state(helper, seal)))
				.thenExecute(() -> {
					reasons.clear();
					heldOrca(helper, helper.relativeVec(seal.position()).add(-2.5, 0, 0));
				})
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(fleesFrom(seal, "orca"), "not from the orca: " + reasons))
				.thenIdle(4 * SECOND)
				.thenExecute(() -> helper.assertTrue(reasons.stream().filter(r -> r.contains("polar_bear")).count() <= 1,
						"turns back and forth: " + reasons))
				.thenSucceed();
	}

	/** Another flees the orca, which a wall hides from the one ashore: that one goes up the land, not in to the orca. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealFleeingWithItsGroupStaysOutOfTheOrcasWater(GameTestHelper helper) {
		pool(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, LAND - 2, 10, TOP + 4, LAND - 2)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(4.5, TOP, LAND + 3.5));
		LabAnimal other = animal(helper, Species.GREY_SEAL, new Vec3(16.5, TOP - 1, 10.5));
		heldOrca(helper, new Vec3(12.5, TOP - 2, 7.5));
		boolean[] fled = {false};
		helper.onEachTick(() -> {
			fled[0] |= seal.behaviour().equals("flee");
			helper.assertFalse(seal.reason().contains("orca"), "senses the orca itself: " + state(helper, seal));
			helper.assertFalse(fled[0] && seal.isInWater(), "went in: " + state(helper, seal));
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fled[0], state(helper, seal) + " | " + state(helper, other)))
				.thenIdle(5 * SECOND)
				.thenSucceed();
	}

	/** Bitten by an orca and fenced in on the bank it has nowhere to go, and does not look for a way on every think. */
	@GameTest(structure = PAD, maxTicks = 30 * SECOND, padding = 64)
	public void aSealWithNoWayInlandAsksOnlyNowAndThen(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(12.5, TOP, LAND + 2.5));
		for (BlockPos pos : BlockPos.betweenClosed(10, TOP, LAND, 14, TOP, LAND + 4)) {
			if (pos.getX() == 10 || pos.getX() == 14 || pos.getZ() == LAND || pos.getZ() == LAND + 4) {
				helper.setBlock(pos, Blocks.OAK_FENCE);
			}
		}
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(12.5, TOP - 1, 4.5));
		seal.hurtServer(helper.getLevel(), seal.damageSources().mobAttack(orca), 1);
		int seconds = 6;
		int[] before = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fleesFrom(seal, "orca"), state(helper, seal)))
				.thenExecute(() -> before[0] = PathCount.of(seal))
				.thenIdle(seconds * SECOND)
				.thenExecute(() -> {
					int asked = PathCount.of(seal) - before[0];
					helper.assertTrue(asked > 0 && asked <= seconds + 1,
							asked + " paths in " + seconds + " s: " + state(helper, seal));
				})
				.thenSucceed();
	}

	/** A seal ashore with a bear behind it, which stands there. */
	private static LabAnimal drivenIn(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(12.5, TOP, LAND + 1.5));
		LabAnimal bear = animal(helper, Species.POLAR_BEAR, new Vec3(12.5, TOP, LAND + 6.5));
		bear.manual();
		bear.setTarget(seal);
		return seal;
	}

	/** Out in the water, on its way from the bear. */
	private static boolean wellIn(GameTestHelper helper, LabAnimal seal) {
		return seal.isInWater() && fleesFrom(seal, "polar_bear") && helper.relativeVec(seal.position()).z < LAND - 4;
	}

	/** A hungry orca that the lab keeps where it is. */
	private static void heldOrca(GameTestHelper helper, Vec3 at) {
		LabAnimal orca = animal(helper, Species.ORCA, at);
		orca.drives(0.9, 0, false);
		Vec3 held = orca.position();
		helper.onEachTick(() -> orca.snapTo(held));
	}

	private static boolean fleesFrom(LabAnimal seal, String threat) {
		return seal.behaviour().equals("flee") && seal.reason().contains(threat);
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
