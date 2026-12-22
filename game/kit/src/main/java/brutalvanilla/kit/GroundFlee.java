package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.HerdEscape.Seen;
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
 * it ends. It owns the mob's navigation while {@link #fleeing()}. {@link GroundRoutine} calls {@link #consider} or, for a
 * flight its group starts (#381), {@link #join}, and then {@link #tick} every tick while it flees. The mob shows the flight
 * to its group ({@link AnimatedMob#flight}). With a {@link GroundRefuge} it runs there and hides
 * instead, where it can; a tree it climbs is given by {@link #to}. Water is not handled.
 */
public final class GroundFlee {
	/** How far up or down a point to run to may lie, in blocks. */
	private static final int CLIMB = 7;
	/** The nearest blocks away it looks for a way to run in. */
	private static final int NEAREST = 4;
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

	/** The flight it runs, or ran last. */
	private Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	/** Null without one in the plan. */
	private final @Nullable GroundRefuge refuge;
	/** What a flight of its own runs from; null in one its group started, which runs from the danger it was shown. */
	private @Nullable LivingEntity from;
	private boolean fleeing;
	private int ran;
	private int limit;
	/** The hit a flight already answered: one hit starts one flight. */
	private int answeredHit = -1;
	/** When what its last flight fled was last sensed: an observation its group shows is news only after it (#381). */
	private long answered = Long.MIN_VALUE;
	/** What it ran from when it last knew, for when it no longer shows its flight. */
	private Vec3 danger = Vec3.ZERO;
	private String reason = "calm";
	/** Where to, given what it flees from, and how long it stays there; null for a flee that only runs away. */
	private @Nullable Function<Vec3, @Nullable BlockPos> tree;
	private @Nullable Duration stay;
	/** The tree it runs to in this flight, null with none in reach, and the ticks it still stays there. */
	private @Nullable BlockPos goal;
	private int stayLeft;

	public GroundFlee(Plan plan, AnimatedMob mob, Random random) {
		this(plan, null, mob, GroundSite.GRASS, random);
	}

	/** {@code site} tells it where its refuge is. */
	public GroundFlee(Plan plan, GroundRefuge.@Nullable Plan refuge, AnimatedMob mob, GroundSite site, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
		this.refuge = refuge == null ? null : new GroundRefuge(refuge, mob, site, plan.speed(), random);
	}

	/** It flees to the foot of this tree while it finds one, else away as before, and stays there for {@code stay}. */
	void to(Function<Vec3, @Nullable BlockPos> tree, Duration stay) {
		this.tree = tree;
		this.stay = stay;
	}

	public Plan plan() {
		return plan;
	}

	public boolean fleeing() {
		return fleeing;
	}

	/** Whether it is in its refuge: it fled there and no longer runs, so its group does not see it flee. */
	public boolean hiding() {
		return fleeing && refuge != null && refuge.hiding();
	}

	/** Why it started or stopped, for the decision log. */
	public String reason() {
		return hiding() ? reason + "; " + refuge.reason() : reason;
	}

	/** The gait it runs in, or {@code stand} when it is not moving. */
	public String gait() {
		return fleeing && (mob.isMoving() || !mob.getNavigation().isDone()) ? plan.gait() : "stand";
	}

	/**
	 * On a think tick: starts a flight when a sensed threat is within {@code threat_within}, or the mob was hit
	 * within {@code hurt} by an attacker still alive and that hit has not started a flight yet. True if it started.
	 *
	 * @param threat the nearest threat the caller sensed, null with none
	 */
	public boolean consider(@Nullable LivingEntity threat) {
		return consider(threat, plan);
	}

	/** As above, in this flight of its plan's two. */
	public boolean consider(@Nullable LivingEntity threat, Plan run) {
		if (fleeing) {
			return false;
		}
		plan = run;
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
		sensed(from);
		start();
		return true;
	}

	/** Goes on in a faster flight of its plan, as a threat it already runs from presses it harder. */
	public void hasten(Plan run) {
		plan = run;
		answeredHit = Math.max(answeredHit, mob.getLastHurtByMobTimestamp());
		reason = "pressed harder by " + name(from);
		start();
	}

	/** Starts a flight its group shows ({@link HerdEscape.Start#GROUP}): away from the danger {@code source} fled. */
	public void join(Seen source, String why, Plan run) {
		plan = run;
		show(new Seen(Flight.GROUP, source.danger(), source.sensedAt()));
		reason = why;
		start();
	}

	/** Its own flight senses the threat now: what its group sees of the danger is up to date again. */
	public void sensed(LivingEntity threat) {
		show(new Seen(Flight.DIRECT, threat.position(), mob.level().getGameTime()));
	}

	private void show(Seen flight) {
		mob.showFlight(flight);
		danger = flight.danger();
		answered = flight.sensedAt();
	}

	/** The newest {@code sensedAt} it already fled from, for {@link HerdEscape#decide}. */
	public long answered() {
		return answered;
	}

	/** Its flight, as its group sees it. */
	public Flight flight() {
		Seen shown = mob.flight();
		return shown == null ? Flight.NONE : shown.flight();
	}

	private void start() {
		fleeing = true;
		ran = 0;
		limit = plan.time().sample(random);
		mob.stopMove();
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		if (refuge != null) {
			refuge.begin();
			if (refuge.tick(danger())) {
				return;
			}
		}
		runAway();
	}

	/** Every tick while fleeing: runs on, and ends the flight at the distance or the time. True while it flees. */
	public boolean tick() {
		if (!fleeing) {
			return false;
		}
		ran++;
		if (refuge != null && refuge.tick(danger())) {
			String over = refuge.over();
			if (over != null) {
				reason = over;
				stop();
				return false;
			}
			if (refuge.hiding()) {
				mob.showFlight(null);
			}
			return true;
		}
		boolean gone = from != null && !from.isAlive();
		double distance = gone ? Double.POSITIVE_INFINITY : mob.position().distanceTo(danger());
		if (plan.ends(distance, ran, limit)) {
			reason = distance == Double.POSITIVE_INFINITY ? "threat gone"
					: distance >= plan.distance()
							? String.format(Locale.ROOT, "%s %.1f off, beyond %s", from == null ? "danger" : name(from),
									distance, plan.distance())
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

	/** Whether it leaves out what it plays as it gets to its refuge. */
	void quiet(boolean quiet) {
		if (refuge != null) {
			refuge.quiet = quiet;
		}
	}

	/** Ends a flight at once, for an interruption; the hit it answered stays answered. */
	public void stop() {
		fleeing = false;
		from = null;
		goal = null;
		mob.showFlight(null);
		mob.getNavigation().stop();
		if (refuge != null) {
			refuge.stop();
			mob.stopMove();
		}
	}

	/** A reachable point away from the threat, up to the plan's distance or nearer; with none it tries again next tick. */
	private void runAway() {
		goal = tree == null ? null : tree.apply(danger());
		Path path = goal == null ? null : mob.getNavigation().createPath(goal, 0);
		if (path != null && path.canReach()) {
			stayLeft = stay.sample(random);
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
			return;
		}
		goal = null;
		Vec3 to = null;
		// The points are random: in a pen or on an island the far ones nearly all miss, so then nearer ones.
		for (int range = (int) Math.ceil(plan.distance()); to == null && range >= NEAREST; range /= 2) {
			to = LandRandomPos.getPosAway(mob, range, CLIMB, danger());
		}
		boolean blocked = to == null || !mob.getNavigation().moveTo(to.x, to.y, to.z, mob.speedModifier(plan.speed()));
		// Keeps why it flees in front, for the decision log.
		if (blocked && !reason.endsWith(NO_WAY)) {
			reason += NO_WAY;
		} else if (!blocked && reason.endsWith(NO_WAY)) {
			reason = reason.substring(0, reason.length() - NO_WAY.length());
		}
	}

	/** Where it runs from: its threat, or the place its group fled from. */
	private Vec3 danger() {
		return from != null ? from.position() : danger;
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
