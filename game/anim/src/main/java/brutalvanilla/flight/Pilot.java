package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.GRAVITY;
import static brutalvanilla.flight.Airframe.square;

import org.jspecify.annotations.Nullable;

/**
 * Flies a {@link Flyer} where its bird wants to go. Each step takes one of the ways to fly ({@link #toward},
 * {@link #circle}, {@link #land}, {@link #dive}) with the goal as an offset from the bird; the pilot turns that into
 * bank, load and beats a bird could give. What lies around it is said beforehand by {@link #surroundings}.
 *
 * <p>A goal that its climb cannot reach directly is reached in circles, one inside its turning circle by flying on and
 * coming round again.
 */
public final class Pilot {
	/**
	 * Bank of the circles it climbs in on beats, wide as a bird's that wins height (estimate), and of the narrower ones
	 * it takes where there is no room for the circle it wants.
	 */
	private static final double WINDS = Math.toRadians(22), NARROW = Math.toRadians(35);
	/** Slope at which it comes down from the height it travels at to the place it lands on (estimate). */
	private static final double COMES_DOWN = 0.18;
	/** Seconds in which it closes on the height it travels at. */
	private static final double LEVELS = 2;
	/** Steepest descent before it circles down instead, and in a landing's last stretch, on braking beats. */
	private static final double STEEP = Math.toRadians(35), DROP = Math.toRadians(55);
	/** The least climb angle that is worth circling for, radians. */
	private static final double LEAST_CLIMB = 0.03;
	/** Speed a bird touches down with, forward and down. */
	private static final double TOUCH = 0.7;
	private static final double SINK = 0.3;
	/** Seconds in which it bends its path level where the ground is near. */
	private static final double PULLS_OUT = 0.15;
	/** Angle of its way down, in radians, at which it has come out of a dive. */
	private static final double LEVELLED = 0.1;
	/** Blocks over a spot it comes in at, and how far below it at most when it flares. */
	private static final double OVER = 0.6, LEVEL = 0.2;
	/** The same while it still has to turn round to it. */
	private static final double TURNS_OVER = 2.5;
	/** A landing's braking, blocks per second squared. */
	private static final double BRAKING = 0.45 * GRAVITY;
	/** How far off its heading a spot may lie for it to flare onto it. */
	private static final double FACING = Math.toRadians(35);
	/** Seconds it takes to turn onto a circle's course. */
	private static final double TURN_IN = 1.6;
	/** Seconds in which it closes on a circle's line: well over {@link #TURN_IN}, or it would swing across. */
	private static final double JOINS = 4;
	/** How much faster than it sinks the air must rise before it stops beating to climb, in blocks per second. */
	private static final double CARRIES = 1;
	/** How much further than a circle takes it leans to come onto it. */
	private static final double EASE = Math.toRadians(5);
	/** Seconds in which it closes on its place by another, and the steepest bank it needs for that in a wide curve. */
	private static final double CLOSES = 3, COMES_UP = Math.toRadians(30);
	/** A stoop's angle against the ground, at most. */
	private static final double PLUNGE = Math.toRadians(75);
	/** Radians its path falls below the line to its goal at which a diving bird's wings are open. */
	private static final double OPENS = Math.toRadians(5);
	/** Seconds in which a dive bends its path to its goal, and the steepest bank it does so in. */
	private static final double HOMES = 0.35, DIVE_BANK = Math.toRadians(70);
	/** Seconds of a dive it flies ahead at most. */
	private static final double DIVES = 15;

	private final Flyer flyer;
	private final Envelope envelope;
	private final Departure departure;
	private final double dt;

	private double risingAir;
	private double room = Double.POSITIVE_INFINITY;
	private double leastClimb = Double.NEGATIVE_INFINITY;
	private double aside;
	/** The side on which it comes round to a goal behind it, see {@link #comeRound}: right 1, left -1, 0 the shorter way. */
	private int comesRound;
	/** The steepest bank it takes in this step, unless it has to turn out of the way of something. */
	private double lean = Double.POSITIVE_INFINITY;

	/** The way between trees and rocks it flies instead of its own, null in the open. */
	private @Nullable Weave weave;
	/** The fastest it flies among them. */
	private double pace = Double.POSITIVE_INFINITY;
	/** What it would do by itself: see {@link #ownBank}. */
	private double ownBank, ownClimb, ownSpeed, ownMost;
	private boolean homes;

