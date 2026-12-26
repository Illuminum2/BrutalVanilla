package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Birds and bats saved in the air do not drop out of the sky after the load (#385). Each on its own compiled plan. */
public final class ReloadAloftGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** An environment of its own: a vulture is drawn to the carcass of any test within 96 blocks. */
	private static final String APART = "brutalvanilla-lab-test:apart_soaring";
	private static final int PAD_SIZE = 25;
	private static final Vec3 CENTRE = new Vec3(12.5, 2, 12.5);
	private static final BlockPos CENTRE_BLOCK = new BlockPos(12, 2, 12);
	private static final BlockPos ROOST = new BlockPos(22, 3, 12);
	/** Blocks a tick no flier here comes down as fast as, but one that falls does within a second. */
	private static final double FALL = 0.6;

	@GameTest(structure = PAD, environment = APART, maxTicks = 4800, padding = 48, skyAccess = true)
	public void aSoaringVultureSoarsOn(GameTestHelper helper) {
		LabAnimal vulture = flier(helper, Species.GRIFFON_VULTURE, "day");
		LabAnimal[] copy = reloadedAt(helper, vulture, 15);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(copy[0] != null, state(vulture)))
				.thenExecute(() -> copy[0].automatic("day"))
				// It takes a moment to choose, and may glide some blocks lower first, as between two climbs.
				.thenIdle(10)
				.thenExecuteFor(100, () -> helper.assertTrue(copy[0].behaviour().equals("soar") && copy[0].isNoGravity(),
						"does not soar on: " + state(copy[0])))
				.thenExecute(() -> copy[0].automatic("night"))
				// Its home is on the ground under it, not in the air where it was loaded. Now and then it needs a second approach.
				.thenWaitUntil(() -> helper.assertTrue(copy[0].behaviour().equals("sleep") && copy[0].onGround(),
						"does not come down to sleep: " + state(copy[0])))
				.thenExecute(() -> unhurt(helper, copy[0]))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aFlittingBatFlitsOn(GameTestHelper helper) {
		LabAnimal bat = flier(helper, Species.COMMON_PIPISTRELLE, "dusk");
		// No higher: many of its points lie over the ground far below the pad.
		LabAnimal[] copy = reloadedAt(helper, bat, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(copy[0] != null, state(bat)))
				.thenExecute(() -> copy[0].automatic("dusk"))
				.thenExecuteFor(60, () -> helper.assertTrue(copy[0].isNoGravity(),
						"no longer flies: " + state(copy[0])))
				.thenExecute(() -> unhurt(helper, copy[0]))
				.thenSucceed();
	}

	/** Its own roost is farther off than a new one is looked for: it flies back there, not to sleep where it was loaded. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBatFliesBackToItsRoost(GameTestHelper helper) {
		roost(helper, ROOST);
		sleepsAt(helper, reloadedFarOff(helper, () -> {}), ROOST);
	}

	/** With no roost marked, home is where it started. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBatWithNoRoostFliesBackToWhereItStarted(GameTestHelper helper) {
		sleepsAt(helper, reloadedFarOff(helper, () -> {}), BlockPos.containing(CENTRE));
	}

	/** Its roost is gone when it is loaded, and there is another by it: it takes that. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBatWhoseRoostIsGoneTakesAnother(GameTestHelper helper) {
		BlockPos other = new BlockPos(6, 3, 6);
		roost(helper, ROOST);
		sleepsAt(helper, reloadedFarOff(helper, () -> {
			helper.setBlock(ROOST, Blocks.AIR);
			roost(helper, other);
		}), other);
	}

	private static void roost(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at.below(), Blocks.OAK_LOG);
		helper.setBlock(at, Blocks.CARPET.purple());
	}

	/** A tired bat that started in the middle, from a save and load on the wing 19 blocks from {@link #ROOST}. */
	private static LabAnimal reloadedFarOff(GameTestHelper helper, Runnable beforeLoad) {
		LabAnimal bat = flier(helper, Species.COMMON_PIPISTRELLE, "dusk");
		bat.setNoGravity(true);
		bat.setPos(helper.absoluteVec(new Vec3(3.5, 8, 12.5)));
		beforeLoad.run();
		LabAnimal copy = NeedsGameTest.reload(helper, bat);
		copy.automatic("night");
		return copy;
	}

	private static void sleepsAt(GameTestHelper helper, LabAnimal bat, BlockPos at) {
		helper.onEachTick(() -> helper.assertTrue(!bat.behaviour().equals("sleep")
				|| bat.blockPosition().equals(helper.absolutePos(at)),
				"sleeps away from " + helper.absolutePos(at) + ": " + state(bat)));
		helper.succeedWhen(() -> helper.assertTrue(bat.behaviour().equals("sleep"), "does not sleep: " + state(bat)));
	}

	/** With no roost marked, where it starts under a ceiling is its home, and it hangs up there, loaded again too. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBatSavedHangingHangsAtItsCeiling(GameTestHelper helper) {
		helper.setBlock(CENTRE_BLOCK.above(5), Blocks.STONE);
		BlockPos under = CENTRE_BLOCK.above(4);
		LabAnimal bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, Vec3.atBottomCenterOf(under));
		bat.automatic("day");
		double top = helper.absolutePos(under).getY() + 1;
		LabAnimal[] copy = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Math.abs(bat.getY() + bat.getBbHeight() - top) < 0.01,
						"does not hang at the ceiling: " + state(bat)))
				.thenExecute(() -> {
					copy[0] = NeedsGameTest.reload(helper, bat);
					copy[0].automatic("day");
				})
				.thenExecuteFor(100, () -> helper.assertTrue(copy[0].isNoGravity()
						&& Math.abs(copy[0].getY() + copy[0].getBbHeight() - top) < 0.01,
						"left the ceiling: " + state(copy[0])))
				.thenSucceed();
	}

	/** Its patrol is not saved: it comes down where it is, lands and lives there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aPatrollingGullComesDown(GameTestHelper helper) {
		LabAnimal gull = flier(helper, Species.EUROPEAN_HERRING_GULL, "day");
		LabAnimal[] copy = reloadedAt(helper, gull, 6);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(copy[0] != null, state(gull)))
				.thenExecute(() -> copy[0].automatic("morning"))
				.thenExecuteAfter(1, () -> helper.assertTrue(copy[0].isNoGravity(), "falls: " + state(copy[0])))
				.thenWaitUntil(() -> helper.assertTrue(copy[0].onGround() && !copy[0].isNoGravity(),
						"does not land: " + state(copy[0])))
				.thenExecute(() -> unhurt(helper, copy[0]))
				.thenSucceed();
	}

	private static LabAnimal flier(GameTestHelper helper, EntityType<? extends LabAnimal> type, String setting) {
		Walls.open(helper);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		// A soaring bird circles past the pad.
		BlockPos centre = helper.absolutePos(new BlockPos(12, 2, 12));
		for (int x = (centre.getX() - 40) >> 4; x <= (centre.getX() + 40) >> 4; x++) {
			for (int z = (centre.getZ() - 40) >> 4; z <= (centre.getZ() + 40) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		LabAnimal flier = helper.spawnWithNoFreeWill(type, CENTRE);
		flier.automatic(setting);
		return flier;
	}

	/** Its copy from a save and load once it flies this high; it must never come down as fast as a fall. */
	private static LabAnimal[] reloadedAt(GameTestHelper helper, LabAnimal flier, double up) {
		LabAnimal[] copy = {null};
		double from = flier.getY();
		double[] last = {0};
		helper.onEachTick(() -> {
			if (copy[0] == null) {
				if (flier.isNoGravity() && flier.getY() > from + up) {
					copy[0] = NeedsGameTest.reload(helper, flier);
					last[0] = copy[0].getY();
				}
				return;
			}
			helper.assertTrue(last[0] - copy[0].getY() < FALL, "falls: " + state(copy[0]));
			last[0] = copy[0].getY();
		});
		return copy;
	}

	private static void unhurt(GameTestHelper helper, LabAnimal flier) {
		helper.assertTrue(flier.isAlive() && flier.getHealth() == flier.getMaxHealth(), "was hurt: " + state(flier));
	}

	private static String state(LabAnimal flier) {
		return flier.behaviour() + ", " + flier.reason() + " at " + flier.position() + (flier.isNoGravity() ? ", flying" : ", not flying");
	}
}
