package brutalvanilla.kit;

import brutalvanilla.terrain.HerdRing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** An animal's own place in the ring or arc its herd draws up against a threat ({@link HerdRing}). */
final class HerdStand {
	/** Blocks within which another of its kind belongs to the herd that draws up. */
	private static final double HERD = 16;
	/** How far off its place it goes there, and how near it stops. */
	private static final double OFF = 1.2, NEAR = 0.6;
	/** It comes in slower from this far off, down to that share of its speed, so as not to run past. */
	private static final float SLOWS = 5, SLOWEST = 0.25F;
	/** Ticks between two looks at where the others are, and those it stays where no way led to its place. */
	private static final int LOOK = 40, NO_WAY = 200;
	/** A threat as near as this it does not take its eyes off to go anywhere. */
	private static final double AT_HAND = 4;
	private final AnimatedMob mob;
	private @Nullable HerdRing place;
	private int lookFrom, goesFrom;
	private boolean going;
	private float share = 1;

	HerdStand(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Where it goes now; null while it stands on its place, or has none. */
	@Nullable Vec3 way(LivingEntity threat) {
		if (mob.tickCount >= lookFrom) {
			lookFrom = mob.tickCount + LOOK;
			place = place(threat);
		}
		if (place == null || mob.tickCount < goesFrom || mob.distanceTo(threat) < AT_HAND) {
			going = false;
			return null;
		}
		double off = Math.hypot(place.x() - mob.getX(), place.z() - mob.getZ());
		going = off > (going ? NEAR : OFF);
		share = Mth.clamp((float) off / SLOWS, SLOWEST, 1);
		return going ? new Vec3(place.x(), mob.getY(), place.z()) : null;
	}

	/** No way leads to its place: it stands where it is for a while. */
	void noWay() {
		going = false;
		goesFrom = mob.tickCount + NO_WAY;
	}

	/** It does something else about the threat, or there is none: the next time it looks anew. */
	void end() {
		place = null;
		going = false;
		lookFrom = goesFrom = 0;
	}

	/** The share of its gait's speed at which it goes there now. */
	float share() {
		return share;
	}

	boolean going() {
		return going;
	}

	/** Its place where that is past the ring's front, from which it looks outward and not at the threat. */
	@Nullable HerdRing back() {
		return place != null && place.away() ? place : null;
	}

	private @Nullable HerdRing place(LivingEntity threat) {
		List<AnimatedMob> herd = new ArrayList<>(mob.level().getEntitiesOfClass(AnimatedMob.class,
				mob.getBoundingBox().inflate(HERD), other -> other.getType() == mob.getType() && other.isAlive()
						&& !other.isInWater()));
		// In one order for all of them, by which the young share out the middle.
		herd.sort((one, other) -> Integer.compare(one.getId(), other.getId()));
		return HerdRing.place(herd.stream().map(one -> new HerdRing.Member(one.getX(), one.getZ(), one.getBbWidth(),
				one.isYoung())).toList(), herd.indexOf(mob), threat.getX(), threat.getZ());
	}
}
