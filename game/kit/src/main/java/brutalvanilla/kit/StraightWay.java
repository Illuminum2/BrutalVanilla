package brutalvanilla.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The ground on a straight run or a cut corner, which no path has looked at. */
final class StraightWay {
	private StraightWay() {
	}

	/** Whether what stands so many blocks in front of it on its way there is a step it has to jump up. */
	static boolean stepAhead(Mob mob, Vec3 to, double ahead) {
		Vec3 way = to.subtract(mob.position()).horizontal();
		double far = way.horizontalDistance();
		if (far < ahead) {
			return false;
		}
		BlockPos at = BlockPos.containing(mob.position().add(way.scale((mob.getBbWidth() / 2 + ahead) / far)));
		if (mob instanceof AnimatedMob animal && animal.groundActions != null && !animal.groundActions.available(at)) {
			return false;
		}
		VoxelShape shape = mob.level().getBlockState(at).getCollisionShape(mob.level(), at);
		return !shape.isEmpty() && at.getY() + shape.max(Direction.Axis.Y) - mob.getY() > mob.maxUpStep();
	}

	/**
	 * Whether the ground straight to there neither drops further than the mob's paths would lead it down nor holds
	 * what they keep out of, such as lava. What only stands in the way ends the look: the mob stops at that unharmed.
	 */
	static boolean safe(Mob mob, Vec3 to) {
		Vec3 from = mob.position();
		if (mob instanceof AnimatedMob animal && animal.groundActions != null
				&& !animal.groundActions.corridor(from, to, mob.getBbWidth() / 2 + 1)) {
			return false;
		}
		int steps = Mth.ceil(Math.hypot(to.x - from.x, to.z - from.z) * 2);
		int y = mob.blockPosition().getY();
		for (int i = 1; i <= steps; i++) {
			double part = (double) i / steps;
			BlockPos at = BlockPos.containing(Mth.lerp(part, from.x, to.x), y, Mth.lerp(part, from.z, to.z));
			if (blocked(mob, at)) {
				at = at.above();
				if (blocked(mob, at)) {
					return true;
				}
			}
			PathType type = WalkNodeEvaluator.getPathTypeStatic(mob, at);
			for (int down = 0; type == PathType.OPEN; down++) {
				if (down == mob.getMaxFallDistance()) {
					return false;
				}
				at = at.below();
				type = WalkNodeEvaluator.getPathTypeStatic(mob, at);
			}
			if (mob.getPathfindingMalus(type) < 0 || Harm.killsBeyond(mob,
					mob.getBoundingBox().move((to.x - from.x) * part, at.getY() - from.y, (to.z - from.z) * part))) {
				return false;
			}
			y = at.getY();
		}
		return true;
	}

	/** Something solid stands there. */
	private static boolean blocked(Mob mob, BlockPos at) {
		return !mob.level().getBlockState(at).getCollisionShape(mob.level(), at).isEmpty();
	}
}
