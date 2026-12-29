package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.EuropeanRabbitPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A plan's home and ranges: the rabbit wanders within 20 blocks of its burrow (its spawn point without one) and feeds
 * within 16 of it.
 */
public final class HomeRangeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void rabbitGoesBackToItsBurrow(GameTestHelper helper) {
		var rabbit = new Rabbit(helper, 12);
		BlockPos burrow = new BlockPos(1, 2, 12);
		helper.setBlock(burrow, Blocks.CARPET.brown());
		rabbit.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteAfter(20, () -> rabbit.moveTo(23))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.routine.reason().equals("going back to its burrow"),
						rabbit.routine.reason()))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.from(burrow) <= 20, "still " + rabbit.from(burrow) + " off"))
				.thenSucceed();
	}

	/** Without a burrow its home is where it started. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void rabbitWithoutABurrowGoesBackToWhereItStarted(GameTestHelper helper) {
		var rabbit = new Rabbit(helper, 1);
		rabbit.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteAfter(20, () -> rabbit.moveTo(23))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.routine.reason().equals("going back to where it started"),
						rabbit.routine.reason()))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.from(new BlockPos(1, 2, 12)) <= 20, "not back"))
				.thenSucceed();
	}

	/** Hungry on grass 18 blocks from its burrow, it walks within 16 before it eats. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void rabbitDoesNotFeedBeyondItsRange(GameTestHelper helper) {
		var rabbit = new Rabbit(helper, 12);
		BlockPos burrow = new BlockPos(1, 2, 12);
		helper.setBlock(burrow, Blocks.CARPET.brown());
		rabbit.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteAfter(20, () -> {
					rabbit.mob.getNavigation().stop();
					rabbit.moveTo(19);
					rabbit.routine.drives(1, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(rabbit.mob.action() != null, rabbit.routine.reason()))
				.thenExecute(() -> helper.assertTrue(rabbit.from(burrow) <= 16, "ate " + rabbit.from(burrow) + " off"))
				.thenSucceed();
	}

	/** Cut off from its burrow by a wall across the pad, it settles on its side and eats there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void rabbitCutOffFromItsBurrowSettlesWhereItIs(GameTestHelper helper) {
		var rabbit = new Rabbit(helper, 1);
		helper.setBlock(1, 2, 12, Blocks.CARPET.brown());
		wall(helper, 0);
		rabbit.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteAfter(20, () -> rabbit.moveTo(23))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.routine.reason().equals("going back to its burrow"),
						rabbit.routine.reason()))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.mob.action() != null
						&& rabbit.routine.reason().startsWith("hungry on"), rabbit.routine.reason()))
				.thenExecute(() -> helper.assertTrue(rabbit.from(new BlockPos(1, 2, 12)) > 16, "through the wall"))
				.thenSucceed();
	}

	/** A way round through a gap at the pad's edge is no reason to settle: it goes home. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void rabbitGoesHomeThroughAGap(GameTestHelper helper) {
		var rabbit = new Rabbit(helper, 1);
		BlockPos burrow = new BlockPos(1, 2, 12);
		helper.setBlock(burrow, Blocks.CARPET.brown());
		wall(helper, 6);
		rabbit.routine.drives(0, 0, false);
		helper.onEachTick(() -> helper.assertFalse(rabbit.routine.reason().contains("settles"), rabbit.routine.reason()));
		helper.startSequence()
				.thenExecuteAfter(20, () -> rabbit.moveTo(23))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.from(burrow) <= 16, "still " + rabbit.from(burrow) + " off"))
				.thenSucceed();
	}

	/** Driven off 45 blocks from where it started, beyond its range of 32, a cow without a home place strolls back. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void cowDrivenBeyondItsRangeStrollsBack(GameTestHelper helper) {
		Grazer cow = drivenOff(helper);
		double from = cow.getX();
		helper.succeedWhen(() -> helper.assertTrue(cow.getX() < from - 8, "went " + (from - cow.getX())));
	}

	/** With a wall in its way back it lives on this side of it, and strolls away from the wall again. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 32)
	public void cowCutOffFromWhereItStartedLivesOnThisSide(GameTestHelper helper) {
		wall(helper, 0);
		Grazer cow = drivenOff(helper);
		double wall = helper.absoluteVec(new Vec3(21, 2, 0)).x;
		boolean[] there = {false};
		helper.succeedWhen(() -> {
			there[0] |= cow.getX() < wall + 1.5;
			helper.assertTrue(there[0], "not yet at the wall");
			helper.assertTrue(cow.getX() > wall + 2.5, "stays at the wall");
		});
	}

	/** A cow at the pad's far side whose routine took a point 45 blocks back for its home. */
	private static Grazer drivenOff(GameTestHelper helper) {
		for (int i = 0; i < PAD_SIZE; i++) {
			for (int k = 0; k < PAD_SIZE; k++) {
				helper.setBlock(i, 1, k, Blocks.GRASS_BLOCK);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(23.5, 2.0, 12.5));
		cow.manual();
		Vec3 at = cow.position();
		cow.setPos(at.x - 45, at.y, at.z);
		var routine = new GroundRoutine(CattlePlan.PLAN, cow, Marks.SITE, 1);
		cow.setPos(at.x, at.y, at.z);
		helper.onEachTick(() -> {
			routine.drives(0, 0, false); // it only strolls: no grazing in between
			routine.tick(LabAnimal.DAY);
		});
		return cow;
	}

	/** Three blocks high across the pad at x 20, but for its first {@code gap} blocks. */
	private static void wall(GameTestHelper helper, int gap) {
		for (int z = gap; z < PAD_SIZE; z++) {
			for (int y = 2; y < 5; y++) {
				helper.setBlock(20, y, z, Blocks.STONE);
			}
		}
	}

	/** A rabbit whose routine the test ticks, on a floor of grass. */
	private static final class Rabbit {
		private final GameTestHelper helper;
		private final Grazer mob;
		private final GroundRoutine routine;

		Rabbit(GameTestHelper helper, int x) {
			this.helper = helper;
			for (int i = 0; i < PAD_SIZE; i++) {
				for (int k = 0; k < PAD_SIZE; k++) {
					helper.setBlock(i, 1, k, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, new Vec3(x + 0.5, 2.0, 12.5));
			mob.manual();
			routine = new GroundRoutine(EuropeanRabbitPlan.PLAN, mob, Marks.SITE, 1);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		void moveTo(int x) {
			Vec3 to = helper.absoluteVec(new Vec3(x + 0.5, 2.0, 12.5));
			mob.getNavigation().stop();
			mob.setPos(to.x, to.y, to.z);
		}

		double from(BlockPos relative) {
			return Math.sqrt(mob.blockPosition().distSqr(helper.absolutePos(relative)));
		}
	}
}
