package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.SwimDriver;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A swimmer's tick (#448) drives {@link SwimRoutine} in a pool: it wanders inside the water, feeds on water plants,
 * rests at night and swims back from the bank. The capybara's body and clips, with a routine built here in the shape
 * the compiler is to emit for a swimmer such as the green sea turtle: wander in {@code water}, a feed on
 * {@code water_plants}, a rest tired or at night ({@code any}).
 */
public final class SwimGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	/** The pool: 11 by 11 blocks in the middle of the pad, 3 deep, with grass round it. */
	private static final int POOL_FROM = 7, POOL_TO = 17, POOL_DEPTH = 3;
	/** A second pond, 4 by 5 blocks west of the pool's bank, as deep as the pool; only one test digs it. */
	private static final int POND_FROM_X = 0, POND_TO_X = 3, POND_FROM_Z = 15, POND_TO_Z = 19;
	private static final Vec3 IN_POOL = new Vec3(12.5, FLOOR_Y + 1.0, 12.5);
	private static final GroundFood.Source PLANTS = new GroundFood.Source("water_plants", Set.of("shallows", "water"));
	private static final SwimRoutine ROUTINE = new SwimRoutine(Set.of("water"), 6,
			new SwimRoutine.Feed(action("graze", 80), new GroundFood(List.of(new GroundFood.Diet("water_plants", null))),
					PLANTS, 0.3),
			new SwimRoutine.Rest(action("sleep", 200), 0.6, SwimRoutine.RestRule.TIRED_OR_WINDOW, null));
	/** Water plants wherever there is water. */
	private static final GroundSite PLANTED = new GroundSite() {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return level.getFluidState(feet).isEmpty() ? Set.of() : Set.of(PLANTS.name());
		}
	};

	/** Neither hungry nor tired, by day: it swims about and never leaves the water. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void wandersInsideTheWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.DAY);
		Vec3 start = swimmer.mob.position();
		helper.onEachTick(() -> {
			if (swimmer.mob.tickCount > SECOND) {
				helper.assertTrue(swimmer.driver.zone().equals("water"), "left the water: " + swimmer.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(horizontal(swimmer.mob.position(), start) > 3,
						"stayed near the start: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.trace.stream().anyMatch(t -> t.contains(" wander:")),
						"no wander: " + swimmer.trace))
				.thenSucceed();
	}

	/** Hungry among water plants: it feeds, and the meal ends its hunger. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void feedsOnWaterPlants(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, PLANTED, 1, 0, LabAnimal.DAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"),
						"chose " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.needs().hunger() < 0.3,
						"still hungry: " + swimmer.trace))
				.thenSucceed();
	}

	/** Not tired, at night: its rest's {@code any} starts it, in the water. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void restsAtNight(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.NIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("sleep"),
						"chose " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.driver.zone().equals("water"), "rests out of the water"))
				.thenSucceed();
	}

	/** On the bank three blocks from the pool: it heads back and swims again. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void swimsBackFromTheBank(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, new Vec3(POOL_FROM - 2.5, FLOOR_Y + 1.0, 12.5), GroundSite.GRASS, 0, 0,
				LabAnimal.DAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.trace.stream().anyMatch(t -> t.contains("back")),
						"did not head back: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.zone().equals("water"),
						"not in the water: " + swimmer.trace))
				.thenSucceed();
	}

	/**
	 * On the bank heading for the pool, which dries up on the way: it drops that return, finds the pond on its other
	 * side, swims there and goes on with its routine (#466 review).
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void findsOtherWaterWhenItsReturnFails(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, new Vec3(POOL_FROM - 2.5, FLOOR_Y + 1.0, 12.5), GroundSite.GRASS, 0, 0,
				LabAnimal.DAY);
		// A pond beside it, farther than the pool's edge, so the first return heads for the pool.
		for (int x = POND_FROM_X; x <= POND_TO_X; x++) {
			for (int z = POND_FROM_Z; z <= POND_TO_Z; z++) {
				for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
					helper.setBlock(x, y, z, Blocks.WATER);
				}
			}
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("back to the water"),
						"did not head back: " + swimmer.trace))
				.thenExecute(() -> {
					for (int x = POOL_FROM; x <= POOL_TO; x++) {
						for (int z = POOL_FROM; z <= POOL_TO; z++) {
							for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
								helper.setBlock(x, y, z, y == FLOOR_Y ? Blocks.GRASS_BLOCK : Blocks.DIRT);
							}
						}
					}
				})
				.thenWaitUntil(() -> {
					Vec3 at = swimmer.mob.position();
					Vec3 a = helper.absoluteVec(new Vec3(POND_FROM_X, 0, POND_FROM_Z));
					Vec3 b = helper.absoluteVec(new Vec3(POND_TO_X + 1, 0, POND_TO_Z + 1));
					boolean inPond = at.x >= Math.min(a.x, b.x) && at.x <= Math.max(a.x, b.x)
							&& at.z >= Math.min(a.z, b.z) && at.z <= Math.max(a.z, b.z);
					helper.assertTrue(swimmer.driver.zone().equals("water") && inPond,
							"not in the pond at " + helper.relativeVec(at) + ": " + swimmer.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("wander"),
						"did not take up its routine: " + swimmer.trace))
				.thenSucceed();
	}

	/** On dry land beyond its range of any water: it stays and says why. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void staysWithNoWaterInReach(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, new Vec3(1.5, FLOOR_Y + 1.0, 1.5), GroundSite.GRASS, 0, 0,
				LabAnimal.DAY);
		Vec3 start = swimmer.mob.position();
		helper.startSequence()
				.thenIdle(3 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(swimmer.driver.reason().contains("no water in reach"), "said " + swimmer.trace);
					helper.assertTrue(horizontal(swimmer.mob.position(), start) < 1,
							"moved: " + swimmer.trace);
				})
				.thenSucceed();
	}

	private static GroundPlan.Action action(String clip, int holdTicks) {
		return new GroundPlan.Action(clip, clip, new GroundPlan.Duration(holdTicks, holdTicks));
	}

	private static double horizontal(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** A capybara whose swimmer tick the test runs itself, at a fixed time of day. */
	private static final class Swimmer {
		final Grazer mob;
		final SwimDriver driver;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		Swimmer(GameTestHelper helper, Vec3 at, GroundSite site, double hunger, double tired, long dayTime) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
					for (int y = FLOOR_Y; y > FLOOR_Y - POOL_DEPTH; y--) {
						helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
					}
					helper.setBlock(x, FLOOR_Y - POOL_DEPTH, z, Blocks.DIRT);
					if (!pool) {
						helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
					}
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.CAPYBARA, at.add(0, at.x > POOL_FROM ? -1.0 : 0, 0));
			mob.manual();
			driver = new SwimDriver(ROUTINE, GroundTime.Gate.is(GroundTime.Phase.NIGHT), 1.3F, mob, site, 1);
			driver.drives(hunger, tired);
			helper.onEachTick(() -> {
				driver.tick(dayTime);
				String now = driver.behaviour() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}
	}
}
