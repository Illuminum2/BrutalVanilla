package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * One group of each kind, a herd, a colony at its water, a flock, escapes together from a wolf that hunts it (#385).
 * Each animal lives by its own plan. The wolf is vanilla's, with its own mind, and always after the nearest one.
 */
public final class GroupEscapeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int GROUND_Y = 4;
	/** All 9 to 10.5 blocks from where the wolf comes in: within the 12 at which a hen flees. */
	private static final double[][] GROUP = {{10.4, 10.4}, {11.5, 8}, {8, 11.5}, {13.3, 7}, {7, 13.3}};
	private static final Vec3 WOLF = new Vec3(3.5, GROUND_Y + 1, 3.5);
	private static final int SECOND = 20;
	/** How long the wolf hunts them, and how long each one's flight is watched. */
	private static final int HUNT = 20 * SECOND;
	private static final int RUN = 5 * SECOND;
	/** Provisional: how long after the first of them the last may set off. */
	private static final int TOGETHER = 3 * SECOND;
	/** A member further than this from all others is on its own: the plans' {@code follow_group} is at most this. */
	private static final double NEAR = 12;
	private static final int AROUND = 32;

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aReindeerHerdEscapesAndGathersAgain(GameTestHelper helper) {
		escapes(helper, Species.REINDEER, false, true);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aRedDeerHerdEscapesAndGathersAgain(GameTestHelper helper) {
		escapes(helper, Species.RED_DEER, false, true);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aSaigaHerdEscapesAndGathersAgain(GameTestHelper helper) {
		escapes(helper, Species.SAIGA_ANTELOPE, false, true);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aCapybaraHerdEscapesByItsWaterAndGathersAgain(GameTestHelper helper) {
		escapes(helper, Species.CAPYBARA, true, true);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aSealColonyEscapesIntoTheWater(GameTestHelper helper) {
		escapes(helper, Species.GREY_SEAL, true, false);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aMarmotColonyEscapesTogether(GameTestHelper helper) {
		escapes(helper, Species.ALPINE_MARMOT, false, false);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aFlockOfHensEscapesTogether(GameTestHelper helper) {
		escapes(helper, Species.CHICKEN, false, false);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aGullColonyEscapesByAir(GameTestHelper helper) {
		escapes(helper, Species.EUROPEAN_HERRING_GULL, false, false);
	}

	/** @param gathers its plan follows its group: once the wolf is gone, each has another near again */
	private static void escapes(GameTestHelper helper, EntityType<Grazer> type, boolean pool, boolean gathers) {
		ground(helper, pool);
		List<Grazer> group = new ArrayList<>();
		for (double[] at : GROUP) {
			Grazer one = helper.spawnWithNoFreeWill(type, new Vec3(at[0], GROUND_Y + 1, at[1]));
			one.automatic("morning");
			group.add(one);
		}
		Vec3 came = helper.absoluteVec(WOLF);
		// Per animal: the tick its flight started, where the wolf was then, how far from there it was, and the furthest it got.
		long[] started = new long[group.size()];
		Vec3[] fled = new Vec3[group.size()];
		double[] from = new double[group.size()], furthest = new double[group.size()];
		Wolf[] wolf = {null};
		double[] hunted = {0};
		helper.onEachTick(() -> {
			if (wolf[0] != null && wolf[0].isAlive() && wolf[0].tickCount % SECOND == 0) {
				group.stream().filter(Grazer::isAlive).min(Comparator.comparingDouble(wolf[0]::distanceTo))
						.ifPresent(wolf[0]::setTarget);
				hunted[0] = Math.max(hunted[0], wolf[0].position().distanceTo(came));
			}
			for (int i = 0; i < group.size(); i++) {
				if (started[i] == 0 && wolf[0] != null && flees(group.get(i))) {
					started[i] = helper.getTick();
					fled[i] = wolf[0].position();
					from[i] = group.get(i).position().subtract(fled[i]).horizontalDistance();
				}
				if (started[i] != 0 && helper.getTick() - started[i] <= RUN) {
					furthest[i] = Math.max(furthest[i], group.get(i).position().subtract(fled[i]).horizontalDistance());
				}
			}
		});
		helper.startSequence()
				.thenIdle(2 * SECOND)
				.thenExecute(() -> wolf[0] = helper.spawn(EntityTypes.WOLF, WOLF))
				.thenIdle(HUNT)
				.thenExecute(() -> {
					long first = Arrays.stream(started).filter(at -> at != 0).min().orElse(0);
					for (int i = 0; i < started.length; i++) {
						Grazer one = group.get(i);
						String who = String.format(Locale.ROOT, "%d (%s: %s) ", i, one.behaviour(), one.reason());
						helper.assertTrue(started[i] != 0, who + "never fled");
						helper.assertTrue(started[i] - first <= TOGETHER,
								who + "set off " + (started[i] - first) + " ticks after the first");
						helper.assertTrue(furthest[i] > from[i] + 1,
								who + "got no further off: " + from[i] + " to " + furthest[i]);
					}
					// The walls leave them nowhere further to run: in 20 s the wolf may get one that fled as it should.
					group.removeIf(one -> !one.isAlive());
					helper.assertTrue(group.size() >= started.length - 1, "only " + group.size() + " got away");
					helper.assertTrue(hunted[0] > 3, "the wolf never hunted");
					wolf[0].discard();
				})
				.thenWaitUntil(() -> {
					for (Grazer one : group) {
						helper.assertTrue(!flees(one), "still fleeing: " + one.reason());
						double nearest = group.stream().filter(other -> other != one).mapToDouble(one::distanceTo).min()
								.orElseThrow();
						helper.assertTrue(!gathers || nearest <= NEAR, "alone, " + nearest + " off: " + one.reason());
					}
				})
				.thenSucceed();
	}

	private static boolean flees(Grazer animal) {
		return animal.behaviour().equals("flee");
	}

	/** A walled meadow, its far third a pool four blocks deep if they need water. */
	private static void ground(GameTestHelper helper, boolean pool) {
		// A gull flies off beyond the padding, where nothing ticks unless it is loaded.
		BlockPos low = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos high = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		for (int x = Math.min(low.getX(), high.getX()) >> 4; x <= Math.max(low.getX(), high.getX()) >> 4; x++) {
			for (int z = Math.min(low.getZ(), high.getZ()) >> 4; z <= Math.max(low.getZ(), high.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				helper.setBlock(x, 0, z, Blocks.STONE);
				for (int y = 1; y <= GROUND_Y; y++) {
					helper.setBlock(x, y, z, pool && x > 15 && !edge ? Blocks.WATER
							: y == GROUND_Y ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
				for (int y = GROUND_Y + 1; edge && y <= GROUND_Y + 3; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
	}
}
