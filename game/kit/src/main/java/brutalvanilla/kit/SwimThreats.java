package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Alert;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Locale;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * What a swimmer does about a threat (#448): watch it within its alert's distance, get away from it within its flee's or
 * after a hit. It senses and decides by the ground routine's rules; {@link SwimDriver} moves the animal.
 *
 * <p>Not here: a sleeper's hit ({@link HitRecovery}), {@code group_state}, {@code warn}, {@code defend}.
 */
public final class SwimThreats {
	/**
	 * An alert with the flee it hands over to.
	 *
	 * @param wakeAbove its rest's {@code wake_above}: the fear a sleeper wakes at, 1 without one, when only a hit does
	 */
	public record Plan(Alert alert, Flee flee, double wakeAbove) {
		/**
		 * The response, null with nothing to answer.
		 *
		 * @param distance    to the threat, infinite with none
		 * @param sinceSensed ticks since a threat or an alarm was last sensed
		 * @param sinceHurt   ticks since a hit no flight answered yet
		 * @param alarm       a neighbour's alarm was just heard
		 * @param alerted     already responding, so it watches until the threat is gone
		 */
		public @Nullable Response respond(double distance, int sinceSensed, int sinceHurt, boolean alarm,
				boolean alerted) {
			if (distance < Double.POSITIVE_INFINITY && (distance <= flee.within || sinceHurt < flee.hurtTicks)) {
				return Response.FLEE;
			}
			return distance <= alert.within() || alarm && alert.hearsAlarm() || alerted && sinceSensed < alert.goneTicks()
					? Response.ALERT : null;
		}
	}

	/**
	 * A flee {@code into} the water. As on the ground it ends {@code distance} blocks from the threat or after
	 * {@code time}, whichever comes first.
	 *
	 * @param run       blocks per second on land, its {@code move}
	 * @param swim      blocks per second in the water, its {@code then}, or its wander's gait without one
	 * @param within    {@code starts.threat_within} in blocks, 0 without one
	 * @param hurtTicks {@code starts.hurt} in ticks, 0 without one
	 */
	public record Flee(String name, float run, float swim, double within, int hurtTicks, double distance, Duration time,
			boolean sendsAlarm) {
		/** {@code ran}: ticks since the flight started; {@code limit}: its sampled time. */
		public boolean ends(double threat, int ran, int limit) {
			return threat >= distance || ran >= limit;
		}
	}

	public enum Response { ALERT, FLEE }

	/** The fear a neighbour's alarm gives, as the ground routine's. */
	private static final double ALARM_FEAR = 0.75;
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	private final Plan plan;
	private final AnimatedMob mob;
	private final HitRecovery threats;
	private final Random random;
	private @Nullable Response response;
	/** The nearest threat at the last think; while it flees, what it flees from. */
	private @Nullable LivingEntity threat;
	private int sinceSensed = NEVER;
	private boolean heard;
	private int ran, limit;
	/** The hit a flight already answered: one hit starts one flight. */
	private int answeredHit = -1;
	private String reason = "calm";

	/** @param threats tells what counts as a threat */
	SwimThreats(Plan plan, AnimatedMob mob, HitRecovery threats, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.threats = threats;
		this.random = random;
	}

	Plan plan() {
		return plan;
	}

	@Nullable Response response() {
		return response;
	}

	@Nullable LivingEntity threat() {
		return threat;
	}

	String reason() {
		return reason;
	}

	String behaviour() {
		return response == Response.FLEE ? plan.flee.name : plan.alert.name();
	}

	void hear(String signal, Entity from) {
		if (from != mob && signal.equals(GroundRoutine.ALARM) && plan.alert.hearsAlarm()) {
			heard = true;
		}
	}

	void stop() {
		response = null;
		threat = null;
		heard = false;
		mob.earTarget(null);
	}

	/**
	 * On a sleeper's think: why it wakes, null while it sleeps on. Fear is 0 at its alert's distance and 1 beside the
	 * threat. An alarm that wakes it is still answered once it is up.
	 */
	@Nullable String wakes() {
		sense();
		double fear = Math.max(heard ? ALARM_FEAR : 0,
				threat == null ? 0 : 1 - mob.distanceTo(threat) / plan.alert.within());
		if (fear > plan.wakeAbove) {
			return String.format(Locale.ROOT, "woken: fear %.2f above %s", fear, plan.wakeAbove);
		}
		heard = false;
		return null;
	}

	/** Every tick while awake: senses and decides on a think. True while it answers a threat. */
	boolean tick() {
		sinceSensed = Math.min(sinceSensed + 1, NEVER);
		ran++;
		if (mob.tickCount % THINK == 0) {
			think();
		}
		return response != null;
	}

	private void think() {
		boolean alarm = heard;
		heard = false;
		if (response == Response.FLEE && threat != null
				&& !plan.flee.ends(threat.isAlive() ? mob.distanceTo(threat) : Double.POSITIVE_INFINITY, ran, limit)) {
			return;
		}
		sense();
		if (alarm) {
			sinceSensed = 0;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
		Response next = plan.respond(distance, sinceSensed, sinceHurt(), alarm, response != null);
		if (next == response && next != Response.FLEE) {
			return;
		}
		boolean starting = response == null;
		response = next;
		mob.earTarget(threat);
		if (next == null) {
			reason = "no threat for " + plan.alert.goneTicks() / SECOND + " s";
			return;
		}
		String what = threat == null ? "nothing" : EntityType.getKey(threat.getType()).getPath();
		reason = next == Response.FLEE ? String.format(Locale.ROOT, "getting away from %s at %.1f", what, distance)
				: distance <= plan.alert.within()
						? String.format(Locale.ROOT, "%s at %.1f, within %s", what, distance, plan.alert.within())
						: alarm ? "alarm from a neighbour" : "watching, no threat near";
		if (next == Response.FLEE) {
			ran = 0;
			limit = plan.flee.time.sample(random);
			answeredHit = mob.getLastHurtByMobTimestamp();
		}
		// The alert's once, when it first senses the threat itself: a passed-on alarm is not passed on again.
		if (next == Response.FLEE && plan.flee.sendsAlarm
				|| starting && !alarm && distance <= plan.alert.within() && plan.alert.sendsAlarm()) {
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(plan.alert.within()),
					o -> o != mob).forEach(o -> o.hear(GroundRoutine.ALARM, mob));
		}
	}

	/** The nearest threat in sight within its alert's distance, or the mob whose hit it has not answered. */
	private void sense() {
		LivingEntity attacker = mob.getLastHurtByMob();
		threat = null;
		double best = plan.alert.within();
		for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(best),
				o -> o.isAlive() && threats.isThreat(o))) {
			double d = mob.distanceTo(other);
			if (d <= best && mob.hasLineOfSight(other)) {
				threat = other;
				best = d;
			}
		}
		if (sinceHurt() < plan.flee.hurtTicks && attacker != null && attacker.isAlive()) {
			threat = attacker;
		}
		if (threat != null) {
			sinceSensed = 0;
		}
	}

	/** Ticks since a hit no flight has answered yet; NEVER without one. */
	private int sinceHurt() {
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}
}
