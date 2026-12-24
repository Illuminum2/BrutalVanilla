package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.flight.Airframe;
import brutalvanilla.flight.FlightSignal;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Pilot;
import brutalvanilla.flight.Roaming;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How an animal flies: a behaviour says each tick where to and how, and this moves the bird there by the flight model
 * ({@link Flyer}, {@link Pilot}), looks out for what stands in the way, takes off and lands. It alone sets a flying
 * animal's velocity, facing and flight clips. Server only.
 *
 * <p>Call one of {@link #toward}, {@link #soar}, {@link #land}, {@link #dive} or {@link #coast} every tick while it is
 * {@link #flying}; the first on the ground takes off. Speeds are blocks per second; an effort is the most power it
 * gives, as a share of full power.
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

	private static final String TAKE_OFF = "take_off", LAND = "land", SKID = "skid";
	/** The mark of {@code take_off} at which its feet leave the ground, and of {@code land} at which they touch it. */
	private static final String LEAVE = "leave", TOUCH = "touch";
	/** The mark of {@code skid} at which it has come to rest, and the seconds that takes it without that clip. */
	private static final String STOP = "stop";
	private static final float STOPS = 0.6F;
	/** Seconds an alarmed bird takes from its fright to leaving the ground. Estimate. */
	private static final float FLUSHES = 0.3F;
	private static final double TICK = 1 / AnimatedMob.TICKS_PER_SECOND;
	private static final int SECOND = (int) AnimatedMob.TICKS_PER_SECOND;

	/** Ticks between two looks at what lies ahead, and between two signals to the clients. */
	private static final int LOOK = 5, SIGNAL = 3;
	/** Seconds it looks ahead. */
	private static final double AHEAD = 2.5;
	/** A look reads the ground at every block of the way, and at so many places at most. */
	private static final int STEPS = 20;
	/** Blocks it keeps over what it flies over. */
	private static final double CLEARANCE = 1.5;
	/** Blocks round its goal where only what is higher than the goal is in its way: the rest it may land on. */
	private static final double NEAR = 3;
	/** Seconds from seeing something in its way to being in the turn away from it. */
	private static final double REACTS = 0.9;
	/** The share of its steepest bank it turns away with where that is enough. */
	private static final double GENTLE = 0.65;
	/** Ticks it keeps turning to the side it once chose to get out of the way of something. */
	private static final int KEEPS_SIDE = 3 * SECOND;
	/** Bank of a soaring bird's common circle, radians (estimate). */
	private static final double SOARS = Math.toRadians(27);
	/** The share of its height over the ground that a soaring bird lets go again before it climbs. */
	private static final double SINKS_TO = 0.3;
	/** Blocks over the ground from which the air rises at its full speed: near it, it only gathers. */
	private static final double RISES_FROM = 8;
	/** Where it comes in to a spot from if something stands in the direct way: so far off, at one of these slopes. */
	private static final double COMES_FROM = 6;
	private static final double[] SLOPES = {0.5, 0.15, 1.2};
	/** Between things that stand round its landing place it comes in from so many turning circles off, at this slope. */
	private static final double COMES_ROUND = 3, GLIDES_IN = 0.3;
	/** Blocks per second it comes down at in circles, at least. */
	private static final double CIRCLES_DOWN = 3;
	/** Blocks per second the air it soars in rises more than it sinks, at most; and how fast that sets in. */
	private static final double LIFT = 2, SETS_IN = 1.5;

	/** Ways shorter than this it flies straight; on longer ones it travels so high for their length, within bounds. */
	private static final double HOP = 12, HEIGHT_FOR_WAY = 0.12, TRAVELS_LEAST = 3, TRAVELS_MOST = 15;
	/** Ticks between two looks at the ground along its way, at points so many blocks apart. */
	private static final int SURVEYS = 20;
	private static final double APART = 4;

	/** How much faster it glides from one patch of rising air to the next. */
	private static final double GLIDES_ON = 1.2;
	/** Radians of bank from which it is turning. */
	private static final double LEANS = 0.05;

	/** Blocks ahead at which it looks for an edge to drop from, and from there on over which it falls for its first speed. */
	private static final double EDGE = 2.5, DROPS_OVER = 8;
	/** Blocks of free air ahead from which on it leaves a perch rather than the ground. */
	private static final double LEDGE = 3;
	/** Blocks past an edge at which it no longer stands on it. */
	private static final double FOOT = 0.4;

	/** Ticks a take-off may wait for the animal to get out of what it does. */
	private static final int READY = 3 * SECOND;
	/** Blocks ahead that are free where it takes off to, if any way is. */
	private static final int CLIMB_OUT = 12;
	/** Blocks it stays short of the chunks whose animals stand still. */
	private static final double SHORT_OF = 4;
	/** Ticks it must be able to fly straight on before it ends a turn away from that edge. */
	private static final int OFF_EDGE = 15;
	/** Blocks round a goal that may be its own: the crown or the rock it lies on. */
	private static final double SPOT = 3;
	/** Degrees a tick it turns towards its goal before it leaps. */
	private static final float TURN = 14;
	/** Leaps in blocks per second, forward and up: from the ground, to a hop from a perch, and to drop off one. */
	private static final double[] FROM_GROUND = {2.6, 3.1}, FROM_PERCH = {2.2, 1.5}, TO_DROP = {2.2, 0.8};
	/** A bird that stalls at this speed or a faster one leaps with those; a slower and smaller one in proportion. */
	private static final double FULL_LEAP = 4.4;

	/** Blocks per second it skids at when its feet meet the ground, at most, and the seconds in which it slows to that. */
	private static final double SKIDS = 7, SLOWS = 0.15;
	/** Speed down that keeps it on the ground, and speed over it at which it stands, in blocks per second. */
	private static final double PRESSES = 1, STANDS = 0.3;
	/** Blocks of free fall under it from which it does not come down with what it struck but flies on. */
	private static final double FALLS_WITH = 3;
	/** Blocks between two looks along the way it skids. */
	private static final double SLIDES = 0.5;
	/** Ticks after which it no longer skids, whatever happens. */
	private static final int SKIDDED = 2 * SECOND;

	/** Cosine of the turn of its goal (45 degrees) after which it looks for a new way to leap. */
	private static final double SAME_WAY = 0.7;
	/** Ticks on its feet after which a flight that did not mean to land has. */
	private static final int GROUNDED = 10;
	/** Blocks moved in {@link #STUCK} ticks below which it does not get on. */
	private static final double HARDLY = 1.5;
	private static final int STUCK = 2 * SECOND;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;

	/** Between {@link #takeOff} and its landing, and between its leap and its landing. */
	private boolean flying;
	private boolean airborne;
	/** Ticks since it was to take off. */
	private int waited;
	/** The heading to its goal for which it chose {@link #faces}. */
	private double bound;
	/** The heading it leaps in, degrees. */
	private float faces;
	private int age;
	private int grounded;
	/** Where it was at its last step, and the tick of it. */
	private Vec3 before = Vec3.ZERO;
	private int stepped;

	private @Nullable Vec3 goal;
	/** Ticks this goal has been flown for, and may be. */
	private int spent;
	private int allowed;
	/** Blocks to the goal when it was given. */
	private double way;
	/** Height it travels at on its way to the goal; negative infinity straight to it. */
	private double travels = Double.NEGATIVE_INFINITY;
	/** Centre of the circle it flies while it has no goal. */
	private @Nullable Vec3 round;
	/** The patches of rising air it soars in, once it has soared. */
	private @Nullable Roaming roaming;
	private Vec3 stuckAt = Vec3.ZERO;
	private int stuck;

	/** The place it first flies to, to come in to its landing from a free side. */
	private @Nullable Vec3 gate;
	/** The place it comes round by to its landing, from the side that is open. */
	private @Nullable Vec3 again;

	/** How it slows on the ground after a strike, in blocks per second squared, 0 until its feet are there; and its ticks since. */
	private double brakes;
	private int skidded;

	/** Where it last leapt off. */
	private Vec3 perch = Vec3.ZERO;
	/** Blocks from there to the edge it dropped from. */
	private double edge;

	private double risingAir;
	private double room;
	private double leastClimb = Double.NEGATIVE_INFINITY;
	private double aside;
	private int asideLeft;
	private int side = 1;
	/** Whether it turns away from the ticking edge, see {@link #turnFromEdge}. */
	private boolean edging;

	Wings(AnimatedMob mob, Airframe frame) {
		this.mob = mob;
		flyer = new Flyer(frame);
		pilot = new Pilot(flyer, TICK);
	}

	/** Whether it is on its way down to that place. */
	boolean landsAt(Vec3 at) {
		return airborne && goal != null && goal.distanceToSqr(at) < 1;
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
		double top = height(mob.getX(), mob.getZ());
		for (int i = 0; i < 16; i++) {
			double way = (i % 2 + 1) * soarRadius();
			double side = i * Math.PI / 8;
			top = Math.max(top, height(mob.getX() + way * Math.cos(side), mob.getZ() + way * Math.sin(side)));
		}
		return top;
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

	/** How far across a place is once it has turned to face it, leaning over by so much; 0 if it cannot from here. */
	double facesFrom(Vec3 to, double bank) {
		double across = Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
		double aside = across * Math.abs(Math.sin(off(to)));
		return Math.sqrt(Math.max(0, across * across - 2 * pilot.envelope().circleAt(bank) * aside));
	}

	/** How far to the right of its heading a place lies, in radians; left is negative. */
	double off(Vec3 to) {
		return Math.IEEEremainder(headingTo(to) - flyer.heading(), 2 * Math.PI);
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
		waited = 0;
		mob.stopMove();
		mob.getNavigation().stop();
		if (has(TAKE_OFF)) {
			float leaves = mob.rig().clip(TAKE_OFF).marks().getOrDefault(LEAVE, 0F);
			if (leaves > push) {
				mob.playFrom(TAKE_OFF, leaves - push);
			} else {
				mob.play(TAKE_OFF);
			}
		}
	}

	/** Flies towards a goal. False once it finds no way there; it flies on for whoever asks again. */
	public boolean toward(Vec3 to, double speed, double effort) {
		return toward(to, speed, effort, false);
	}

	/** As {@link #toward}, after another in the air: up on the same rising air that carries that one. */
	public boolean after(Vec3 other, double speed) {
		double across = Math.hypot(other.x - mob.getX(), other.z - mob.getZ());
		// Far behind it climbs straight after it: circles to win height would leave it further behind.
		double most = across > 4 * pilot.envelope().turningCircle(CALM) ? 0.7 * across * Math.tan(pilot.envelope().steepestClimb(HARD))
				: Double.POSITIVE_INFINITY;
		return toward(other.with(Direction.Axis.Y, Math.min(other.y, mob.getY() + most)), speed, HARD, true);
	}

	private boolean toward(Vec3 to, double speed, double effort, boolean soars) {
		if (!ready(to)) {
			return true;
		}
		round = null;
		boolean way = headway(to, speed);
		look(to, soars || winds() ? rises(to.y - mob.getY()) : 0);
		pilot.toward(to.x - mob.getX(), to.y - mob.getY(), to.z - mob.getZ(), speed, effort);
		step();
		return way;
	}

	/** Flies on in circles where it is, with no goal for now. */
	public void coast() {
		if (!ready(mob.position())) {
			return;
		}
		goal = null;
		double radius = 1.3 * pilot.envelope().turningCircle(CALM);
		if (round == null) {
			side = flyer.bank() < 0 ? -1 : 1;
			round = mob.position().add(-Math.cos(flyer.heading()) * radius * side, 0,
					-Math.sin(flyer.heading()) * radius * side);
		}
		look(null, 0);
		pilot.circle(round.x - mob.getX(), round.y - mob.getY(), round.y - mob.getY(), round.z - mob.getZ(), radius, side, cruise(), CALM);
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
			side = 0;
		}
		boolean inside = roaming.inside(dx, dz);
		double up = place.y - mob.getY();
		double low = up + Math.max(roaming.bottom(), -SINKS_TO * (room + up));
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
		if (side == 0 || Math.hypot(x, z) < radius / 2) {
			// Wherever it comes from, it goes round the way that turns it least.
			side = Math.abs(flyer.bank()) > LEANS ? flyer.bank() < 0 ? -1 : 1
					: -Math.cos(flyer.heading()) * x - Math.sin(flyer.heading()) * z < 0 ? -1 : 1;
		}
		pilot.circle(x, low, high, z, radius, side, speed, effort);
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
		return Mth.clamp(sinks + 0.25 * high, 0, sinks + LIFT) * Math.min(1, room / RISES_FROM);
	}

	/** Flies to a spot and lands on it with its feet. */
	public Landing land(Vec3 place, double speed, double effort) {
		Vec3 spot = onTop(place);
		if (!ready(spot, true)) {
			return Landing.FLYING;
		}
		boolean touches = mob.onGround() || mob.verticalCollisionBelow;
		double across = Math.hypot(spot.x - mob.getX(), spot.z - mob.getZ());
		double under = mob.getY() - spot.y;
		if (across < 1 && under > -0.5 && under < 1 && touches || across < 0.25 && Math.abs(under) < 0.2
				|| grounded > GROUNDED) {
			touchDown();
			return Landing.LANDED;
		}
		round = null;
		if (!headway(spot, speed)) {
			coast();
			return Landing.BLOCKED;
		}
		if (again != null) {
			if (Math.hypot(again.x - mob.getX(), again.z - mob.getZ()) < NEAR) {
				again = null;
			} else {
				flyBy(again, speed, effort);
				return Landing.FLYING;
			}
		}
		if (!pilot.settling() && (age + mob.getId()) % LOOK == 0) {
			if (across > 2 * COMES_FROM || seen(mob.position(), spot)) {
				gate = null;
			} else if (gate == null) {
				gate = gate(spot);
				if (gate == null) {
					coast();
					return Landing.BLOCKED;
				}
			}
		}
		if (gate != null) {
			flyBy(gate, speed, effort);
			return Landing.FLYING;
		}
		if (spent % SURVEYS == 1) {
			travels = travels(spot);
		}
		look(spot, winds() ? rises(spot.y - mob.getY()) : 0);
		boolean down = pilot.descending(), up = pilot.ascending();
		pilot.land(spot.x - mob.getX(), spot.y - mob.getY(), spot.z - mob.getZ(), travels - mob.getY(), speed, effort);
		if (down && !pilot.descending() || !up && pilot.ascending() && across < COMES_ROUND * pilot.envelope().turningCircle(0)) {
			// Down from its circles, or too low by now: on from here it may run into what stands round the place.
			again = openSide(spot);
		}
		step();
		return Landing.FLYING;
	}

	private void flyBy(Vec3 place, double speed, double effort) {
		look(place, 0);
		pilot.toward(place.x - mob.getX(), place.y - mob.getY(), place.z - mob.getZ(), speed, effort);
		step();
	}

	/** Dives at a goal on folded wings, no faster than {@code speed}. It does not pull out by itself. */
	public void dive(Vec3 at, double speed) {
		if (!ready(at)) {
			return;
		}
		goal = null;
		// Known when it is broken off low: it pulls out at once.
		room = below();
		aside = 0;
		pilot.surroundings(ease(0), Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0);
		round = null;
		pilot.dive(at.x - mob.getX(), at.y - mob.getY(), at.z - mob.getZ(), speed);
		step();
	}

	/** It struck its prey out of a dive: from the next {@link #skid} on it comes down with it. */
	void struck() {
		brakes = 0;
		skidded = 0;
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
		boolean down = mob.onGround() || mob.verticalCollisionBelow;
		// The ground under its feet does not hold it up: it brakes by itself.
		if (!down || mob.horizontalCollision) {
			felt();
		}
		if (++skidded > SKIDDED || !down && brakes == 0 && (below() > FALLS_WITH || overWater())) {
			coast();
			return false;
		}
		double forward = flyer.forward();
		if (down && brakes == 0) {
			brakes = Math.max(1, Math.min(forward, SKIDS)) / touchesDown();
		}
		if (brakes > 0 && forward < STANDS) {
			comeToRest();
			return false;
		}
		double slows = Math.max(0, forward - SKIDS) / SLOWS;
		if (brakes > 0) {
			double free = slideway(forward * forward / (2 * brakes));
			slows = Math.max((forward - SKIDS) / TICK, Math.max(brakes, forward * forward / (2 * free)));
		}
		pilot.skid(-Math.min(slows, forward / TICK), down ? (-PRESSES - flyer.up()) / TICK : -Airframe.GRAVITY);
		step();
		return true;
	}

	/** Plays its feet's meeting with the ground, and says how many seconds it slides from there. */
	private float touchesDown() {
		if (has(SKID)) {
			mob.playFrom(SKID, 0);
			return mob.rig().clip(SKID).marks().getOrDefault(STOP, STOPS);
		}
		playLanding();
		return STOPS;
	}

	/** Blocks it can slide on the way it faces, at most so many: up to a wall, an edge, water or where nothing ticks. */
	private double slideway(double far) {
		double x = -Math.sin(flyer.heading()), z = Math.cos(flyer.heading());
		double step = mob.maxUpStep(), down = 0;
		for (double way = SLIDES; way < far + SLIDES; way += SLIDES) {
			AABB at = mob.getBoundingBox().move(x * way, step - down, z * way);
			if (!mob.level().noCollision(mob, at) || mob.level().noCollision(mob, at.move(0, -step - 1.1, 0))
					|| mob.level().containsAnyLiquid(at.move(0, -step, 0)) || !ticks(mob.getX() + x * way, mob.getZ() + z * way)) {
				return way - SLIDES + 0.01;
			}
			if (mob.level().noCollision(mob, at.move(0, -step - 1, 0))) {
				down++;
			}
		}
		return far;
	}

	private boolean overWater() {
		BlockPos ground = BlockPos.containing(mob.getX(), height(mob.getX(), mob.getZ()) - 0.5, mob.getZ());
		return !mob.level().getFluidState(ground).isEmpty();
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
		mob.resetFallDistance();
		if (airborne) {
			felt();
			if (landing || grounded <= GROUNDED) {
				return true;
			}
			// Something brought it down: it leaps again, the way that is free now.
			airborne = false;
			waited = 0;
			mob.setNoGravity(false);
			mob.flightSignal(FlightSignal.NONE);
		}
		double way = headingTo(to);
		if (waited == 0 || Math.cos(way - bound) < SAME_WAY) {
			bound = way;
			faces = Mth.wrapDegrees((float) Math.toDegrees(free(way, to)));
		}
		Clip action = mob.action();
		boolean leaving = action != null && action.name().equals(TAKE_OFF);
		boolean busy = action != null && !leaving;
		mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
		if (!busy) {
			face(Mth.approachDegrees(mob.getYRot(), faces, TURN));
		}
		boolean faced = Math.abs(Mth.degreesDifference(mob.getYRot(), faces)) < 1;
		if (++waited < READY && (busy || leaving && !done(action) || !faced)) {
			return false;
		}
		if (leaving) {
			mob.cut();
		}
		leap(to);
		return true;
	}

	/** Whether the clip is at the mark where its feet leave the ground. */
	private boolean done(Clip takeOff) {
		return mob.actionState().playTime(mob.level().getGameTime() * TICK) >= takeOff.marks().getOrDefault(LEAVE, 0F);
	}

	private void leap(Vec3 to) {
		flyer.rest((mob.tickCount - stepped) * TICK);
		mob.setNoGravity(true);
		airborne = true;
		start();
		perch = mob.position();
		lookOverEdge();
		pilot.surroundings(0, room, Double.NEGATIVE_INFINITY, 0);
		double[] leap = room < LEDGE ? FROM_GROUND : pilot.drops() || to.y < mob.getY() - 1 ? TO_DROP : FROM_PERCH;
		double share = Math.min(1, flyer.frame().stall() / FULL_LEAP);
		pilot.leap(mob.getYRot() * Mth.DEG_TO_RAD, leap[0] * share, leap[1] * share, to.y - mob.getY(), edge);
	}

	/** Takes over one that is in the air already, from before a reload or from another way of moving. */
	private void adopt() {
		airborne = true;
		perch = Vec3.ZERO;
		start();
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
		risingAir = 0;
		gate = null;
		leastClimb = Double.NEGATIVE_INFINITY;
		aside = 0;
		asideLeft = 0;
		edging = false;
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
		before = mob.position();
		stepped = mob.tickCount;
		mob.setDeltaMovement(flyer.dx(), flyer.dy(), flyer.dz());
		face((float) Math.toDegrees(flyer.heading()));
		if (age % SIGNAL == 0) {
			mob.flightSignal(FlightSignal.of(flyer));
		}
		age++;
	}

	private void face(float yaw) {
		yaw = Mth.wrapDegrees(yaw);
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
	}

	private void touchDown() {
		comeToRest();
		playLanding();
	}

	private void comeToRest() {
		mob.setNoGravity(false);
		mob.setDeltaMovement(Vec3.ZERO);
		letGo();
	}

	private void playLanding() {
		if (has(LAND)) {
			Clip land = mob.rig().clip(LAND);
			mob.playFrom(LAND, land.marks().getOrDefault(TOUCH, 0F));
		}
	}

	private boolean has(String clip) {
		return mob.rig().clips().stream().anyMatch(c -> c.name().equals(clip));
	}

	// --- Whether it gets there --------------------------------------------------------------------------------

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
			again = null;
			stuck = 0;
			stuckAt = mob.position();
			way = to.distanceTo(mob.position());
			double higher = to.y - mob.getY();
			allowed = (int) (SECOND * (3 * way / speed + Math.max(20 + 2 * Math.max(0, higher), -higher / CIRCLES_DOWN)));
		}
		goal = to;
		if (++stuck > STUCK) {
			if (stuckAt.distanceToSqr(mob.position()) < HARDLY * HARDLY) {
				goal = null;
				return false;
			}
			stuck = 0;
			stuckAt = mob.position();
		}
		if (++spent > allowed) {
			goal = null;
			return false;
		}
		return true;
	}

	// --- What lies ahead --------------------------------------------------------------------------------------

	/**
	 * Tells the pilot what lies round it, looking anew every few ticks.
	 *
	 * @param to its goal, null while it circles
	 * @param rises blocks per second the air rises here
	 */
	private void look(@Nullable Vec3 to, double rises) {
		if ((age + mob.getId()) % LOOK == 0 || age <= 1) {
			boolean gone = goneFrom();
			if (gone) {
				room = below();
			}
			if (gone || room < LEDGE) {
				lookAhead(to);
			}
		}
		boolean turnsBack = (goneFrom() || room < LEDGE) && turnFromEdge();
		if (asideLeft > 0) {
			asideLeft--;
		}
		pilot.surroundings(ease(rises), room, leastClimb, turnsBack ? side : aside);
	}

	/** Whether it is off the place it stood on. */
	private boolean goneFrom() {
		return mob.position().subtract(perch).horizontalDistance() > edge + FOOT;
	}

	/** The height to travel at to a place: the farther, the higher over the highest thing on its way. */
	private double travels(Vec3 to) {
		double dx = to.x - mob.getX(), dz = to.z - mob.getZ();
		double left = Math.hypot(dx, dz);
		if (left < HOP || roofed(to) || height(mob.getX(), mob.getZ()) > mob.getEyeY()) {
			return Double.NEGATIVE_INFINITY;
		}
		double top = to.y;
		int steps = Math.min(STEPS, (int) (left / APART));
		for (int i = 0; i < steps; i++) {
			top = Math.max(top, height(mob.getX() + dx * i * APART / left, mob.getZ() + dz * i * APART / left));
		}
		return top + Math.clamp(HEIGHT_FOR_WAY * way, TRAVELS_LEAST, TRAVELS_MOST);
	}

	private double ease(double rises) {
		return risingAir += Math.clamp(rises - risingAir, -SETS_IN * TICK, SETS_IN * TICK);
	}

	private void lookAhead(@Nullable Vec3 to) {
		double far = to == null ? Double.POSITIVE_INFINITY : Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
		double heading = flyer.heading();
		double speed = Math.max(flyer.forward(), flyer.frame().stall());
		boolean covered = height(mob.getX(), mob.getZ()) > mob.getEyeY() || to != null && roofed(to);
		leastClimb = covered || to == null ? Double.NEGATIVE_INFINITY
				: climbOver(to, headingTo(to), 0, 0, Math.min(AHEAD * speed, far));

		// What it would run into on the curve it flies while it can still turn away.
		aside = 0;
		double turns = 1.5 * pilot.envelope().turningCircle(HARD) + REACTS * speed;
		// Its way ends at the goal only if it gets there on this pass: too high, it flies on over it.
		boolean arrives = to != null && Math.abs(off(to)) < 0.6 && mob.getY() - to.y < 0.5 * far + 0.5;
		double way = arrives ? Math.min(turns, far) : turns;
		double bent = flyer.bend();
		if (pilot.settling() || way < 1) {
			return;
		}
		double ahead = covered ? inside(heading, bent, way) : climbOver(to, heading, bent, bent, way);
		// On its way down it goes over nothing: it stays in the free air it circles in.
		double most = pilot.descending() ? 0 : pilot.envelope().steepestClimb(HARD);
		if (ahead <= most) {
			leastClimb = Math.max(leastClimb, ahead);
			return;
		}
		if (asideLeft == 0) {
			double right = around(to, 1, covered, turns), left = around(to, -1, covered, turns);
			// Where neither side is better, the goal's.
			side = Math.abs(right - left) > 0.05 ? right < left ? 1 : -1 : to != null && off(to) < 0 ? -1 : 1;
		} else if (around(to, side, covered, turns) > most && around(to, -side, covered, turns) <= most) {
			side = -side;
		}
		asideLeft = KEEPS_SIDE;
		// No harder than it must: a steep bank costs it the height it could win meanwhile.
		aside = around(to, side * GENTLE, covered, turns) <= most ? side * GENTLE : side;
	}

	/**
	 * At the last moment at which it still gets round short of the ticking edge it turns away, at its steepest: to the
	 * side on which it does, and from two of them to the one it leans to.
	 */
	private boolean turnFromEdge() {
		double reach = 2 * pilot.envelope().turningCircle(HARD) + 2 * REACTS * flyer.forward() + SHORT_OF;
		if (ticks(mob.getX() + reach, mob.getZ() + reach) && ticks(mob.getX() + reach, mob.getZ() - reach)
				&& ticks(mob.getX() - reach, mob.getZ() + reach) && ticks(mob.getX() - reach, mob.getZ() - reach)) {
			return edging = false;
		}
		// Once it turns away it goes on until it could fly straight on for a while.
		int later = edging ? OFF_EDGE : LOOK;
		double meanwhile = edging ? 0 : flyer.bank();
		int right = pilot.envelope().turnsAway(1, later, meanwhile, this::lives);
		int left = pilot.envelope().turnsAway(-1, later, meanwhile, this::lives);
		int turning = (int) Math.signum(aside);
		edging = !(turning == 0 ? Math.max(right, left) == Integer.MAX_VALUE
				: (turning > 0 ? right : left) == Integer.MAX_VALUE);
		if (!edging) {
			return false;
		}
		right = pilot.envelope().turnsAway(1, 0, 0, this::lives);
		left = pilot.envelope().turnsAway(-1, 0, 0, this::lives);
		side = right != left ? right > left ? 1 : -1 : flyer.bank() < 0 ? -1 : 1;
		asideLeft = KEEPS_SIDE;
		return true;
	}

	private boolean lives(double x, double z) {
		return ticks(mob.getX() + x, mob.getZ() + z);
	}

	/** The climb angle that clears a turn at a share of its steepest bank, right positive. */
	private double around(@Nullable Vec3 to, double share, boolean covered, double far) {
		double bent = 0.85 * Math.signum(share) / pilot.envelope().turningCircle(HARD, Math.abs(share));
		return covered ? inside(flyer.heading(), bent, far) : climbOver(to, flyer.heading(), flyer.bend(), bent, far);
	}

	/**
	 * The climb angle that clears the ground, trees and roofs on a way that bends by so many radians a block: by
	 * {@code now} at first and, once it has rolled into the turn, by {@code then}.
	 */
	private double climbOver(@Nullable Vec3 to, double heading, double now, double then, double far) {
		double most = Double.NEGATIVE_INFINITY;
		double rolling = REACTS * Math.max(flyer.forward(), 1);
		double course = heading;
		double x = mob.getX(), z = mob.getZ();
		int steps = Math.clamp((int) Math.ceil(far), 1, STEPS);
		double step = far / steps;
		for (int i = 1; i <= steps && far > 0; i++) {
			double way = step * i;
			double rolled = Math.min(1, way / rolling);
			double bend = (now + (then - now) * rolled) * step;
			x -= Math.sin(course + bend / 2) * step;
			z += Math.cos(course + bend / 2) * step;
			course += bend;
			boolean lives = ticks(x - Math.sin(course) * SHORT_OF, z + Math.cos(course) * SHORT_OF);
			double top = lives ? height(x, z) : Double.POSITIVE_INFINITY;
			boolean at = to != null && Math.hypot(to.x - x, to.z - z) < NEAR;
			if (!at || top > to.y + 0.2) {
				double over = at ? 0.3 : Math.min(CLEARANCE, 0.15 * way);
				most = Math.max(most, Math.atan2(top + over - mob.getY(), way));
			}
		}
		return most;
	}

	/** Under a roof or a crown, where the ground's height says nothing: straight up with something ahead, else none. */
	private double inside(double heading, double bent, double far) {
		Vec3 from = mob.getBoundingBox().getCenter();
		double climb = Math.clamp(flyer.climb(), -0.5, 0.5);
		double course = heading + Math.clamp(bent * far / 2, -1.2, 1.2);
		Vec3 on = from.add(-Math.sin(course) * far, Math.tan(climb) * far, Math.cos(course) * far);
		return clear(from, on) ? Double.NEGATIVE_INFINITY : Math.PI / 2;
	}

	/** Whether something over a goal keeps it from being reached from above. */
	private boolean roofed(Vec3 to) {
		int roof = height(to.x, to.z);
		return roof > to.y + 1 && roof > mob.getY();
	}

	/** Whether its body, feet and head, has a free way from one place to another. */
	private boolean seen(Vec3 from, Vec3 to) {
		return clear(from.add(0, 0.1, 0), to.add(0, 0.1, 0))
				&& clear(from.add(0, mob.getBbHeight(), 0), to.add(0, mob.getBbHeight(), 0));
	}

	/** A place with a free way down to a spot, the one nearest to the side it is on; null with none. */
	private @Nullable Vec3 gate(Vec3 spot) {
		double from = headingTo(spot) + Math.PI;
		for (double slope : SLOPES) {
			for (int i = 0; i < 8; i++) {
				double side = from + turn(i);
				Vec3 place = spot.add(-Math.sin(side) * COMES_FROM, slope * COMES_FROM, Math.cos(side) * COMES_FROM);
				if (seen(place, spot)) {
					return place;
				}
			}
		}
		return null;
	}

	/**
	 * A place to glide in to a spot from with nothing under the way, of several the one most nearly ahead; null with
	 * none, and where every side is open.
	 */
	private @Nullable Vec3 openSide(Vec3 spot) {
		double far = COMES_ROUND * pilot.envelope().turningCircle(0);
		double high = Math.max(1, Math.min(mob.getY() - spot.y, GLIDES_IN * far));
		Vec3 best = null;
		int open = 0;
		for (int i = 0; i < 8; i++) {
			double side = i * Math.PI / 4;
			if (opens(spot, side, far)) {
				open++;
				Vec3 place = spot.add(-Math.sin(side) * far, high, Math.cos(side) * far);
				best = best == null || Math.abs(off(place)) < Math.abs(off(best)) ? place : best;
			}
		}
		return open < 8 ? best : null;
	}

	private boolean opens(Vec3 spot, double side, double far) {
		for (double way = 2; way <= far; way++) {
			double x = spot.x - Math.sin(side) * way, z = spot.z + Math.cos(side) * way;
			if (!ticks(x, z) || height(x, z) >= spot.y + GLIDES_IN * way) {
				return false;
			}
		}
		return true;
	}

	private boolean clear(Vec3 from, Vec3 to) {
		return mob.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
				.getType() == HitResult.Type.MISS;
	}

	/** Whether animals move there: past the edge of the ticking chunks it would hang still in the air. */
	private boolean ticks(double x, double z) {
		return ((ServerLevel) mob.level()).isPositionEntityTicking(BlockPos.containing(x, mob.getY(), z));
	}

	/** Whether it can fly straight to that column: it turns off short of the ticking edge. */
	boolean reaches(double x, double z) {
		double way = Math.max(1, Math.hypot(x - mob.getX(), z - mob.getZ()));
		return ticks(x + (x - mob.getX()) / way * SHORT_OF, z + (z - mob.getZ()) / way * SHORT_OF);
	}

	private int height(double x, double z) {
		return mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
	}

	/** A free place on dry ground short of the ticking edge, ahead of it if there is one; null with none. */
	@Nullable Vec3 groundAhead() {
		double heading = airborne ? flyer.heading() : mob.getYRot() * Mth.DEG_TO_RAD;
		double way = Math.clamp(4 * below(), 6, 24);
		for (int i = 0; i < 8; i++) {
			double turned = heading + turn(i);
			double x = mob.getX() - Math.sin(turned) * way, z = mob.getZ() + Math.cos(turned) * way;
			BlockPos ground = BlockPos.containing(x, height(x, z) - 0.5, z);
			Vec3 spot = Vec3.atBottomCenterOf(ground).add(0, mob.level().getBlockState(ground)
					.getCollisionShape(mob.level(), ground).max(Direction.Axis.Y), 0);
			if (reaches(x, z) && mob.level().getFluidState(ground).isEmpty() && Double.isFinite(spot.y)
					&& mob.level().noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(spot.add(0, 0.1, 0)))) {
				return spot;
			}
		}
		return null;
	}

	/** The turns to try one after another, 0 to 7: none, then eighths to either side. */
	private static double turn(int i) {
		return (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * Math.PI / 4;
	}

	/** Finds the edge ahead of what it stands on and how far down it goes over the way on from there. */
	private void lookOverEdge() {
		double heading = mob.getYRot() * Mth.DEG_TO_RAD;
		edge = 0;
		while (edge < EDGE && depth(heading, edge + FOOT) < 1) {
			edge += 0.5;
		}
		room = Double.POSITIVE_INFINITY;
		for (double far = edge + FOOT; far <= edge + DROPS_OVER; far += 1.5) {
			room = Math.min(room, depth(heading, far));
		}
	}

	private double depth(double heading, double far) {
		return mob.getY() - height(mob.getX() - Math.sin(heading) * far, mob.getZ() + Math.cos(heading) * far);
	}

	/** Blocks of free air under it. */
	private double below() {
		double under = mob.getY() - height(mob.getX(), mob.getZ());
		if (under > -0.5) {
			return under;
		}
		Vec3 feet = mob.position().add(0, 0.1, 0);
		HitResult hit = mob.level().clip(new ClipContext(feet, feet.add(0, -16, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, mob));
		return feet.y - hit.getLocation().y;
	}

	/** A place, or the top of the snow or slab that lies in its block. */
	private Vec3 onTop(Vec3 place) {
		BlockPos in = BlockPos.containing(place);
		double top = mob.level().getBlockState(in).getCollisionShape(mob.level(), in).max(Direction.Axis.Y);
		return new Vec3(place.x, Math.max(place.y, in.getY() + top), place.z);
	}

	private double headingTo(Vec3 to) {
		double x = to.x - mob.getX(), z = to.z - mob.getZ();
		return x * x + z * z < 1 ? mob.getYRot() * Mth.DEG_TO_RAD : Math.atan2(-x, z);
	}

	/**
	 * The nearest heading to this one with air for its leap and its first beats, up to what a near goal stands on;
	 * without one, that with the most.
	 */
	private double free(double heading, Vec3 to) {
		AABB body = mob.getBoundingBox();
		double needed = Math.min(CLIMB_OUT, Math.hypot(to.x - mob.getX(), to.z - mob.getZ()) - SPOT);
		double best = heading;
		int most = 0;
		for (int i = 0; i < 8; i++) {
			double turned = heading + turn(i);
			int way = 0;
			while (way < needed && mob.level().noCollision(mob, body.move(-Math.sin(turned) * (way + 1),
					Math.min(0.6 + 0.2 * way, 3), Math.cos(turned) * (way + 1)))) {
				way++;
			}
			if (way > most) {
				most = way;
				best = turned;
			}
		}
		return best;
	}
}
