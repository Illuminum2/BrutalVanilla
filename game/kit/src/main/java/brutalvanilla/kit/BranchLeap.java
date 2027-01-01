package brutalvanilla.kit;

import brutalvanilla.kit.GroundMovement.Leap;
import brutalvanilla.kit.GroundProgress.Outcome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One equal-height gap. Use vanilla travel: one push, then observe actual movement, with no placement or
 * mid-air course correction. A new obstacle can spoil the jump, never move the landing or award a grip.
 */
final class BranchLeap {
	// Minecraft 26.3 LivingEntity.travelInAir. The launch tick also loses the block's ground friction.
	private static final float HORIZONTAL = 0.91F, VERTICAL = 0.98F;
	private static final double ERROR = 0.05;
	private final AnimatedMob mob;
	private final GroundActions actions;
	private final ServerLevel level;
	private final Leap leap;
	private final BlockPos landing;
	private final Vec3[] path;
	private int age;

	BranchLeap(AnimatedMob mob, GroundActions actions, Leap leap, BlockPos landing) {
		this.mob = mob;
		this.actions = actions;
		this.leap = leap;
		this.landing = landing;
		level = (ServerLevel) mob.level();
		path = new Vec3[leap.ticks() + 1];
	}

	BlockPos landing() {
		return landing;
	}

	/** Solve the finite drag sum for a vertical rise and a horizontal distance in server ticks. */
	static Vec3 push(Leap leap, Vec3 offset, double friction, double gravity) {
		double run = 1 + friction * HORIZONTAL * sum(HORIZONTAL, leap.ticks() - 1);
		double horizontal = Math.min(0.5, offset.horizontalDistance() / run);
		int peak = leap.ticks() / 2;
		double drag = gravity * VERTICAL / (1 - VERTICAL);
		double vertical = (leap.rise() + drag * peak) / sum(VERTICAL, peak) - drag;
		return offset.horizontal().normalize().scale(horizontal).add(0, vertical, 0);
	}

	/** Without a landing, the remaining horizontal steps form a geometric series in air. */
	static Vec3 unsupported(Vec3 first, double friction) {
		return first.horizontal().scale(1 + friction * HORIZONTAL / (1 - HORIZONTAL));
	}

	private static double sum(double ratio, int terms) {
		return (1 - Math.pow(ratio, terms)) / (1 - ratio);
	}

	/** Validate the whole arc and a supported exit before the one irreversible step. */
	boolean launch() {
		Vec3 start = mob.position();
		Vec3 goal = Vec3.atBottomCenterOf(landing);
		if (!actions.corridor(start, goal, mob.getBbWidth() / 2) || !actions.planted() || mob.spent()
				|| Math.abs(start.y - goal.y) > ERROR || start.distanceTo(goal) > leap.span() + ERROR
				|| mob.shouldDiscardFriction() || mob.getAttributeValue(Attributes.AIR_DRAG_MODIFIER) != 1
				|| mob.getAttributeValue(Attributes.FRICTION_MODIFIER) != 1
				|| !supported(mob.blockPosition()) || !supported(landing)) {
			return false;
		}
		// A perch that was empty when the route was found may now carry an animal.
		AABB perch = mob.getBoundingBox().move(goal.subtract(start));
		if (actions.observations.approaches(start, goal)
				|| level.getEntitiesOfClass(LivingEntity.class, perch).stream()
						.anyMatch(other -> other != mob && other.isAlive() && DefenceWay.sees(mob, other))) {
			return false;
		}
		double friction = level.getBlockState(mob.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
		double gravity = mob.getGravity();
		Vec3 first = push(leap, goal.subtract(start), friction, gravity);
		// If the last log goes away, gravity still owns the body until it actually lands.
		Vec3 limit = start.add(unsupported(first, friction));
		if (!actions.corridor(start, limit, mob.getBbWidth() / 2 + ERROR)) {
			return false;
		}
		Vec3 step = first;
		path[0] = start;
		for (int i = 1; i < path.length; i++) {
			Vec3 to = path[i - 1].add(step);
			if (i == leap.ticks()) {
				// The last step must meet the top, rather than arriving above it or colliding with its side.
				if (to.y > goal.y + 1E-5 || to.y < goal.y - 0.25 || !fits(to)) {
					return false;
				}
				to = to.with(Direction.Axis.Y, goal.y);
			} else if (to.y <= goal.y || to.y > start.y + leap.rise() + ERROR) {
				return false;
			}
			if (!clear(path[i - 1], to)) {
				return false;
			}
			path[i] = to;
			double drag = i == 1 ? friction * HORIZONTAL : HORIZONTAL;
			step = step.add(0, -gravity, 0).multiply(drag, VERTICAL, drag);
		}
		mob.getMoveControl().setWait();
		mob.setNoGravity(false);
		mob.setDeltaMovement(first);
		return true;
	}

	/** Null while airborne. Recheck the next sweep and landing against live blocks after every actual step. */
	@Nullable Outcome tick() {
		Vec3 at = mob.position();
		if (!actions.corridor(at, path[leap.ticks()], mob.getBbWidth() / 2)) {
			return Outcome.UNSAFE;
		}
		if (!supported(landing)) {
			return Outcome.LOST_SUPPORT;
		}
		age++;
		if (mob.horizontalCollision || at.distanceTo(path[age]) > ERROR || mob.isInWater()) {
			return Outcome.BLOCKED;
		}
		if (age == leap.ticks()) {
			return fits(at) && actions.planted() ? Outcome.ARRIVED : Outcome.LOST_SUPPORT;
		}
		return clear(at, path[age + 1]) ? null : Outcome.BLOCKED;
	}

	private boolean fits(Vec3 at) {
		double room = (1 - mob.getBbWidth()) / 2;
		return Math.abs(at.x - landing.getX() - 0.5) <= room && Math.abs(at.z - landing.getZ() - 0.5) <= room;
	}

	private boolean supported(BlockPos feet) {
		BlockPos wood = feet.below();
		var support = level.getBlockState(wood);
		return support.is(BlockTags.LOGS) && support.isCollisionShapeFullBlock(level, wood)
				&& support.getFluidState().isEmpty();
	}

	private boolean clear(Vec3 from, Vec3 to) {
		AABB swept = mob.getBoundingBox().move(from.subtract(mob.position())).expandTowards(to.subtract(from)).deflate(1E-5);
		return level.noCollision(mob, swept) && !Harm.kills(mob, swept) && !level.containsAnyLiquid(swept);
	}
}
