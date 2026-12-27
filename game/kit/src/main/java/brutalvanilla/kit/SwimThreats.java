package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Alert;
import brutalvanilla.kit.GroundPlan.Defend;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundPlan.Warn;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.ThreatStart.Facts;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a swimmer does about a threat (#448): watch it within its alert's distance, warn it, charge it once it stayed or
 * hit, get away from it. It senses and decides by the ground routine's rules; {@link SwimDriver} moves the animal.
 *
 * <p>With a {@code group_state} it also flees what a member of its group, any other of its species in sight for now,
 * fled first-hand, by {@link HerdEscape}'s rule.
 *
 * <p>Not here: a sleeper's hit ({@link HitRecovery}).
 */
public final class SwimThreats {
	/**
	 * An alert with the flee it hands over to, or a flee alone (the pike's).
	 *
	 * @param wakeAbove its rest's {@code wake_above}: the fear a sleeper wakes at, 1 without one, when only a hit does
	 * @param watches   the alert's other end, a {@code time} in ticks after which it loses interest until the threat has
	 *                  been gone for {@code threat_gone} (the orca's spyhop); null without one
	 * @param defend    its speed is the one on land, 0 for an animal that never walks
	 * @param charge    blocks per second of its {@code defend} in the water, 0 without one
	 */
	public record Plan(@Nullable Alert alert, Flee flee, double wakeAbove, @Nullable Duration watches,
			@Nullable Warn warn, @Nullable Defend defend, float charge) {
		/** One that stands its ground against nothing. */
		public Plan(@Nullable Alert alert, Flee flee, double wakeAbove, @Nullable Duration watches) {
			this(alert, flee, wakeAbove, watches, null, null, 0);
		}

		public Plan(@Nullable Alert alert, Flee flee, double wakeAbove) {
			this(alert, flee, wakeAbove, null);
		}

		/** Blocks it senses a threat within: its alert's, or without one the furthest its flee or warning starts at. */
		public double senses() {
			return alert != null ? alert.within() : Math.max(flee.within, warn == null ? 0 : warn.within());
		}

		/** Ticks a hit may still start a flee or a charge. */
		int hurtTicks() {
			return Math.max(flee.hurtTicks, defend == null ? 0 : defend.hurtTicks());
		}

		/** How specific its reason to stand its ground is ({@link GroundPlan#stands}). */
		int stands(Facts facts) {
			int warns = warn != null && (!facts.warned() || defend != null) ? warn.starts().strength(facts) : 0;
			return facts.mayStand() ? Math.max(defends(facts), warns) : 0;
		}

		private int defends(Facts facts) {
			return facts.mayStand() && defend != null && facts.distance() <= defend.beyond()
					? defend.starts().strength(facts) : 0;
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
			return respond(new Facts(distance, sinceHurt, false, 0), sinceSensed, alarm, alerted);
		}

		/** The same for all a plan can test, by the ground routine's choice ({@link GroundPlan#respond}). */
		public @Nullable Response respond(Facts facts, int sinceSensed, boolean alarm, boolean alerted) {
			double distance = facts.distance();
			int flees = flee.starts.strength(facts);
			if (flees > 0 && flees >= stands(facts)) {
				return Response.FLEE;
			}
			if (defends(facts) > 0) {
				return Response.DEFEND;
			}
			// With no alert to watch by, it goes on facing the threat it has warned until that leaves or has stayed.
			if (facts.mayStand() && warn != null && (!facts.warned() || alert == null && defend != null)
					&& warn.starts().strength(facts) > 0) {
				return Response.WARN;
			}
			if (alert == null) {
				return null;
			}
			return distance <= alert.within() || alarm && (alert.hearsAlarm() || alert.noise() != GroundPlan.Noise.IGNORED) || alerted && sinceSensed < alert.goneTicks()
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
	 * @param starts    all its {@code starts} but the group's; {@code within} and {@code hurtTicks} are the furthest and
	 *                  longest any of them reaches
	 */
	public record Flee(String name, float run, float swim, double within, int hurtTicks, double distance, Duration time,
			boolean sendsAlarm, @Nullable String group, double sight, ThreatStart starts) {
		/** Starts within its distance or after a hit, either alone. */
		public Flee(String name, float run, float swim, double within, int hurtTicks, double distance, Duration time,
				boolean sendsAlarm, @Nullable String group, double sight) {
			this(name, run, swim, within, hurtTicks, distance, time, sendsAlarm, group, sight, ThreatStart.any(
					ThreatStart.all(ThreatStart.within(within)), ThreatStart.all(ThreatStart.hurt(hurtTicks))));
		}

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

	public enum Response { ALERT, WARN, DEFEND, FLEE }

	private static final int THINK = 10;
	private static final int SECOND = 20;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	private final Plan plan;
	private final GroundPlan.@Nullable Young young;
	private final AnimatedMob mob;
	private final HitRecovery threats;
	private final Random random;
	private final HeadTurns turns;
	private @Nullable Response response;
	/** The nearest threat at the last think. */
	private @Nullable LivingEntity threat;
	private int sinceSensed = NEVER;
	private final Vigil vigil = new Vigil();
	/** The signal it heard since its last think that starts its alert, null without one. */
	private @Nullable String heard;
	/** The danger an alarm since its last think makes it run from at once, null without one. */
	private HerdEscape.@Nullable Seen alarmed;
	/** Whom the last alarm it heard is about, as the caller's ears show; -1 without one. */
	private int alarmAbout = -1;
	/** The fear what it heard since its last think gives. */
	private double heardFear;
	/** Just woken or done with a charge, so it decides at once; a sleeper would else lie down again before its think. */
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
	/** Whether what it flees is a hunter that takes nothing on land. */
	private boolean offLand;
	/** The hunter it last answered that takes nothing on land. */
	private @Nullable LivingEntity lurker;
	/** A warning ran its hold at this threat, which has not left its distance since, and the ticks it has stayed. */
	private boolean warned;
	private int stayed;
	/** The hit a flight or charge already answered: one hit starts one. */
	private int answeredHit = -1;
	/** Whether it last sensed in its sleep. */
	private boolean asleep;
	private String reason = "calm";
	/** Whether it is time to set out for a refuge from the hunter that is after it. */
	private Predicate<AnimatedMob> leaves = hunter -> false;
	/** Whether what it flees leaves it no way out. */
	private BooleanSupplier cornered = () -> false;
	/** What to do once it flees something else than before: its way led from the other. */
	private Runnable foundOut = () -> { };

	/** @param threats tells what counts as a threat; {@code turns}: its head while it is awake */
	SwimThreats(Plan plan, GroundPlan.@Nullable Young young, AnimatedMob mob, HitRecovery threats, Random random,
			HeadTurns turns) {
		this.plan = plan;
		this.young = young;
		this.mob = mob;
		this.threats = threats;
		threats.huntersByDeed = true;
		this.random = random;
		this.turns = turns;
		mob.showWary(this::spotted);
		mob.showHead(() -> asleep, turns);
	}

	/** {@code spotted}, as {@link GroundRoutine}'s. */
	private boolean spotted(Entity hunter) {
		return response != null && alarmAbout == hunter.getId()
				|| response != null && threat == hunter && (response != Response.ALERT || mob.looksAt(hunter));
	}

	void leavesWhen(Predicate<AnimatedMob> leaves) {
		this.leaves = leaves;
	}

	void corneredWhen(BooleanSupplier cornered) {
		this.cornered = cornered;
	}

	void onFoundOut(Runnable foundOut) {
		this.foundOut = foundOut;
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

	/** Whether it runs from a hunter that takes nothing on land, one its group showed it too. */
	boolean fromTheWater() {
		return flight != Flight.NONE && offLand;
	}

	String reason() {
		return reason;
	}

	/** The hunter that keeps it out of the water, null with none: one it minded, still about in there. */
	@Nullable LivingEntity lurker() {
		return lurker != null && lurker.isAlive() && lurker.isInWater() && mob.distanceTo(lurker) <= plan.senses()
				? lurker : null;
	}

	String behaviour() {
		return switch (response) {
			case ALERT -> plan.alert.name();
			case WARN -> plan.warn.action().name();
			case DEFEND -> plan.defend.name();
			case FLEE -> plan.flee.name;
		};
	}

	/** Whether it has warned this threat, and so does not again. */
	boolean warned() {
		return warned;
	}

	/** Its warning ran its hold. */
	void warning() {
		warned = true;
		stayed = 0;
	}

	/** Its charge is over, struck or not: it warns again before the next. */
	void charged() {
		warned = false;
		stayed = 0;
		answeredHit = mob.getLastHurtByMobTimestamp();
		woken = true;
	}

	void hear(String signal, Entity from) {
		if (plan.alert != null && GroundRoutine.hears(plan.alert, signal, mob, from)) {
			if (GroundRoutine.ALARM.equals(signal) && from instanceof AnimatedMob caller) {
				alarmAbout = caller.earTargetId();
			}
			heard = GroundRoutine.ALARM.equals(heard) ? heard : signal;
			HerdEscape.Seen shown = GroundRoutine.runsFrom(plan.alert, signal, mob, from,
					plan.flee.group != null);
			alarmed = shown == null ? alarmed : shown;
			heardFear = Math.max(heardFear, GroundRoutine.fearOf(plan.alert, signal, shown));
		}
	}

	void stop() {
		response = null;
		flight = Flight.NONE;
		threat = null;
		warned = false;
		heard = null;
		alarmed = null;
		heardFear = 0;
		mob.earTarget(null);
		mob.showFlight(null);
	}

	/**
	 * On a sleeper's think: why it wakes, null while it sleeps on. Fear is 0 at its alert's distance and 1 beside the
	 * threat. An alarm that wakes it is still answered once it is up.
	 *
	 * @param looks whether it has its head up from its sleep just now
	 */
	@Nullable String wakes(boolean looks) {
		mob.showLooksRound(looks);
		sense(!looks);
		double fear = Math.max(heardFear,
				threat == null ? 0 : 1 - mob.distanceTo(threat) / Math.max(1, plan.senses()));
		if (fear > plan.wakeAbove) {
			woken = true;
			return String.format(Locale.ROOT, "woken: fear %.2f above %s", fear, plan.wakeAbove);
		}
		heard = null;
		alarmed = null;
		heardFear = 0;
		return null;
	}

	/** Every tick while awake: senses and decides on a think. True while it answers a threat. */
	boolean tick() {
		sinceSensed = Math.min(sinceSensed + 1, NEVER);
		ran++;
		stayed++;
		if (woken || mob.thinks()) {
			woken = false;
			think();
			mob.showFlight(flight == Flight.NONE ? null : new HerdEscape.Seen(flight, danger, sensedAt, offLand));
		}
		return response != null;
	}

	private void think() {
		String signal = heard;
		boolean alarm = signal != null;
		heard = null;
		HerdEscape.Seen shown = alarmed;
		alarmed = null;
		heardFear = 0;
		LivingEntity fled = threat;
		sense(false);
		if (threat == null) {
			mob.showLooksRound(false);
		}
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
			boolean found = flight == Flight.DIRECT && fled != null
					&& (mob.isInWater() ? isPressed(fled, off) : offLand && isFoundOut(fled));
			// A threat of its own takes over from one its group showed it, where it shelters one that gets at it there, and
			// in the water one that presses it harder.
			Response now = answer(facts(), false, false);
			boolean own = (flight == Flight.GROUP || found) && now == Response.FLEE;
			if (own) {
				foundOut.run();
			}
			// It turns where its plan has it defend rather than flee, as the ground routine does.
			if (!own && now != Response.DEFEND && !plan.flee.ends(off, ran, limit)) {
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
		warned &= plan.warn != null && distance <= plan.warn.within();
		Facts facts = facts();
		Response next = answer(facts, alarm, response != null);
		// The farther its refuge, the sooner it goes.
		if (next == Response.ALERT && threat instanceof AnimatedMob hunter && hunter.getTarget() == mob
				&& leaves.test(hunter)) {
			next = Response.FLEE;
		}
		// A more specific reason to stand its ground than that its group runs keeps it there (the owner on #385).
		boolean stays = next == Response.FLEE || plan.stands(facts) > ThreatStart.GROUP_STATE;
		HerdEscape.Decision group = stays || plan.flee.group == null ? null
				: HerdEscape.decide(rule(), flight, distance, sinceHurt(), group(), sensedAt);
		if (!stays && shown != null && (group == null || group.start() != HerdEscape.Start.GROUP)) {
			group = new HerdEscape.Decision(HerdEscape.Start.GROUP,
					GroundRoutine.heard(signal) + GroundRoutine.RUNS_AT_ONCE, shown);
		}
		if (group != null && group.start() == HerdEscape.Start.GROUP) {
			next = Response.FLEE;
		}
		// One whose plan says how long it watches keeps to that.
		boolean usedTo = plan.alert != null && plan.watches == null
				&& vigil.over(distance, alarm, sinceSensed, mob.tickCount, plan.alert.goneTicks());
		if (usedTo && next == Response.ALERT) {
			next = null;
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
		if (next == null) {
			alarmAbout = -1;
		}
		if (next == response && next != Response.FLEE) {
			return;
		}
		boolean starting = response == null;
		response = next;
		if (threat instanceof AnimatedMob hunter && hunter.staysOffLand()) {
			lurker = hunter;
		}
		mob.earTarget(threat);
		if (next == null) {
			reason = bored || usedTo ? Vigil.USED_TO : plan.alert == null ? "out of its reach"
					: "no threat for " + plan.alert.goneTicks() / SECOND + " s";
			return;
		}
		String what = threat == null ? "nothing" : EntityType.getKey(threat.getType()).getPath();
		reason = next == Response.FLEE ? String.format(Locale.ROOT, "getting away from %s at %.1f", what, distance)
				: next == Response.DEFEND ? sinceHurt() < plan.defend.hurtTicks() ? "hit by " + what
						: String.format(Locale.ROOT, "%s stayed %d s after the warning", what, stayed / SECOND)
				: distance <= plan.senses()
						? String.format(Locale.ROOT, "%s at %.1f, within %s", what, distance, plan.senses())
						: alarm ? GroundRoutine.heard(signal) : "watching, no threat near";
		if (next == Response.FLEE) {
			ran = 0;
			limit = plan.flee.time.sample(random);
			answeredHit = mob.getLastHurtByMobTimestamp();
			if (group != null) {
				flight = Flight.GROUP;
				danger = group.source().danger();
				offLand = group.source().offLand();
				sensedAt = group.source().sensedAt();
				reason = group.reason();
			} else {
				flight = Flight.DIRECT;
				danger = threat.position();
				sensedAt = mob.level().getGameTime();
				offLand = threat instanceof AnimatedMob hunter && hunter.staysOffLand();
			}
		}
		// The alert's once, when it first senses the threat itself: a passed-on alarm is not passed on again.
		if (flight == Flight.DIRECT && plan.flee.sendsAlarm
				|| starting && !alarm && plan.alert != null && distance <= plan.senses() && plan.alert.sendsAlarm()) {
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(plan.senses()),
					o -> o != mob).forEach(o -> o.hear(GroundRoutine.ALARM, mob));
		}
	}

	/** Its plan's response, but cornered with the threat close by it defends itself, by the ground routine's rule. */
	private @Nullable Response answer(Facts facts, boolean alarm, boolean alerted) {
		Response next = plan.respond(facts, sinceSensed, alarm, alerted);
		return next == Response.FLEE && facts.distance() <= GroundRoutine.PRESSED && plan.defends(facts) > 0
				&& cornered.getAsBoolean() ? Response.DEFEND : next;
	}

	/** What its responses decide by. No plan of a swimmer tests how far its group or a place is. */
	private Facts facts() {
		int hurt = sinceHurt();
		double distance = distance();
		Facts facts = threat == null ? new Facts(distance, hurt, warned, stayed)
				: GroundRoutine.facts(mob, threat, distance, hurt, warned, stayed,
						hurt < plan.hurtTicks() ? 1 : 1 - Math.min(1, distance / Math.max(1, plan.senses())),
						Double.POSITIVE_INFINITY, response == Response.ALERT, false, (place, blocks) -> false);
		return facts.withMayStand(GroundRoutine.mayStand(mob, young));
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

	/**
	 * The nearest threat in sight within its alert's distance, a hunter that stalks it only from near
	 * ({@link HuntRoutine#stalkSeen}), or the mob whose hit it has not answered. A hunter that could take it is none by
	 * its type: only as it stalks, charges or, on the ground, is seen about.
	 */
	private void sense(boolean asleep) {
		this.asleep = asleep;
		boolean headDown = asleep || turns.down();
		threat = freshHit() ? mob.getLastHurtByMob() : nearest(headDown, o -> true);
		if (threat != null) {
			sinceSensed = 0;
		}
	}

	/**
	 * Whether another in the water is more urgent than what it flees, {@code off} blocks away: one that just hit it, or one
	 * less than half as far. The half keeps it from turning back and forth between two.
	 */
	private boolean isPressed(LivingEntity fled, double off) {
		return threat != null && threat != fled && (freshHit()
				|| mob.distanceTo(threat) < off / 2 && !(threat instanceof AnimatedMob hunter && !hunter.mayGetAt(mob.position())));
	}

	/** Whether something gets at it where it shelters from what it fled: then that is the threat. */
	private boolean isFoundOut(LivingEntity fled) {
		if (freshHit()) {
			return true;
		}
		LivingEntity other = nearest(turns.down(),
				o -> o != fled && !(o instanceof AnimatedMob hunter && !hunter.mayGetAt(mob.position())));
		if (other != null) {
			threat = other;
		}
		return other != null;
	}

	/** The nearest threat in sight of those that count. */
	private @Nullable LivingEntity nearest(boolean headDown, Predicate<LivingEntity> counts) {
		LivingEntity nearest = null;
		double best = plan.senses();
		for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(best),
				o -> (GroundRoutine.stalks(o, mob) || o.isAlive() && threats.isThreat(o)
						|| GroundRoutine.wary(o, mob, plan.senses(), headDown)) && counts.test(o))) {
			double d = mob.distanceTo(other);
			if (d <= Math.min(GroundRoutine.seenFrom(other, mob, plan.senses(), headDown), best) && mob.hasLineOfSight(other)) {
				nearest = other;
				best = d;
			}
		}
		return nearest;
	}

	/** Whether it was hit just now by something that lives. */
	private boolean freshHit() {
		LivingEntity attacker = mob.getLastHurtByMob();
		return sinceHurt() < plan.hurtTicks() && attacker != null && attacker.isAlive();
	}

	/** Ticks since a hit no flight or charge has answered yet; NEVER without one. */
	private int sinceHurt() {
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}
}
