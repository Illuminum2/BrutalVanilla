package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundMovement;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Remove the grass after the last scheduled check, while the animal still holds its graze. */
public final class GroundMealGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private enum Change { NONE, REMOVE, WALL }

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void mealLostDuringLastBite(GameTestHelper helper) {
		meal(helper, false, Change.REMOVE);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void mealStaysForLastBite(GameTestHelper helper) {
		meal(helper, false, Change.NONE);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void measuredGrazeFromBareDirt(GameTestHelper helper) {
		meal(helper, true, Change.NONE);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void measuredGrassLostDuringLastBite(GameTestHelper helper) {
		meal(helper, true, Change.REMOVE);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void measuredGrazeBlockedDuringLastBite(GameTestHelper helper) {
		meal(helper, true, Change.WALL);
	}

	private static void meal(GameTestHelper helper, boolean measured, Change change) {
		boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
		int source = trial && measured ? 15 : 12;
		for (int x = 7; x <= 17; x++) {
			for (int z = 7; z <= 17; z++) {
				helper.setBlock(x, 1, z, Blocks.DIRT);
			}
		}
		helper.setBlock(12, 1, source, Blocks.GRASS_BLOCK);
		var mob = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, new Vec3(12.5, 2, 12.5));
		mob.manual();
		mob.setYRot(0);
		mob.setYBodyRot(0);
		mob.setYHeadRot(0);
		GroundPlan real = AfricanBushElephantPlan.PLAN;
		var feed = real.feed();
		var action = new GroundPlan.Action(feed.action().name(), feed.action().clip(), new GroundPlan.Duration(17, 17));
		var meal = new GroundPlan.Feed(action, feed.hungerAbove(), 0, feed.source(), feed.diet());
		var walk = real.wander().withMovement(new GroundMovement(null, measured ? Set.of(action.clip()) : Set.of()));
		var plan = new GroundPlan(walk, meal, real.rest(), null, null, null);
		var routine = new GroundRoutine(plan, mob, GroundSite.GRASS, 1);
		routine.drives(0.8, 0, false);
		helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(mob.phase() == MobAnimation.Phase.HOLD, routine.reason()))
				.thenExecuteAfter(12, () -> {
					helper.assertTrue(mob.isHeld(), "meal ended before the last bite");
					if (change == Change.REMOVE) {
						helper.setBlock(12, 1, source, Blocks.DIRT);
						if (measured && trial) {
							helper.setBlock(12, 1, 12, Blocks.GRASS_BLOCK);
						}
					} else if (change == Change.WALL) {
						helper.setBlock(12, 2, 14, Blocks.OAK_LOG);
					}
				})
				.thenWaitUntil(() -> helper.assertFalse(mob.isHeld(), "never released the meal"))
				.thenExecute(() -> {
					helper.assertTrue(trial == (routine.progress() != null), "wrong controller selected");
					boolean lost = change != Change.NONE;
					if (trial || !lost) {
						helper.assertTrue(lost == (routine.needs().hunger() > 0.3),
								change + ", " + routine.needs() + ", " + routine.reason());
					}
					if (trial) {
						var expected = lost ? GroundProgress.Outcome.LOST_TARGET : GroundProgress.Outcome.COMPLETED;
						helper.assertTrue(routine.progress().outcome() == expected, routine.progress().toString());
					}
				})
				.thenSucceed();
	}
}
