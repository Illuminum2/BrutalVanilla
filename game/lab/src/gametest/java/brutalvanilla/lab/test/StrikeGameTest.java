package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.StrikeDriver;
import brutalvanilla.kit.StrikeFeed;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The strike feed in the world (#450): {@link StrikeDriver} on a walker at a shallow pool and a swimmer in a deep one.
 * The pool's floor carries the lab's {@code water_catch} mark. The cow stands in for the heron, with its graze for the strike and for eating the catch; the capybara for the pike,
 * sitting for the lurk and alert for the attack.
 */
public final class StrikeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	/** The pool: 5 by 5 blocks, its east side at {@link #POOL_TO}. */
	private static final int POOL_FROM = 14, POOL_TO = 18;
	private static final Vec3 ON_LAND = new Vec3(6.5, FLOOR_Y + 1.0, 16.5);
	private static final Vec3 IN_POOL = new Vec3(16.5, FLOOR_Y, 16.5);
	private static final StrikeFeed.Plan WADER = wader(null, "graze", null, "graze", 2 * SECOND);
	private static final StrikeFeed.Plan FISH = new StrikeFeed.Plan("fish", 0.3, null,
			new GroundFood.Source("water_catch", Set.of("water")), "swim", 1.3F, 2, hold(2 * SECOND), "sit", "alert",
			null);

	/** Hungry on land: it walks to the shallows, waits, strikes, eats the catch and is fed. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void walksToTheShallowsStrikesAndIsFed(GameTestHelper helper) {
		var cow = Fisher.walker(helper, WADER, ON_LAND, 1);
		Vec3 start = cow.mob.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.acts("graze") && cow.mob.isHeld(), "not waiting: " + cow.trace))
				.thenExecute(() -> {
					helper.assertTrue(cow.mob.position().distanceTo(start) > 3, "did not walk: " + cow.trace);
					helper.assertTrue(cow.mob.position().distanceTo(helper.absoluteVec(IN_POOL)) < 5,
							"waits away from the pool: " + cow.trace);
					helper.assertFalse(cow.mob.isMoving(), "moves while it waits");
					helper.assertTrue(cow.hunger == 1, "fed before the strike");
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.hunger == 0 && !cow.driver.active(),
						"not fed: " + cow.trace))
				.thenExecute(() -> helper.assertTrue(cow.trace.stream().anyMatch(t -> t.contains("strikes"))
						&& cow.trace.stream().anyMatch(t -> t.contains("eating the catch")), "skipped a step: " + cow.trace))
				.thenWaitUntil(() -> helper.assertTrue(cow.mob.action() == null, "still acting: " + cow.trace))
				.thenSucceed();
	}

	/** Hungry in the water: it swims to no dry spot, lurks, attacks and is fed, afloat all the while. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSwimmerLurksAttacksAndIsFed(GameTestHelper helper) {
		var fish = Fisher.swimmer(helper, FISH, IN_POOL, 1);
		helper.onEachTick(() -> {
			if (fish.mob.tickCount > SECOND) {
				helper.assertTrue(fish.mob.isInWater(), "left the water: " + fish.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fish.acts("sit"), "not lurking: " + fish.trace))
				.thenWaitUntil(() -> helper.assertTrue(fish.acts("alert"), "no attack: " + fish.trace))
				.thenWaitUntil(() -> helper.assertTrue(fish.hunger == 0 && !fish.driver.active(),
						"not fed: " + fish.trace))
				.thenWaitUntil(() -> helper.assertTrue(fish.mob.action() == null, "still acting: " + fish.trace))
				.thenSucceed();
	}

	/** One that waits standing in the water takes the catch in its mouth and eats it on dry ground. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theBearCarriesItsCatchToTheBank(GameTestHelper helper) {
		var bear = Fisher.bear(helper, new StrikeFeed.Plan("fish", 0.3, null,
				new GroundFood.Source("water_catch", Set.of("shallows")), "walk", 0.5F, 2, hold(2 * SECOND), "pounce",
				null, "eat_ground").in("shallows"), IN_POOL);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.acts("pounce") && bear.mob.isInWater(),
						"not waiting in the water: " + bear.trace))
				.thenWaitUntil(() -> helper.assertTrue(bear.mob.carried() == EntityTypes.SALMON,
						"carries nothing: " + bear.trace))
				.thenWaitUntil(() -> helper.assertTrue(bear.acts("eat_ground"), "does not eat: " + bear.trace))
				.thenExecute(() -> {
					BlockPos under = bear.mob.blockPosition().below();
					helper.assertTrue(!bear.mob.isInWater() && !helper.getLevel().getFluidState(under).is(FluidTags.WATER),
							"eats at or over the water: " + helper.relativeVec(bear.mob.position()) + " " + bear.trace);
					Vec3 ahead = bear.mob.position().add(Vec3.directionFromRotation(0, bear.mob.getYRot()));
					Vec3 pool = helper.absoluteVec(IN_POOL);
					helper.assertTrue(ahead.distanceTo(pool) > bear.mob.position().distanceTo(pool),
							"eats turned back to the water: " + bear.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(bear.hunger == 0 && !bear.driver.active(),
						"not fed: " + bear.trace))
				.thenExecute(() -> helper.assertTrue(bear.mob.carried() == null, "still holds it"))
				.thenSucceed();
	}

	/** Fed, beside the water: it does not start. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void aFedOneDoesNotStart(GameTestHelper helper) {
		var cow = Fisher.walker(helper, WADER, ON_LAND, 0);
		Vec3 start = cow.mob.position();
		helper.onEachTick(() -> helper.assertFalse(cow.driver.active() || cow.mob.action() != null,
				"started: " + cow.trace));
		helper.startSequence()
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(cow.mob.position().distanceTo(start) < 0.5
						&& cow.driver.reason().equals("not hungry enough to fish"), "moved or said " + cow.trace))
				.thenSucceed();
	}

	/** Water with nothing to catch, the pool's mark taken away: no spot. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void doesNotFishUnmarkedWater(GameTestHelper helper) {
		var cow = Fisher.walker(helper, WADER, ON_LAND, 1);
		for (int x = POOL_FROM; x <= POOL_TO; x++) {
			for (int z = POOL_FROM; z <= POOL_TO; z++) {
				helper.setBlock(x, FLOOR_Y - 1, z, Blocks.DIRT);
			}
		}
		helper.startSequence()
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(!cow.driver.active() && cow.hunger == 1
						&& cow.driver.reason().equals("no water_catch spot sensed"), "said " + cow.trace))
				.thenSucceed();
	}

	/** The heron's start: only from the shallows, where it wades to the spot at its feet and strikes. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void startsOnlyFromItsZone(GameTestHelper helper) {
		var cow = Fisher.walker(helper, wader("shallows", "graze", null, null, SECOND), ON_LAND, 1);
		helper.startSequence()
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(!cow.driver.active()
							&& cow.driver.reason().equals("fishes only from shallows, not from ground"),
							"said " + cow.trace);
					Vec3 pool = helper.absoluteVec(IN_POOL);
					cow.mob.snapTo(pool.x, pool.y, pool.z);
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.hunger == 0, "not fed: " + cow.trace))
				.thenSucceed();
	}

	/** Its water lies behind a wall: it gives the spots up, stands still and does not try again at once. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void givesUpASpotItCannotGetTo(GameTestHelper helper) {
		var cow = Fisher.walker(helper, WADER, ON_LAND, 1);
		for (int x = POOL_FROM - 2; x <= POOL_TO + 2; x++) {
			for (int z = POOL_FROM - 2; z <= POOL_TO + 2; z++) {
				if (x == POOL_FROM - 2 || x == POOL_TO + 2 || z == POOL_FROM - 2 || z == POOL_TO + 2) {
					for (int y = 1; y <= 3; y++) {
						helper.setBlock(x, FLOOR_Y + y, z, Blocks.STONE);
					}
				}
			}
		}
		Vec3 start = cow.mob.position();
		helper.onEachTick(() -> helper.assertTrue(cow.mob.action() == null, "waits behind a wall: " + cow.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.trace.stream().anyMatch(t -> t.contains("gave up")),
						"did not give up: " + cow.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(!cow.driver.active() && cow.hunger == 1
						&& cow.mob.position().distanceTo(start) < 3, "still after it: " + cow.trace))
				.thenSucceed();
	}

	/** Stopped while it waits: the clip is cut, so it does not play its strike, and it keeps its hunger. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void stopEndsTheWaitWithoutTheStrike(GameTestHelper helper) {
		var cow = Fisher.walker(helper, wader(null, "graze", null, null, 20 * SECOND), ON_LAND, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.acts("graze") && cow.mob.isHeld(), "not waiting: " + cow.trace))
				.thenExecute(() -> {
					cow.paused = true;
					cow.driver.stop("a threat");
					helper.assertTrue(cow.mob.action() == null && !cow.mob.hasWaiting() && !cow.mob.isMoving()
							&& cow.mob.getNavigation().isDone(), "left something: " + cow.trace);
					helper.assertTrue(!cow.driver.active() && cow.driver.reason().equals("a threat")
							&& cow.driver.behaviour().equals("idle") && cow.hunger == 1, "not ended");
				})
				.thenSucceed();
	}

	/** Stopped on the way: it stops walking. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stopEndsTheWalk(GameTestHelper helper) {
		var cow = Fisher.walker(helper, WADER, ON_LAND, 1);
		Vec3[] at = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!cow.driver.gait().equals("stand"), "not walking: " + cow.trace))
				.thenExecute(() -> {
					cow.paused = true;
					cow.driver.stop("a threat");
					helper.assertTrue(cow.driver.gait().equals("stand"), "still walking");
				})
				.thenIdle(SECOND)
				.thenExecute(() -> at[0] = cow.mob.position())
				.thenIdle(SECOND)
				.thenExecute(() -> helper.assertTrue(cow.mob.position().distanceTo(at[0]) < 0.1, "walked on"))
				.thenSucceed();
	}

	/** Bitten while it lurks: the feed ends by itself, with no clip left, and it keeps its hunger. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitEndsIt(GameTestHelper helper) {
		var fish = Fisher.swimmer(helper, new StrikeFeed.Plan("fish", 0.3, null, FISH.source(), "swim", 1.3F, 2,
				hold(20 * SECOND), "sit", "alert", null), IN_POOL, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fish.acts("sit"), "not lurking: " + fish.trace))
				.thenExecute(() -> {
					Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(16.5, FLOOR_Y + 1.0, POOL_TO + 1.5));
					fish.mob.hurtServer(helper.getLevel(), fish.mob.damageSources().mobAttack(wolf), 1.0F);
				})
				.thenWaitUntil(() -> helper.assertTrue(!fish.driver.active(), "fished on: " + fish.trace))
				.thenExecute(() -> helper.assertTrue(fish.driver.reason().equals("hit by wolf")
						&& fish.mob.action() == null && !fish.mob.hasWaiting() && fish.hunger == 1,
						"left something: " + fish.trace))
				.thenSucceed();
	}

	/** A swimmer in water of another zone: it swims to its spot and only then lurks. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSwimmerSwimsToItsSpot(GameTestHelper helper) {
		var fish = Fisher.shelfSwimmer(helper, deepFisher(20 * SECOND), 1);
		Vec3 start = fish.mob.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fish.driver.gait().equals("swim"), "not swimming: " + fish.trace))
				.thenWaitUntil(() -> helper.assertTrue(fish.acts("graze"), "not lurking: " + fish.trace))
				.thenExecute(() -> helper.assertTrue(fish.mob.position().distanceTo(start) > 3 && fish.mob.isInWater()
						&& fish.driver.gait().equals("stand"), "lurks at " + helper.relativeVec(fish.mob.position())
								+ ": " + fish.trace))
				.thenSucceed();
	}

	/** A wall in the water before its spot: it swims at it, gives the spot up and keeps its hunger. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aSwimmerGivesUpASpotBehindAWall(GameTestHelper helper) {
		var fish = Fisher.shelfSwimmer(helper, deepFisher(2 * SECOND), 1);
		for (int z = POOL_FROM; z <= POOL_TO; z++) {
			for (int y = FLOOR_Y - 2; y <= FLOOR_Y + 3; y++) {
				helper.setBlock(POOL_FROM - 1, y, z, Blocks.STONE);
			}
		}
		helper.onEachTick(() -> helper.assertTrue(fish.mob.action() == null, "lurks behind a wall: " + fish.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fish.trace.stream().anyMatch(t -> t.contains("gave up")),
						"did not give up: " + fish.trace))
				.thenExecute(() -> helper.assertTrue(fish.hunger == 1, "fed: " + fish.trace))
				.thenSucceed();
	}

	/** Fishes only deeper water than the shelf it starts on; the cow's body, as the shelf is shallows to it. */
	private static StrikeFeed.Plan deepFisher(int hold) {
		return new StrikeFeed.Plan("fish", 0.3, null, FISH.source(), "swim", 1.3F, 2, hold(hold), "graze", null, null);
	}

	private static StrikeFeed.Plan wader(@Nullable String startZone, String wait, @Nullable String strike,
			@Nullable String finish, int hold) {
		return new StrikeFeed.Plan("feed", 0.3, startZone,
				new GroundFood.Source("water_catch", Set.of("shallows")), "walk", 0.8F, 2, hold(hold), wait, strike,
				finish);
	}

	private static GroundPlan.Duration hold(int ticks) {
		return new GroundPlan.Duration(ticks, ticks);
	}

	/** An animal whose strike feed the test ticks itself, with the hunger it keeps. */
	private static final class Fisher {
		final Grazer mob;
		final StrikeDriver driver;
		double hunger;
		boolean paused;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		static Fisher walker(GameTestHelper helper, StrikeFeed.Plan plan, Vec3 at, double hunger) {
			return new Fisher(helper, Species.CATTLE, plan, at, hunger, 1, false);
		}

		static Fisher swimmer(GameTestHelper helper, StrikeFeed.Plan plan, Vec3 at, double hunger) {
			return new Fisher(helper, Species.CAPYBARA, plan, at, hunger, 3, true);
		}

		static Fisher bear(GameTestHelper helper, StrikeFeed.Plan plan, Vec3 at) {
			return new Fisher(helper, Species.BEAR, plan, at, 1, 1, false);
		}

		/** A swimming cow on a shelf one block deep, west of the deep pool. */
		static Fisher shelfSwimmer(GameTestHelper helper, StrikeFeed.Plan plan, double hunger) {
			Fisher cow = new Fisher(helper, Species.CATTLE, plan, new Vec3(7.5, FLOOR_Y + 1.0, 16.5), hunger, 3, true);
			for (int x = 6; x < POOL_FROM; x++) {
				for (int z = POOL_FROM; z <= POOL_TO; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.WATER);
				}
			}
			return cow;
		}

		boolean acts(String clip) {
			return mob.action() != null && mob.action().name().equals(clip);
		}

		private Fisher(GameTestHelper helper, EntityType<Grazer> type, StrikeFeed.Plan plan, Vec3 at, double hunger,
				int depth, boolean swims) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
					helper.setBlock(x, FLOOR_Y - depth, z, pool ? Blocks.WOOL.lightBlue() : Blocks.DIRT);
					for (int y = FLOOR_Y; y > FLOOR_Y - depth; y--) {
						helper.setBlock(x, y, z, pool ? Blocks.WATER : y == FLOOR_Y ? Blocks.GRASS_BLOCK : Blocks.DIRT);
					}
				}
			}
			mob = helper.spawnWithNoFreeWill(type, swims ? at.add(0, -1, 0) : at);
			mob.manual();
			this.hunger = hunger;
			driver = new StrikeDriver(plan, mob, Marks.SITE, 16, swims, 1);
			helper.onEachTick(() -> {
				if (paused) {
					return;
				}
				this.hunger = driver.tick(this.hunger);
				String now = driver.behaviour() + " " + driver.gait() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}
	}
}
