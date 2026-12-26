package brutalvanilla.lab.test;

import brutalvanilla.kit.WorldTerrain;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.terrain.Escape;
import brutalvanilla.terrain.Escape.Kind;
import brutalvanilla.terrain.Escape.Runner;
import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Footway.Gait;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TreeSet;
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
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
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
		IntBinaryOperator slope = (x, z) -> Math.floorDiv(z + AROUND, 2);
		int up = slope.applyAsInt(0, 0);
		land(helper, slope);
		Grazer ibex = animal(helper, Species.ALPINE_IBEX, 0, 0, up);
		List<Mob> wolves = List.of(hunter(helper, -9, 0, up), hunter(helper, -10, 2, up + 1),
				hunter(helper, -10, -2, up - 1));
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
		// They come to the end of the made land in about 100 ticks.
		int watched = 90;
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
		helper.runAfterDelay(watched, () -> {
			double apart = herd.stream().mapToDouble(deer -> herd.stream().filter(o -> o != deer).mapToDouble(deer::distanceTo)
					.min().orElseThrow()).max().orElseThrow();
			double off = herd.stream().mapToDouble(wolf::distanceTo).min().orElseThrow();
			measured("deer_wood apart %.1f off %.1f stood %.3f", apart, off, still[1] / Math.max(1, still[0]));
			helper.assertTrue(still[0] > 0, "none fled");
			helper.assertTrue(apart <= 12, "one is " + apart + " off its group");
			helper.assertTrue(still[1] <= 0.1 * still[0], "stood for " + still[1] + " of " + still[0] + " ticks");
			helper.succeed();
		});
	}

	/** One that flees does not halt at a step: it jumps before it gets there. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48)
	public void aFleeingDeerTakesAStepWithoutAHalt(GameTestHelper helper) {
		land(helper, (x, z) -> x < 2 ? 0 : 1);
		Grazer deer = animal(helper, Species.RED_DEER, -10, 0, 0);
		Mob wolf = hunter(helper, -17, 0, 0);
		double step = helper.absoluteVec(at(2, 0, 0)).x;
		double[] slowest = {deer.gaitSpeed("run")};
		helper.onEachTick(() -> {
			chase(wolf, List.of(deer), 5);
			if (Math.abs(deer.getX() - step) < 2) {
				slowest[0] = Math.min(slowest[0], 20 * Math.hypot(deer.getX() - deer.xo, deer.getZ() - deer.zo));
			}
			if (deer.getX() > step + 3) {
				measured("step slowest %.1f", slowest[0]);
				helper.assertTrue(slowest[0] > 2, "down to " + slowest[0] + " blocks a second at the step");
				helper.succeed();
			}
		});
	}

	/** An ibex that flees down a slope goes on once it is over a point of its way, though that lies a step below. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void aFlightDownASlopeGoesOnOverItsPoints(GameTestHelper helper) {
		land(helper, (x, z) -> AROUND - x);
		Grazer ibex = animal(helper, Species.ALPINE_IBEX, -18, 0, AROUND + 18);
		Mob wolf = hunter(helper, -24, 0, AROUND + 24);
		Vec3[] over = {null};
		int[] ticks = {0, 0};
		helper.onEachTick(() -> {
			chase(wolf, List.of(ibex), 5);
			Path way = ibex.getNavigation().getPath();
			Vec3 next = ibex.flight() == null || way == null || way.getNextNodeIndex() + 1 >= way.getNodeCount() ? null
					: way.getNextEntityPos(ibex);
			boolean isOver = next != null && ibex.getY() - next.y >= 1 && ibex.getY() - next.y <= 1.5
					&& next.subtract(ibex.position()).horizontalDistance() < 0.5;
			ticks[0] += next == null ? 0 : 1;
			ticks[1] += isOver && next.equals(over[0]) ? 1 : 0;
			over[0] = isOver ? next : null;
		});
		helper.runAfterDelay(100, () -> {
			measured("slope_flight on its way %d held at a point %d", ticks[0], ticks[1]);
			helper.assertTrue(ticks[0] > 40, "on its way for only " + ticks[0] + " ticks");
			helper.assertTrue(ticks[1] <= 1, "aimed back at a point below it for " + ticks[1] + " of " + ticks[0] + " ticks");
			helper.succeed();
		});
	}

	/** On a tall trunk a squirrel keeps the trunk between it and a wolf that walks round it, and calms down once that is gone. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aSquirrelGoesRoundItsTrunk(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		tree(helper, 0, 12);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at(2, 0, 0));
		squirrel.automatic("day");
		Mob wolf = hunter(helper, 7, 0, 0);
		wolf.setNoAi(true);
		int[] ticks = {0, 0, 0};
		TreeSet<String> seen = new TreeSet<>();
		Vec3 trunk = helper.absoluteVec(at(0, 0, 0));
		helper.onEachTick(() -> {
			seen.add(squirrel.reason());
			ticks[2]++;
			if (wolf.isRemoved()) {
				return;
			}
			// It waits for the squirrel to be up, then goes round the trunk at about 1.5 blocks a second.
			double angle = Math.max(0, ticks[2] - 100) * 0.02;
			double off = Math.max(3.5, 7 - ticks[2] * 0.05);
			wolf.snapTo(trunk.x + off * Math.cos(angle), trunk.y, trunk.z + off * Math.sin(angle));
			if (ticks[2] > 120) {
				ticks[0]++;
				ticks[1] += wolf.hasLineOfSight(squirrel) ? 1 : 0;
			}
		});
		helper.runAfterDelay(500, () -> {
			measured("squirrel_trunk seen %.2f up %.1f %s", ticks[1] / (double) ticks[0], squirrel.getY() - trunk.y, seen);
			helper.assertTrue(squirrel.getY() - trunk.y > 2, "not up: " + seen);
			helper.assertTrue(ticks[1] < 0.35 * ticks[0], "in sight for " + ticks[1] + " of " + ticks[0] + " ticks: " + seen);
			helper.assertFalse(seen.contains("on to its crown"), "does not hold on behind its trunk: " + seen);
			wolf.discard();
			helper.succeedWhen(() -> helper.assertFalse(squirrel.behaviour().equals("climb") || squirrel.behaviour().equals("alert"),
					"does not calm down: " + squirrel.reason()));
		});
	}

	/** Two wolves that take turns as the nearest are one danger: after 40 seconds behind its trunk it goes on to its crown. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aSquirrelGoesOnToItsCrownFromTwo(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		tree(helper, 0, 12);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at(2, 0, 0));
		squirrel.automatic("day");
		Mob[] wolves = {hunter(helper, 7, 0, 0), hunter(helper, 8, 0, 0)};
		TreeSet<String> seen = new TreeSet<>();
		Vec3 trunk = helper.absoluteVec(at(0, 0, 0));
		int[] ticks = {0, 0};
		for (Mob wolf : wolves) {
			wolf.setNoAi(true);
		}
		helper.onEachTick(() -> {
			seen.add(squirrel.reason());
			int nearest = ticks[0]++ / 40 % 2;
			if (ticks[1] == 0 && squirrel.reason().equals("on to its crown")) {
				ticks[1] = ticks[0];
			}
			wolves[nearest].snapTo(trunk.x + 4, trunk.y, trunk.z);
			wolves[1 - nearest].snapTo(trunk.x + 6, trunk.y, trunk.z);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(ticks[1] > 0, "still behind its trunk: " + seen);
			helper.assertTrue(ticks[1] > 600, "on to its crown after only " + ticks[1] + " ticks: " + seen);
		});
	}

	/** Between two wolves on opposite sides, with no side of its trunk out of sight of both, a squirrel goes on up to its crown. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aSquirrelBetweenTwoGoesUp(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		tree(helper, 0, 12);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at(2, 0, 0));
		squirrel.automatic("day");
		Mob[] wolves = {hunter(helper, 7, 0, 0), hunter(helper, -7, 0, 0)};
		TreeSet<String> seen = new TreeSet<>();
		Vec3 trunk = helper.absoluteVec(at(0, 0, 0));
		int[] ticks = {0, 0, 0};    // so far, those it was in the crown at first, its turns round the trunk
		String[] last = {""};
		for (Mob wolf : wolves) {
			wolf.setNoAi(true);
		}
		helper.onEachTick(() -> {
			String reason = squirrel.reason();
			seen.add(reason);
			ticks[0]++;
			double off = Math.max(3.5, 7 - ticks[0] * 0.05);
			wolves[0].snapTo(trunk.x + off, trunk.y, trunk.z);
			wolves[1].snapTo(trunk.x - off, trunk.y, trunk.z);
			ticks[2] += reason.equals("round the trunk from it") && !reason.equals(last[0]) ? 1 : 0;
			last[0] = reason;
			if (ticks[1] == 0 && squirrel.getY() - trunk.y > 8) {
				ticks[1] = ticks[0];
			}
		});
		helper.runAfterDelay(400, () -> {
			measured("squirrel_between up %.1f after %d ticks, %d times round %s", squirrel.getY() - trunk.y, ticks[1],
					ticks[2], seen);
			helper.assertTrue(ticks[1] > 0, "still on its trunk, " + ticks[2] + " times round it: " + seen);
			helper.assertTrue(ticks[2] <= 2, "round its trunk " + ticks[2] + " times: " + seen);
			helper.succeed();
		});
	}

	/** Two wolves a quarter of the trunk apart: a squirrel holds on where neither has a line to it. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aSquirrelHidesFromTwo(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		tree(helper, 0, 12);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at(2, 0, 0));
		squirrel.automatic("day");
		Mob[] wolves = {hunter(helper, 7, 0, 2), hunter(helper, 7, 0, -2)};
		TreeSet<String> seen = new TreeSet<>();
		Vec3 trunk = helper.absoluteVec(at(0, 0, 0));
		int[] ticks = {0, 0};
		for (Mob wolf : wolves) {
			wolf.setNoAi(true);
		}
		helper.onEachTick(() -> {
			seen.add(squirrel.reason());
			double off = Math.max(3.5, 7 - ticks[0]++ * 0.05);
			wolves[0].snapTo(trunk.x + off, trunk.y, trunk.z + 2);
			wolves[1].snapTo(trunk.x + off, trunk.y, trunk.z - 2);
			if (ticks[0] > 160 && (wolves[0].hasLineOfSight(squirrel) || wolves[1].hasLineOfSight(squirrel))) {
				ticks[1]++;
			}
		});
		helper.runAfterDelay(500, () -> {
			measured("squirrel_from_two seen %d of 340 up %.1f %s", ticks[1], squirrel.getY() - trunk.y, seen);
			helper.assertTrue(squirrel.getY() - trunk.y > 2, "not up: " + seen);
			helper.assertTrue(ticks[1] < 34, "in sight for " + ticks[1] + " of 340 ticks: " + seen);
			helper.succeed();
		});
	}

	/** From what comes up into its crown after it a squirrel goes through the branches to the next tree. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void aSquirrelLeavesByTheNextTree(GameTestHelper helper) {
		land(helper, (x, z) -> 0);
		tree(helper, 0, 5);
		tree(helper, 6, 5);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at(-1, 0, 6));
		squirrel.automatic("day");
		Mob cat = hunter(helper, -3, 0, 6);
		cat.setNoAi(true);
		cat.setNoGravity(true);
		TreeSet<String> seen = new TreeSet<>();
		helper.onEachTick(() -> seen.add(squirrel.reason()));
		helper.runAfterDelay(300, () -> {
			double x = squirrel.getX() - helper.absoluteVec(at(0, 0, 0)).x;
			measured("squirrel_next x %.1f %s", x, seen);
			helper.assertTrue(x >= 4, "still at " + x + ": " + seen);
			helper.succeed();
		});
	}

	/** What a plan costs among trees and patches of grass, on a slope; printed, as a loaded machine is no measure. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void aPlanCosts(GameTestHelper helper) {
		land(helper, (x, z) -> Math.floorDiv(x + AROUND, 6));
		for (int x = -AROUND + 3; x < AROUND; x += 7) {
			for (int z = -AROUND + 3; z < AROUND; z += 7) {
				BlockPos at = new BlockPos(MIDDLE + x, FEET + Math.floorDiv(x + AROUND, 6), MIDDLE + z);
				for (int y = 0; y < 5; y++) {
					helper.setBlock(at.above(y), Blocks.OAK_LOG);
				}
				helper.setBlock(at.north(3), Blocks.TALL_GRASS);
				helper.setBlock(at.north(4), Blocks.TALL_GRASS);
			}
		}
		var terrain = WorldTerrain.of(helper.getLevel());
		Vec3 middle = helper.absoluteVec(at(0, 0, 0));
		record Of(String name, Kind kind) {}
		for (int round = 0; round < 6; round++) {
			for (Of of : List.of(new Of("rabbit", new Kind(new Gait(1, 3, 1), 0.5, 16, true, -0.3, false, false)),
					new Of("deer", new Kind(new Gait(1, 3, 2), 1.2, 16, false, -0.3, true, false)),
					new Of("ibex", new Kind(new Gait(1, 3, 2), 0.9, 16, false, 2.5, false, false)))) {
				Random random = new Random(1);
				int plans = 2000, found = 0;
				long start = System.nanoTime();
				for (int i = 0; i < plans; i++) {
					double x = middle.x + random.nextInt(-8, 9), z = middle.z + random.nextInt(-8, 9), angle = random.nextDouble() * 6.3;
					double y = terrain.ground((int) Math.floor(x), (int) Math.floor(z));
					Threat threat = new Threat(x + 7 * Math.cos(angle), y, z + 7 * Math.sin(angle), -5 * Math.cos(angle),
							-5 * Math.sin(angle), 1);
					found += Escape.plan(terrain, of.kind, new Runner(x, y, z, 0, 0), List.of(threat), null, null, true) == null ? 0 : 1;
				}
				measured("plan of %s %.1f us, %d of %d found", of.name, (System.nanoTime() - start) / 1000.0 / plans, found, plans);
			}
		}
		helper.succeed();
	}

	/** A trunk this high under a crown five wide and two high, whose edge meets that of one six blocks off. */
	private static void tree(GameTestHelper helper, int x, int height) {
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int y = height - 1; y <= height; y++) {
					helper.setBlock(MIDDLE + x + dx, FEET + y, MIDDLE + dz,
							Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
		}
		for (int y = 0; y < height; y++) {
			helper.setBlock(MIDDLE + x, FEET + y, MIDDLE, Blocks.OAK_LOG);
		}
	}

	/** For the figures of a run: how often, how far. */
	private static void measured(String figures, Object... values) {
		System.out.println("MEASURED " + String.format(Locale.ROOT, figures, values));
	}

	/** Ground of this height over the floor for every column, three blocks thick, without the walls round a test's place. */
	private static void land(GameTestHelper helper, IntBinaryOperator height) {
		BlockPos.betweenClosedStream(helper.getBounds().inflate(1)).filter(at -> helper.getLevel().getBlockState(at).is(Blocks.BARRIER))
				.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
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
