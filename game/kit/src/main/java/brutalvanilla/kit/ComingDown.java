package brutalvanilla.kit;

import brutalvanilla.flight.DropIn;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a bird comes down that has no place in mind, as its room allows: on the ground ahead where it has a free way to it,
 * else on some close by or right below that it drops in to. It looks only while it wants down, at a few places a tick.
 */
final class ComingDown {
	private static final int SIDES = 8, A_TICK = 4;
	/** Blocks off of the places close by (estimates). */
	private static final double[] CLOSE = {5, 2.5};
	/** The places it looks at in turn: those ahead it sees, those close by, the one right below, and any ahead. */
	private static final int BELOW = SIDES * (1 + CLOSE.length), ANY = BELOW + 1, ALL = ANY + SIDES;
	/** Blocks it keeps from what it flees, if there is such a place (estimate). */
	private static final double KEEPS_OFF = 6;

	private final AnimatedMob mob;
	private final AirSpace space;
	private @Nullable Vec3 spot;
	private boolean steep;
	private int next;
	/** Ticks left to get down to its spot, and the tick it was last on its way in. */
	private int left, asked;

	ComingDown(AnimatedMob mob, AirSpace space) {
		this.mob = mob;
		this.space = space;
	}

	/** The place it is on its way to, null before it has found one. */
	@Nullable Vec3 spot() {
		return mob.tickCount - asked > 1 ? null : spot;
	}

	/** Whether it drops in to its spot, rather than glide down to it. */
	boolean steep() {
		return steep;
	}

	/**
	 * Every tick while it wants down: the place it keeps to, or the next that will do; null with none among those of this
	 * tick.
	 *
	 * @param heading radians it looks ahead by
	 * @param speed   blocks per second it flies there at
	 * @param danger  where what it flees is, null without
	 */
	@Nullable Vec3 find(double heading, double speed, @Nullable Vec3 danger) {
		if (spot() == null || --left < 0) {
			next = spot() == null && mob.tickCount - asked > 1 ? 0 : next;
			spot = null;
		}
		asked = mob.tickCount;
		for (int tries = 0; spot == null && tries < A_TICK; tries++) {
			look(next, heading, danger);
			next = (next + 1) % ALL;
			if (spot != null) {
				double way = spot.distanceTo(mob.position());
				left = (int) (Wings.SECOND * (6 + 2 * way / speed + Math.max(0, mob.getY() - spot.y) / Wings.CIRCLES_DOWN));
			}
		}
		return spot;
	}

	/** It found no way to its spot: the next one. */
	void shut() {
		spot = null;
	}

	private void look(int i, double heading, @Nullable Vec3 danger) {
		boolean ahead = i < SIDES || i >= ANY;
		steep = !ahead;
		double way = ahead ? space.landsAhead() : i == BELOW ? 0 : CLOSE[i / SIDES - 1];
		double turned = heading + AirSpace.turn((ahead && i >= ANY ? i - ANY : i) % SIDES);
		double x = mob.getX() - Math.sin(turned) * way, z = mob.getZ() + Math.cos(turned) * way;
		Vec3 at = space.reaches(x, z) ? space.groundAt(x, z, ahead ? space.covered() : space.covered(x, z)) : null;
		// Not at the foot of a cliff: it would come down in what lies before that.
		if (at == null || ahead && mob.getY() - at.y > space.below() + way) {
			return;
		}
		boolean near = DropIn.isNear(at.x - mob.getX(), mob.getY() - at.y, at.z - mob.getZ());
		boolean safe = danger == null || !danger.closerThan(at, KEEPS_OFF);
		if (i >= ANY || safe && (ahead || near) && space.seen(mob.position(), at)) {
			spot = at;
		}
	}
}
