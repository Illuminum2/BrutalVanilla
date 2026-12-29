package brutalvanilla.kit;

import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, the short flights of an animal that otherwise lives on the ground: away from a threat, to where it feeds,
 * now and then, or a patrol ({@code soar}): it glides a ring round its spawn point and lands again.
 * It picks a landing point, has its {@link Wings} fly there and hands the animal back to {@link GroundRoutine}. It takes
 * off only with open air out of where it stands, over to that point and down to it. The ground routine cannot walk off a tree or a rock,
 * so once calm it flies back to the ground, near by and at a glide (provisional: no plan says how). One whose plan flies
 * into trees now and then lives up there: it stays until it hungers. One whose rest place is a roost
 * also flies up to it ({@link #toRoost}) and stays there while it wants its rest.
 */
public final class AirEscape {
	/**
	 * A plan's flight ({@code tools/air_escape_plan.py}).
	 *
	 * @param speed      blocks per second, its {@code profile.moves.fly} gait's
	 * @param min        the least blocks across to the landing point
	 * @param intoTree   it lands on a tree or a roost if one is in reach
	 * @param within     {@code starts.threat_within} in blocks, 0 without one
	 * @param hurtTicks  {@code starts.hurt} in ticks, 0 without one
	 * @param minutes    {@code starts.now_and_then}, 0 for a flight from a threat
	 * @param groundOnly not from a threat in the air
	 * @param hungerAbove the hunger that starts a flight to {@code zone}, unused without one
	 * @param zone       the zone it lands in, and never starts from, null for a flight to plain ground or a tree
	 * @param patrol     it glides a ring before it lands, null for the others
	 */
	public record Flight(String name, String gait, float speed, double min, double max, boolean intoTree, double within,
			int hurtTicks, double minutes, boolean sendsAlarm, boolean groundOnly, double hungerAbove,
			@Nullable String zone, @Nullable Patrol patrol) {
		public Flight(String name, String gait, float speed, double min, double max, boolean intoTree, double within,
				int hurtTicks, double minutes, boolean sendsAlarm, boolean groundOnly, double hungerAbove,
				@Nullable String zone) {
			this(name, gait, speed, min, max, intoTree, within, hurtTicks, minutes, sendsAlarm, groundOnly, hungerAbove,
					zone, null);
		}

		public Flight(String name, String gait, float speed, double min, double max, boolean intoTree, double within,
				int hurtTicks, double minutes, boolean sendsAlarm, boolean groundOnly) {
			this(name, gait, speed, min, max, intoTree, within, hurtTicks, minutes, sendsAlarm, groundOnly, 0, null);
		}

		/** A plan's {@code soar}: this flight is then how it lands. */
		public Flight patrolling(double height, int minTicks, int maxTicks, double hungerAbove, Gate when) {
			return new Flight(name, gait, speed, min, max, intoTree, within, hurtTicks, minutes, sendsAlarm, groundOnly,
					this.hungerAbove, zone,
					new Patrol(height, minTicks, maxTicks, hungerAbove, when));
		}

		boolean flees(double threat, boolean aerial, int sinceHurt) {
			return !(groundOnly && aerial) && (within > 0 && threat <= within || sinceHurt < hurtTicks);
		}
	}

	/**
	 * A patrol, from a plan's {@code soar}.
	 *
	 * @param height   blocks above the ground or water under each point of the ring
	 * @param minTicks how long it glides before it looks for a landing point, at least and at most
	 */
	public record Patrol(double height, int minTicks, int maxTicks, double hungerAbove, Gate when) {}

	private static final int SECOND = 20;
	/** Ticks after any flight before a patrol may start. Provisional: no plan or template gives a pause. */
	private static final int PAUSE = 120 * SECOND;
	private static final int THINK = 10;
	/** Ticks between two looks for a zone to fly to: it looks far, so not often. Provisional. */
	private static final int LOOK = 5 * SECOND;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/**
	 * Blocks above the higher end, or above the highest thing between ({@link #wayOver}), at which there must be open air
	 * across, tried in this order. Provisional.
	 */
	private static final double[] LIFTS = {FlightDriver.CLEAR, FlightDriver.CLEAR + 3, FlightDriver.CLEAR + 6};
	/** Bearings off straight away from the threat, in degrees: the nearest to straight first. */
	private static final double[] AWAY = {0, 22.5, -22.5, 45, -45, 67.5, -67.5, 90, -90};
	/** Distances tried along a bearing. */
	private static final int STEPS = 12;
	/** The least blocks across of a flight cut short, for want of a landing point as far off as planned. Provisional. */
	private static final double LEAST = 4;
	/** How far above and below its feet a landing point under a canopy may lie. */
	private static final int UNDER_UP = 2, UNDER_DOWN = 4;

	/** Blocks it walks down at one step. */
	private static final int DROP = 3;
	/** The most blocks to stand on of a height it flies down from. Provisional. */
	private static final int SMALL = 24;
	/** Blocks across to the ground it comes down to, if there is any so near: its roost and its home are there. */
	private static final double NEAR = 16;
	/** The same where it first goes so many blocks up, over the crowns round it. */
	private static final double FURTHER = 28, OVER = 3;
	/** Roosts a look tries for a clear way. */
	private static final int ROOSTS = 24;
	/** Blocks round a landing point in which it notices who else comes down to it. */
	private static final double SEES_LANDING = 24;
	/** Blocks from a taken landing point to the furthest it moves aside to. */
	private static final double BESIDE = 4;
	/** The columns a look for a roost goes through, the nearest first. */
	private static final List<BlockPos> COLUMNS = BlockPos.betweenClosedStream(-(int) NEAR, 0, -(int) NEAR, (int) NEAR, 0,
			(int) NEAR).map(BlockPos::immutable).sorted(Comparator.comparingDouble(at -> at.distSqr(BlockPos.ZERO))).toList();
	private static final double NO_FOOT = Double.MAX_VALUE;
	/** Places on the ground near it that it looks at for a free line down. */
	private static final int LOOKS = 24;
	/** Places it looks for a way over the crowns to: the best for its glide, and as many of the others at random. */
	private static final int WAYS = 24;
	/** Blocks it goes over the ground for each it comes down, to need no circle. */
	private static final double GLIDES = 3;
	/** Turning right round to a place to come down to weighs as much as one this share further from a straight glide. */
	private static final double TURNS = 0.5;
	/** A side way out of or in to a place under a crown: so many blocks off and up. */
	private static final double OUT = 6, OUT_UP = 3;
	/** Blocks under the top of a crown in which it looks for a bough. */
	private static final int BOUGHS = 12;
	/** Landings it finds no way to in one flight before it takes any ground it can reach (estimate). */
	private static final int GIVES_UP = 2;

	private final List<Flight> flights;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final Random random;
	private final double alarmRange;
	private final boolean roosts;
	/** Its plan flies into trees now and then: it stays up there when calm. */
	private final boolean livesInTrees;
	private @Nullable Flight flying;
	/** Which roosts suit it on its flight up to one, until it has looked for another once; else null. */
	private @Nullable Predicate<BlockPos> roosting;
	/** Where it lands, null while it soars or has yet to find a place. */
	private @Nullable Vec3 landing;
	/** It found no way to its landing, how often in this flight; and whether it now takes any ground it can reach. */
	private int blocked;
	private boolean comesDown;
	private boolean fleeing;
	private int wait;
	private int nextLook;
	/** When its next flight now and then is due: drawn ahead, as it may be free of all else for a tick at a time only. */
	private int nextAbout;
	private int nextRoost;
	private int answeredHit = -1;
	/** It came down since {@link #foot} last found that it can walk off; so at first, as a saved one may stand anywhere. */
	private boolean landed = true;
	/** The centre of a patrol's ring, its spawn point. */
	private final Vec3 home;
	private int nextPatrol;
	/** Ticks of the patrol left to glide. */
	private int patrolLeft;
	private @Nullable String reason;

	/** @param roosts its plan's rest place is a roost */
	public AirEscape(List<Flight> flights, AnimatedMob mob, GroundSite site, Random random, double alarmRange,
			boolean roosts) {
		this.flights = flights;
		this.mob = mob;
		this.site = site;
		this.random = random;
		this.alarmRange = alarmRange;
		home = mob.isNoGravity() ? below() : mob.position();
		this.roosts = roosts;
		livesInTrees = flights.stream().anyMatch(f -> f.minutes > 0 && f.intoTree);
		drawAbout();
		// The flight is not saved, but that it had no gravity is: one loaded aloft comes down where it is.
		if (mob.isNoGravity() && !flights.isEmpty()) {
			flying = flights.getFirst();
			reason = flying.name + ": coming down after a reload";
			mob.wings().takeOff();
		}
	}

	/** The first flight in plan order that this threat or hit starts, null with none. */
	public static @Nullable Flight due(List<Flight> flights, double threat, boolean aerial, int sinceHurt) {
		return flights.stream().filter(f -> f.flees(threat, aerial, sinceHurt)).findFirst().orElse(null);
	}

	/** The flight under way, null on the ground. */
	public @Nullable String behaviour() {
		return flying == null ? null : flying.name;
	}

	public @Nullable String gait() {
		return flying == null ? null : flying.gait;
	}

	/** Why it flies, or why it cannot; null when it has nothing to say. */
	public @Nullable String reason() {
		return reason;
	}

	/** Ends a flight at once: it falls. */
	public void stop() {
		mob.wings().stop();
		landed();
	}

	private void landed() {
		flying = null;
		roosting = null;
		reason = null;
		landed = true;
		nextPatrol = mob.tickCount + PAUSE;
		drawAbout();
	}

	/** Draws when it next flies now and then: at any time alike, so often on average as its plan says. */
	private void drawAbout() {
		flights.stream().filter(f -> f.minutes > 0).findFirst().ifPresent(f -> nextAbout = mob.tickCount
				+ (int) (-Math.log(1 - random.nextDouble()) * f.minutes * 60 * SECOND));
	}

	/** Whether it glides its ring, when the routine goes on sensing threats for it. */
	public boolean patrolling() {
		return flying != null && flying.patrol != null;
	}

	/**
	 * Starts a plan's patrol if one is due; the routine asks when it has nothing better to do than walk about. True if
	 * it took off.
	 */
	public boolean patrol(double hunger, Phase now, Runnable makeWay) {
		Flight due = mob.isYoung() || wait > 0 || mob.tickCount < nextPatrol ? null : flights.stream()
				.filter(f -> f.patrol != null && hunger > f.patrol.hungerAbove && f.patrol.when.open(now))
				.findFirst().orElse(null);
		if (due == null) {
			return false;
		}
		if (!mob.level().canSeeSky(mob.blockPosition())) {
			wait = THINK;
			return false;
		}
		patrolLeft = due.patrol.minTicks + random.nextInt(due.patrol.maxTicks - due.patrol.minTicks + 1);
		makeWay.run();
		takeOff(due, null, false);
		reason = due.name + ": hungry, looking about";
		return true;
	}

	/**
	 * Flies up to the nearest roost within its flight's {@code max}, in a straight line, that has room for it and a clear
	 * way; the routine asks when it wants its rest and walks to none. True if it took off.
	 * shortcut: it knows only the top of each column, so a bough below others is no roost it flies to.
	 */
	public boolean toRoost(Predicate<BlockPos> suits, String why, Runnable makeWay) {
		Flight flight = !roosts || wait > 0 || mob.tickCount < nextRoost ? null
				: flights.stream().filter(Flight::intoTree).findFirst()
						.or(() -> flights.stream().filter(f -> f.patrol == null).findFirst()).orElse(null);
		if (flight == null) {
			return false;
		}
		nextRoost = mob.tickCount + LOOK;
		Vec3 up = findRoost(flight, suits);
		if (up == null) {
			return false;
		}
		makeWay.run();
		takeOff(unhurried(flight), up, false);
		roosting = suits;
		reason = flight.name + ": " + why + ", up to its roost";
		return true;
	}

	private @Nullable Vec3 findRoost(Flight flight, Predicate<BlockPos> suits) {
		Map<Double, Optional<Vec3>> rises = new HashMap<>();
		return COLUMNS.stream().map(at -> landingAt(mob.getX() + at.getX(), mob.getZ() + at.getZ(), true))
				.filter(to -> to != null && to.distanceTo(mob.position()) <= flight.max)
				.filter(to -> roost(BlockPos.containing(to)) && suits.test(BlockPos.containing(to)))
				.limit(ROOSTS).filter(to -> !taken(to, true)).map(to -> up(to, rises)).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** The way up to a roost: from the ground at a flutter if it is close, else as to any place. */
	private @Nullable Vec3 up(Vec3 to, Map<Double, Optional<Vec3>> rises) {
		Wings wings = mob.wings();
		return flying != null || !wings.isCloseUnder(to) ? way(to, rises) : wings.fluttersTo(to) ? to : null;
	}

	/**
	 * Every tick of the routine; true while a flight owns the animal.
	 *
	 * @param threat  the threat the routine last sensed, null with none
	 * @param calm    it answers no threat: a sleeper the routine has not woken is calm
	 * @param hunger  what it may fly to its feed for, 0 while something else comes first
	 * @param hungers whether it wants food now, which brings one that lives in trees down
	 * @param rests   it wants its rest more than its food, so it stays on its roost
	 * @param makeWay drops what it does on the ground, before it takes off
	 */
	public boolean tick(@Nullable LivingEntity threat, boolean calm, double hunger, BooleanSupplier hungers,
			boolean rests, Runnable makeWay) {
		if (!mob.isAlive()) {
			if (flying != null) {
				stop();
			}
			return false;
		}
		if (flying != null) {
			// A patrol is long: a threat that starts a flight takes over from it.
			if (!patrolling() || !fleeFromAloft(threat)) {
				flyOn();
			}
			return true;
		}
		if (wait > 0) {
			wait--;
			return false;
		}
		reason = null;
		Flight flight;
		Vec3 danger = null;
		double below = NO_FOOT;
		boolean down = false;
		String why;
		if (!calm) {
			if (threat == null || !threat.isAlive()) {
				return false;
			}
			double distance = mob.distanceTo(threat);
			int sinceHurt = sinceHurt();
			flight = due(flights, distance, GroundRoutine.aerial(threat), sinceHurt);
			if (flight == null) {
				return false;
			}
			danger = threat.position();
			why = String.format(Locale.ROOT, "%s: %s at %.1f", flight.name,
					EntityType.getKey(threat.getType()).getPath(), distance);
		} else if (mob.action() != null || mob.hasWaiting() || !mob.onGround() && !mob.isInWater()) {
			return false;
		} else if ((flight = toFeed(hunger)) != null) {
			why = flight.name + ": hungry";
		} else if (!(livesInTrees && inTree() && !hungers.getAsBoolean()) && perched(rests)) {
			down = true;
			flight = unhurried(flights.stream().filter(Flight::intoTree).findFirst().orElseGet(flights::getFirst));
			why = flight.name + ": calm, back to the ground";
		} else if (!(livesInTrees && inTree()) && !flights.isEmpty() && (below = foot(rests)) < NO_FOOT) {
			down = true;
			flight = unhurried(flights.getFirst());
			why = flight.name + ": calm, down from where it cannot walk off";
		} else {
			flight = mob.tickCount < nextAbout || hungers.getAsBoolean() ? null
					: flights.stream().filter(f -> f.minutes > 0).findFirst().orElse(null);
			if (flight == null) {
				return false;
			}
			// If it finds no place now, it looks again after a while.
			nextAbout = mob.tickCount + LOOK;
			why = flight.name + ": now and then";
		}
		Vec3 found = flight.zone != null ? findZone(flight) : danger != null ? find(flight, danger)
				: down ? findDown(flight, below) : findPlanned(flight, null, below);
		if (found == null) {
			reason = why + ", but no landing point";
			wait = THINK;
			return false;
		}
		makeWay.run();
		if (mob.action() != null) {
			// Out of any action first, as before a run.
			reason = why;
			return true;
		}
		takeOff(flight, found, danger != null);
		reason = why;
		return true;
	}

	/** Switches from a patrol to the flight this threat starts; false with none, or no way. */
	private boolean fleeFromAloft(@Nullable LivingEntity threat) {
		if (threat == null || !threat.isAlive() || !mob.thinks()) {
			return false;
		}
		Flight flight = due(flights, mob.distanceTo(threat), GroundRoutine.aerial(threat), sinceHurt());
		Vec3 found = flight == null ? null : find(flight, threat.position());
		if (found == null) {
			return false;
		}
		takeOff(flight, found, true);
		reason = flight.name + ": " + EntityType.getKey(threat.getType()).getPath() + " while patrolling";
		return true;
	}

	private void takeOff(Flight flight, @Nullable Vec3 to, boolean flees) {
		answeredHit = mob.getLastHurtByMobTimestamp();
		flying = flight;
		landing = to;
		blocked = 0;
		comesDown = false;
		fleeing = flees;
		if (flees) {
			mob.wings().flush();
		} else {
			mob.wings().takeOff();
		}
		if (flight.sendsAlarm) {
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(alarmRange), o -> o != mob)
					.forEach(o -> o.hear(GroundRoutine.ALARM, mob));
		}
	}

	/** The ground under it. */
	Vec3 below() {
		int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ());
		return new Vec3(mob.getX(), Math.min(ground, mob.getY()), mob.getZ());
	}

	private void flyOn() {
		Wings wings = mob.wings();
		boolean soars = patrolling() && --patrolLeft > 0;
		if (blocked >= GIVES_UP && comesDown && !wings.comesDown() && mob.thinks()) {
			// No ground in its reach either, as over a lake: a tree or a roost farther off will do again.
			blocked = 0;
		}
		// findZone checked a way over the rim, even when no straight climb leads out.
		// Let Wings try that landing until it gets there or reports it blocked.
		boolean toFeed = flying.zone != null && landing != null && blocked == 0;
		if (!toFeed && wings.isHemmedIn() || blocked >= GIVES_UP) {
			landing = null;
			comesDown = true;
		} else if (!soars && landing == null && !wings.comesDown() && mob.thinks()) {
			landing = findAgain();
			comesDown = landing == null;
		} else if (landing != null && mob.thinks() && taken(landing)) {
			landing = beside(landing);
		}
		if (soars) {
			wings.soar(home.add(0, flying.patrol.height, 0), flying.speed);
		} else if (landing == null && !comesDown) {
			wings.coast();
		} else if (landing == null) {
			if (wings.comeDown(flying.speed, fleeing ? Wings.HARD : Wings.CALM, null)) {
				landed();
			}
		} else {
			switch (wings.land(landing, flying.speed, fleeing ? Wings.HARD : Wings.CALM)) {
				case LANDED -> landed();
				case BLOCKED -> {
					// Something came in its way: it looks for another place.
					landing = null;
					blocked++;
				}
				case FLYING -> {
					if (wings.comesRound() && !fleeing && flying.patrol == null && mob.thinks()
							&& !roost(BlockPos.containing(landing))) {
						// Any ground will do: rather than go round again among trees, it takes some it can glide to.
						Vec3 other = inSight(unhurried(flying), NO_FOOT);
						landing = other == null ? landing : other;
					}
				}
			}
		}
	}

	/** From the air, where it lands: after a patrol as far off as planned, else at another roost if it was after one, or near by. */
	private @Nullable Vec3 findAgain() {
		if (flying.patrol != null) {
			return findPlanned(flying, null, NO_FOOT);
		}
		Predicate<BlockPos> suits = roosting;
		roosting = null;
		Vec3 roost = suits == null ? null : findRoost(flying, suits);
		Vec3 tree = roost == null && flying.intoTree ? findPlanned(flying, null, NO_FOOT) : roost;
		return tree == null ? findDown(unhurried(flying), NO_FOOT) : tree;
	}

	/** Whether another stands where it would land, or one that has the first claim comes down there. */
	private boolean taken(Vec3 at) {
		return taken(at, false);
	}

	/** @param claimed whether any other on its way there has the claim, as when this one has yet to set out */
	private boolean taken(Vec3 at, boolean claimed) {
		var body = mob.getBoundingBox().move(at.subtract(mob.position()));
		return !mob.level().getEntitiesOfClass(AnimatedMob.class, body.inflate(SEES_LANDING), o -> o != mob && o.isAlive()
				&& ((claimed || o.getId() < mob.getId()) && o.landsAt(at)
						|| !o.isNoGravity() && o.getBoundingBox().intersects(body))).isEmpty();
	}

	/** The nearest free landing point next to a taken one, on the same crown or ground; null with none. */
	private @Nullable Vec3 beside(Vec3 taken) {
		boolean tree = roost(BlockPos.containing(taken));
		return COLUMNS.stream().filter(at -> at.distSqr(BlockPos.ZERO) <= BESIDE * BESIDE)
				.map(at -> landingAt(taken.x + at.getX(), taken.z + at.getZ(), tree))
				.filter(to -> to != null && Math.abs(to.y - taken.y) <= 1 && !taken(to)).findFirst().orElse(null);
	}

	/**
	 * A landing point {@code min} to {@code max} blocks across with a clear way to it: a tree or roost first for a flight
	 * into one, else ground. From a threat it lies further from it than the animal does now. Null with none.
	 * From a threat, one nearer than {@code min} is better than none ({@link #findNearer}).
	 * shortcut: samples bearings and distances rather than every block, so a lone small tree may be missed.
	 */
	private @Nullable Vec3 find(Flight flight, Vec3 danger) {
		Vec3 planned = findPlanned(flight, danger, NO_FOOT);
		return planned == null ? findNearer(flight, danger) : planned;
	}

	/**
	 * On a small island, in a clearing or below a closed canopy: the farthest landing point short of {@code min}, further
	 * from the threat than the animal is now. Under a canopy that is the ground below it.
	 */
	private @Nullable Vec3 findNearer(Flight flight, Vec3 danger) {
		Vec3 from = mob.position();
		double away = Math.atan2(from.z - danger.z, from.x - danger.x);
		Map<Double, Optional<Vec3>> rises = new HashMap<>();
		for (double d = flight.min - 1; d >= LEAST; d--) {
			for (double turn : AWAY) {
				double angle = away + Math.toRadians(turn);
				double x = from.x + Math.cos(angle) * d, z = from.z + Math.sin(angle) * d;
				Vec3 to = flight.intoTree ? landingAt(x, z, true) : null;
				if (to == null) {
					to = landingAt(x, z, false);
				}
				Vec3 way = to == null ? null : away(to, danger, rises);
				if (way == null && (to = under(x, z)) != null) {
					way = away(to, danger, rises);
				}
				if (way != null) {
					return way;
				}
			}
		}
		return null;
	}

	/** The way there if it leads further from the threat, else null. */
	private @Nullable Vec3 away(Vec3 to, Vec3 danger, Map<Double, Optional<Vec3>> rises) {
		return across(to, danger) <= across(mob.position(), danger) ? null : way(to, rises);
	}

	/**
	 * The ground near it that it glides down to with the least turning, else any its flight reaches. With none near in
	 * sight it has to go over the crowns first, from where a glide takes it further.
	 */
	private @Nullable Vec3 findDown(Flight flight, double below) {
		Vec3 seen = inSight(flight, below);
		if (seen != null) {
			return seen;
		}
		Map<Double, Optional<Vec3>> rises = new HashMap<>();
		List<Vec3> spots = downBy(flight.min, Math.max(NEAR, Math.min(flight.max, FURTHER)), OVER, below);
		if (spots.size() > WAYS) {
			// Others at each look, so that one whose best places all lie behind something gets down in the end.
			Collections.shuffle(spots.subList(WAYS, spots.size()), random);
		}
		Vec3 near = spots.stream().limit(2 * WAYS).map(to -> way(to, rises)).filter(Objects::nonNull).findFirst().orElse(null);
		return near == null && flight.max > NEAR ? findPlanned(flight, null, below, flight.max) : near;
	}

	/** The ground near it with a free line down that it glides to with the least turning; null with none. */
	private @Nullable Vec3 inSight(Flight flight, double below) {
		Vec3 from = mob.position();
		return downBy(flight.min, NEAR, 0, below).stream().limit(LOOKS).filter(to -> clear(from, to)).findFirst()
				.orElse(null);
	}

	/** Places on the ground between two distances, those first that suit a glide from so far over it best. */
	private List<Vec3> downBy(double nearest, double furthest, double over, double below) {
		Vec3 from = mob.position();
		List<Vec3> spots = new ArrayList<>();
		for (int i = 0; i < 16; i++) {
			double angle = i * Math.PI / 8;
			for (double d = nearest; d <= furthest; d++) {
				Vec3 to = landingAt(from.x + Math.cos(angle) * d, from.z + Math.sin(angle) * d, false);
				if (to != null && to.y < below) {
					spots.add(to);
				}
			}
		}
		spots.sort(Comparator.comparingDouble(to -> offGlide(to, over)));
		return spots;
	}

	/** How little a place suits a glide straight ahead down to it from so far over it. */
	private double offGlide(Vec3 to, double over) {
		double glide = Math.max(GLIDES * (mob.getY() + over - to.y), 1);
		return Math.abs(across(mob.position(), to) - glide) / glide + TURNS * Math.abs(mob.wings().off(to)) / Math.PI;
	}

	private @Nullable Vec3 findPlanned(Flight flight, @Nullable Vec3 danger, double below) {
		return findPlanned(flight, danger, below, flight.max);
	}

	/**
	 * One that flees takes a place high above it, which it would have to circle up to before the threat, only for want of
	 * another.
	 *
	 * @param below its landing point lies lower than this
	 */
	private @Nullable Vec3 findPlanned(Flight flight, @Nullable Vec3 danger, double below, double max) {
		Vec3 from = mob.position();
		double away = danger == null ? random.nextDouble() * 360
				: Math.toDegrees(Math.atan2(from.z - danger.z, from.x - danger.x));
		double[] turns = AWAY;
		if (danger == null) {
			turns = new double[16];
			for (int i = 0; i < turns.length; i++) {
				turns[i] = i * 22.5;
			}
		}
		double step = Math.max(1, (max - flight.min) / STEPS);
		int count = (int) ((max - flight.min) / step) + 1;
		int first = random.nextInt(count);
		// The air over it is the same for every landing point with that crossing height.
		Map<Double, Optional<Vec3>> rises = new HashMap<>();
		// One that lives in the trees does not go down for want of another tree.
		boolean stays = flying == null && danger == null && flight.minutes > 0 && inTree();
		for (boolean trees : flight.intoTree ? stays ? new boolean[] {true} : new boolean[] {true, false}
				: new boolean[] {false}) {
			Vec3 high = null;
			for (double turn : turns) {
				double angle = Math.toRadians(away + turn);
				for (int i = 0; i < count; i++) {
					double d = flight.min + (first + i) % count * step;
					double x = from.x + Math.cos(angle) * d, z = from.z + Math.sin(angle) * d;
					Vec3 bough = trees && random.nextBoolean() ? bough(x, z) : null;
					Vec3 to = bough == null ? landingAt(x, z, trees) : bough;
					if (to == null || to.y >= below || danger != null && across(to, danger) <= across(from, danger)) {
						continue;
					}
					// The middle of the block may be a little nearer or further than the point sampled.
					double off = across(from, to);
					if (off < flight.min - 0.75 || off > max + 0.75) {
						continue;
					}
					boolean circles = danger != null && !mob.wings().climbsStraightTo(to);
					if (circles && high != null) {
						continue;
					}
					Vec3 way = way(to, rises);
					if (way != null && !circles) {
						return way;
					}
					high = way == null ? high : way;
				}
			}
			if (high != null) {
				return high;
			}
		}
		return null;
	}

	/** The flight to its feeding zone that is due now, null with none. */
	private @Nullable Flight toFeed(double hunger) {
		if (mob.tickCount < nextLook) {
			return null;
		}
		Flight due = flights.stream().filter(f -> f.zone != null && hunger > f.hungerAbove
				&& !f.zone.equals(zoneAt(mob.position()))).findFirst().orElse(null);
		if (due != null) {
			// Counted from a look, as its free moments between two actions may last only a tick.
			nextLook = mob.tickCount + LOOK;
		}
		return due;
	}

	/**
	 * The nearest landing point in the flight's zone with a clear way to it, null with none. Only when none has a low way
	 * does it climb over what lies between, if it has the room to: it goes up in circles.
	 * shortcut: samples bearings, turned anew at each look, so it may find a small far pond only after some looks.
	 */
	private @Nullable Vec3 findZone(Flight flight) {
		double turn = random.nextDouble() * Math.PI / 8;
		Map<Double, Optional<Vec3>> rises = new HashMap<>();
		Vec3 low = findZone(flight, turn, false, rises);
		return low == null && mob.wings().hasRoomToWind() ? findZone(flight, turn, true, rises) : low;
	}

	/** @param high it looks for a way over what lies between ({@link #wayOver}) */
	private @Nullable Vec3 findZone(Flight flight, double turn, boolean high, Map<Double, Optional<Vec3>> rises) {
		Vec3 from = mob.position();
		Level level = mob.level();
		for (double d = flight.min; d <= flight.max; d++) {
			for (int i = 0; i < 16; i++) {
				double angle = turn + i * Math.PI / 8;
				int x = Mth.floor(from.x + Math.cos(angle) * d), z = Mth.floor(from.z + Math.sin(angle) * d);
				int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
				Vec3 to = Vec3.atBottomCenterOf(new BlockPos(x, y, z));
				Vec3 way = y <= level.getMinY() || !flight.zone.equals(zoneAt(to)) ? null
						: high ? wayOver(to, rises) : way(to, rises);
				if (way != null) {
					return way;
				}
			}
		}
		return null;
	}

	private String zoneAt(Vec3 at) {
		return Wading.standingAt(mob, at, site);
	}

	/**
	 * The landing point if there is open air up out of here, across and down to it, else null. Its {@link Wings} find
	 * their own way through that air. {@code rises}: where it comes out at the heights above it already looked at.
	 */
	private @Nullable Vec3 way(Vec3 to, Map<Double, Optional<Vec3>> rises) {
		return way(to, Math.max(mob.getY(), to.y), rises);
	}

	/**
	 * As {@link #way}, but above the highest thing between, such as a ridge or a wood: a hungry bird has the time to climb
	 * as high as that, and from the same spot it would never find another way.
	 */
	private @Nullable Vec3 wayOver(Vec3 to, Map<Double, Optional<Vec3>> rises) {
		Vec3 from = mob.position();
		double ends = Math.max(from.y, to.y), top = ends;
		int steps = (int) Math.ceil(across(from, to) * 2);
		for (int i = 0; i <= steps; i++) {
			Vec3 at = from.lerp(to, steps == 0 ? 0 : (double) i / steps);
			top = Math.max(top, mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z)));
		}
		return top > ends ? way(to, top, rises) : null;
	}

	/** @param base the height it crosses above, by one of {@link #LIFTS} */
	private @Nullable Vec3 way(Vec3 to, double base, Map<Double, Optional<Vec3>> rises) {
		Vec3 from = mob.position();
		for (double lift : LIFTS) {
			double cruise = base + lift;
			Vec3 up = rises.computeIfAbsent(cruise, height -> Optional.ofNullable(open(from, height))).orElse(null);
			Vec3 over = up == null ? null : open(to, cruise);
			if (over != null && clear(up, over)) {
				return to;
			}
		}
		return null;
	}

	/** At that height, the open air straight above a place or, under a crown, a little to a side of it; null with none. */
	private @Nullable Vec3 open(Vec3 place, double height) {
		Vec3 above = new Vec3(place.x, height, place.z);
		if (clear(place, above)) {
			return above;
		}
		for (int i = 0; i < 8; i++) {
			double side = i * Math.PI / 4;
			Vec3 out = place.add(Math.cos(side) * OUT, OUT_UP, Math.sin(side) * OUT);
			Vec3 over = new Vec3(out.x, Math.max(height, out.y), out.z);
			if (clear(place, out) && clear(out, over)) {
				return over;
			}
		}
		return null;
	}

	/** Where it would stand in this column: on a tree or roost, or on plain ground; null if not that or out of reach. */
	private @Nullable Vec3 landingAt(double x, double z, boolean tree) {
		Level level = mob.level();
		int bx = Mth.floor(x), bz = Mth.floor(z);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
		BlockPos feet = new BlockPos(bx, y, bz);
		if (y <= level.getMinY() || !level.getFluidState(feet).isEmpty() || !mob.wings().reaches(x, z)) {
			return null;
		}
		BlockState below = level.getBlockState(feet.below());
		boolean wood = below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS);
		boolean fits = tree ? wood || roost(feet)
				: !wood && below.isFaceSturdy(level, feet.below(), Direction.UP);
		return fits && !harms(feet) ? Vec3.atBottomCenterOf(feet) : null;
	}

	private boolean harms(BlockPos feet) {
		return Harm.at(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(feet)));
	}

	/** The highest bough or tier of leaves under the top of this column's crown that it fits on; null with none. */
	private @Nullable Vec3 bough(double x, double z) {
		Vec3 top = landingAt(x, z, true);
		if (top == null) {
			return null;
		}
		BlockPos feet = BlockPos.containing(top);
		for (int down = 2; down <= BOUGHS; down++) {
			BlockPos at = feet.below(down);
			BlockState below = mob.level().getBlockState(at.below());
			Vec3 to = Vec3.atBottomCenterOf(at);
			if ((below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS)) && mob.level().getFluidState(at).isEmpty()
					&& clear(to, to)) {
				return to;
			}
		}
		return null;
	}

	/** Ground in this column at about its own height, with something above it that hides it from the sky; null if none. */
	private @Nullable Vec3 under(double x, double z) {
		Level level = mob.level();
		BlockPos.MutableBlockPos feet = new BlockPos.MutableBlockPos(Mth.floor(x), 0, Mth.floor(z));
		for (int y = mob.getBlockY() + UNDER_UP; y >= mob.getBlockY() - UNDER_DOWN; y--) {
			feet.setY(y);
			if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getFluidState(feet).isEmpty()
					&& level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) && !harms(feet)) {
				return Vec3.atBottomCenterOf(feet);
			}
		}
		return null;
	}

	private boolean roost(BlockPos feet) {
		GroundRestPlace.Observation at = site.place(mob.level(), feet);
		return at != null && at.place().equals("roost");
	}

	/**
	 * Up a tree and not on a roost where it may stay to sleep. One that flies into no tree may walk over a log, so only
	 * leaves are a tree to it. A low roost it walked up to it also walks down from.
	 */
	private boolean perched(boolean rests) {
		BlockState below = standsOn();
		boolean trees = flights.stream().anyMatch(Flight::intoTree);
		return (below.is(BlockTags.LEAVES) && (trees || roosts && !flights.isEmpty()) || below.is(BlockTags.LOGS) && trees)
				&& !(roost(mob.blockPosition()) && (rests || !roosts || walksDown()));
	}

	private boolean inTree() {
		BlockState below = standsOn();
		return below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS);
	}

	/** What it stands on: snow or the lab's carpet may lie on a crown. */
	private BlockState standsOn() {
		BlockPos on = mob.getOnPos();
		return mob.level().getBlockState(on.equals(mob.blockPosition()) ? on.below() : on);
	}

	/** A few steps of a block take it from the tree it is on to the ground. */
	private boolean walksDown() {
		Set<BlockPos> crown = new HashSet<>(List.of(mob.blockPosition()));
		Deque<BlockPos> open = new ArrayDeque<>(crown);
		while (!open.isEmpty() && crown.size() <= SMALL) {
			BlockPos at = open.remove();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos to = step(at, side, 1);
				if (to == null) {
					continue;
				}
				BlockState below = mob.level().getBlockState(to.below());
				if (!below.is(BlockTags.LEAVES) && !below.is(BlockTags.LOGS)) {
					return true;
				}
				if (crown.add(to)) {
					open.add(to);
				}
			}
		}
		return false;
	}

	/** Where it stands or swims after one step to that side, up a block or down {@code drop}; null if it cannot. */
	private @Nullable BlockPos step(BlockPos at, Direction side, int drop) {
		for (int dy = 1; dy >= -drop; dy--) {
			BlockPos to = at.relative(side).above(dy);
			if (unknownOrWet(to)) {
				return to;
			}
			if (!free(to)) {
				if (dy <= 0) {
					return null;
				}
			} else if (!free(to.below())) {
				return to;
			}
		}
		return null;
	}

	private boolean unknownOrWet(BlockPos pos) {
		return !mob.level().hasChunkAt(pos) || !mob.level().getFluidState(pos).isEmpty();
	}

	/** This flight with nothing to flee from and no alarm: to its roost, or to the ground once it is calm. */
	private static Flight unhurried(Flight flight) {
		return new Flight(flight.name, flight.gait, flight.speed, 1, flight.max, false, 0, 0, 0, false, false);
	}

	/**
	 * Below which height the ground round it lies, when it stands on a small height with no way to walk off, such as a
	 * rock; {@link #NO_FOOT} when it can walk or swim off or rests at a place there. Asked once after each landing, and
	 * again only while it cannot get down.
	 */
	private double foot(boolean rests) {
		Level level = mob.level();
		BlockPos start = mob.blockPosition();
		if (!landed || roosts && rests && roost(start)) {
			return NO_FOOT;
		}
		Set<BlockPos> top = new HashSet<>(List.of(start));
		Deque<BlockPos> open = new ArrayDeque<>(top);
		int lowest = start.getY();
		while (!open.isEmpty()) {
			BlockPos at = open.remove();
			lowest = Math.min(lowest, at.getY());
			// Its roost is no place to stay once it has slept.
			if (site.place(level, at) != null && !(roosts && roost(at))) {
				landed = false;
				return NO_FOOT;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos to = step(at, side, DROP);
				if (to == null) {
					continue;
				}
				if (unknownOrWet(to) || top.size() > SMALL) {
					landed = false;
					return NO_FOOT;
				}
				if (top.add(to)) {
					open.add(to);
				}
			}
		}
		return lowest - DROP;
	}

	/** Nothing there that it could not stand in: a carpet is no obstacle. */
	private boolean free(BlockPos pos) {
		return mob.level().getBlockState(pos).getCollisionShape(mob.level(), pos).max(Direction.Axis.Y) <= 0.5;
	}

	/** Its body passes from a to b, a little above what it lands on. */
	private boolean clear(Vec3 a, Vec3 b) {
		int steps = (int) Math.ceil(a.distanceTo(b) * 2);
		for (int i = 0; i <= steps; i++) {
			Vec3 at = a.lerp(b, steps == 0 ? 0 : (double) i / steps).subtract(mob.position());
			AABB body = mob.getBoundingBox().move(at.x, at.y + 0.1, at.z);
			if (!mob.level().noCollision(mob, body) || Harm.kills(mob, body)) {
				return false;
			}
		}
		return true;
	}

	private static double across(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** Ticks since a hit no flight has answered yet; NEVER without one. */
	private int sinceHurt() {
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}
}
