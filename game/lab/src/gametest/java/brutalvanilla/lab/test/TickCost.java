package brutalvanilla.lab.test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;

/** What an animal's own tick costs, for those a test watches: blocks it reads of the world, and time. */
public final class TickCost {
	private static final Map<UUID, TickCost> WATCHED = new ConcurrentHashMap<>();
	/** Counted on the server's thread alone, null while no watched animal ticks. */
	private static volatile TickCost now;

	/** Blocks read in its last tick, and in its dearest one. */
	int reads, mostReads;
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

	/** A block or fluid of the world was read. */
	public static void read() {
		TickCost cost = now;
		if (cost != null) {
			cost.reads++;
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
		now = cost;
		long from = System.nanoTime();
		try {
			tick.run();
		} finally {
			cost.nanos = System.nanoTime() - from;
			now = null;
		}
		cost.mostReads = Math.max(cost.mostReads, cost.reads);
		if (cost.nanos > cost.mostNanos) {
			cost.mostNanos = cost.nanos;
			cost.readsThen = cost.reads;
		}
	}
}
