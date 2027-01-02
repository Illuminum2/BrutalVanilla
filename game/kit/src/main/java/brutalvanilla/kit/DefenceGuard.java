package brutalvanilla.kit;

import brutalvanilla.kit.GroundDefence.Outcome;
import brutalvanilla.kit.GroundPlan.Defend;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Veto a dangerous command from the existing charge. No new aim, movement, delay to the hit mark or
 * second attempt. Only the original strike can deal damage. Discard this guard with its response.
 */
final class DefenceGuard {
	/** Five stalled ticks as in the other front approach. */
	private static final int STALL = 5;
	private final AnimatedMob mob;
	private final LivingEntity target;
	private final DefenceWay way;
	private final double speed;
	private final double reach;
	private final double radius;
	private long decision;
	private int stalled;
	private @Nullable Outcome stopped;

	DefenceGuard(AnimatedMob mob, LivingEntity target, Defend plan) {
		this.mob = mob;
		this.target = target;
		way = new DefenceWay(mob, mob.position());
		speed = plan.speed() / AnimatedMob.TICKS_PER_SECOND;
		var sweep = plan.front() == null ? null : plan.front().forms().get(mob.form());
		double far = sweep == null ? 0 : Math.max(sweep.before().far(), sweep.hit().far()) * mob.bodyScale();
		double side = sweep == null ? 0 : Math.max(sweep.before().halfWidth(), sweep.hit().halfWidth()) * mob.bodyScale();
		reach = Math.max(mob.bodyLength() / 2, far);
		radius = Math.max(mob.getBbWidth() / 4, side);
	}

	/** The target is a fresh sighting. Do not copy the path or retarget the original attack. */
	@Nullable Outcome check(@Nullable LivingEntity seen) {
		if (seen != target || !target.isAlive() || mob.isInWater()) {
			return Outcome.LOST;
		}
		if (stopped != null) {
			return stopped;
		}
		decision = mob.level().getGameTime();
		boolean moving = mob.isMoving() || !mob.getNavigation().isDone();
		if (!moving) {
			return null;
		}
		double actual = Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo);
		stalled = actual < DefenceStep.STILL && mob.onGround() ? stalled + 1 : 0;
		if (stalled >= STALL) {
			// A direct run can meet a single ledge before the next scheduled path decision.
			// Wait through at most that decision. A wall or a blind drop has no such grace.
			if (stalled >= AnimatedMob.THINK || !mob.horizontalCollision || !way.stepAhead(mob.heading(), speed)) {
				return Outcome.BLOCKED;
			}
		}
		return null;
	}

	/** Movement executes on the next server tick. A block, a teleport or a simulation gap may intervene. */
	boolean permits(@Nullable Vec3 goal) {
		if (stopped != null) {
			return false;
		}
		if (mob.level().getGameTime() > decision + 1) {
			stopped = Outcome.INTERRUPTED;
		} else if (!target.isAlive() || !DefenceWay.sees(mob, target)) {
			stopped = Outcome.LOST;
		} else if (goal != null) {
			stopped = inspect(goal, speed);
		} else if (!mob.getNavigation().isDone()) {
			// Read the point the navigation actually chose, including any intermediate corner.
			var move = mob.getMoveControl();
			Vec3 point = move.hasWanted() ? new Vec3(move.getWantedX(), move.getWantedY(), move.getWantedZ())
					: mob.position().add(mob.heading());
			stopped = inspect(point, speed);
		}
		return stopped == null;
	}

	/** Check the original strike tick, even for an animal already next to its target. */
	@Nullable Outcome ready() {
		if (!DefenceWay.planted((ServerLevel) mob.level(), mob)) {
			return Outcome.UNSAFE;
		}
		// Navigation may already have turned this tick. Facing for a strike shares the same limit.
		Vec3 towards = target.position().subtract(mob.position());
		if (Math.abs(DefenceStep.offset(mob.yBodyRotO, towards.x, towards.z)) > GroundRoutine.TURN
				|| Math.abs(DefenceStep.offset(mob.yRotO, towards.x, towards.z)) > GroundRoutine.TURN) {
			return Outcome.TURN;
		}
		return inspect(target.position(), 0);
	}

	private @Nullable Outcome inspect(Vec3 point, double command) {
		Vec3 towards = point.subtract(mob.position());
		if (Math.abs(DefenceStep.offset(mob.yBodyRot, towards.x, towards.z)) > GroundRoutine.TURN
				|| Math.abs(DefenceStep.offset(mob.getYRot(), towards.x, towards.z)) > GroundRoutine.TURN) {
			return Outcome.TURN;
		}
		Vec3 heading = towards.horizontal().normalize();
		if (command > 0 && !way.clear(heading, command)) {
			return Outcome.BLOCKED;
		}
		// The central collision box does not include the whole head or its coast.
		double coast = way.grip().coast(mob.getDeltaMovement().horizontalDistance(), command);
		Vec3 front = mob.position().add(heading.scale(reach + coast));
		var level = (ServerLevel) mob.level();
		if (!DefenceWay.simulated(level, mob.position(), front, radius)) {
			return Outcome.UNSAFE;
		}
		Vec3 chest = mob.position().add(0, Math.min(1.01, mob.getBbHeight() / 2), 0);
		Vec3 head = front.add(0, mob.getBbHeight() - 0.01, 0);
		// The measured half-width lies across the lane. Adding it to the length would
		// falsely refuse an unobstructed arrival beside an end wall.
		var lane = new AABB(chest, head).inflate(radius * Math.abs(heading.z), 0, radius * Math.abs(heading.x));
		return level.noBlockCollision(mob, lane) ? null : Outcome.BLOCKED;
	}
}
