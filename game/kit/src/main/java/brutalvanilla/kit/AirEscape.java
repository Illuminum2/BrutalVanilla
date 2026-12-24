package brutalvanilla.kit;

import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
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
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, the short flights of an animal that otherwise lives on the ground: away from a threat, to where it feeds,
 * now and then, or a patrol ({@code soar}): it glides a ring round its spawn point and lands again.
 * It plays {@code leave}, flies in its gait without gravity up, across and down ({@link FlightDriver}'s way) to a
 * landing point, plays {@code arrive} and hands the animal back to {@link GroundRoutine}. It starts only when the whole
 * way there is clear. No plan says how a bird that fled into a tree or onto a rock gets down again, and the ground
 * routine cannot walk off one, so once calm it flies back to the ground (provisional). One whose rest place is a roost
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
	public record Flight(String name, @Nullable String leave, String gait, float speed, @Nullable String arrive,
			double min, double max, boolean intoTree, double within, int hurtTicks, double minutes, boolean sendsAlarm,
			boolean groundOnly, double hungerAbove, @Nullable String zone, @Nullable Patrol patrol) {
		public Flight(String name, @Nullable String leave, String gait, float speed, @Nullable String arrive,
				double min, double max, boolean intoTree, double within, int hurtTicks, double minutes,
				boolean sendsAlarm, boolean groundOnly, double hungerAbove, @Nullable String zone) {
			this(name, leave, gait, speed, arrive, min, max, intoTree, within, hurtTicks, minutes, sendsAlarm,
					groundOnly, hungerAbove, zone, null);
		}

		public Flight(String name, @Nullable String leave, String gait, float speed, @Nullable String arrive, double min,
				double max, boolean intoTree, double within, int hurtTicks, double minutes, boolean sendsAlarm,
				boolean groundOnly) {
			this(name, leave, gait, speed, arrive, min, max, intoTree, within, hurtTicks, minutes, sendsAlarm, groundOnly,
					0, null);
		}

		/** A plan's {@code soar}: this flight is then how it lands. */
		public Flight patrolling(double height, int minTicks, int maxTicks, double hungerAbove, Gate when) {
			return new Flight(name, leave, gait, speed, arrive, min, max, intoTree, within, hurtTicks, minutes,
					sendsAlarm, groundOnly, this.hungerAbove, zone,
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
	/** Points of a patrol's ring. */
	private static final int LEGS = 8;
	private static final int THINK = 10;
	/** Ticks between two looks for a zone to fly to: it looks far, so not often. Provisional. */
	private static final int LOOK = 5 * SECOND;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** A flight that has moved less than {@code HEADWAY} in {@code STALL} ticks is blocked. Provisional lab numbers. */
	private static final int STALL = SECOND;
	private static final double HEADWAY = 0.1;
	/** Blocks above the higher end it crosses at, tried in this order. Provisional. */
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
	/** Roosts a look tries for a clear way. */
	private static final int ROOSTS = 24;
	/** The columns a look for a roost goes through, the nearest first. */
	private static final List<BlockPos> COLUMNS = BlockPos.betweenClosedStream(-(int) NEAR, 0, -(int) NEAR, (int) NEAR, 0,
			(int) NEAR).map(BlockPos::immutable).sorted(Comparator.comparingDouble(at -> at.distSqr(BlockPos.ZERO))).toList();
	private static final double NO_FOOT = Double.MAX_VALUE;

	private record Way(Vec3 to, double cruise) {}

	private final List<Flight> flights;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final Random random;
	private final double alarmRange;
	private final boolean roosts;
	private @Nullable Flight flying;
	private @Nullable Way way;
	private Vec3 mark = Vec3.ZERO;
	private int ticks;
	private boolean comingDown;
	private int wait;
	private int nextLook;
	private int nextRoost;
	private int answeredHit = -1;
	/** It came down since {@link #foot} last found that it can walk off; so at first, as a saved one may stand anywhere. */
	private boolean landed = true;
	/** The centre of a patrol's ring, its spawn point. */
	private final Vec3 home;
	private int nextPatrol;
	/** Ticks of the patrol left to glide, its bearing on the ring, and which way round. */
	private int patrolLeft;
	private double bearing;
	private int round;
	private @Nullable String reason;

	/** @param roosts its plan's rest place is a roost */
	public AirEscape(List<Flight> flights, AnimatedMob mob, GroundSite site, Random random, double alarmRange,
			boolean roosts) {
		this.flights = flights;
		this.mob = mob;
		this.site = site;
		this.random = random;
		this.alarmRange = alarmRange;
		this.roosts = roosts;
		home = mob.position();
		// The flight is not saved, but that it had no gravity is: one loaded aloft comes down where it is.
		if (mob.isNoGravity() && !flights.isEmpty()) {
			flying = flights.getFirst();
			reason = flying.name + ": coming down after a reload";
			comeDown();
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
		flying = null;
		reason = null;
		landed = true;
		mob.setNoGravity(false);
		mob.resetFallDistance();
		nextPatrol = mob.tickCount + PAUSE;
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
		bearing = Math.atan2(mob.getZ() - home.z, mob.getX() - home.x);
		round = random.nextBoolean() ? 1 : -1;
		Way first = leg(due);
		if (first == null) {
			wait = THINK;
			return false;
		}
		patrolLeft = due.patrol.minTicks + random.nextInt(due.patrol.maxTicks - due.patrol.minTicks + 1);
		makeWay.run();
		takeOff(due, first);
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
		Map<Double, Boolean> rises = new HashMap<>();
		Way up = COLUMNS.stream().map(at -> landingAt(mob.getX() + at.getX(), mob.getZ() + at.getZ(), true))
				.filter(to -> to != null && to.distanceTo(mob.position()) <= flight.max)
				.filter(to -> roost(BlockPos.containing(to)) && suits.test(BlockPos.containing(to)))
				.limit(ROOSTS).map(to -> way(to, rises)).filter(Objects::nonNull).findFirst().orElse(null);
		if (up == null) {
			return false;
		}
		makeWay.run();
		takeOff(unhurried(flight), up);
		reason = flight.name + ": " + why + ", up to its roost";
		return true;
	}

	/** The next point of the ring with a clear way to it, null if none of them has one. */
	private @Nullable Way leg(Flight flight) {
		Level level = mob.level();
		Vec3 from = mob.position();
		for (int i = 0; i < LEGS; i++) {
			bearing += round * 2 * Math.PI / LEGS;
			// The ring is as wide as a soaring bird's circle.
			double x = home.x + Math.cos(bearing) * FlightRoutine.SOAR_RADIUS;
			double z = home.z + Math.sin(bearing) * FlightRoutine.SOAR_RADIUS;
			Vec3 to = new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z))
					+ flight.patrol.height, z);
			double cruise = Math.max(from.y, to.y);
			Vec3 up = new Vec3(from.x, cruise, from.z), over = new Vec3(x, cruise, z);
			if (clear(from, up) && clear(up, over) && clear(over, to)) {
				return new Way(to, cruise);
			}
		}
		return null;
	}

	/**
	 * Every tick of the routine; true while a flight owns the animal.
	 *
	 * @param threat  the threat the routine last sensed, null with none
	 * @param calm    it answers no threat: a sleeper the routine has not woken is calm
	 * @param hunger  what it may fly to its feed for, 0 while something else comes first
	 * @param rests   it wants its rest more than its food, so it stays on its roost
	 * @param makeWay drops what it does on the ground, before it takes off
	 */
	public boolean tick(@Nullable LivingEntity threat, boolean calm, double hunger, boolean rests,
			Runnable makeWay) {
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
		} else if (perched(rests)) {
			flight = unhurried(flights.stream().filter(Flight::intoTree).findFirst().orElseGet(flights::getFirst));
			why = flight.name + ": calm, back to the ground";
		} else if (!flights.isEmpty() && (below = foot(rests)) < NO_FOOT) {
			flight = unhurried(flights.getFirst());
			why = flight.name + ": calm, down from where it cannot walk off";
		} else {
			flight = flights.stream().filter(f -> f.minutes > 0
					&& random.nextDouble() < 1 / (f.minutes * 60 * SECOND)).findFirst().orElse(null);
			if (flight == null) {
				return false;
			}
			why = flight.name + ": now and then";
		}
		Way found = flight.zone != null ? findZone(flight) : danger != null ? find(flight, danger)
				: flight.minutes > 0 ? findPlanned(flight, null, below) : findDown(flight, below);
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
		takeOff(flight, found);
		reason = why;
		return true;
	}

	/** Switches from a patrol to the flight this threat starts; false with none, or no way. */
	private boolean fleeFromAloft(@Nullable LivingEntity threat) {
		if (threat == null || !threat.isAlive() || !mob.thinks()) {
			return false;
		}
		Flight flight = due(flights, mob.distanceTo(threat), GroundRoutine.aerial(threat), sinceHurt());
		Way found = flight == null ? null : find(flight, threat.position());
		if (found == null) {
			return false;
		}
		takeOff(flight, found);
		reason = flight.name + ": " + EntityType.getKey(threat.getType()).getPath() + " while patrolling";
		return true;
	}

	private void takeOff(Flight flight, Way to) {
		answeredHit = mob.getLastHurtByMobTimestamp();
		flying = flight;
		way = to;
		mark = mob.position();
		ticks = 0;
		comingDown = false;
		mob.getNavigation().stop();
		mob.stopMove();
		mob.setNoGravity(true);
		play(flight.leave);
		if (flight.sendsAlarm) {
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(alarmRange), o -> o != mob)
					.forEach(o -> o.hear(GroundRoutine.ALARM, mob));
		}
	}

	/** From here on straight down. */
	private void comeDown() {
		comingDown = true;
		way = new Way(below(), mob.getY());
		mark = Vec3.ZERO;
	}

	/** Where it lands coming straight down. */
	Vec3 below() {
		int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ());
		return new Vec3(mob.getX(), Math.min(ground, mob.getY()), mob.getZ());
	}

	private void flyOn() {
		mob.resetFallDistance();
		patrolLeft--;
		Vec3 velocity = FlightDriver.landingStep(mob.position(), way.to, way.cruise, flying.speed / SECOND);
		if (velocity != null && ++ticks % STALL == 0) {
			if (mob.position().distanceTo(mark) >= HEADWAY) {
				mark = mob.position();
			} else if (!comingDown) {
				// Something came in its way: it comes down where it is.
				comeDown();
				return;
			} else {
				velocity = null;
			}
		}
		if (velocity == null && patrolling() && !comingDown && way.to.y > mob.level()
				.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(way.to.x), Mth.floor(way.to.z)) + 1) {
			// At a point of its ring: on to the next, or down once its time is up.
			Way next = patrolLeft > 0 ? leg(flying) : find(flying, null);
			if (next == null) {
				next = patrolLeft > 0 ? find(flying, null) : leg(flying);
			}
			if (next != null) {
				way = next;
				return;
			}
		}
		if (velocity == null) {
			String arrive = flying.arrive;
			stop();
			mob.setDeltaMovement(Vec3.ZERO);
			play(arrive);
			return;
		}
		mob.setDeltaMovement(velocity);
		if (velocity.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/**
	 * A landing point {@code min} to {@code max} blocks across with a clear way to it: a tree or roost first for a flight
	 * into one, else ground. From a threat it lies further from it than the animal does now. Null with none.
	 * From a threat, one nearer than {@code min} is better than none ({@link #findNearer}).
	 * shortcut: samples bearings and distances rather than every block, so a lone small tree may be missed.
	 */
	private @Nullable Way find(Flight flight, @Nullable Vec3 danger) {
		Way planned = findPlanned(flight, danger, NO_FOOT);
		return planned == null && danger != null ? findNearer(flight, danger) : planned;
	}

	/**
	 * On a small island, in a clearing or below a closed canopy: the farthest landing point short of {@code min}, further
	 * from the threat than the animal is now. Under a canopy that is the ground below it.
	 */
	private @Nullable Way findNearer(Flight flight, Vec3 danger) {
		Vec3 from = mob.position();
		double away = Math.atan2(from.z - danger.z, from.x - danger.x);
		Map<Double, Boolean> rises = new HashMap<>();
		for (double d = flight.min - 1; d >= LEAST; d--) {
			for (double turn : AWAY) {
				double angle = away + Math.toRadians(turn);
				double x = from.x + Math.cos(angle) * d, z = from.z + Math.sin(angle) * d;
				Vec3 to = flight.intoTree ? landingAt(x, z, true) : null;
				if (to == null) {
					to = landingAt(x, z, false);
				}
				Way way = to == null ? null : away(to, danger, rises);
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
	private @Nullable Way away(Vec3 to, Vec3 danger, Map<Double, Boolean> rises) {
		return across(to, danger) <= across(mob.position(), danger) ? null : way(to, rises);
	}

	/** The ground near it to come down to, else any its flight reaches. */
	private @Nullable Way findDown(Flight flight, double below) {
		Way near = findPlanned(flight, null, below, Math.min(flight.max, NEAR));
		return near == null && flight.max > NEAR ? findPlanned(flight, null, below, flight.max) : near;
	}

	private @Nullable Way findPlanned(Flight flight, @Nullable Vec3 danger, double below) {
		return findPlanned(flight, danger, below, flight.max);
	}

	/** @param below its landing point lies lower than this */
	private @Nullable Way findPlanned(Flight flight, @Nullable Vec3 danger, double below, double max) {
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
		// The way up is the same for every landing point with that crossing height.
		Map<Double, Boolean> rises = new HashMap<>();
		for (boolean trees : flight.intoTree ? new boolean[] {true, false} : new boolean[] {false}) {
			for (double turn : turns) {
				double angle = Math.toRadians(away + turn);
				for (int i = 0; i < count; i++) {
					double d = flight.min + (first + i) % count * step;
					Vec3 to = landingAt(from.x + Math.cos(angle) * d, from.z + Math.sin(angle) * d, trees);
					if (to == null || to.y >= below || danger != null && across(to, danger) <= across(from, danger)) {
						continue;
					}
					// The middle of the block may be a little nearer or further than the point sampled.
					double off = across(from, to);
					if (off < flight.min - 0.75 || off > max + 0.75) {
						continue;
					}
					Way way = way(to, rises);
					if (way != null) {
						return way;
					}
				}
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
	 * The nearest landing point in the flight's zone with a clear way to it, null with none.
	 * shortcut: samples bearings, turned anew at each look, so it may find a small far pond only after some looks.
	 */
	private @Nullable Way findZone(Flight flight) {
		Vec3 from = mob.position();
		Level level = mob.level();
		double turn = random.nextDouble() * Math.PI / 8;
		Map<Double, Boolean> rises = new HashMap<>();
		for (double d = flight.min; d <= flight.max; d++) {
			for (int i = 0; i < 16; i++) {
				double angle = turn + i * Math.PI / 8;
				int x = Mth.floor(from.x + Math.cos(angle) * d), z = Mth.floor(from.z + Math.sin(angle) * d);
				int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
				Vec3 to = Vec3.atBottomCenterOf(new BlockPos(x, y, z));
				Way way = y > level.getMinY() && flight.zone.equals(zoneAt(to)) ? way(to, rises) : null;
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

	/** The lowest clear way to a landing point, null with none. {@code rises}: the clear ways up found so far. */
	private @Nullable Way way(Vec3 to, Map<Double, Boolean> rises) {
		Vec3 from = mob.position();
		for (double lift : LIFTS) {
			double cruise = Math.max(from.y, to.y) + lift;
			Vec3 up = new Vec3(from.x, cruise, from.z), over = new Vec3(to.x, cruise, to.z);
			if (rises.computeIfAbsent(cruise, height -> clear(from, up)) && clear(over, to) && clear(up, over)) {
				return new Way(to, cruise);
			}
		}
		return null;
	}

	/** Where it would stand in this column: on a tree or roost, or on plain ground; null if not that. */
	private @Nullable Vec3 landingAt(double x, double z, boolean tree) {
		Level level = mob.level();
		int bx = Mth.floor(x), bz = Mth.floor(z);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
		BlockPos feet = new BlockPos(bx, y, bz);
		if (y <= level.getMinY() || !level.getFluidState(feet).isEmpty()) {
			return null;
		}
		BlockState below = level.getBlockState(feet.below());
		boolean wood = below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS);
		boolean fits = tree ? wood || roost(feet)
				: !wood && below.isFaceSturdy(level, feet.below(), Direction.UP);
		return fits ? Vec3.atBottomCenterOf(feet) : null;
	}

	/** Ground in this column at about its own height, with something above it that hides it from the sky; null if none. */
	private @Nullable Vec3 under(double x, double z) {
		Level level = mob.level();
		BlockPos.MutableBlockPos feet = new BlockPos.MutableBlockPos(Mth.floor(x), 0, Mth.floor(z));
		for (int y = mob.getBlockY() + UNDER_UP; y >= mob.getBlockY() - UNDER_DOWN; y--) {
			feet.setY(y);
			if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getFluidState(feet).isEmpty()
					&& level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(),
							Direction.UP)) {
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
		// Snow or the lab's carpet may lie on the crown.
		BlockPos on = mob.getOnPos();
		BlockState below = mob.level().getBlockState(on.equals(mob.blockPosition()) ? on.below() : on);
		boolean trees = flights.stream().anyMatch(Flight::intoTree);
		return (below.is(BlockTags.LEAVES) && (trees || roosts && !flights.isEmpty()) || below.is(BlockTags.LOGS) && trees)
				&& !(roost(mob.blockPosition()) && (rests || !roosts || walksDown()));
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
		return new Flight(flight.name, flight.leave, flight.gait, flight.speed, flight.arrive, 1, flight.max, false, 0, 0, 0,
				false, false);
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
			if (!mob.level().noCollision(mob, mob.getBoundingBox().move(at.x, at.y + 0.1, at.z))) {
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

	private void play(@Nullable String clip) {
		if (clip != null && mob.rig().clips().stream().anyMatch(c -> c.name().equals(clip))) {
			mob.play(clip);
		}
	}
}
