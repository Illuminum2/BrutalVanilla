package brutalvanilla.lab.test;

import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import brutalvanilla.lab.gen.DromedaryPlan;
import brutalvanilla.lab.gen.EurasianBeaverPlan;
import brutalvanilla.lab.gen.EuropeanRabbitPlan;
import brutalvanilla.lab.gen.MoosePlan;
import brutalvanilla.lab.gen.ReticulatedGiraffePlan;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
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

		Animal(GameTestHelper helper, EntityType<Grazer> species, GroundPlan plan, long time) {
			this.helper = helper;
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
			int[] ticks = {0};
			helper.succeedWhen(() -> {
				boolean eating = routine.behaviour().equals(behaviour) && mob.action() != null && mob.phase() == Phase.HOLD;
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
