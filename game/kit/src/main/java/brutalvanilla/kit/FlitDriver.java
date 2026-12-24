package brutalvanilla.kit;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlitRoutine.Choice;
import brutalvanilla.kit.FlitRoutine.Decision;
import brutalvanilla.kit.FlitRoutine.Now;
import brutalvanilla.kit.FlitRoutine.Where;
import brutalvanilla.kit.GroundTime.Gate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal that lives on the wing (#449): tells its {@link FlitRoutine} where it is, its drives and
 * whether its rest's time of day holds, and carries out the choice. In the air it has no gravity and flies from point to
 * point, idle and feeding alike; its hunger falls evenly while it hawks insects. At its roost it hangs without gravity,
 * its body just below the ceiling if there is one, and lets go into flight.
 *
 * <p>It flies on its {@link Wings}, no pathfinder, and never straight on for long: every moment it jinks to a side, up or
 * down on the way to its point ({@link #jink}). A point it stops coming nearer to is dropped for another. The last
 * stretch to its roost, where it folds up under the ceiling, it is led straight along. Blocked on its way to
 * its roost, by its ceiling for one, it hovers while it looks for a way round by a few straight legs between points
 * about the roost; a roost it still cannot get to is left alone for a while. Its roost is given; finding one is
 * deferred, as {@link FlitRoutine} says with the rest. It keeps it over a save and load; one that is
 * gone by then gives way to another marked round it. On the ground in water it takes off at once.
 * A hit wakes it, and it does not rest again until it has recovered ({@link HitRecovery}). A threat is answered by
 * {@link FlightThreats}, over whatever it was doing. A young one flits and feeds about its parent ({@link AirFollow}).
 */
public final class FlitDriver implements AnimalRoutine {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks from a point in the air, and from its roost, that count as there. */
	private static final double NEAR = 1, AT_ROOST = 0.1;
	/** Blocks from a point in the air at which it has passed it: on its wings it hits none exactly. */
	private static final double PASSES = 2;
	/** Blocks from its roost at which it leaves its wings for the straight way in. */
	private static final double DOCKS = 2.5;
	/**
	 * Blocks from its roost within which it aims at the roost itself, no longer jinking: too near to turn in, its wings
	 * then carry it past and round again, where an aim ahead of it would keep it circling about the roost.
	 */
	private static final double LINES_UP = 8;
	/** Ticks between two jinks, from and up to; how far off its way one leads, in degrees, and up or down (estimates). */
	private static final int JINKS_FROM = 5, JINKS_TO = 13;
	private static final double JINKS_ASIDE = 65, JINKS_UP = 0.3;
	/** The steepest way it aims up or down, as a slope: up a steeper one it would wind in even circles. */
	private static final double STEEPEST = 0.35;
	/** Blocks above the ground under which it jinks up only. */
	private static final double LOW = 2;
	/** Blocks from its point within which its jinks get smaller. */
	private static final double SETTLES = 4;
	/** Seconds of its way ahead that it aims at: a point inside its turning circle it could not turn to. */
	private static final double AHEAD = 2.5;
	/** The most it moves a tick as it draws up to its ceiling, in blocks. */
	private static final double SETTLE = 0.06;
	/**
	 * A flight that has not come {@code HEADWAY} blocks nearer in {@code STALL} ticks is blocked; a roost it could not
	 * get to is left alone for {@code AVOID} ticks. shortcut: provisional lab numbers, as {@link FlightDriver}'s.
	 */
	private static final int STALL = 2 * SECOND, AVOID = 60 * SECOND;
	private static final double HEADWAY = 0.1;
	/** As {@code STALL}, on its wings to its roost: it may first have to turn about, and once past it come round again. */
	private static final int COMES_ROUND = 6 * SECOND;
	/**
	 * With no way in from where it is, it flits on and tries again after {@code RETRY} ticks from somewhere else, and
	 * only after {@code TRIES} at the roost in a row leaves it alone. Blocked further than {@code FAR} blocks from it,
	 * what lies between is not at the roost, and that does not count.
	 */
	private static final double FAR = 12;
	private static final int RETRY = 8 * SECOND, TRIES = 4;
	/** The most ticks it hovers over its search for a way round on all but the last of those tries. */
	private static final int HOVERS = SECOND;
	/** Ticks between two looks whether the way to its roost is free, as it lines up with it. */
	private static final int LOOKS = 5;
	/** Blocks beside, and above or below, its roost of the points a way round may go by. Provisional lab numbers. */
	private static final int[] BESIDE = {-4, -2, 0, 2, 4}, UPWARD = {-2, -1, 0, 2, 4};
	/**
	 * The most legs of a way round, and the quarter-block steps of its straight lines after which the search for one
	 * waits for the next tick (only the line under way goes over), so a walled-in roost costs about two milliseconds on
	 * each of some ticks, not all in one. Provisional lab numbers.
	 */
	private static final int MOST_LEGS = 3, STEPS_A_TICK = 1000;

	/**
	 * What such a plan compiles to ({@code tools/flit_plan.py}): everything the driver takes but the animal, its roost's
	 * block and the seed.
	 *
	 * @param rest the time of day at which it rests untired
	 * @param fly  blocks per second in the air, its {@code profile.moves.fly} gait's
	 * @param young its young's size and how they follow, null for young as big as the grown that follow nobody
	 */
	public record Plan(FlitRoutine routine, Gate rest, FlightDriver.Gait fly, FlightThreats.@Nullable Plan threats,
			@Nullable FlitGround ground, GroundPlan.@Nullable Young young) {
		/** With no threat responses. */
		public Plan(FlitRoutine routine, Gate rest, FlightDriver.Gait fly) {
			this(routine, rest, fly, null);
		}

		/** With nothing of its own on the ground. */
		public Plan(FlitRoutine routine, Gate rest, FlightDriver.Gait fly, FlightThreats.@Nullable Plan threats) {
			this(routine, rest, fly, threats, null);
		}

		/** Whose young are as big as the grown. */
		public Plan(FlitRoutine routine, Gate rest, FlightDriver.Gait fly, FlightThreats.@Nullable Plan threats,
				@Nullable FlitGround ground) {
			this(routine, rest, fly, threats, ground, null);
		}
	}

	private final FlitRoutine routine;
	private final Gate rest;
	private final FlightDriver.Gait fly;
	private final AnimatedMob mob;
	private BlockPos home;
	/** Whether its rest place is marked at a block. */
	private final Predicate<BlockPos> marked;
	/** After a load, what it takes if its saved home, once that is loaded, turns out gone; null when settled. */
	private @Nullable BlockPos found;
	private final Random random;
	private final HitRecovery recovery;
	private final Glance glance;
	private final @Nullable FlightThreats threats;
	private final @Nullable FlitGround ground;
	private final @Nullable AirFollow follow;
	/** Where its crawl set out. */
	private Vec3 crawlFrom = Vec3.ZERO;
	private double hunger;
	private double tired;
	private final NeedClock clock = new NeedClock();
	/** Null until its first tick finds it at its roost or not. */
	private @Nullable Where where;
	private @Nullable Choice current;
	private @Nullable String behaviour;
	private @Nullable Vec3 target;
	/** The legs of a way round to its roost that follow {@link #target}. */
	private final Deque<Vec3> legs = new ArrayDeque<>();
	/** It looked for a way round on this flight to its roost, so blocked again it gives the roost up. */
	private boolean wentRound;
	/** The search for a way round under way, null without one. */
	private @Nullable Search search;
	/** The quarter-block steps {@link #clear} has tried. */
	private int swept;
	/** The least distance to its target so far, and the ticks since it last came nearer. */
	private double best;
	private int stalled;
	/** The jink under way: radians to a side, its slope, and the ticks left of it. */
	private double jinkAside;
	private double jinkUp;
	private int jinkLeft;
	private int avoidLeft;
	/** Its tries at the roost in a row that found no way in. */
	private int failed;
	private int hawkLeft;
	/** How much its hunger falls each tick of this bout, which outweighs how it grows. */
	private double hawkFeeds;
	private int holdLeft;
	private boolean airborneDue;
	private int nextChoice;
	private String reason = "settling";

	/** @param home the block it hangs in at its plan's rest place */
	public FlitDriver(Plan plan, AnimatedMob mob, BlockPos home, long seed) {
		this(plan, mob, home, pos -> false, seed);
	}

	/** @param marked whether its plan's rest place is marked at a block */
	public FlitDriver(Plan plan, AnimatedMob mob, BlockPos home, Predicate<BlockPos> marked, long seed) {
		routine = plan.routine;
		rest = plan.rest;
		fly = plan.fly;
		ground = plan.ground;
		this.mob = mob;
		follow = AirFollow.of(plan.young, mob);
		this.home = home;
		this.marked = marked;
		random = new Random(seed);
		recovery = new HitRecovery(mob, routine.rest().recovery());
		glance = new Glance(mob);
		threats = plan.threats == null ? null : new FlightThreats(plan.threats, mob, recovery, random);
		hunger = random.nextDouble();
		tired = random.nextDouble();
	}

	@Override
	public void rates(NeedRates rates) {
		clock.rates(rates);
	}

	public Needs needs() {
		return new Needs(hunger, tired, 0, null, GlobalPos.of(mob.level().dimension(), home));
	}

	/** Takes up saved drives and its roost, unless it came from another dimension. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
		GlobalPos saved = needs.roost();
		if (saved != null && saved.dimension().equals(mob.level().dimension()) && !saved.pos().equals(home)) {
			found = home;
			home = saved.pos();
		}
	}

	/** Set the drives for a repeatable observation. */
	public void drives(double hunger, double tired) {
		this.hunger = hunger;
		this.tired = tired;
		nextChoice = 0;
	}

	/** As above: it has no pastime. */
	@Override
	public void drives(double hunger, double tired, boolean pastimeDue) {
		drives(hunger, tired);
	}

	public String behaviour() {
		if (threats != null && threats.active()) {
			return threats.behaviour();
		}
		if (current == Choice.FLIT && following()) {
			return follow.rule().name();
		}
		return behaviour == null ? "idle" : behaviour;
	}

	public String reason() {
		return threats != null && threats.active() ? threats.reason() : reason;
	}

	public Where where() {
		return where == null ? Where.GROUND : where;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (where == Where.AIR) {
			return fly.name();
		}
		if (current != Choice.CRAWL || !mob.isMoving()) {
			return "stand";
		}
		Clip gait = mob.rig().gaitFor(ground.crawl().speed());
		return gait == null ? "stand" : gait.name();
	}

	/** Lets it go: in the air or at its roost it falls. */
	public void stop() {
		where = Where.GROUND;
		mob.wings().stop();
		choose(null, null);
		mob.setNoGravity(false);
		mob.cut();
		if (threats != null) {
			threats.stop();
		}
	}

	/** A signal from a neighbour. */
	public void hear(String signal, Entity from) {
		if (threats != null) {
			threats.hear(signal, from);
		}
		if ((threats == null || !threats.active()) && current != Choice.REST) {
			glance.hear(signal, from, false);
		}
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it
	 */
	public void tick(long dayTime) {
		hunger = clock.hunger(hunger);
		tired = clock.tired(tired, current == Choice.REST && mob.isHeld(), holdLeft);
		avoidLeft = Math.max(0, avoidLeft - 1);
		recovery.tick();
		if (found != null && mob.level().isLoaded(home)) {
			// Neither marked: where it started stays its home, not a block in the air it was loaded in.
			if (!marked.test(home) && marked.test(found)) {
				home = found;
			}
			found = null;
		}
		if (where == null) {
			// Under a ceiling half a block higher, one in its home's block is further than NEAR from its roost.
			boolean atRoost = roost().distanceTo(mob.position()) <= NEAR || mob.blockPosition().equals(home);
			// One saved in the air, without gravity, flies on.
			where = atRoost ? Where.ROOST : mob.isNoGravity() ? Where.AIR : Where.GROUND;
			mob.setNoGravity(where != Where.GROUND);
		}
		glance.tick();
		if (where == Where.ROOST) {
			settle();
		}
		if (current == Choice.REST) {
			if (mob.action() != null) {
				hang(dayTime, threats == null ? null : threats.asleep());
				return;
			}
			// The clip ends as it began, in flight.
			reason = "let go of its " + routine.rest().at();
			where = Where.AIR;
			choose(null, null);
		}
		if (threats != null && threats.tick()) {
			glance.stop();
			choose(null, null);
			where = threats.aloft() ? Where.AIR : Where.GROUND;
			if (where == Where.AIR || !mob.isInWater()) {
				return;
			}
			// It would drown watching: up first.
		}
		// Only now: fleeing flies it too, and two steps in a tick stop each other.
		if (where == Where.AIR) {
			flyOn();
		}
		if (mob.action() != null || --nextChoice > 0 || current == Choice.TAKE_OFF
				|| current == Choice.COME_DOWN) {
			return;
		}
		nextChoice = THINK;
		airborneDue |= where == Where.GROUND && mob.onGround()
				&& random.nextDouble() < THINK / (routine.airborne().minutes() * 60 * SECOND);
		// It cannot swim.
		airborneDue |= where == Where.GROUND && mob.isInWater();
		boolean follows = follow != null && follow.goes();
		// Left behind on the ground, it goes up now.
		airborneDue |= follows && where == Where.GROUND && mob.onGround();
		Decision decision = decide(dayTime);
		if (current == Choice.HAWK && decision.choice() == Choice.FLIT) {
			// Its hunger_above starts a bout of feeding; its time ends it, or its rest.
			return;
		}
		String noRest = recovery.noRest();
		reason = noRest == null ? decision.reason() : decision.reason() + "; " + noRest;
		if (follows && decision.choice() == Choice.FLIT) {
			reason = follow.reason();
		}
		if (decision.choice() == current) {
			if (current == Choice.CRAWL && !mob.isMoving()) {
				crawl();
			}
			return;
		}
		choose(decision.choice(), decision.behaviour());
		if (where == Where.ROOST && current != Choice.REST) {
			// It lets go into flight.
			where = Where.AIR;
		}
		if (current == null) {
			return;
		}
		switch (current) {
			case FLIT -> nextPoint();
			case HAWK -> {
				hawkLeft = routine.hawk().time().sample(random);
				hawkFeeds = hunger / hawkLeft + clock.hungerPerTick();
				nextPoint();
			}
			case TO_ROOST -> aim(roost());
			case COME_DOWN -> {
				double[] to = around(mob.position(), ground.comeDown().low(), ground.comeDown().high());
				aim(aboveGround(new double[] {to[0], 0, to[1]}));
			}
			case CRAWL -> {
				crawlFrom = mob.position();
				crawl();
			}
			case REST -> {
				holdLeft = routine.rest().action().hold().sample(random);
				mob.start(routine.rest().action().clip());
				recovery.liesDown();
			}
			case TAKE_OFF -> {
				airborneDue = false;
				where = Where.AIR;
				if (mob.isInWater()) {
					mob.setNoGravity(true);
				}
				mob.wings().takeOff();
				aim(aboveGround(tired > routine.rest().tiredAbove()
						? routine.homewardTarget(random, mob.getX(), mob.getZ(), home.getX() + 0.5, home.getZ() + 0.5)
						: routine.airborneTarget(random, mob.getX(), mob.getZ())));
			}
		}
	}

	private Decision decide(long dayTime) {
		// Recovering from a hit it is as if it were neither tired nor its time to rest.
		boolean may = recovery.noRest() == null && (threats == null || !threats.tooAfraid());
		Decision decision = routine.choose(new Now(where, hunger, may ? tired : 0, may && rest.openAt(dayTime),
				avoidLeft == 0, airborneDue));
		return ground == null ? decision
				: ground.choose(decision, where, may ? tired : 0, roost().distanceTo(mob.position()));
	}

	private void choose(@Nullable Choice choice, @Nullable String name) {
		mob.stopMove();
		current = choice;
		behaviour = name;
		target = null;
		legs.clear();
		search = null;
		wentRound = false;
		nextChoice = choice == null ? 0 : THINK;
	}

	/** Hanging: ended when its routine chooses otherwise, or at the end of its hold. */
	/** @param near why something near gets it up, as a hit does */
	private void hang(long dayTime, @Nullable String near) {
		boolean hurry = routine.rest().hurry();
		if (mob.isHeld() || hurry) {
			String woken = recovery.woken();
			// Once: what has begun to get up is not told again.
			if (woken == null && (mob.isHeld() || mob.phase() == Phase.IN)) {
				woken = near;
			}
			if (woken != null) {
				reason = woken;
				if (hurry) {
					mob.hurry(MobAnimation.DEFAULT_HURRY);
				} else {
					mob.release();
				}
				return;
			}
		}
		if (!mob.isHeld()) {
			return;
		}
		if (mob.thinks()) {
			Decision decision = decide(dayTime);
			if (decision.choice() != Choice.REST) {
				reason = "rest ended: " + decision.reason();
				mob.release();
				return;
			}
		}
		if (--holdLeft <= 0) {
			tired = 0;
			// Its time of day keeps it hanging: it sleeps on.
			holdLeft = routine.rest().action().hold().sample(random);
			if (decide(dayTime).choice() != Choice.REST) {
				reason = "rested";
				mob.release();
			}
		}
	}

	/** In the air, each tick: on to its point, and to the next one on arrival or when blocked. */
	private void flyOn() {
		mob.resetFallDistance();
		if (current == Choice.HAWK) {
			hunger = Math.max(0, hunger - hawkFeeds);
			if (--hawkLeft <= 0) {
				choose(null, null);
			}
		}
		if (follow != null && !follow.going()) {
			// Every tick, not only as it thinks: in a second it is far off.
			follow.goes();
		}
		if (following()) {
			if (current == Choice.TAKE_OFF && mob.action() == null) {
				// Up: from here it goes on after its parent, not to the point it took off for.
				choose(null, null);
				nextChoice = 0;
			}
			if (outOfWater() || follow.fly()) {
				return;
			}
			reason = follow.reason();
		}
		if (current == Choice.COME_DOWN && mob.isInWater()) {
			// It came down on water: from there it gets up again as from the ground.
			where = Where.GROUND;
			mob.wings().stop();
			mob.setNoGravity(false);
			choose(null, null);
			return;
		}
		if (outOfWater()) {
			return;
		}
		if (target == null) {
			mob.wings().coast();
			return;
		}
		if (search != null) {
			lookRound(search);
			return;
		}
		Vec3 way = target.subtract(mob.position());
		double left = way.length();
		if (current == Choice.COME_DOWN) {
			switch (mob.wings().land(target, fly.speed(), Wings.CALM)) {
				case LANDED -> {
					where = Where.GROUND;
					choose(null, null);
				}
				case BLOCKED -> choose(null, null);
				case FLYING -> {}
			}
			return;
		}
		if (left <= (current == Choice.TO_ROOST ? AT_ROOST : PASSES)) {
			if (current == Choice.TO_ROOST) {
				if (!legs.isEmpty()) {
					aim(legs.poll());
					return;
				}
				where = Where.ROOST;
				failed = 0;
				mob.wings().letGo();
				mob.setDeltaMovement(Vec3.ZERO);
				choose(null, null);
				return;
			}
			onward();
			return;
		}
		boolean straight = current == Choice.TO_ROOST && (left < DOCKS || wentRound);
		if (left < best - HEADWAY) {
			best = left;
			stalled = 0;
		} else if (++stalled >= (current == Choice.TO_ROOST && !straight ? COMES_ROUND : STALL)) {
			if (current != Choice.TO_ROOST) {
				onward();
			} else if (left > FAR) {
				leaveRoost(RETRY);
			} else if (wentRound) {
				giveUpRoost();
			} else {
				goRound();
			}
			return;
		}
		if (current == Choice.TO_ROOST && !wentRound && left < LINES_UP && mob.tickCount % LOOKS == 0
				&& !clear(mob.position(), target)) {
			goRound();
			return;
		}
		if (straight) {
			double step = fly.speed() / SECOND;
			Vec3 along = way.scale(Math.min(left, step) / left);
			// Hardly lower than its goal it is up at once, or it would hang at the edge of a carpet it roosts on.
			head(way.y > 0 && way.y <= step ? along.with(Direction.Axis.Y, way.y) : along);
		} else if (current == Choice.TO_ROOST && left < LINES_UP) {
			mob.wings().toward(target, fly.speed(), Wings.HARD);
		} else {
			mob.wings().toward(mob.position().add(jink(way, left)), fly.speed(), Wings.HARD);
		}
	}

	/** Where it heads now on its way: aside of it, over or under it, the less the nearer it is. */
	private Vec3 jink(Vec3 way, double left) {
		if (--jinkLeft <= 0) {
			jinkLeft = JINKS_FROM + random.nextInt(JINKS_TO - JINKS_FROM + 1);
			jinkAside = Math.toRadians(JINKS_ASIDE) * (2 * random.nextDouble() - 1);
			jinkUp = JINKS_UP * (2 * random.nextDouble() - 1);
		}
		double share = Math.min(1, left / SETTLES);
		double ahead = AHEAD * fly.speed();
		double across = Math.max(way.horizontalDistance(), 1.0E-3);
		int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ());
		double up = mob.getY() - ground < LOW ? Math.abs(jinkUp) : jinkUp;
		Vec3 aside = way.multiply(ahead / across, 0, ahead / across).yRot((float) (share * jinkAside));
		return aside.add(0, Math.clamp(way.y / across + share * up, -STEEPEST, STEEPEST) * ahead, 0);
	}

	/** Up into the air first if its way led through water, or it would drown there. */
	private boolean outOfWater() {
		if (!mob.isInWater()) {
			return false;
		}
		head(new Vec3(0, fly.speed() / SECOND, 0));
		return true;
	}

	/** Whether it goes after its parent instead of to its next point, idle or feeding. */
	private boolean following() {
		return follow != null && follow.going()
				&& (current == Choice.FLIT || current == Choice.HAWK || current == Choice.TAKE_OFF);
	}

	/** Leads it straight along, off its wings. */
	private void head(Vec3 velocity) {
		mob.wings().letGo();
		mob.setDeltaMovement(velocity);
		if (velocity.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			if (!glance.on()) {
				mob.setYHeadRot(yaw);
			}
		}
	}

	/** Off its wings, on by a way round to its roost, once it has found one. */
	private void goRound() {
		wentRound = true;
		search = new Search();
		lookRound(search);
	}

	/** Hovers while it searches: a tick's share of the lines, then sets out, or gives the roost up with no way. */
	private void lookRound(Search under) {
		mob.wings().letGo();
		Boolean found = under.go(STEPS_A_TICK);
		if (found == null && (++under.ticks < HOVERS || failed == TRIES - 1)) {
			mob.setDeltaMovement(Vec3.ZERO);
			return;
		}
		search = null;
		if (found != null && found) {
			reason = "blocked: going round to its " + routine.rest().at();
			aim(legs.poll());
		} else {
			giveUpRoost();
		}
	}

	/** One try at its roost less: soon another, or after the last a long time none. */
	private void giveUpRoost() {
		failed = (failed + 1) % TRIES;
		leaveRoost(failed == 0 ? AVOID : RETRY);
	}

	/** @param ticks how long it leaves its roost alone */
	private void leaveRoost(int ticks) {
		reason = "gave up its " + routine.rest().at() + " for now";
		avoidLeft = ticks;
		choose(null, null);
	}

	/** A search for the way round to its roost with the fewest legs, each a clear straight line, a few at a time. */
	private final class Search {
		private final Vec3 goal = roost();
		/** The points no way leads to yet, the roost first. */
		private final List<Vec3> open = new ArrayList<>(List.of(goal));
		/** Those one does lead to, nearest in legs first, after where it hovers. */
		private final List<Vec3> reached = new ArrayList<>(List.of(mob.position()));
		private final Map<Vec3, Vec3> via = new IdentityHashMap<>();
		/** The point of {@link #reached} it tries lines from, and the one of {@link #open} it tries next. */
		private int from, to;
		/** How long it has gone on. */
		private int ticks;

		Search() {
			for (int x : BESIDE) {
				for (int y : UPWARD) {
					for (int z : BESIDE) {
						open.add(goal.add(x, y, z));
					}
				}
			}
		}

		/** Tries lines of about {@code steps} more: true with the way in {@link #legs}, false with none, null not done. */
		@Nullable Boolean go(int steps) {
			int until = swept + steps;
			// Those reached after one at the most legs are no nearer in legs.
			for (; from < reached.size() && legsTo(reached.get(from)) < MOST_LEGS; from++, to = 0) {
				Vec3 at = reached.get(from);
				while (to < open.size()) {
					if (swept >= until) {
						return null;
					}
					Vec3 next = open.get(to);
					if (!clear(at, next)) {
						to++;
						continue;
					}
					via.put(next, at);
					if (next == goal) {
						for (Vec3 leg = goal; via.containsKey(leg); leg = via.get(leg)) {
							legs.addFirst(leg);
						}
						return true;
					}
					open.remove(to);
					reached.add(next);
				}
			}
			return false;
		}

		private int legsTo(Vec3 point) {
			int count = 0;
			for (Vec3 leg = point; via.containsKey(leg); leg = via.get(leg)) {
				count++;
			}
			return count;
		}
	}

	/** Whether its body can fly straight from one point to another without meeting a block. */
	private boolean clear(Vec3 from, Vec3 to) {
		AABB body = mob.getBoundingBox().deflate(1.0E-3).move(from.subtract(mob.position()));
		Vec3 line = to.subtract(from);
		int steps = Mth.ceil(line.length() * 4);
		for (int i = 1; i <= steps; i++) {
			swept++;
			if (!mob.level().noCollision(mob, body.move(line.scale((double) i / steps)))) {
				return false;
			}
		}
		return true;
	}

	/** Its flight up from the ground is over, or there is another point to flit to. */
	private void onward() {
		if (current == Choice.TAKE_OFF) {
			choose(null, null);
		} else {
			nextPoint();
		}
	}

	private void crawl() {
		double[] to = around(crawlFrom, 0, ground.crawl().range());
		mob.move(new Vec3(to[0], mob.getY(), to[1]), ground.crawl().speed());
	}

	/** An x and z {@code low} to {@code high} blocks from a point. */
	private double[] around(Vec3 from, double low, double high) {
		double angle = random.nextDouble() * 2 * Math.PI, distance = low + random.nextDouble() * (high - low);
		return new double[] {from.x + Math.cos(angle) * distance, from.z + Math.sin(angle) * distance};
	}

	/** The next point it flits to, about its roost or, a young one, about its parent. */
	private void nextPoint() {
		Vec3 parent = follow == null ? null : follow.about();
		if (parent != null) {
			double[] to = around(parent, 0, follow.rule().keepWithin());
			aim(new Vec3(to[0], parent.y, to[1]));
			return;
		}
		aim(aboveGround(routine.flitTarget(random, home.getX() + 0.5, home.getZ() + 0.5)));
	}

	/** A point of its routine's: x, blocks above the ground there, z. */
	private Vec3 aboveGround(double[] to) {
		int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(to[0]), Mth.floor(to[2]));
		return new Vec3(to[0], ground + to[1], to[2]);
	}

	private void aim(Vec3 to) {
		target = to;
		best = Double.POSITIVE_INFINITY;
		stalled = 0;
	}

	/** Where it hangs: its body just below its ceiling, else at the bottom of its home's block, on a carpet or the like. */
	private Vec3 roost() {
		Vec3 at = Vec3.atBottomCenterOf(home);
		double ceiling = ceiling();
		if (!Double.isNaN(ceiling)) {
			return at.add(0, ceiling - mob.getBbHeight(), 0);
		}
		VoxelShape floor = mob.level().getBlockState(home).getCollisionShape(mob.level(), home);
		return floor.isEmpty() ? at : at.add(0, floor.max(Direction.Axis.Y), 0);
	}

	/**
	 * How far above the bottom of its home the underside of its ceiling is: that of a slab or the like in the upper
	 * part of its home, else of the block above. NaN where there is neither.
	 */
	private double ceiling() {
		Level level = mob.level();
		for (int up = 0; up <= 1; up++) {
			BlockPos pos = home.above(up);
			VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
			// What starts at the bottom of its home is a floor.
			if (!shape.isEmpty() && (up > 0 || shape.min(Direction.Axis.Y) > 0)) {
				return up + shape.min(Direction.Axis.Y);
			}
		}
		return Double.NaN;
	}

	/** Draws it up to where it hangs by its feet, in a moment from anywhere near: it may have started lower. */
	private void settle() {
		Vec3 way = Double.isNaN(ceiling()) ? Vec3.ZERO : roost().subtract(mob.position());
		double length = way.length();
		mob.setDeltaMovement(length <= SETTLE ? way : way.scale(SETTLE / length));
	}
}
