package brutalvanilla.lab.test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;

/** How often each animal had the game search a path for it, by far the dearest thing a ground animal does. */
public final class PathCount {
	private static final Map<UUID, Integer> SEARCHES = new ConcurrentHashMap<>();

	private PathCount() {}

	public static void add(Entity mob) {
		SEARCHES.merge(mob.getUUID(), 1, Integer::sum);
	}

	static int of(Entity mob) {
		return SEARCHES.getOrDefault(mob.getUUID(), 0);
	}
}
