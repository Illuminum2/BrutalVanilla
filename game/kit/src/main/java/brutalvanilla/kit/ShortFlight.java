package brutalvanilla.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One short flight of an animal that otherwise walks (#450): it takes off, goes the way {@link FlightDriver} lands (up,
 * across, straight down) and lands. It takes off only when that way is clear and there is room to stand at its end. A
 * hit, {@link #stop} or a way blocked meanwhile ends it where it is: its gravity is back and no clip of the flight
 * stays.
 * shortcut: it looks for no way round, only for a height to cross at, and it is not saved aloft: a reload drops it.
 */
final class ShortFlight {
	private static final int SECOND = 20;
	/** As {@link FlightDriver}'s: how much higher it may cross, and when it counts as blocked. */
	private static final double RAISE = 3, MAX_RAISE = 9, HEADWAY = 0.1;
	private static final int STALL = 2 * SECOND;
	private final AnimatedMob mob;
	private final @Nullable String leave;
	private final @Nullable String arrive;
	/** Where it flies to, null while it does not fly. */
	private @Nullable Vec3 to;
	private double raise;
	private double speed;
	private double best;
	private int stalled;
	private int since;
	private String reason = "on the ground";

	/** @param leave and {@code arrive}: the clips round a flight, null or not in its rig: none */
	ShortFlight(AnimatedMob mob, @Nullable String leave, @Nullable String arrive) {
		this.mob = mob;
		this.leave = leave;
		this.arrive = arrive;
		// The entity's gravity is saved, the flight is not.
		mob.setNoGravity(false);
	}

	boolean flying() {
		return to != null;
	}

	/** Why it is in the air, or how its last flight ended. */
	String reason() {
		return reason;
	}

	/** Takes off for these feet at this speed in blocks per second; false, and nothing done, with no clear way. */
	boolean start(Vec3 end, double speed) {
		for (double higher = 0; higher <= MAX_RAISE; higher += RAISE) {
			double cruise = Math.max(mob.getY(), end.y + FlightDriver.CLEAR + higher);
			Vec3 up = new Vec3(mob.getX(), cruise, mob.getZ()), over = new Vec3(end.x, cruise, end.z);
			if (clear(mob.position(), up) && clear(up, over) && clear(over, end)) {
				to = end;
				raise = higher;
				this.speed = speed;
				best = Double.POSITIVE_INFINITY;
				stalled = 0;
				since = mob.tickCount;
				mob.getNavigation().stop();
				mob.stopMove();
				mob.setNoGravity(true);
				play(leave);
				return true;
			}
		}
		return false;
	}

	/** One tick in the air. */
	void tick() {
		if (to == null) {
			return;
		}
		if (mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() >= since) {
			stop("hit in the air");
			return;
		}
		mob.resetFallDistance();
		double left = FlightDriver.wayLeft(mob.position(), to, raise);
		if (left < best - HEADWAY) {
			best = left;
			stalled = 0;
		} else if (++stalled >= STALL) {
			stop("its way was blocked");
			return;
		}
		Vec3 velocity = FlightDriver.landingStep(mob.position(), to, speed / SECOND, raise);
		if (velocity == null) {
			to = null;
			reason = "landed";
			ground();
			mob.setDeltaMovement(Vec3.ZERO);
			play(arrive);
			return;
		}
		mob.setDeltaMovement(velocity);
		if (velocity.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/** Ends a flight where it is. */
	void stop(String why) {
		if (to == null) {
			return;
		}
		to = null;
		reason = why;
		ground();
		mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
		if (mob.action() != null && (mob.action().name().equals(leave) || mob.action().name().equals(arrive))
				|| mob.hasWaiting()) {
			mob.cut();
		}
	}

	private void ground() {
		mob.setNoGravity(false);
		mob.resetFallDistance();
	}

	/** Whether its body can go straight from one point to another without meeting a block. */
	private boolean clear(Vec3 from, Vec3 end) {
		AABB body = mob.getBoundingBox().deflate(1.0E-3).move(from.subtract(mob.position()));
		Vec3 line = end.subtract(from);
		int steps = Math.max(1, Mth.ceil(line.length() * 4));
		for (int i = 1; i <= steps; i++) {
			if (!mob.level().noCollision(mob, body.move(line.scale((double) i / steps)))) {
				return false;
			}
		}
		return true;
	}

	private void play(@Nullable String clip) {
		if (clip != null && mob.rig().clips().stream().anyMatch(c -> c.name().equals(clip))) {
			mob.play(clip);
		}
	}
}
