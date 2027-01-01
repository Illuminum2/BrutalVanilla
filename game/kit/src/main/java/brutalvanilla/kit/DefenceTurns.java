package brutalvanilla.kit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/** Per-level allowance for optional searches and the strikes whose matching motion interval ends this tick. */
final class DefenceTurns {
	private static final int DETOURS_PER_TICK = 8;
	private static final Map<ServerLevel, DefenceTurns> LEVELS = new WeakHashMap<>();
	private final List<Contact> contacts = new ArrayList<>();
	private long detourTick;
	private int detours;

	static DefenceTurns of(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, _ -> new DefenceTurns());
	}

	/** One reservation per blocked approach. Dropping a route leaves that place unused. */
	long detourAt(long now) {
		if (detourTick < now) {
			detourTick = now;
			detours = 0;
		}
		if (detours == DETOURS_PER_TICK) {
			detourTick++;
			detours = 0;
		}
		detours++;
		return detourTick;
	}

	interface Contact {
		void afterMotion(ServerLevel level);
	}

	void afterMotion(Contact strike) {
		contacts.add(strike);
	}

	static void finish(ServerLevel level) {
		DefenceTurns turns = LEVELS.get(level);
		if (turns != null) {
			for (Contact blow : turns.contacts) {
				blow.afterMotion(level);
			}
			turns.contacts.clear();
		}
	}
}