	/** Whether its way down is still that of a dive. */
	private boolean dived;

	/** Whether it may give up height for speed: not on the way to something higher. */
	private boolean mayFall;
	private boolean beating;
	private int winding;
	/** Whether it winds down rather than up. */
	private boolean down;
	private boolean soaring;
	private boolean goingOn;
	private boolean settling;

	/** @param dt seconds a step takes */
	public Pilot(Flyer flyer, double dt) {
		this.flyer = flyer;
		envelope = new Envelope(flyer, dt);
		departure = new Departure(flyer, dt);
		this.dt = dt;
	}

	/**
	 * What lies around the bird, until it is said anew.
	 *
	 * @param risingAir blocks per second the air rises here
	 * @param room blocks of free air below it
	 * @param leastClimb the climb angle that clears what stands before it on its way to the goal; negative infinity
	 *     with nothing there. One it cannot climb at it wins in circles
	 * @param aside how hard to turn, now, out of the way of something it cannot get over, as a share of its steepest
	 *     bank: to the right positive, else 0
	 */
	public void surroundings(double risingAir, double room, double leastClimb, double aside) {
		this.risingAir = risingAir;
		this.room = room;
		this.leastClimb = leastClimb;
		this.aside = aside;
	}

	/** The way it flies from here on between what stands before it, null for straight on. */
	void weave(@Nullable Weave weave, double pace) {
		this.weave = weave;
		this.pace = pace;
	}

	/** Whether it goes round something now. */
	private boolean weaves() {
		return weave != null && aside == 0;
	}

	/** The bank it would take by itself, were nothing in its way, as in its last step. */
	double ownBank() {
		return ownBank;
	}

	/** The climb angle it would take by itself. */
	double ownClimb() {
		return ownClimb;
	}

	/** The airspeed it wants by itself. */
	double ownSpeed() {
		return ownSpeed;
	}

	/** The steepest bank it would take by itself. */
	double ownMost() {
		return ownMost;
	}

	/** Whether it would turn towards its goal by itself, by {@link #homing}, rather than hold its bank. */
	boolean homes() {
		return homes;
	}

	/**
	 * It comes round on that side, right 1, left -1, until its goal lies ahead: the shorter way would lead it back to
	 * what it turns away from, and it would fly on between the two. Turning out of the way to the other side ends it.
	 */
	public void comeRound(int side) {
		comesRound = side;
	}

	/** Forgets what it was about: for a new goal. */
	public void anew() {
		winding = 0;
		comesRound = 0;
		goingOn = false;
		settling = false;
		soaring = false;
		weave(null, Double.POSITIVE_INFINITY);
	}

	/**
	 * Leaps off its feet for a goal: from a height into a drop, which gives it its speed, else into its first beat.
	 *
	 * @param goalY the goal's height over it
	 * @param away blocks over the ground to the goal
	 * @param edge blocks to the edge it drops from
	 */
	public void leap(double heading, double forward, double up, double goalY, double away, double edge) {
		anew();
		flyer.start(heading, forward, up);
		boolean dropping = drops();
		// Up to the edge it needs its wings, or it comes down again on what it stands on.
		beating = edge > 0 || !dropping && (goalY > 0 || room < envelope.pullOut());
		// Down to something below it, the fall gives it its speed.
		departure.leap(dropping, !dropping && goalY > -1, away, edge);
		flyer.leap(heading, forward, up, beating ? 1 : 0);
	}

	/** Whether there is air enough below for it to drop off its feet and pull out well above the ground. */
	public boolean drops() {
		return room > 1.3 * envelope.pullOut();
	}

	/** Whether it still falls off its perch for the speed it wants. */
	private boolean stillDrops(double wanted) {
		return departure.drops(wanted, room > envelope.pullOut() && leastClimb < 0);
	}

	/**
	 * Flies towards a goal.
	 *
	 * @param speed the wanted airspeed
	 * @param effort the most power it gives, as a share of full power
	 */
	public void toward(double x, double y, double z, double speed, double effort) {
		settling = false;
		effort = departure.strive(effort);
		double distance = Math.sqrt(square(x) + square(z));
		double off = turnTo(x, z);
		double climb = climbTo(y, distance, off, effort);
		go(steer(off, distance, effort), climb, speed, effort);
	}

