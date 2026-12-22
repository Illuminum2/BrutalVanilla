package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The routine with several feeds (#375): the highest passed hunger threshold among the food it stands at. The cow runs
 * its own plan with the moose's two feeds, browse above 0.3 and grass above 0.5, on food the test lays out.
 */
public final class FeedChoiceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final GroundPlan PLAN = new GroundPlan(CattlePlan.PLAN.wander(),
			List.of(feed("browse", 0.3), feed("grass", 0.5)), CattlePlan.PLAN.rest(), null, null, null);

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void veryHungryItTakesTheHigherThreshold(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("browse", "grass"));
		cow.routine.drives(0.8, 0, false);
		helper.startSequence().thenWaitUntil(() -> cow.assertHolds("eat_grass", "hungry on grass")).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void lessHungryItTakesTheLower(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("browse", "grass"));
		cow.routine.drives(0.4, 0, false);
		helper.startSequence().thenWaitUntil(() -> cow.assertHolds("eat_browse", "hungry on browse")).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void anOccasionalFeedIsLeftUntilItComesUp(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("browse", "grass"), occasional(1e9));
		cow.routine.drives(0.8, 0, false);
		helper.startSequence().thenWaitUntil(() -> cow.assertHolds("eat_browse", "hungry on browse")).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void anOccasionalFeedThatCameUpWinsByItsThreshold(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("browse", "grass"), occasional(1e-3));
		cow.routine.drives(0.8, 0, false);
		helper.startSequence().thenWaitUntil(() -> cow.assertHolds("eat_grass", "hungry on grass")).thenSucceed();
	}

	/** Browse above 0.3, and grass above 0.5 only now and then, once in these minutes. */
	private static GroundPlan occasional(double minutes) {
		GroundPlan.Feed grass = feed("grass", 0.5);
		return new GroundPlan(CattlePlan.PLAN.wander(), List.of(feed("browse", 0.3),
				new GroundPlan.Feed(grass.action(), grass.hungerAbove(), 0, grass.source(), grass.diet(), grass.when(), 0,
						minutes)), CattlePlan.PLAN.rest(), null, null, null);
	}

	/** Only the food it eats ends the bout: browse may go, and once the grass goes it turns to the browse. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void losingItsFoodItTurnsToTheOther(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("browse", "grass"));
		cow.routine.drives(0.8, 0, false);
		boolean[] left = {false};
		helper.onEachTick(() -> left[0] |= cow.routine.reason().equals("left grass"));
		helper.startSequence()
				.thenWaitUntil(() -> cow.assertHolds("eat_grass", "hungry on grass"))
				.thenExecute(() -> cow.here = Set.of("grass"))
				.thenExecuteAfter(20, () -> cow.assertHolds("eat_grass", "hungry on grass"))
				.thenExecute(() -> cow.here = Set.of("browse"))
				.thenWaitUntil(() -> cow.assertHolds("eat_browse", "hungry on browse"))
				.thenExecute(() -> helper.assertTrue(left[0], "never left the grass"))
				.thenSucceed();
	}

	/** With neither here it does not feed. It names each food it is hungry for and that it only wanders. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void withNeitherItSaysWhatItLacks(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of("fruit"));
		cow.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> helper.assertTrue(cow.mob.action() == null, "fed: " + cow.routine.reason()));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().equals(
						"wandering to a grass block, hungry but no browse here and no grass here"), cow.routine.reason()))
				.thenSucceed();
	}

	/** A hop on its way is no wait for the ground: the walk goes on, and so does its reason. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aHopKeepsTheWalksReason(GameTestHelper helper) {
		var cow = new Cow(helper, Set.of());
		cow.routine.drives(0, 0, false);
		boolean[] hopped = {false};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().equals("wandering to a grass block"),
						cow.routine.reason()))
				.thenExecute(() -> cow.mob.setDeltaMovement(cow.mob.getDeltaMovement().add(0, 0.6, 0)))
				.thenExecuteFor(12, () -> {
					hopped[0] |= !cow.mob.onGround();
					helper.assertTrue(cow.routine.reason().equals("wandering to a grass block"), cow.routine.reason());
				})
				.thenExecute(() -> helper.assertTrue(hopped[0], "never left the ground"))
				.thenSucceed();
	}

	private static GroundPlan.Feed feed(String source, double hungerAbove) {
		return new GroundPlan.Feed(new GroundPlan.Action("eat_" + source, "graze", new GroundPlan.Duration(200, 200)),
				hungerAbove, 0, new GroundFood.Source(source, Set.of("ground")),
				new GroundFood(List.of(new GroundFood.Diet(source, null))));
	}

	/** A cow whose routine the test ticks itself, at the food it names, instead of the one it would start on its own. */
	private static final class Cow implements GroundSite {
		private final GameTestHelper helper;
		private final Grazer mob;
		private final GroundRoutine routine;
		private Set<String> here;

		Cow(GameTestHelper helper, Set<String> here) {
			this(helper, here, PLAN);
		}

		Cow(GameTestHelper helper, Set<String> here, GroundPlan plan) {
			this.helper = helper;
			this.here = here;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(12.5, 2.0, 12.5));
			mob.manual();    // or its own routine starts on its first tick and grazes the real grass beside this one
			routine = new GroundRoutine(plan, mob, this, 1);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return here;
		}

		void assertHolds(String behaviour, String reason) {
			helper.assertTrue(routine.behaviour().equals(behaviour) && mob.phase() == Phase.HOLD
					&& routine.reason().equals(reason), routine.behaviour() + ": " + routine.reason());
		}
	}
}
