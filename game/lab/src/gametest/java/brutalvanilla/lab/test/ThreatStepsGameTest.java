package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Alert;
import brutalvanilla.kit.GroundPlan.Hide;
import brutalvanilla.kit.GroundPlan.Threats;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.kit.ThreatStart;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.ThreeBandedArmadilloPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Answers to a threat that a plan writes as steps: the saiga's leap before it runs, the armadillo's ball (#385). */
public final class ThreatStepsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 EDGE = new Vec3(12.5, 2, 23.5);

	/** It watches a wolf 22 blocks off; with the wolf close, at the pad's edge, it leaps, then runs across the pad. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aWatchingSaigaLeapsAndThenRuns(GameTestHelper helper) {
		Grazer saiga = spawn(helper, Species.SAIGA_ANTELOPE);
		saiga.automatic("morning");
		Mob wolf = wolf(helper, 22);
		helper.startSequence()
				.thenWaitUntil(() -> becomes(helper, saiga, "alert"))
				.thenExecute(() -> wolf.snapTo(saiga.getX(), saiga.getY(), saiga.getZ() + 1.2))
				.thenWaitUntil(() -> {
					becomes(helper, saiga, "spring_up");
					helper.assertTrue(plays(saiga, "leap"), "no leap: " + saiga.reason());
				})
				.thenWaitUntil(() -> {
					becomes(helper, saiga, "spring_up");
					helper.assertTrue(saiga.action() == null && saiga.gait().equals("run"), "gait " + saiga.gait());
				})
				.thenSucceed();
	}

	/** A wolf that is close at once leaves no time to watch: the saiga runs without a leap. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void aSurprisedSaigaRunsAtOnce(GameTestHelper helper) {
		Grazer saiga = spawn(helper, Species.SAIGA_ANTELOPE);
		wolf(helper, 10);
		saiga.automatic("morning");
		helper.onEachTick(() -> helper.assertFalse(plays(saiga, "leap"), "leapt: " + saiga.reason()));
		helper.succeedWhen(() -> {
			becomes(helper, saiga, "flee");
			helper.assertTrue(saiga.gait().equals("run"), "gait " + saiga.gait());
		});
	}

	/** It rolls up at 3 blocks, stays so while the wolf stands there, and opens 8 seconds after it has gone. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void anArmadilloStaysInItsBallUntilTheWolfHasGone(GameTestHelper helper) {
		Grazer mob = spawn(helper, Species.THREE_BANDED_ARMADILLO);
		mob.manual();
		GroundPlan plan = ThreeBandedArmadilloPlan.PLAN;
		GroundRoutine routine = new GroundRoutine(new GroundPlan(plan.wander(), plan.feeds(), plan.rest(), null,
				new Threats(new Alert("alert", null, 16, false, false, 200), null, null, null, null,
						new Hide("roll_up", "roll_up", 160, ThreatStart.any(ThreatStart.all(ThreatStart.within(4))))),
				null), mob, GroundSite.GRASS, 1);
		routine.drives(0, 0, false);
		Mob wolf = wolf(helper, 3);
		int[] gone = {0};
		helper.onEachTick(() -> {
			routine.tick(LabAnimal.DAY);
			if (gone[0] > 0 && mob.tickCount - gone[0] < 150) {
				helper.assertTrue(routine.behaviour().equals("roll_up"), "opened early: " + routine.reason());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, "roll_up") && mob.phase() == Phase.HOLD,
						"not rolled up: " + routine.behaviour() + ", " + routine.reason()))
				.thenExecuteAfter(200, () -> {
					helper.assertTrue(plays(mob, "roll_up") && mob.phase() == Phase.HOLD, "opened beside the wolf");
					wolf.discard();
					gone[0] = mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(mob.action() == null, "still rolled up: " + routine.reason()))
				.thenSucceed();
	}

	private static boolean plays(Grazer mob, String clip) {
		return mob.action() != null && mob.action().name().equals(clip);
	}

	private static void becomes(GameTestHelper helper, Grazer mob, String behaviour) {
		helper.assertTrue(mob.behaviour().equals(behaviour),
				"not " + behaviour + ": " + mob.behaviour() + ", " + mob.reason());
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		return helper.spawnWithNoFreeWill(type, EDGE);
	}

	private static Mob wolf(GameTestHelper helper, double blocks) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, EDGE.add(0, 0, -blocks));
		wolf.setPermanentlyInvulnerable(true);
		return wolf;
	}
}
