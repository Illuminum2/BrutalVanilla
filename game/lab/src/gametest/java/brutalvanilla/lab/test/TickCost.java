package brutalvanilla.lab.test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** What an animal's own tick costs, for those a test watches: blocks it reads of the world, and time. */
public final class TickCost {
	private static final Map<UUID, TickCost> WATCHED = new ConcurrentHashMap<>();
	/** The animal whose tick runs, null while none does, and the thread it runs on: others read the world meanwhile. */
	private static volatile @Nullable TickCost now;
	private static volatile @Nullable Thread on;

	/** Blocks read in its last tick, and in its dearest one, those of the game's own path searches apart. */
	int reads, mostReads, pathReads, mostPathReads, terrainReads, mostTerrainReads;
	/** Path searches of the game it started in its last tick, and in that with the most of them. */
	int paths, mostPaths;
	private boolean inPath;
	/** Nanoseconds of its last tick, and of its dearest one since {@link #warm}. */
	long nanos, mostNanos;
	/** Blocks read in that dearest one: few of them tell of a pause of the computer. */
	int readsThen;

	private TickCost() {}

	static TickCost watch(Entity mob) {
		return WATCHED.computeIfAbsent(mob.getUUID(), id -> new TickCost());
	}

	static void forget(List<? extends Entity> mobs) {
		mobs.forEach(mob -> WATCHED.remove(mob.getUUID()));
	}

	/** Its dearest tick counts from now on. */
	void warm() {
		mostNanos = 0;
	}

	private static @Nullable TickCost counting() {
		TickCost cost = now;
		return cost != null && Thread.currentThread() == on ? cost : null;
	}

	/** A block or fluid of the world was read. */
	public static void read() {
		TickCost cost = counting();
		if (cost == null) {
			return;
		}
		if (cost.inPath) {
			cost.pathReads++;
		} else {
			cost.reads++;
		}
	}

	/** A block was read by the animals' own cheap way, past the game's. */
	public static void readTerrain() {
		TickCost cost = counting();
		if (cost != null) {
			cost.terrainReads++;
		}
	}

	/** Runs a path search of the game. */
	public static <T> T ofPath(Supplier<T> search) {
		TickCost cost = counting();
		if (cost == null) {
			return search.get();
		}
		cost.paths++;
		cost.inPath = true;
		try {
			return search.get();
		} finally {
			cost.inPath = false;
		}
	}

	/** Runs this animal's tick, and counts it if it is watched. */
	public static void of(Entity mob, Runnable tick) {
		TickCost cost = WATCHED.get(mob.getUUID());
		if (cost == null) {
			tick.run();
			return;
		}
		cost.reads = 0;
		cost.pathReads = 0;
		cost.paths = 0;
		cost.terrainReads = 0;
		on = Thread.currentThread();
		now = cost;
		long from = System.nanoTime();
		try {
			tick.run();
		} finally {
			cost.nanos = System.nanoTime() - from;
			now = null;
		}
		cost.mostReads = Math.max(cost.mostReads, cost.reads);
		cost.mostTerrainReads = Math.max(cost.mostTerrainReads, cost.terrainReads);
		cost.mostPaths = Math.max(cost.mostPaths, cost.paths);
		cost.mostPathReads = Math.max(cost.mostPathReads, cost.pathReads);
		if (cost.nanos > cost.mostNanos) {
			cost.mostNanos = cost.nanos;
			cost.readsThen = cost.reads;
		}
	}
}
