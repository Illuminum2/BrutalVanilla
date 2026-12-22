package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import brutalvanilla.lab.gen.CapybaraPlan;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.MoosePlan;
import brutalvanilla.lab.gen.ReindeerPlan;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Feeds and wanders with more start conditions than hunger, on real compiled plans and food the test lays out. */
public final class FeedStartGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	/** In summer the moose wades into a pool for its water plants, and eats them standing there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theMooseWadesInForWaterPlants(GameTestHelper helper) {
		var moose = new Animal(helper, Species.MOOSE, MoosePlan.PLAN);
		moose.pool();
		moose.routine.seasons(at -> GroundSeason.Season.SUMMER);
		moose.routine.drives(0.4, 0, false);
		boolean[] wet = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					moose.assertHolds("wade_feed", "hungry on water_plants");
					wet[0] = moose.mob.isInWater();
				})
				.thenExecute(() -> helper.assertTrue(wet[0], "ate the water plants out of the water"))
				.thenSucceed();
	}

	/** Its meal in the water over, the moose shakes once, though its clip has no loop to hold, and goes on. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theMooseShakesOnceAfterWading(GameTestHelper helper) {
		var moose = new Animal(helper, Species.MOOSE, MoosePlan.PLAN);
		moose.pool();
		moose.routine.seasons(at -> GroundSeason.Season.SUMMER);
		moose.routine.drives(0.4, 0, false);
		shakesOnceAfter(helper, moose, "wade_feed");
	}

	/** Up from its sleep the wolf shakes once. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theWolfShakesOnceAfterItsSleep(GameTestHelper helper) {
		var wolf = new Animal(helper, Species.GREY_WOLF, GreyWolfPlan.PLAN);
		wolf.routine.drives(0, 1, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.routine.behaviour().equals("sleep") && wolf.mob.phase() == Phase.HOLD,
						wolf.routine.behaviour() + ": " + wolf.routine.reason()))
				.thenExecute(() -> wolf.routine.drives(0, 0, false));
		shakesOnceAfter(helper, wolf, "sleep");
	}

	/** The shake comes right after that behaviour, lasts its clip and no longer, and something else follows it. */
	private static void shakesOnceAfter(GameTestHelper helper, Animal animal, String after) {
		String[] last = {animal.routine.behaviour()};
		int[] shakes = {0}, ticks = {0};
		helper.onEachTick(() -> {
			String now = animal.routine.behaviour();
			if (now.equals("shake")) {
				ticks[0]++;
				if (!last[0].equals(now)) {
					shakes[0]++;
					helper.assertTrue(last[0].equals(after), "shakes after " + last[0]);
				}
			}
			last[0] = now;
		});
		int clip = Math.round(animal.mob.rig().clip("shake").length() * 20);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(shakes[0] == 1 && !animal.routine.behaviour().equals("shake"),
						shakes[0] + " shakes, now " + animal.routine.behaviour() + ": " + animal.routine.reason()))
				.thenExecute(() -> helper.assertTrue(Math.abs(ticks[0] - clip) <= 5,
						"shook for " + ticks[0] + " ticks, its clip has " + clip))
				.thenExecuteFor(40, () -> helper.assertTrue(shakes[0] == 1, "shakes again"))
				.thenSucceed();
	}

	/** In its migration season the reindeer trots its second wander; after it, it walks its basic one from there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theReindeerTrotsItsMigrationInItsSeason(GameTestHelper helper) {
		var reindeer = new Animal(helper, Species.REINDEER, ReindeerPlan.PLAN);
		var season = new GroundSeason.Season[] {GroundSeason.Season.AUTUMN};
		reindeer.routine.seasons(at -> season[0]);
		reindeer.routine.drives(0, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(reindeer.routine.behaviour().equals("migrate")
						&& reindeer.routine.gait().equals("trot"),
						reindeer.routine.behaviour() + ": " + reindeer.routine.reason()))
				.thenExecute(() -> season[0] = GroundSeason.Season.SUMMER)
				.thenWaitUntil(() -> helper.assertTrue(reindeer.routine.behaviour().equals("wander")
						&& reindeer.routine.gait().equals("walk"),
						reindeer.routine.behaviour() + ": " + reindeer.routine.reason()))
				.thenSucceed();
	}

	/** The elephant takes its browse only with a tree near; a tree further than that does not count. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theElephantBrowsesOnlyNearATree(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN);
		elephant.food = Set.of("browse");
		elephant.routine.drives(0.4, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(elephant.routine.reason().contains("no tree near to browse"),
						elephant.routine.behaviour() + ": " + elephant.routine.reason()))
				.thenExecute(() -> elephant.tree = helper.absolutePos(new BlockPos(14, 2, 12)))
				.thenWaitUntil(() -> elephant.assertHolds("browse", "hungry on browse"))
				.thenSucceed();
	}

	/** In winter the reindeer digs for lichen, then grazes it in the hole, although the digging fed it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theReindeerGrazesTheCraterItDug(GameTestHelper helper) {
		var reindeer = new Animal(helper, Species.REINDEER, ReindeerPlan.PLAN);
		reindeer.food = Set.of("lichen");
		reindeer.routine.seasons(at -> GroundSeason.Season.WINTER);
		reindeer.routine.drives(0.4, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> reindeer.assertHolds("crater", "hungry on lichen"))
				.thenWaitUntil(() -> reindeer.assertHolds("graze_crater", "goes on to lichen"))
				.thenSucceed();
	}

	/** Hungry on the bank with its plants in the pool, the capybara goes in and eats them floating. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theCapybaraEatsWaterPlantsAfloat(GameTestHelper helper) {
		var capybara = new Animal(helper, Species.CAPYBARA, CapybaraPlan.PLAN);
		capybara.pool();
		capybara.routine.drives(0.4, 0, false);
		boolean[] wet = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					capybara.assertHolds("feed_in_water", "hungry on water_plants");
					wet[0] = capybara.mob.isInWater();
				})
				.thenExecute(() -> helper.assertTrue(wet[0], "ate the water plants out of the water"))
				.thenExecuteFor(40, () -> helper.assertTrue(capybara.routine.behaviour().equals("feed_in_water")
						&& capybara.mob.isInWater(), capybara.routine.behaviour() + ": " + capybara.routine.reason()))
				.thenSucceed();
	}

	/** Two blocks deep, it floats a block above its plants and still reaches them. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theCapybaraReachesPlantsABlockBelowIt(GameTestHelper helper) {
		var capybara = new Animal(helper, Species.CAPYBARA, CapybaraPlan.PLAN);
		capybara.pool(2);
		capybara.routine.drives(0.4, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> capybara.assertHolds("feed_in_water", "hungry on water_plants"))
				.thenExecuteFor(40, () -> helper.assertTrue(capybara.routine.behaviour().equals("feed_in_water")
						&& capybara.mob.isInWater(), capybara.routine.behaviour() + ": " + capybara.routine.reason()))
				.thenSucceed();
	}

	/** Three blocks deep, its plants are out of reach: they do not draw it, and afloat above them it does not eat. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void plantsTooDeepDoNotDrawTheCapybara(GameTestHelper helper) {
		var capybara = new Animal(helper, Species.CAPYBARA, CapybaraPlan.PLAN);
		capybara.pool(3);
		Vec3 afloat = helper.absoluteVec(new Vec3(14.5, 1.5, 12.5));
		capybara.mob.snapTo(afloat.x, afloat.y, afloat.z);
		capybara.routine.drives(0.4, 0, false);
		helper.onEachTick(() -> helper.assertTrue(!capybara.routine.behaviour().equals("feed_in_water")
				&& !capybara.routine.reason().contains("going to its water_plants"),
				capybara.routine.behaviour() + ": " + capybara.routine.reason()));
		helper.runAfterDelay(600, () -> {
			helper.assertFalse(capybara.mob.isInWater(), "still in the water: " + capybara.routine.reason());
			helper.succeed();
		});
	}

	/** Hungry and afloat at its plants with its herd 14 blocks off, it swims to the herd before it eats. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theCapybaraLeavesItsWaterPlantsForItsHerd(GameTestHelper helper) {
		var capybara = new Animal(helper, Species.CAPYBARA, CapybaraPlan.PLAN);
		capybara.pool();
		var mate = helper.spawnWithNoFreeWill(Species.CAPYBARA, new Vec3(1.5, 2.0, 12.5));
		mate.manual();
		Vec3 afloat = helper.absoluteVec(new Vec3(15.5, 1.2, 12.5));
		capybara.mob.snapTo(afloat.x, afloat.y, afloat.z);
		capybara.routine.drives(0.4, 0, false);
		double keep = CapybaraPlan.PLAN.follow().keepWithin();
		helper.succeedWhen(() -> helper.assertTrue(capybara.mob.distanceTo(mate) <= keep,
				capybara.mob.distanceTo(mate) + " blocks off, " + capybara.routine.behaviour() + ": "
						+ capybara.routine.reason()));
	}

	/** An animal of a plan on the pad's grass, its routine ticked by the test in the middle of the day. */
	private static final class Animal implements GroundSite {
		private final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		/** What grows at every block, besides what {@link #pool} holds. */
		Set<String> food = Set.of();
		@Nullable BlockPos tree;

		Animal(GameTestHelper helper, EntityType<Grazer> species, GroundPlan plan) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(species, new Vec3(8.5, 2.0, 12.5));
			mob.manual();
			routine = new GroundRoutine(plan, mob, this, 1);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		/** A pool a block deep, five blocks across, with water plants on its sand floor and no grass near. */
		void pool() {
			pool(1);
		}

		/** The same pool, this many blocks deep, walled in below the pad. */
		void pool(int depth) {
			for (int x = 11; x < 18; x++) {
				for (int z = 9; z < 16; z++) {
					boolean rim = x == 11 || x == 17 || z == 9 || z == 15;
					// Sand falls with nothing under it.
					helper.setBlock(x, -depth, z, Blocks.STONE);
					for (int y = 1 - depth; y < 2; y++) {
						if (!rim) {
							helper.setBlock(x, y, z, y == 1 - depth ? Blocks.SAND : Blocks.WATER);
						} else if (y < 1) {
							helper.setBlock(x, y, z, Blocks.STONE);
						}
					}
				}
			}
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			return level.getBlockState(feet.below()).is(Blocks.SAND) ? Set.of("water_plants") : food;
		}

		@Override
		public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
			return feet.equals(tree) ? new GroundRestPlace.Observation("tree", "ground") : null;
		}

		void assertHolds(String behaviour, String reason) {
			helper.assertTrue(routine.behaviour().equals(behaviour) && mob.phase() == Phase.HOLD
					&& routine.reason().equals(reason), routine.behaviour() + ": " + routine.reason());
		}
	}
}
