package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.TreeClimb.Place;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, the climb of one ground animal: when it starts, its way to the nearest trunk, up it and down again. It
 * owns the mob while {@link #busy}; up in its tree {@link GroundRoutine} goes on, and asks for the way {@link #down} when
 * it needs the ground, as the plan format has no word for coming down. {@link TreeClimb} moves it.
 */
public final class GroundClimb {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks within which it knows a trunk, as the ground routine's search for food and places. */
	private static final int SEARCH = 16;
	/** Walks to a trunk that may end short, and ticks it then leaves climbing be. Provisional, as the swimmer's. */
	private static final int TRIES = 6, AVOID = 30 * SECOND;
	/** Ticks about the crown between its ways along the underside of a branch, up to twice as many. Provisional. */
	private static final int UNDER = 60 * SECOND;
	/** Blocks across the crown it goes at most to see what it fled from. Provisional. */
	private static final int LOOKOUT = 4;
	/**
	 * How it keeps its trunk between it and what it climbed from: blocks across within which it does, blocks over it at
	 * which it is high enough to stop, blocks it goes on up the other side, and ticks it holds on at most before it goes on
	 * to its crown. Estimates.
	 */
	static final double NEAR = 10;
	private static final int HIGH = 4, FURTHER_UP = 2, CLINGS = 40 * SECOND;
	/** Ticks what it climbed from is far off or gone before it calms down. */
	private static final int CALMS = 4 * SECOND;
	/**
	 * In its crown: blocks the danger goes before it looks for a better place, blocks that place is further from it, and
	 * blocks across it goes for one, and for one in the next tree from what climbs after it. Estimates.
	 */
	private static final double STIRS = 2, BETTER = 2;
	private static final int ASIDE = 5, NEXT_TREE = 16;
	/** Blocks from what climbs after it at which it leaves a crown with no better place. Estimate. */
	private static final double CORNERED = 3;
	/** Times its weight up to which one that climbs too comes after it wherever it climbs. Estimate. */
	private static final double FOLLOWS = 4;
	/** Ticks with nothing to do up there after which one that does not wander about its crown comes down. Estimate. */
	private static final int IDLES = 60 * SECOND;
	/**
	 * In a hunt: blocks across from its prey within which a trunk is of the tree that is in, blocks across it looks for a
	 * place nearer to it up there and how much nearer that must be, ticks it waits where there is none, and the kilograms up
	 * to which it goes out on thin branches, about a marten's. Estimates.
	 */
	private static final int ITS_TREE = 5, NEARER_WITHIN = 6, WAITS = 3 * SECOND;
	private static final double NEARER = 1, LIGHT = 2;

	/**
	 * The plan's climb row.
	 *
	 * @param speed  blocks per second on the trunk, its {@code profile.moves.climb} gait's; from a threat it climbs in
	 *               the fastest gait there
	 * @param hurry  blocks per second on its way to the trunk from a threat, its fastest gait on the ground
	 * @param walk   the same with no threat, its wander's
	 * @param stay   how long its flee stays at the foot of a tree, its {@code to}; null for a flee that goes elsewhere
	 * @param about  its wander in the tree, in the same gait; null for one that stays where it got to
	 * @param height the most blocks over the foot of a trunk a grown one gets, and then only onto wood
	 */
	public record Plan(String name, String gait, float speed, float hurry, float walk, List<Start> starts,
			@Nullable Duration stay, @Nullable About about, int height) {
		public Plan {
			starts = List.copyOf(starts);
		}

		/** Into any crown. */
		public Plan(String name, String gait, float speed, float hurry, float walk, List<Start> starts,
				@Nullable Duration stay, @Nullable About about) {
			this(name, gait, speed, hurry, walk, starts, stay, about, TreeClimb.HIGHEST);
		}

		/** One that stays where it got to. */
		public Plan(String name, String gait, float speed, float hurry, float walk, List<Start> starts,
				@Nullable Duration stay) {
			this(name, gait, speed, hurry, walk, starts, stay, null);
		}

		/** The same for a grown one too heavy to climb higher than this. */
		public Plan upTo(int blocks) {
			return new Plan(name, gait, speed, hurry, walk, starts, stay, about, blocks);
		}

		/** The furthest threat that starts it for a young or a grown one, 0 with none. */
		public double threatWithin(boolean young) {
			return starts.stream().filter(start -> young || !start.young).mapToDouble(Start::threatWithin).filter(Double::isFinite).max().orElse(0);
		}

		/** How often it climbs for no other reason, in minutes; 0 for never. */
		public double minutes() {
			return starts.stream().mapToDouble(Start::minutes).max().orElse(0);
		}

		/** The start that holds now, null with none. */
		public @Nullable Start starts(Now now) {
			return starts.stream().filter(start -> start.holds(now)).findFirst().orElse(null);
		}
	}

	/** A wander about the crown, within {@code range} blocks across of where it got up to. */
	public record About(String name, double range) {}

	/**
	 * One of its {@code any}, on the ground; all that is set must hold.
	 *
	 * @param afterFlee    straight after its flight
	 * @param threatWithin blocks, infinite without one
	 * @param tiredAbove   below 0 without one
	 * @param minutes      its {@code now_and_then}, 0 without one
	 * @param trunkWithin  its {@code place_within} a tree in blocks, infinite without one
	 * @param young        only the young ({@code form_is})
	 * @param time         the times of day it holds at
	 */
	public record Start(boolean afterFlee, double threatWithin, double tiredAbove, double minutes, double trunkWithin,
			boolean young, Gate time) {
		/** At any time of day. */
		public Start(boolean afterFlee, double threatWithin, double tiredAbove, double minutes, double trunkWithin,
				boolean young) {
			this(afterFlee, threatWithin, tiredAbove, minutes, trunkWithin, young, Gate.ANY);
		}

		/** It climbs from danger, whatever it is doing; otherwise only when nothing else is wanted. */
		public boolean urgent() {
			return afterFlee || threatWithin < Double.POSITIVE_INFINITY;
		}

		/** Whether it holds with a trunk within {@link #trunkWithin}. */
		boolean holds(Now now) {
			return (!afterFlee || now.fled) && now.threat <= threatWithin && now.tired > tiredAbove
					&& (minutes == 0 || now.due) && (!young || now.young) && time.open(now.time)
					&& (urgent() || now.calm);
		}
	}

	/**
	 * What it knows this think, but for the trunk, as finding one scans the world.
	 *
	 * @param fled   its flight has just ended
	 * @param threat blocks to the nearest threat, infinite with none
	 * @param due    its {@code now_and_then} came up
	 * @param calm   it answers no threat, does nothing and wants no food
	 */
	public record Now(boolean fled, double threat, double tired, boolean due, boolean young, boolean calm, Phase time) {}

	private final Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	private final TreeClimb climb;
	private final @Nullable ThreatMemory memory;
	/** The foot of the trunk it is on its way to, and whether it goes there and climbs from danger. */
	private @Nullable BlockPos foot;
	private boolean urgent;
	/** What it climbs from, until that has been gone for a while. */
	private @Nullable LivingEntity danger;
	private int near;
	/** All it knows of below, that among them; those its trunk now hides stay in mind while they are about. */
	private final Set<LivingEntity> dangers = new HashSet<>();
	/** Whether it has looked for it from the crown, and where it was when it last went out of its way up there. */
	private boolean looked;
	private Vec3 stirred = Vec3.ZERO;
	/** Whether it had what climbs after it in mind then. */
	private boolean followed;
	/** Whether it found no better place from that one. */
	private boolean cornered;
	private int clingsUntil;
	/** Whether it keeps the trunk between them, as it last thought: on its way round that or holding on behind it. */
	private boolean dodging;
	private boolean down;
	/** Its next search for a way down is the one round the branches. */
	private boolean roundabout;
	/** Holding on where its way ended or it was loaded, it has not looked yet for a way on to the crown. */
	private boolean looks;
	/** On its wander about the crown, and where it got up to; null until it wanders there. */
	private boolean wanders;
	private @Nullable BlockPos home;
	/** The tick since which it has had nothing to do up there, below 0 while it has. */
	private int idleFrom = -1;
	private int nextUnder;
	private boolean fled;
	private boolean due;
	private int tries;
	private int nextStart;
	/** The prey its hunt follows up a tree, whether the hunt wants it to move this tick, and the tick it last got on. */
	private @Nullable LivingEntity quarry;
	private boolean goes;
	private int gotOn;
	private String reason = "";

	GroundClimb(Plan plan, AnimatedMob mob, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
		memory = mob.groundActions == null ? null : mob.groundActions.observations;
		climb = new TreeClimb(mob, plan.speed(), plan.height());
		climb.resume();
		looks = climb.holding();
	}

	/** On its way to a trunk, up or down one. */
	boolean busy() {
		return foot != null || climb.moving() || clings();
	}

	boolean escaping() {
		return urgent;
	}

	boolean onTree() {
		return climb.holding() || climb.moving();
	}

	@Nullable BlockPos landing() {
		return climb.landing();
	}

	boolean airborne() {
		return climb.airborne();
	}

	/** Still on the bark, with the trunk between it and what it climbed from. */
	private boolean clings() {
		return danger != null && mob.tickCount < clingsUntil && climb.onBark();
	}

	/** Hiding behind the trunk is why it cannot see the danger. Keep only the last sight until that refuge ends. */
	int remember() {
		return clings() ? CLINGS : ThreatMemory.REMEMBER;
	}

	boolean inTree() {
		return climb.inTree();
	}

	/** The behaviour it plays while it is {@link #busy}. */
	String name() {
		return wanders && climb.moving() ? plan.about().name() : plan.name();
	}

	/** Whether it keeps its body along the branch it stands on. */
	boolean footed() {
		return climb.footed();
	}

	/** The same as {@link TreeClimb#faces}. */
	boolean faces(float off) {
		return climb.faces(off);
	}

	/** Whether an animal with its feet here is in the {@code tree} zone. */
	boolean inTree(BlockPos feet) {
		return climb.inTree(feet);
	}

	String reason() {
		return reason;
	}

	String gait() {
		if (climb.moving()) {
			return climb.gait(urgent ? mob.movingRig().gaitFor(mob.topClimbSpeed()).name() : plan.gait());
		}
		var gait = mob.isMoving() || !mob.getNavigation().isDone() ? mob.rig().gaitFor(urgent ? plan.hurry() : plan.walk())
				: null;
		return gait == null ? "stand" : gait.name();
	}

	/** Its {@code now_and_then} comes up, for a repeatable observation. */
	void due() {
		due = true;
	}

	/** Its flight has just ended: a climb may start straight after it. */
	void fled() {
		fled = true;
	}

	// --- After prey ------------------------------------------------------------------------------------------

	/** What its hunt follows up a tree, null with none. Until {@link #leaves} the hunt decides where it climbs. */
	@Nullable LivingEntity quarry() {
		return quarry;
	}

	/** Whether its hunt has it off the ground. */
	boolean huntsUpThere() {
		return quarry != null && (climb.holding() || TreeClimb.up(mob));
	}

	/**
	 * Each tick that its hunt runs after this prey, which is up a tree: to a trunk of that, up it and as near as the wood
	 * carries it. False where it has got no nearer for a while.
	 */
	boolean after(LivingEntity prey) {
		if (quarry != prey) {
			quarry = prey;
			foot = null;
			gotOn = mob.tickCount;
		}
		goes = true;
		if (climb.moving()) {
			gotOn = mob.tickCount;
			return true;
		}
		if (!mob.thinks()) {
			return true;
		}
		if (huntsUpThere()) {
			List<Place> way = nearer(prey);
			if (way != null) {
				go(way, false, "after its prey up there");
				hurry(true);
				return true;
			}
			return climb.searching() || mob.tickCount - gotOn <= WAITS;
		}
		if (foot == null || across(Vec3.atBottomCenterOf(foot), prey.position()) > ITS_TREE) {
			foot = mob.tickCount < nextStart ? null
					: climb.foot(prey.blockPosition().atY(mob.getBlockY()), ITS_TREE, null);
			tries = 0;
			home = null;
			hurry(true);
			reason = "up a tree after its prey";
		}
		return foot != null;
	}

	/** Each tick of such a hunt, before that decides: on along its way, and only holding on while it strikes. False once it fell. */
	boolean hunts() {
		boolean on = goes;
		goes = false;
		if (!climb.tick(on)) {
			reason = "lost its hold";
			quarry = null;
			foot = null;
			return false;
		}
		if (on && foot != null) {
			approach(false);
		}
		return true;
	}

	/** Its hunt up there is over: down again. */
	void leaves() {
		boolean up = huntsUpThere();
		quarry = null;
		foot = null;
		if (up) {
			down("down from its hunt");
		}
	}

	/** To the place up there that is nearest to its prey, null with none nearer than its own. A heavy one keeps to the thick wood. */
	private @Nullable List<Place> nearer(LivingEntity prey) {
		if (climb.holding()) {
			// A branch over it ended its climb.
			List<Place> on = looks ? climb.toFloor() : null;
			looks &= climb.searching();
			return on == null || on.isEmpty() ? null : on;
		}
		BlockPos feet = climb.feet();
		var places = GroundRoutine.mass(mob) <= LIGHT ? climb.crown(feet, NEARER_WITHIN) : climb.thickWood(feet, NEARER_WITHIN);
		return places.entrySet().stream()
				.min(Comparator.comparingDouble(place -> Vec3.atBottomCenterOf(place.getKey()).distanceTo(prey.position())))
				.filter(place -> Vec3.atBottomCenterOf(place.getKey()).distanceTo(prey.position())
						<= mob.distanceTo(prey) - NEARER)
				.map(Map.Entry::getValue).orElse(null);
	}

	/** Lets go: on a trunk it falls. */
	void stop() {
		if (memory != null) {
			dangers.clear();
			danger = null;
			hurry(false);
		}
		foot = null;
		quarry = null;
		dodging = false;
		climb.stop();
	}

	/** Where to flee to: the foot of the nearest trunk it is nearer to than the danger, null with none or no use in it. */
	@Nullable BlockPos refuge(@Nullable LivingEntity from, Vec3 danger) {
		return from != null && follows(from) ? null : climb.foot(SEARCH, danger);
	}

	/**
	 * Every tick, before anything else is chosen. True while it owns the mob.
	 *
	 * @param threat the nearest threat sensed, null with none
	 * @param calm   as {@link Now#calm}
	 * @param time   as it is there now
	 */
	boolean tick(@Nullable LivingEntity threat, double tired, boolean calm, Phase time) {
		boolean think = mob.thinks();
		if (memory != null && threat != null && memory.of(threat) == null) {
			threat = null;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY
				: memory == null ? mob.distanceTo(threat) : mob.position().distanceTo(lastPosition(threat));
		if (!climb.tick()) {
			reason = "lost its hold";
			looks = false;
			dodging = false;
			return false;
		}
		heed(threat);
		// The eyes can meet for just a tick as the two round opposite corners of the same log.
		if (memory != null && danger != null && (climb.holding() || think && climb.inTree())) {
			watchPursuit(danger);
		}
		if (memory != null && climb.airborne()) {
			return true;
		}
		if (think) {
			dodging = !down && dodges();
		}
		if (dodging) {
			return true;
		}
		// Once for each place it stops at, as a branch over it or a load ends its climb on the trunk.
		if (looks && climb.holding() && !climb.moving()) {
			if (climb.searching() && !think) {
				return true;
			}
			List<Place> top = climb.toFloor();
			looks = climb.searching();
			if (looks) {
				return true;
			}
			if (top != null && !top.isEmpty()) {
				go(top, false, "on to its crown");
				return true;
			}
		}
		if (climb.moving()) {
			if (think && distance <= plan.threatWithin(mob.isYoung())) {
				List<Place> up = down && !climbsAfter(threat) ? climb.up(mob.blockPosition()) : null;
				if (up != null) {
					flees(threat);
					go(up, false, "a threat below, up again");
				}
				hurry(!down);
			}
			return true;
		}
		if (foot != null) {
			return approach(threat != null);
		}
		if (danger != null && climb.inTree() && !climb.holding()) {
			if (!looked && !climbsAfter(danger)) {
				looked = true;
				stirred = lastPosition(danger);
				List<Place> lookout = lookout(danger);
				if (lookout != null) {
					go(lookout, false, "to where it sees the danger");
					return true;
				}
			}
			if (think && stirs() || climbsAfter(danger)) {
				// Hungry or tired, it does nothing else with that one up there too.
				return true;
			}
		}
		if (!think && !fled || climb.inTree()) {
			fled &= !climb.inTree();
			// Hungry or not: the ground routine waits for it to land first.
			// Behind its trunk it does not see what is still there.
			if (climb.holding() && think && threat == null && danger == null) {
				nextStart = mob.tickCount + AVOID;
				down("nowhere to stand up there");
			}
			return climb.moving();
		}
		due |= think && calm && plan.minutes() > 0 && random.nextDouble() < THINK / (plan.minutes() * 60 * SECOND);
		boolean after = fled;
		fled = false;
		if (mob.tickCount < nextStart || !mob.onGround() || mob.isInWater()) {
			return false;
		}
		return start(new Now(after, distance, tired, due, mob.isYoung(), calm, time), threat);
	}

	/** All that threatens it and that it sees now. */
	void sees(List<LivingEntity> threats) {
		dangers.addAll(threats);
	}

	/** Keeps in mind what it climbs or climbed from, until that is dead or has been far off for a while. */
	private void heed(@Nullable LivingEntity threat) {
		if (memory != null && danger != null && memory.of(danger) == null) {
			danger = null;
			hurry(false);
		}
		if (threat != null && (climb.moving() || climb.inTree()) && threat != danger) {
			if (danger != null && mob.tickCount - near <= 1) {
				// Another of those about it is the nearest now: no new flight.
				danger = threat;
			} else {
				flees(threat);
			}
		}
		if (danger == null) {
			dangers.clear();
			return;
		}
		dangers.add(danger);
		dangers.removeIf(other -> !about(other) && other != danger);
		if (about(danger) || foot != null || climb.moving()) {
			// It gets where it is going first.
			near = mob.tickCount;
		} else if (mob.tickCount - near > CALMS) {
			danger = null;
			hurry(false);
		}
	}

	/** A known hunter may have stopped rushing to take the trunk. Check for it again when the tree clears the view. */
	private void watchPursuit(LivingEntity other) {
		var sight = memory.of(other);
		long now = mob.level().getGameTime();
		if (sight == null || sight.when() == now || !(other instanceof AnimatedMob hunter) || !hunter.climbsTrees()
				|| !other.isAlive() || mob.distanceTo(other) > GroundRoutine.seenFrom(other, mob, NEAR, false)
				|| !DefenceWay.sees(mob, other) || !mob.groundActions.corridor(other.position(), other.position(), 1)) {
			return;
		}
		boolean climbing = climbing(other);
		if (climbing || sight.climbing()) {
			memory.saw(other, now, climbing);
		}
	}

	/** Its feet can still report ground contact on the first visible step up a log. */
	static boolean climbing(LivingEntity other) {
		return other instanceof AnimatedMob hunter && hunter.isNoGravity() && hunter.surface() != null
				|| other.onClimbable() || TreeClimb.up(other);
	}

	private Vec3 lastPosition(LivingEntity other) {
		return memory == null ? other.position() : memory.of(other).feet();
	}

	private boolean about(LivingEntity other) {
		boolean known = memory == null ? other.isAlive() && other.level() == mob.level() : memory.of(other) != null;
		return known && across(lastPosition(other), mob.position()) <= Math.max(NEAR, plan.threatWithin(mob.isYoung()));
	}

	private void flees(@Nullable LivingEntity threat) {
		danger = threat;
		near = mob.tickCount;
		looked = false;
		clingsUntil = mob.tickCount + CLINGS;
	}

	/**
	 * On the bark: round the trunk to where none of the dangers sees it and on up, again each time one walks round, and high
	 * enough there it holds on; with no such side, as between two of them, on up. True while it does; false for one on its
	 * way up and one that climbs on to its crown.
	 */
	private boolean dodges() {
		if (!clings() || dangers.stream().anyMatch(this::climbsAfter)) {
			return false;
		}
		LivingEntity from = danger;
		List<LivingEntity> close = dangers.stream().filter(other -> across(lastPosition(other), mob.position()) <= NEAR).toList();
		List<Place> way = close.isEmpty() ? List.of()
				: climb.aside(at -> close.stream().noneMatch(other -> sees(at, other)), FURTHER_UP);
		if (way != null && !way.isEmpty()) {
			go(way, false, "round the trunk from it");
			hurry(true);
			return true;
		}
		if (mob.getY() - lastPosition(from).y >= HIGH) {
			if (climb.moving() && way != null) {
				go(List.of(), false, "behind its trunk");
			}
			return way != null || climb.moving();
		}
		List<Place> up = climb.moving() ? null : climb.up(mob.blockPosition());
		if (up != null) {
			go(up, false, "on up its trunk");
			hurry(true);
		}
		return climb.moving();
	}

	/** In its crown: to a place further from the danger as that goes round below, or into the next tree as it climbs up. */
	private boolean stirs() {
		Vec3 at = lastPosition(danger);
		boolean chased = climbsAfter(danger);
		if (cornered) {
			// At the end of its branches with a hunter that they carry too: down and away.
			cornered = false;
			return chased && at.distanceTo(mob.position()) <= CORNERED && down("down from what climbs after it");
		}
		if (chased ? followed && at.distanceTo(stirred) < STIRS : across(at, stirred) < STIRS || across(at, mob.position()) > ASIDE) {
			followed &= chased;
			return false;
		}
		followed = chased;
		stirred = at;
		double now = across(at, mob.position());
		if (chased && now > NEAR) {
			return false;
		}
		Map.Entry<BlockPos, List<Place>> best = climb.crown(climb.feet(), chased ? NEXT_TREE : ASIDE).entrySet().stream()
				.max(Comparator.comparingDouble(place -> across(at, Vec3.atBottomCenterOf(place.getKey())))).orElse(null);
		if (best == null || across(at, Vec3.atBottomCenterOf(best.getKey())) < now + BETTER) {
			cornered = chased;
			followed = false;
			return false;
		}
		go(best.getValue(), false, chased ? "through the branches from what climbs after it" : "to the far side of its crown");
		hurry(true);
		return true;
	}

	/** Whether it is no safer from that one up a tree: a climber too, and not so much heavier that thin branches stop it. */
	private boolean follows(LivingEntity threat) {
		return threat instanceof AnimatedMob other && other.climbsTrees()
				&& GroundRoutine.mass(threat) <= FOLLOWS * GroundRoutine.mass(mob);
	}

	/** Whether what it climbed from is still close and climbs trees too: it does not come down past that one, hungry or not. */
	boolean besieged() {
		return danger instanceof AnimatedMob other && other.climbsTrees()
				&& (memory == null || memory.of(other) != null) && across(lastPosition(other), mob.position()) <= NEAR;
	}

	private boolean climbsAfter(LivingEntity other) {
		return across(lastPosition(other), mob.position()) <= NEAR
				&& (memory == null ? other.onClimbable() || TreeClimb.up(other) : memory.of(other).climbing());
	}

	private static double across(Vec3 a, Vec3 b) {
		return a.subtract(b).horizontalDistance();
	}

	/** About to rest where it is: up a tree first, if it climbs one when this tired, or then now and then, and finds one. */
	boolean beforeRest(double tired, Phase time) {
		return !climb.inTree() && mob.tickCount >= nextStart
				&& start(new Now(false, Double.POSITIVE_INFINITY, tired, due, mob.isYoung(), true, time), null);
	}

	/** Off to a trunk if one of its starts holds. */
	private boolean start(Now now, @Nullable LivingEntity threat) {
		Start start = plan.starts(now);
		if (start == null || start.urgent() && threat != null && follows(threat)) {
			return false;
		}
		BlockPos trunk = climb.foot(Math.min(SEARCH, start.trunkWithin()), start.urgent() && threat != null ? lastPosition(threat) : null);
		if (trunk == null) {
			if (!start.urgent()) {
				nextStart = mob.tickCount + AVOID;
			}
			return false;
		}
		foot = trunk;
		home = null;
		hurry(start.urgent());
		flees(urgent ? threat : null);
		due = false;
		tries = 0;
		reason = start.afterFlee() ? "up the tree it fled to" : urgent ? "up a tree from a threat"
				: start.minutes() > 0 ? "up a tree now and then" : "tired, up a tree";
		return true;
	}

	/** To the foot of its trunk, once out of its action, and up it. */
	private boolean approach(boolean threatened) {
		BlockPos to = foot;
		List<Place> up = climb.up(to);
		if (up == null || threatened && !urgent || tries > TRIES) {
			return giveUp();
		}
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
			return true;
		}
		if (!mob.onGround() && !mob.isInWater()) {
			// Still in its leap at the prey it now follows: in the air it finds no way.
			return true;
		}
		if (mob.blockPosition().equals(to)) {
			foot = null;
			go(up, false, reason);
			return true;
		}
		if (mob.isMoving() || !mob.getNavigation().isDone()) {
			return true;
		}
		float speed = urgent ? plan.hurry() : plan.walk();
		Path path = mob.getNavigation().createPath(to, 0);
		tries++;
		if (path == null || !path.canReach()) {
			return giveUp();
		}
		// A walk ends a little short of its last block, so from the block before it steps straight on.
		if (path.getNodeCount() <= 2) {
			mob.move(Vec3.atBottomCenterOf(to), speed);
		} else {
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		}
		return true;
	}

	/** The way to the nearest place of the crown from where it sees that one, null where it does already or cannot. */
	private @Nullable List<Place> lookout(LivingEntity danger) {
		if (memory != null ? sees(mob.position(), danger)
				: !danger.isAlive() || danger.level() != mob.level() || mob.hasLineOfSight(danger)) {
			return null;
		}
		return climb.crown(climb.feet(), LOOKOUT).entrySet().stream()
				.filter(place -> sees(Vec3.atBottomCenterOf(place.getKey()), danger)).map(Map.Entry::getValue).findFirst().orElse(null);
	}

	private boolean sees(Vec3 feet, LivingEntity other) {
		Vec3 eye = feet.add(0, mob.getEyeHeight(), 0);
		if (memory != null) {
			return DefenceWay.visible((ServerLevel) mob.level(), new ClipContext(eye, memory.of(other).eye(),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
		}
		return mob.level().clip(new ClipContext(eye, other.getEyePosition(), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS;
	}

	private boolean giveUp() {
		reason = "gave up its climb";
		foot = null;
		nextStart = mob.tickCount + AVOID;
		mob.getNavigation().stop();
		mob.stopMove();
		return false;
	}

	/**
	 * Idle up there: on to another place of the crown, if its plan wanders there and it can get to one. Now and then that is
	 * one under a branch, from where it climbs on to the crown at once. One that does not wander there comes down after a while.
	 */
	void about() {
		if (plan.about() == null) {
			if (idleFrom < 0) {
				idleFrom = mob.tickCount;
			} else if (danger == null && mob.tickCount - idleFrom > IDLES) {
				idleFrom = mob.tickCount;
				down("nothing to do up there, down its tree");
			}
			return;
		}
		if (home == null) {
			home = climb.feet();
			nextUnder = mob.tickCount + UNDER + random.nextInt(UNDER);
		}
		List<List<Place>> ways = List.of();
		if (mob.tickCount >= nextUnder) {
			ways = climb.toBranches(home, plan.about().range());
			if (climb.searching()) {
				return;
			}
			nextUnder = mob.tickCount + UNDER + random.nextInt(UNDER);
		}
		if (ways.isEmpty()) {
			ways = List.copyOf(climb.crown(home, plan.about().range()).values());
		}
		if (!ways.isEmpty()) {
			go(ways.get(random.nextInt(ways.size())), false, "about the branches");
			wanders = true;
			hurry(false);
		}
	}

	/** Whether it has not found out yet where to go, and is to be asked again at its next think. */
	boolean searching() {
		return climb.searching();
	}

	/** Starts down the nearest trunk, or round the branches over its foot; false with no way down. */
	boolean down(String why) {
		List<Place> way = roundabout ? null : climb.down(SEARCH);
		// In a wide crown the first search takes all it may read in a tick: the other one has the next try to itself.
		roundabout = way == null && !roundabout && climb.spent();
		if (way == null && !roundabout) {
			way = climb.toGround();
		}
		if (way != null) {
			go(way, true, why);
			hurry(false);
		}
		return way != null;
	}

	/** Climbs at its fastest from danger, else at its ease. */
	private void hurry(boolean urgent) {
		this.urgent = urgent;
		climb.pace(urgent ? mob.topClimbSpeed() : plan.speed());
	}

	private void go(List<Place> way, boolean down, String why) {
		idleFrom = -1;
		this.down = down;
		wanders = false;
		looks = true;
		reason = why;
		climb.go(way);
	}
}
