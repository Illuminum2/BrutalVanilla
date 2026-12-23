package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Swimmers and fliers look at a noise as ground animals do (#385): the head turns from the way it moves to who made the
 * noise, while the animal goes on, and turns back after a moment. Each on a real species with its compiled plan; the
 * noise is far enough off that nothing but the look answers it.
 */
public final class GlanceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	/** Blocks round the pad kept loaded: more than a circle or a flit reaches past it. */
	private static final int AROUND = 40;
	private static final BlockPos ROOST = new BlockPos(12, 8, 12);

	/** The turtle's alert is for a threat within 12 blocks or an alarm, not for a noise. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aSwimmerLooksAtAThreatsNoise(GameTestHelper helper) {
		pool(helper);
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, new Vec3(7.5, TOP, 7.5));
		turtle.automatic("morning");
		Entity wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(23.5, TOP + 1, 23.5));
		looksAndGoesOn(helper, turtle, wolf, "wander", () -> turtle.distanceTo(wolf) > 13);
	}

	/** Fed, the crocodile looks at a noise of what its diet takes: a zebra in the shallows, not one on land. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aSwimmerLooksAtItsPreysNoise(GameTestHelper helper) {
		pool(helper);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, new Vec3(12.5, TOP, 12.5));
		crocodile.automatic("morning");
		for (int z = FROM; z <= TO; z++) {
			for (int y = BOTTOM; y < TOP; y++) {
				helper.setBlock(TO, y, z, Blocks.DIRT);
			}
		}
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, new Vec3(TO + 0.5, TOP, 12.5));
		zebra.manual();
		looksAndGoesOn(helper, crocodile, zebra, "wander", () -> true);
	}

	/** The otter's plan has a lookout for any noise, but a frog's splash is its prey's: it looks and swims on. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		pool(helper);
		LabAnimal otter = helper.spawn(Species.EURASIAN_OTTER, new Vec3(12.5, TOP, 12.5));
		otter.automatic("morning");
		LabAnimal frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, new Vec3(18.5, TOP, 18.5));
		frog.manual();
		looksAndGoesOn(helper, otter, frog, "wander", () -> true);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void aSoaringBirdLooksAtAThreatsNoise(GameTestHelper helper) {
		ground(helper);
		LabAnimal vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, new Vec3(3.5, 2, 3.5));
		vulture.automatic("day");
		Entity wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(21.5, 2, 21.5));
		double up = helper.absoluteVec(Vec3.ZERO).y + 20;
		looksAndGoesOn(helper, vulture, wolf, "soar", () -> vulture.getY() > up);
	}

	/** Asleep at its roost it hears nothing; awake and flitting it looks. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void aBatLooksInFlightButNotAsleep(GameTestHelper helper) {
		ground(helper);
		helper.setBlock(ROOST.below(), Blocks.OAK_LOG);
		helper.setBlock(ROOST, Blocks.CARPET.purple());
		LabAnimal bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE,
				Vec3.atBottomCenterOf(ROOST).add(0, 0.1, 0));
		bat.automatic("night");
		Entity wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(23.5, 2, 23.5));
		float[] head = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.behaviour().equals("sleep") && bat.isHeld(), state(bat)))
				.thenExecute(() -> head[0] = bat.getYHeadRot())
				.thenExecuteFor(40, () -> {
					bat.hear("noise", wolf);
					helper.assertTrue(Math.abs(Mth.wrapDegrees(bat.getYHeadRot() - head[0])) < 1, "looked in its sleep");
				})
				.thenExecute(() -> {
					bat.drives(0, 0, false);
					looksAndGoesOn(helper, bat, wolf, "wander", () -> !bat.onGround());
				});
	}

	/**
	 * While {@code when} holds, makes the noise until its head has turned to it, well off the way it moves. Then it is
	 * quiet: 2 s and a bit later its head is back in line.
	 */
	private static void looksAndGoesOn(GameTestHelper helper, LabAnimal animal, Entity noisy, String behaviour,
			BooleanSupplier when) {
		int[] at = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.assertTrue(animal.behaviour().equals(behaviour) && when.getAsBoolean(), state(animal));
					animal.hear("noise", noisy);
					float want = (float) (Mth.atan2(noisy.getZ() - animal.getZ(), noisy.getX() - animal.getX())
							* Mth.RAD_TO_DEG) - 90;
					helper.assertTrue(Math.abs(Mth.wrapDegrees(want - animal.getYHeadRot())) < 20 && turned(animal) > 25,
							"head " + turned(animal) + " off its body: " + state(animal));
				})
				.thenExecute(() -> {
					helper.assertTrue(animal.behaviour().equals(behaviour), "broke off: " + state(animal));
					at[0] = animal.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(animal.tickCount - at[0] > 40 && turned(animal) < 15,
						"head still " + turned(animal) + " off its body: " + state(animal)))
				.thenExecute(() -> helper.assertTrue(animal.tickCount - at[0] < 100, "looked too long: " + state(animal)))
				.thenSucceed();
	}

	private static float turned(LabAnimal animal) {
		return Math.abs(Mth.wrapDegrees(animal.getYHeadRot() - animal.yBodyRot));
	}

	private static String state(LabAnimal animal) {
		return animal.behaviour() + ", " + animal.reason() + " at " + animal.position();
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		BlockPos one = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos two = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		for (int x = Math.min(one.getX(), two.getX()) >> 4; x <= Math.max(one.getX(), two.getX()) >> 4; x++) {
			for (int z = Math.min(one.getZ(), two.getZ()) >> 4; z <= Math.max(one.getZ(), two.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool && y >= BOTTOM ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat0anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat1anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat2anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat3anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat4anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat5anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat6anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat7anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat8anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void repeat9anOtterOnlyLooksAtAFrogsNoise(GameTestHelper helper) {
		anOtterOnlyLooksAtAFrogsNoise(helper);
	}
}
