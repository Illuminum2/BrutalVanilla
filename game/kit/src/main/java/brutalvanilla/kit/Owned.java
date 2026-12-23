package brutalvanilla.kit;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What an animal does for its owner: follows them, or sits where it was told to ({@code [owner] tame}, #385). */
final class Owned {
	/** Blocks off at which it sets out after its owner, and at which it is there: vanilla's FollowOwnerGoal. */
	private static final double FAR = 10, NEAR = 2;
	/** Blocks within which it greets its owner, once each time they have been apart; and those it defends them in. Provisional. */
	private static final double GREETS = 3, DEFENDS = 16;
	/** Blocks per second it hurries after its owner, as fast as a walking player; provisional. */
	private static final float PACE = 4.5F;
	/** Ticks until it tries again for an owner it found no way to; provisional. */
	private static final int RETRY = 200;
	/** Ticks for which a hit on its owner counts, a second. */
	private static final int HURT = 20;
	private final AnimatedMob mob;
	private final GroundPlan.Owner plan;
	private final float speed;
	private @Nullable Player following;
	/** Where it stood when a path to its owner last ran out, and the tick from which it tries again. */
	private @Nullable Vec3 stoodAt;
	private int retryFrom;
	/** It has taken up its order to sit. */
	private boolean down;
	private boolean greeted;

	/** @param walk and {@code run} its wander's and its flight's speed: it follows no faster than it can run */
	Owned(AnimatedMob mob, GroundPlan.Owner plan, float walk, float run) {
		this.mob = mob;
		this.plan = plan;
		speed = Math.max(walk, Math.min(PACE, run));
		// Loaded sitting, its held clip is back already.
		down = told();
	}

	/** Whether this player is its owner, and has not just hit it. */
	boolean trusts(Player player) {
		return player.getUUID().equals(mob.ownerId()) && player != mob.getLastHurtByMob();
	}

	boolean told() {
		return plan.sit() != null && mob.isSitting();
	}

	boolean down() {
		return down;
	}

	/** Whether the clip it plays now is the one it sits in. */
	boolean inSit() {
		return mob.action() != null && mob.action().name().equals(plan.sit());
	}

	/** Every tick it sits: into its clip once any other has ended. */
	void sit() {
		down = true;
		following = null;
		if (mob.action() == null) {
			if (!mob.hasWaiting()) {
				mob.start(plan.sit());
			}
		} else if (!inSit()) {
			// As after a reload in its sleep, whose clip is back and nobody else's to end.
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	/** Told to stand up. True on the tick it does. */
	boolean rise() {
		if (!down) {
			return false;
		}
		down = false;
		if (inSit()) {
			mob.release();
		}
		return true;
	}

	private @Nullable Player owner() {
		return mob.ownerId() == null ? null : mob.level().getPlayerByUUID(mob.ownerId());
	}

	/** Idle: greets its owner when they are together again. True on the tick it starts to. */
	boolean greets() {
		Player owner = plan.greet() == null || greeted ? null : owner();
		if (owner == null || !owner.isAlive() || owner.isSpectator() || mob.distanceTo(owner) > GREETS
				|| !mob.hasLineOfSight(owner)) {
			return false;
		}
		greeted = true;
		mob.getNavigation().stop();
		mob.stopMove();
		mob.play(plan.greet());
		return true;
	}

	boolean greeting() {
		return plan.greet() != null && mob.action() != null && mob.action().name().equals(plan.greet());
	}

	/** What has just hurt its owner near it, null with none, for one that does not defend them or was told to sit. */
	@Nullable LivingEntity attacker() {
		Player owner = plan.defends() && !told() ? owner() : null;
		LivingEntity by = owner == null || mob.distanceTo(owner) > DEFENDS ? null : owner.getLastHurtByMob();
		return by == null || by == mob || !by.isAlive() || owner.tickCount - owner.getLastHurtByMobTimestamp() > HURT
				// Nor another of its owner's own, whose bite was a mistake.
				|| by instanceof AnimatedMob other && owner.getUUID().equals(other.ownerId()) ? null : by;
	}

	/** Every tick: whom it is to go after, null while its owner is near, away or not one to follow. */
	@Nullable Player look() {
		Player owner = plan.follows() ? owner() : null;
		if (owner == null || mob.distanceTo(owner) > FAR) {
			greeted = false;
		}
		if (owner == null || mob.tickCount < retryFrom || !owner.isAlive() || owner.isSpectator()
				|| mob.distanceTo(owner) <= (following == null ? FAR : NEAR)) {
			owner = null;
		}
		if (following == null) {
			stoodAt = null;
		}
		following = owner;
		return owner;
	}

	/**
	 * Every tick it is free to move. With no way on it gives up for a while, so it eats and sleeps meanwhile.
	 * shortcut: no teleport, so one with no way to its owner stays behind.
	 */
	void follow() {
		mob.getLookControl().setLookAt(following);
		if (mob.thinks()) {
			if (mob.getNavigation().isDone()) {
				// A partial path still counts as one, so only its own progress tells.
				if (stoodAt != null && mob.position().distanceTo(stoodAt) < 1) {
					following = null;
					retryFrom = mob.tickCount + RETRY;
					return;
				}
				stoodAt = mob.position();
			}
			mob.getNavigation().moveTo(following, mob.speedModifier(speed));
		}
	}

	boolean following() {
		return following != null;
	}

	float speed() {
		return speed;
	}

	/** Something that matters more has the animal; its order to sit stands. */
	void drop() {
		following = null;
		if (down && inSit()) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		down = false;
	}
}
