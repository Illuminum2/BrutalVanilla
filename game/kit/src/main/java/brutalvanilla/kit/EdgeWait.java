package brutalvanilla.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Random;

/**
 * An ambusher on land whose prey got into the water: it goes up to the edge and waits there in its crouch, still, for
 * the prey to come back, before it gives it up.
 */
final class EdgeWait {
	/** Provisional: how long it waits, in ticks. */
	private static final GroundPlan.Duration WAITS = new GroundPlan.Duration(20 * 20, 60 * 20);
	/** Provisional: blocks from it within which its prey, back on land, is hunted again. */
	private static final double AGAIN = 8;

	private final AnimatedMob mob;
	private final Random random;
	private @Nullable LivingEntity prey;
	private int until;

	EdgeWait(AnimatedMob mob, Random random) {
		this.mob = mob;
		this.random = random;
	}

	/** Whether it now waits for prey it did not get: only for one in the water or at its edge. */
	boolean starts(LivingEntity target) {
		if (!target.isAlive() || mob.isInWater() || !target.isInWater() && !WaterEdge.at(target)) {
			return false;
		}
		prey = target;
		until = mob.tickCount + WAITS.sample(random);
		return true;
	}

	boolean on() {
		return prey != null;
	}

	/** One tick of it. @param speed blocks a second at which it goes up to the edge; returns the prey once it is to be hunted again */
	@Nullable LivingEntity tick(String crouch, float speed) {
		LivingEntity target = prey;
		if (target == null) {
			return null;
		}
		if (mob.tickCount >= until || !target.isAlive() || mob.isInWater()) {
			stop();
			return null;
		}
		if (!target.isInWater() && target.onGround() && mob.distanceTo(target) <= AGAIN) {
			stop();
			return target;
		}
		mob.holdGait(mob.rig().clip(crouch));
		mob.getLookControl().setLookAt(target);
		if (mob.thinks()) {
			Vec3 to = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
			Vec3 next = mob.position().add(to.scale(mob.bodyLength() / 2 + 1));
			if (to != Vec3.ZERO && dry(next) && StraightWay.safe(mob, next)) {
				mob.move(next, speed);
			} else {
				mob.stopMove();
			}
		}
		return null;
	}

	/** Whether there is no water at a point, nor under it. */
	private boolean dry(Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		return !Wading.water(mob.level(), pos) && !Wading.water(mob.level(), pos.below());
	}

	void stop() {
		prey = null;
	}
}
