package brutalvanilla.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How far from the middle of its kill a hunter stands to eat, by the size of both: with its mouth, as its eating clip has it,
 * at the edge of the carcass on the side it is on. Too near it steps back. Where walls keep it further off or nearer it eats
 * from where it is, within {@link PredatorFeed#AT_FOOD}.
 */
final class KillStand {
	/** Blocks its mouth goes into the carcass, at most half way to its middle. */
	private static final double INTO = 0.2;
	/** Blocks it may be off its stand as it begins, and further that it may be pushed before it walks back. Provisional. */
	private static final double SLACK = 0.15, PUSHED = 0.4;
	/** Blocks it steps back in a tick, and the ticks it does so at most for one meal. Provisional. */
	private static final double STEP = 0.05;
	private static final int STEPS = 60;

	private final AnimatedMob mob;
	private int steps;
	/** The farthest it eats this meal from, once it eats. */
	private double eatsWithin;

	KillStand(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Blocks from the middle of what lies there to its own; a body that is no carcass has no measured edge. */
	double off(@Nullable Entity lies, Vec3 kill, String clip) {
		if (!(lies instanceof Carcass carcass)) {
			return PredatorFeed.AT_FOOD - SLACK;
		}
		BodyShape.Mouth mouth = mob.mouth(clip);
		double ahead = mouth == null ? mob.bodyLength() / 2 : mouth.lowAhead();
		double edge = carcass.extent(mob.position().subtract(kill));
		return ahead + edge - Math.min(INTO, edge / 2);
	}

	/**
	 * Blocks from its kill within which it eats: at its stand, whatever step is between them.
	 *
	 * @param settles whether it found no way nearer, and eats from where it is
	 */
	double within(@Nullable Entity lies, Vec3 kill, String clip, boolean eating, boolean settles) {
		if (eating) {
			return eatsWithin;
		}
		double step = Math.min(1, Math.abs(kill.y - mob.getY()));
		double stand = Math.hypot(off(lies, kill, clip) + SLACK, step);
		eatsWithin = Math.max(stand, Math.min(kill.distanceTo(mob.position()), PredatorFeed.AT_FOOD)) + PUSHED;
		return settles ? Math.max(stand, PredatorFeed.AT_FOOD) : stand;
	}

	/** Before a meal: it stops as it is there. True while it steps back from a kill it stands too near to, facing it. */
	boolean stepsBack(@Nullable Entity lies, Vec3 kill, String clip) {
		// The way it came in with would carry it on into the carcass.
		mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
		Vec3 from = mob.position().subtract(kill).horizontal();
		double missing = off(lies, kill, clip) - from.length();
		if (missing <= SLACK || steps >= STEPS) {
			steps = 0;
			return false;
		}
		Vec3 way = from.length() < 0.1 ? mob.heading().scale(-1) : from.normalize();
		mob.getNavigation().stop();
		mob.stopMove();
		if (!mob.onGround() || !StraightWay.safe(mob, mob.position().add(way.scale(missing)))) {
			steps = STEPS;
			return false;
		}
		float yaw = (float) (Mth.atan2(-way.z, -way.x) * Mth.RAD_TO_DEG) - 90;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.move(MoverType.SELF, way.scale(Math.min(STEP, missing)));
		steps = mob.horizontalCollision ? STEPS : steps + 1;
		return true;
	}

	/** Its next meal may step back again. */
	void reset() {
		steps = 0;
	}
}
