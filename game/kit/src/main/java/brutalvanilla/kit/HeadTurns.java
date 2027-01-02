package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import java.util.Random;

/**
 * The turns in which a calm animal looks about and lowers its head, by which a hunter gets nearer in steps
 * ({@link HuntDriver}). Standing or in a pastime that leaves its head free, it looks at the ground before it. A clip that
 * holds the head, as basking does, keeps it up; a swimmer dozes off out of a long one ({@link SwimDriver}).
 * shortcut: the times are estimates after hauled-out seals, which sleep for some 20 seconds between short looks round.
 */
final class HeadTurns {
	private static final int SECOND = 20;
	/** Degrees per tick. The visible 20-degree look down takes half a second. */
	private static final float DIP = 2;
	private static final GroundPlan.Duration UP = new GroundPlan.Duration(4 * SECOND, 8 * SECOND);
	private static final GroundPlan.Duration DOWN = new GroundPlan.Duration(8 * SECOND, 20 * SECOND);
	private final AnimatedMob mob;
	private final String sleep;
	private final Random random;
	private boolean down;
	private boolean lowering;
	private int left;

	/** @param sleep the clip it sleeps by, with its head down once it lies */
	HeadTurns(AnimatedMob mob, String sleep, long seed) {
		this.mob = mob;
		this.sleep = sleep;
		// Its own, so that its turns do not change what else it chooses.
		random = new Random(seed ^ mob.getId());
		left = random.nextInt(UP.maxTicks());
	}

	/** Every tick. @param calm whether nothing keeps it alert or busy; else its head is up and stays so for a turn */
	void tick(boolean calm) {
		if (!calm) {
			lowering = false;
			down = false;
			left = UP.sample(random);
			return;
		}
		if (--left <= 0) {
			down = !down;
			left = (down ? DOWN : UP).sample(random);
		}
		if (down() && !sleeps()) {
			lower();
		} else if (lowering && headFree()) {
			lookDown(Math.max(0, mob.getXRot() - DIP));
		}
	}

	/** Its look at the ground before it, for this tick. */
	void lower() {
		if (mob.groundActions == null) {
			mob.getLookControl().setLookAt(mob.position().add(mob.heading().scale(mob.getBbWidth())));
			return;
		}
		lookDown(Math.clamp(mob.getXRot() + DIP, 0, mob.getMaxHeadXRot()));
	}

	private void lookDown(float pitch) {
		// LookControl resets pitch to zero before every look. Give it the absolute
		// angle for this tick, leaving the choice of where to look unchanged.
		lowering = pitch > 0;
		var target = mob.position().add(mob.heading().scale(mob.getBbWidth()));
		mob.getLookControl().setLookAt(target.x, target.y, target.z, mob.getHeadRotSpeed(), pitch);
	}

	/** Whether it is its turn to lower its head, though its clip or its way may keep it up. */
	boolean turn() {
		return down;
	}

	/** Whether its head is down. */
	boolean down() {
		return down && (sleeps() ? mob.isHeld() : !mob.isInWater() && mob.getNavigation().isDone() && !mob.isMoving()
				&& headFree());
	}

	/** Whether its clip leaves the head to where it looks. */
	boolean headFree() {
		Clip clip = mob.action();
		return clip == null || !clip.claims().contains("head");
	}

	private boolean sleeps() {
		return mob.action() != null && mob.action().name().equals(sleep);
	}
}
