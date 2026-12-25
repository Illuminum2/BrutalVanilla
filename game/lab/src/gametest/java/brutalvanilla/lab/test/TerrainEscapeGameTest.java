package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * Animals flee over the terrain: into bushes, past water, up a mountain, through a wood. What hunts them is one of the
 * game's wolves that runs after the nearest of them. They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class TerrainEscapeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	/** Blocks of land to each side of the middle, and its height there. */
	private static final int AROUND = 34;
	private static final int MIDDLE = 12;
	private static final int FEET = 2;
	/** Ticks a flight is watched for. */
	private static final int WATCHED = 160;

	/** With a hunter at 7 blocks a rabbit makes for one of the few patches of tall grass, not into the open. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void aRabbitMakesForTheTallGrass(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		int[][] patches = {{9, 6}, {8, -7}, {-3, 11}, {-2, -12}, {15, 0}};
		for (int[] patch : patches) {
			for (int x = 0; x < 3; x++) {
				for (int z = 0; z < 3; z++) {
					BlockPos at = new BlockPos(MIDDLE + patch[0] + x, FEET, MIDDLE + patch[1] + z);
					helper.setBlock(at, Blocks.TALL_GRASS);
					helper.setBlock(at.above(), Blocks.TALL_GRASS.defaultBlockState()
							.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
				}
			}
		}
		Grazer rabbit = animal(helper, Species.EUROPEAN_RABBIT, 0, 0, 0);
		Mob wolf = hunter(helper, -7, 0, 0);
		int[] in = {0}, first = {-1}, caught = {0};
		helper.onEachTick(() -> {
			chase(wolf, List.of(rabbit), 6);
			if (rabbit.level().getBlockState(rabbit.blockPosition()).is(Blocks.TALL_GRASS)) {
				in[0]++;
				first[0] = first[0] < 0 ? (int) helper.getTick() : first[0];
			}
			caught[0] += rabbit.distanceTo(wolf) < 0.9 ? 1 : 0;
		});
		helper.runAfterDelay(WATCHED, () -> {
			measured("rabbit_grass in %d first %d caught %d", in[0], first[0], caught[0]);
			helper.assertTrue(in[0] > 0, "never in the grass: " + rabbit.reason());
			helper.succeed();
		});
	}

	/** Between its hunter and a pond a rabbit runs along the shore and stays dry. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void aRabbitRunsAlongThePond(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		for (int x = 5; x < 20; x++) {
			for (int z = -10; z <= 10; z++) {
				helper.setBlock(MIDDLE + x, FEET - 1, MIDDLE + z, Blocks.WATER);
			}
		}
		Grazer rabbit = animal(helper, Species.EUROPEAN_RABBIT, 0, 0, 0);
		Mob wolf = hunter(helper, -7, 0, 0);
		int[] wet = {0}, caught = {0};
		helper.onEachTick(() -> {
			chase(wolf, List.of(rabbit), 6);
			wet[0] += rabbit.isInWater() ? 1 : 0;
			caught[0] += rabbit.distanceTo(wolf) < 0.9 ? 1 : 0;
		});
		helper.runAfterDelay(WATCHED, () -> {
			measured("rabbit_pond wet %d caught %d off %.1f", wet[0], caught[0], rabbit.distanceTo(wolf));
			helper.assertTrue(wet[0] == 0, "in the water for " + wet[0] + " ticks: " + rabbit.reason());
			helper.succeed();
		});
	}

	/** On a mountain side an ibex runs up from the wolves that come along the slope. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void anIbexRunsUpTheMountain(GameTestHelper helper) {
		IntBinaryOperator slope = (x, z) -> Math.floorDiv(z + AROUND, 2) - AROUND / 2;
		land(helper, slope);
		Grazer ibex = animal(helper, Species.ALPINE_IBEX, 0, 0, 0);
		List<Mob> wolves = List.of(hunter(helper, -9, 0, 0), hunter(helper, -10, 2, 1), hunter(helper, -10, -2, -1));
		double from = ibex.getY();
		double[] most = {0};
		helper.onEachTick(() -> {
			wolves.forEach(wolf -> chase(wolf, List.of(ibex), 6));
			most[0] = Math.max(most[0], ibex.getY() - from);
		});
		helper.runAfterDelay(WATCHED, () -> {
			measured("ibex_slope up %.1f end %.1f off %.1f", most[0], ibex.getY() - from,
					wolves.stream().mapToDouble(ibex::distanceTo).min().orElseThrow());
			helper.assertTrue(most[0] >= 4, "only " + most[0] + " up: " + ibex.reason());
			helper.succeed();
		});
	}

	/** Five red deer in a wood get away from a wolf together, none held up at a trunk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void aHerdRunsThroughAWoodTogether(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		for (int x = -AROUND + 3; x < AROUND; x += 6) {
			for (int z = -AROUND + 3; z < AROUND; z += 6) {
				for (int y = 0; y < 5; y++) {
					helper.setBlock(MIDDLE + x + Math.floorMod(z, 4), FEET + y, MIDDLE + z + Math.floorMod(x, 3), Blocks.OAK_LOG);
				}
			}
		}
		List<Grazer> herd = IntStream.range(0, 5).mapToObj(i -> animal(helper, Species.RED_DEER, 2 * (i % 3) + 1, 3 * (i / 3) - 1, 0))
				.toList();
		Mob wolf = hunter(helper, -9, 0, 0);
		double[] still = {0, 0};
		helper.onEachTick(() -> {
			chase(wolf, herd, 5);
			for (Grazer deer : herd) {
				if (deer.flight() != null) {
					still[0]++;
					still[1] += Math.hypot(deer.getX() - deer.xo, deer.getZ() - deer.zo) < 0.05 ? 1 : 0;
				}
			}
		});
		helper.runAfterDelay(WATCHED, () -> {
			double apart = herd.stream().mapToDouble(deer -> herd.stream().filter(o -> o != deer).mapToDouble(deer::distanceTo)
					.min().orElseThrow()).max().orElseThrow();
			double off = herd.stream().mapToDouble(wolf::distanceTo).min().orElseThrow();
			measured("deer_wood apart %.1f off %.1f stood %.3f", apart, off, still[1] / Math.max(1, still[0]));
			helper.assertTrue(still[0] > 0, "none fled");
			helper.assertTrue(apart <= 12, "one is " + apart + " off its group");
			helper.assertTrue(still[1] <= 0.25 * still[0], "stood for " + still[1] + " of " + still[0] + " ticks");
			helper.succeed();
		});
	}

	/** For the figures of a run: how often, how far. */
	private static void measured(String figures, Object... values) {
		System.out.println("MEASURED " + String.format(Locale.ROOT, figures, values));
	}

	/** Ground of this height over the floor for every column, three blocks thick. */
	private static void land(GameTestHelper helper, IntBinaryOperator height) {
		for (int x = -AROUND; x <= AROUND; x++) {
			for (int z = -AROUND; z <= AROUND; z++) {
				int feet = FEET + height.applyAsInt(x, z);
				for (int y = feet - 3; y < feet; y++) {
					helper.setBlock(MIDDLE + x, y, MIDDLE + z, y == feet - 1 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
	}

	private static Vec3 at(double x, double z, double up) {
		return new Vec3(MIDDLE + x + 0.5, FEET + up, MIDDLE + z + 0.5);
	}

	private static Grazer animal(GameTestHelper helper, EntityType<? extends Grazer> type, double x, double z, double up) {
		Grazer animal = helper.spawn(type, at(x, z, up));
		animal.automatic("day");
		return animal;
	}

	private static Mob hunter(GameTestHelper helper, double x, double z, double up) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, at(x, z, up));
	}

	/** Runs after the nearest of these, at about so many blocks a second. */
	private static void chase(Mob wolf, List<Grazer> prey, double speed) {
		if (wolf.tickCount % 5 == 0) {
			prey.stream().min(Comparator.comparingDouble(wolf::distanceTo))
					.ifPresent(next -> wolf.getNavigation().moveTo(next, Math.sqrt(speed / 3.9)));
		}
	}
}
