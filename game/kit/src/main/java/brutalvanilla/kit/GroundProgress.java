package brutalvanilla.kit;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * A server-side snapshot for tests and observers. A goal can outlive a route. The last result stays
 * visible alongside its goal until the next event. Times are server game ticks, checks are the
 * movement guard's probes this tick (not all block reads or vanilla pathfinding work). Landing is the
 * proposed foot position of the next gap crossing from its selection through the last airborne tick.
 */
public record GroundProgress(Intent intent, Phase phase, Owner owner, long started, Intent previous, Outcome outcome,
		long resolved, int checks, @Nullable BlockPos landing) {
	public enum Intent { IDLE, RIDER, SWIM, CLIMB, FLEE, DEFEND, GUARD, WARN, ALERT, FOLLOW, FEED, REST, PASTIME, WANDER }
	public enum Phase { WAITING, APPROACH, ACTION, HOLD, AIRBORNE, RECOVERY }
	public enum Owner { STILL, RIDER, WATER, TREE, GRAVITY, DEFENCE, PATH, DIRECT, CLIP }
	public enum Outcome {
		NONE, ARRIVED, COMPLETED, LOST_SUPPORT, LOST_TARGET, INTERRUPTED, BLOCKED, UNSAFE,
		BLUFF, IMPACT, REFUSED, MISS, COVER, TURN
	}
}
