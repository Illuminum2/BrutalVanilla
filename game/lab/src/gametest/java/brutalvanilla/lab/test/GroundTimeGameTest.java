package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The time of day gates each behaviour's start (#447). A cow on grass runs the hippo's times on its own routines: it
 * grazes and wanders only at night and sleeps only by day. The test sets the day time in ticks instead of the clock.
 */
public final class GroundTimeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final GroundPlan COW = CattlePlan.PLAN;
	private static final GroundPlan HIPPO = new GroundPlan(
			new GroundPlan.Wander(COW.wander().name(), COW.wander().gait(), COW.wander().speed(), COW.wander().radius(),
					Gate.is(Phase.NIGHT)),
			new GroundPlan.Feed(COW.feed().action(), 0.3, COW.feed().stepSpeed(), COW.feed().source(), COW.feed().diet(),
					Gate.is(Phase.NIGHT)),
			new GroundPlan.Rest(COW.rest().action(), 0.6, Gate.is(Phase.DAY), COW.rest().hurry(), COW.rest().wakeAbove(),
					GroundRestPlace.ANYWHERE),
			null, null, null);
	private static final long NOON = 6000, MIDNIGHT = 18000;

	/** Hungry by day it stays where it is and says why; once night falls it grazes. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aNightGrazerWaitsForTheNight(GameTestHelper helper) {
		var cow = new Cow(helper, HIPPO, NOON);
		cow.routine.drives(0.8, 0, false);
		String graze = HIPPO.feed().action().name();
		String waits = "not its time to " + HIPPO.wander().name() + ", hungry but not its time to " + graze;
		helper.startSequence()
				.thenExecuteFor(100, () -> helper.assertTrue(cow.mob.action() == null && cow.mob.getNavigation().isDone(),
						"by day: " + cow.routine.behaviour() + ", " + cow.routine.reason()))
				.thenExecute(() -> helper.assertTrue(cow.routine.reason().equals(waits), cow.routine.reason()))
				.thenExecute(() -> cow.dayTime = MIDNIGHT)
				.thenWaitUntil(() -> cow.assertHolds(graze, "hungry on grass"))
				.thenSucceed();
	}

	/** At night, fed, it wanders. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void itWandersOnlyAtNight(GameTestHelper helper) {
		var cow = new Cow(helper, HIPPO, MIDNIGHT);
		cow.routine.drives(0, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().equals("wandering to a grass block")
						&& !cow.mob.getNavigation().isDone(), cow.routine.reason()))
				.thenSucceed();
	}

	/** A day sleeper sleeps by day and gets up at dusk (12000), not when it grows dark later. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aDaySleeperGetsUpAtDusk(GameTestHelper helper) {
		var cow = new Cow(helper, HIPPO, 11000);
		cow.routine.drives(0, 0.9, false);
		helper.startSequence()
				.thenWaitUntil(() -> cow.assertHolds(HIPPO.rest().action().name(), "tired at rest time"))
				.thenExecuteFor(20, () -> cow.assertHolds(HIPPO.rest().action().name(), "tired at rest time"))
				.thenExecute(() -> cow.dayTime = 12100)
				.thenWaitUntil(() -> helper.assertTrue(cow.mob.action() == null && cow.ended,
						"still " + cow.routine.reason()))
				.thenSucceed();
	}

	/** The cattle's own night rest, as compiled today, ends at dawn (23000). */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aNightSleeperGetsUpAtDawn(GameTestHelper helper) {
		var cow = new Cow(helper, COW, 22000);
		cow.routine.drives(0, 0.9, false);
		helper.startSequence()
				.thenWaitUntil(() -> cow.assertHolds(COW.rest().action().name(), "tired at rest time"))
				.thenExecuteFor(20, () -> cow.assertHolds(COW.rest().action().name(), "tired at rest time"))
				.thenExecute(() -> cow.dayTime = 23100)
				.thenWaitUntil(() -> helper.assertTrue(cow.mob.action() == null && cow.ended,
						"still " + cow.routine.reason()))
				.thenSucceed();
	}

	/** A cow on grass whose routine the test ticks itself, at the day time the test sets. */
	private static final class Cow implements GroundSite {
		private final GameTestHelper helper;
		private final Grazer mob;
		private final GroundRoutine routine;
		private long dayTime;
		/** The rest ended for its time; the next choice may replace the reason in the tick it gets up. */
		private boolean ended;

		Cow(GameTestHelper helper, GroundPlan plan, long dayTime) {
			this.helper = helper;
			this.dayTime = dayTime;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(12.5, 2.0, 12.5));
			mob.manual();    // or its own routine starts on its first tick, on the level's clock
			routine = new GroundRoutine(plan, mob, this, 1);
			helper.onEachTick(() -> {
				routine.tick(this.dayTime);
				ended |= routine.reason().equals("rest time ended");
			});
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return Set.of("grass");
		}

		void assertHolds(String behaviour, String reason) {
			helper.assertTrue(routine.behaviour().equals(behaviour) && mob.phase() == MobAnimation.Phase.HOLD
					&& routine.reason().equals(reason), routine.behaviour() + ": " + routine.reason());
		}
	}
}
