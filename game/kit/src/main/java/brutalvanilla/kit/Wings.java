package brutalvanilla.kit;

import brutalvanilla.flight.Airframe;
import brutalvanilla.flight.DropIn;
import brutalvanilla.flight.Envelope;
import brutalvanilla.flight.FlightSignal;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Pilot;
import brutalvanilla.flight.Roaming;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How an animal flies: a behaviour says each tick where to and how, and this moves the bird there by the flight model
 * ({@link Flyer}, {@link Pilot}), looks out for what stands in the way, takes off and lands. It alone sets a flying
 * animal's velocity, facing and flight clips. Server only.
 *
 * <p>Call one of {@link #toward}, {@link #after}, {@link #soar}, {@link #circle}, {@link #coast}, {@link #land},
 * {@link #dive} or {@link #skid} every tick while it is {@link #flying}; the first on the ground takes off. Speeds are
 * blocks per second; an effort is the most power it gives, as a share of full power.
 */
public final class Wings {
	/** How a landing goes. */
	public enum Landing {
		FLYING,
		/** On its feet: at the spot, or short of it where the ground or something else was in the way. */
		LANDED,
		/** It found no way there; still in the air. */
		BLOCKED
	}

	/** An effort for flying about, and one for its life. */
	public static final double CALM = 0.6, HARD = 1;

	/** Seconds an alarmed bird takes from its fright to leaving the ground. Estimate. */
	private static final float FLUSHES = 0.3F;
	static final double TICK = 1 / AnimatedMob.TICKS_PER_SECOND;
	static final int SECOND = (int) AnimatedMob.TICKS_PER_SECOND;

	/** Ticks between two signals to the clients. */
	private static final int SIGNAL = 3;
	/** Bank of a soaring bird's common circle, radians (estimate). */
	private static final double SOARS = Math.toRadians(27);
	/** The share of its height over the ground that a soaring bird lets go again before it climbs. */
	private static final double SINKS_TO = 0.3;
	/** Blocks over the ground from which the air rises at its full speed: near it, it only gathers. */
	private static final double RISES_FROM = 8;
	/** Blocks per second it comes down at in circles, at least. */
	static final double CIRCLES_DOWN = 3;
	/**
	 * Ticks near above a place that things stand round after which it drops in, those to another try, twice as many after
	 * each up to a most, and blocks off that way at which it gives it up.
	 */
	private static final int CIRCLES_OVER = 4 * SECOND, LOOKS_AGAIN = SECOND, LOOKS_SELDOM = 8 * SECOND;
	private static final double PUSHED = 0.3;
	/** Blocks over its place below which it only drops in when it would give up else. */
	private static final double DROPS_FROM = 1.5;
	/** Blocks per second the air it soars in rises more than it sinks, at most; and how fast that sets in. */
	private static final double LIFT = 2, SETS_IN = 1.5;

	/** Ticks between two looks at the ground along its way. */
	private static final int SURVEYS = 20;

	/** How much faster it glides from one patch of rising air to the next. */
	private static final double GLIDES_ON = 1.1;
	/** Radians of bank from which it is turning. */
	private static final double LEANS = 0.05;

	/** Blocks a dive keeps off what it passes, down to so high over its goal. */
	private static final double DIVES_CLEAR = 0.3, PASSES_BY = 3;

	/** Ticks on its feet after which a flight that did not mean to land has. */
	private static final int GROUNDED = 10;
	/** Blocks it has to get away from a spot within {@link #STUCK} ticks, or it does not get on. */
	private static final double HARDLY = 1.5;
	private static final int STUCK = 2 * SECOND;
	/** The same for one that flutters before a wall: it goes over it only once it has found no way round. */
	private static final int STUCK_FLUTTERING = 6 * SECOND;

	/** The share of its steepest climb that it can count on right after its leap (estimate). */
	private static final double STRAIGHT_UP = 0.6;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;
	private final AirSpace space;
	private final Lookout lookout;
	private final FlightClips clips;
	private final TakeOff takeOff;
	private final Approach approach;
	private final Skid skid;
	private final FlutterUp flutter;
	private final DropIn drop = new DropIn(TICK);
	private final HemmedIn hemmedIn;
	private final ComingDown comingDown;
	/** The place it drops in to, and the ticks it has been over one that things stand round. */
	private Vec3 dropsTo = Vec3.ZERO;
	private int over;
	/** Ticks it waits after its next look for a way in that finds none, and the place it looked at last. */
	private int looksAgain = LOOKS_AGAIN;
	private @Nullable Vec3 lastLook;

	/** Between {@link #takeOff} and its landing, and between its leap and its landing. */
	private boolean flying;
	private boolean airborne;
	private int age;
	private int grounded;
	/** Where it was at its last step, and the tick of it. */
	private Vec3 before = Vec3.ZERO;
	private int stepped;

	private @Nullable Vec3 goal;
	/** Where it means to land, null while it flies elsewhere. */
	private @Nullable Vec3 landing;
	/** Ticks this goal has been flown for, and may be. */
	private int spent;
	private int allowed;
	/** Blocks to the goal when it was given. */
	private double way;
	/** Centre of the circle it flies while it has no goal. */
	private @Nullable Vec3 round;
	/** The patches of rising air it soars in, once it has soared. */
	private @Nullable Roaming roaming;
	private Vec3 stuckAt = Vec3.ZERO;
	private int stuck;

	private double risingAir;

	Wings(AnimatedMob mob, Airframe frame) {
		this.mob = mob;
		flyer = new Flyer(frame);
		pilot = new Pilot(flyer, TICK);
		space = new AirSpace(mob);
		lookout = new Lookout(mob, flyer, pilot, space);
		clips = new FlightClips(mob);
		takeOff = new TakeOff(mob, flyer, pilot, space, lookout, clips);
		approach = new Approach(mob, flyer, pilot, space);
		skid = new Skid(mob, flyer, pilot, space, clips);
		flutter = new FlutterUp(mob, frame);
		hemmedIn = new HemmedIn(mob);
		comingDown = new ComingDown(mob, space);
	}

	/** Whether it is on its way to land at that place, from its crouch on. */
	boolean landsAt(Vec3 at) {
		return flying && landing != null && landing.distanceToSqr(at) < 1;
	}

	/** Whether its wings carry it now, from its leap to its touch-down. */
	boolean aloft() {
		return airborne;
	}

	/** Radius of its common circle when it soars, in blocks. */
	public double soarRadius() {
		return cruise() * cruise() / (Airframe.GRAVITY * Math.tan(SOARS));
	}

	/** The highest ground, tree or roof its first circle from here can lie over. */
	double highestAround() {
		return space.highestAround(soarRadius());
	}

	/** Whether it can fly straight to that column: it turns off short of the edge of the ticking chunks. */
	boolean reaches(double x, double z) {
		return space.reaches(x, z);
	}

	/** Whether it gets up to a place on one climb, with no circle on the way. */
	boolean climbsStraightTo(Vec3 place) {
		double across = Math.hypot(place.x - mob.getX(), place.z - mob.getZ());
		return place.y - mob.getY() <= STRAIGHT_UP * across * Math.tan(pilot.envelope().steepestClimb(HARD));
	}

	/** Whether it has room to climb in circles from here: over nothing it would not be above after its leap. */
	boolean hasRoomToWind() {
		return space.isCircleOpen(pilot.windingCircle(), mob.getY() + FlightDriver.CLEAR);
	}

	/** Whether a perch is so close above it that it only gets up to it at a flutter; {@link #fluttersTo} says if it can. */
	boolean isCloseUnder(Vec3 perch) {
		return flutter.isNear(space.onTop(perch));
	}

	/** Whether the air is free for a flutter from where it stands up to a perch close above it. */
	boolean fluttersTo(Vec3 perch) {
		Vec3 spot = space.onTop(perch);
		return flutter.isNear(spot) && !flutter.goes() && flutter.finds(spot);
	}

	/** Whether it does not get out of where it is by wing: in the air it is to {@link #comeDown}, on its feet to walk. */
	boolean isHemmedIn() {
		if (!airborne) {
			hemmedIn.stands(this::leadsOut);
		}
		return hemmedIn.is();
	}

	/** Where it came down as it did not get out. */
	Vec3 hemmedInAt() {
		return hemmedIn.where();
	}

	/** Ground it can get down to on foot from a tree or a rock, the nearest first. */
	Stream<BlockPos> groundBelow() {
		return space.groundBelow();
	}

	private boolean leadsOut() {
		return space.leadsOut(STRAIGHT_UP * Math.tan(pilot.envelope().steepestClimb(HARD)), span());
	}

	/** Whether it is taking off or in the air. */
	public boolean flying() {
		return flying;
	}

	/** The speed it cruises at. */
	public double cruise() {
		return flyer.frame().cruise();
	}

	/** Its speed through the air now. */
	double speed() {
		return flyer.speed();
	}

	/** Radians it leans to the side now. */
	double bank() {
		return flyer.bank();
	}

	/** Radians per second it turns to the right now. */
	double turns() {
		return airborne ? flyer.bend() * flyer.forward() : 0;
	}

	/** Radius of its tightest turn in an unhurried flight, at the speed it has. */
	double turningCircle() {
		return pilot.envelope().turningCircle(CALM);
	}

	/** Its wing span, in blocks. */
	double span() {
		return flyer.frame().span();
	}

	/** How far across a place is once it has turned to face it, leaning over by so much; 0 if it cannot from here. */
	double facesFrom(Vec3 to, double bank) {
		double across = Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
		double aside = across * Math.abs(Math.sin(off(to)));
		return Math.sqrt(Math.max(0, across * across - 2 * pilot.envelope().circleAt(bank) * aside));
	}

	/** How far to the right of its heading a place lies, in radians; left is negative. */
	double off(Vec3 to) {
		return space.off(to, flyer.heading());
	}

	/** Sets out to fly: the next goal it is given it leaps towards. */
	public void takeOff() {
		takeOff(Float.POSITIVE_INFINITY);
	}

	/** As {@link #takeOff}, in alarm: only the last of the crouch and push are left before it is off the ground. */
	public void flush() {
		takeOff(FLUSHES);
	}

	/** @param push at most how many seconds it takes to leave the ground */
	private void takeOff(float push) {
		if (flying) {
			return;
		}
		flying = true;
		if (mob.isNoGravity()) {
			adopt();
			return;
		}
		takeOff.begin(push);
	}

	/** Flies towards a goal. False once it finds no way there; it flies on for whoever asks again. */
	public boolean toward(Vec3 to, double speed, double effort) {
		return toward(to, speed, effort, false);
	}

	/** As {@link #toward}, after another in the air: up on the same rising air that carries that one. */
	public boolean after(Vec3 other, double speed) {
		double across = Math.hypot(other.x - mob.getX(), other.z - mob.getZ());
		// Far behind it climbs straight after it: circles to win height would leave it further behind.
		Envelope envelope = pilot.envelope();
		double most = across > 4 * envelope.turningCircle(CALM) ? 0.7 * across * Math.tan(envelope.steepestClimb(HARD))
				: Double.POSITIVE_INFINITY;
		return toward(other.with(Direction.Axis.Y, Math.min(other.y, mob.getY() + most)), speed, HARD, true);
	}

	/**
	 * Flies along at a place by another in the air, round its curves and on the same rising air. False once something
	 * holds it still.
	 *
	 * @param goes the way the place moves in a second
	 * @param turns radians per second that way turns to the right
	 * @param fastest the most speed it comes up to it with
	 */
	boolean along(Vec3 place, Vec3 goes, double turns, double fastest) {
		if (!ready(place)) {
			return true;
		}
		round = null;
		goal = null;
		// Its way bends with that one's: it looks along its own curve, not straight to a goal.
		look(null, rises(place.y - mob.getY()));
		pilot.along(place.x - mob.getX(), place.y - mob.getY(), place.z - mob.getZ(), goes.x, goes.y, goes.z, turns,
				fastest, HARD);
		step();
		return !held();
	}

	private boolean toward(Vec3 to, double speed, double effort, boolean soars) {
		if (!ready(to)) {
			return true;
		}
		round = null;
		boolean way = headway(to, speed);
		steer(to, soars || winds() ? rises(to.y - mob.getY()) : 0, speed, effort);
		return way;
	}

	private void steer(Vec3 to, double rises, double speed, double effort) {
		look(to, rises);
		pilot.toward(to.x - mob.getX(), to.y - mob.getY(), to.z - mob.getZ(), speed, effort);
		step();
	}

	/** Flies on in circles where it is, with no goal for now. */
	public void coast() {
		if (!ready(mob.position())) {
			return;
		}
		goal = null;
		double radius = 1.3 * pilot.envelope().turningCircle(CALM);
		if (round == null) {
			int side = flyer.bank() < 0 ? -1 : 1;
			lookout.side(side);
			round = mob.position().add(-Math.cos(flyer.heading()) * radius * side, 0,
					-Math.sin(flyer.heading()) * radius * side);
		}
		look(null, 0);
		double up = round.y - mob.getY();
		pilot.circle(round.x - mob.getX(), up, up, round.z - mob.getZ(), radius, lookout.side(), cruise(), CALM);
		step();
	}

	/**
	 * Soars about a place: on air that rises in patches by day under the open sky, else on beats. It circles in one patch
	 * for a while and glides on to the next, up to three times its {@link #soarRadius} from the place.
	 */
	public void soar(Vec3 place, double speed) {
		if (!ready(place)) {
			return;
		}
		if (roaming == null) {
			roaming = new Roaming(new Random(mob.getUUID().getLeastSignificantBits()), soarRadius());
		}
		double dx = place.x - mob.getX(), dz = place.z - mob.getZ();
		if (roaming.step(dx, dz, TICK)) {
			lookout.side(0);
		}
		boolean inside = roaming.inside(dx, dz);
		double up = place.y - mob.getY();
		double low = up + Math.max(roaming.bottom(), -SINKS_TO * (lookout.room() + up));
		// Faster through the air that does not carry it.
		circle(dx + roaming.x(), low, up + roaming.top(), dz + roaming.z(), roaming.radius(),
				inside ? speed : GLIDES_ON * speed, CALM, inside);
	}

	/** For the next step it leans no more than so many radians towards its goal, however hard it beats. */
	void leanAtMost(double bank) {
		pilot.leanAtMost(bank);
	}

	/** Flies in a circle by its own strength, for one that wants to be up there soon. */
	public void circle(Vec3 centre, double radius, double speed, double effort) {
		if (ready(centre)) {
			double up = centre.y - mob.getY();
			circle(centre.x - mob.getX(), up, up, centre.z - mob.getZ(), radius, speed, effort, false);
		}
	}

	private void circle(double x, double low, double high, double z, double radius, double speed, double effort,
			boolean warm) {
		goal = null;
		round = null;
		look(null, warm ? rises(high) : 0);
		if (lookout.side() == 0 || Math.hypot(x, z) < radius / 2) {
			// Wherever it comes from, it goes round the way that turns it least.
			boolean left = Math.abs(flyer.bank()) > LEANS ? flyer.bank() < 0
					: -Math.cos(flyer.heading()) * x - Math.sin(flyer.heading()) * z < 0;
			lookout.side(left ? -1 : 1);
		}
		pilot.circle(x, low, high, z, radius, lookout.side(), speed, effort);
		step();
	}

	/** Whether it circles up to its goal, as a soaring bird does on rising air. */
	private boolean winds() {
		return pilot.ascending() && flyer.frame().style() == Airframe.Style.SOARER;
	}

	/** How fast the air goes up where a bird soars that has {@code high} blocks left to climb, in blocks per second. */
	private double rises(double high) {
		if (!mob.level().isBrightOutside() || mob.level().isRaining() || !mob.level().canSeeSky(mob.blockPosition())) {
			return 0;
		}
		double sinks = 1.15 * cruise() / flyer.frame().glideRatio();
		return Mth.clamp(sinks + 0.25 * high, 0, sinks + LIFT) * Math.min(1, lookout.room() / RISES_FROM);
	}

	/**
	 * Every tick while it wants down with no place in mind: to one it can reach from where it is ({@link ComingDown}). It
	 * flies in circles while it finds none, as over water.
	 *
	 * @param danger where what it flees is, null without
	 * @return whether it is down
	 */
	boolean comeDown(double speed, double effort, @Nullable Vec3 danger) {
		Vec3 before = comingDown.spot();
		if (before == null && drop.goes()) {
			// It is on its way in to where it meant to land.
			return land(dropsTo, speed, effort) == Landing.LANDED;
		}
		Vec3 spot = comingDown.find(airborne ? flyer.heading() : mob.getYRot() * Mth.DEG_TO_RAD, speed, danger);
		if (spot == null) {
			coast();
			return false;
		}
		if (!spot.equals(before)) {
			drop.anew();
		}
		Landing went = land(spot, speed, effort, comingDown.steep());
		if (went != Landing.FLYING) {
			comingDown.shut();
		}
		return went == Landing.LANDED;
	}

	/** Whether it has found where it {@link #comeDown comes down}. */
	boolean comesDown() {
		return flying && comingDown.spot() != null;
	}

	/** Flies to a spot and lands on it with its feet. */
	public Landing land(Vec3 place, double speed, double effort) {
		return land(place, speed, effort, false);
	}

	/** @param steep whether it only drops in to it, as soon as it finds a way */
	private Landing land(Vec3 place, double speed, double effort, boolean steep) {
		Vec3 spot = space.onTop(place);
		if (flutter.goes() && (flutter.leadsTo(spot) || flutter.turnsTo(spot))) {
			landing = spot;
			return flutterOn();
		}
		if (drop.goes() && dropsTo.equals(spot)
				&& dropsTo.add(drop.x(), drop.y(), drop.z()).distanceTo(mob.position()) < PUSHED) {
			landing = spot;
			return dropOn();
		}
		if (!ready(spot, true)) {
			return Landing.FLYING;
		}
		double across = Math.hypot(spot.x - mob.getX(), spot.z - mob.getZ());
		double under = mob.getY() - spot.y;
		// In the flare its feet may touch the ground late: past the spot it stands where it came down.
		boolean there = across < 1 || pilot.settling() && Math.abs(space.off(spot, flyer.heading())) > Math.PI / 2;
		if (there && under > -0.5 && under < 1 && onFeet() || across < 0.25 && Math.abs(under) < 0.2
				|| grounded > GROUNDED) {
			touchDown();
			return Landing.LANDED;
		}
		if (steep) {
			DropIn.Look look = drops(spot);
			if (look == DropIn.Look.GOES) {
				return dropOn();
			}
			coast();
			return look == DropIn.Look.NO_WAY ? Landing.BLOCKED : Landing.FLYING;
		}
		round = null;
		boolean looksLast = spot.equals(lastLook);
		lastLook = null;
		if (looksLast || !headway(spot, speed)) {
			// Held close by it, or circling over it to the end of its time.
			DropIn.Look look = DropIn.isNear(across, under, 0) ? drops(spot) : DropIn.Look.NO_WAY;
			if (look == DropIn.Look.GOES) {
				return dropOn();
			}
			coast();
			if (look == DropIn.Look.NO_WAY) {
				return Landing.BLOCKED;
			}
			lastLook = spot;
			return Landing.FLYING;
		}
		if (dropsIn(spot)) {
			return dropOn();
		}
		if (!approach.findsWay(spot, !pilot.settling() && lookout.looks(age))) {
			coast();
			return Landing.BLOCKED;
		}
		Vec3 by = approach.by();
		if (by != null) {
			steer(by, 0, speed, effort);
			return Landing.FLYING;
		}
		if (spent % SURVEYS == 1) {
			approach.survey(spot, way);
		}
		look(spot, winds() ? rises(spot.y - mob.getY()) : 0);
		boolean down = pilot.descending(), up = pilot.ascending();
		pilot.land(spot.x - mob.getX(), spot.y - mob.getY(), spot.z - mob.getZ(), approach.travels() - mob.getY(),
				speed, effort);
		if (down && !pilot.descending() || !up && pilot.ascending() && approach.isNear(spot)) {
			approach.comeRound(spot);
		}
		step();
		return Landing.FLYING;
	}

	/**
	 * Whether it drops in to a spot from here: near above it for a while without getting down, as things stand round it.
	 */
	private boolean dropsIn(Vec3 spot) {
		Vec3 off = mob.position().subtract(spot);
		if (pilot.settling() || off.y < DROPS_FROM || !DropIn.isNear(off.x, off.y, off.z) || ++over < CIRCLES_OVER
				|| !drop.looks() && (!lookout.looks(age) || approach.isOpen(spot))) {
			return false;
		}
		DropIn.Look look = drops(spot);
		if (look == DropIn.Look.NO_WAY) {
			over = CIRCLES_OVER - looksAgain;
			looksAgain = Math.min(2 * looksAgain, LOOKS_SELDOM);
		}
		return look == DropIn.Look.GOES;
	}

	/** Looks for a way to drop in to a spot from here and sets out if there is one. */
	private DropIn.Look drops(Vec3 spot) {
		Vec3 off = mob.position().subtract(spot), way = mob.getDeltaMovement().scale(SECOND);
		dropsTo = spot;
		return drop.begin(off.x, off.y, off.z, way.x, way.y, way.z, roomBy(spot));
	}

	private Landing dropOn() {
		if (drop.arrived()) {
			touchDown();
			return Landing.LANDED;
		}
		mob.resetFallDistance();
		drop.step();
		mob.setDeltaMovement(dropsTo.add(drop.x(), drop.y(), drop.z()).subtract(mob.position()));
		mob.flightSignal(FlightSignal.fluttering(mob.getYRot() * Mth.DEG_TO_RAD));
		return Landing.FLYING;
	}

	/** Whether it missed its way in to where it lands and flies round to it again. */
	boolean comesRound() {
		return approach.comesRound();
	}

	private Landing flutterOn() {
		if (flutter.arrived()) {
			touchDown();
			return Landing.LANDED;
		}
		mob.resetFallDistance();
		flutter.step();
		return Landing.FLYING;
	}

	/** Dives at a goal on folded wings, no faster than {@code speed}. It does not pull out by itself. */
	public void dive(Vec3 at, double speed) {
		if (!ready(at)) {
			return;
		}
		goal = null;
		// Known when it is broken off low: it pulls out at once.
		lookout.lookDown();
		pilot.surroundings(ease(0), Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0);
		round = null;
		pilot.dive(at.x - mob.getX(), at.y - mob.getY(), at.z - mob.getZ(), speed);
		step();
	}

	/** Whether a {@link #dive} from here gets to within {@code near} blocks of its goal with nothing in its way. */
	boolean divesFree(Vec3 at, double speed, double near) {
		Vec3 way = at.subtract(mob.position());
		Pilot.Room room = roomBy(at);
		return pilot.divesFree(way.x, way.y, way.z, speed, near,
				(x, y, z) -> room.at(x - way.x, y - way.y, z - way.z));
	}

	/** Where its body has room on a dive to a goal, by how far from that it is. What is not loaded is none. */
	Pilot.Room roomBy(Vec3 goal) {
		AABB body = mob.getBoundingBox().move(goal.subtract(mob.position()));
		return (x, y, z) -> {
			// Low down it comes past what stands by its goal.
			double off = y > PASSES_BY ? DIVES_CLEAR : 0;
			AABB there = body.move(x, y, z).inflate(off, 0, off);
			return space.isEmpty(there) || mob.level().hasChunkAt(BlockPos.containing(goal.x + x, goal.y + y, goal.z + z))
					&& mob.level().noCollision(mob, there);
		};
	}

	/** It struck its prey out of a dive: from the next {@link #skid} on it comes down with it. */
	void struck() {
		skid.begin();
	}

	/**
	 * Goes down with what it struck and over the ground on its feet to a stop, sooner short of a wall, an edge or water.
	 *
	 * @return whether it is still on its way; false too where it is too high for that and flies on
	 */
	boolean skid() {
		if (!airborne) {
			return false;
		}
		boolean onFeet = onFeet();
		// The ground under its feet does not hold it up: it brakes by itself.
		if (!onFeet || mob.horizontalCollision) {
			felt();
		}
		if (!skid.goesOn(onFeet)) {
			coast();
			return false;
		}
		if (onFeet) {
			skid.touch();
		}
		if (skid.stands()) {
			comeToRest();
			return false;
		}
		skid.step(onFeet);
		step();
		return true;
	}

	private boolean onFeet() {
		return mob.onGround() || mob.verticalCollisionBelow;
	}

	/** Gives the flight up where it is: in the air it falls. */
	public void stop() {
		if (flying) {
			mob.setNoGravity(false);
			letGo();
		}
	}

	/** Leaves the animal in the air to another way of moving, which holds it up from now on. */
	void letGo() {
		flying = false;
		airborne = false;
		goal = null;
		landing = null;
		flutter.end();
		drop.end();
		mob.flightSignal(FlightSignal.NONE);
	}

	/** Whether it is in the air this tick, to be flown; until then it gets ready to leap towards the goal. */
	private boolean ready(Vec3 to) {
		return ready(to, false);
	}

	/** @param landing whether it may stay on the ground it came to */
	private boolean ready(Vec3 to, boolean landing) {
		if (!flying) {
			takeOff();
		}
		this.landing = landing ? to : null;
		mob.resetFallDistance();
		if (flutter.goes() || drop.goes()) {
			// Something came in its way, or it is to go elsewhere: it flies on from here.
			flutter.end();
			drop.end();
			adopt();
		}
		if (airborne) {
			felt();
			if (landing || grounded <= GROUNDED) {
				return true;
			}
			// Something brought it down: it leaps again, the way that is free now.
			airborne = false;
			takeOff.anew();
			mob.setNoGravity(false);
			mob.flightSignal(FlightSignal.NONE);
		}
		if (!takeOff.ready(to)) {
			return false;
		}
		flyer.rest((mob.tickCount - stepped) * TICK);
		mob.setNoGravity(true);
		airborne = true;
		start();
		if (landing && fluttersTo(to)) {
			flutter.begin();
			flutter.step();
			return false;
		}
		takeOff.leap(to);
		return true;
	}

	/** Takes over one that is in the air already, from before a reload or from another way of moving. */
	private void adopt() {
		airborne = true;
		start();
		lookout.join();
		Vec3 way = mob.getDeltaMovement().scale(SECOND);
		boolean goes = way.horizontalDistance() > 1;
		double heading = goes ? Math.atan2(-way.x, way.z) : mob.getYRot() * Mth.DEG_TO_RAD;
		pilot.anew();
		flyer.start(heading, way.horizontalDistance(), way.y);
	}

	private void start() {
		before = mob.position();
		age = 0;
		grounded = 0;
		goal = null;
		round = null;
		stuck = 0;
		stuckAt = mob.position();
		risingAir = 0;
		approach.anew();
		hemmedIn.anew();
	}

	/** What the last step came to: something may have stopped or pushed it. */
	private void felt() {
		Vec3 moved = mob.position().subtract(before);
		// A change of what it does may leave a tick without a step.
		int ticks = Math.max(1, mob.tickCount - stepped);
		moved = moved.scale(1.0 / ticks);
		if (age > 0 && moved.distanceToSqr(flyer.dx(), flyer.dy(), flyer.dz()) > 1.0E-4) {
			flyer.bumped(moved.x, moved.y - risingAir * TICK, moved.z, TICK);
		}
		grounded = mob.onGround() ? grounded + 1 : 0;
	}

	private void step() {
		hemmedIn.flies(cruise(), this::leadsOut);
		before = mob.position();
		stepped = mob.tickCount;
		mob.setDeltaMovement(flyer.dx(), flyer.dy(), flyer.dz());
		face(mob, (float) Math.toDegrees(flyer.heading()));
		if (age % SIGNAL == 0) {
			mob.flightSignal(FlightSignal.of(flyer));
		}
		age++;
	}

	/** Turns an animal, its body with it. */
	static void face(AnimatedMob mob, float yaw) {
		yaw = Mth.wrapDegrees(yaw);
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
	}

	private void touchDown() {
		comeToRest();
		clips.land();
	}

	private void comeToRest() {
		mob.setNoGravity(false);
		// As one that stands: with no way down the next move would find no ground under it.
		mob.setDeltaMovement(0, -mob.getGravity(), 0);
		letGo();
	}

	/**
	 * Whether it may still come to the goal: it has the time of a flight there with a turn, a climb and a second try, and
	 * something that holds it still ends it sooner.
	 */
	private boolean headway(Vec3 to, double speed) {
		if (goal == null || goal.distanceToSqr(to) > 4) {
			if (goal == null || goal.distanceToSqr(to) > 64) {
				pilot.anew();
			}
			spent = 0;
			approach.newGoal();
			drop.anew();
			over = 0;
			looksAgain = LOOKS_AGAIN;
			stuck = 0;
			stuckAt = mob.position();
			way = to.distanceTo(mob.position());
			double higher = to.y - mob.getY();
			allowed = (int) (SECOND * (3 * way / speed + Math.max(20 + 2 * Math.max(0, higher), -higher / CIRCLES_DOWN)));
		}
		boolean may = !held() && ++spent <= allowed;
		goal = may ? to : null;
		return may;
	}

	/** Whether it has not got away from one spot for a while. One that circles there has: it may come back to it. */
	private boolean held() {
		if (stuckAt.distanceToSqr(mob.position()) >= HARDLY * HARDLY) {
			stuck = 0;
			stuckAt = mob.position();
			return false;
		}
		if (++stuck <= (lookout.flutters() ? STUCK_FLUTTERING : STUCK)) {
			return false;
		}
		stuck = 0;
		return true;
	}

	/** Tells the pilot what lies round it on its way to a goal, null while it circles, where the air rises so fast. */
	private void look(@Nullable Vec3 to, double rises) {
		double aside = lookout.look(to, age);
		pilot.surroundings(ease(rises), lookout.room(), lookout.leastClimb(), aside);
	}

	private double ease(double rises) {
		return risingAir += Math.clamp(rises - risingAir, -SETS_IN * TICK, SETS_IN * TICK);
	}
}
