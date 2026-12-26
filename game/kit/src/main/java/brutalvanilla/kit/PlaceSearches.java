package brutalvanilla.kit;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;

/** The {@link PlaceSearch}es of one animal by what it looks for, each carried on over the ticks. */
final class PlaceSearches {
	/** Ticks after which a search broken off or finished holds no more, and blocks the animal may have moved. Provisional. */
	private static final int HOLDS = 20;
	private static final double MOVED = 4;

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

	/** Its search for {@code what} from {@code feet}: the one that goes on or just ended, else one begun now. */
	PlaceSearch of(Object what, BlockPos feet, Supplier<PlaceSearch> begins) {
		Running run = running.get(what);
		if (run == null || mob.tickCount - run.last > HOLDS || !run.search.isFrom(feet, MOVED)) {
			run = new Running(begins.get());
			running.put(what, run);
			run.last = mob.tickCount;
			run.search.goOn();
		}
		return run.search;
	}

	/** Each tick it may look round: carries them on; true as one ends, so that it goes there without a pause. */
	boolean goOn() {
		if (running.isEmpty()) {
			return false;
		}
		running.values().removeIf(run -> mob.tickCount - run.last > HOLDS);
		boolean ended = false;
		for (Running run : running.values()) {
			if (!run.search.done()) {
				run.search.goOn();
				run.last = mob.tickCount;
				ended |= run.search.done();
			}
		}
		return ended;
	}

	/** Whether one still goes on. */
	boolean looking() {
		return running.values().stream().anyMatch(run -> !run.search.done());
	}

	void forget() {
		running.clear();
	}
}