	/**
	 * Flies along with another, at a place by it that moves as that one does: at its speed and round its curves, closing
	 * slowly on the place. Ahead of it, it lets itself fall back rather than turn round.
	 *
	 * @param x offset to that place, as {@code y} and {@code z}
	 * @param goesX blocks per second the place moves, as {@code goesY} and {@code goesZ}
	 * @param turns radians per second its way turns to the right
	 * @param fastest the most airspeed it takes to come to it
	 */
	public void along(double x, double y, double z, double goesX, double goesY, double goesZ, double turns,
			double fastest, double effort) {
		winding = 0;
		goingOn = false;
		settling = false;
		soaring = false;
		effort = departure.strive(effort);
		double wayX = goesX + x / CLOSES, wayZ = goesZ + z / CLOSES;
		double way = Math.hypot(wayX, wayZ);
		double speed = Math.clamp(way, envelope.safeSpeed(), Math.max(fastest, envelope.safeSpeed()));

		// It goes round with the place as far as its own way is that one's, and not yet while it still comes up to it.
		double with = way < 1 ? 0 : Math.clamp((goesX * wayX + goesZ * wayZ) / square(way), 0, 1);
		double most = Math.min(leans(effort), Math.max(COMES_UP, Math.atan(speed * Math.abs(turns) / GRAVITY) + EASE));
		double turn = with * turns + Math.clamp(turnTo(wayX, wayZ), -1.5, 1.5) / TURN_IN;
		homes = false;
		double bank = aside != 0 ? aside * Envelope.mostBank(1)
				: departure.straight() ? 0
				: Math.clamp(Math.atan(speed * turn / GRAVITY), -most, most);
		if (departure.climbing() && aside == 0) {
			bank = Math.clamp(bank, -WINDS, WINDS);
		}

		// The rising air takes it along; only the rest is its own to climb or to sink.
		double climb = Math.max(leastClimb, Math.atan2(goesY + y / LEVELS - risingAir, speed));
		mayFall = climb < 0.05;
		hold(bank, Math.clamp(climb, -STEEP, envelope.mostClimb(effort)), speed, effort);
	}

	/**
	 * Soars round a point at a radius, by turns to the right ({@code side} 1) or left (-1). Still wings hold the speed;
	 * the rising air carries it, or it sinks until it has to beat.
	 *
	 * @param low how much higher than the bird the least height it keeps lies, in blocks
	 * @param high the same for the greatest
	 */
	public void circle(double x, double low, double high, double z, double radius, int side, double speed,
			double effort) {
		settling = false;
		goingOn = false;
		effort = departure.strive(effort);
		homes = false;
		if (aside != 0) {
			// Too little room for that circle: it wins its height in a narrower one of its own first.
			winding = (int) Math.signum(aside);
			down = false;
		} else if (low < 1.5) {
			winding = 0;
		}
		double bank = aside != 0 ? aside * Envelope.mostBank(1)
				: winding != 0 ? winding * NARROW
				: departure.straight() ? 0
				: round(turnTo(x, z), Math.sqrt(square(x) + square(z)), radius, side, speed, effort);
		if (departure.climbing() && aside == 0) {
			// Low and slow after its leap, it has neither the height nor the lift for a steep turn.
			bank = Math.clamp(bank, -WINDS, WINDS);
		}
		// Below its least height, still wings only once the air carries it up well; it beats up to where it does.
		boolean carried = low < (soaring ? 0 : -1) || lifted();
		soaring = !weaves() && high > -2 && carried && !stillDrops(speed) && flyer.speed() > 0.9 * envelope.safeSpeed();
		if (soaring) {
			soar(bank, speed);
		} else {
			mayFall = low < 0;
			double off = low > 0 ? low : Math.min(high, 0);
			hold(bank, Math.clamp(off / (2 * speed), -0.2, envelope.mostClimb(effort)), speed, effort);
		}
	}

