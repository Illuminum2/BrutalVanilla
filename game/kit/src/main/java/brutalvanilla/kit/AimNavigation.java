package brutalvanilla.kit;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The game's walking, for any width. It sends a mob to a point half its whole blocks of width from the middle of each
 * path node, but calls the node reached only less than half its width from that middle. For a width of exactly 1 or 2
 * blocks both are the same distance, so a mob that stands on the point never gets there and stays (#385). Here it has
 * also reached a node once it stands where the path sends it.
 */
final class AimNavigation extends GroundPathNavigation {
	/** Blocks along each axis from the point it is sent to at which it is there. */
	private static final double THERE = 0.1;

	AimNavigation(Mob mob, Level level) {
		super(mob, level);
	}

	@Override
	protected void followThePath() {
		Vec3 aim = path.getNextEntityPos(mob);
		if (Math.abs(aim.x - mob.getX()) < THERE && Math.abs(aim.z - mob.getZ()) < THERE
				&& Math.abs(aim.y - mob.getY()) < getMaxVerticalDistanceToWaypoint()) {
			path.advance();
		}
		if (!path.isDone()) {
			super.followThePath();
		}
	}
}
