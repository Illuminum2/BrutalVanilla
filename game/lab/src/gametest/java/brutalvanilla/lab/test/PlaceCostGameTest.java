package brutalvanilla.lab.test;

import brutalvanilla.kit.Wings;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

/**
 * What a colony costs that looks for places to lie at the same time: no animal reads many blocks in one tick. With
 * {@code BV_COST=1} in the environment it goes on for minutes and prints the times of the second half, one test at a time on
 * a quiet computer.
 */
public final class PlaceCostGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int MANY = 30, SECOND = 20, ROUND = 15 * SECOND;
	private static final boolean TIMED = System.getenv("BV_COST") != null;
	private static final int ROUNDS = TIMED ? 12 : 1, TICKS = ROUNDS * ROUND + 5 * SECOND;
	/** Blocks one animal may read in a tick, whatever it looks for. */
	private static final int MOST_READS = 2500;
	/** The top of the ground and of the water, and how far both go. */
	private static final int TOP = 4, LAND = -20, LAKE = 20, SIDE = 20;
	private static final int MIDDLE = 12;

	/** What a herd is put back with, and the time of day it lives in. */
	private record Drives(String day, double hunger, double tired) {}

	private static final Drives TIRED = new Drives("tired", 0, 1), HUNGRY = new Drives("day", 0.9, 0),
			IDLE = new Drives("day", 0, 0);

	/** The bank is near and good. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySealsComeOut(GameTestHelper helper) {
		shore(helper);
		for (int z = -SIDE; z <= SIDE; z++) {
			mark(helper, -1, z, Blocks.CARPET.cyan());
		}
		measure(helper, Species.GREY_SEAL, 8, "seals, a good bank");
	}

	/** Its bank is single blocks in the water, too small for it. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySealsFindNoRoomToLie(GameTestHelper helper) {
		shore(helper);
		for (int z = -SIDE + 2; z <= SIDE; z += 4) {
			helper.setBlock(3, TOP, z, Blocks.STONE);
			mark(helper, 3, z, Blocks.CARPET.cyan());
		}
		measure(helper, Species.GREY_SEAL, 8, "seals, a bank too small");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySealsFindNoBank(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.GREY_SEAL, 8, "seals, no bank");
	}

	/** Ice on the whole lake: they look for air and find none. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySealsFindNoAir(GameTestHelper helper) {
		shore(helper);
		for (int x = 0; x < LAKE; x++) {
			for (int z = -SIDE; z <= SIDE; z++) {
				helper.setBlock(x, TOP, z, Blocks.PACKED_ICE);
			}
		}
		measure(helper, Species.GREY_SEAL, 8, TOP - 2, TIRED, "seals, under ice");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyAddaxGoToCover(GameTestHelper helper) {
		shore(helper);
		for (int z = -SIDE; z <= SIDE; z++) {
			mark(helper, LAND + 2, z, Blocks.CARPET.blue());
		}
		measure(helper, Species.ADDAX, -5, "addax, cover");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyAddaxFindNoCover(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.ADDAX, -5, "addax, no cover");
	}

	/** Divers look for food down to the bed, and there is none. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyOttersFindNoFish(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.EURASIAN_OTTER, 8, TOP, HUNGRY, "otters, no fish");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyPikeFindNoFish(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.NORTHERN_PIKE, 8, TOP - 1, HUNGRY, "pike, no fish");
	}

	/** Ashore with the lake gone, neither tired nor hungry: they want to go back. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySealsFindNoWater(GameTestHelper helper) {
		shore(helper);
		for (int x = 0; x < LAKE; x++) {
			for (int z = -SIDE; z <= SIDE; z++) {
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, Blocks.DIRT);
				}
			}
		}
		measure(helper, Species.GREY_SEAL, -5, TOP + 1, IDLE, "seals, no water");
	}

	/** Idle ashore they stroll about their bank, which is not there. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyOttersStrollWithNoBank(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.EURASIAN_OTTER, -5, TOP + 1, IDLE, "otters, no bank");
	}

	/** The searches of the animals of the ground, hungry with none of their food near. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtySquirrelsFindNoFood(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.RED_SQUIRREL, -5, TOP + 1, HUNGRY, "squirrels, no food");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyCatsFindNoFood(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.DOMESTIC_CAT, -5, TOP + 1, HUNGRY, "cats, no food");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyLionsFindNoFood(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.LION, -5, TOP + 1, HUNGRY, "lions, no food");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyWolvesFindNoFood(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.GREY_WOLF, -5, TOP + 1, HUNGRY, "wolves, no food");
	}

	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void thirtyAddaxFindNoFood(GameTestHelper helper) {
		shore(helper);
		for (int x = LAND; x < 0; x++) {
			for (int z = -SIDE - 1; z <= SIDE + 1; z++) {
				helper.setBlock(x, TOP, z, Blocks.SAND);
			}
		}
		measure(helper, Species.ADDAX, -5, TOP + 1, HUNGRY, "addax, no food");
	}

	/** With its kill it looks for cover to carry it to, and there is none: it eats where it is. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 48, skyAccess = true)
	public void aCatFindsNoCoverForItsKill(GameTestHelper helper) {
		shore(helper);
		LabAnimal cat = helper.spawn(Species.DOMESTIC_CAT, new Vec3(-10.5, TOP + 1, 0.5));
		cat.automatic("day");
		helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(-7.5, TOP + 1, 0.5));
		TickCost cost = TickCost.watch(cat);
		int[] looks = {0};
		helper.onEachTick(() -> {
			looks[0] += cat.reason().startsWith("looks for its") ? 1 : 0;
			if (!cat.behaviour().equals("eat_kill")) {
				cat.drives(0.9, 0, false);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.reason().equals("eating"),
						"does not eat its kill, " + cat.behaviour() + ": " + cat.reason()))
				.thenExecuteAfter(SECOND, () -> {
					System.out.printf("COST cat, no cover for its kill: %d blocks read in one tick at most%n", cost.mostReads);
					TickCost.forget(List.of(cat));
					helper.assertTrue(looks[0] > 0 && looks[0] <= SECOND, "looked for cover for " + looks[0] + " ticks");
					helper.assertTrue(cost.mostReads <= MOST_READS, "read " + cost.mostReads + " blocks in one tick");
				})
				.thenSucceed();
	}

	/** Its place lies under a wide roof on no walls: many ways lead in from the sides, none from above. */
	@GameTest(structure = PAD, maxTicks = 70 * SECOND, padding = 48, skyAccess = true)
	public void anEagleComesDownUnderARoof(GameTestHelper helper) {
		cover(helper, 7, Blocks.STONE, false);
		comeDown(helper, Species.GOLDEN_EAGLE, 1, "an eagle, a roof");
	}

	/** Its place lies in a crown that is closed all round. */
	@GameTest(structure = PAD, maxTicks = 70 * SECOND, padding = 48, skyAccess = true)
	public void anEagleComesDownIntoAClosedCrown(GameTestHelper helper) {
		cover(helper, 4, Blocks.OAK_LEAVES, true);
		comeDown(helper, Species.GOLDEN_EAGLE, 1, "an eagle, a closed crown");
	}

	@GameTest(structure = PAD, maxTicks = 70 * SECOND, padding = 48, skyAccess = true)
	public void eightVulturesComeDownUnderARoof(GameTestHelper helper) {
		cover(helper, 7, Blocks.STONE, false);
		comeDown(helper, Species.GRIFFON_VULTURE, 8, "8 vultures, a roof");
	}

	/** Covers the middle of the pad, 5 blocks up, with walls or none. */
	private static void cover(GameTestHelper helper, int wide, Block block, boolean walls) {
		Walls.open(helper);
		for (int x = -wide; x <= wide; x++) {
			for (int z = -wide; z <= wide; z++) {
				boolean wall = walls && (Math.abs(x) == wide || Math.abs(z) == wide);
				for (int y = wall ? 1 : 5; y <= 5; y++) {
					helper.setBlock(MIDDLE + x, y, MIDDLE + z, block.defaultBlockState()
							.trySetValue(LeavesBlock.PERSISTENT, true));
				}
			}
		}
	}

	/**
	 * Birds that would land at one place, for a minute: one that is down is put back over it at once, one that gives up
	 * after 10 s, sooner than any would come back to a place it gave up.
	 */
	private static void comeDown(GameTestHelper helper, EntityType<? extends LabAnimal> species, int many, String what) {
		Vec3 place = helper.absoluteVec(new Vec3(MIDDLE + 0.5, 1, MIDDLE + 0.5));
		List<LabAnimal> birds = new ArrayList<>();
		List<TickCost> costs = new ArrayList<>();
		for (int i = 0; i < many; i++) {
			LabAnimal bird = helper.spawnWithNoFreeWill(species, new Vec3(MIDDLE, 14 + 2 * i, MIDDLE));
			bird.manual();
			bird.setNoGravity(true);
			birds.add(bird);
			costs.add(TickCost.watch(bird));
		}
		int[] ends = {0, 0, 0};    // landed, gave up, blocks all of them read in one tick
		int[] waits = new int[many];
		List<Long> times = new ArrayList<>();
		helper.onEachTick(() -> {
			int all = 0;
			for (int i = 0; i < many; i++) {
				LabAnimal bird = birds.get(i);
				if (waits[i] > 0) {
					waits[i]--;
					continue;
				}
				Wings.Landing[] landing = {Wings.Landing.FLYING};
				TickCost.of(bird, () -> landing[0] = bird.wings().land(place, bird.wings().cruise(), Wings.CALM));
				all += costs.get(i).reads;
				if (helper.getTick() > 20 * SECOND) {
					times.add(costs.get(i).nanos);
				}
				if (landing[0] != Wings.Landing.FLYING) {
					boolean landed = landing[0] == Wings.Landing.LANDED;
					ends[landed ? 0 : 1]++;
					waits[i] = landed ? 0 : 10 * SECOND;
					bird.wings().stop();
					bird.setPos(place.add(0, 13 + 2 * i, 0));
					bird.setNoGravity(true);
				}
			}
			ends[2] = Math.max(ends[2], all);
		});
		helper.runAfterDelay(60 * SECOND, () -> {
			int most = costs.stream().mapToInt(cost -> cost.mostReads).max().orElse(0);
			long[] sorted = times.stream().mapToLong(Long::longValue).sorted().toArray();
			System.out.printf("COST %s: %d blocks read in one tick at most, %d by all of them, %d of its own"
					+ " terrain; one bird's tick once warm %.1f us in the mean, 99.9 %% %.0f us, %.0f us at most;"
					+ " landed %d times, gave up %d times%n", what, most, ends[2],
					costs.stream().mapToInt(cost -> cost.mostTerrainReads).max().orElse(0),
					Arrays.stream(sorted).average().orElse(0) / 1e3, sorted[(int) (sorted.length * 0.999)] / 1e3,
					sorted[sorted.length - 1] / 1e3, ends[0], ends[1]);
			TickCost.forget(birds);
			int own = costs.stream().mapToInt(cost -> cost.mostTerrainReads).max().orElse(0);
			helper.assertTrue(own <= MOST_READS, what + ": one read " + own + " blocks of its own terrain in one tick");
			helper.assertTrue(most <= MOST_READS, what + ": one read " + most + " blocks in one tick");
			helper.succeed();
		});
	}

	private static void mark(GameTestHelper helper, int x, int z, Block mark) {
		helper.setBlock(x, TOP + 1, z, mark);
	}

	/** Land and a lake side by side, in a rim that holds its water. */
	private static void shore(GameTestHelper helper) {
		Walls.open(helper);
		for (int x = LAND; x <= LAKE; x++) {
			for (int z = -SIDE - 1; z <= SIDE + 1; z++) {
				boolean water = x >= 0 && x < LAKE && Math.abs(z) <= SIDE;
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, water ? Blocks.WATER : y == TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT);
				}
			}
		}
	}

	private static void measure(GameTestHelper helper, EntityType<Grazer> species, int from, String what) {
		measure(helper, species, from, from > 0 ? TOP : TOP + 1, TIRED, what);
	}

	/** Two rows of them along the shore, put back with these drives at the start of each round. */
	private static void measure(GameTestHelper helper, EntityType<Grazer> species, int from, int y, Drives drives,
			String what) {
		List<LabAnimal> herd = new ArrayList<>();
		List<Vec3> starts = new ArrayList<>();
		List<TickCost> costs = new ArrayList<>();
		for (int i = 0; i < MANY; i++) {
			Vec3 start = new Vec3(from + 0.5 + i % 2 * 3, y, (i / 2 - MANY / 4) * 2.5 + 0.5);
			LabAnimal animal = helper.spawn(species, start);
			animal.automatic(drives.day);
			herd.add(animal);
			starts.add(helper.absoluteVec(start));
			costs.add(TickCost.watch(animal));
		}
		int[] ticks = {0};
		long[] all = {0, 0, 0};    // their dearest tick together, the sum of all, the dearest of one
		List<Long> single = new ArrayList<>();
		helper.onEachTick(() -> {
			int tick = ticks[0]++;
			if (tick % ROUND == 0) {
				for (int i = 0; i < MANY; i++) {
					herd.get(i).setPos(starts.get(i));
					herd.get(i).drives(drives.hunger, drives.tired, false);
				}
			}
			if (tick == ROUNDS * ROUND / 2) {
				costs.forEach(TickCost::warm);
			} else if (tick > ROUNDS * ROUND / 2) {
				long sum = costs.stream().mapToLong(cost -> cost.nanos).sum();
				all[0] = Math.max(all[0], sum);
				all[1] += sum;
				costs.forEach(cost -> {
					single.add(cost.nanos);
					cost.nanos = 0;    // one that has died costs nothing
				});
			}
		});
		helper.runAfterDelay(TICKS, () -> {
			long[] sorted = single.stream().mapToLong(Long::longValue).sorted().toArray();
			int most = costs.stream().mapToInt(cost -> cost.mostReads).max().orElse(0);
			List<TickCost> dearest = costs.stream().sorted(Comparator.comparingLong(cost -> -cost.mostNanos)).limit(4).toList();
			System.out.printf("COST %s: %d blocks read in one tick at most, %d more by path searches, of which"
					+ " %d, %d of its own terrain; one animal's tick %.1f us in the mean, 99.9 %% %.0f us, %.0f us at most;"
					+ " all of them %.2f ms at most; dearest ticks and their blocks %s; %s%n",
					what, most, costs.stream().mapToInt(cost -> cost.mostPathReads).max().orElse(0),
					costs.stream().mapToInt(cost -> cost.mostPaths).max().orElse(0),
					costs.stream().mapToInt(cost -> cost.mostTerrainReads).max().orElse(0),
					Arrays.stream(sorted).average().orElse(0) / 1e3, sorted[(int) (sorted.length * 0.999)] / 1e3,
					sorted[sorted.length - 1] / 1e3, all[0] / 1e6,
					dearest.stream().map(cost -> cost.mostNanos / 1000 + " us/" + cost.readsThen).toList(),
					herd.getFirst().behaviour() + ": " + herd.getFirst().reason());
			TickCost.forget(herd);
			helper.assertTrue(most <= MOST_READS, what + ": one read " + most + " blocks in one tick");
			helper.succeed();
		});
	}
}
