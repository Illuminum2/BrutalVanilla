package brutalvanilla.lab.test;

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
import net.minecraft.world.phys.Vec3;

/**
 * What a colony costs that looks for places to lie at the same time: no animal reads many blocks in one tick. With
 * {@code BV_COST=1} in the environment it goes on for minutes and prints the times of the second half, one test at a time on
 * a quiet computer.
 */
public final class PlaceCostGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int MANY = 30, PACK = 8, SECOND = 20, ROUND = 15 * SECOND;
	private static final boolean TIMED = System.getenv("BV_COST") != null;
	private static final int ROUNDS = TIMED ? 12 : 1, TICKS = ROUNDS * ROUND + 5 * SECOND;
	/** Blocks one animal may read in a tick, whatever it looks for. */
	private static final int MOST_READS = 2500;
	/** The top of the ground and of the water, and how far both go. */
	private static final int TOP = 4, LAND = -20, LAKE = 20, SIDE = 20;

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

	/** A pack, not thirty: each looks at every other for the hunt, and that count is not one of a search. */
	@GameTest(structure = PAD, maxTicks = 12 * ROUND + 10 * SECOND, padding = 48, skyAccess = true)
	public void aWolfPackFindsNoFood(GameTestHelper helper) {
		shore(helper);
		measure(helper, Species.GREY_WOLF, PACK, -5, TOP + 1, HUNGRY, "wolves, no food");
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
		helper.onEachTick(() -> {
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
					helper.assertTrue(cost.mostReads <= MOST_READS, "read " + cost.mostReads + " blocks in one tick");
				})
				.thenSucceed();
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

	private static void measure(GameTestHelper helper, EntityType<Grazer> species, int from, int y, Drives drives,
			String what) {
		measure(helper, species, MANY, from, y, drives, what);
	}

	/** Two rows of them along the shore, put back with these drives at the start of each round. */
	private static void measure(GameTestHelper helper, EntityType<Grazer> species, int many, int from, int y, Drives drives,
			String what) {
		List<LabAnimal> herd = new ArrayList<>();
		List<Vec3> starts = new ArrayList<>();
		List<TickCost> costs = new ArrayList<>();
		for (int i = 0; i < many; i++) {
			Vec3 start = new Vec3(from + 0.5 + i % 2 * 3, y, (i / 2 - many / 4) * 2.5 + 0.5);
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
				for (int i = 0; i < many; i++) {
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
			System.out.printf("COST %s: %d blocks read in one tick at most; one animal's tick %.1f us in the mean, 99.9 %% %.0f us,"
					+ " %.0f us at most; all of them %.2f ms at most; dearest ticks and their blocks %s; %s%n",
					what, most, Arrays.stream(sorted).average().orElse(0) / 1e3, sorted[(int) (sorted.length * 0.999)] / 1e3,
					sorted[sorted.length - 1] / 1e3, all[0] / 1e6,
					dearest.stream().map(cost -> cost.mostNanos / 1000 + " us/" + cost.readsThen).toList(),
					herd.getFirst().behaviour() + ": " + herd.getFirst().reason());
			TickCost.forget(herd);
			helper.assertTrue(most <= MOST_READS, what + ": one read " + most + " blocks in one tick");
			helper.succeed();
		});
	}
}