	/**
	 * Flies to a spot and lands on it: at its travelling height, then gliding in, flares and settles on its feet there.
	 *
	 * @param travel how much higher than the bird it flies on a longer way, in blocks; negative infinity for straight to
	 *     the spot. One that is higher keeps its height for the glide in
	 * @return whether it is in the flare, with its feet out for the spot
	 */
	public boolean land(double x, double y, double z, double travel, double speed, double effort) {
		effort = departure.strive(effort);
		double distance = Math.sqrt(square(x) + square(z));
		double off = turnTo(x, z);
		double slow = 1.15 * flyer.frame().stall();
		double stretch = stretch(Math.max(flyer.forward(), 0.6 * slow));
		// From above or level only: from below it would come up against the edge of what it lands on.
		boolean inReach = distance < stretch && y < LEVEL && Math.atan2(-y, distance) < DROP;
		if (settling || inReach && Math.abs(off) < FACING && flyer.forward() < 1.4 * slow) {
			settling = true;
			settle(x, y, z, distance, off);
			return true;
		}

		// Comes down to the slow speed over the way that is left before the flare; at once where it has to turn back to
		// the spot or away from something, as the turn is the tighter for it.
		boolean turns = aside != 0 || Math.abs(off) > FACING && distance < 4 * envelope.turningCircle(effort);
		double left = turns ? 0 : Math.max(0, distance - stretch(slow));
		double braked = Math.sqrt(square(slow) + 2 * 0.12 * GRAVITY * left);
		// In a turn it may sink, and from below its spot it would have to climb back.
		double over = turns ? TURNS_OVER : Math.min(OVER, 0.3 * Math.max(0, distance - 1));
		double climb = climbTo(y + over, distance, off, effort);
		double bank = steer(off, distance, effort);
		if (winding == 0 && travel > y) {
			double near = LEVELS * Math.max(flyer.forward(), flyer.frame().stall());
			double height = Math.min(travel, y + COMES_DOWN * Math.max(0, distance - near));
			climb = Math.max(climb, Math.min(Math.atan2(height, near), envelope.mostClimb(effort)));
		}
		go(bank, climb, Math.min(speed, braked), effort);
		return false;
	}

	/** Dives at a goal with folded wings, no faster than {@code speed}. */
	public void dive(double x, double y, double z, double speed) {
		anew();
		dived = true;
		double distance = Math.sqrt(square(x) + square(z));
		double climb = Math.max(-PLUNGE, Math.atan2(y, distance));
		double fast = flyer.speed() / speed;
		// Folded wings carry little: it opens them where it falls short of its goal.
		double tuck = climb < -0.3
				? Math.clamp(Math.min(4 * (1.05 - fast), 1 - (climb - flyer.climb()) / OPENS), 0, 1) : 0;
		double flare = Math.clamp(3 * (fast - 1), 0, 0.6);
		// The lift points to where the path has to bend, sideways and up together: tipping over takes nearly all lift away,
		// and a bank alone would then turn it no more.
		double now = Math.max(flyer.speed(), 1);
		double turn = now * Math.cos(flyer.climb()) * turnTo(x, z) / HOMES;
		double rise = GRAVITY * Math.cos(flyer.climb()) + now * (climb - flyer.climb()) / HOMES;
		double bank = Math.clamp(Math.atan2(turn, Math.max(rise, 0)), -DIVE_BANK, DIVE_BANK);
		// Until it has rolled there, only as much as points the right way.
		double lift = turn * Math.sin(flyer.bank()) + rise * Math.cos(flyer.bank());
		fly(bank, Math.max(lift, 0) / GRAVITY, 0, flare, tuck);
	}

	/**
	 * Whether a dive from here comes down to a goal with nothing in its way. It flies it ahead in its head, tipping over
	 * and all, so that is for the moment at which it would dive, not for every tick.
	 *
	 * @param near blocks to the goal at which it is there
	 */
	public boolean divesFree(double x, double y, double z, double speed, double near, Room room) {
		var ahead = new Pilot(flyer.copy(), dt);
		double goneX = 0, goneY = 0, goneZ = 0, nearest = Double.POSITIVE_INFINITY;
		for (double t = 0; t < DIVES; t += dt) {
			double left = Math.sqrt(square(x - goneX) + square(y - goneY) + square(z - goneZ));
			if (left <= near) {
				return true;
			}
			if (left > nearest + 0.5) {
				return false;
			}
			nearest = Math.min(nearest, left);
			ahead.dive(x - goneX, y - goneY, z - goneZ, speed);
			goneX += ahead.flyer.dx();
			goneY += ahead.flyer.dy();
			goneZ += ahead.flyer.dz();
			if (!room.at(goneX, goneY, goneZ)) {
				return false;
			}
		}
		return false;
	}

