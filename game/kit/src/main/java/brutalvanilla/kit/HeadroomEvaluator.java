package brutalvanilla.kit;

import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;

/**
 * The game's look for a way on foot, which leads no wide body up a step from under something low. The game looks for room
 * above the place a body jumps from only where that is less than a block wide. A wider one was sent up a bush from under a
 * low crown, and hopped on the spot below it.
 */
final class HeadroomEvaluator extends WalkNodeEvaluator {
	/** Blocks a body that only touches something stays clear of it. */
	private static final double EDGE = 1.0E-4;

	@Override
	public int getNeighbors(Node[] neighbors, Node from) {
		int found = super.getNeighbors(neighbors, from);
		if (mob.getBbWidth() < 1) {
			return found;
		}
		int kept = 0, room = from.y, none = Integer.MAX_VALUE;
		for (int i = 0; i < found; i++) {
			Node to = neighbors[i];
			if (to.y > room && to.y < none) {
				if (rises(from, to.y)) {
					room = to.y;
				} else {
					none = to.y;
				}
			}
			if (to.y < none) {
				neighbors[kept++] = to;
			}
		}
		return kept;
	}

	/** Whether nothing is in the way of its head where it stands at a node and jumps so high. */
	private boolean rises(Node from, int y) {
		double half = entityWidth * 0.5, reach = mob.getBbWidth() / 2 - EDGE, head = mob.getBbHeight() - EDGE;
		return currentContext.level().noCollision(mob, new AABB(from.x + half - reach, from.y + head, from.z + half - reach,
				from.x + half + reach, y + head, from.z + half + reach));
	}
}
