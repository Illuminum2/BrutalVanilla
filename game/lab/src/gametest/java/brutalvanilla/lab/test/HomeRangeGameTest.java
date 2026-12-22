package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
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
