package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.HuntDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** PROBE, not to be merged: what the flee searches and the pack's looks cost, both ways in turn in one run. */
public final class ProbeCostGameTest {
	private static final int SIZE = 101, C = 50, SKIP = 40;
	private static final int[] FLEE = {0, 1, 2, 0, 1, 2, 2, 1, 0, 0, 1, 2, 2, 1, 0}, OPEN = {0, 0, 0, 0, 0},
			PACK = {0, 1, 0, 1, 1, 0, 0, 1, 1, 0};

	private record Scene(String name, int[] variants, int half) {}

	private static final List<Scene> SCENES = List.of(new Scene("pen9", FLEE, 5), new Scene("pen21", FLEE, 11),
			new Scene("open", OPEN, 0), new Scene("pack", PACK, 0));

	private final List<Grazer> animals = new ArrayList<>();
	private Mob wolf;
	private int length;
	private int scene, window, tick;
	private static long began;
	private static final List<Long> LEVEL = new ArrayList<>();
	private final List<Long> routine = new ArrayList<>();
	private long lastFlee, lastHunt;

	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 60000, padding = 64, skyAccess = true)
	public void measures(GameTestHelper helper) {
		ServerTickEvents.START_LEVEL_TICK.register(level -> {
			if (level == helper.getLevel()) {
				began = System.nanoTime();
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level == helper.getLevel()) {
				LEVEL.add(System.nanoTime() - began);
			}
		});
		BlockPos a = helper.absolutePos(new BlockPos(-16, 0, -16)), b = helper.absolutePos(new BlockPos(SIZE + 16, 0, SIZE + 16));
		for (int x = Math.min(a.getX(), b.getX()) >> 4; x <= Math.max(a.getX(), b.getX()) >> 4; x++) {
			for (int z = Math.min(a.getZ(), b.getZ()) >> 4; z <= Math.max(a.getZ(), b.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		helper.onEachTick(() -> step(helper));
	}

	private void step(GameTestHelper helper) {
		if (scene == SCENES.size()) {
			helper.succeed();
			return;
		}
		Scene now = SCENES.get(scene);
		length = now.name.equals("pack") ? 1240 : 240;
		if (tick == 0) {
			if (window == 0 || now.half > 0) {
				build(helper, now);
			}
			GroundFlee.probeAfter = now.variants[window];
			HuntDriver.probeLazy = now.variants[window] == 1;
		}
		if (now.name.equals("pack") && tick % 240 == 0) {
			animals.forEach(a -> a.automatic("morning"));
		}
		if (now.name.equals("open") && tick % 160 == 0) {
			place(helper, 4);
		}
		if (tick == SKIP) {
			reset();
		}
		if (tick > SKIP) {
			routine.add(GroundFlee.probeNanos - lastFlee + HuntDriver.probeNanos - lastHunt);
		}
		lastFlee = GroundFlee.probeNanos;
		lastHunt = HuntDriver.probeNanos;
		if (++tick < length) {
			return;
		}
		System.out.printf(Locale.ROOT, "PROBE %s w%d v%d animals %d ticked %d doing %s | routine us %s | level us %s | searches %d paths %d"
				+ " failed %d pauses %d fleeTicks %d found %s ended %s gaps %s | looks %d hungry %d mates %d%n", now.name, window,
				now.variants[window], animals.stream().filter(Grazer::isAlive).count(),
				animals.getFirst().tickCount, animals.getFirst().behaviour(), stats(routine), stats(LEVEL),
				GroundFlee.probeSearches, GroundFlee.probePaths, GroundFlee.probeFailed, GroundFlee.probePauses,
				GroundFlee.probeTicks, histogram(GroundFlee.PROBE_FOUND),
				histogram(GroundFlee.PROBE_ENDED), histogram(GroundFlee.PROBE_GAP), HuntDriver.probeLooks, HuntDriver.probeHungry,
				HuntDriver.probeMates);
		tick = 0;
		if (++window == now.variants.length) {
			window = 0;
			scene++;
		}
	}

	private void reset() {
		GroundFlee.probeNanos = GroundFlee.probeSearches = GroundFlee.probePaths = GroundFlee.probeFailed = 0;
		GroundFlee.probeTicks = GroundFlee.probePauses = 0;
		HuntDriver.probeNanos = HuntDriver.probeLooks = HuntDriver.probeHungry = HuntDriver.probeMates = 0;
		Arrays.fill(GroundFlee.PROBE_FOUND, 0);
		Arrays.fill(GroundFlee.PROBE_ENDED, 0);
		Arrays.fill(GroundFlee.PROBE_GAP, 0);
		LEVEL.clear();
		routine.clear();
	}

	/** Failures in a row, then how often. */
	private static String histogram(int[] counts) {
		StringBuilder all = new StringBuilder();
		for (int i = 0; i < counts.length; i++) {
			all.append(counts[i] == 0 ? "" : i + "x" + counts[i] + ",");
		}
		return all.toString();
	}

	private static String stats(List<Long> nanos) {
		long[] sorted = nanos.stream().mapToLong(Long::longValue).sorted().toArray();
		return String.format(Locale.ROOT, "mean %.1f median %.1f p95 %.1f", Arrays.stream(sorted).average().orElse(0) / 1000,
				sorted[sorted.length / 2] / 1000.0, sorted[sorted.length * 95 / 100] / 1000.0);
	}

	private void build(GameTestHelper helper, Scene now) {
		animals.forEach(Grazer::discard);
		animals.clear();
		if (wolf != null) {
			wolf.discard();
		}
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				boolean fence = now.half > 0 && Math.max(Math.abs(x - C), Math.abs(z - C)) == now.half;
				helper.setBlock(x, 2, z, fence ? Blocks.OAK_FENCE : Blocks.AIR);
				helper.setBlock(x, 3, z, Blocks.AIR);
			}
		}
		// On a rock two blocks up: a fence is solid to the eye, and over it they see it.
		for (int y = 2; now.half > 0 && y < 4; y++) {
			helper.setBlock(C + now.half + 1, y, C, Blocks.STONE);
		}
		boolean pack = now.name.equals("pack");
		for (int i = 0; i < (pack ? 10 : 20); i++) {
			Grazer one = helper.spawnWithNoFreeWill(pack ? Species.GREY_WOLF : Species.DOMESTIC_SHEEP,
					new Vec3(C - 3 + i % 5 * 1.5, 2, C - 2.5 + i / 5 * 1.5));
			one.automatic("morning");
			animals.add(one);
		}
		if (!pack) {
			wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(C + Math.max(now.half, 6) + 1.5, 4, C + 0.5));
		}
	}

	/** Back to the middle, the wolf beside them: a new flight over open ground. */
	private void place(GameTestHelper helper, double off) {
		for (int i = 0; i < animals.size(); i++) {
			Vec3 to = helper.absoluteVec(new Vec3(C - 3 + i % 5 * 1.5, 2, C - 2.5 + i / 5 * 1.5));
			animals.get(i).teleportTo(to.x, to.y, to.z);
		}
		Vec3 to = helper.absoluteVec(new Vec3(C + 3 + off, 2, C + 0.5));
		wolf.teleportTo(to.x, to.y, to.z);
	}
}
