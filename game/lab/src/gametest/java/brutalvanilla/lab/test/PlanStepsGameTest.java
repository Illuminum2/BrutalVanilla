package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.PlanSteps;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.RedSquirrelPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Behaviours written as steps in the world (#385). The cow stands in for the red squirrel, with its graze for burying,
 * and for the goblin, with its walk for the stalk; the wolf is the threat. One test runs the squirrel's own routine.
 */
public final class PlanStepsGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final double NONE = Double.POSITIVE_INFINITY;
	private static final Vec3 AT = new Vec3(4.5, 2, 12.5);
	private static final PlanSteps.Plan CACHE = new PlanSteps.Plan("cache", "feeding", 0.3, 2,
			GroundSeason.of(List.of("autumn")), NONE, 0, PlanSteps.Step.action("graze"));

	/** Due in autumn and fed: it plays the action once, to its end, though the clip has a hold loop. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void playsItsActionToTheEnd(GameTestHelper helper) {
		var cow = new Walker(helper, CACHE);
		cow.steps.set(true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.steps.active() && cow.acts("graze"), "no action: " + cow.trace))
				.thenWaitUntil(() -> helper.assertTrue(!cow.steps.active() && cow.mob.action() == null
						&& cow.steps.reason().equals("done: cache"), "not done: " + cow.trace))
				.thenIdle(2 * SECOND)
				.thenExecute(() -> helper.assertTrue(!cow.steps.active(), "buried again: " + cow.trace))
				.thenSucceed();
	}

	/** It walks towards the threat and stops at the distance its step ends at. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void walksToTheDistanceItKeeps(GameTestHelper helper) {
		var cow = new Walker(helper, skulk(null));
		cow.threat = wolf(helper, 11.5);
		helper.onEachTick(() -> helper.assertTrue(cow.mob.distanceTo(cow.threat) > 9.8, "too close: " + cow.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.steps.gait().equals("walk")
						&& cow.steps.state().equals("stalking"), "not walking: " + cow.trace))
				.thenWaitUntil(() -> helper.assertTrue(!cow.steps.active()
						&& cow.steps.reason().equals("near enough"), "still going: " + cow.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> helper.assertTrue(cow.mob.distanceTo(cow.threat) <= 10
						&& cow.mob.getNavigation().isDone() && !cow.steps.active(), "went on: " + cow.trace))
				.thenSucceed();
	}

	/** Its time runs out first: it stops walking. A group member near keeps it from starting at all. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void stopsWhenItsTimeIsUp(GameTestHelper helper) {
		var cow = new Walker(helper, skulk(new GroundPlan.Duration(2 * SECOND, 2 * SECOND)));
		cow.threat = wolf(helper, 18);
		cow.member = 5;
		helper.startSequence()
				.thenIdle(SECOND)
				.thenExecute(() -> {
					helper.assertTrue(!cow.steps.active(), "started with its group near: " + cow.trace);
					cow.member = NONE;
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.steps.active(), "not started: " + cow.trace))
				.thenExecute(() -> cow.member = 5)
				.thenWaitUntil(() -> helper.assertTrue(!cow.steps.active()
						&& cow.steps.reason().equals("its time is up"), "still going: " + cow.trace))
				.thenExecute(() -> helper.assertTrue(cow.mob.getNavigation().isDone() && !cow.mob.isMoving(),
						"walking on"))
				.thenSucceed();
	}

	/** A hit ends it, and it does not start again at once. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void aHitEndsIt(GameTestHelper helper) {
		var cow = new Walker(helper, skulk(null));
		cow.threat = wolf(helper, 18);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.steps.active(), "not started: " + cow.trace))
				.thenExecute(() -> cow.mob.hurtServer(helper.getLevel(),
						cow.mob.damageSources().mobAttack(cow.threat), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(!cow.steps.active()
						&& cow.steps.reason().equals("hit by wolf"), "walked on: " + cow.trace))
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(!cow.steps.active(), "started again: " + cow.trace))
				.thenSucceed();
	}

	/** In its own routine: fed, in autumn, the squirrel buries once and goes on with its day. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aRedSquirrelCachesInAutumn(GameTestHelper helper) {
		ground(helper);
		Grazer squirrel = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, AT);
		squirrel.manual();
		var routine = new GroundRoutine(RedSquirrelPlan.PLAN, squirrel, GroundSite.GRASS, 1);
		routine.seasons(place -> GroundSeason.Season.AUTUMN);
		routine.drives(0, 0, true);
		helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(routine.behaviour().equals("cache") && squirrel.action() != null
						&& squirrel.action().name().equals("bury"), routine.behaviour() + ": " + routine.reason()))
				.thenWaitUntil(() -> helper.assertFalse(routine.behaviour().equals("cache"), "still at it"))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(routine.behaviour().equals("cache"), "buried again"))
				.thenSucceed();
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static PlanSteps.Plan skulk(GroundPlan.@Nullable Duration time) {
		return new PlanSteps.Plan("skulk", "stalking", NONE, 0, GroundSeason.ANY, 24, 16,
				PlanSteps.Step.approach("walk", 0.6F, time, 10));
	}

	private static Mob wolf(GameTestHelper helper, double ahead) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, AT.add(ahead, 0, 0));
	}

	/** An animal whose steps the test ticks itself, fed and in autumn. */
	private static final class Walker {
		final Grazer mob;
		final PlanSteps steps;
		@Nullable Mob threat;
		double member = NONE;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		Walker(GameTestHelper helper, PlanSteps.Plan plan) {
			ground(helper);
			mob = helper.spawnWithNoFreeWill(Species.CATTLE, AT);
			mob.manual();
			steps = new PlanSteps(plan, mob, 1);
			helper.onEachTick(() -> {
				steps.tick(GroundSeason.Season.AUTUMN, 0, threat, member);
				String now = steps.behaviour() + " " + steps.gait() + ": " + steps.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean acts(String clip) {
			return mob.action() != null && mob.action().name().equals(clip);
		}
	}
}
