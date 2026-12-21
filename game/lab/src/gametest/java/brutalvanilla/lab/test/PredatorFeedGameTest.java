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

		Cow(GameTestHelper helper, GroundPlan.@Nullable Carrion carrion, Vec3 carcass) {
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
					cattle.feeds(), cattle.rest(), null, null, null, null, carrion);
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
			Vec3 at = carcass;
			return at == null || at.distanceTo(from) > within ? List.of()
					: List.of(new PredatorFeedDriver.Seen(1, at.x, at.y, at.z, GroundSite.GROUND, false, false));
		}
	}
}
