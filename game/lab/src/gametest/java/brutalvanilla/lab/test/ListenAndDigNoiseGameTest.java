package brutalvanilla.lab.test;

import brutalvanilla.kit.DigOut;
import brutalvanilla.kit.DigOutDriver;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.SandCatPlan;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The sand cat's listen as a pastime of its routine, and the noise of a dig. */
public final class ListenAndDigNoiseGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/** Hungry enough to listen and not yet to dig or hunt, it listens at night and gets up again. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aSandCatListensForAWhileAtNight(GameTestHelper helper) {
		var cat = new Cat(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.listens(), cat.routine.behaviour() + ": " + cat.routine.reason()))
				.thenWaitUntil(() -> helper.assertTrue(cat.mob.action() == null, "still listens"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void preyThatComesNearEndsItsListening(GameTestHelper helper) {
		var cat = new Cat(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.listens(), cat.routine.behaviour() + ": " + cat.routine.reason()))
				.thenExecute(() -> chicken(helper))
				.thenWaitUntil(() -> helper.assertTrue(cat.routine.reason().equals("prey nearby"), cat.routine.reason()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void withPreyNearItDoesNotStartToListen(GameTestHelper helper) {
		var cat = new Cat(helper);
		chicken(helper);
		// As hungry at every tick: more, and it would dig or hunt the chicken.
		helper.onEachTick(() -> cat.routine.drives(0.45, 0, true));
		helper.startSequence()
				.thenExecuteFor(200, () -> helper.assertTrue(!cat.routine.behaviour().equals("listen"), "listens"))
				.thenSucceed();
	}

	/** Over the thresholds of its hunt and its dig, with nothing to start them on, it walks and listens in turn. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40)
	public void aHungrySandCatWithNoPreyListensBetweenWalks(GameTestHelper helper) {
		var cats = List.of(new Cat(helper, START, 0.9, 1), new Cat(helper, START.add(8, 0, -6), 0.7, 2),
				new Cat(helper, START.add(10, 0, 6), 1.0, 3));
		var sequence = helper.startSequence();
		for (Cat cat : cats) {
			sequence.thenWaitUntil(() -> helper.assertTrue(cat.listened > 1 && cat.walkedSince,
					cat.listened + " times, " + cat.routine.behaviour() + ": " + cat.routine.reason()));
		}
		sequence.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aHungrySandCatHuntsPreyThatComesWhileItListens(GameTestHelper helper) {
		var cat = new Cat(helper, START, 0.9, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.listens(), cat.routine.behaviour() + ": " + cat.routine.reason()))
				.thenExecute(() -> chicken(helper))
				.thenWaitUntil(() -> helper.assertTrue(cat.routine.behaviour().equals("hunt"),
						cat.routine.behaviour() + ": " + cat.routine.reason()))
				.thenSucceed();
	}

	/** An ocelot freezes at a noise; the badger beside it is digging a rabbit out. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theNoiseOfADigIsHeard(GameTestHelper helper) {
		grass(helper);
		BlockPos hole = new BlockPos(14, 2, 12);
		Block burrow = Blocks.CARPET.brown();
		helper.setBlock(hole, burrow);
		Grazer badger = helper.spawnWithNoFreeWill(Species.BADGER, START);
		badger.manual();
		helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, Vec3.atBottomCenterOf(hole)).manual();
		GroundSite site = new GroundSite() {
			@Override
			public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
				return level.getBlockState(feet).is(burrow) ? new GroundRestPlace.Observation("burrow", "burrow") : null;
			}
		};
		var plan = new DigOut(new DigOut.Dig("dig_out", 0.5, 16, "badger", new Gait("walk", 0.5F),
				List.of(new DigOut.Diet(0.05, 2, List.of(), List.of(), false)),
				new Action("dig_out", "dig", new Duration(400, 400)), "attack"),
				new Action("eat_kill", "eat_ground", new Duration(60, 60))).heard();
		var driver = new DigOutDriver(plan, badger, other -> other.getType() == Species.EUROPEAN_RABBIT
				? new HuntRoutine.Profile("european_rabbit", "burrower", 1.6, Set.of("mammal", "rodent"), Set.of(), 7.3F,
						Set.of("burrow"))
				: null, site, 1);
		Grazer ocelot = helper.spawnWithNoFreeWill(Species.OCELOT, new Vec3(14.5, 2.0, 17.5));
		ocelot.automatic("morning");
		helper.onEachTick(() -> driver.tick(0.8));
		helper.succeedWhen(() -> helper.assertTrue(driver.phase() == DigOut.Phase.DIG
				&& ocelot.reason().equals("a noise nearby"), driver.phase() + ", " + ocelot.behaviour() + ": " + ocelot.reason()));
	}

	private static void chicken(GameTestHelper helper) {
		helper.spawnWithNoFreeWill(Species.CHICKEN, START.add(8, 0, 0)).manual();
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** A sand cat whose routine the test ticks itself at night, with listen its only pastime and due. */
	private static final class Cat {
		final Grazer mob;
		final GroundRoutine routine;
		/** How often it began to listen, and whether it walked after the first time. */
		int listened;
		boolean walkedSince;
		private boolean listening;

		/** Below the 0.5 at which the dig comes first; hunger fills slowly enough to choose listen before then. */
		Cat(GameTestHelper helper) {
			this(helper, START, 0.45, 1);
		}

		Cat(GameTestHelper helper, Vec3 start, double hunger, long seed) {
			grass(helper);
			mob = helper.spawnWithNoFreeWill(Species.SAND_CAT, start);
			mob.manual();
			var plan = SandCatPlan.PLAN.withPastimes(SandCatPlan.PLAN.pastimes().stream()
					.filter(p -> p.action().name().equals("listen")).toList());
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS, other -> other.getType() == Species.CHICKEN
					? new HuntRoutine.Profile("chicken", "ground_bird", 2, Set.of("bird"), Set.of(), 3.0F, Set.of())
					: null, seed);
			routine.drives(hunger, 0, true);
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.NIGHT);
				boolean now = routine.behaviour().equals("listen");
				listened += now && !listening ? 1 : 0;
				walkedSince |= listened > 0 && routine.behaviour().equals("wander");
				listening = now;
			});
		}

		boolean listens() {
			return routine.behaviour().equals("listen") && mob.phase() == MobAnimation.Phase.HOLD;
		}
	}
}
