package brutalvanilla.kit;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightRoutine.Choice;
import brutalvanilla.kit.FlightRoutine.Decision;
import brutalvanilla.kit.FlightRoutine.Now;
import brutalvanilla.kit.FlightRoutine.Where;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one flier (#449): tells its {@link FlightRoutine} where it is (in the air, on the ground or at its rest
 * place), its drives, the times of day and the nearest carcass, and carries out the choice, moving in three dimensions.
 * In the air its {@link Wings} carry it: it circles at its soar's height, or flies to its rest place or a carcass and
 * lands. On the ground it walks to food that lies near. Each think on its way to food it looks again: it keeps to its
 * carcass while that lies there, else it turns to the nearest.
 *
 * <p>A place it cannot land at, or a carcass it came down short of twice in a row, it gives up for a while and chooses
 * again. A carcass it gave up counts as none; with its ledge given up it comes down where it is and stays down. While
 * the nearest of {@link Carrion}'s is one it gave up, it does not see one of those farther off.
 *
 * <p>Its rest place is given ({@code home}): finding one is deferred, as {@link FlightRoutine} says. A bird that starts
 * there rests there; one elsewhere flies there first. With water over its head there, the first dry ground it stands on
 * with room to fly takes its place. A hit wakes it, and it does not rest again until it has recovered
 * ({@link HitRecovery}); with no alert in its plan it may at once. A threat is answered by {@link FlightThreats}, over
 * whatever it was doing.
 *
 * <p>A raptor that hunts from the air has a {@link StoopDriver}: with prey in reach a hunt takes the place of soaring,
 * and it lands on and eats its kill by the way it has to a carcass. A flight from a threat leaves the kill.
 *
 * <p>One with a {@link Squabble} has it out with another of its kind at a carcass, breaking off its meal.
 *
 * <p>Hungry, it also comes down to a kill its hunter has left ({@link AnimatedMob#kill}), and to one another is still
 * at by the rules of {@link FoodSignal}, as a ground animal does. It shows what it eats from to others in the same way,
 * and leaves it to a heavier one. Its own kind that it has a {@link Squabble} with shares a carcass with it. On the
 * ground another's warning drives it off.
 *
 * <p>A young one keeps to its parent ({@link AirFollow}) where a grown one would soar, fly to its rest place or idle.
 *
 * <p>One saved in the air flies on after the load and chooses afresh.
 */
public final class FlightDriver implements AnimalRoutine {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks from a landing point that count as there across, and up and down. */
	private static final double ARRIVED = 0.6;
	/** Blocks of air over a place it comes down on, at least. */
	static final double CLEAR = 2;
	/** Blocks between two that eat at one carcass, at least. */
	private static final double ELBOW = 0.2;
	/** Blocks from its rest place that count as standing at it. */
	private static final double AT_HOME = 1;
	/** Ticks it leaves a place alone that it found no way to. shortcut: provisional lab number. */
	private static final int AVOID = 60 * SECOND;
	/** Columns of low ground round it that are no more than a hole: it does not go down there (estimate). */
	private static final int HOLE = 16;
	/** Blocks a hunter may be from the kill it left and still be found with it. shortcut: provisional. */
	private static final double HUNTER_AWAY = 32;
	/** Blocks from its place at which it looks each tick whether that is still free. */
	private static final double LOOKS_AGAIN = 8;
	/** Blocks from its landing place beyond which it came down somewhere else. */
	private static final double SHORT = 2.5;
	/** The middle of its soaring lies within so many common circles of its rest place (estimate); a carcass takes it farther. */
	private static final double RANGE = 2;

	/** Where a carcass it may eat lies, null with none within {@code within} blocks of {@code from}. */
	@FunctionalInterface
	public interface Carrion {
		Carrion NONE = (level, from, within) -> null;

		@Nullable Vec3 nearest(Level level, Vec3 from, double within);
	}

	/**
	 * The times of day of its choices ({@code time_is} in their {@code starts}), {@link Gate#ANY} with none.
	 *
	 * @param soar  when it soars: the routine's {@code day}
	 * @param rest  when its rest may start untired: the routine's {@code night}
	 * @param flyTo when its {@code fly_to} starts untired, {@code Gate.ANY.not()} with no such start; a
	 *              {@code now_and_then} is {@link FlightRoutine.FlyTo#minutes()} instead
	 */
	public record Times(Gate soar, Gate rest, Gate flyTo) {}

	/** A gait of its plan's {@code profile.moves.fly} and its speed in blocks per second. */
	public record Gait(String name, float speed) {}

	/**
	 * What a soaring plan compiles to ({@code tools/flight_plan.py}): everything the driver takes but the bird, its rest
	 * place's block, carcasses and the seed.
	 *
	 * @param soar the gait it soars in, its soar's {@code move}
	 * @param fly  the gait of its {@code fly_to}, also down to food
	 * @param walk blocks per second on the ground, its feed's {@code move}
	 * @param young its young's size and how they follow, null for young as big as the grown that follow nobody
	 */
	public record Plan(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk,
			FlightThreats.@Nullable Plan threats, PerchPastime.@Nullable Plan pastime,
			StoopDriver.@Nullable Plan stoop, Squabble.@Nullable Plan squabble,
			GroundPlan.@Nullable Young young) {
		/** Whose young are as big as the grown. */
		public Plan(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk,
				FlightThreats.@Nullable Plan threats, PerchPastime.@Nullable Plan pastime,
				StoopDriver.@Nullable Plan stoop, Squabble.@Nullable Plan squabble) {
			this(routine, times, soar, fly, walk, threats, pastime, stoop, squabble, null);
		}

		/** With no threat responses and no pastime either. */
		public Plan(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk) {
			this(routine, times, soar, fly, walk, null, null);
		}

		/** With no hunt from the air and no squabble at a carcass either. */
		public Plan(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk,
				FlightThreats.@Nullable Plan threats, PerchPastime.@Nullable Plan pastime) {
			this(routine, times, soar, fly, walk, threats, pastime, null, null);
		}

		/** The place it rests at and flies to, such as {@code ledge}: its {@code fly_to}'s {@code to}. */
		public String home() {
			return routine.flyTo().to();
		}
	}

	private final FlightRoutine routine;
	private final Times times;
	private final Gait soar;
	private final Gait fly;
	private final float walk;
	private final AnimatedMob mob;
	private BlockPos home;
	private final Carrion carrion;
	private final GroundSite site;
	/** What a diet asks of an animal, for the mass of two at one carcass. */
	private final Function<LivingEntity, HuntRoutine.@Nullable Profile> profiles;
	private final Random random;
	private final HitRecovery recovery;
	private final Glance glance;
	private final OutOfWater water;
	private @Nullable FlightThreats threats;
	private FlightThreats.@Nullable Guard guard;
	private @Nullable PerchPastime pastime;
	private @Nullable StoopDriver stoop;
	private @Nullable Squabble squabble;
	private final @Nullable PerchWatch watch;
	private @Nullable AirFollow follow;
	/** A carcass was within its squabble's reach at its last think. */
	private boolean atCarcass;
	private double hunger;
	private double tired;
	private final NeedClock clock = new NeedClock();
	private boolean ticked;
	private @Nullable Choice current;
	private @Nullable String behaviour;
	private GroundPlan.@Nullable Action action;
	private int holdLeft;
	/** Where a landing flight or a walk to food ends; null while it soars or stands. */
	private @Nullable Vec3 landing;
	/** A place it gave up, left alone for {@code avoidLeft} more ticks; null with none. */
	private @Nullable Vec3 avoid;
	private int avoidLeft;
	/** Landings one after another that ended away from its food. */
	private int fellShort;
	/** The nearest carcass it may eat at its last think, null with none. */
	private @Nullable Seen food;
	/** The kill it drove another off or shares with its own kind, until it has eaten or is far from it; null without one. */
	private @Nullable Seen taken;
	/** The one it left its food to, or that warned it off, and it has yet to walk away from. */
	private @Nullable AnimatedMob yielded;
	/** What it was told at its last think. */
	private @Nullable Now now;
	private Vec3 centre = Vec3.ZERO;
	private int soarLeft;
	/** Its {@code fly_to}'s {@code now_and_then} came up since it last stood at its rest place. */
	private boolean flyToDue;
	private int nextChoice;
	private String reason = "settling";

	/** With nobody for prey. */
	public FlightDriver(Plan plan, AnimatedMob mob, BlockPos home, Carrion carrion, long seed) {
		this(plan, mob, home, carrion, other -> null, GroundSite.GRASS, seed);
	}

	/**
	 * @param home the block it stands in at its plan's {@link Plan#home() home}
	 * @param prey what a diet asks of an animal; null for one that is nobody's prey
	 * @param site tells its stoop the marked places where prey is safe, and which carcass lies where it eats
	 */
	public FlightDriver(Plan plan, AnimatedMob mob, BlockPos home, Carrion carrion,
			Function<LivingEntity, HuntRoutine.@Nullable Profile> prey, GroundSite site, long seed) {
		this(plan.routine(), plan.times(), plan.soar(), plan.fly(), plan.walk(), mob, home, carrion, prey, site, seed);
		follow = AirFollow.of(plan.young(), mob);
		if (plan.threats() != null) {
			threats = new FlightThreats(plan.threats(), mob, recovery, random);
			guard = plan.threats().guard();
		}
		if (plan.pastime() != null) {
			pastime = new PerchPastime(plan.pastime(), mob, random);
		}
		if (plan.stoop() != null) {
			stoop = new StoopDriver(plan.stoop(), mob, prey, site, random);
		}
		if (plan.squabble() != null) {
			double mass = plan.threats() == null ? 1 : plan.threats().mass();
			squabble = new Squabble(plan.squabble(), mob, mass, plan.routine().feed().action().clip(), random);
		}
	}

	/**
	 * @param soar the gait it soars in, its soar's {@code move}
	 * @param fly  the gait of its {@code fly_to}, also down to food
	 * @param walk blocks per second on the ground, its feed's {@code move}
	 * @param home its rest place: the block it stands in there
	 */
	public FlightDriver(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk, AnimatedMob mob,
			BlockPos home, Carrion carrion, long seed) {
		this(routine, times, soar, fly, walk, mob, home, carrion, other -> null, GroundSite.GRASS, seed);
	}

	private FlightDriver(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk, AnimatedMob mob,
			BlockPos home, Carrion carrion, Function<LivingEntity, HuntRoutine.@Nullable Profile> prey, GroundSite site,
			long seed) {
		this.routine = routine;
		this.times = times;
		this.soar = soar;
		this.fly = fly;
		this.walk = walk;
		this.mob = mob;
		this.home = home;
		this.carrion = carrion;
		this.site = site;
		profiles = prey;
		mob.showKill(new Kill());
		random = new Random(seed);
		recovery = new HitRecovery(mob, routine.rest().recovery());
		glance = new Glance(mob);
		water = new OutOfWater(mob, walk, soar.speed);
		watch = routine.watch() == null ? null : new PerchWatch(routine.watch(), mob, random);
		hunger = random.nextDouble();
		tired = random.nextDouble();
	}

	@Override
	public void rates(NeedRates rates) {
		clock.rates(rates);
	}

	/**
	 * Its stoop's kill, else the one it took or the carcass it eats from, as those round it find it ({@link FoodSignal}).
	 * It is at its stoop's until it leaves it for good.
	 */
	private final class Kill implements FoodSignal.Holder {
		@Override
		public @Nullable Seen kill() {
			if (stoop != null && stoop.kill() != null) {
				return ownKill();
			}
			Seen at = current == Choice.FEED ? food : taken;
			return at == null ? null : new Seen(at.id(), at.x(), at.y(), at.z(), at.zone(), false,
					current == Choice.FEED || current == Choice.GO_TO_FOOD && follows(at));
		}

		@Override
		public void giveWay(AnimatedMob to) {
			Seen kill = kill();
			if (kill == null) {
				return;
			}
			if (stoop != null) {
				stoop.leaveKill();
			}
			taken = null;
			// One that was away already has nothing to break off.
			if (kill.hunterAtIt()) {
				food = null;
				mob.hurry(MobAnimation.DEFAULT_HURRY);
				yieldTo(to, "gave way to the ");
			}
		}

		@Override
		public boolean comesTo(AnimatedMob holder) {
			Seen kill = holder.kill();
			return kill != null && kill.hunterAtIt() && hunger > routine.feed().hungerAbove()
					&& routine.feed().zones().contains(kill.zone()) && !avoided(at(kill)) && comesFor(holder, kill);
		}

		@Override
		public boolean goesFor(int carcass) {
			return (current == Choice.FEED || current == Choice.GO_TO_FOOD) && food != null && food.id() == carcass;
		}
	}

	public Needs needs() {
		return new Needs(hunger, tired, 0, stoop == null ? null : stoop.saved());
	}

	/** Takes up saved drives and its stoop's kill. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
		if (stoop != null && needs.kill() != null) {
			stoop.restore(needs.kill());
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
		if (water.isOn()) {
			return water.name();
		}
		if (threats != null && threats.active()) {
			return threats.behaviour();
		}
		if (squabbling()) {
			return squabble.plan().name();
		}
		return behaviour == null ? "idle" : behaviour;
	}

	public String reason() {
		if (threats != null && threats.active()) {
			return threats.reason();
		}
		return squabbling() ? squabble.driver().reason() : reason;
	}

	/** Where it is now, as its routine is told. */
	public Where where() {
		if (aloft()) {
			return Where.AIR;
		}
		Vec3 at = Vec3.atBottomCenterOf(home);
		return Math.hypot(at.x - mob.getX(), at.z - mob.getZ()) <= AT_HOME && Math.abs(at.y - mob.getY()) <= AT_HOME
				? Where.LEDGE : Where.GROUND;
	}

	private boolean squabbling() {
		return squabble != null && squabble.driver().fighting();
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (water.isOn()) {
			return walks();
		}
		if (squabbling()) {
			return squabble.driver().gait();
		}
		if (stoop != null && stoop.hunting()) {
			return stoop.routine().hunt().chase().gait().name();
		}
		if (aloft()) {
			return current == Choice.SOAR ? soar.name
					: current == Choice.FOLLOW && landing == null ? follow.rule().gait() : fly.name;
		}
		if (landing == null && mob.getNavigation().isDone()) {
			return "stand";
		}
		return walks();
	}

	private String walks() {
		Clip gait = mob.rig().gaitFor(walk);
		return gait == null ? "stand" : gait.name();
	}

	/** Lets it go: a bird in the air falls. */
	public void stop() {
		landing = null;
		current = null;
		behaviour = null;
		food = taken = null;
		yielded = null;
		mob.wings().stop();
		mob.stopMove();
		mob.getNavigation().stop();
		mob.cut();
		if (threats != null) {
			threats.stop();
		}
		if (squabble != null) {
			squabble.stop();
		}
		if (stoop != null) {
			stoop.stop("stopped");
			stoop.leaveKill();
		}
	}

	/** A signal from a neighbour. */
	public void hear(String signal, Entity from) {
		if (signal.equals(GroundRoutine.WARNING)) {
			warnedBy(from);
			return;
		}
		if (threats != null) {
			threats.hear(signal, from);
		}
		if ((threats == null || !threats.active()) && current != Choice.REST) {
			glance.hear(signal, from, false);
		}
	}

	/**
	 * Another's warning display, answered as {@link GroundRoutine} does: aimed at this one, it drives it off when it is the
	 * one to give way and does nothing that matters more. In the air only a hunt it has not yet dived in ends.
	 */
	private void warnedBy(Entity from) {
		if (!(from instanceof AnimatedMob other) || other.earTargetId() != mob.getId() || current != null
				|| threats != null && threats.active() || squabbling() || pastime != null && pastime.playing()
				|| aloft() && (stoop == null || !stoop.hunting())) {
			return;
		}
		HuntRoutine.Profile own = profiles.apply(mob);
		HuntRoutine.Profile its = profiles.apply(other);
		if (own != null && its != null && own.givesWayTo(its) && (stoop == null || stoop.warnedOff(other))) {
			yieldTo(other, "warned off by the ");
		}
	}

	/** Breaks off what it does because of this one; on the ground it then walks away from it. */
	private void yieldTo(AnimatedMob other, String why) {
		mob.stopMove();
		landing = null;
		current = null;
		behaviour = null;
		nextChoice = 0;
		yielded = aloft() ? null : other;
		reason = why + EntityType.getKey(other.getType()).getPath();
	}

	/**
	 * Off from the one it gave way to, as a ground animal: it chooses again after a moment. False with no way, which it
	 * looks for again at its next think while it has nothing else to do and that one is still near.
	 */
	private boolean walksOff() {
		if (yielded == null || aloft() || !yielded.isAlive() || mob.distanceTo(yielded) > 8) {
			yielded = null;
			return false;
		}
		Vec3 away = DefaultRandomPos.getPosAway(mob, 8, 2, yielded.position());
		// One step aside is not out of its way.
		if (away == null || away.distanceTo(mob.position()) < 4
				|| !walkTo(away)) {
			return false;
		}
		yielded = null;
		nextChoice = 3 * SECOND;
		return true;
	}

	/**
	 * On its feet to where there is room to take off: off the tree or rock it is on, else away from what threatens it or
	 * from where it came down.
	 */
	private void walksOut() {
		if (mob.getNavigation().isDone() && !walksDown()) {
			Vec3 from = walksFrom() == null ? mob.wings().hemmedInAt() : walksFrom();
			Vec3 to = DefaultRandomPos.getPosAway(mob, 16, 4, from);
			if (to == null) {
				to = DefaultRandomPos.getPos(mob, 16, 4);
			}
			mob.stopMove();
			if (to != null) {
				walkTo(to);
			}
		}
		landing = null;
		current = null;
		behaviour = null;
		leavePerch();
		reason = "no room to take off here: on foot to where there is";
	}

	/** Sets off to the nearest ground below, closer to it than to what it walks away from; false with none it gets to. */
	private boolean walksDown() {
		Vec3 from = walksFrom();
		List<BlockPos> below = mob.wings().groundBelow()
				.filter(pos -> from == null || pos.distToCenterSqr(mob.position()) < pos.distToCenterSqr(from))
				.limit(AimNavigation.PLACES).toList();
		if (below.size() < HOLE) {
			return false;
		}
		Path way = AimNavigation.toAny(mob, below.stream());
		return way != null && way.canReach() && walkAlong(way);
	}

	/** Sets off there on foot; false with no way, or with none but through water over its head. */
	private boolean walkTo(Vec3 to) {
		return walkAlong(mob.getNavigation().createPath(to.x, to.y, to.z, 1));
	}

	private boolean walkAlong(@Nullable Path way) {
		return way != null
				&& IntStream.range(0, way.getNodeCount()).noneMatch(i -> OutOfWater.overHead(mob, way.getNodePos(i)))
				&& mob.getNavigation().moveTo(way, mob.speedModifier(walk));
	}

	/** What it is to walk away from, null with nothing. */
	private @Nullable Vec3 walksFrom() {
		return threats == null ? null : threats.walksFrom();
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it; its {@link GroundTime#phase} opens or
	 *                closes the soar, rest and {@code fly_to} windows
	 */
	public void tick(long dayTime) {
		hunger = clock.hunger(hunger);
		tired = clock.tired(tired, current == Choice.REST && mob.isHeld(), holdLeft);
		if (avoidLeft > 0 && --avoidLeft == 0) {
			avoid = null;
		}
		recovery.tick();
		if (!ticked) {
			// The flight is not saved, but that it had no gravity is: it flies on and chooses afresh.
			ticked = true;
			if (mob.isNoGravity()) {
				mob.wings().takeOff();
			}
		}
		if (leavesWater()) {
			return;
		}
		String near = null;
		if (threats != null) {
			if (current == Choice.REST && mob.action() != null) {
				near = threats.asleep();
			} else if (threats.tick(this::atFood)) {
				glance.stop();
				current = null;
				behaviour = null;
				landing = null;
				yielded = null;
				nextChoice = 0;
				leavePerch();
				if (squabble != null) {
					squabble.stop();
				}
				if (aloft() && stoop != null) {
					stoop.stop(threats.reason());
					stoop.leaveKill();
				}
				return;
			}
		}
		if (stoop != null && stoop.hunting()) {
			glance.stop();
			boolean hunts = stoop.fly();
			reason = stoop.reason();
			if (hunts) {
				return;
			}
			behaviour = null;
			// It chooses again next tick, so this tick's reason is seen.
			nextChoice = 2;
			if (stoop.kill() != null) {
				// Down onto it at once, its feet still forward.
				current = Choice.GO_TO_FOOD;
				behaviour = stoop.routine().eatKill().name();
				aim(stoop.kill());
			}
			return;
		}
		if (squabble != null && squabbleOn()) {
			glance.stop();
			return;
		}
		glance.tick();
		if (watch != null) {
			watch.tick(!glance.on() && mob.action() == null);
		}
		if (aloft()) {
			if (mob.wings().isHemmedIn()) {
				chooseAfresh();
				reason = "hemmed in: coming down";
				mob.wings().comeDown(fly.speed, Wings.CALM, null);
				return;
			}
			flyOn();
		}
		if (current != Choice.REST && walksFrom() != null && mob.action() != null) {
			// Out of what it was doing first, as before a flight.
			reason = "no room to take off: up to walk away";
			mob.hurry(MobAnimation.DEFAULT_HURRY);
			return;
		}
		if (current == Choice.FEED || current == Choice.REST) {
			if (mob.action() != null) {
				hold(dayTime, near);
				return;
			}
			current = null;
			behaviour = null;
			nextChoice = 0;
		}
		if (pastime != null && pastime.playing()) {
			pastime.hold(() -> choose(dayTime).choice() != null);
		}
		if (mob.action() != null || --nextChoice > 0) {
			return;
		}
		nextChoice = THINK;
		if (walksOff()) {
			return;
		}
		if (mob.onGround() && !aloft() && !mob.wings().isHemmedIn() && mob.level().isLoaded(home)
				&& OutOfWater.overHead(mob, home)) {
			home = mob.blockPosition();
		}
		double minutes = routine.flyTo().minutes();
		if (where() == Where.LEDGE || perched() || current == Choice.WATCH) {
			// A perch is as good a place to sit as its ledge.
			flyToDue = false;
		} else if (!flyToDue && minutes > 0 && random.nextDouble() < THINK / (minutes * 60 * SECOND)) {
			// now_and_then: on average once in that many minutes away from its rest place, like a pastime.
			flyToDue = true;
		}
		Decision decision = choose(dayTime);
		if (decision.choice() == Choice.FEED && (stoop == null || stoop.kill() == null) && !free(mob.position())
				&& !(current == Choice.GO_TO_FOOD && !mob.isMoving()) && besideOthers(at(food)) != null) {
			decision = new Decision(Choice.GO_TO_FOOD, decision.behaviour(), null, false, "another eats here: round the carcass");
		}
		if (food != null && (decision.choice() == Choice.GO_TO_FOOD || decision.choice() == Choice.FEED)) {
			take(food);
		}
		if (!aloft() && (decision.takeOff() || walksFrom() != null) && mob.wings().isHemmedIn()) {
			walksOut();
			return;
		}
		if (stoop != null && stoop.kill() == null && routine.mayHunt(now) && (aloft() || !mob.wings().isHemmedIn())
				&& stoop.look(hunger)) {
			landing = null;
			mob.stopMove();
			current = null;
			behaviour = stoop.behaviour();
			reason = stoop.reason();
			leavePerch();
			if (!aloft()) {
				mob.wings().takeOff();
			}
			return;
		}
		if (decision.choice() == null && perched() && !watch.due()) {
			// Not hungry it sits on, but looks whether there is a better place, as when more land is loaded now.
			watch.begin();
		}
		if (decision.choice() == Choice.WATCH) {
			watch.look(ledge(), this::avoided);
			if (watch.there()) {
				decision = new Decision(null, null, null, false, "watching from where it is");
			} else if (watch.place().equals(ledge())) {
				decision = new Decision(Choice.FLY_TO_LEDGE, routine.flyTo().name(), null, !aloft(),
						"no better perch than its " + routine.flyTo().to());
			}
		} else if (decision.choice() != null) {
			leavePerch();
		}
		if (decision.choice() == Choice.FLY_TO_LEDGE && avoided(ledge()) && overWater(mob)) {
			// It does not come down there.
			decision = new Decision(Choice.SOAR, routine.soar().name(), null, !aloft(), "away from the water");
		}
		if (decision.choice() == Choice.FLY_TO_LEDGE && !aloft() && avoided(ledge())) {
			// It gave its ledge up or was driven off and came down: it stays down until it tries again.
			decision = new Decision(null, null, null, false, ledgeShut());
		}
		String noRest = recovery.noRest();
		if (decision.choice() != null) {
			yielded = null;
		}
		if (yielded == null) {
			reason = noRest == null ? decision.reason() : decision.reason() + "; " + noRest;
		}
		if (decision.choice() == Choice.GO_TO_FOOD && food.called()) {
			reason += "; drawn to another's kill";
		}
		Choice choice = decision.choice();
		if (choice == current && choice != null && (choice != Choice.SOAR || soarLeft > 0)) {
			Vec3 to = target(choice);
			if (choice == Choice.FOLLOW) {
				// Its parent took off, came down or went on from where it lands.
				if (to == null) {
					landing = null;
				} else if (landing == null || to.distanceTo(landing) > ARRIVED) {
					aim(to);
				}
				return;
			}
			if (choice == Choice.GO_TO_FOOD && !aloft() && to != null && !mob.isMoving()
					&& to.distanceTo(mob.position()) > ARRIVED) {
				if (mob.wings().isHemmedIn()) {
					giveUp(to);
					return;
				}
				mob.wings().takeOff();
				aim(to);
				reason += ": cannot walk there";
				return;
			}
			if (to != null && (landing == null || to.distanceTo(landing) > ARRIVED)) {
				// Its carcass is gone and another is the nearest, or it may try its ledge again: there instead.
				aim(to);
				reason += choice == Choice.GO_TO_FOOD ? ": to the nearest carcass" : ": trying its "
						+ routine.flyTo().to() + " again";
			}
			return;
		}
		landing = null;
		mob.stopMove();
		current = choice;
		behaviour = decision.behaviour();
		if (choice == null) {
			if (pastime != null && (where() == Where.LEDGE || perched()) && pastime.start(dayTime)) {
				behaviour = pastime.name();
				reason = "idle on its " + (where() == Where.LEDGE ? routine.flyTo().to() : "perch");
			}
			return;
		}
		// From here it no longer walks away from anyone.
		mob.getNavigation().stop();
		if (decision.takeOff()) {
			mob.wings().takeOff();
		}
		String finish = choice == Choice.FEED && stoop != null && stoop.kill() != null ? stoop.finish() : null;
		if (finish != null) {
			current = null;
			behaviour = stoop.behaviour();
			reason = "over its kill";
			mob.play(finish);
			return;
		}
		switch (choice) {
			case FEED, REST -> {
				action = decision.action();
				holdLeft = action.hold().sample(random);
				if (choice == Choice.FEED && at(food).distanceTo(mob.position()) > ARRIVED) {
					float yaw = (float) (Mth.atan2(food.z() - mob.getZ(), food.x() - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
					mob.setYRot(yaw);
					mob.setYBodyRot(yaw);
					mob.setYHeadRot(yaw);
				}
				mob.start(action.clip());
				if (choice == Choice.REST) {
					recovery.liesDown();
				}
			}
			case SOAR -> {
				centre = overItsRange(mob.wings().highestAround() + routine.soarHeight());
				soarLeft = routine.soar().time().sample(random);
			}
			case FLY_TO_LEDGE, GO_TO_FOOD, WATCH -> {
				Vec3 to = target(choice);
				if (to != null) {
					aim(to);
				} else if (choice == Choice.FLY_TO_LEDGE) {
					reason += ": " + ledgeShut() + ", coming down here";
				} else {
					current = null;
					behaviour = null;
				}
			}
			case FOLLOW -> {
				if (follow.spot() != null) {
					aim(follow.spot());
				}
			}
		}
	}

	private Decision choose(long dayTime) {
		food = carcass();
		double carcass = food == null ? Double.POSITIVE_INFINITY : at(food).distanceTo(mob.position());
		if (food != null && (food.called() || aloft())) {
			// The signal brings it, however near its feed asks a carcass to be. And from the air it looks from the
			// ground under it, so its own height does not count.
			carcass = Math.min(carcass, routine.feed().carcassWithin());
		}
		boolean window = times.flyTo.openAt(dayTime);
		// Recovering from a hit it is as if it were neither tired nor its time to rest.
		boolean may = recovery.noRest() == null && (threats == null || !threats.tooAfraid());
		now = new Now(where(), hunger, may ? tired : 0, times.soar.openAt(dayTime),
				may && times.rest.openAt(dayTime), window || flyToDue, carcass,
				watch != null && watch.due(), perched());
		Decision decision = (stoop == null || stoop.kill() == null ? routine
				: routine.atKill(stoop.routine().eatKill(), stoop.routine().hunt().within())).choose(now);
		if (stoop != null && decision.choice() != Choice.FEED && decision.choice() != Choice.GO_TO_FOOD) {
			// Its rest is due, or it cannot get to it.
			stoop.leaveKill();
		}
		if (follow != null && (stoop == null || stoop.kill() == null) && routine.free(now)) {
			return follow.over(decision, now.where());
		}
		if (flyToDue && !window && decision.choice() == Choice.FLY_TO_LEDGE
				&& decision.reason().startsWith("time for")) {
			return new Decision(decision.choice(), decision.behaviour(), decision.action(), decision.takeOff(),
					"now and then: " + decision.reason());
		}
		return decision;
	}

	/** Out of water that is over its head it gets before all else, whatever took it there: true while it does. */
	private boolean leavesWater() {
		if (!water.isOn()) {
			if (!water.isDue()) {
				return false;
			}
			stop();
			glance.stop();
			leavePerch();
			water.begin();
			reason = "out of the water";
		}
		nextChoice = 0;
		return water.tick();
	}

	/** Its squabble's turn on the ground, awake: true while it has the bird. */
	private boolean squabbleOn() {
		// The carcass is looked for once a think: a search is too dear for every tick.
		if (mob.thinks()) {
			atCarcass = !aloft() && carcassNear(squabble.plan().within());
			if (aloft() || !carcassNear(Squabble.LEFT)) {
				squabble.leave();
			}
		}
		if (aloft() || current == Choice.REST
				|| !squabble.tick(hunger, atCarcass)) {
			return false;
		}
		current = null;
		behaviour = null;
		landing = null;
		nextChoice = 0;
		return true;
	}

	/** Whether it stands at the food its guard asks for: its own kill, or a carcass this near. */
	private boolean atFood() {
		Double within = guard.carcassWithin();
		if (within != null) {
			return carcassNear(within);
		}
		return stoop != null && stoop.kill() != null
				&& stoop.kill().distanceTo(mob.position()) <= FlightRoutine.AT_FOOD;
	}

	/** Whether a carcass, or the kill it last chose, lies this near. */
	private boolean carcassNear(double within) {
		return food != null && at(food).distanceTo(mob.position()) <= within
				|| carrion.nearest(mob.level(), mob.position(), within) != null;
	}

	/** Its own kill, else the nearest carcass or kill it may go to, null with none; one it gave up does not count. */
	private @Nullable Seen carcass() {
		if (stoop != null && stoop.kill() != null) {
			return avoided(stoop.kill()) ? null : ownKill();
		}
		List<Seen> found = new ArrayList<>();
		List<Vec3> kept = new ArrayList<>();
		if (hunger > routine.feed().hungerAbove()) {
			kills(found, kept);
		} else {
			taken = null;
		}
		// On its way to one it keeps to it: seen from the ground under the bird, one below a tree's crown is out of sight
		// from over that crown, and it would turn to another and back for good.
		Vec3 nearest = current == Choice.GO_TO_FOOD && food != null && lies(at(food)) ? at(food)
				: carrion.nearest(mob.level(), mob.position(), routine.feed().carcassWithin());
		if (nearest != null && kept.stream().noneMatch(k -> k.distanceTo(nearest) <= ARRIVED)) {
			found.add(lying(nearest));
		}
		return found.stream().filter(s -> !avoided(at(s)))
				.min(Comparator.comparingDouble(s -> at(s).distanceToSqr(mob.position()))).orElse(null);
	}

	/**
	 * The kills in its diet's zones that it may go to: the one it took, those nobody is at but its own kind, and those the
	 * {@code food} signal brings it to. With a hunter back at it, or a heavier one, it is no carcass any more.
	 *
	 * @param kept gets where a heavier one is at its food, for a carcass that lies there anyway
	 */
	private void kills(List<Seen> found, List<Vec3> kept) {
		FlightRoutine.Feed feed = routine.feed();
		Vec3 here = mob.position();
		if (taken != null && at(taken).distanceTo(here) > feed.carcassWithin()) {
			taken = null;
		}
		Map<Integer, Seen> open = new HashMap<>();
		if (taken != null) {
			open.put(taken.id(), taken);
		}
		Set<Integer> refused = new HashSet<>();
		for (AnimatedMob other : holders(HUNTER_AWAY + feed.carcassWithin())) {
			Seen kill = other.kill();
			if (!feed.zones().contains(kill.zone())) {
				continue;
			}
			if (!kill.hunterAtIt() || shares(other)) {
				if (at(kill).distanceTo(here) <= feed.carcassWithin()) {
					open.putIfAbsent(kill.id(), new Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false, false));
				}
				continue;
			}
			if (comesFor(other, kill)) {
				open.put(kill.id(), new Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false, true, true));
				continue;
			}
			refused.add(kill.id());
			if (heavier(other, mob)) {
				kept.add(at(kill));
			}
		}
		open.keySet().removeAll(refused);
		found.addAll(open.values());
	}

	/** Whether the {@code food} signal brings it there. One it goes for already it does not lose out of sight, as on the ground. */
	private boolean comesFor(AnimatedMob holder, Seen kill) {
		FoodSignal.Comes comes = routine.feed().comes();
		boolean follows = current != null && follows(kill);
		return comes != null && FoodSignal.answer(comes, follows ? 0 : mob.distanceTo(holder),
				follows || mob.hasLineOfSight(holder), heavier(mob, holder)) == FoodSignal.Answer.COMES;
	}

	/**
	 * Near a kill: whoever is at it leaves it when this one is heavier than all of them, and it is this one's from then on.
	 * Its own kind stays and shares it. One a heavier hunter has only left stays that one's.
	 */
	private void take(Seen kill) {
		if (routine.feed().comes() == null || stoop != null && stoop.kill() != null
				|| taken != null && taken.id() == kill.id() || at(kill).distanceTo(mob.position()) > FoodSignal.GIVES_WAY) {
			return;
		}
		List<AnimatedMob> there = holders(HUNTER_AWAY).stream().filter(o -> o.kill().id() == kill.id()).toList();
		List<AnimatedMob> others = there.stream().filter(o -> !shares(o)).toList();
		if (there.isEmpty() || !others.stream().allMatch(o -> heavier(mob, o))) {
			return;
		}
		// A carcass that lies there for anyone needs nobody to keep it.
		if (carrion.nearest(mob.level(), at(kill), ARRIVED) == null) {
			taken = new Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false, false);
		}
		others.forEach(o -> o.giveWay(mob));
	}

	/** The animals within so many blocks that have a kill. */
	private List<AnimatedMob> holders(double within) {
		return mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && o.kill() != null);
	}

	/** Its own kind, which it only squabbles with over the places at a carcass. */
	private boolean shares(AnimatedMob other) {
		return squabble != null && other.getType() == mob.getType();
	}

	/** By the masses their plans give their forms; false when one is not known. */
	private boolean heavier(AnimatedMob one, AnimatedMob other) {
		HuntRoutine.Profile its = profiles.apply(one);
		HuntRoutine.Profile others = profiles.apply(other);
		return its != null && others != null && its.mass() > others.mass();
	}

	/** Whether that is the carcass it last chose. */
	private boolean follows(Seen kill) {
		return food != null && food.id() == kill.id();
	}

	/** Its stoop's kill, while it has one. */
	private Seen ownKill() {
		Vec3 at = stoop.kill();
		return new Seen(mob.getId(), at.x, at.y, at.z, stoop.killZone(), false, true);
	}

	/** The carcass that lies there as its site tells it, so that all that eat from it know it by one id. */
	private Seen lying(Vec3 at) {
		return site.carcasses(mob.level(), at, ARRIVED).stream().findFirst().orElseGet(() ->
				new Seen(Long.hashCode(BlockPos.containing(at).asLong()), at.x, at.y, at.z, GroundSite.GROUND, false, false));
	}

	/** Whether a carcass, and not a hunter's kill, lies there. */
	private boolean lies(Vec3 at) {
		return !site.carcasses(mob.level(), at, ARRIVED).isEmpty() || carrion.nearest(mob.level(), at, ARRIVED) != null;
	}

	private static Vec3 at(Seen seen) {
		return new Vec3(seen.x(), seen.y(), seen.z());
	}

	/** Where it soars about next: from where it is, but no farther off its rest place than its {@link #RANGE}. */
	private Vec3 overItsRange(double height) {
		Vec3 away = mob.position().subtract(ledge()).multiply(1, 0, 1);
		double most = RANGE * mob.wings().soarRadius();
		Vec3 middle = ledge().add(away.length() > most ? away.scale(most / away.length()) : away);
		return new Vec3(middle.x, height, middle.z);
	}

	private Vec3 ledge() {
		return Vec3.atBottomCenterOf(home);
	}

	/** Whether what lies under it, or over it, is water rather than ground. */
	static boolean overWater(AnimatedMob mob) {
		BlockPos top = mob.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, mob.blockPosition()).below();
		return !mob.level().getFluidState(top).isEmpty();
	}

	/** A place it does not go to now: it gave it up, a threat drove it from there, or the water there is over its head. */
	private boolean avoided(Vec3 place) {
		BlockPos feet = BlockPos.containing(place);
		return avoid != null && avoid.distanceTo(place) <= ARRIVED || shuns(place)
				|| mob.level().isLoaded(feet) && OutOfWater.overHead(mob, feet);
	}

	private boolean shuns(Vec3 place) {
		return threats != null && threats.shuns(place);
	}

	/** Why it does not go to its ledge now. */
	private String ledgeShut() {
		return "its " + routine.flyTo().to() + (shuns(ledge()) ? " is where a threat was" : " is out of reach for now");
	}

	/**
	 * Where a {@code fly_to} or a feed's flight or walk ends now: its ledge, or the nearest carcass at the last think; null
	 * while it avoids the ledge and comes down wherever it can.
	 */
	private @Nullable Vec3 target(Choice choice) {
		if (choice == Choice.GO_TO_FOOD) {
			Vec3 beside = food == null || stoop != null && stoop.kill() != null ? null : besideOthers(at(food));
			return beside != null || food == null ? beside : at(food);
		}
		if (choice == Choice.FOLLOW) {
			return follow.spot();
		}
		if (choice == Choice.WATCH) {
			return watch.place();
		}
		return choice == Choice.FLY_TO_LEDGE && !avoided(ledge()) ? ledge() : null;
	}

	/** On the carcass, or with another there on the nearest free block round it, still at it; null with none free. */
	private @Nullable Vec3 besideOthers(Vec3 carcass) {
		Vec3 nearest = null;
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				Vec3 to = carcass.add(x, 0, z);
				if (!free(to)) {
					continue;
				}
				if (x == 0 && z == 0) {
					return carcass;
				}
				if (nearest == null || to.distanceToSqr(mob.position()) < nearest.distanceToSqr(mob.position())) {
					nearest = to;
				}
			}
		}
		return nearest;
	}

	/**
	 * Whether it can stand there, its head out of any water, with nobody on that place. Of two that come down on it, the
	 * one with the lower id has it.
	 */
	private boolean free(Vec3 to) {
		// A little up, over the carpet or slab edge it may stand on.
		AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(to.add(0, 0.1, 0));
		return mob.level().noCollision(mob, body) && !mob.level().noCollision(mob, body.move(0, -0.5, 0))
				&& !Harm.at(mob, body) && !OutOfWater.overHead(mob, BlockPos.containing(to))
				&& mob.level().getEntitiesOfClass(LivingEntity.class, body.inflate(ELBOW, 0, ELBOW).expandTowards(0, CLEAR, 0), o -> o != mob
						&& o.isAlive() && !o.isSpectator() && (!o.isNoGravity() || o.getId() < mob.getId())).isEmpty();
	}

	/** Sets out for {@code to}, walking there when on the ground. */
	private void aim(Vec3 to) {
		landing = to;
		if (aloft()) {
			return;
		}
		if (dryTo(to)) {
			mob.move(to, walk);
		} else if (mob.wings().isHemmedIn()) {
			giveUp(to);
		} else {
			mob.wings().takeOff();
		}
	}

	/** Whether it walks straight there with its head out of any water. */
	private boolean dryTo(Vec3 to) {
		Vec3 from = mob.position();
		int steps = Mth.ceil(from.distanceTo(to));
		return IntStream.range(0, steps)
				.noneMatch(i -> OutOfWater.overHead(mob, BlockPos.containing(from.lerp(to, (double) i / steps))));
	}

	/** A bout under way: ended when its routine chooses otherwise, or at the end of its hold. */
	private void hold(long dayTime, @Nullable String near) {
		// A neighbour can push it out of reach between decisions, even on the last tick of a bite.
		if (current == Choice.FEED && food != null && at(food).distanceTo(mob.position()) > FlightRoutine.AT_FOOD) {
			mob.cut();
			chooseAfresh();
			reason = "stopped feeding: out of reach";
			return;
		}
		boolean hurry = routine.rest().hurry();
		if (current == Choice.REST && (mob.isHeld() || hurry)) {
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
		// A carcass can disappear between decisions. Check again before crediting the last bite.
		if (mob.thinks() || current == Choice.FEED && holdLeft <= 1) {
			Decision decision = choose(dayTime);
			if (decision.choice() != current) {
				reason = (current == Choice.FEED ? "stopped feeding: " : "rest ended: ") + decision.reason();
				mob.release();
				return;
			}
		}
		if (--holdLeft <= 0) {
			if (current == Choice.FEED) {
				hunger = 0;
				taken = null;
				if (stoop != null) {
					stoop.leaveKill();
				}
			} else {
				tired = 0;
			}
			mob.release();
		}
	}

	/** Whether it stands where it watches from. */
	private boolean perched() {
		return watch != null && watch.there();
	}

	private void leavePerch() {
		if (watch != null) {
			watch.leave();
		}
	}

	private boolean aloft() {
		return mob.wings().flying();
	}

	/** In the air, each tick: round its circle, or on to its landing point and down onto it. */
	private void flyOn() {
		Wings wings = mob.wings();
		if (current == Choice.GO_TO_FOOD && landing != null && food != null
				&& landing.distanceTo(mob.position()) <= LOOKS_AGAIN) {
			// Close to its place it looks each tick: between two thinks another may land there.
			Vec3 to = target(current);
			if (to.distanceTo(landing) > ARRIVED) {
				aim(to);
			}
		}
		if (current == Choice.SOAR) {
			if (--soarLeft <= 0) {
				nextChoice = 0;
				if (watch != null) {
					watch.begin();
				}
			}
			wings.soar(centre, soar.speed);
		} else if (landing != null) {
			switch (wings.land(landing, fly.speed, Wings.CALM)) {
				case LANDED -> {
					// Once may be a slip; twice something keeps it off, as a roof does.
					boolean off = current == Choice.GO_TO_FOOD && landing.distanceTo(mob.position()) > SHORT;
					fellShort = off ? fellShort + 1 : 0;
					if (fellShort > 1) {
						fellShort = 0;
						giveUp(landing);
					} else {
						landed();
					}
				}
				case BLOCKED -> giveUp(landing);
				case FLYING -> {
				}
			}
		} else if (current == Choice.FOLLOW) {
			if (!follow.fly()) {
				reason = follow.reason();
				chooseAfresh();
			}
		} else if (current == Choice.FLY_TO_LEDGE) {
			if (wings.comeDown(fly.speed, Wings.CALM, null)) {
				landed();
			}
		} else {
			wings.coast();
		}
	}

	private void giveUp(Vec3 to) {
		if (current == Choice.FOLLOW) {
			follow.giveUp();
			reason = follow.reason();
			chooseAfresh();
			return;
		}
		reason = "gave up " + (current == Choice.GO_TO_FOOD ? "the carcass"
				: current == Choice.WATCH ? "its perch" : "its " + routine.flyTo().to())
				+ ": found no way to it";
		// Food is null right after a stoop's kill, until it has chosen.
		avoid = food != null && current == Choice.GO_TO_FOOD ? at(food) : to;
		avoidLeft = AVOID;
		leavePerch();
		chooseAfresh();
	}

	/** Its flight is given up. It chooses again next tick, so this tick's reason is seen. */
	private void chooseAfresh() {
		landing = null;
		current = null;
		behaviour = null;
		nextChoice = 2;
	}

	private void landed() {
		boolean atLedge = ledge().distanceTo(mob.position()) <= AT_HOME;
		landing = null;
		if (watch != null && (current == Choice.WATCH || current == Choice.FLY_TO_LEDGE && atLedge)) {
			watch.settle(mob.position());
		}
		reason = current == Choice.FOLLOW ? "landed by its parent" : current == Choice.WATCH ? "landed on a perch"
				: current != Choice.FLY_TO_LEDGE ? "landed by the carcass" : atLedge
				? "landed at its " + routine.flyTo().to() : "came down short of its " + routine.flyTo().to();
		current = null;
		behaviour = null;
		nextChoice = 0;
	}
}
