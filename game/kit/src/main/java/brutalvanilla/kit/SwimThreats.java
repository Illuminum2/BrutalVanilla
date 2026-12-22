package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Alert;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape.Flight;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a swimmer does about a threat (#448): watch it within its alert's distance, get away from it within its flee's or
 * after a hit. It senses and decides by the ground routine's rules; {@link SwimDriver} moves the animal.
 *
 * <p>With a {@code group_state} it also flees what a member of its group, any other of its species in sight for now,
 * fled first-hand, by {@link HerdEscape}'s rule.
 *
 * <p>Not here: a sleeper's hit ({@link HitRecovery}), {@code warn}, {@code defend}.
 */
public final class SwimThreats {
	/**
	 * An alert with the flee it hands over to, or a flee alone (the pike's).
	 *
	 * @param wakeAbove its rest's {@code wake_above}: the fear a sleeper wakes at, 1 without one, when only a hit does
	 * @param watches   the alert's other end, a {@code time} in ticks after which it loses interest until the threat has
	 *                  been gone for {@code threat_gone} (the orca's spyhop); null without one
	 */
	public record Plan(@Nullable Alert alert, Flee flee, double wakeAbove, @Nullable Duration watches) {
		public Plan(@Nullable Alert alert, Flee flee, double wakeAbove) {
			this(alert, flee, wakeAbove, null);
		}

		/** Blocks it senses a threat within: its alert's, or its flee's without one. */
		double senses() {
			return alert == null ? flee.within : alert.within();
		}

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
			if (alert == null) {
				return null;
			}
			return distance <= alert.within() || alarm && alert.hearsAlarm() || alerted && sinceSensed < alert.goneTicks()
					? Response.ALERT : null;
		}
	}

	/**
	 * A flee {@code into} the water. As on the ground it ends {@code distance} blocks from the threat or after
	 * {@code time}, whichever comes first.
	 *
	 * @param run       blocks per second on land, its {@code move}; 0 for an animal that never walks
	 * @param swim      blocks per second in the water, its {@code then}, or its wander's gait without one
	 * @param within    {@code starts.threat_within} in blocks, 0 without one
	 * @param hurtTicks {@code starts.hurt} in ticks, 0 without one
	 * @param group     {@code starts.group_state}, null without one
	 * @param sight     blocks it sees its group within, its {@code profile.senses.sight}
	 */
	public record Flee(String name, float run, float swim, double within, int hurtTicks, double distance, Duration time,
			boolean sendsAlarm, @Nullable String group, double sight) {
		/** With no {@code group_state}. */
		public Flee(String name, float run, float swim, double within, int hurtTicks, double distance, Duration time,
				boolean sendsAlarm) {
			this(name, run, swim, within, hurtTicks, distance, time, sendsAlarm, null, 0);
		}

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
	/** The nearest threat at the last think. */
	private @Nullable LivingEntity threat;
	private int sinceSensed = NEVER;
	private boolean heard;
	/** Just woken, so it decides at once and does not lie down again before its next think. */
	private boolean woken;
	private int ran, limit;
	/** Ticks left of an alert that ends after a time, and whether it has lost interest in the threat still there. */
	private int watchLeft;
	private boolean bored;
	private Flight flight = Flight.NONE;
	/** Where what it flees was last seen, by itself or the member it fled with, and when. */
	private @Nullable Vec3 danger;
	/** The game tick of that sight; once a flight is over, the newest it has answered. */
	private long sensedAt = Long.MIN_VALUE;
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

	/** Where the danger it flees is, null while it does not flee. */
	@Nullable Vec3 danger() {
		return flight == Flight.NONE ? null : danger;
	}

	String reason() {
		return reason;
	}

	String behaviour() {
		return response == Response.FLEE ? plan.flee.name : plan.alert.name();
	}

	void hear(String signal, Entity from) {
		if (from != mob && signal.equals(GroundRoutine.ALARM) && plan.alert != null
				&& plan.alert.hearsAlarm()) {
			heard = true;
		}
	}

	void stop() {
		response = null;
		flight = Flight.NONE;
		threat = null;
		heard = false;
		mob.earTarget(null);
		mob.showFlight(null);
	}

	/**
	 * On a sleeper's think: why it wakes, null while it sleeps on. Fear is 0 at its alert's distance and 1 beside the
	 * threat. An alarm that wakes it is still answered once it is up.
	 */
	@Nullable String wakes() {
		sense();
		double fear = Math.max(heard ? ALARM_FEAR : 0,
				threat == null ? 0 : 1 - mob.distanceTo(threat) / Math.max(1, plan.senses()));
		if (fear > plan.wakeAbove) {
			woken = true;
			return String.format(Locale.ROOT, "woken: fear %.2f above %s", fear, plan.wakeAbove);
		}
		heard = false;
		return null;
	}

	/** Every tick while awake: senses and decides on a think. True while it answers a threat. */
	boolean tick() {
		sinceSensed = Math.min(sinceSensed + 1, NEVER);
		ran++;
		if (woken || mob.tickCount % THINK == 0) {
			woken = false;
			think();
			mob.showFlight(flight == Flight.NONE ? null : new HerdEscape.Seen(flight, danger, sensedAt));
		}
		return response != null;
	}

	private void think() {
		boolean alarm = heard;
		heard = false;
		LivingEntity fled = threat;
		sense();
		if (flight == Flight.DIRECT) {
			if (fled != null && !fled.isAlive()) {
				danger = null;
			} else if (fled != null && mob.hasLineOfSight(fled)) {
				danger = fled.position();
				sensedAt = mob.level().getGameTime();
			}
		}
		if (flight != Flight.NONE) {
			double off = danger == null ? Double.POSITIVE_INFINITY : danger.distanceTo(mob.position());
			// A threat of its own takes over from one its group showed it.
			boolean own = flight == Flight.GROUP && plan.respond(distance(), sinceSensed, sinceHurt(), false, false)
					== Response.FLEE;
			if (!own && !plan.flee.ends(off, ran, limit)) {
				if (flight == Flight.DIRECT) {
					threat = fled;
				}
				return;
			}
			flight = Flight.NONE;
		}
		if (alarm) {
			sinceSensed = 0;
		}
		double distance = distance();
		Response next = plan.respond(distance, sinceSensed, sinceHurt(), alarm, response != null);
		HerdEscape.Decision group = next == Response.FLEE || plan.flee.group == null ? null : HerdEscape.decide(rule(),
				flight, distance, sinceHurt(), group(), sensedAt);
		if (group != null && group.start() == HerdEscape.Start.GROUP) {
			next = Response.FLEE;
		}
		if (next == Response.ALERT && plan.watches != null) {
			if (response != Response.ALERT && !bored) {
				watchLeft = plan.watches.sample(random);
			}
			watchLeft -= THINK;
			bored |= watchLeft <= 0;
			if (bored) {
				next = null;
			}
		} else if (next == null && (plan.alert == null || sinceSensed >= plan.alert.goneTicks())) {
			bored = false;
		}
		if (next == response && next != Response.FLEE) {
			return;
		}
		boolean starting = response == null;
		response = next;
		mob.earTarget(threat);
		if (next == null) {
			reason = bored ? "watched it long enough" : plan.alert == null ? "out of its reach"
					: "no threat for " + plan.alert.goneTicks() / SECOND + " s";
			return;
		}
		String what = threat == null ? "nothing" : EntityType.getKey(threat.getType()).getPath();
		reason = next == Response.FLEE ? String.format(Locale.ROOT, "getting away from %s at %.1f", what, distance)
				: distance <= plan.senses()
						? String.format(Locale.ROOT, "%s at %.1f, within %s", what, distance, plan.senses())
						: alarm ? "alarm from a neighbour" : "watching, no threat near";
		if (next == Response.FLEE) {
			ran = 0;
			limit = plan.flee.time.sample(random);
			answeredHit = mob.getLastHurtByMobTimestamp();
			if (group != null) {
				flight = Flight.GROUP;
				danger = group.source().danger();
				sensedAt = group.source().sensedAt();
				reason = group.reason();
			} else {
				flight = Flight.DIRECT;
				danger = threat.position();
				sensedAt = mob.level().getGameTime();
			}
		}
		// The alert's once, when it first senses the threat itself: a passed-on alarm is not passed on again.
		if (flight == Flight.DIRECT && plan.flee.sendsAlarm
				|| starting && !alarm && plan.alert != null && distance <= plan.senses() && plan.alert.sendsAlarm()) {
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(plan.senses()),
					o -> o != mob).forEach(o -> o.hear(GroundRoutine.ALARM, mob));
		}
	}

	private double distance() {
		return threat == null ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
	}

	/** The flights it sees in its group, but none from a danger so far off that its own would end at once. */
	private List<HerdEscape.Seen> group() {
		return mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(plan.flee.sight),
				o -> o != mob && o.isAlive() && o.getType() == mob.getType() && o.flight() != null
						&& mob.distanceTo(o) <= plan.flee.sight && mob.hasLineOfSight(o)).stream()
				.map(AnimatedMob::flight).filter(seen -> seen.danger().distanceTo(mob.position()) < plan.flee.distance)
				.toList();
	}

	private HerdEscape.Rule rule() {
		Flee flee = plan.flee;
		return new HerdEscape.Rule(new GroundFlee.Plan(flee.name, "", flee.run, flee.within, flee.hurtTicks,
				flee.distance, flee.time), flee.group);
	}

	/** The nearest threat in sight within its alert's distance, or the mob whose hit it has not answered. */
	private void sense() {
		LivingEntity attacker = mob.getLastHurtByMob();
		threat = null;
		double best = plan.senses();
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