	/** Whether its body has room at a place so far from where it is. */
	public interface Room {
		boolean at(double x, double y, double z);
	}

	/**
	 * Skids on over the ground on its feet, with open wings that brake.
	 *
	 * @param along the change of its speed over the ground, in blocks per second squared
	 * @param upward the same up
	 */
	public void skid(double along, double upward) {
		anew();
		flyer.settle(along, 0, upward, dt);
	}

	/** What the bird can do from the speed, climb and bank it has now. */
	public Envelope envelope() {
		return envelope;
	}

	/** Radius of the circles it climbs in, low and slow after its leap. */
	public double windingCircle() {
		return envelope.circleAt(WINDS);
	}

	/** Whether it circles up to a goal above. */
	public boolean ascending() {
		return winding != 0 && !down;
	}

	/** Whether it circles down to a goal below. */
	public boolean descending() {
		return winding != 0 && down;
	}

	/** Whether the last landing step was in the flare. */
	public boolean settling() {
		return settling;
	}

	/** The way a landing takes from the flare to the spot at a forward speed. */
	public static double stretch(double forward) {
		return (square(forward) - square(TOUCH)) / (2 * BRAKING);
	}

	/** For the next step: it banks no steeper than this, however hard it beats, unless something is in its way. */
	public void leanAtMost(double bank) {
		lean = bank;
	}

	private void settle(double x, double y, double z, double distance, double off) {
		double forward = flyer.forward();
		double time = Math.max(dt, 2 * distance / Math.max(0.3, forward + TOUCH));
		double ahead = distance * Math.cos(off);
		double left = distance * Math.sin(off);
		double most = 1.3 * GRAVITY;
		flyer.settle(Math.clamp(arrive(ahead, forward, TOUCH, time), -most, 0.3 * GRAVITY),
				Math.clamp(arrive(left, 0, 0, time), -most, most),
				Math.clamp(arrive(y, flyer.up(), -SINK, time), -GRAVITY, most), dt);
	}

	/** The acceleration now of the smoothest way to be {@code distance} on in {@code time}, at speed {@code end}. */
	private static double arrive(double distance, double speed, double end, double time) {
		return (6 * (distance - speed * time) / time - 2 * (end - speed)) / time;
	}

	/** How far to turn for an offset, right positive. */
	private double turnTo(double x, double z) {
		return Math.IEEEremainder(Math.atan2(-x, z) - flyer.heading(), 2 * Math.PI);
	}

	/** The steepest bank it takes towards its goal. */
	private double leans(double effort) {
		return Math.min(lean, Envelope.mostBank(effort));
	}

	/** The bank that takes it onto a circle round a point and keeps it there. */
	private double round(double off, double distance, double radius, int side, double speed, double effort) {
		// It eases onto the circle, leaning little more than the circle itself takes.
		// Reckoned with the speed it means to hold: a bank that followed every beat's gain in speed would rock.
		double most = Math.min(leans(effort), Math.atan(square(speed) / (GRAVITY * radius)) + EASE);
		// Along the circle, slanting in or out to it, from far off along the line that touches it. The gain is the one
		// that brings it there without swinging across.
		double slant = Math.clamp((distance - radius) / (JOINS * speed), -1,
				distance > radius ? Math.acos(radius / distance) : 0);
		double astray = Math.IEEEremainder(off - side * (Math.PI / 2 - slant), 2 * Math.PI);
		double turn = side * Math.max(0, 1 - Math.abs(slant)) * speed / radius + Math.clamp(astray, -1.5, 1.5) / TURN_IN;
		if (distance < radius) {
			// Well inside, the one arc that touches the circle: it rolls in once and is on it.
			double arc = side * speed * 2 * (radius - side * distance * Math.sin(off)) / (square(radius) - square(distance));
			turn += (arc - turn) * Math.min(1, (radius - distance) / (0.35 * radius));
		}
		return Math.clamp(Math.atan(speed * turn / GRAVITY), -most, most);
	}

