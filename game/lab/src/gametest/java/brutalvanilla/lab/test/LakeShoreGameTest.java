package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

/** How animals lie at the edge of a lake, get away into it, and wait there for what did. */
public final class LakeShoreGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SIZE = 25, SECOND = 20;
	/** The lake covers the pad from this column on; its water is flush with the grass. */
	private static final int SHORE = 13, TOP = 5;
	/** Half its body over the water, head first. */
	private static final Vec3 AT_THE_EDGE = new Vec3(SHORE - 0.7, TOP + 1, 12.5);
	/** Blocks of each end that may stick out over the water: what the kit allows, and what it drifts as it lies down. */
	private static final double ENDS = 0.5;

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aPolarBearSleepsOnTheGround(GameTestHelper helper) {
		liesOnTheGround(helper, Species.POLAR_BEAR, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aCrocodileSleepsOnTheGround(GameTestHelper helper) {
		liesOnTheGround(helper, Species.CROCODILE, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aSealSleepsOnTheGround(GameTestHelper helper) {
		liesOnTheGround(helper, Species.GREY_SEAL, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aWalrusSleepsOnTheGround(GameTestHelper helper) {
		liesOnTheGround(helper, Species.WALRUS, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aCapybaraSleepsOnTheGround(GameTestHelper helper) {
		liesOnTheGround(helper, Species.CAPYBARA, "tired");
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aCrocodileComesOutToSleep(GameTestHelper helper) {
		comesOutToSleep(helper, Species.CROCODILE);
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aSealComesOutToSleep(GameTestHelper helper) {
		comesOutToSleep(helper, Species.GREY_SEAL);
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aCapybaraComesOutToSleep(GameTestHelper helper) {
		comesOutToSleep(helper, Species.CAPYBARA);
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aHippoGrazesOnTheGround(GameTestHelper helper) {
		lake(helper);
		LabAnimal hippo = edge(helper, Species.COMMON_HIPPOPOTAMUS);
		hippo.automatic("night");
		hippo.drives(0.9, 0, false);
		staysDry(helper, hippo, Set.of("graze"));
	}

	/**
	 * Asleep by the water, a seal lifts its head now and then, and slides in when it then sees a bear that is after it:
	 * once woken by it, it does not doze off again.
	 */
	@GameTest(structure = PAD, maxTicks = 120 * SECOND, padding = 32)
	public void aSleepingSealLooksUpAndSlidesIn(GameTestHelper helper) {
		lake(helper);
		LabAnimal seal = edge(helper, Species.GREY_SEAL);
		seal.automatic("tired");
		LabAnimal bear = helper.spawnWithNoFreeWill(Species.POLAR_BEAR, new Vec3(2.5, TOP + 1, 2.5));
		bear.automatic("day");
		Set<String> clips = new TreeSet<>();
		boolean[] woke = {false};
		helper.onEachTick(() -> {
			bear.drives(0, 0, false);
			woke[0] |= seal.reason().startsWith("woken: fear");
			helper.assertFalse(woke[0] && !seal.isInWater() && seal.reason().equals("tired"), "dozed off again: " + state(seal));
			if (seal.behaviour().equals("sleep") && seal.isHeld()) {
				clips.add(seal.action().name());
			}
			// From its first look on: with its head down it does not see the bear.
			if (clips.size() == 2) {
				Vec3 near = seal.position().add(-5, 0, 0);
				bear.setPos(near.x, near.y, near.z);
				bear.setTarget(seal);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(clips.size() == 2, "never looked up, " + clips + ": " + state(seal));
			helper.assertTrue(seal.isInWater() && seal.getHealth() == seal.getMaxHealth(), "not away: " + state(seal));
		});
	}

	/** Its seal gone in, a polar bear crouches at the edge for a while. */
	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 32)
	public void aPolarBearWaitsAtTheEdge(GameTestHelper helper) {
		lake(helper);
		LabAnimal seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, new Vec3(SHORE - 1.5, TOP + 1, 12.5));
		seal.manual();
		LabAnimal bear = helper.spawn(Species.POLAR_BEAR, new Vec3(3.5, TOP + 1, 12.5));
		bear.automatic("day");
		helper.onEachTick(() -> bear.drives(0.9, 0, false));
		Set<String> seen = new LinkedHashSet<>();
		helper.onEachTick(() -> seen.add(bear.behaviour() + ": " + bear.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.behaviour().equals("hunt"), state(bear)))
				.thenIdle(SECOND)
				.thenExecute(() -> {
					BlockPos in = helper.absolutePos(new BlockPos(SHORE + 2, TOP, 12));
					seal.setPos(in.getX() + 0.5, in.getY(), in.getZ() + 0.5);
				})
				.thenWaitUntil(() -> helper.assertTrue(bear.reason().startsWith("waits at the edge"), "never waits: " + seen))
				.thenIdle(15 * SECOND)
				.thenExecute(() -> {
					double off = helper.absoluteVec(new Vec3(SHORE, 0, 0)).x - bear.getX();
					helper.assertTrue(bear.reason().startsWith("waits at the edge") && !bear.isInWater() && off < 3.5,
							off + " blocks from the water: " + state(bear));
				})
				.thenWaitUntil(() -> helper.assertFalse(bear.reason().startsWith("waits at the edge"), "waits for good"))
				.thenSucceed();
	}

	/** What it gave up on the dry bank it does not wait for, and leaves alone for its 30 s, though right beside it. */
	@GameTest(structure = PAD, maxTicks = 140 * SECOND, padding = 32)
	public void aPolarBearLeavesTheSealItGaveUpOnTheBank(GameTestHelper helper) {
		lake(helper);
		LabAnimal seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, new Vec3(SHORE - 1.5, TOP + 1, 12.5));
		seal.manual();
		LabAnimal bear = helper.spawn(Species.POLAR_BEAR, new Vec3(3.5, TOP + 1, 12.5));
		bear.automatic("day");
		Vec3 bank = seal.position();
		helper.onEachTick(() -> {
			bear.drives(0.9, 0, false);
			// It outlives every bite and stays where it is, so the hunt runs out of time beside it.
			seal.setHealth(seal.getMaxHealth());
			seal.setPos(bank);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.behaviour().equals("hunt"), state(bear)))
				.thenWaitUntil(() -> helper.assertFalse(bear.behaviour().equals("hunt"), "never gives up: " + state(bear)))
				.thenExecuteFor(28 * SECOND, () -> helper.assertFalse(bear.behaviour().equals("hunt")
						|| bear.reason().startsWith("waits at the edge"), "after it again: " + state(bear)))
				.thenSucceed();
	}

	/** A deer bitten on the bank does not get off: the crocodile's jaws hold it, bite by bite, until it is dead. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void aCrocodileHoldsWhatItBitOnTheBank(GameTestHelper helper) {
		lake(helper);
		LabAnimal deer = helper.spawnWithNoFreeWill(Species.RED_DEER, new Vec3(SHORE - 0.7, TOP + 1, 12.5));
		deer.manual();
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, new Vec3(SHORE + 4.5, TOP, 12.5));
		crocodile.automatic("day");
		boolean[] bitten = {false};
		helper.onEachTick(() -> {
			crocodile.drives(0.9, 0, false);
			if (!bitten[0] && deer.getHealth() < deer.getMaxHealth()) {
				bitten[0] = true;
				deer.setNoAi(false);
				deer.automatic("day");
			}
			if (bitten[0] && deer.isAlive() && deer.distanceTo(crocodile) > 4) {
				throw helper.assertionException("got off with " + deer.getHealth() + " health: " + state(crocodile));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(bitten[0] && !deer.isAlive() && crocodile.isInWater(), state(crocodile)));
	}

	private static void liesOnTheGround(GameTestHelper helper, EntityType<Grazer> species, String setting) {
		lake(helper);
		LabAnimal animal = edge(helper, species);
		animal.automatic(setting);
		staysDry(helper, animal, Set.of("sleep", "sit", "bask"));
	}

	/** From the water: it lies where it stopped, not where it aimed. */
	private static void comesOutToSleep(GameTestHelper helper, EntityType<Grazer> species) {
		lake(helper);
		LabAnimal animal = helper.spawn(species, new Vec3(SHORE + 5.5, TOP, 12.5));
		animal.automatic("tired");
		staysDry(helper, animal, Set.of("sleep", "sit", "bask"));
	}

	private static void staysDry(GameTestHelper helper, LabAnimal animal, Set<String> behaviours) {
		int[] held = {0};
		helper.onEachTick(() -> {
			if (behaviours.contains(animal.behaviour()) && animal.isHeld()) {
				held[0]++;
				dry(helper, animal);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(held[0] >= 5 * SECOND, state(animal)));
	}

	private static LabAnimal edge(GameTestHelper helper, EntityType<Grazer> species) {
		LabAnimal animal = helper.spawn(species, AT_THE_EDGE);
		animal.setYRot(-90);
		animal.setYBodyRot(-90);
		animal.setYHeadRot(-90);
		return animal;
	}

	/** Fails where a part of its length lies over the water. */
	private static void dry(GameTestHelper helper, LabAnimal animal) {
		double half = animal.bodyLength() / 2 - ENDS;
		Vec3 ahead = Vec3.directionFromRotation(0, animal.yBodyRot);
		for (double along = -half; along <= half; along += 0.25) {
			BlockPos under = BlockPos.containing(animal.position().add(ahead.scale(along)).add(0, -0.5, 0));
			if (helper.getLevel().getFluidState(under).is(FluidTags.WATER)) {
				throw helper.assertionException("over the water " + along + " along its body: " + state(animal));
			}
		}
	}

	private static String state(LabAnimal animal) {
		return animal.behaviour() + ", " + animal.reason() + " at " + animal.position() + " turned " + animal.yBodyRot;
	}

	private static void lake(GameTestHelper helper) {
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				for (int y = 1; y <= TOP; y++) {
					boolean rim = x == SIZE - 1 || z == 0 || z == SIZE - 1;
					helper.setBlock(x, y, z, x >= SHORE && !rim ? Blocks.WATER : y == TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT);
				}
				// The lab's mark for a bank, one block wide as in a game that goes by the water beside a block.
				if (x == SHORE - 1) {
					helper.setBlock(x, TOP + 1, z, Blocks.CARPET.cyan());
				}
			}
		}
	}
}
