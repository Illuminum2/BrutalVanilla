package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFood;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.SwimDriver;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.kit.SwimThreats;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A swimmer's tick (#448) drives {@link SwimRoutine} in a pool: it wanders inside the water, feeds on water plants,
 * rests at night, swims back from the bank and leaves the water to sleep at a place on land. The capybara's body and
 * clips, with a routine built here in the shape the compiler is to emit for a swimmer such as the green sea turtle:
 * wander in {@code water}, a feed on {@code water_plants}, a rest tired or at night ({@code any}).
 * {@link #SHORE_SLEEPER} has the grey seal's rest instead: tired, at a {@code bank}; {@link #HAUL_SLEEPER} the walrus's:
 * tired, anywhere on land it hauled out to.
 */
public final class SwimGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	/** A range whose blocks take a search seconds, and ticks within which a flight over land is under way. */
	private static final int FAR = 32, SETS_OUT = 8;
	private static final int SECOND = 20;
	/** The pool: 11 by 11 blocks in the middle of the pad, 3 deep, with grass round it. */
	private static final int POOL_FROM = 7, POOL_TO = 17, POOL_DEPTH = 3;
	/** A second pond, 4 by 5 blocks west of the pool's bank, as deep as the pool; only one test digs it. */
	private static final int POND_FROM_X = 0, POND_TO_X = 3, POND_FROM_Z = 15, POND_TO_Z = 19;
	/** The layer of ice over the water of the tests under ice. */
	private static final int ICE_Y = 4;
	private static final Vec3 IN_POOL = new Vec3(12.5, FLOOR_Y + 1.0, 12.5);
	private static final GroundFood.Source PLANTS = new GroundFood.Source("water_plants", Set.of("shallows", "water"));
	private static final SwimRoutine ROUTINE = new SwimRoutine(Set.of("water"), 6,
			new SwimRoutine.Feed(action("graze", 80), new GroundFood(List.of(new GroundFood.Diet("water_plants", null))),
					PLANTS, 0.3),
			new SwimRoutine.Rest(action("sleep", 200), 0.6, SwimRoutine.RestRule.TIRED_OR_WINDOW, null));
	private static final SwimRoutine SHORE_SLEEPER = new SwimRoutine(ROUTINE.stayIn(), 10, ROUTINE.feed(),
			new SwimRoutine.Rest(action("sleep", 200), 0.6, SwimRoutine.RestRule.TIRED_ONLY,
					new SwimRoutine.Ashore(new GroundRestPlace("bank", "ground"), 0.5F)));
	/** The walrus's rest: tired, out of the water, hauling out from 0.5. The capybara's sit stands in for the clip. */
	private static final SwimRoutine HAUL_SLEEPER = new SwimRoutine(ROUTINE.stayIn(), 10, ROUTINE.feed(),
			new SwimRoutine.Rest(action("sleep", 200), 0.6, SwimRoutine.RestRule.TIRED_ONLY, new SwimRoutine.Ashore(
					GroundRestPlace.ANYWHERE, 0.5F, new SwimRoutine.HaulOut("haul_out", "sit", 0.5))));
	/** The green sea turtle's recovery in small: a hit wakes it, by a release, until no threat within 12 for 5 s. */
	private static final GroundPlan.Recovery RECOVERY = new GroundPlan.Recovery(12, 5 * SECOND);
	/** A stand-in for a bank: the lab has no mark for one yet. */
	private static final Block BANK = Blocks.CARPET.gray();
	private static final GroundSite BANKS = new GroundSite() {
		@Override
		public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
			return level.getBlockState(feet).is(BANK) ? new GroundRestPlace.Observation("bank", "ground") : null;
		}
	};
	/** Water plants wherever there is water. */
	private static final GroundSite PLANTED = new GroundSite() {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return level.getFluidState(feet).isEmpty() ? Set.of() : Set.of(PLANTS.name());
		}
	};

	/** Water plants only over moss on the pool's floor. */
	private static final GroundSite MOSSY = new GroundSite() {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			BlockPos floor = feet;
			while (!level.getFluidState(floor).isEmpty()) {
				floor = floor.below();
			}
			return !floor.equals(feet) && level.getBlockState(floor).is(Blocks.MOSS_BLOCK) ? Set.of(PLANTS.name()) : Set.of();
		}
	};

	/** Water plants only in the block above moss on the pool's floor, out of reach from the surface. */
	private static final GroundSite FLOOR_PLANTS = new GroundSite() {
		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return !level.getFluidState(feet).isEmpty() && level.getBlockState(feet.below()).is(Blocks.MOSS_BLOCK)
					? Set.of(PLANTS.name()) : Set.of();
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

	/** Water falling into the whole pool from 8 blocks up: it stays in the pool and does not float up the fall. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void staysBelowAWaterfall(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.DAY);
		int top = FLOOR_Y + 8;
		for (int x = POOL_FROM - 1; x <= POOL_TO + 1; x++) {
			for (int z = POOL_FROM - 1; z <= POOL_TO + 1; z++) {
				boolean rim = x < POOL_FROM || x > POOL_TO || z < POOL_FROM || z > POOL_TO;
				helper.setBlock(x, top, z, rim ? Blocks.STONE : Blocks.WATER);
			}
		}
		double surface = helper.absoluteVec(new Vec3(0, FLOOR_Y + 1, 0)).y;
		helper.onEachTick(() -> helper.assertTrue(swimmer.mob.getY() < surface,
				(swimmer.mob.getY() - surface) + " above the pool: " + swimmer.trace));
		helper.runAfterDelay(600, () -> {
			helper.assertBlockPresent(Blocks.WATER, new BlockPos(12, FLOOR_Y + 1, 12));
			helper.succeed();
		});
	}

	/** Short of breath under a waterfall as wide as most of the pool: it breathes in a corner the fall leaves open. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void breathesBesideAWaterfall(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.DAY, diver(80));
		for (int x = POOL_FROM + 1; x < POOL_TO; x++) {
			for (int z = POOL_FROM + 1; z < POOL_TO; z++) {
				helper.setBlock(x, FLOOR_Y + 8, z, Blocks.WATER);
			}
		}
		helper.runAfterDelay(5 * SECOND, () -> {
			swimmer.mob.teleportTo(swimmer.mob.getX(), helper.absoluteVec(IN_POOL).y - 2, swimmer.mob.getZ());
			swimmer.mob.setAirSupply(3 * SECOND);
		});
		helper.runAfterDelay(6 * SECOND, () -> helper.succeedWhen(() -> {
			helper.assertTrue(swimmer.mob.getHealth() == swimmer.mob.getMaxHealth(), "was hurt: " + swimmer.trace);
			helper.assertTrue(swimmer.mob.getAirSupply() == swimmer.mob.getMaxAirSupply(),
					"air " + swimmer.mob.getAirSupply() + ": " + swimmer.trace);
		}));
	}

	/** Under ice its body floats too low to count as afloat: it finds the hole all the same, one block above its feet's. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theWalrusFindsAHoleUnderIce(GameTestHelper helper) {
		breathesUnderIce(helper, Species.WALRUS, 8.5, 0, () -> hole(helper, 13, 15, 11, 13));
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theOrcaFindsAHoleUnderIce(GameTestHelper helper) {
		breathesUnderIce(helper, Species.ORCA, 8.5, 0, () -> hole(helper, 13, 15, 11, 13));
	}

	/** A hole one block wide has room for it only in its middle. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theGreySealFindsANarrowHoleUnderIce(GameTestHelper helper) {
		breathesUnderIce(helper, Species.GREY_SEAL, 8.5, 0, () -> hole(helper, 13, 13, 12, 12));
	}

	/** The nearest hole lies behind a wall: it soon leaves that one for the other. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theWalrusTakesAnotherHoleUnderIceWhenStuck(GameTestHelper helper) {
		breathesUnderIce(helper, Species.WALRUS, 11.5, 6, () -> {
			hole(helper, 15, 16, 12, 13);
			hole(helper, 5, 6, 11, 13);
			for (int z = 5; z <= 19; z++) {
				for (int y = 1; y <= ICE_Y; y++) {
					helper.setBlock(13, y, z, Blocks.STONE);
				}
			}
		});
	}

	/** In water 3 deep under ice, short of breath: it gets all of it back and loses no more than this much health. */
	private static void breathesUnderIce(GameTestHelper helper, EntityType<Grazer> species, double x, float loses,
			Runnable holes) {
		for (int bx = 0; bx < PAD_SIZE; bx++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = bx >= 5 && bx <= 19 && z >= 5 && z <= 19;
				helper.setBlock(bx, 0, z, Blocks.DIRT);
				for (int y = 1; y <= ICE_Y; y++) {
					helper.setBlock(bx, y, z, !pool ? Blocks.DIRT : y == ICE_Y ? Blocks.PACKED_ICE : Blocks.WATER);
				}
			}
		}
		holes.run();
		LabAnimal mob = helper.spawn(species, new Vec3(x, ICE_Y - 1.5, 12.5));
		mob.automatic("morning");
		mob.setAirSupply(mob.getMaxAirSupply() / 5 - 1);
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = mob.behaviour() + ": " + mob.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(mob.tickCount + " " + now);
			}
			helper.assertTrue(mob.getHealth() >= mob.getMaxHealth() - loses, "drowns at "
					+ helper.relativeVec(mob.position()) + ", air " + mob.getAirSupply() + ": " + trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(mob.getAirSupply() == mob.getMaxAirSupply(),
				"air " + mob.getAirSupply() + " at " + helper.relativeVec(mob.position()) + ": " + trace));
	}

	/** Open water in the ice. */
	private static void hole(GameTestHelper helper, int fromX, int toX, int fromZ, int toZ) {
		for (int x = fromX; x <= toX; x++) {
			for (int z = fromZ; z <= toZ; z++) {
				helper.setBlock(x, ICE_Y, z, Blocks.WATER);
			}
		}
	}

	/** Farther from the only other of its kind than its follow_group allows: it swims there first, though it is hungry. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void swimsAfterItsGroup(GameTestHelper helper) {
		var follow = new GroundPlan.Follow("follow_pod", "swim", 1.3F, null, 6, 3, 16);
		Swimmer swimmer = new Swimmer(helper, new Vec3(POOL_FROM + 1.5, FLOOR_Y + 1.0, 12.5), PLANTED, 1, 0, LabAnimal.DAY,
				new SwimRoutine(ROUTINE.stayIn(), 10, ROUTINE.feed(), ROUTINE.rest(), 0, null, follow));
		Grazer mate = helper.spawnWithNoFreeWill(Species.CAPYBARA, new Vec3(POOL_TO - 0.5, FLOOR_Y, 12.5));
		mate.manual();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("follow_pod"),
						"does not follow: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.mob.distanceTo(mate) <= 3.5, "not there: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"),
						"does not go on with its own: " + swimmer.trace))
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

	/** Hungry with its only food in a corner of the pool: it swims straight there and feeds. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void swimsToItsFoodAndFeeds(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, MOSSY, 1, 0, LabAnimal.DAY);
		helper.setBlock(POOL_TO - 1, FLOOR_Y - POOL_DEPTH, POOL_TO - 1, Blocks.MOSS_BLOCK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"),
						"does not feed: " + swimmer.trace))
				.thenExecute(() -> helper.assertFalse(swimmer.trace.stream().anyMatch(t -> t.contains(" wander:")),
						"wandered first: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.needs().hunger() < 0.3,
						"still hungry: " + swimmer.trace))
				.thenSucceed();
	}

	/** Its only food lies behind a wall in the water: it gives it up for a while and swims about. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void givesUpFoodItCannotGetTo(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, MOSSY, 1, 0, LabAnimal.DAY);
		helper.setBlock(POOL_TO, FLOOR_Y - POOL_DEPTH, 12, Blocks.MOSS_BLOCK);
		for (int z = POOL_FROM; z <= POOL_TO; z++) {
			for (int y = FLOOR_Y - POOL_DEPTH + 1; y <= FLOOR_Y + 2; y++) {
				helper.setBlock(POOL_TO - 1, y, z, Blocks.STONE);
			}
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("to water_plants"),
						"did not try its food: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("wander"),
						"did not give up: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.driver.zone().equals("water"),
						"left the water: " + swimmer.trace))
				.thenSucceed();
	}

	/** Hungry with its only food on the pool's floor in a corner: it dives to it, eats there and has not drowned. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void divesToItsFood(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, FLOOR_PLANTS, 1, 0, LabAnimal.DAY, diver(80));
		helper.setBlock(POOL_TO - 1, FLOOR_Y - POOL_DEPTH, POOL_TO - 1, Blocks.MOSS_BLOCK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze") && swimmer.mob.isHeld(),
						"does not feed: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(helper.getLevel().getBlockState(swimmer.mob.blockPosition().below())
						.is(Blocks.MOSS_BLOCK), "feeds off its food: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.needs().hunger() < 0.3,
						"still hungry: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.mob.getHealth() == swimmer.mob.getMaxHealth(), "was hurt"))
				.thenSucceed();
	}

	/** At a long meal on the floor its breath runs low: it comes up, gets all of it back and goes on eating. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void comesUpToBreatheAndGoesOnEating(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, FLOOR_PLANTS, 1, 0, LabAnimal.DAY, diver(60 * SECOND));
		helper.setBlock(12, FLOOR_Y - POOL_DEPTH, 12, Blocks.MOSS_BLOCK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze") && swimmer.mob.isHeld(),
						"does not feed: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("surface"),
						"does not come up: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"),
						"does not go on eating: " + swimmer.trace))
				.thenExecute(() -> {
					helper.assertTrue(swimmer.mob.getAirSupply() > 0.6 * swimmer.mob.getMaxAirSupply(),
							"went down short of breath: " + swimmer.mob.getAirSupply());
					helper.assertTrue(swimmer.driver.needs().hunger() < 0.95, "the first part of its meal fed it nothing");
					helper.assertTrue(swimmer.mob.getHealth() == swimmer.mob.getMaxHealth(), "was hurt");
				})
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

	/**
	 * On dry land with a wolf at its side and no water in reach: it runs from it over land, into the water once near. Walls
	 * along the pad's edges keep it from a way that passes the pool out of its reach, on which its flight's time runs out.
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void fleesOverLandWithNoWaterInReach(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, new Vec3(2.5, FLOOR_Y + 1.0, 2.5), GroundSite.GRASS, 0, 0, LabAnimal.DAY,
				ROUTINE, threats(8));
		for (int along = 4; along < PAD_SIZE; along++) {
			for (int edge = 0; edge < 2; edge++) {
				for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
					helper.setBlock(along, y, edge, Blocks.STONE);
					helper.setBlock(edge, y, along, Blocks.STONE);
				}
			}
		}
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(0.5, FLOOR_Y + 1.0, 0.5));
		double from = horizontal(swimmer.mob.position(), wolf.position());
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(horizontal(swimmer.mob.position(), wolf.position()) > from + 3,
						"came no farther from the wolf: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.zone().equals("water"),
						"did not turn to the water: " + swimmer.trace))
				.thenSucceed();
	}

	/** It does not stand while it looks for water: on land with none, the search takes seconds. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void runsWhileItLooksForWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, new Vec3(2.5, FLOOR_Y + 1.0, 2.5), GroundSite.GRASS, 0, 0, LabAnimal.DAY,
				new SwimRoutine(ROUTINE.stayIn(), FAR, ROUTINE.feed(), ROUTINE.rest()), threats(8));
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, FLOOR_Y, PAD_SIZE - 1)) {
			helper.setBlock(pos, Blocks.DIRT);
		}
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(0.5, FLOOR_Y + 1.0, 0.5));
		Vec3 start = swimmer.mob.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("flee"),
						"never flees: " + swimmer.trace))
				.thenIdle(SETS_OUT)
				.thenExecute(() -> helper.assertTrue(horizontal(swimmer.mob.position(), start) > 0.2,
						"stands " + SETS_OUT + " ticks: " + horizontal(swimmer.mob.position(), start) + ", " + swimmer.trace))
				.thenSucceed();
	}

	/** Tired in the pool with its bank in reach: it climbs out, sleeps on the bank and, rested, swims again. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void sleepsOnItsBankAndSwimsAgain(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, SHORE_SLEEPER);
		bank(helper);
		helper.onEachTick(() -> {
			if (swimmer.driver.behaviour().equals("sleep")) {
				helper.assertTrue(helper.getLevel().getBlockState(swimmer.mob.blockPosition()).is(BANK),
						"asleep off its bank: " + swimmer.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("to its bank"),
						"did not head for its bank: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("sleep") && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.needs().tired() < 0.1,
						"not rested: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.zone().equals("water")
						&& swimmer.driver.behaviour().equals("wander"), "not swimming again: " + swimmer.trace))
				.thenSucceed();
	}

	/** Tired at the bottom of the pool: it sees its bank from there too, comes up and sleeps on it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void findsItsBankFromTheBottom(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL.subtract(0, POOL_DEPTH - 1, 0), BANKS, 0, 1, LabAnimal.DAY,
				SHORE_SLEEPER);
		bank(helper);
		helper.onEachTick(() -> helper.assertFalse(swimmer.driver.reason().contains("no bank in reach"),
				"does not see its bank: " + swimmer.trace));
		helper.succeedWhen(() -> helper.assertTrue(swimmer.sleeps() && !swimmer.mob.isInWater(),
				"not asleep on its bank: " + swimmer.trace));
	}

	/** Tired with no bank in reach: it swims on, says why and never sleeps in the water. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void swimsOnWithNoBankInReach(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, SHORE_SLEEPER);
		helper.onEachTick(() -> helper.assertFalse(swimmer.driver.behaviour().equals("sleep"),
				"slept in the water: " + swimmer.trace));
		helper.startSequence()
				.thenIdle(15 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(swimmer.trace.stream().anyMatch(t -> t.contains("wander: tired, no bank in reach")),
							"said " + swimmer.trace);
					helper.assertTrue(swimmer.driver.zone().equals("water"), "left the water: " + swimmer.trace);
				})
				.thenSucceed();
	}

	/**
	 * Tired enough to haul out but not to sleep: it plays its haul-out once at the shore, is on land when the clip ends,
	 * waits there, sleeps and, rested, swims again.
	 */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 32)
	public void haulsOutWaitsAndSleepsOnLand(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0.55, LabAnimal.DAY, HAUL_SLEEPER);
		helper.onEachTick(() -> helper.assertFalse(swimmer.driver.behaviour().equals("sleep")
				&& !swimmer.driver.zone().equals("ground"), "asleep off the ground: " + swimmer.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("haul_out"),
						"did not haul out: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertFalse(swimmer.driver.behaviour().equals("haul_out"), "still hauling out"))
				.thenExecute(() -> helper.assertTrue(!swimmer.mob.isInWater() && swimmer.mob.onGround(),
						"not on land when the clip ended, at " + helper.relativeVec(swimmer.mob.position())))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.reason().contains("not tired enough"),
						"did not wait: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("sleep") && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.needs().tired() < 0.1,
						"not rested: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.zone().equals("water")
						&& swimmer.driver.behaviour().equals("wander"), "not swimming again: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(
						swimmer.trace.stream().filter(t -> t.contains(" haul_out:")).count() == 1,
						"hauled out more than once: " + swimmer.trace))
				.thenSucceed();
	}

	/** Its bank lies behind a wall at the shore: it gives up after a while and swims about again. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void givesUpABankItCannotGetTo(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, SHORE_SLEEPER);
		bank(helper);
		for (int z = 0; z < PAD_SIZE; z++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(POOL_FROM - 1, FLOOR_Y + y, z, Blocks.STONE);
			}
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("to its bank"),
						"did not head for its bank: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("wander"),
						"did not give up: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.driver.zone().equals("water"),
						"left the water: " + swimmer.trace))
				.thenSucceed();
	}

	/**
	 * Out of the water, a row of trunks two high stands between the shore and its bank: it walks round them, as it does
	 * on its way back to the water, and sleeps on its bank instead of standing against them until it gives up.
	 */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void walksRoundTrunksOnItsWayToItsBank(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, SHORE_SLEEPER);
		bank(helper);
		for (int z = 9; z <= 15; z++) {
			for (int y = 1; y <= 2; y++) {
				helper.setBlock(POOL_FROM - 2, FLOOR_Y + y, z, Blocks.OAK_LOG);
			}
		}
		for (int z = 11; z <= 13; z++) {
			helper.setBlock(POOL_FROM - 5, FLOOR_Y + 1, z, BANK);
		}
		helper.succeedWhen(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld()
				&& helper.getLevel().getBlockState(swimmer.mob.blockPosition()).is(BANK),
				"not asleep on its bank: " + swimmer.trace));
	}

	/** A wall at the water's edge keeps it from its nearest bank: it soon leaves that one and sleeps on the other. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void takesAnotherBankWhenStuckAtTheShore(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, SHORE_SLEEPER);
		bank(helper);
		for (int z = 0; z < PAD_SIZE; z++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(POOL_FROM - 1, FLOOR_Y + y, z, Blocks.STONE);
			}
		}
		for (int x = 11; x <= 13; x++) {
			helper.setBlock(x, FLOOR_Y + 1, POOL_TO + 3, BANK);
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(helper.relativeVec(swimmer.mob.position()).z > POOL_TO,
						"asleep off the other bank: " + swimmer.trace))
				.thenSucceed();
	}

	/** Asleep in the water, tired and at night, and hit: it wakes, swims while its attacker stays, and sleeps after. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aHitKeepsItAwakeUntilItsAttackerIsGone(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 1, LabAnimal.NIGHT,
				woken(ROUTINE, false, RECOVERY));
		staysAwakeBesideItsAttacker(helper, swimmer);
	}

	/** Asleep on its bank and hit: it hurries up, goes back into the water and sleeps on the bank again afterwards. */
	@GameTest(structure = PAD, maxTicks = 2500, padding = 32)
	public void aHitSendsItFromItsBankIntoTheWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, woken(SHORE_SLEEPER, true, RECOVERY));
		bank(helper);
		staysAwakeBesideItsAttacker(helper, swimmer);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void itsBrokenSleepTakesOffItsShare(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0.9, LabAnimal.NIGHT, woken(ROUTINE, false, null));
		BrokenSleep.takesOffItsShare(helper, () -> swimmer.sleeps() && swimmer.mob.isHeld(),
				ROUTINE.rest().action().hold().maxTicks(), () -> swimmer.bitten(helper), () -> swimmer.driver.needs().tired());
	}

	/** With no alert to recover by, a hit wakes it all the same, and it sleeps again beside its attacker. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHitWakesItWithNoRecoveryToo(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 1, LabAnimal.NIGHT, woken(ROUTINE, false, null));
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld(), "not asleep"))
				.thenExecute(() -> wolf[0] = swimmer.bitten(helper))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.trace.getLast().endsWith("sleep: woken: hit by wolf"),
						"slept through the hit: " + swimmer.trace))
				// It gets up to the end of its clip and may lie down again in that same tick.
				.thenWaitUntil(() -> helper.assertTrue(swimmer.trace.getLast().endsWith("sleep: rest time"),
						"awake: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(wolf[0].isAlive(), "the wolf left"))
				.thenSucceed();
	}

	/** A wolf on the shore within its flee's distance: it swims away from it inside the water, and goes on once it left. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void fleesAThreatInTheWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.DAY, ROUTINE, threats(8));
		Mob wolf = wolf(helper);
		double from = horizontal(swimmer.mob.position(), wolf.position());
		helper.onEachTick(() -> {
			if (swimmer.mob.tickCount > SECOND) {
				helper.assertTrue(swimmer.driver.zone().equals("water"), "left the water: " + swimmer.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("flee"),
						"does not flee: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(horizontal(swimmer.mob.position(), wolf.position()) > from + 2,
						"came no farther from the wolf: " + swimmer.trace))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("wander"),
						"did not take up its routine: " + swimmer.trace))
				.thenSucceed();
	}

	/** A wolf within its alert's distance but not its flee's: it stops, turns to it and watches until it is gone. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void watchesAThreatFromTheWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, PLANTED, 1, 0, LabAnimal.DAY, ROUTINE, threats(2));
		Mob[] wolf = {null};
		Vec3[] at = {null};
		int[] leftAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"), "does not feed"))
				.thenExecute(() -> wolf[0] = wolf(helper))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("alert")
						&& swimmer.mob.action() == null, "does not watch: " + swimmer.trace))
				.thenIdle(2 * SECOND)
				.thenExecute(() -> at[0] = swimmer.mob.position())
				// Less than its threat_gone in all: a threat that comes no nearer does not hold it longer.
				.thenExecuteFor(2 * SECOND, () -> {
					Vec3 to = wolf[0].position().subtract(swimmer.mob.position());
					helper.assertTrue(swimmer.driver.behaviour().equals("alert"), "stopped watching: " + swimmer.trace);
					helper.assertTrue(swimmer.mob.heading().dot(new Vec3(to.x, 0, to.z).normalize()) > 0.9, "looks away");
					helper.assertTrue(horizontal(swimmer.mob.position(), at[0]) < 0.5, "swam off: " + swimmer.trace);
				})
				.thenExecute(() -> {
					wolf[0].discard();
					leftAt[0] = swimmer.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("graze"),
						"does not feed again: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(
						swimmer.mob.tickCount - leftAt[0] >= RECOVERY.goneTicks() - SECOND / 2, "relaxed too soon"))
				.thenSucceed();
	}

	/** Asleep on its bank and hit: it gets up and flees into the water. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 32)
	public void aHitSendsItFleeingIntoTheWater(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, BANKS, 0, 1, LabAnimal.DAY, woken(SHORE_SLEEPER, true, RECOVERY),
				threats(0));
		bank(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenExecute(() -> swimmer.bitten(helper))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("flee"),
						"does not flee: " + swimmer.trace))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("flee")
						&& swimmer.driver.zone().equals("water"), "did not flee into the water: " + swimmer.trace))
				.thenSucceed();
	}

	/** Asleep in the water: a wolf 7 blocks off (fear 0.4) leaves it asleep, one 5 blocks off wakes it and it flees. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aThreatNearEnoughWakesIt(GameTestHelper helper) {
		Swimmer swimmer = new Swimmer(helper, IN_POOL, GroundSite.GRASS, 0, 0, LabAnimal.NIGHT, ROUTINE, threats(8));
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenExecute(() -> wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF,
						helper.relativeVec(swimmer.mob.position()).with(Direction.Axis.Y, FLOOR_Y + 1.0).add(0, 0, 7.5)))
				.thenExecuteFor(3 * SECOND, () -> helper.assertTrue(swimmer.sleeps(), "woke too soon: " + swimmer.trace))
				.thenExecute(() -> wolf[0].snapTo(swimmer.mob.position().add(0, 1, 5)))
				.thenWaitUntil(() -> helper.assertTrue(swimmer.driver.behaviour().equals("flee"),
						"does not wake and flee: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(swimmer.trace.stream().anyMatch(t -> t.contains("woken: fear")),
						"does not say why it woke: " + swimmer.trace))
				.thenSucceed();
	}

	/** An alert within 12 blocks until 5 s without a threat, and a flee within {@code within} or after a hit. */
	private static SwimThreats.Plan threats(double within) {
		return new SwimThreats.Plan(new GroundPlan.Alert("alert", null, 12, true, false, 5 * SECOND),
				new SwimThreats.Flee("flee", 1, 2, within, 5 * SECOND, 32, new GroundPlan.Duration(200, 400), false), 0.4);
	}

	/** A wolf on the pool's south shore that stays there, in sight and within 12 blocks of the whole pool. */
	private static Mob wolf(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, FLOOR_Y + 1.0, POOL_TO + 1.5));
	}

	private static void staysAwakeBesideItsAttacker(GameTestHelper helper, Swimmer swimmer) {
		Mob[] wolf = {null};
		int[] leftAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps() && swimmer.mob.isHeld(),
						"not asleep: " + swimmer.trace))
				.thenExecute(() -> wolf[0] = swimmer.bitten(helper))
				.thenWaitUntil(() -> helper.assertFalse(swimmer.sleeps(), "slept through the hit: " + swimmer.trace))
				// Three times its recovery: it is still up and swims, although it is tired out.
				.thenExecuteFor(3 * RECOVERY.goneTicks(), () -> helper.assertFalse(swimmer.sleeps(),
						"lay down beside the wolf: " + swimmer.trace))
				.thenExecute(() -> {
					helper.assertTrue(swimmer.trace.stream().anyMatch(t -> t.contains("woken: hit by wolf")),
							"does not say why it woke: " + swimmer.trace);
					helper.assertTrue(swimmer.driver.behaviour().equals("wander") && swimmer.driver.zone().equals("water"),
							"does not swim: " + swimmer.trace);
					wolf[0].discard();
					leftAt[0] = swimmer.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(swimmer.sleeps(), "does not sleep again: " + swimmer.trace))
				.thenExecute(() -> helper.assertTrue(
						swimmer.mob.tickCount - leftAt[0] >= RECOVERY.goneTicks() - SECOND / 2,
						"slept too soon after the wolf left: " + swimmer.trace))
				.thenSucceed();
	}

	/** The routine of one that dives, with a meal this long. */
	private static SwimRoutine diver(int holdTicks) {
		SwimRoutine.Feed feed = ROUTINE.feed();
		return new SwimRoutine(ROUTINE.stayIn(), 10, new SwimRoutine.Feed(action("graze", holdTicks), feed.food(),
				feed.source(), feed.hungerAbove()), ROUTINE.rest(), 0.2);
	}

	/** The routine with its rest's {@code wake} and recovery. */
	private static SwimRoutine woken(SwimRoutine routine, boolean hurry, GroundPlan.@Nullable Recovery recovery) {
		SwimRoutine.Rest rest = routine.rest();
		return new SwimRoutine(routine.stayIn(), routine.range(), routine.feed(), new SwimRoutine.Rest(rest.action(),
				rest.tiredAbove(), rest.rule(), rest.ashore(), hurry, recovery));
	}

	/** A 3 by 3 patch of bank three blocks west of the pool. */
	private static void bank(GameTestHelper helper) {
		for (int x = POOL_FROM - 4; x <= POOL_FROM - 2; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, BANK);
			}
		}
	}

	private static GroundPlan.Action action(String clip, int holdTicks) {
		return new GroundPlan.Action(clip, clip, new GroundPlan.Duration(holdTicks, holdTicks));
	}

	private static double horizontal(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** A capybara whose swimmer tick the test runs itself, at a fixed time of day. */
	private static final class Swimmer {
		boolean sleeps() {
			return mob.action() != null && mob.action().name().equals("sleep");
		}

		/** The {@link #wolf} bites it. */
		Mob bitten(GameTestHelper helper) {
			Mob wolf = wolf(helper);
			mob.hurtServer(helper.getLevel(), mob.damageSources().mobAttack(wolf), 1.0F);
			return wolf;
		}

		final Grazer mob;
		final SwimDriver driver;
		/** Each change of what it does and why, with its tick, for the failure messages. */
		final List<String> trace = new ArrayList<>();

		Swimmer(GameTestHelper helper, Vec3 at, GroundSite site, double hunger, double tired, long dayTime) {
			this(helper, at, site, hunger, tired, dayTime, ROUTINE);
		}

		Swimmer(GameTestHelper helper, Vec3 at, GroundSite site, double hunger, double tired, long dayTime,
				SwimRoutine routine) {
			this(helper, at, site, hunger, tired, dayTime, routine, null);
		}

		Swimmer(GameTestHelper helper, Vec3 at, GroundSite site, double hunger, double tired, long dayTime,
				SwimRoutine routine, SwimThreats.@Nullable Plan threats) {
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
			driver = new SwimDriver(routine, GroundTime.Gate.is(GroundTime.Phase.NIGHT), 1.3F, threats, mob, site, 1);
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