	private double steer(double off, double distance, double effort) {
		double most = leans(effort);
		homes = false;
		if (aside != 0) {
			winding = winding == 0 ? 0 : (int) Math.signum(aside);
			if (aside * comesRound < 0) {
				comesRound = 0;
			}
			return aside * Envelope.mostBank(1);
		}
		boolean behind = Math.abs(off) > Math.PI / 2;
		if (!behind) {
			comesRound = 0;
		}
		if (winding != 0 && down) {
			// Down it comes in circles round the goal, so that it is over it all the way.
			return round(off, distance, 1.3 * envelope.turningCircle(effort), winding,
					Math.max(flyer.forward(), 1), effort);
		}
		if (winding != 0) {
			return winding * WINDS;
		}

		// Inside its turning circle it can only go round and round the goal: it flies on until it can turn onto it.
		double needed = 2 * envelope.circleAt(most) * Math.abs(Math.sin(off));
		boolean beside = Math.abs(off) > FACING;
		goingOn = beside && distance < (goingOn ? 1.5 : 1.1) * needed;
		if (goingOn) {
			return 0;
		}

		homes = comesRound == 0;
		ownMost = most;
		double sine = !behind ? Math.sin(off) : comesRound != 0 ? comesRound : Math.signum(off);
		return homing(sine, distance, flyer.forward(), flyer.frame().stall(), most);
	}

	/** The bank that takes it onto a goal so far off, the sine of whose bearing is given: right positive. */
	static double homing(double sine, double distance, double forward, double stall, double most) {
		double look = Math.min(distance, 1.4 * Math.max(forward, stall));
		double sideways = 2 * square(forward) * sine / Math.max(look, 0.5);
		return Math.clamp(Math.atan(sideways / GRAVITY), -most, most);
	}

	/** The climb angle to a goal that much higher, and whether it winds up or down to it. */
	private double climbTo(double y, double distance, double off, double effort) {
		double most = envelope.mostClimb(effort);
		double needed = Math.max(leastClimb, Math.atan2(y, Math.max(distance, 0.1)));
		mayFall = needed < 0.05;
		double steepest = envelope.steepestClimb(effort);
		boolean tooSteep = needed > 1.1 * steepest && (y > 1.5 || leastClimb > steepest) || needed < -STEEP && y < -1.5;
		if (needed > 0 && steepest < LEAST_CLIMB) {
			// Its strength is spent: circles would not take it up either.
			winding = 0;
		} else if (tooSteep && winding == 0) {
			winding = off < 0 ? -1 : 1;
			down = needed < 0;
		} else if (needed < 0.8 * steepest && needed > -0.8 * STEEP) {
			winding = 0;
		}
		return Math.clamp(needed, winding != 0 ? -0.35 : -STEEP, most);
	}

	/** The least climb angle that keeps it clear of the ground and of what stands ahead, as far as it can climb. */
	private double floor() {
		return Math.max(Math.min(leastClimb, envelope.mostClimb(1)), envelope.steepestFall(room));
	}

	/** Whether it still falls out of a dive, and more steeply than the ground below allows. */
	private boolean pullsOut() {
		dived &= flyer.climb() < -LEVELLED;
		return dived && flyer.climb() < envelope.steepestFall(room);
	}

	/** The load that bends the path to a climb angle, in a time. */
	private double load(double climb, double time) {
		double speed = Math.max(flyer.speed(), 1);
		double bend = Math.clamp((climb - flyer.climb()) / time, -2, 2);
		return Math.max(0, Math.cos(flyer.climb()) + speed * bend / GRAVITY) / Math.max(0.35, Math.cos(flyer.bank()));
	}

	/** Flies on, on still wings where the air carries it up in circles to its goal. */
	private void go(double bank, double climb, double speed, double effort) {
		soaring = !weaves() && ascending() && lifted() && flyer.speed() > 0.9 * envelope.safeSpeed();
		if (soaring) {
			soar(bank, speed);
		} else {
			hold(bank, climb, speed, effort);
		}
	}

	/** Whether the air rises well faster than the bird sinks in it, or still does enough for one that soars. */
	private boolean lifted() {
		double sinks = flyer.speed() * flyer.drag(1 / Math.cos(flyer.bank()));
		return risingAir > (soaring ? 0.6 * sinks : sinks + CARRIES);
	}

