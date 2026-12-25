package brutalvanilla.lab.test;

import brutalvanilla.kit.Wings;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What a hundred birds cost in the air: a minute to warm up, then a minute measured. Only with {@code BV_COST=1} in the
 * environment, one test at a time on a quiet computer, as its figures say nothing else.
 */
public final class FlightCostGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int BIRDS = 100, MINUTE = 1200;
	private static final int HALF = 40, APART = 8, FLOOR_Y = 1;

	/** Parrots and bats from goal to goal between the trunks. */
	@GameTest(structure = PAD, maxTicks = 2 * MINUTE + 100, padding = 64, skyAccess = true)
	public void aHundredSmallBirdsInAWood(GameTestHelper helper) {
		if (skipped(helper)) {
			return;
		}
		land(helper);
		RandomSource random = RandomSource.create(3);
		for (int x = -HALF; x <= HALF; x += APART) {
			for (int z = -HALF; z <= HALF; z += APART) {
				tree(helper, new BlockPos(x + random.nextInt(3) - 1, FLOOR_Y + 1, z + random.nextInt(3) - 1), random);
			}
		}
		measure(helper, List.of(Species.PARROT, Species.COMMON_PIPISTRELLE), 3, 8, "in a wood");
	}

	/** Eagles from goal to goal and in circles over open land. */
	@GameTest(structure = PAD, maxTicks = 2 * MINUTE + 100, padding = 64, skyAccess = true)
	public void aHundredEaglesInTheOpen(GameTestHelper helper) {
		if (skipped(helper)) {
			return;
		}
		land(helper);
		measure(helper, List.of(Species.GOLDEN_EAGLE), 20, 40, "in the open");
	}

	private static boolean skipped(GameTestHelper helper) {
		boolean skipped = System.getenv("BV_COST") == null;
		if (skipped) {
			helper.succeed();
		}
		return skipped;
	}

	private static void land(GameTestHelper helper) {
		Walls.open(helper);
		BlockPos one = helper.absolutePos(new BlockPos(-2 * HALF, 0, -2 * HALF));
		BlockPos other = helper.absolutePos(new BlockPos(2 * HALF, 0, 2 * HALF));
		for (int x = Math.min(one.getX(), other.getX()) >> 4; x <= Math.max(one.getX(), other.getX()) >> 4; x++) {
			for (int z = Math.min(one.getZ(), other.getZ()) >> 4; z <= Math.max(one.getZ(), other.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(-HALF, FLOOR_Y, -HALF, HALF, FLOOR_Y, HALF)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
		}
	}

	/** A trunk of 4 to 6 blocks and a crown two blocks to each side of its top. */
	private static void tree(GameTestHelper helper, BlockPos foot, RandomSource random) {
		int tall = 4 + random.nextInt(3);
		for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-2, tall - 2, -2), foot.offset(2, tall, 2))) {
			helper.setBlock(pos, Blocks.OAK_LEAVES);
		}
		for (int up = 0; up < tall; up++) {
			helper.setBlock(foot.above(up), Blocks.OAK_LOG);
		}
	}

	private static void measure(GameTestHelper helper, List<EntityType<? extends LabAnimal>> kinds, int low, int high, String where) {
		RandomSource random = RandomSource.create(5);
		List<LabAnimal> birds = new ArrayList<>();
		List<Vec3> goals = new ArrayList<>();
		for (int i = 0; i < BIRDS; i++) {
			LabAnimal bird = helper.spawnWithNoFreeWill(kinds.get(i % kinds.size()), goal(helper, random, low, high));
			bird.manual();
			bird.setNoGravity(true);
			bird.setDeltaMovement(new Vec3(bird.wings().cruise() / 20, 0, 0));
			bird.setYRot(Direction.EAST.toYRot());
			birds.add(bird);
			goals.add(helper.absoluteVec(goal(helper, random, low, high)));
		}
		long[] nanos = {0};
		int[] reached = {0}, ticks = {0};
		helper.onEachTick(() -> {
			ticks[0]++;
			long from = System.nanoTime();
			for (int i = 0; i < BIRDS; i++) {
				LabAnimal bird = birds.get(i);
				bird.wings().toward(goals.get(i), bird.wings().cruise(), Wings.CALM);
			}
			nanos[0] += ticks[0] > MINUTE ? System.nanoTime() - from : 0;
			for (int i = 0; i < BIRDS; i++) {
				if (birds.get(i).position().distanceTo(goals.get(i)) < 2.5) {
					goals.set(i, helper.absoluteVec(goal(helper, random, low, high)));
					reached[0]++;
				}
			}
		});
		helper.runAfterDelay(2 * MINUTE, () -> {
			System.out.println("COST " + BIRDS + " birds " + where + ": " + nanos[0] / BIRDS / (ticks[0] - MINUTE)
					+ " ns a bird and tick, " + reached[0] + " goals");
			helper.succeed();
		});
	}

	/** A place with a block of free air to each side. */
	private static Vec3 goal(GameTestHelper helper, RandomSource random, int low, int high) {
		while (true) {
			BlockPos at = new BlockPos(random.nextInt(2 * HALF - 10) - HALF + 5, FLOOR_Y + low + random.nextInt(high - low),
					random.nextInt(2 * HALF - 10) - HALF + 5);
			if (BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, 1, 1))
					.allMatch(pos -> helper.getBlockState(pos).isAir())) {
				return Vec3.atCenterOf(at);
			}
		}
	}
}
