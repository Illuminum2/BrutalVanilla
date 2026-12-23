package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.kit.PredatorFeedDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The ground routine's carrion feed (#450): hungry, it walks to a carcass in its feed's reach, eats only standing at
 * it, and its hunger falls while it eats, so a meal cut short keeps the rest. The cow's body and clips, with its own
 * plan given a carrion feed in the shape #450 agreed (a hyena's {@code scavenge}, within 10 blocks instead of its 16 to
 * fit the pad) and no food of its own here, and a carcass the test lays down where the lab's mark would (#478).
 */
public final class PredatorFeedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final double REACH = 10;
	private static final int HOLD = 100;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);
	/** 8 blocks from where it starts, within its reach. */
	private static final Vec3 NEAR = new Vec3(14.5, 2.0, 12.5);
	/** 14 blocks off, and at least 11 from anywhere its short wander takes it. */
	private static final Vec3 FAR = new Vec3(20.5, 2.0, 12.5);
	private static final GroundPlan.Carrion SCAVENGE = new GroundPlan.Carrion(
			new GroundPlan.Action("scavenge", "graze", new GroundPlan.Duration(HOLD, HOLD)),
			new PredatorFeed.CarrionFeed("scavenge", 0.3, REACH, Set.of("ground")), CattlePlan.PLAN.wander().speed());

	/** Hungry, with a carcass 8 blocks off: it walks there, eats only at it, and its hunger falls until it is fed. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void walksToTheCarcassAndEatsOnlyThere(GameTestHelper helper) {
		var cow = new Cow(helper, SCAVENGE, NEAR);
		cow.routine.drives(0.8, 0, false);
		boolean[] walked = {false};
		double[] start = {Double.NaN};
		helper.onEachTick(() -> {
			if (!cow.routine.behaviour().equals("scavenge")) {
				return;
			}
			double off = cow.mob.position().distanceTo(cow.carcass);
			if (cow.mob.action() == null) {
				walked[0] |= off > 3;
			} else {
				helper.assertTrue(off <= PredatorFeed.AT_FOOD, "eats " + off + " blocks from the carcass: " + cow.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.eating(), "not eating: " + cow.trace))
				.thenExecute(() -> {
					helper.assertTrue(walked[0], "did not walk to it: " + cow.trace);
					start[0] = cow.routine.needs().hunger();
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.eating() && cow.routine.needs().hunger() < start[0] / 2,
						"hunger did not fall while it ate: " + cow.trace))
				.thenWaitUntil(() -> helper.assertTrue(!cow.routine.behaviour().equals("scavenge")
						&& cow.routine.needs().hunger() < 0.05, "not fed: " + cow.trace))
				.thenSucceed();
	}

	/** A carcass a block up beside it: a straight step would only push against the ledge, so it finds the way up. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aBearGetsUpALedgeToACarcass(GameTestHelper helper) {
		Grazer bear = hungryBear(helper, 12.8);
		for (int x = 14; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 2, z, Blocks.GRASS_BLOCK);
			}
		}
		helper.setBlock(15, 3, 12, Blocks.CARPET.pink());
		helper.succeedWhen(() -> helper.assertTrue(bear.needs().hunger() < 0.5, "not fed: " + bear.reason() + " at "
				+ helper.relativeVec(bear.position())));
	}

	/** The nearest carcass lies on a rock it cannot climb: it leaves that one alone and eats the other. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aBearLeavesACarcassItCannotGetTo(GameTestHelper helper) {
		Grazer bear = hungryBear(helper, 8.5);
		for (int x = 11; x <= 15; x++) {
			for (int z = 10; z <= 14; z++) {
				helper.setBlock(x, 2, z, Blocks.STONE);
				helper.setBlock(x, 3, z, Blocks.STONE);
			}
		}
		helper.setBlock(13, 4, 12, Blocks.CARPET.pink());
		helper.setBlock(4, 2, 20, Blocks.CARPET.pink());
		helper.succeedWhen(() -> helper.assertTrue(bear.needs().hunger() < 0.5, "not fed: " + bear.reason() + " at "
				+ helper.relativeVec(bear.position())));
	}

	private static Grazer hungryBear(GameTestHelper helper, double from) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer bear = helper.spawnWithNoFreeWill(Species.BEAR, new Vec3(from, 2, 12.5));
		bear.automatic("day");
		bear.drives(1, 0, false);
		return bear;
	}

	/** Hungry, with the only carcass beyond its feed's reach: it never feeds, and says why. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void noCarcassInReachItDoesNotFeed(GameTestHelper helper) {
		var cow = new Cow(helper, SCAVENGE, FAR);
		cow.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> helper.assertTrue(cow.mob.action() == null
				&& !cow.routine.behaviour().equals("scavenge"), "fed: " + cow.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().contains("no carcass within 10.0 blocks"),
						"no reason: " + cow.trace))
				.thenIdle(5 * SECOND)
				.thenSucceed();
	}

	/** The carcass goes while it eats: it stops, and keeps the hunger it had not yet eaten off. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aMealCutShortKeepsTheRestOfItsHunger(GameTestHelper helper) {
		var cow = new Cow(helper, SCAVENGE, NEAR);
		cow.routine.drives(0.8, 0, false);
		double[] start = {Double.NaN};
		double[] cut = {Double.NaN};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.eating(), "not eating: " + cow.trace))
				.thenExecute(() -> start[0] = cow.routine.needs().hunger())
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.needs().hunger() < start[0] * 0.7,
						"hunger did not fall: " + cow.trace))
				.thenExecute(() -> {
					cow.carcass = null;
					cut[0] = cow.routine.needs().hunger();
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.mob.action() == null
						&& !cow.routine.behaviour().equals("scavenge"), "still eating: " + cow.trace))
				.thenIdle(SECOND)
				.thenExecute(() -> {
					double hunger = cow.routine.needs().hunger();
					helper.assertTrue(hunger > cut[0] - 0.1 && hunger > 0.2 && hunger < start[0],
							"hunger " + hunger + " after a meal cut short at " + cut[0] + ": " + cow.trace);
					helper.assertTrue(cow.trace.stream().anyMatch(t -> t.contains("carcass gone")),
							"no reason: " + cow.trace);
				})
				.thenSucceed();
	}

	/**
	 * A plan whose only feed is carrion, as the spotted hyena's: with no carcass in reach it wanders and says why it
	 * goes hungry; once one lies in reach it walks there and eats it until fed.
	 */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void aPlanWhoseOnlyFeedIsCarrionEatsACarcass(GameTestHelper helper) {
		var night = CattlePlan.PLAN.rest();
		// Its rest tired or at night, so that the test can make it rest by day.
		var tiredOrNight = new GroundPlan.Rest(night.action(), night.tiredAbove(), night.time(), true, night.hurry(),
				night.wakeAbove(), night.at());
		var cow = new Cow(helper, List.of(), tiredOrNight, SCAVENGE, FAR);
		String rest = tiredOrNight.action().name();
		cow.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().contains("hungry but no carcass within"),
						"no reason: " + cow.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(cow.mob.action() == null, "fed: " + cow.trace);
					cow.carcass = helper.absoluteVec(NEAR);
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.eating(), "not eating: " + cow.trace))
				.thenExecute(() -> helper.assertTrue(cow.mob.position().distanceTo(cow.carcass) <= PredatorFeed.AT_FOOD,
						"eats away from the carcass: " + cow.trace))
				.thenWaitUntil(() -> helper.assertTrue(!cow.routine.behaviour().equals("scavenge")
						&& cow.routine.needs().hunger() < 0.05, "not fed: " + cow.trace))
				// Its other choices go on without a feed of their own.
				.thenExecute(() -> cow.routine.drives(0, 0.9, false))
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.behaviour().equals(rest)
						&& cow.mob.phase() == Phase.HOLD, "not resting: " + cow.trace))
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(cow.routine.behaviour().equals(rest), "rest ended: " + cow.trace))
				.thenSucceed();
	}

	/**
	 * While it walks to a carcass it asks its site for carcasses once a think, not each tick, as the lookup scans the
	 * world (#491's mark takes about 99 ms at a hyena's reach).
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void itLooksForCarcassesOnceAThinkWhileItWalks(GameTestHelper helper) {
		var cow = new Cow(helper, SCAVENGE, NEAR);
		cow.routine.drives(0.8, 0, false);
		int[] walking = {0};
		int[] lookups = {0};
		int[] before = {0};
		helper.onEachTick(() -> {
			if (cow.routine.behaviour().equals("scavenge") && cow.mob.action() == null) {
				walking[0]++;
				lookups[0] += cow.lookups - before[0];
			}
			before[0] = cow.lookups;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.eating(), "not eating: " + cow.trace))
				.thenExecute(() -> {
					helper.assertTrue(walking[0] >= 40, "walked only " + walking[0] + " ticks: " + cow.trace);
					helper.assertTrue(lookups[0] <= walking[0] / 5, lookups[0] + " lookups in " + walking[0]
							+ " ticks on its way: " + cow.trace);
				})
				.thenSucceed();
	}

	/** A plan with no carrion feed, as one that takes live prey: a carcass at its feet is not food to it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aPlanWithoutACarrionFeedIsNotFedCarrion(GameTestHelper helper) {
		var cow = new Cow(helper, null, START);
		cow.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> helper.assertTrue(cow.mob.action() == null, "fed: " + cow.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.routine.reason().contains("hungry but no grass here"),
						"no reason: " + cow.trace))
				.thenIdle(5 * SECOND)
				.thenSucceed();
	}

	/** A cow on a pad with no food of its own, whose routine the test ticks itself, with a carcass the test sets. */
	private static final class Cow implements GroundSite {
		final Grazer mob;
		final GroundRoutine routine;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();
		/** The carcass in world coordinates; null once it is gone. */
		@Nullable Vec3 carcass;
		/** How often its routine has asked for carcasses. */
		int lookups;

		Cow(GameTestHelper helper, GroundPlan.@Nullable Carrion carrion, Vec3 carcass) {
			this(helper, CattlePlan.PLAN.feeds(), CattlePlan.PLAN.rest(), carrion, carcass);
		}

		Cow(GameTestHelper helper, List<GroundPlan.Feed> feeds, GroundPlan.Rest rest,
				GroundPlan.@Nullable Carrion carrion, Vec3 carcass) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			this.carcass = helper.absoluteVec(carcass);
			var cattle = CattlePlan.PLAN;
			var wander = cattle.wander();
			// A short wander, so that it never comes within reach of the far carcass by itself.
			var plan = new GroundPlan(new GroundPlan.Wander(wander.name(), wander.gait(), wander.speed(), 3),
					feeds, rest, null, null, null, null, carrion);
			mob = helper.spawnWithNoFreeWill(Species.CATTLE, START);
			mob.manual();    // or its own routine starts on its first tick
			routine = new GroundRoutine(plan, mob, this, 1);
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.DAY);
				String now = routine.behaviour() + " " + routine.gait() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean eating() {
			return routine.behaviour().equals("scavenge") && mob.action() != null && mob.phase() == Phase.HOLD;
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return Set.of();
		}

		@Override
		public List<PredatorFeedDriver.Seen> carcasses(Level level, Vec3 from, double within) {
			lookups++;
			Vec3 at = carcass;
			return at == null || at.distanceTo(from) > within ? List.of()
					: List.of(new PredatorFeedDriver.Seen(1, at.x, at.y, at.z, GroundSite.GROUND, false, false));
		}
	}
}
