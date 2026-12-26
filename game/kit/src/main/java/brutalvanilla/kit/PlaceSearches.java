package brutalvanilla.kit;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;

/** The {@link PlaceSearch}es of one animal by what it looks for, each carried on over the ticks. */
final class PlaceSearches {
	/** Ticks after which a search broken off or finished holds no more, and blocks the animal may have moved. Provisional. */
	private static final int HOLDS = 20;
	static final double MOVED = 4;

	private final AnimatedMob mob;
	private final Map<Object, Running> running = new HashMap<>();

	private static final class Running {
		private final PlaceSearch search;
		private int last;

		private Running(PlaceSearch search) {
			this.search = search;
		}
	}

	PlaceSearches(AnimatedMob mob) {
		this.mob = mob;
	}

	/** As {@link #kept}, but one that began too far from {@code feet} begins anew. */
	PlaceSearch of(Object what, BlockPos feet, Supplier<PlaceSearch> begins) {
		Running run = running.get(what);
		if (run != null && !run.search.isFrom(feet, MOVED)) {
			running.remove(what);
		}
		return kept(what, begins);
	}

	/**
	 * Its search for {@code what}: the one that goes on or just ended, wherever the animal has walked since, else one
	 * begun now. Who asks must check that the place found still serves.
	 */
	PlaceSearch kept(Object what, Supplier<PlaceSearch> begins) {
		Running run = running.get(what);
		if (run == null || mob.tickCount - run.last > HOLDS) {
			run = new Running(begins.get());
			running.put(what, run);
			run.last = mob.tickCount;
			run.search.goOn();
		}
		return run.search;
	}

	/** Each tick it may look round: carries them on; true as the last ends, so that it goes there without a pause. */
	boolean goOn() {
		if (running.isEmpty()) {
			return false;
		}
		running.values().removeIf(run -> mob.tickCount - run.last > HOLDS);
		if (!looking()) {
			return false;
		}
		for (Running run : running.values()) {
			run.search.goOn();
			run.last = mob.tickCount;    // one that ended before is held for those that go on
		}
		return !looking();
	}

	/** Whether its search for {@code what} goes on or just ended. */
	boolean has(Object what) {
		return running.containsKey(what);
	}

	/** Its next search for {@code what} begins anew. */
	void forget(Object what) {
		running.remove(what);
	}

	/** Whether one still goes on. */
	boolean looking() {
		return running.values().stream().anyMatch(run -> !run.search.done());
	}

	void forget() {
		running.clear();
	}
}
