package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.HerdEscape.Seen;
import brutalvanilla.terrain.Escape;
import brutalvanilla.terrain.Escape.Point;
import brutalvanilla.terrain.Escape.Threat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
 * instead, where it can; a tree it climbs is given by {@link #to}. Else {@link EscapeRun} takes it over the terrain. In water it leaves the way out to
 * {@link GroundCrossing} ({@link #swimsFrom}) and runs on from there.
 */
public final class GroundFlee {
	/** How far up or down a point to run to may lie, in blocks. */
	private static final int CLIMB = 7;
	/** The nearest blocks away it looks for a way to run in. */
	private static final int NEAREST = 4;
	/** Points it tries before it counts as cornered: in a narrow place most of them miss. */
	private static final int WAYS = 6;
	/** How far to either side of its group's way a point to run to may lie, in radians: 15 degrees, provisional. */
	private static final double TOGETHER = Math.PI / 12;
	private static final int SECOND = 20;
	/** How long it then counts as cornered, so it does not turn at every think; provisional. */
	static final int CORNERED = 3 * SECOND;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** Blocks from its refuge that count as there, as a walk ends a little short of its last block. */
	private static final double AT_REFUGE = 1.5;
	/** Ticks it stays in its shelter beyond its flight's time with the threat about. An estimate. */
	private static final int LONGEST_STILL = 30 * SECOND;
	/** Blocks a second towards it from which a threat comes on rather than strolls. An estimate. */
	private static final double COMES_ON = 3;
	/** Ticks after which one that no longer comes on, held up at a bush or by its own bite, has let up. An estimate. */
	private static final int LETS_UP = 2 * SECOND;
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
	private final @Nullable ThreatMemory memory;
	/** Null without one in the plan. */
	private final @Nullable GroundRefuge refuge;
	/** Where it runs over the open ground. */
	private final EscapeRun escape;
	/** What else is after it, as its routine last saw. */
	private List<LivingEntity> others = List.of();
	/** Until when it does not look again for a way, as there was none. */
	private int noWayUntil;
	/** What a flight of its own runs from; null in one its group started, which runs from the danger it was shown. */
	private @Nullable LivingEntity from;
	/** What came on last in this flight, null before the first, and when. */
	private @Nullable LivingEntity after;
	private int cameOn;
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
	private @Nullable BiFunction<@Nullable LivingEntity, Vec3, @Nullable BlockPos> tree;
	private @Nullable Duration stay;
	/** The middle of its group, null while alone; null itself for one that flees on its own. */
	private @Nullable Supplier<@Nullable Vec3> group;
	/** The tree it runs to in this flight, null with none in reach, and the ticks it still stays there. */
	private @Nullable BlockPos goal;
	private int stayLeft;
	/** Whether no way led away when it last looked for one, and until when that holds. */
	private boolean cornered;
	private int corneredUntil;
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
		memory = mob.groundActions == null ? null : mob.groundActions.observations;
		escape = new EscapeRun(mob, refuge);
		this.refuge = refuge == null ? null : new GroundRefuge(refuge, mob, site, plan.speed(), random);
	}

	/** It flees to the foot of this tree while it finds one, else away as before, and stays there for {@code stay}. */
	void to(BiFunction<@Nullable LivingEntity, Vec3, @Nullable BlockPos> tree, Duration stay) {
		this.tree = tree;
		this.stay = stay;
	}

	/** It flees as one with its group, whose middle this gives, null while it is alone. */
	void with(Supplier<@Nullable Vec3> group) {
		this.group = group;
	}

	/** Blocks per second it swims at in a refuge of water. */
	void swimsAt(float swim) {
		if (refuge != null) {
			refuge.swimsAt(swim);
		}
	}

	/** Told each tick, before its own, whether its animal swims. */
	void afloat(boolean afloat) {
		this.afloat = afloat;
	}

	/** What it is to swim away from in a flight through water; null without one, or with a refuge to go to or to stay in. */
	@Nullable Vec3 swimsFrom() {
		return fleeing && (refuge == null || !refuge.used()) ? danger() : null;
	}

	/** Whether it is swimming to the middle of the water that is its refuge. */
	boolean swimsOut() {
		return fleeing && refuge != null && refuge.swimsOut();
	}

	public Plan plan() {
		return plan;
	}

	public boolean fleeing() {
		return fleeing;
	}

	/** Whether it is on a flight that has a way to go. */
	boolean runs() {
		return fleeing && (!mob.getNavigation().isDone() || !reason.endsWith(NO_WAY));
	}

	/** Whether it is in its refuge: it fled there and no longer runs, so its group does not see it flee. */
	public boolean hiding() {
		return fleeing && refuge != null && refuge.hiding();
	}

	/** Why it started or stopped, for the decision log. */
	public String reason() {
		String to = fleeing && goal == null && !reason.endsWith(NO_WAY) ? escape.why() : "";
		return hiding() ? reason + "; " + refuge.reason() : to.isEmpty() ? reason : reason + "; " + to;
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
		if (memory != null && threat != null && !known(threat)) {
			threat = null;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY : GroundRoutine.countsAt(threat, mob);
		LivingEntity attacker = mob.getLastHurtByMob();
		boolean hit = attacker != null && known(attacker) && plan.starts(Double.POSITIVE_INFINITY, sinceHurt());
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
		show(new Seen(Flight.GROUP, source.danger(), source.sensedAt(), source.offLand()));
		reason = why;
		start();
	}

	/** Its own flight senses the threat now: what its group sees of the danger is up to date again. */
	public void sensed(LivingEntity threat) {
		if (memory != null) {
			var sight = memory.of(threat);
			if (sight != null) {
				from = threat;
				show(new Seen(Flight.DIRECT, sight.feet(), sight.when(),
						threat instanceof AnimatedMob hunter && hunter.staysOffLand()));
			}
			return;
		}
		show(Seen.from(threat));
	}

	/** All that threatens it and that it sees now, beside what it runs from. */
	public void others(List<LivingEntity> threats) {
		others = threats;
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
		after = null;
		ran = 0;
		noWayUntil = 0;
		escape.begin();
		escape.followed = followed();
		limit = plan.time().sample(random);
		mob.stopMove();
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		if (refuge != null) {
			refuge.begin(escape.followed);
			if (refuge.tick(danger())) {
				return;
			}
		}
		runAway();
	}

	/**
	 * Every tick while fleeing: runs on, and ends the flight at the distance or the time, unless one still comes on: from
	 * that it runs on without a halt while it has the strength. True while it flees.
	 */
	public boolean tick() {
		if (!fleeing) {
			return false;
		}
		ran++;
		if (refuge != null && !escape.followed && mob.thinks() && followed()) {
			escape.followed = true;
			refuge.followed();
		}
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
		boolean gone = from != null && !known(from);
		double distance = gone ? Double.POSITIVE_INFINITY : mob.position().distanceTo(danger());
		// On its way to a shelter it goes on to it, and there it waits until the threat has gone, within reason.
		boolean waits = !gone && escape.sheltering() && ran < limit + LONGEST_STILL
				&& (distance < plan.threatWithin() || !escape.still());
		LivingEntity on = comesOn();
		if (on != null) {
			after = on;
			cameOn = mob.tickCount;
		}
		boolean ends = !waits && plan.ends(distance, ran, limit);
		if (ends && !mob.spent() && after != null && nearby(after) && mob.tickCount - cameOn < LETS_UP) {
			if (after != from) {
				from = after;
				reason = "now from " + name(after);
			}
			sensed(after);
		} else if (ends) {
			reason = distance == Double.POSITIVE_INFINITY ? "threat gone"
					: distance >= plan.distance()
							? String.format(Locale.ROOT, "%s %.1f off, beyond %s", from == null ? "danger" : name(from),
									distance, plan.distance())
							: String.format(Locale.ROOT, "ran %.1f s", ran / (double) SECOND);
			stop();
			return false;
		}
		if (goal == null) {
			List<Threat> threats = threats();
			if (escape.due(threats)) {
				runAway();
			} else if (from != null) {
				escape.jinks(threats.getFirst(), plan.speed());
				escape.faces(threats.getFirst());
			}
		} else if (mob.getNavigation().isDone()) {
			if (Vec3.atBottomCenterOf(goal).distanceTo(mob.position()) <= AT_REFUGE) {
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

	/** The nearest of what is after it that comes on within its flight's distance, null with none. */
	private @Nullable LivingEntity comesOn() {
		return Stream.concat(Stream.ofNullable(from), others.stream())
				.filter(o -> nearby(o) && comesOn(motion(o), mob.position()))
				.min(Comparator.comparingDouble(this::distanceSquared)).orElse(null);
	}

	/** Whether one of what is after it takes prey in the water. */
	private boolean followed() {
		return Stream.concat(Stream.ofNullable(from), others.stream())
				.anyMatch(o -> nearby(o) && o instanceof AnimatedMob hunter && hunter.takesIn(GroundRefuge.Plan.WATER));
	}

	private boolean known(LivingEntity other) {
		return memory == null ? other.isAlive() : memory.of(other) != null;
	}

	private Threat motion(LivingEntity other) {
		return memory == null ? EscapeRun.threat(other) : memory.of(other).forecast(mob.level().getGameTime());
	}

	private double distanceSquared(LivingEntity other) {
		return memory == null ? mob.distanceToSqr(other) : mob.position().distanceToSqr(memory.of(other).feet());
	}

	private boolean nearby(LivingEntity threat) {
		return memory == null ? threat.isAlive() && mob.distanceTo(threat) < plan.distance()
				: known(threat) && distanceSquared(threat) < plan.distance() * plan.distance();
	}

	private static boolean comesOn(Threat threat, Vec3 at) {
		Vec3 to = at.subtract(threat.x(), at.y, threat.z()).normalize();
		return to.x * threat.wayX() + to.z * threat.wayZ() > COMES_ON;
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
		after = null;
		goal = null;
		mob.showFlight(null);
		mob.getNavigation().stop();
		if (refuge != null) {
			refuge.stop();
			mob.stopMove();
		}
	}

	/**
	 * Its tree, else the best place {@link EscapeRun} finds, else a point the game gets to, with its group or for itself;
	 * with none it tries again half a second later.
	 */
	private void runAway() {
		if (afloat || mob.tickCount < noWayUntil) {
			return;
		}
		goal = tree == null ? null : tree.apply(from, danger());
		Path path = goal == null ? null : mob.getNavigation().createPath(goal, 0);
		if (path != null && path.canReach()) {
			stayLeft = stay.sample(random);
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
			return;
		}
		goal = null;
		if (escape.next(threats(), groupWay(), plan.distance(), plan.speed())) {
			ways();
			return;
		}
		// Round corners and through gaps no straight way leads: the game searches one, to a point it draws.
		path = pathWithGroup();
		if (path != null && path.canReach()) {
			run(path);
			return;
		}
		Vec3 to = wayFrom(mob, plan.distance(), danger());
		run(to == null ? null : mob.getNavigation().createPath(to.x, to.y, to.z, 1));
	}

	/** Whether a way leads away from {@code danger}, as far as a few points tell; without one it is cornered for a while. */
	boolean hasWay(Plan run, Vec3 danger) {
		cornered &= mob.tickCount < corneredUntil;
		if (cornered || !mob.onGround() && !mob.isInLiquid()) {
			// No path starts in the air, as after a blow.
			return !cornered;
		}
		if (Escape.plan(WorldTerrain.of((ServerLevel) mob.level()), escape.kind(run.distance(), false), escape.runner(),
				List.of(new Threat(danger.x, danger.y, danger.z, 0, 0, 1)), null, null, false) != null) {
			return true;
		}
		for (int i = 0; i < WAYS; i++) {
			Vec3 to = wayFrom(mob, run.distance(), danger);
			Path path = to == null ? null : mob.getNavigation().createPath(to.x, to.y, to.z, 1);
			if (path != null && path.canReach()) {
				return true;
			}
		}
		cornered = true;
		corneredUntil = mob.tickCount + CORNERED;
		return false;
	}

	/** A point on land away from {@code danger}, up to {@code distance} blocks off or nearer; null with none. */
	static @Nullable Vec3 wayFrom(AnimatedMob mob, double distance, Vec3 danger) {
		Vec3 to = null;
		// The points are random: in a pen or on an island the far ones nearly all miss, so then nearer ones.
		for (int range = (int) Math.ceil(distance); to == null && range >= NEAREST; range /= 2) {
			// The vanilla sampler reads blocks while selecting its point. Restrict the entire possible draw.
			if (mob.groundActions == null || mob.groundActions.corridor(mob.position(), mob.position(), range * 2 + 1)) {
				to = LandRandomPos.getPosAway(mob, range, CLIMB, danger);
			}
		}
		return to;
	}

	private void run(@Nullable Path path) {
		boolean blocked = path == null || !mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
		// Keeps why it flees in front, for the decision log.
		if (!blocked) {
			ways();
			return;
		}
		noWayUntil = mob.tickCount + SECOND / 2;
		if (!reason.endsWith(NO_WAY)) {
			reason += NO_WAY;
		}
	}

	private void ways() {
		if (reason.endsWith(NO_WAY)) {
			reason = reason.substring(0, reason.length() - NO_WAY.length());
		}
	}

	/** What it runs from first, then what else is after it. */
	private List<Threat> threats() {
		Vec3 danger = danger();
		Threat first = from != null && (memory == null || known(from)) ? motion(from)
				: new Threat(danger.x, danger.y, danger.z, 0, 0, 1);
		return Stream.concat(Stream.of(first), others.stream().filter(o -> o != from && known(o)).map(this::motion))
				.toList();
	}

	/** Where its group runs: a leg ahead of its middle, straight on from the danger, so that they close up as they run. */
	private @Nullable Point groupWay() {
		Vec3 middle = group == null ? null : group.get();
		if (middle == null) {
			return null;
		}
		Vec3 way = middle.subtract(danger()).horizontal().normalize();
		if (mob.position().subtract(danger()).dot(way) <= 0) {
			return null;
		}
		Vec3 ahead = middle.add(way.scale(EscapeRun.LEG));
		return new Point(ahead.x, ahead.z);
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
		if (mob.groundActions != null && !mob.groundActions.corridor(mob.position(), mob.position(),
				plan.distance() * 2 + 1)) {
			return null;
		}
		Vec3 ahead = danger().add(way.scale(2 * plan.distance())).subtract(mob.position());
		boolean restricted = GoalUtils.mobRestricted(mob, plan.distance());
		Vec3 to = null;
		for (int round = 0; to == null && round < 2; round++) {
			to = RandomPos.generateRandomPos(mob, () -> {
				BlockPos at = groundAhead(ahead, restricted);
				return at == null ? null : LandRandomPos.movePosUpOutOfSolid(mob, at);
			});
		}
		return to == null ? null : mob.getNavigation().createPath(to.x, to.y, to.z, 1);
	}

	/**
	 * A random point this way, half its flight's distance off or more, on the ground there or up to {@link #CLIMB} blocks
	 * further down; null without ground. The game's own random step misses open ground two times in three, and nine in ten
	 * along an axis, so whole rounds of it missed and one of the herd ran off by itself.
	 */
	private @Nullable BlockPos groundAhead(Vec3 ahead, boolean restricted) {
		double angle = Math.atan2(ahead.z, ahead.x) + (2 * mob.getRandom().nextDouble() - 1) * TOGETHER;
		double blocks = plan.distance() * (1 + mob.getRandom().nextDouble()) / 2;
		BlockPos step = BlockPos.containing(blocks * Math.cos(angle), 0, blocks * Math.sin(angle));
		BlockPos at = null;
		for (int down = 0; at == null && down <= CLIMB; down++) {
			at = LandRandomPos.generateRandomPosTowardDirection(mob, plan.distance(), restricted, step.below(down));
		}
		return at;
	}

	/** Where it runs from: its threat, or the place its group fled from. */
	private Vec3 danger() {
		return from != null && memory == null ? from.position() : danger;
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
