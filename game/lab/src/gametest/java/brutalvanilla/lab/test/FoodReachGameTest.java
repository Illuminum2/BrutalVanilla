package brutalvanilla.lab.test;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundProgress;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.DromedaryPlan;
import brutalvanilla.lab.gen.EurasianBeaverPlan;
import brutalvanilla.lab.gen.EuropeanRabbitPlan;
import brutalvanilla.lab.gen.MoosePlan;
import brutalvanilla.lab.gen.ReticulatedGiraffePlan;
import brutalvanilla.lab.gen.WesternCapercailliePlan;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An animal eats with its mouth at its food, wherever that is: in front, behind it, beside it or overhead. */
public final class FoodReachGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** Blocks its mouth may be off its food. */
	private static final double GAP = 0.15;
	/** Where the animal starts, facing +z, on bare earth. */
	private static final BlockPos START = new BlockPos(12, 2, 12);

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theBeaverWalksUpToItsTrunk(GameTestHelper helper) {
		var beaver = beaver(helper, LabAnimal.NIGHT);
		beaver.stand(Blocks.OAK_LOG.defaultBlockState(), START.south(4), 3);
		beaver.eats("fell");
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theBeaverTurnsToTheTrunkBehindIt(GameTestHelper helper) {
		var beaver = beaver(helper, LabAnimal.NIGHT);
		beaver.stand(Blocks.OAK_LOG.defaultBlockState(), START.north(), 3);
		beaver.eats("fell");
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theBeaverTurnsToTheSaplingBesideIt(GameTestHelper helper) {
		var beaver = beaver(helper, LabAnimal.DAY);
		beaver.stand(Blocks.OAK_SAPLING.defaultBlockState(), START.east(), 1);
		beaver.eats("feed");
	}

	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theMooseStepsBackFromTheBushAtItsFeet(GameTestHelper helper) {
		var moose = new Animal(helper, Species.MOOSE, MoosePlan.PLAN, LabAnimal.DAY);
		moose.stand(Blocks.AZALEA.defaultBlockState(), START.east(), 1);
		moose.eats("graze");
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theElephantTakesLeavesOverhead(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.crown(START.south(8).above(3));
		elephant.eats("browse");
	}

	@GameTest(structure = PAD, maxTicks = 850, padding = 32)
	public void theElephantStepsRoundTheOnlyCrownToEatOnDryGround(GameTestHelper helper) {
		eatOnBank(helper, -1);
	}

	@GameTest(structure = PAD, maxTicks = 850, padding = 32)
	public void theElephantStepsRoundAMirroredBank(GameTestHelper helper) {
		eatOnBank(helper, 1);
	}

	@GameTest(structure = PAD, maxTicks = 850, padding = 32)
	public void theElephantEatsFromTheSameCrownOnDryLand(GameTestHelper helper) {
		eatOnBank(helper, 0);
	}

	private static void eatOnBank(GameTestHelper helper, int wetSide) {
		var elephant = atCrown(helper);
		Vec3 start = elephant.mob.position();
		if (wetSide != 0) {
			flood(helper, wetSide);
		}
		helper.assertTrue(onDryBank(elephant.mob) == (wetSide == 0), "wrong starting bank");
		boolean[] held = {false};
		helper.onEachTick(() -> {
			if (elephant.routine.behaviour().equals("browse") && elephant.mob.phase() == Phase.HOLD) {
				if (wetSide != 0) {
					helper.assertTrue(elephant.mob.position().distanceTo(start) > 0.12, "still on the wet bank");
				}
				helper.assertTrue(onDryBank(elephant.mob), "unsupported bite " + elephant.state());
				helper.assertTrue(elephant.gap(elephant.mob.shape().mouth("browse")) <= GAP, elephant.state());
				held[0] = true;
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(held[0] && elephant.routine.needs().hunger() < 0.1, elephant.state()));
	}

	private static Animal atCrown(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.mob.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(START).add(0, 0, -1.427)));
		elephant.stand(Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), START.south(3).above(3), 2);
		return elephant;
	}

	private static void flood(GameTestHelper helper, int side) {
		BlockPos pool = START.offset(side, -1, -4);
		helper.setBlock(pool.below(), Blocks.STONE);
		helper.setBlock(pool, Blocks.WATER);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void theElephantLosesItsBiteWhenTheBankFloods(GameTestHelper helper) {
		interruptBite(helper, true);
	}

	@GameTest(structure = PAD, maxTicks = 1100, padding = 32)
	public void theElephantLosesItsBiteWhenTheBankCollapses(GameTestHelper helper) {
		interruptBite(helper, false);
	}

	private static void interruptBite(GameTestHelper helper, boolean flooded) {
		var elephant = atCrown(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(elephant.mob.phase() == Phase.HOLD
						&& elephant.routine.behaviour().equals("browse"), elephant.state()))
				.thenExecute(() -> {
					if (flooded) {
						flood(helper, -1);
					} else {
						helper.setBlock(START.offset(-1, -1, -4), Blocks.AIR);
					}
					helper.assertFalse(onDryBank(elephant.mob), "missing bank did not intersect the flank");
				})
				.thenExecuteAfter(2, () -> {
					if (elephant.routine.progress() != null) {
						helper.assertTrue(elephant.routine.progress().outcome() == GroundProgress.Outcome.LOST_SUPPORT,
								"kept an unsupported bite, " + elephant.routine.progress());
						helper.assertTrue(elephant.routine.needs().hunger() > 0.8, "credited a lost bite");
					}
					helper.setBlock(START.offset(-1, -1, -4), Blocks.COARSE_DIRT);
				})
				.thenWaitUntil(() -> helper.assertTrue(elephant.routine.needs().hunger() < 0.1, elephant.state()))
				.thenSucceed();
	}

	/** Check both flanks on this flat dirt pad at the actual heading, allowing 0.3 blocks of overhang at each end. */
	private static boolean onDryBank(Grazer elephant) {
		Vec3 forward = elephant.heading();
		Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(elephant.getBbWidth() / 2);
		double half = elephant.bodyLength() / 2 - 0.3;
		int steps = (int) Math.ceil(2 * half);
		for (int i = 0; i <= steps; i++) {
			Vec3 centre = elephant.position().add(forward.scale(half * (2.0 * i / steps - 1)));
			if (!elephant.level().getBlockState(BlockPos.containing(centre.add(side)).below()).is(Blocks.COARSE_DIRT)
					|| !elephant.level().getBlockState(BlockPos.containing(centre.subtract(side)).below()).is(Blocks.COARSE_DIRT)) {
				return false;
			}
		}
		return true;
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theGiraffeTakesLeavesTheElephantCannot(GameTestHelper helper) {
		var giraffe = new Animal(helper, Species.RETICULATED_GIRAFFE, ReticulatedGiraffePlan.PLAN, LabAnimal.DAY);
		giraffe.crown(START.south(7).above(5));
		giraffe.eats("graze");
	}

	/** In a sand desert this is all it finds, far under where it browses. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theDromedaryBendsDownToADeadBush(GameTestHelper helper) {
		var dromedary = new Animal(helper, Species.DROMEDARY, DromedaryPlan.PLAN, LabAnimal.DAY);
		dromedary.stand(Blocks.STONE.defaultBlockState(), START.south(6).below(2), 1);	// sand falls
		dromedary.stand(Blocks.SAND.defaultBlockState(), START.south(6).below(), 1);
		dromedary.stand(Blocks.DEAD_BUSH.defaultBlockState(), START.south(6), 1);
		dromedary.eats("browse_low");
	}

	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void theDromedaryStretchesToLeavesAbove(GameTestHelper helper) {
		var dromedary = new Animal(helper, Species.DROMEDARY, DromedaryPlan.PLAN, LabAnimal.DAY);
		dromedary.crown(START.south(7).above(2));
		dromedary.eats("graze");
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theGiraffeSplaysItsLegsForAShrub(GameTestHelper helper) {
		var giraffe = new Animal(helper, Species.RETICULATED_GIRAFFE, ReticulatedGiraffePlan.PLAN, LabAnimal.DAY);
		giraffe.stand(Blocks.OAK_SAPLING.defaultBlockState(), START.south(6), 1);
		giraffe.eats("browse_low");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theMooseTakesTheBushNearbyNotTheGrassFarOff(GameTestHelper helper) {
		var moose = new Animal(helper, Species.MOOSE, MoosePlan.PLAN, LabAnimal.DAY);
		moose.stand(Blocks.AZALEA.defaultBlockState(), START.south(4), 1);
		moose.meadow(START.north(11));
		moose.eatsFirst("graze", "graze_low");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theElephantTakesTheLeavesNearbyNotTheGrassFarOff(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.crown(START.south(5).above(3));
		elephant.meadow(START.north(11));
		elephant.eatsFirst("browse", "graze");
	}

	/** The food its plan puts first is worth a short walk past another. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theElephantGoesPastASaplingToTheGrass(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.crown(START.south(4).above(3));
		elephant.meadow(START.north(7));
		elephant.eatsFirst("graze", "browse");
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theElephantOnAMeadowGrazesBesideASapling(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.meadow(START);
		elephant.stand(Blocks.OAK_SAPLING.defaultBlockState(), START.south(3), 1);
		elephant.eatsFirst("graze", "browse");
	}

	/** Leaves over its reach are no food to it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theElephantLeavesWhatIsTooHigh(GameTestHelper helper) {
		var elephant = new Animal(helper, Species.AFRICAN_BUSH_ELEPHANT, AfricanBushElephantPlan.PLAN, LabAnimal.DAY);
		elephant.crown(START.south(6).above(5));
		helper.onEachTick(() -> helper.assertFalse(elephant.routine.behaviour().equals("browse"), elephant.state()));
		helper.runAfterDelay(390, helper::succeed);
	}

	/** What its meal excuses goes no farther than where it stands: it walks up to a berry bush without a scratch. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theMooseEatsOfABerryBushToTheSouth(GameTestHelper helper) {
		eatsOfABush(helper, Species.MOOSE, MoosePlan.PLAN, START.south(6));
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theBearEatsOfABerryBushToTheNorth(GameTestHelper helper) {
		eatsOfABush(helper, Species.BEAR, BearPlan.PLAN, START.north(6));
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theCapercaillieEatsOfABerryBushToTheSouth(GameTestHelper helper) {
		eatsOfABush(helper, Species.WESTERN_CAPERCAILLIE, WesternCapercailliePlan.PLAN, START.south(4));
	}

	/** Hungry with its mouth at the berries and its body among the thorns, it eats there, neither driven out nor hurt. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theCapercaillieAmongThornsEatsWhereItStandsToTheEast(GameTestHelper helper) {
		eatsAmongThorns(helper, 90);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theCapercaillieAmongThornsEatsWhereItStandsToTheWest(GameTestHelper helper) {
		eatsAmongThorns(helper, -90);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 32)
	public void theCapercaillieAmongThornsEatsWhereItStandsToTheSouth(GameTestHelper helper) {
		eatsAmongThorns(helper, 180);
	}

	private static void eatsAmongThorns(GameTestHelper helper, float yaw) {
		Animal animal = besideBerries(helper, Species.WESTERN_CAPERCAILLIE, WesternCapercailliePlan.PLAN, START);
		Vec3 at = animal.mob.position().subtract(Vec3.directionFromRotation(0, yaw).scale(0.6));
		animal.mob.snapTo(at.x, at.y, at.z, yaw, 0);
		helper.onEachTick(() -> helper.assertTrue(animal.mob.position().subtract(at).horizontalDistance() < 0.1,
				"moved before it ate: " + animal.state()));
		helper.succeedWhen(() -> helper.assertTrue(animal.mob.action() != null && animal.mob.phase() == Phase.HOLD, animal.state()));
	}

	private static void eatsOfABush(GameTestHelper helper, EntityType<Grazer> species, GroundPlan plan, BlockPos bush) {
		besideBerries(helper, species, plan, bush).eats();
	}

	private static Animal besideBerries(GameTestHelper helper, EntityType<Grazer> species, GroundPlan plan, BlockPos bush) {
		var animal = new Animal(helper, species, plan, LabAnimal.DAY);
		animal.routine.seasons(place -> GroundSeason.Season.AUTUMN);
		animal.stand(Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3), bush, 1);
		helper.onEachTick(() -> helper.assertTrue(animal.mob.getHealth() == animal.mob.getMaxHealth(),
				"the thorns hurt it: " + animal.state()));
		return animal;
	}

	/** What it stands on it eats as it stands, with neither a turn nor a step. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void theRabbitGrazesWhereItStands(GameTestHelper helper) {
		var rabbit = new Animal(helper, Species.EUROPEAN_RABBIT, EuropeanRabbitPlan.PLAN, LabAnimal.DAY);
		rabbit.stand(Blocks.GRASS_BLOCK.defaultBlockState(), START.below(), 1);
		rabbit.stand(Blocks.GRASS_BLOCK.defaultBlockState(), START.below().east(), 1);
		Vec3 at = rabbit.mob.position();
		float yaw = rabbit.mob.getYRot();
		helper.onEachTick(() -> helper.assertTrue(rabbit.mob.position().distanceTo(at) < 0.1 && rabbit.mob.getYRot() == yaw,
				"moved before it ate: " + rabbit.state()));
		helper.succeedWhen(() -> helper.assertTrue(rabbit.mob.action() != null && rabbit.mob.phase() == Phase.HOLD, rabbit.state()));
	}

	private static Animal beaver(GameTestHelper helper, long time) {
		return new Animal(helper, Species.EURASIAN_BEAVER, EurasianBeaverPlan.PLAN, time);
	}

	/** One hungry animal on earth without grass; the plants and trees on it are food as our land has them. */
	private static final class Animal implements GroundSite {
		private final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		private final GroundPlan plan;

		Animal(GameTestHelper helper, EntityType<Grazer> species, GroundPlan plan, long time) {
			this.helper = helper;
			this.plan = plan;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.COARSE_DIRT);
				}
			}
			mob = helper.spawnWithNoFreeWill(species, Vec3.atBottomCenterOf(START));
			mob.manual();
			mob.setYRot(0);
			mob.setYBodyRot(0);
			routine = new GroundRoutine(plan, mob, this, 1);
			routine.drives(0.9, 0, false);
			helper.onEachTick(() -> routine.tick(time));
		}

		void stand(BlockState block, BlockPos foot, int high) {
			for (int y = 0; y < high; y++) {
				helper.setBlock(foot.above(y), block);
			}
		}

		/** Leaves two blocks thick and five across, round that block. */
		void crown(BlockPos middle) {
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 1, 2))) {
				helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		}

		/** Grass three blocks across round there, under the feet. */
		void meadow(BlockPos middle) {
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, -1, 1))) {
				helper.setBlock(pos, Blocks.GRASS_BLOCK);
			}
		}

		/** It comes to eat this, and not the other before it. */
		void eatsFirst(String behaviour, String other) {
			helper.onEachTick(() -> helper.assertFalse(routine.behaviour().equals(other), state()));
			helper.succeedWhen(() -> helper.assertTrue(routine.behaviour().equals(behaviour) && mob.action() != null
					&& mob.phase() == Phase.HOLD, state()));
		}

		/** It comes to eat, and for a second of that its mouth is at its food. */
		void eats(String behaviour) {
			eats(Set.of(behaviour));
		}

		/** The same by whichever of its feeds. */
		void eats() {
			eats(plan.feeds().stream().map(feed -> feed.action().name()).collect(Collectors.toSet()));
		}

		private void eats(Set<String> behaviours) {
			int[] ticks = {0};
			helper.succeedWhen(() -> {
				boolean eating = behaviours.contains(routine.behaviour()) && mob.action() != null && mob.phase() == Phase.HOLD;
				helper.assertTrue(eating, state());
				double gap = gap(mob.shape().mouth(mob.action().name()));
				helper.assertTrue(gap <= GAP, "eats " + gap + " off its food: " + state());
				helper.assertTrue(++ticks[0] >= 20, "eats for " + ticks[0] + " ticks");
			});
		}

		/** Blocks from its mouth, wherever it goes in the clip, to the nearest food. */
		private double gap(BodyShape.Mouth mouth) {
			double gap = Double.POSITIVE_INFINITY;
			for (double part = 0; part <= 1; part += 0.125) {
				Vec3 at = mob.position().add(mob.heading().scale(mouth.lowAhead() + part * (mouth.highAhead() - mouth.lowAhead())))
						.add(0, mouth.low() + part * (mouth.high() - mouth.low()), 0);
				for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-3, -3, -3),
						BlockPos.containing(at).offset(3, 3, 3))) {
					if (!source(mob.level(), pos).isEmpty()) {
						gap = Math.min(gap, Math.sqrt(new AABB(pos).distanceToSqr(at)));
					}
				}
			}
			return gap;
		}

		private static Set<String> source(Level level, BlockPos pos) {
			BlockState state = level.getBlockState(pos);
			return state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.AZALEA)
					|| state.is(Blocks.DEAD_BUSH) ? Set.of("browse")
					: state.is(Blocks.SWEET_BERRY_BUSH) ? Set.of("browse", "fruit")
					: state.is(BlockTags.LOGS) ? Set.of("wood") : state.is(Blocks.GRASS_BLOCK) ? Set.of("grass") : Set.of();
		}

		@Override
		public Set<String> food(Level level, BlockPos feet) {
			Set<String> found = new HashSet<>(source(level, feet));
			found.addAll(source(level, feet.below()));
			Direction.Plane.HORIZONTAL.forEach(side -> found.addAll(source(level, feet.relative(side))));
			return found;
		}

		@Override
		public Set<String> underfoot(Level level, BlockPos feet) {
			return source(level, feet.below());
		}

		@Override
		public Set<String> foodAt(Level level, BlockPos block) {
			return source(level, block);
		}

		/** All that stands here belongs to trees, for the plans that eat near one only. */
		@Override
		public GroundRestPlace.Observation place(Level level, BlockPos feet) {
			return new GroundRestPlace.Observation("tree", "ground");
		}

		@Override
		public boolean walkable(Level level, BlockPos feet) {
			return !level.getBlockState(feet.below()).isAir();
		}

		String state() {
			return routine.behaviour() + ": " + routine.reason() + " at " + helper.relativeVec(mob.position()) + " facing "
					+ mob.getYRot();
		}
	}
}