	/** Holds a bank, a climb angle and a speed, by beats where weight does not do it. */
	private void hold(double bank, double climb, double speed, double effort) {
		double now = flyer.speed();
		double safe = envelope.safeSpeed(weaves());
		double burst = departure.bursts() == 0 ? 0 : envelope.burst(departure.bursts());
		if (burst > 0) {
			climb = Math.max(climb, burst);
		}
		ownBank = bank;
		ownClimb = climb;
		ownSpeed = speed;
		if (weaves() && weave.flutters()) {
			weave.flutter(dt);
			return;
		}
		if (weaves()) {
			bank = weave.bank();
			// It bursts up among trees only as steeply as the way it found.
			burst = Math.clamp(weave.climb(), 0, burst);
			climb = Math.min(weave.climb(), Math.max(envelope.mostClimb(1), burst));
			effort = 1;
			weave.passes(dt);
		}
		speed = Math.min(speed, pace);
		double wanted = Math.max(speed, safe);
		boolean drops = stillDrops(wanted);
		if (drops && departure.beforeEdge()) {
			// A few beats take it over the edge.
			departure.towardsEdge();
			beating = departure.beforeEdge();
			fly(0, load(0.1, 0.45), beating ? 1 : 0, 0, 0);
			return;
		}
		double enough = drops ? wanted : safe;
		boolean slow = now < enough;
		boolean falls = slow && !beating && (mayFall || drops) && room > envelope.pullOut();
		if (slow) {
			// Too slow to climb: lets the nose drop for speed, as far as there is air below.
			climb = Math.min(climb, falls ? 3 * (now / enough - 1) : Math.max(0.15, burst));
			climb = Math.max(climb, -PLUNGE);
			bank *= Math.clamp(now / safe, 0.2, 1);
		}
		if (flyer.stall() > 0.3) {
			bank = 0;
		}

		climb = Math.max(climb, floor());
		double load = load(climb, pullsOut() ? PULLS_OUT : 0.45);
		if (falls || flyer.stall() > 0.3) {
			load = Math.min(load, 0.8 * flyer.mostLoad());
		}
		double brake = Math.clamp(2.5 * (now / wanted - 1.12), 0, 0.5);
		fly(bank, load, falls ? 0 : slow ? 1 : beats(climb, wanted, effort), brake, 0);
	}

	/** Holds the speed by the angle of the glide, and leaves the height to the air. */
	private void soar(double bank, double speed) {
		double drag = flyer.drag(1 / Math.cos(flyer.bank()));
		double climb = -drag + 0.12 * (flyer.speed() - speed);
		ownBank = bank;
		ownClimb = Math.clamp(climb, -0.5, 0.3);
		ownSpeed = speed;
		beating = false;
		fly(bank, load(Math.max(Math.clamp(climb, -0.5, 0.3), floor()), pullsOut() ? PULLS_OUT : 0.7), 0, 0, 0);
	}

	/** The share of full power it beats with to climb and hold a speed, 0 in a glide. */
	private double beats(double climb, double speed, double effort) {
		Airframe frame = flyer.frame();
		if (-Math.sin(climb) >= frame.drag(speed, 1 / Math.cos(flyer.bank()), 0)) {
			// Steep enough for its weight alone to bring it to that speed.
			beating = false;
			return 0;
		}
		double now = flyer.speed();
		double gain = (square(speed) - square(now)) / (2 * GRAVITY) / 1.2;
		double needed = (flyer.drag(flyer.load()) + Math.sin(climb) + gain / Math.max(now, 1)) / frame.thrust(now, 1);

		double slack = frame.style().slack;
		if (beating) {
			beating = needed > 0.15 * frame.levelPower() && (slack == 0 || now < (1 + slack / 2) * speed || climb > 0.1);
		} else {
			beating = needed > 0.3 * frame.levelPower() && (slack == 0 || now < (1 - slack) * speed || climb > 0.1);
		}
		return beating ? Math.clamp(needed, Math.min(effort, frame.style().leastBeat), effort) : 0;
	}

	private void fly(double bank, double load, double power, double flare, double tuck) {
		flyer.fly(bank, load, power, flare, tuck, risingAir, dt);
		lean = Double.POSITIVE_INFINITY;
	}
}
