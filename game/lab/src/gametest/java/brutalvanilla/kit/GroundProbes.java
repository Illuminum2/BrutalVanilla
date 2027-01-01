package brutalvanilla.kit;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Package access for the loaded-world GameTest. An unavailable column must never reach the host's food adapter. */
public final class GroundProbes {
	private GroundProbes() {}

	public static boolean refuses(AnimatedMob mob, GroundPlan.Feed feed, BlockPos missing) {
		GroundActions actions = mob.groundActions;
		if (actions == null) {
			return false;
		}
		TreeClimb tree = new TreeClimb(mob, 3.5F);
		GroundSite site = new GroundSite() {
			@Override
			public Set<String> foodAt(Level level, BlockPos pos) {
				throw new AssertionError("offered an unloaded food block " + pos);
			}
		};
		return !actions.available(missing) && !actions.advance(Vec3.atCenterOf(missing))
				&& !tree.floor(missing) && tree.foot(missing, 2, null) == null
				&& !new FoodReach(mob, site).isFood(feed, missing)
				&& !StraightWay.safe(mob, Vec3.atCenterOf(missing));
	}
}
