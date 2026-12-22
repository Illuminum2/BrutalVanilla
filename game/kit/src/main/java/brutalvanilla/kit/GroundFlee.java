package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Locale;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side solitary escape of one ground animal from a threat (#352): when a flight starts, where it runs and when
 * it ends. It owns the mob's navigation while {@link #fleeing()}. It is not wired into {@link GroundRoutine}; the
 * integration (#355) calls {@link #consider} on a think tick and {@link #tick} every tick while it flees.
 * Its one refuge is a tree ({@link #to}); group panic and water are not handled.
 */
public final class GroundFlee {
	/** How far up or down a point to run to may lie, in blocks. */
	private static final int CLIMB = 7;
	private static final int SECOND = 20;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** Blocks from its refuge that count as there, as a walk ends a little short of its last block. */
	private static final double AT_REFUGE = 1.5;
	private static final String NO_WAY = "; no way away yet";

	/**
	 * The plan's flee row.
	 * shortcut: the template says "to a distance or for a time" without saying which distance or which comes first
	 * (#352); here it ends at whichever comes first, the threat {@code distance} blocks off or {@code time} run.
	 *
	 * @param threatWithin {@code starts.threat_within} in blocks, infinite without one
	 * @param hurtTicks    {@code starts.hurt} in ticks, 0 without one
	 */
	public record Plan(String name, String gait, float speed, double threatWithin, int hurtTicks, double distance,
			Duration time) {
		/** {@code threat}: blocks to the nearest threat, infinite with none; {@code sinceHurt}: ticks since a hit. */
		public boolean starts(double threat, int sinceHurt) {
			return threat <= threatWithin || sinceHurt < hurtTicks;
		}

		/** {@code ran}: ticks since the flight started; {@code limit}: its sampled time. */
		public boolean ends(double threat, int ran, int limit) {
			return threat >= distance || ran >= limit;
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	private @Nullable LivingEntity from;
	private boolean fleeing;
	private int ran;
	private int limit;
	/** The hit a flight already answered: one hit starts one flight. */
	private int answeredHit = -1;
	private String reason = "calm";
	/** Where to, given what it flees from, and how long it stays there; null for a flee that only runs away. */
	private @Nullable Function<LivingEntity, @Nullable BlockPos> refuge;
	private @Nullable Duration stay;
	/** The refuge it runs to in this flight, null with none in reach, and the ticks it still stays there. */
	private @Nullable BlockPos goal;
	private int stayLeft;

	public GroundFlee(Plan plan, AnimatedMob mob, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
	}

	/** It flees to this refuge while it finds one, else away as before, and stays there for {@code stay}. */
	void to(Function<LivingEntity, @Nullable BlockPos> refuge, Duration stay) {
		this.refuge = refuge;
		this.stay = stay;
	}

	public Plan plan() {
		return plan;
	}

	public boolean fleeing() {
		return fleeing;
	}

	/** Why it started or stopped, for the decision log. */
	public String reason() {
		return reason;
	}

	/** The gait it runs in, or {@code stand} when it is not moving. */
	public String gait() {
		return fleeing && !mob.getNavigation().isDone() ? plan.gait() : "stand";
	}

	/**
	 * On a think tick: starts a flight when a sensed threat is within {@code threat_within}, or the mob was hit
	 * within {@code hurt} by an attacker still alive and that hit has not started a flight yet. True if it started.
	 *
	 * @param threat the nearest threat the caller sensed, null with none
	 */
	public boolean consider(@Nullable LivingEntity threat) {
		if (fleeing) {
			return false;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
		LivingEntity attacker = mob.getLastHurtByMob();
		boolean hit = attacker != null && attacker.isAlive() && plan.starts(Double.POSITIVE_INFINITY, sinceHurt());
		if (threat != null && plan.starts(distance, NEVER)) {
			from = threat;
			reason = String.format(Locale.ROOT, "%s at %.1f, within %s", name(threat), distance, plan.threatWithin());
		} else if (hit) {
			from = attacker;
			reason = "hit by " + name(attacker);
		} else {
			return false;
		}
		if (hit) {
			answeredHit = mob.getLastHurtByMobTimestamp();
		}
		fleeing = true;
		ran = 0;
		limit = plan.time().sample(random);
		mob.stopMove();
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		runAway();
		return true;
	}

	/** Every tick while fleeing: runs on, and ends the flight at the distance or the time. True while it flees. */
	public boolean tick() {
		if (!fleeing) {
			return false;
		}
		ran++;
		LivingEntity threat = from;
		double distance = threat == null || !threat.isAlive() ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
		if (plan.ends(distance, ran, limit)) {
			reason = distance == Double.POSITIVE_INFINITY ? "threat gone"
					: distance >= plan.distance()
							? String.format(Locale.ROOT, "%s %.1f off, beyond %s", name(threat), distance, plan.distance())
							: String.format(Locale.ROOT, "ran %.1f s", ran / (double) SECOND);
			stop();
			return false;
		}
		if (mob.getNavigation().isDone()) {
			if (goal != null && Vec3.atBottomCenterOf(goal).distanceTo(mob.position()) <= AT_REFUGE) {
				if (--stayLeft <= 0) {
					reason = "at its refuge";
					stop();
					return false;
				}
			} else {
				runAway();
			}
		}
		return true;
	}

	/** Ends a flight at once, for an interruption; the hit it answered stays answered. */
	public void stop() {
		fleeing = false;
		from = null;
		goal = null;
		mob.getNavigation().stop();
	}

	/** A reachable point away from the threat, up to the plan's distance; with none it tries again next tick. */
	private void runAway() {
		LivingEntity threat = from;
		if (threat == null) {
			return;
		}
		goal = refuge == null ? null : refuge.apply(threat);
		Path path = goal == null ? null : mob.getNavigation().createPath(goal, 0);
		if (path != null && path.canReach()) {
			stayLeft = stay.sample(random);
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
			return;
		}
		goal = null;
		int range = (int) Math.ceil(plan.distance());
		Vec3 to = LandRandomPos.getPosAway(mob, range, CLIMB, threat.position());
		boolean blocked = to == null || !mob.getNavigation().moveTo(to.x, to.y, to.z, mob.speedModifier(plan.speed()));
		// Keeps why it flees in front, for the decision log.
		if (blocked && !reason.endsWith(NO_WAY)) {
			reason += NO_WAY;
		} else if (!blocked && reason.endsWith(NO_WAY)) {
			reason = reason.substring(0, reason.length() - NO_WAY.length());
		}
	}

	/** Ticks since a hit no flight has answered yet; NEVER without one. */
	private int sinceHurt() {
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}

	private static String name(LivingEntity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
