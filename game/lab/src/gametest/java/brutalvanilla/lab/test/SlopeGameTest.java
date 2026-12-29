package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Animals walk up a slope under snow of changing depth, and a wide one up a grown slope from any side (#385). */
public final class SlopeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The snow on each block of a step of the slope. From its deep snow to the thin snow of the next step it is 0.75 up. */
	private static final int[] LAYERS = {3, 3, 5};
	private static final float SPEED = 1.5F;
	/** Blocks the top of a slope to gallop down is above the pad, and those of its length over which the pace is taken. */
	private static final int HEIGHT = 24;
	private static final double MEASURED = 18;
	/** Blocks per tick. */
	private static final double SHOVE = 0.04;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aWolfWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, Species.GREY_WOLF, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBeaverWalksUpSnow(GameTestHelper helper) {
		walksUp(helper, Species.EURASIAN_BEAVER, Direction.EAST, SlopeGameTest::snow);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpGrassEastward(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.EAST, SlopeGameTest::grass);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBisonWalksUpGrassWestward(GameTestHelper helper) {
		walksUp(helper, LabMod.BISON, Direction.WEST, SlopeGameTest::grass);
	}

	/** At full gallop from level ground over the edge of a slope of three down in two: it slows and lands unhurt. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aZebraGallopsDownASlopeUnhurt(GameTestHelper helper) {
		slope(helper, 3, 2);
		Gallop zebra = new Gallop(helper, Species.PLAINS_ZEBRA, -7, 12.5);
		helper.succeedWhen(zebra::endsUnhurt);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aChamoisGallopsDownThreeInTwoUnhurt(GameTestHelper helper) {
		chamoisGallopDown(helper, 3, 2);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aChamoisGallopsDownTwoInOneUnhurt(GameTestHelper helper) {
		chamoisGallopDown(helper, 2, 1);
	}

	/** As steep as a run may lead it. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aChamoisGallopsDownThreeInOneUnhurt(GameTestHelper helper) {
		chamoisGallopDown(helper, 3, 1);
	}

	private static void chamoisGallopDown(GameTestHelper helper, int fall, int along) {
		slope(helper, fall, along);
		List<Gallop> herd = gallops(helper, Species.ALPINE_CHAMOIS);
		helper.succeedWhen(() -> herd.forEach(Gallop::endsUnhurt));
	}

	/** Over a rim at full gallop onto a ledge one block wide, with a deadly drop behind it. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void anIbexComesToRestOnALedge(GameTestHelper helper) {
		gallopsOntoALedge(helper, Species.ALPINE_IBEX);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aChamoisComesToRestOnALedge(GameTestHelper helper) {
		gallopsOntoALedge(helper, Species.ALPINE_CHAMOIS);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aWolfComesToRestOnALedge(GameTestHelper helper) {
		gallopsOntoALedge(helper, Species.GREY_WOLF);
	}

	/** Three blocks down, as deep as a way leads, from under two layers of snow onto bare ground. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32, skyAccess = true)
	public void aWolfGoesDownFromASnowyRim(GameTestHelper helper) {
		ground(helper, x -> x < 5 ? HEIGHT : HEIGHT - 3);
		for (int x = -8; x < 5; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, HEIGHT + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
			}
		}
		List<Gallop> pack = gallops(helper, Species.GREY_WOLF);
		helper.succeedWhen(() -> pack.forEach(wolf -> {
			wolf.isUnhurt();
			double at = helper.relativeVec(wolf.mob.position()).x;
			helper.assertTrue(at > 8, "got only to " + at);
		}));
	}

	/** The others that run with it fall onto the same ledge and shove it on as it falls and stands there. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aCrowdDoesNotShoveAnIbexOffItsLedge(GameTestHelper helper) {
		crowdShovesOnALedge(helper, Species.ALPINE_IBEX);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aCrowdDoesNotShoveAWolfOffItsLedge(GameTestHelper helper) {
		crowdShovesOnALedge(helper, Species.GREY_WOLF);
	}

	private static void gallopsOntoALedge(GameTestHelper helper, EntityType<? extends LabAnimal> species) {
		endsOnALedge(helper, gallops(helper, species));
	}

	private static void crowdShovesOnALedge(GameTestHelper helper, EntityType<? extends LabAnimal> species) {
		List<Gallop> herd = gallops(helper, species);
		herd.forEach(Gallop::isShovedBelowTheRim);
		endsOnALedge(helper, herd);
	}

	private static void endsOnALedge(GameTestHelper helper, List<Gallop> herd) {
		ground(helper, x -> x < 0 ? HEIGHT : x == 0 ? HEIGHT - 2 : 1);
		helper.runAfterDelay(200, () -> {
			herd.forEach(Gallop::standsOnTheLedge);
			helper.succeed();
		});
	}

	/** Several, as where one lands and how deep it falls hang on where before the edge it takes off. */
	private static List<Gallop> gallops(GameTestHelper helper, EntityType<? extends LabAnimal> species) {
		return IntStream.range(0, 5).mapToObj(i -> new Gallop(helper, species, -7 + 0.2 * i, 2.5 + 5 * i)).toList();
	}

	/** Its plan has a {@code drop}, that of the ibex none, and both are at home on cliffs. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32, skyAccess = true)
	public void aChamoisKeepsMoreOfItsPaceDownASlopeThanAnIbex(GameTestHelper helper) {
		slope(helper, 1, 1);
		Gallop chamois = new Gallop(helper, Species.ALPINE_CHAMOIS, -7, 7.5);
		Gallop ibex = new Gallop(helper, Species.ALPINE_IBEX, -7, 17.5);
		helper.succeedWhen(() -> {
			chamois.endsUnhurt();
			ibex.endsUnhurt();
			helper.assertTrue(chamois.deepest > ibex.mob.getAttributeValue(Attributes.SAFE_FALL_DISTANCE),
					"it flew over no more than " + chamois.deepest);
			helper.assertTrue(chamois.kept() > 1.2 * ibex.kept(), "it kept " + chamois.kept() + ", the ibex " + ibex.kept());
		});
	}

	/** One that runs east at its top speed, down the {@link #slope} and on. */
	private static final class Gallop {
		private final GameTestHelper helper;
		private final LabAnimal mob;
		private double deepest;
		/** Its fastest tick before the edge, and the ticks it was on the slope's first {@link #MEASURED} blocks. */
		private double level;
		private int ticks;

		Gallop(GameTestHelper helper, EntityType<? extends LabAnimal> species, double x, double z) {
			this.helper = helper;
			mob = helper.spawnWithNoFreeWill(species, new Vec3(x, HEIGHT + 1, z));
			mob.manual();
			Vec3 foot = helper.absoluteVec(new Vec3(32.5, 2, z));
			helper.onEachTick(() -> {
				mob.getMoveControl().setWantedPosition(foot.x, foot.y, foot.z, mob.speedModifier(10));
				deepest = Math.max(deepest, mob.fallDistance);
				double at = helper.relativeVec(mob.position()).x;
				if (at < 0) {
					level = Math.max(level, mob.getX() - mob.xo);
				} else if (at < MEASURED) {
					ticks++;
				}
			});
		}

		/** As hard as the game lets one push another that it overlaps. */
		void isShovedBelowTheRim() {
			helper.onEachTick(() -> {
				if (helper.relativeVec(mob.position()).y < HEIGHT + 0.99) {
					mob.push(SHOVE, 0, SHOVE / 2);
				}
			});
		}

		/** Its pace down the slope as a share of that on level ground. */
		double kept() {
			return MEASURED / ticks / level;
		}

		void endsUnhurt() {
			Vec3 at = helper.relativeVec(mob.position());
			helper.assertTrue(at.x > 24, "got only to " + at);
			isUnhurt();
		}

		void standsOnTheLedge() {
			isUnhurt();
			Vec3 at = helper.relativeVec(mob.position());
			helper.assertTrue(mob.onGround() && Math.abs(at.y - (HEIGHT - 1)) < 0.1, "not on the ledge but at " + at);
		}

		private void isUnhurt() {
			helper.assertTrue(mob.getHealth() == mob.getMaxHealth(),
					"down to " + mob.getHealth() + " by a fall of " + deepest);
		}
	}

	/** Level ground that falls away from x = 0 on by so many blocks in so many, down to the pad. */
	private static void slope(GameTestHelper helper, int fall, int along) {
		ground(helper, x -> Math.max(1, HEIGHT - fall * Math.max(x, 0) / along));
	}

	/** @param height that of the highest block at each x */
	private static void ground(GameTestHelper helper, IntUnaryOperator height) {
		for (int x = -8; x < 26; x++) {
			int top = height.applyAsInt(x);
			for (int z = 0; z < PAD_SIZE; z++) {
				for (int y = 0; y <= top; y++) {
					helper.setBlock(x, y, z, Blocks.GRASS_BLOCK);
				}
			}
		}
	}

	private static BlockState snow(int step) {
		return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, LAYERS[step]);
	}

	private static BlockState grass(int step) {
		return Blocks.SHORT_GRASS.defaultBlockState();
	}

	/** @param cover what lies on each block of a step, counted from its lower end */
	private static void walksUp(GameTestHelper helper, EntityType<? extends LabAnimal> species, Direction up,
			IntFunction<BlockState> cover) {
		for (int along = 0; along < PAD_SIZE; along++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				int x = up == Direction.EAST ? along : PAD_SIZE - 1 - along;
				for (int y = 0; y <= ground(along); y++) {
					helper.setBlock(x, y, z, Blocks.GRASS_BLOCK);
				}
				helper.setBlock(x, ground(along) + 1, z, cover.apply(along % LAYERS.length));
			}
		}
		LabAnimal mob = helper.spawnWithNoFreeWill(species, on(4, up));
		mob.manual();
		Vec3 top = helper.absoluteVec(on(19, up));
		helper.onEachTick(() -> {
			if (mob.getNavigation().isDone()) {
				mob.getNavigation().moveTo(top.x, top.y, top.z, mob.speedModifier(SPEED));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(mob.position().distanceTo(top) < 2.5,
				"got only to " + helper.relativeVec(mob.position())));
	}

	/** An attribute of 0, as a command sets it, leaves no speed to reckon with. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 32)
	public void oneHeldByItsAttributeStaysWhereItIs(GameTestHelper helper) {
		ground(helper, along -> 1);
		Vec3 start = new Vec3(12.5, 2, 12.5);
		LabAnimal mob = helper.spawnWithNoFreeWill(Species.GREY_WOLF, start);
		mob.manual();
		mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		Vec3 far = helper.absoluteVec(start.add(8, 0, 0));
		helper.onEachTick(() -> mob.getNavigation().moveTo(far.x, far.y, far.z, mob.speedModifier(SPEED)));
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(helper.relativeVec(mob.position()).distanceTo(start) < 0.5,
					"went to " + helper.relativeVec(mob.position()));
			helper.succeed();
		});
	}

	private static Vec3 on(int along, Direction up) {
		double x = along + 0.5;
		return new Vec3(up == Direction.EAST ? x : PAD_SIZE - x, ground(along) + 1.25, 12.5);
	}

	private static int ground(int along) {
		return 1 + along / LAYERS.length;
	}
}
