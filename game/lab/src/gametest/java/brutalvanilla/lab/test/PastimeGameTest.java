package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPastimes;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ground pastimes beyond the bison's idle-and-now-and-then one: one with no pacing of its own shares the idle walk
 * without holding the animal, and one that plays at a place walks there first. The cattle plan, its graze clip held for
 * the pastime.
 */
public final class PastimeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final BlockPos TREE = new BlockPos(19, 2, 12);

	private static GroundPlan.Pastime pastime(String name, double minutes, GroundPastimes.Cond starts, GroundRestPlace at) {
		return new GroundPlan.Pastime(new GroundPlan.Action(name, "graze", new GroundPlan.Duration(20, 20)), minutes,
				starts, at);
	}

	/** Idle alone: it sits now and then in place of a walk, and still wanders, eats and sleeps. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void anUnpacedPastimeSharesTheWalk(GameTestHelper helper) {
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("sit", 0, new GroundPastimes.Idle(),
				GroundRestPlace.ANYWHERE)));
		var cow = new Cow(helper, plan, Site.NONE);
		cow.routine.drives(0.1, 0, false);
		String graze = plan.feed().action().name(), sleep = plan.rest().action().name();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.seen.containsAll(Set.of("sit", plan.wander().name(), graze)),
						"so far " + cow.seen))
				.thenExecute(() -> {
					cow.dayTime = LabAnimal.NIGHT;
					cow.routine.drives(0, 1, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.behaviour().equals(sleep)
						&& cow.mob.phase() == MobAnimation.Phase.HOLD, cow.routine.behaviour()))
				.thenSucceed();
	}

	/** Due at the foot of a tree 7 blocks away, it walks there before it plays. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aPastimeAtAPlaceWalksThereFirst(GameTestHelper helper) {
		var tree = new GroundRestPlace("tree", "ground");
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("rub", 5, new GroundPastimes.All(List.of(
				new GroundPastimes.Idle(), new GroundPastimes.Paced())), tree)));
		var cow = new Cow(helper, plan, new Site(helper.absolutePos(TREE)));
		cow.routine.drives(0, 0, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.behaviour().equals("rub"), cow.routine.behaviour()
						+ ": " + cow.routine.reason()))
				.thenExecute(() -> helper.assertTrue(cow.mob.blockPosition().equals(helper.absolutePos(TREE)),
						"rubs at " + cow.mob.blockPosition() + ", not at the tree " + helper.absolutePos(TREE)))
				.thenSucceed();
	}

	/** With no bank within reach the pastime never starts, and the animal goes about its day. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aPastimeWithoutItsPlaceWaits(GameTestHelper helper) {
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("drink", 5, new GroundPastimes.All(List.of(
				new GroundPastimes.Paced(), new GroundPastimes.Near("bank", 48))), new GroundRestPlace("bank", "ground"))));
		var cow = new Cow(helper, plan, Site.NONE);
		cow.routine.drives(0, 0, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.seen.containsAll(Set.of(plan.wander().name(),
						plan.feed().action().name())), "so far " + cow.seen))
				.thenExecute(() -> helper.assertTrue(!cow.seen.contains("drink"), "drank: " + cow.seen))
				.thenSucceed();
	}

	/** Drives set without a due pastime take back one that was due, as they did with one pastime. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void drivesWithoutAPastimeClearThoseDue(GameTestHelper helper) {
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("rub", 5, new GroundPastimes.All(List.of(
				new GroundPastimes.Idle(), new GroundPastimes.Paced())), GroundRestPlace.ANYWHERE)));
		var cow = new Cow(helper, plan, Site.NONE);
		cow.routine.drives(0, 0, true);
		cow.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteFor(200, () -> helper.assertTrue(!cow.seen.contains("rub"), "played " + cow.seen))
				.thenSucceed();
	}

	/** Both due at once, one keeps the lookout while its group feeds, and the other takes its turn only after it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void oneAtATimeKeepsTheLookout(GameTestHelper helper) {
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("lookout", 5, new GroundPastimes.All(List.of(
				new GroundPastimes.Paced(), new GroundPastimes.NoneRunning("lookout", 32))), GroundRestPlace.ANYWHERE)));
		var one = new Cow(helper, plan, Site.NONE);
		var other = new Cow(helper, plan, Site.NONE, new Vec3(8.5, 2.0, 12.5));
		one.routine.drives(0, 0, true);
		other.routine.drives(0, 0, true);
		helper.onEachTick(() -> helper.assertTrue(!(one.routine.behaviour().equals("lookout")
				&& other.routine.behaviour().equals("lookout")), "both keep the lookout"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(one.seen.contains("lookout") && other.seen.contains("lookout"),
						one.seen + " and " + other.seen))
				.thenSucceed();
	}

	/** A clip that leaves the head free lets a calm animal lower it, but not while it keeps the lookout. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void keepsItsHeadUpOnWatch(GameTestHelper helper) {
		var watch = new GroundPlan.Pastime(new GroundPlan.Action("lookout", "alert", new GroundPlan.Duration(600, 600)), 0,
				new GroundPastimes.Idle(), GroundRestPlace.ANYWHERE);
		var sentry = new Cow(helper, CattlePlan.PLAN.withPastimes(List.of(watch.watching())), Site.NONE,
				new Vec3(12.5, 2.0, 12.5), Species.PLAINS_ZEBRA);
		var idler = new Cow(helper, CattlePlan.PLAN.withPastimes(List.of(watch)), Site.NONE,
				new Vec3(8.5, 2.0, 12.5), Species.PLAINS_ZEBRA);
		sentry.routine.drives(0, 0, true);
		idler.routine.drives(0, 0, true);
		// One that had its head down as the watch began raises it on the next tick.
		int[] onWatch = {0};
		helper.onEachTick(() -> {
			onWatch[0] = sentry.routine.behaviour().equals("lookout") ? onWatch[0] + 1 : 0;
			helper.assertTrue(onWatch[0] <= 2 || sentry.mob.headUp(), "the sentry looks at the ground");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(idler.routine.behaviour().equals("lookout") && !idler.mob.headUp(),
						"the idler never looks down"))
				.thenIdle(400)
				.thenExecute(() -> helper.assertTrue(sentry.seen.contains("lookout"), "no lookout: " + sentry.seen))
				.thenSucceed();
	}

	/** It waits for a member of its group to feed, and alone it never starts. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aLookoutWaitsForAFeedingGroup(GameTestHelper helper) {
		var plan = CattlePlan.PLAN.withPastimes(List.of(pastime("lookout", 5, new GroundPastimes.All(List.of(
				new GroundPastimes.Paced(), new GroundPastimes.GroupFeeds(32))), GroundRestPlace.ANYWHERE)));
		var one = new Cow(helper, plan, Site.NONE);
		one.routine.drives(0, 0, true);
		helper.startSequence()
				.thenExecuteFor(200, () -> helper.assertTrue(!one.seen.contains("lookout"), "alone: " + one.seen))
				.thenExecute(() -> new Cow(helper, CattlePlan.PLAN, Site.NONE, new Vec3(8.5, 2.0, 12.5)).routine
						.drives(1, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(one.seen.contains("lookout"), "with one that feeds: " + one.seen))
				.thenSucceed();
	}

	/** A place at one block, or none. */
	private record Site(BlockPos tree) implements GroundSite {
		static final Site NONE = new Site(null);

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return Set.of("grass");
		}

		@Override
		public GroundRestPlace.Observation place(Level level, BlockPos feet) {
			return feet.equals(tree) ? new GroundRestPlace.Observation("tree", "ground") : null;
		}
	}

	private static final class Cow {
		final Grazer mob;
		final GroundRoutine routine;
		/** Every behaviour it showed, in the order it first did. */
		final Set<String> seen = new LinkedHashSet<>();
		long dayTime = LabAnimal.DAY;

		Cow(GameTestHelper helper, GroundPlan plan, Site site) {
			this(helper, plan, site, new Vec3(12.5, 2.0, 12.5));
		}

		Cow(GameTestHelper helper, GroundPlan plan, Site site, Vec3 at) {
			this(helper, plan, site, at, Species.CATTLE);
		}

		/** Another grazer by the same plan, for a clip that cattle have not. */
		Cow(GameTestHelper helper, GroundPlan plan, Site site, Vec3 at, EntityType<? extends Grazer> species) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(species, at);
			mob.manual();
			routine = new GroundRoutine(plan, mob, site, 1);
			helper.onEachTick(() -> {
				routine.tick(dayTime);
				seen.add(routine.behaviour());
			});
		}
	}
}
