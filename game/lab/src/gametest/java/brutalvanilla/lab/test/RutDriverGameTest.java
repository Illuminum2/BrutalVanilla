package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.RutDriver;
import brutalvanilla.kit.RutDriver.Traits;
import brutalvanilla.kit.RutEncounter;
import brutalvanilla.kit.RutEncounter.End;
import brutalvanilla.kit.RutEncounter.Other;
import brutalvanilla.kit.RutEncounter.Role;
import brutalvanilla.kit.RutEncounter.Slot;
import brutalvanilla.kit.RutEncounter.Starts;
import brutalvanilla.kit.RutEncounter.Step;
import brutalvanilla.kit.RutEncounter.Until;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rut fights on the server: two animals under manual control, so their routines do not run, each with its own
 * {@link RutDriver} that the test ticks as the ground routine will. The plans are what {@code tools/rut_plan.py} writes
 * ({@code tests/test_rut_plan.py}), but for the length of the bison's attack. Forms, masses, urges and the season are
 * the test's: nothing in the game gives them yet.
 */
public final class RutDriverGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 41;
	private static final int SECOND = 20;
	private static final int ATTACK = 100;
	private static final Until DONE = new Until.ActionDone();
	private static final RutDriver.Plan BISON = plan(24, Set.of("summer", "autumn"), 0.7, List.of(
			new Step(Role.BOTH, new Slot(true, "warn"), DONE),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(true, "attack"), new Until.Time(new Duration(ATTACK, ATTACK))),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))));
	private static final RutDriver.Plan MUSK_OX = plan(32, Set.of("summer"), 0.7, List.of(
			new Step(Role.SELF, new Slot(true, "warn"), DONE),
			new Step(Role.OTHER, new Slot(true, "warn"), DONE),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Beyond(16)),
			new Step(Role.BOTH, new Slot(false, "run"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(true, "attack"), DONE),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))));
	private static final RutDriver.Plan RED_DEER = plan(32, Set.of("autumn"), 0.7, List.of(
			new Step(Role.SELF, new Slot(true, "roar"), DONE),
			new Step(Role.OTHER, new Slot(true, "roar"), DONE),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(true, "clash"), new Until.Time(new Duration(80, 200))),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))));
	private static final RutDriver.Plan REINDEER = plan(32, Set.of("autumn"), 0.6, List.of(
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Within(2)),
			new Step(Role.BOTH, new Slot(false, "walk"), new Until.Time(new Duration(80, 200))),
			new Step(Role.LIGHTER, new Slot(false, "run"), new Until.Moved(16))));
	private static final Traits HEAVY = new Traits("main", 600, 0.8), LIGHT = new Traits("main", 500, 0.8);

	/** A clip played again and again for a time, by both; the shared fight counts each game tick once. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void bisonFightThroughAllSteps(GameTestHelper helper) {
		Pair pair = fights(helper, LabMod.BISON, BISON, Season.SUMMER, Set.of("warn", "attack"), Set.of("warn", "attack"));
		helper.onEachTick(() -> {
			if (pair.a.driver.lastEnd() == End.DONE) {
				helper.assertTrue(pair.steps[2] == ATTACK, "attacked for " + pair.steps[2] + " ticks");
			}
		});
	}

	/** They back off from each other first, then meet at a run. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48)
	public void muskOxenBackOffAndRunAtEachOther(GameTestHelper helper) {
		fights(helper, Species.MUSK_OX, MUSK_OX, Season.SUMMER, Set.of("warn", "attack"), Set.of("warn", "attack"));
	}

	/** A clip with a loop section, held for a time. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 48)
	public void redDeerRoarInTurnAndLockAntlers(GameTestHelper helper) {
		fights(helper, Species.RED_DEER, RED_DEER, Season.AUTUMN, Set.of("roar", "clash"), Set.of("roar", "clash"));
	}

	/** No clip at all: they push at a walk. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void reindeerPushAtAWalk(GameTestHelper helper) {
		fights(helper, Species.REINDEER, REINDEER, Season.AUTUMN, Set.of(), Set.of());
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48)
	public void bisonStayOnTheirSidesOfLava(GameTestHelper helper) {
		stayOnTheirSides(helper, LabMod.BISON, BISON, Season.SUMMER);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48)
	public void muskOxenStayOnTheirSidesOfLava(GameTestHelper helper) {
		stayOnTheirSides(helper, Species.MUSK_OX, MUSK_OX, Season.SUMMER);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48)
	public void redDeerStayOnTheirSidesOfLava(GameTestHelper helper) {
		stayOnTheirSides(helper, Species.RED_DEER, RED_DEER, Season.AUTUMN);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 48)
	public void reindeerStayOnTheirSidesOfLava(GameTestHelper helper) {
		stayOnTheirSides(helper, Species.REINDEER, REINDEER, Season.AUTUMN);
	}

	/** Where the lava ends short of the floor's edge, they meet round it and fight. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48)
	public void redDeerMeetRoundLava(GameTestHelper helper) {
		Pair pair = new Pair(helper, Species.RED_DEER, RED_DEER, Season.AUTUMN, HEAVY, LIGHT);
		lava(helper, pair, 23);
		helper.succeedWhen(() -> helper.assertTrue(pair.steps[3] > 0, "no clash: " + pair));
	}

	/** They see each other across a strip of lava with no way round: they threaten, but neither walks into it. */
	private static void stayOnTheirSides(GameTestHelper helper, EntityType<? extends LabAnimal> type, RutDriver.Plan plan,
			Season season) {
		Pair pair = new Pair(helper, type, plan, season, HEAVY, LIGHT);
		lava(helper, pair, FLOOR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pair.step() >= 0, "no fight: " + pair))
				.thenExecuteFor(1000, () -> {})
				.thenSucceed();
	}

	/** A strip two wide between them, as far as {@code end}. */
	private static void lava(GameTestHelper helper, Pair pair, int end) {
		for (int x = 20; x <= 21; x++) {
			for (int z = 0; z < end; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, Blocks.LAVA);
			}
		}
		helper.onEachTick(() -> {
			for (Fighter one : List.of(pair.a, pair.b)) {
				helper.assertTrue(!one.mob.isInLava() && one.mob.isAlive(), "in the lava at "
						+ helper.relativeVec(one.mob.position()) + ": " + pair);
			}
		});
	}

	/** The heavier finds the lighter; every step comes in order, the lighter one leaves and both are free. */
	private static Pair fights(GameTestHelper helper, EntityType<? extends LabAnimal> type, RutDriver.Plan plan,
			Season season, Set<String> heavyClips, Set<String> lightClips) {
		Pair pair = new Pair(helper, type, plan, season, HEAVY, LIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pair.a.driver.lastEnd() != null, "still fighting: " + pair))
				.thenExecute(() -> {
					helper.assertTrue(pair.a.driver.lastEnd() == End.DONE && pair.b.driver.lastEnd() == End.DONE,
							"ended " + pair);
					for (int step = 0; step < pair.steps.length; step++) {
						helper.assertTrue(pair.steps[step] > 0, "never in step " + step + ": " + pair);
					}
					helper.assertTrue(pair.a.clips.equals(heavyClips) && pair.b.clips.equals(lightClips),
							"clips " + pair.a.clips + " and " + pair.b.clips);
					// A lunge may overlap them, but they never pass through each other.
					helper.assertTrue(pair.nearest > 0.5, "came as near as " + pair.nearest);
					LabMod.LOGGER.info("rut fight of {}: {}", type, pair);
					double off = pair.a.mob.distanceTo(pair.b.mob);
					helper.assertTrue(off > 12, "the lighter is only " + off + " off");
				})
				.thenExecuteAfter(4 * SECOND, pair::assertFree)
				.thenExecuteFor(2 * SECOND, pair::assertFree)
				.thenSucceed();
		return pair;
	}

	/** A hit on one, in the middle of the attack, frees both at once. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aHitInterruptsBoth(GameTestHelper helper) {
		Pair pair = new Pair(helper, LabMod.BISON, BISON, Season.AUTUMN, HEAVY, LIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pair.step() == 2 && isAction(pair.b.mob, "attack"),
						"not attacking: " + pair))
				.thenExecute(() -> {
					var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(2.5, 2, 2.5));
					pair.b.mob.hurtServer((ServerLevel) pair.b.mob.level(), pair.b.mob.damageSources().mobAttack(wolf), 1);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(pair.a.driver.lastEnd() == End.INTERRUPTED
						&& pair.b.driver.lastEnd() == End.INTERRUPTED, "ended " + pair))
				.thenExecuteAfter(SECOND, pair::assertFree)
				.thenExecuteFor(3 * SECOND, pair::assertFree)
				.thenSucceed();
	}

	/** The caller answers a threat with one while they walk up to each other: both stand free. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void stoppingOneFreesBoth(GameTestHelper helper) {
		Pair pair = new Pair(helper, LabMod.BISON, BISON, Season.AUTUMN, HEAVY, LIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pair.step() == 1 && pair.a.driver.gait().equals("walk"),
						"not walking up: " + pair))
				.thenExecute(() -> {
					pair.b.driver.stop();
					helper.assertTrue(pair.a.driver.lastEnd() == End.INTERRUPTED, "ended " + pair);
				})
				.thenExecuteFor(3 * SECOND, pair::assertFree)
				.thenSucceed();
	}

	/** One of them goes from the world: the other is free. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aLostRivalFreesTheOther(GameTestHelper helper) {
		Pair pair = new Pair(helper, LabMod.BISON, BISON, Season.AUTUMN, HEAVY, LIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pair.step() == 1, "not walking up: " + pair))
				.thenExecute(() -> pair.b.mob.discard())
				.thenExecuteAfter(3, () -> helper.assertTrue(pair.a.driver.lastEnd() == End.PARTNER_LOST, "ended " + pair))
				.thenExecuteFor(SECOND, pair.a::assertFree)
				.thenSucceed();
	}

	/** Out of season, in an unknown one, without urge, with unknown traits or another form nothing starts. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightInWinter(GameTestHelper helper) {
		staysCalm(helper, Season.WINTER, LIGHT);
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightInAnUnknownSeason(GameTestHelper helper) {
		staysCalm(helper, null, LIGHT);
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightWithoutTheOthersUrge(GameTestHelper helper) {
		staysCalm(helper, Season.AUTUMN, new Traits("main", 500, 0.7));
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightWithAnotherForm(GameTestHelper helper) {
		staysCalm(helper, Season.AUTUMN, new Traits("female", 500, 0.8));
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightWithUnknownTraits(GameTestHelper helper) {
		staysCalm(helper, Season.AUTUMN, null);
	}

	/** Each is asked where it stands: the other's season must fit too. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void noFightWhereTheOthersSeasonIsUnknown(GameTestHelper helper) {
		staysCalm(helper, new Pair(helper, LabMod.BISON, BISON, Season.AUTUMN, null, HEAVY, LIGHT));
	}

	private static void staysCalm(GameTestHelper helper, @Nullable Season season, @Nullable Traits other) {
		staysCalm(helper, new Pair(helper, LabMod.BISON, BISON, season, HEAVY, other));
	}

	private static void staysCalm(GameTestHelper helper, Pair pair) {
		helper.onEachTick(() -> {
			pair.assertFree();
			helper.assertTrue(pair.a.driver.lastEnd() == null, "fought: " + pair);
		});
		helper.runAfterDelay(3 * SECOND, helper::succeed);
	}

	private static RutDriver.Plan plan(double sight, Set<String> seasons, double urge, List<Step> steps) {
		var bulls = Set.of("main", "old");
		return new RutDriver.Plan("fight_rival", sight, new RutEncounter.Plan(new Starts(seasons, bulls, urge),
				new Other(true, bulls, 0.3), steps, 1200));
	}

	private static boolean isAction(AnimatedMob mob, String name) {
		return mob.action() != null && mob.action().name().equals(name);
	}

	/** One animal, its driver and the clips it played. */
	private static final class Fighter {
		private final GameTestHelper helper;
		private final LabAnimal mob;
		private final RutDriver driver;
		private final Set<String> clips = new TreeSet<>();

		private Fighter(GameTestHelper helper, Pair pair, LabAnimal mob, RutDriver.Plan plan, @Nullable Season season,
				@Nullable Traits traits) {
			this.helper = helper;
			this.mob = mob;
			driver = new RutDriver(plan, mob, new RutDriver.Inputs() {
				@Override
				public @Nullable Traits traits() {
					return traits;
				}

				@Override
				public @Nullable RutDriver driver(AnimatedMob other) {
					return other == pair.a.mob ? pair.a.driver : other == pair.b.mob ? pair.b.driver : null;
				}
			}, place -> season, new Random(1));
		}

		private void assertFree() {
			helper.assertTrue(!driver.fighting() && mob.action() == null && !mob.hasWaiting() && !mob.isMoving()
					&& mob.getNavigation().isDone(), "not free: " + driver.reason() + ", action " + mob.action());
		}
	}

	/** Two animals 8 blocks apart, the heavier first; each ticks its own driver every tick. */
	private static final class Pair {
		private final Fighter a, b;
		/** Game ticks spent in each step, and the nearest they came to each other. */
		private final int[] steps;
		private double nearest = Double.POSITIVE_INFINITY;

		private Pair(GameTestHelper helper, EntityType<? extends LabAnimal> type, RutDriver.Plan plan,
				@Nullable Season season, @Nullable Traits first, @Nullable Traits second) {
			this(helper, type, plan, season, season, first, second);
		}

		private Pair(GameTestHelper helper, EntityType<? extends LabAnimal> type, RutDriver.Plan plan,
				@Nullable Season seasonA, @Nullable Season seasonB, @Nullable Traits first, @Nullable Traits second) {
			for (int x = 0; x < FLOOR; x++) {
				for (int z = 0; z < FLOOR; z++) {
					helper.setBlock(x, 1, z, Blocks.STONE);
				}
			}
			steps = new int[plan.encounter().steps().size()];
			a = new Fighter(helper, this, spawn(helper, type, 16.5), plan, seasonA, first);
			b = new Fighter(helper, this, spawn(helper, type, 24.5), plan, seasonB, second);
			helper.onEachTick(() -> {
				for (Fighter one : List.of(a, b)) {
					if (one.mob.isAlive() && one.driver.tick() && one.mob.action() != null) {
						one.clips.add(one.mob.action().name());
					}
				}
				if (step() >= 0) {
					steps[step()]++;
					nearest = Math.min(nearest, a.mob.distanceTo(b.mob));
				}
			});
		}

		private static LabAnimal spawn(GameTestHelper helper, EntityType<? extends LabAnimal> type, double x) {
			LabAnimal mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 20.5));
			mob.manual();
			mob.getRandom().setSeed(1);
			return mob;
		}

		private int step() {
			return a.driver.encounter() == null ? -1 : a.driver.encounter().step();
		}

		private void assertFree() {
			a.assertFree();
			b.assertFree();
		}

		@Override
		public String toString() {
			return a.driver.reason() + " / " + b.driver.reason() + ", ticks in steps " + Arrays.toString(steps)
					+ ", nearest " + nearest;
		}
	}
}
