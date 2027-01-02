package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundMovement;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundProgress.Outcome;
import brutalvanilla.kit.GroundProgress.Phase;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Two isolated perches with no alternate route. Mutate the real world on either side of commitment. */
public final class GroundCrossingGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private enum Change { NONE, BLOCK, REMOVE, REPLACE, DROP, LOSE }

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void crossesAGap(GameTestHelper helper) {
		cross(helper, Change.NONE);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void refusesABlockedArc(GameTestHelper helper) {
		cross(helper, Change.BLOCK);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void checksLandingBeforeTakeoff(GameTestHelper helper) {
		cross(helper, Change.REMOVE);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void checksTheLaunchLogAfterTurning(GameTestHelper helper) {
		cross(helper, Change.REPLACE);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void fallsWhenTheLaunchLogDisappears(GameTestHelper helper) {
		cross(helper, Change.DROP);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void fallsWhenTheLandingDisappears(GameTestHelper helper) {
		cross(helper, Change.LOSE);
	}

	private static void cross(GameTestHelper helper, Change change) {
		for (int x = 9; x <= 20; x++) {
			for (int z = 9; z <= 15; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		helper.setBlock(12, 4, 12, Blocks.OAK_LOG);
		helper.setBlock(14, 4, 12, Blocks.OAK_LOG);
		BlockPos landing = helper.absolutePos(new BlockPos(14, 5, 12));
		var mob = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(12.5, 5, 12.5));
		mob.manual();
		GroundPlan real = RedSquirrelPlan.PLAN;
		var walk = real.wander().withMovement(new GroundMovement(new GroundMovement.Leap(2, 0.6, 8)));
		var plan = new GroundPlan(walk, real.feeds(), real.rest(), null, real.threats(), null).with(real.climb());
		var routine = new GroundRoutine(plan, mob, GroundSite.GRASS, 1);
		routine.drives(0, 0, false);
		boolean trial = "trial".equals(System.getenv("BV_MOVEMENT"));
		helper.onEachTick(new Runnable() {
			boolean selected;
			int airborne;
			Vec3 last = mob.position();
			double peak;

			@Override
			public void run() {
				routine.tick(LabAnimal.DAY);
				GroundProgress now = routine.progress();
				Vec3 at = helper.relativeVec(mob.position());
				String note = change + " at " + at + ", " + now + ", " + routine.reason();
				helper.assertTrue(trial == (now != null), note);
				if (!trial) {
					helper.assertTrue(at.x < 13, note);
					if (helper.getTick() >= 160) {
						helper.succeed();
					}
					return;
				}
				helper.assertTrue(mob.position().distanceTo(last) < 0.65, "jumped in one tick: " + note);
				last = mob.position();
				peak = Math.max(peak, at.y - 5);
				if (now.landing() != null) {
					helper.assertTrue(landing.equals(now.landing()) && now.owner() == GroundProgress.Owner.TREE, note);
					helper.assertTrue(mob.getNavigation().isDone() && !mob.isMoving() && !mob.isNoGravity(), note);
					if (!selected && now.phase() == Phase.APPROACH) {
						selected = true;
						if (change == Change.BLOCK) {
							helper.setBlock(13, 5, 12, Blocks.STONE);
						} else if (change == Change.DROP) {
							helper.setBlock(12, 4, 12, Blocks.AIR);
						} else if (change == Change.REPLACE) {
							helper.setBlock(12, 4, 12, Blocks.STONE);
						} else if (change == Change.REMOVE) {
							helper.setBlock(14, 4, 12, Blocks.AIR);
						}
					}
				}
				if (now.phase() == Phase.AIRBORNE) {
					helper.assertTrue(selected && (change == Change.NONE || change == Change.LOSE), note);
					if (++airborne == 3 && change == Change.LOSE) {
						helper.setBlock(14, 4, 12, Blocks.AIR);
					}
				} else if (selected && now.landing() == null) {
					switch (change) {
						case NONE -> helper.assertTrue(airborne == 8 && now.outcome() == Outcome.ARRIVED && mob.onGround()
								&& mob.blockPosition().equals(landing) && Math.abs(peak - 0.6) < 0.05, note + ", peak=" + peak);
						case BLOCK, REMOVE, REPLACE -> helper.assertTrue(airborne == 0 && at.x < 13 && mob.onGround()
								&& now.outcome() == Outcome.BLOCKED, note);
						case DROP, LOSE -> {
							helper.assertTrue(!mob.isNoGravity() && now.outcome() != Outcome.ARRIVED, note);
							if (at.y > 2.01 || !mob.onGround()) {
								helper.assertTrue(now.owner() == GroundProgress.Owner.GRAVITY
										&& now.phase() == Phase.RECOVERY && now.intent() == GroundProgress.Intent.CLIMB
										&& now.outcome() == Outcome.LOST_SUPPORT, note);
								return;
							}
							helper.assertTrue(change == Change.DROP ? airborne == 0 && at.x < 13 : airborne == 3, note);
						}
					}
					helper.succeed();
				}
			}
		});
	}
}
