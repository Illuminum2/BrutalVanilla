package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.HerdEscape.Seen;
import java.util.Locale;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.util.RandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side solitary escape of one ground animal from a threat (#352): when a flight starts, where it runs and when
 * it ends. It owns the mob's navigation while {@link #fleeing()}. {@link GroundRoutine} calls {@link #consider} or, for a
 * flight its group starts (#381), {@link #join}, and then {@link #tick} every tick while it flees. The mob shows the flight
 * to its group ({@link AnimatedMob#flight}). With a {@link GroundRefuge} it runs there and hides
 * instead, where it can; a tree it climbs is given by {@link #to}. In water it leaves the way out to
 * {@link GroundCrossing} ({@link #swimsFrom}) and runs on from there.
 */
public final class GroundFlee {
	/** How far up or down a point to run to may lie, in blocks. */
	private static final int CLIMB = 7;
	/** The nearest blocks away it looks for a way to run in. */
	private static final int NEAREST = 4;
	/** How far to either side of its group's way a point to run to may lie, in radians: 15 degrees, provisional. */
	private static final double TOGETHER = Math.PI / 12;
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

	// PROBE, not to be merged: failures in a row before it pauses (0: never), and what the searches cost.
	public static int probeAfter;
	public static long probeNanos, probeSearches, probePaths, probeFailed, probeTicks, probePauses;
	/** Failures in a row before a way was found, or a flight ended. */
	public static final int[] PROBE_FOUND = new int[30], PROBE_ENDED = new int[30];
	/** Ticks since the search before in the same flight. */
	public static final int[] PROBE_GAP = new int[30];
	private int searchedAt = -1;
	private int misses;
	private int nextTry;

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
	/** The middle of its group, null while alone; null itself for one that flees on its own. */
	private @Nullable Supplier<@Nullable Vec3> group;
	/** The tree it runs to in this flight, null with none in reach, and the ticks it still stays there. */
	private @Nullable BlockPos goal;
	private int stayLeft;
	/** Whether it swims now: no walk leads it away. */
	private boolean afloat;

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

	/** It flees as one with its group, whose middle this gives, null while it is alone. */
	void with(Supplier<@Nullable Vec3> group) {
		this.group = group;
	}

	/** Told each tick, before its own, whether its animal swims. */
	void afloat(boolean afloat) {
		this.afloat = afloat;
	}

	/** What it is to swim away from in a flight through water; null without one, or with a refuge to go to or to stay in. */
	@Nullable Vec3 swimsFrom() {
		return fleeing && (refuge == null || !refuge.used()) ? danger() : null;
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
		misses = 0;
		nextTry = 0;
		searchedAt = -1;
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
		probeTicks++;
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
			} else if (ran >= nextTry) {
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
		if (fleeing) {
			PROBE_ENDED[Math.min(misses, 29)]++;
		}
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

	/**
	 * Its tree, else its group's way, else a point of its own away from the threat, up to the plan's distance or nearer;
	 * with none it tries again next tick.
	 */
	private void runAway() {
		if (afloat) {
			return;
		}
		if (searchedAt >= 0 && ran > searchedAt) {
			PROBE_GAP[Math.min(ran - searchedAt, 29)]++;
		}
		searchedAt = ran;
		long paths = probePaths;
		long probe = System.nanoTime();
		Path way = search();
		probeNanos += System.nanoTime() - probe;
		probeSearches++;
		if (way != null && way.canReach()) {
			PROBE_FOUND[Math.min(misses, 29)]++;
			misses = 0;
			return;
		}
		if (probePaths == paths) {
			// Only random points that all missed: cheap, and the next may hit.
			return;
		}
		probeFailed++;
		misses++;
		if (probeAfter > 0 && misses >= probeAfter) {
			nextTry = ran + 10;
			probePauses++;
		}
	}

	private @Nullable Path search() {
		goal = tree == null ? null : tree.apply(danger());
		Path path = goal == null ? null : mob.getNavigation().createPath(goal, 0);
		if (path != null && path.canReach()) {
			stayLeft = stay.sample(random);
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
			return path;
		}
		goal = null;
		path = pathWithGroup();
		if (path != null && path.canReach()) {
			run(path);
			return path;
		}
		Vec3 to = null;
		// The points are random: in a pen or on an island the far ones nearly all miss, so then nearer ones.
		for (int range = (int) Math.ceil(plan.distance()); to == null && range >= NEAREST; range /= 2) {
			to = LandRandomPos.getPosAway(mob, range, CLIMB, danger());
		}
		probePaths += to == null ? 0 : 1;
		path = to == null ? null : mob.getNavigation().createPath(to.x, to.y, to.z, 1);
		run(path);
		return path;
	}

	private void run(@Nullable Path path) {
		boolean blocked = path == null || !mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
		// Keeps why it flees in front, for the decision log.
		if (blocked && !reason.endsWith(NO_WAY)) {
			reason += NO_WAY;
		} else if (!blocked && reason.endsWith(NO_WAY)) {
			reason = reason.substring(0, reason.length() - NO_WAY.length());
		}
	}

	/**
	 * A way for the whole group: straight on from the danger through its middle, to a point twice as far off as the
	 * flight goes, so they close up by half as they run. Never a short way, or some would stop halfway. Null without
	 * one, and with the danger between it and its group, which it would run into.
	 */
	private @Nullable Path pathWithGroup() {
		Vec3 middle = group == null ? null : group.get();
		if (middle == null) {
			return null;
		}
		Vec3 way = middle.subtract(danger()).horizontal().normalize();
		if (mob.position().subtract(danger()).dot(way) <= 0) {
			return null;
		}
		Vec3 ahead = danger().add(way.scale(2 * plan.distance())).subtract(mob.position());
		boolean restricted = GoalUtils.mobRestricted(mob, plan.distance());
		Vec3 to = null;
		// Even on open ground a round of these random points can all miss.
		for (int round = 0; to == null && round < 2; round++) {
			to = RandomPos.generateRandomPos(mob, () -> {
				BlockPos step = RandomPos.generateRandomDirectionWithinRadians(mob.getRandom(), plan.distance() / 2,
						plan.distance(), CLIMB, 0, ahead.x, ahead.z, TOGETHER);
				BlockPos at = step == null ? null
						: LandRandomPos.generateRandomPosTowardDirection(mob, plan.distance(), restricted, step);
				return at == null ? null : LandRandomPos.movePosUpOutOfSolid(mob, at);
			});
		}
		probePaths += to == null ? 0 : 1;
		return to == null ? null : mob.getNavigation().createPath(to.x, to.y, to.z, 1);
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
