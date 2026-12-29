package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Locale;
import java.util.Random;
import java.util.function.BooleanSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a flier does about a threat (#449), as {@link SwimThreats} for a swimmer: watch it from its perch or the ground
 * until no threat was sensed for its alert's {@code threat_gone}, and fly away from it within its flee's distance or
 * after a hit, taking off first when it is not in the air. At its food it may display over it instead ({@link Guard}),
 * which warns the threat off as a ground animal's display does.
 * It moves the animal itself; {@link FlightDriver} or {@link FlitDriver} goes on with its routine afterwards. A neighbour's
 * alarm starts its alert, where its plan's does. A sleeper senses and hears nothing: only a hit wakes it
 * ({@link HitRecovery}).
 *
 * <p>A sleeper senses nothing and only a hit wakes it, unless its rest has a {@code wake_above}: then what comes so near
 * that the fear of it passes that gets it up, as on the ground, and it does not rest with something that near. Its fear
 * is {@code 1 - distance / starts.threat_within} of its alert.
 *
 * <p>{@code threat_heavier} compares kilograms: a player's is the plan's, any other animal's is
 * {@link GroundRoutine#mass}'s estimate.
 */
public final class FlightThreats {
	/**
	 * @param fly       blocks per second, its {@code move}
	 * @param within    {@code starts.threat_within} in blocks, 0 without one
	 * @param heavier   {@code starts.threat_heavier} holds that one back
	 * @param hurtTicks {@code starts.hurt} in ticks, 0 without one
	 * @param least     with {@code most}, the blocks from the threat it flies to
	 * @param time      ends a flight that does not get that far
	 * @param lands     it has an {@code arrive}: it comes down where the flight ends
	 */
	public record Flee(String name, float fly, double within, boolean heavier, int hurtTicks, double least,
			double most, Duration time, boolean lands) {}

	/**
	 * Its {@code warn} at food: its display at a threat that comes this near.
	 *
	 * @param lighter       only at one no heavier than itself ({@code not threat_heavier})
	 * @param carcassWithin blocks to a carcass it guards, null for its own kill where it stands ({@code has_food})
	 */
	public record Guard(Action display, double within, boolean lighter, @Nullable Double carcassWithin) {}

	/**
	 * @param mass       its main form's, kilograms
	 * @param playerMass the player's, kilograms
	 * @param wakeAbove  its rest's {@code wake_above}, 1 without one
	 */
	public record Plan(double mass, double playerMass, Flee flee, GroundPlan.@Nullable Alert alert, @Nullable Guard guard,
			double wakeAbove) {
		/** A sleeper only a hit wakes. */
		public Plan(double mass, double playerMass, Flee flee, GroundPlan.@Nullable Alert alert, @Nullable Guard guard) {
			this(mass, playerMass, flee, alert, guard, 1);
		}

		/** With nothing to guard. */
		public Plan(double mass, double playerMass, Flee flee, GroundPlan.@Nullable Alert alert) {
			this(mass, playerMass, flee, alert, null);
		}

		/**
		 * As below at food its guard may display over now. The owner's rule for several responses (#385): the one with
		 * the more conditions runs, a hit counting two, and on a tie it flees.
		 */
		public @Nullable Response respondAtFood(double distance, boolean heavier, int sinceSensed, int sinceHurt,
				boolean alerted) {
			Response other = respond(distance, heavier, sinceSensed, sinceHurt, alerted);
			if (guard == null || distance > guard.within || guard.lighter && heavier) {
				return other;
			}
			int fleeing = sinceHurt < flee.hurtTicks || flee.heavier ? 2 : 1;
			return other != Response.FLEE || (guard.lighter ? 3 : 2) > fleeing ? Response.GUARD : other;
		}

		/**
		 * The response, null with nothing to answer.
		 *
		 * @param distance    to the threat, infinite with none
		 * @param heavier     the threat outweighs it
		 * @param sinceSensed ticks since a threat was last sensed
		 * @param sinceHurt   ticks since a hit no flight answered yet
		 * @param alerted     already watching, so it goes on until the threat is gone
		 */
		public @Nullable Response respond(double distance, boolean heavier, int sinceSensed, int sinceHurt,
				boolean alerted) {
			if (sinceHurt < flee.hurtTicks || distance <= flee.within && (heavier || !flee.heavier)) {
				return Response.FLEE;
			}
			return alert != null && (distance <= alert.within() || alerted && sinceSensed < alert.goneTicks())
					? Response.ALERT : null;
		}
	}

	public enum Response { ALERT, GUARD, FLEE }

	private static final int SECOND = 20;
	/** Blocks from a threat below which it takes to its wings even with no room for a flight (estimate). */
	private static final double ON_IT = 3;
	/** Ticks it keeps off where a threat was, as from a place it gave up, unless it sees it gone before (estimate). */
	private static final int SHUNS = 60 * SECOND;
	/** Blocks from which it sees that a threat is gone (estimate). */
	private static final double SEES = 64;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** Blocks over the ground it flees at, at least, and how far ahead it aims. shortcut: provisional lab numbers. */
	private static final double LIFT = 3, FAR = 24;

	private final Plan plan;
	private final AnimatedMob mob;
	private final HitRecovery threats;
	private final Random random;
	/** For one that finds its own way inside: whether it is where straight away leads nowhere. Null for one that does not. */
	private final @Nullable BooleanSupplier inside;
	private @Nullable Response response;
	private @Nullable LivingEntity threat;
	private boolean heavier;
	private int sinceSensed = NEVER;
	private final Vigil vigil = new Vigil();
	/** The hit a flight already answered: one hit starts one flight. */
	private int answeredHit = -1;
	/** What hit it in its sleep: it flies off however long it took to get up, and the game forgets sooner. */
	private @Nullable LivingEntity wokenBy;
	/** The signal it heard since its last think that starts its alert, null without one. */
	private @Nullable String heard;
	private boolean flying, descending;
	/** It flees where straight away leads nowhere: its driver flies it. */
	private boolean shutIn;
	/** Where the threat was that it last flew from, null once that is over; and the tick it was down again. */
	private @Nullable Vec3 drivenFrom;
	private int drivenAt;
	/** It has no room to take off and what it would flee is not on it yet: it gets away on its feet. */
	private boolean onFoot;
	/** Its display ran its hold: not again while the threat stays that near, as on the ground. */
	private boolean guarded;
	private int guardLeft;
	private int ran, limit;
	private double goal, climbTo;
	private Vec3 away = new Vec3(1, 0, 0);
	private String reason = "calm";

	/** @param threats tells what counts as a threat */
	FlightThreats(Plan plan, AnimatedMob mob, HitRecovery threats, Random random) {
		this(plan, mob, threats, random, null);
	}

	/** @param inside for a driver that asks {@link #fleesInside}: whether straight away leads nowhere from where it is */
	FlightThreats(Plan plan, AnimatedMob mob, HitRecovery threats, Random random, @Nullable BooleanSupplier inside) {
		this.plan = plan;
		this.mob = mob;
		this.threats = threats;
		this.random = random;
		this.inside = inside;
	}

	/** It is answering a threat: what it does and why are this class's. */
	boolean active() {
		return response == Response.FLEE || response != null && !aloft();
	}

	/** Where it left the animal after a tick that returned true. */
	boolean aloft() {
		return mob.isNoGravity() || mob.wings().flying();
	}

	/** Whether that is where it flew from a threat, so near that it would again; for a while, or until it sees it gone. */
	boolean shuns(Vec3 at) {
		return drivenFrom != null && drivenFrom.closerThan(at, plan.flee.within);
	}

	/** Whether what drove it off is over: after a while, or it sees the place with no threat round it. */
	private boolean seesItGone() {
		if (mob.tickCount - drivenAt >= SHUNS) {
			return true;
		}
		Vec3 eye = mob.getEyePosition(), there = drivenFrom.add(0, 1, 0);
		return eye.closerThan(there, SEES)
				&& mob.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(drivenFrom, 1, 1, 1).inflate(2 * plan.flee.within),
						o -> o.isAlive() && threats.isThreat(o) && (!plan.flee.heavier || outweighs(o))).isEmpty()
				&& mob.level().clip(new ClipContext(eye, there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
						.getType() == HitResult.Type.MISS;
	}

	/** What it is to walk away from, null with nothing. */
	@Nullable Vec3 walksFrom() {
		return onFoot && threat != null && threat.isAlive() ? threat.position() : null;
	}

	/** What its driver is to keep it away from in there after a {@link #tick} that returned false, null with nothing. */
	@Nullable Vec3 fleesInside() {
		return shutIn && threat != null && threat.isAlive() ? threat.position() : null;
	}

	String behaviour() {
		return switch (response) {
			case FLEE -> plan.flee.name;
			case GUARD -> plan.guard.display.name();
			case ALERT -> plan.alert.name();
		};
	}

	String reason() {
		return reason;
	}

	/** A signal from a neighbour: it watches, as for a threat it senses itself. */
	void hear(String signal, Entity from) {
		if (plan.alert != null && GroundRoutine.hears(plan.alert, signal, mob, from)) {
			heard = signal;
		}
	}

	void stop() {
		if (flying) {
			drivenAt = mob.tickCount;
		}
		response = null;
		threat = null;
		wokenBy = null;
		heard = null;
		flying = descending = guarded = onFoot = shutIn = false;
		mob.earTarget(null);
	}

	/**
	 * Instead of {@link #tick} while it sleeps: a hit is kept until it is up.
	 *
	 * @return why something near gets it up on this tick, null with nothing that does
	 */
	@Nullable String asleep() {
		heard = null;
		if (sinceHurt() < NEVER) {
			wokenBy = mob.getLastHurtByMob();
		}
		if (plan.wakeAbove >= 1 || !mob.thinks()) {
			return null;
		}
		sense();
		return tooAfraid()
				? String.format(Locale.ROOT, "woken: fear %.2f above %s", fear(), plan.wakeAbove)
				: null;
	}

	/** What it last sensed is so near that it would wake at once, so it does not lie down (#385). */
	boolean tooAfraid() {
		return plan.wakeAbove < 1 && threat != null && threat.isAlive() && fear() > plan.wakeAbove;
	}

	private double fear() {
		return plan.alert == null || threat == null ? 0 : 1 - mob.distanceTo(threat) / plan.alert.within();
	}

	/**
	 * Every tick while awake: senses and decides on a think, and carries it out. True while it moved or held the
	 * animal, so the routine waits. An alert leaves a flier in the air to its routine.
	 *
	 * @param inAir it is off the ground or hanging
	 */
	boolean tick() {
		return tick(() -> false);
	}

	/** @param atFood whether it stands at the food its guard asks for; asked only with a threat near enough */
	boolean tick(BooleanSupplier atFood) {
		sinceSensed = Math.min(sinceSensed + 1, NEVER);
		// A flight under way ends by its own distance and time.
		if (!flying && (wokenBy != null || mob.thinks())) {
			think(atFood);
		}
		if (response == Response.FLEE && fleesInside() == null) {
			flee();
			return true;
		}
		if (response == Response.ALERT && !aloft()) {
			watch();
			return true;
		}
		if (response == Response.GUARD) {
			guard();
			return true;
		}
		return false;
	}

	private void think(BooleanSupplier atFood) {
		if (drivenFrom != null && seesItGone()) {
			drivenFrom = null;
		}
		sense();
		String signal = heard;
		heard = null;
		if (signal != null) {
			sinceSensed = 0;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
		int hurt = wokenBy != null ? 0 : sinceHurt();
		boolean alerted = response != null || signal != null;
		boolean near = plan.guard != null && distance <= plan.guard.within;
		guarded &= near;
		Response next = near && !aloft() && !guarded && atFood.getAsBoolean()
				? plan.respondAtFood(distance, heavier, sinceSensed, hurt, alerted)
				: plan.respond(distance, heavier, sinceSensed, hurt, alerted);
		boolean usedTo = plan.alert != null
				&& vigil.over(distance, signal != null, sinceSensed, mob.tickCount, plan.alert.goneTicks());
		shutIn = next == Response.FLEE && threat != null && aloft() && getsNowhere();
		if (shutIn) {
			// A hit counts for as long as its plan says, not until a flight that does not begin.
			wokenBy = null;
		}
		onFoot = inside == null && next == Response.FLEE && !aloft() && hurt >= plan.flee.hurtTicks && distance > ON_IT
				&& mob.wings().isHemmedIn();
		if (onFoot || usedTo && next == Response.ALERT) {
			next = null;
		}
		if (next == null && response != null) {
			reason = usedTo ? Vigil.USED_TO : plan.alert == null ? "the threat is gone" : "no threat for " + plan.alert.goneTicks() / SECOND + " s";
			mob.earTarget(null);
		}
		if (response == Response.GUARD && next != Response.GUARD) {
			mob.release();
		}
		response = next;
		if (next == null) {
			return;
		}
		mob.earTarget(threat);
		if (threat == null) {
			reason = next == Response.FLEE ? "getting away after a hit"
					: signal != null ? GroundRoutine.heard(signal) : "watching, no threat near";
			return;
		}
		reason = String.format(Locale.ROOT, switch (next) {
			case FLEE -> "getting away from %s at %.1f";
			case GUARD -> "over its food, %s at %.1f";
			case ALERT -> "watching %s at %.1f";
		}, EntityType.getKey(threat.getType()).getPath(), distance);
	}

	/** The nearest threat in sight it flees from, else the nearest it watches, else what hit it. */
	private void sense() {
		double alert = Math.max(plan.alert == null ? 0 : plan.alert.within(), plan.guard == null ? 0 : plan.guard.within);
		LivingEntity found = null;
		boolean foundFlees = false;
		double best = Double.POSITIVE_INFINITY;
		for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class,
				mob.getBoundingBox().inflate(Math.max(plan.flee.within, alert)),
				o -> o.isAlive() && threats.isThreat(o))) {
			double d = mob.distanceTo(other);
			boolean flees = d <= plan.flee.within && (!plan.flee.heavier || outweighs(other));
			if ((flees || d <= alert) && (flees && !foundFlees || flees == foundFlees && d < best)
					&& mob.hasLineOfSight(other)) {
				found = other;
				foundFlees = flees;
				best = d;
			}
		}
		LivingEntity attacker = wokenBy != null ? wokenBy : mob.getLastHurtByMob();
		if ((wokenBy != null || sinceHurt() < plan.flee.hurtTicks) && attacker != null && attacker.isAlive()) {
			found = attacker;
		}
		threat = found;
		heavier = found != null && outweighs(found);
		if (found != null) {
			sinceSensed = 0;
		}
	}

	private boolean outweighs(LivingEntity other) {
		return (other instanceof Player ? plan.playerMass : GroundRoutine.mass(other)) > GroundRoutine.ownMass(mob, plan.mass);
	}

	/** Ticks since a hit no flight has answered yet; NEVER without one. */
	private int sinceHurt() {
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}

	private void watch() {
		mob.stopMove();
		mob.getNavigation().stop();
		mob.release();
		if (threat != null) {
			face(threat.position().subtract(mob.position()));
		}
	}

	/** Out of what it was doing, then its display for its hold. */
	private void guard() {
		mob.stopMove();
		mob.getNavigation().stop();
		Clip action = mob.action();
		if (action == null && !guarded) {
			face(threat.position().subtract(mob.position()));
			guardLeft = plan.guard.display.hold().sample(random);
			mob.start(plan.guard.display.clip());
			if (threat instanceof AnimatedMob warned && mob.distanceTo(threat) <= GroundRoutine.WARNING_RANGE) {
				warned.hear(GroundRoutine.WARNING, mob);
			}
		} else if (action != null && !action.name().equals(plan.guard.display.clip())) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		} else if (mob.isHeld() && --guardLeft <= 0) {
			guarded = true;
			mob.release();
		}
	}

	/** Whether straight away leads nowhere: only some fliers look for another way. */
	private boolean getsNowhere() {
		return inside != null && inside.getAsBoolean();
	}

	private void flee() {
		if (!flying) {
			mob.stopMove();
			mob.getNavigation().stop();
			// It gets out of what it was doing first; in the air there is nothing to get up from.
			if (!aloft() && mob.action() != null) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
				return;
			}
			flying = true;
			wokenBy = null;
			answeredHit = mob.getLastHurtByMobTimestamp();
			ran = 0;
			limit = plan.flee.time.sample(random);
			goal = plan.flee.least + random.nextDouble() * (plan.flee.most - plan.flee.least);
			away = facing();
			// Hit from afar it is its own place that is bad.
			drivenFrom = threat != null && mob.distanceTo(threat) <= plan.flee.within ? threat.position() : mob.position();
			climbTo = Math.max(mob.getY(), mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(),
					mob.getBlockZ()) + LIFT);
			mob.wings().takeOff();
		}
		if (!descending && (++ran >= limit || threat == null || !threat.isAlive()
				|| (inside == null ? mob.wings().isHemmedIn() : getsNowhere())
				// Across the ground: it comes down again, so height gets it nowhere.
				|| Math.hypot(mob.getX() - threat.getX(), mob.getZ() - threat.getZ()) >= goal)) {
			if (!plan.flee.lands || FlightDriver.overWater(mob)) {
				finish();
				return;
			}
			descending = true;
		}
		if (descending) {
			Vec3 danger = threat == null || !threat.isAlive() ? null : threat.position();
			if (mob.wings().comeDown(plan.flee.fly, Wings.CALM, danger)) {
				finish();
			}
			return;
		}
		if (threat.distanceToSqr(mob.getX(), threat.getY(), mob.getZ()) > 1.0E-4) {
			away = new Vec3(mob.getX() - threat.getX(), 0, mob.getZ() - threat.getZ()).normalize();
		}
		mob.wings().toward(new Vec3(mob.getX() + away.x * FAR, climbTo, mob.getZ() + away.z * FAR), plan.flee.fly,
				Wings.HARD);
	}

	private Vec3 facing() {
		return Vec3.directionFromRotation(0, mob.getYRot());
	}

	private void finish() {
		drivenAt = mob.tickCount;
		response = null;
		heard = null;
		threat = null;
		flying = descending = false;
		sinceSensed = NEVER;
		mob.earTarget(null);
	}

	private void face(Vec3 to) {
		if (to.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}
}
