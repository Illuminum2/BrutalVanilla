package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.GRAVITY;
import static brutalvanilla.flight.Airframe.square;

import brutalvanilla.terrain.Terrain;
import org.jspecify.annotations.Nullable;

/**
 * Finds a flying animal's way between trunks, crowns and rock. It flies ways it could take from here ahead in its head,
 * with the speed, bank and roll it has, and tests each against the blocks: its body must get through, wing tips that brush
 * something only cost, as they lie at that bank. So one that leans to slip through a gap does so by itself.
 *
 * <p>A look first flies the way it would take anyhow. Only where that is not free it tries {@link #BANKS} by three climbs
 * for a second and goes on from the best {@link #KEPT} of them with a second bend. In the open that is one height
 * for each column on its way, between trees up to about 350 steps of 2 to 8 blocks each.
 */
final class Weave {
	/** Seconds it looks ahead, those of the first bend, and of a step. */
	static final double AHEAD = 2.4;
	private static final double FIRST = 1, STEP = 0.1;
	/** Shares of its steepest bank it tries first, and then. */
	private static final double[] BANKS = {0, 0.35, -0.35, 0.7, -0.7, 1, -1}, THEN = {0, 0.75, -0.75};
	/** Ways it goes on from for a second bend. */
	private static final int KEPT = 4;
	/** Blocks a look remembers, as a power of 2. */
	private static final int SEEN_BITS = 10;
	/** Blocks in a step from which on it also looks half way, or it would step over a trunk. */
	private static final double STRIDE = 0.6;
	/** Seconds in which its path bends to another climb. */
	private static final double PITCHES = 0.5;
	/** Blocks its body stays off things; from its middle to where things begin to cost, for one with shorter wings. */
	private static final double MARGIN = 0.3, WIDE = 0.7;
	/** Seconds after which it keeps that far off. */
	private static final double CLEARS = 0.4;
	/** The steepest way down it tries, radians. */
	private static final double DOWN = -0.3;

	/** The speed it slows down to where no way is free, as a multiple of its stalling speed on full beats. */
	private static final double SLOW = 1.2;
	/** Its speed in the thick of a wood, likewise. */
	private static final double PACE = 1.5;
	/** How many times over the share of blocked ways counts, and how quickly a look tells it, in and out of a wood. */
	private static final double CROWDS = 1.5, FILLS = 0.4, THINS = 0.15;

	// Where it finds no way: how hard it brakes and gets away again, blocks per second squared, how fast it turns on the
	// spot, radians per second, and rises, blocks per second. Estimates.
	private static final double BRAKES = 1.2 * GRAVITY, GETS_AWAY = 0.8 * GRAVITY, SPINS = 5, RISES = 2.5;
	/** How hard it swings round while it still moves, blocks per second squared. */
	private static final double SWINGS = 2.5 * GRAVITY;
	/** Radians off its way out from which on it gets away. */
	private static final double FACES = 0.15;
	/** The speed from which on it turns on the spot, and the curves it tries to brake along to there. */
	private static final double STANDS = 2;
	private static final int CURVES = 9;
	/** Headings it looks along for a way out, how far, and the blocks it rises for one. */
	private static final int SIDES = 16;
	private static final double OUT = 8, HIGHER = 1.5;
	/** Blocks of that way still free for it to keep to it once it is off. */
	private static final double KEEPS = 3;
	/** Seconds until its next look. */
	private static final double LOOKS = 0.25;

	/** Blocks between two looks at the first half block of a way out, and what may graze its body there. */
	private static final double CORNERS = 0.1, GRAZES = 0.01;
	/**
	 * What its feet may lie below the top of a block they are on, and its head in the one it is under. More, and the game
	 * holds it against that block.
	 */
	private static final double ON_TOP = 1e-5;

	// What makes a way worse, in seconds.
	/** One that ends against something, and that much more the sooner it does. */
	private static final double BLOCKED = 2, SOONER = 10;
	/** Each step with a wing tip in something. */
	private static final double BRUSHES = 0.25;
	/** Each step below what stands there, for one too wide for a wood. */
	private static final double BENEATH = 0.15;
	/** Leaning from one side right over to the other instead of on as it does, and leaving the way it chose. */
	private static final double LEANS_OVER = 0.4, CHANGES = 0.3;

	private final Flyer flyer;
	private final Pilot pilot;
	private final double half;
	private final double tall;
	private final double tip;
	/** The share of the way its lift comes to what it wants in a step. */
	private final double lifts;

	// The look under way.
	private Terrain terrain;
	private Envelope.Open open;
	private boolean covered;
	/** Whether it gets nowhere and what stands before it asks for more height than it has. */
	private boolean below;
	private boolean over;
	/** What it lets off its margin at first, close by something already. */
	private double close;
	private double startX, startZ;
	/** The blocks read, each in the slot its place gives: in which look, and whether they are air. */
	private final long[] seen = new long[1 << SEEN_BITS];
	private final int[] seenIn = new int[1 << SEEN_BITS];
	private final boolean[] seenOpen = new boolean[1 << SEEN_BITS];
	private int look;
	private double floor;
	private double most;
	private double speed;
	/** The load it can carry, at this speed. */
	private double strongest, fast;
	private double safe;
	private double goalX, goalY, goalZ;

	private final Way[] first = new Way[3 * BANKS.length];
	private final Way way = new Way();
	private final Way best = new Way();
	private final Way own = new Way();
	private double bestThen, bestLeft;

	/** What it chose: a bank for so many seconds and another after it, and a climb. */
	private boolean chosen;
	private double bank, then, climb;
	private double left;
	private double free;
	private double slow = Double.POSITIVE_INFINITY;
	/** How crowded it is about it: 0 for open, 1 with things on all sides. */
	private double crowd;

	/** Whether it stands in the air on hard beats and turns, for a way out; to where, and how fast it rises meanwhile. */
	private boolean flutters;
	/** Whether something took its speed since its last look. */
	private boolean stopped;
	private double out, rises;
	/** Whether it climbs meanwhile, towards a goal higher up or for a way over. */
	private boolean climbs;
	/** Whether it has come to a stop for it, and the curve it flies until then, radians to the right for each block. */
	private boolean stands;
	private double curve;

	/** A way it could fly, up to where it is on it now. */
	private static final class Way {
		double x, y, z;
		/** Its heading, as a direction. */
		double east, south;
		double lean, roll, load, rise, speed;
		/** Seconds flown, and whether it ran into something then or came to its goal. */
		double time;
		boolean hit, there;
		/** What it cost so far, and all together. */
		double toll, cost;
		double bank, climb;

		void set(Way other) {
			x = other.x;
			y = other.y;
			z = other.z;
			east = other.east;
			south = other.south;
			lean = other.lean;
			roll = other.roll;
			load = other.load;
			rise = other.rise;
			speed = other.speed;
			time = other.time;
			hit = other.hit;
			there = other.there;
			toll = other.toll;
			cost = other.cost;
			bank = other.bank;
			climb = other.climb;
		}
	}

	Weave(Flyer flyer, Pilot pilot, double width, double height) {
		this.flyer = flyer;
		this.pilot = pilot;
		half = width / 2 + MARGIN;
		tall = height;
		tip = Math.max(WIDE, flyer.frame().span() / 2);
		lifts = STEP / (0.7 * flyer.frame().ease() + STEP);
		for (int i = 0; i < first.length; i++) {
			first[i] = new Way();
		}
	}

	void anew() {
		chosen = false;
		crowd = 0;
		slow = Double.POSITIVE_INFINITY;
		flutters = false;
		climbs = false;
		flyer.stopped();
		stopped = false;
	}

	/** Whether it brakes and turns on the spot now. */
	boolean flutters() {
		return flutters;
	}

	/** Whether it has no speed to fly on with: something stopped it, or it flutters. */
	boolean stands() {
		stopped |= flyer.stopped();
		return stopped || flutters;
	}

	/** One step of it: it comes to a stop, turns to the way out, and is off again. */
	void flutter(double dt) {
		double forward = flyer.forward();
		double turn = Math.IEEEremainder(out - flyer.heading(), 2 * Math.PI);
		stands |= forward < STANDS;
		boolean faces = stands && Math.abs(turn) < FACES && rises <= 0;
		double along = faces ? GETS_AWAY : -Math.min(BRAKES, forward / dt);
		double spins = Math.min(SPINS, SWINGS / Math.max(1, forward));
		double aside = stands ? Math.clamp(turn / 0.2, -spins, spins) * Math.max(1, forward) : curve * square(forward);
		double up = stands && rises > 0 ? RISES : climbs ? RISES / 2 : 0;
		double rise = Math.clamp((up - flyer.up()) / 0.2, -GRAVITY, GRAVITY);
		rises -= stands ? flyer.up() * dt : 0;
		flyer.settle(along, aside, rise, dt);
		if (faces && forward > SLOW * flyer.beatenStall()) {
			flutters = false;
		}
	}

	/** Whether it flies a way of its own choice now, not straight on to its goal. */
	boolean weaves() {
		return chosen;
	}

	/** Seconds the way it is on is free, {@link #AHEAD} at most. */
	double free() {
		return free;
	}

	double bank() {
		return left > 0 ? bank : then;
	}

	double climb() {
		return climb;
	}

	/** The fastest it may fly on that way: slower the less of it is free, as slow it turns the tighter. */
	double speed() {
		return slow;
	}

	/** So much more of that way is flown. */
	void passes(double dt) {
		left -= dt;
	}

	/**
	 * Looks for a way.
	 *
	 * @param x       the middle of its body, {@code y} its feet
	 * @param to      its goal, null while it circles
	 * @param room    blocks of free air below it
	 * @param least   the climb angle that clears what it sees before it; negative infinity with nothing there
	 * @param covered whether something is over it already, so that heights say nothing
	 * @param over    whether it goes over a wood rather than through it
	 * @param nowhere whether it has come no nearer to its goal for a while
	 */
	void look(Terrain terrain, Envelope.Open open, double x, double y, double z, Outlook.@Nullable Goal to, double room,
			double least, boolean covered, boolean over, boolean nowhere) {
		this.terrain = terrain;
		look++;
		this.open = open;
		this.covered = covered;
		this.over = over && !covered;
		below = this.over && nowhere && least > 0;
		startX = x;
		startZ = z;
		// The pilot itself levels out over the ground it is above now.
		floor = Math.min(y, y - room + 0.3);
		safe = 1.12 * flyer.beatenStall();
		speed = Math.min(pilot.ownSpeed(), slow);
		strongest = flyer.fullLoad();
		fast = Math.max(flyer.forward(), 0.5 * flyer.frame().stall());

		if (stands()) {
			stopped = false;
			flutters(x, y, z, to);
			return;
		}

		// Close by something now, it may be until it is off it.
		close = taken(x, y, z, half) ? MARGIN : 0;
		boolean homes = to != null && pilot.homes();
		most = pilot.ownMost();
		if (to != null) {
			goalX = to.x();
			goalY = to.y();
			goalZ = to.z();
		}
		start(way, x, y, z);
		way.climb = Math.max(pilot.ownClimb(), Math.min(least, pilot.envelope().mostClimb(1)));
		way.bank = pilot.ownBank();
		go(way, AHEAD, way.bank, homes, to != null);
		if (!way.hit) {
			chosen = false;
			free = AHEAD;
			crowd *= 1 - THINS;
			slows(false);
			return;
		}
		if (to == null) {
			// Round its circle: to where that would have taken it.
			goalX = way.x + 3 * way.east * way.speed;
			goalY = way.y;
			goalZ = way.z + 3 * way.south * way.speed;
		}
		own.set(way);
		choose(x, y, z, to != null);
	}

	private void choose(double x, double y, double z, boolean ends) {
		double load = flyer.fullLoad();
		most = Math.min(Envelope.mostBank(1), load > 1.05 ? Math.acos(1 / load) : 0.3);
		double up = pilot.envelope().mostClimb(1);
		double[] climbs = {Math.clamp(own.climb, DOWN, up), up, DOWN};
		double before = chosen ? bank() : flyer.bank();

		best.cost = Double.POSITIVE_INFINITY;
		bestThen = 0;
		bestLeft = 0;
		if (chosen) {
			start(way, x, y, z);
			way.bank = bank();
			way.climb = climb;
			go(way, Math.max(0, left), bank, false, ends);
			go(way, AHEAD - way.time, then, false, ends);
			price(way, before);
			way.cost -= CHANGES;
			best.set(way);
			best.bank = bank;
			bestThen = then;
			bestLeft = left;
		}
		fan(x, y, z, climbs, before, ends, FIRST, THEN);
		if (best.hit) {
			fan(x, y, z, climbs, before, ends, FIRST / 2, BANKS);
		}
		chosen = true;
		bank = best.bank;
		then = bestThen;
		left = bestLeft;
		climb = best.climb;
		free = best.hit ? best.time : AHEAD;
		slows(best.hit);
		double pace = flyer.forward();
		if (best.hit && best.time * pace < square(pace) / (2 * BRAKES) + LOOKS * pace + 0.3) {
			flutters(x, y, z, ends ? new Outlook.Goal(goalX, goalY, goalZ) : null);
		}
	}

	/** Tries ways with a bend of so many seconds and another one after it. */
	private void fan(double x, double y, double z, double[] climbs, double before, boolean ends, double seconds,
			double[] bends) {
		int count = 0, taken = 0;
		for (int i = 0; i < climbs.length; i++) {
			if (i > 0 && Math.abs(climbs[i] - climbs[0]) < 0.08) {
				continue;
			}
			for (double share : BANKS) {
				Way tried = first[count++];
				start(tried, x, y, z);
				tried.climb = climbs[i];
				tried.bank = share * most;
				go(tried, seconds, tried.bank, false, ends);
				price(tried, before);
				taken += tried.hit ? 1 : 0;
			}
		}
		if (seconds == FIRST) {
			crowd += (Math.min(1, CROWDS * taken / count) - crowd) * FILLS;
		}
		for (int k = 0; k < KEPT; k++) {
			int next = -1;
			for (int i = 0; i < count; i++) {
				if (first[i].cost < (next < 0 ? Double.POSITIVE_INFINITY : first[next].cost)) {
					next = i;
				}
			}
			if (next < 0) {
				break;
			}
			Way from = first[next];
			for (int i = 0; i <= bends.length; i++) {
				boolean homes = i == bends.length;
				double bend = homes ? 0 : bends[i] * most;
				way.set(from);
				if (!way.hit && !way.there) {
					go(way, AHEAD - seconds, bend, homes, ends);
				}
				price(way, before);
				if (way.cost < best.cost) {
					best.set(way);
					bestThen = homes ? 0 : bend;
					bestLeft = seconds;
				}
				if (from.hit || from.there) {
					break;
				}
			}
			from.cost = Double.POSITIVE_INFINITY;
		}
	}

	/** The more of its ways end against something, the slower it flies: a turn takes room by the square of its speed. */
	private void slows(boolean blocked) {
		double least = SLOW * flyer.beatenStall(), own = pilot.ownSpeed();
		slow = blocked ? least
				: crowd < 0.05 ? Double.POSITIVE_INFINITY : Math.max(least, own + (PACE * flyer.beatenStall() - own) * crowd);
	}

	/** Finds the way out for one that comes to a stop here: the heading that is free the longest, near its goal's. */
	private void flutters(double x, double y, double z, Outlook.@Nullable Goal to) {
		if (flutters && stands && rises <= 0 && flyer.forward() > 1 && Math.abs(
				Math.IEEEremainder(out - flyer.heading(), 2 * Math.PI)) < FACES
				&& free(x, y, z, out, KEEPS) >= KEEPS) {
			// Off already on a way that is still free.
			return;
		}
		climbs = below && sky(x, y, z) || to != null && to.y() > y + 1 && !taken(x, y + 1, z, half - MARGIN);
		double wanted = to == null ? flyer.heading() : Math.atan2(x - to.x(), to.z() - z);
		double least = Double.POSITIVE_INFINITY;
		double pace = SLOW * flyer.beatenStall(), before = out;
		for (double higher = 0; higher <= 2 * HIGHER; higher += HIGHER) {
			if (higher > 0 && taken(x, y + higher, z, half - MARGIN)) {
				break;
			}
			for (int i = 0; i < SIDES; i++) {
				double heading = 2 * Math.PI * i / SIDES;
				double free = free(x, y + higher, z, heading, OUT);
				double cost = 2 * (OUT - free) + higher
						+ Math.abs(Math.IEEEremainder(heading - wanted, 2 * Math.PI))
						+ (flutters ? 0.5 * Math.abs(Math.IEEEremainder(heading - before, 2 * Math.PI)) : 0);
				if (cost < least) {
					least = cost;
					out = heading;
					rises = higher;
				}
			}
		}
		if (rises <= 0 && y - floor < 0.8 && !taken(x, y + 1, z, half - MARGIN)) {
			rises = 1;
		}
		stands &= flutters && flyer.forward() < 2 * STANDS;
		if (!stands) {
			brakes(x, y, z);
		}
		flutters = true;
		chosen = true;
		bank = 0;
		then = 0;
		climb = 0;
		left = 0;
		free = 0;
	}

	/** Blocks its body can go straight on that way, up to {@code far}. */
	private double free(double x, double y, double z, double heading, double far) {
		double east = -Math.sin(heading), south = Math.cos(heading), free = 0;
		for (double near = CORNERS; near < 0.5; near += CORNERS) {
			// Past the corner of what is right beside it, which a longer step would miss.
			if (taken(x + east * near, y, z + south * near, half - MARGIN - GRAZES)) {
				return 0;
			}
		}
		while (free < far && open.at(east * (free + 0.5), south * (free + 0.5)) && !taken(x + east * (free + 0.5), y,
				z + south * (free + 0.5), half - (free < 1 ? MARGIN : 0))) {
			free += 0.5;
		}
		return free;
	}

	/** Finds the curve along which it can come to a stop before it hits something, the one nearest its way out. */
	private void brakes(double x, double y, double z) {
		double pace = flyer.forward(), way = square(pace) / (2 * BRAKES) + 0.3, step = 0.5;
		double turn = Math.IEEEremainder(out - flyer.heading(), 2 * Math.PI);
		double sharpest = SWINGS / Math.max(1, square(pace)), least = Double.POSITIVE_INFINITY;
		for (int i = 0; i < CURVES; i++) {
			double bend = sharpest * (2.0 * i / (CURVES - 1) - 1);
			double heading = flyer.heading(), atX = x, atZ = z, gone = 0;
			while (gone < way) {
				heading += bend * step;
				atX -= Math.sin(heading) * step;
				atZ += Math.cos(heading) * step;
				if (taken(atX, y, atZ, half - (gone < 1 ? MARGIN : MARGIN / 2))) {
					break;
				}
				gone += step;
			}
			double cost = 5 * Math.max(0, way - gone) + 0.3 * Math.abs(bend * way - Math.clamp(turn, -1.5, 1.5));
			if (cost < least) {
				least = cost;
				curve = bend;
			}
		}
	}

	/** Whether nothing is above it, with its margin. */
	private boolean sky(double x, double y, double z) {
		for (int atX = floor(x - half); atX <= floor(x + half); atX++) {
			for (int atZ = floor(z - half); atZ <= floor(z + half); atZ++) {
				if (terrain.top(atX, atZ) > y + tall) {
					return false;
				}
			}
		}
		return true;
	}

	private boolean taken(double x, double y, double z, double half) {
		for (int atX = floor(x - half); atX <= floor(x + half); atX++) {
			for (int atZ = floor(z - half); atZ <= floor(z + half); atZ++) {
				if (covered || terrain.top(atX, atZ) > floor(y)) {
					for (int atY = floor(y + ON_TOP); atY <= floor(y + tall - ON_TOP); atY++) {
						if (terrain.at(atX, atY, atZ) != Terrain.Stuff.OPEN) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	private void start(Way way, double x, double y, double z) {
		way.x = x;
		way.y = y;
		way.z = z;
		way.east = -Math.sin(flyer.heading());
		way.south = Math.cos(flyer.heading());
		way.lean = flyer.bank();
		way.roll = flyer.bankRate();
		way.rise = flyer.climb();
		way.speed = Math.max(flyer.forward(), 0.5 * flyer.frame().stall());
		way.load = flyer.load();
		way.time = 0;
		way.hit = false;
		way.there = false;
		way.toll = 0;
	}

	/** What a way costs that is flown up to here, in seconds. */
	private void price(Way way, double before) {
		double cost = way.time + way.toll + LEANS_OVER * Math.abs(way.bank - before) / (2 * most);
		if (!way.there) {
			double x = goalX - way.x, z = goalZ - way.z, across = Math.sqrt(x * x + z * z);
			double pace = Math.max(way.speed, 1);
			double turn = across < 0.5 ? 0 : 1 - (x * way.east + z * way.south) / across;
			cost += Math.sqrt(across * across + square(goalY - way.y)) / pace
					+ turn * pace / (GRAVITY * Math.tan(0.8 * most)) * 1.5;
		}
		if (way.hit) {
			cost += BLOCKED + SOONER * (1 - way.time / AHEAD);
		}
		way.cost = cost;
	}

	/** Flies on along a way for so long, leaning by {@code wanted}, or towards the goal. */
	private void go(Way way, double seconds, double wanted, boolean homes, boolean ends) {
		int steps = (int) Math.round(seconds / STEP);
		for (int i = 0; i < steps && !way.hit && !way.there; i++) {
			double bent = homes ? home(way) : wanted;
			// The pilot leans no further than its speed carries: see Envelope.safeSpeed.
			double carries = square(way.speed / safe) * Math.max(0.2, 1 - way.lean * way.lean / 2);
			bent *= carries < 1 ? Math.sqrt(carries) : 1;
			way.roll = flyer.rolls(way.roll, bent - way.lean, STEP);
			way.lean = Math.clamp(way.lean + way.roll * STEP, -1.3, 1.3);
			double square = way.lean * way.lean;
			double sine = way.lean * (1 - square / 6 * (1 - square / 20)), cosine = 1 - square / 2 * (1 - square / 12);
			way.speed += Math.clamp((speed - way.speed) * STEP, -3 * STEP, 3 * STEP);
			// The lift that turns it comes after the lean, and only as much as its speed gives.
			way.load += (Math.min(1 / cosine, strongest * square(way.speed / fast)) - way.load) * lifts;
			double turn = GRAVITY * way.load * sine / Math.max(1, way.speed) * STEP;
			double along = way.speed * STEP;
			// Half the turn before the step and half after it.
			turn(way, turn / 2);
			way.x += way.east * along;
			way.z += way.south * along;
			turn(way, turn / 2);
			way.rise += ((carries < 1 ? Math.min(way.climb, 0.15) : way.climb) - way.rise) * STEP / PITCHES;
			double y = way.y;
			way.y = Math.max(way.y + way.rise * along, floor);
			way.time += STEP;
			if (ends && near(way)) {
				way.there = true;
			} else {
				double half = along / 2;
				way.hit = along > STRIDE && isIn(way, way.x - way.east * half, (y + way.y) / 2, way.z - way.south * half)
						|| hits(way, sine, cosine);
			}
		}
	}

	/** Turns its heading to the right by a small angle. */
	private static void turn(Way way, double angle) {
		double cosine = 1 - angle * angle / 2, east = way.east;
		way.east = east * cosine - way.south * angle;
		way.south = way.south * cosine + east * angle;
	}

	/** The bank the pilot takes towards the goal. */
	private double home(Way way) {
		double x = goalX - way.x, z = goalZ - way.z, across = Math.sqrt(x * x + z * z);
		if (across < 0.5) {
			return 0;
		}
		double ahead = (x * way.east + z * way.south) / across;
		double sine = (z * way.east - x * way.south) / across;
		return Pilot.homing(ahead > 0 ? sine : Math.signum(sine), across, way.speed, flyer.frame().stall(), most);
	}

	private boolean near(Way way) {
		return square(goalX - way.x) + square(goalZ - way.z) < 1.5 && Math.abs(goalY - way.y) < 1.5;
	}

	/** Whether its body is in something there; its wing tips add to the toll. */
	private boolean hits(Way way, double sine, double cosine) {
		if (!open.at(way.x - startX, way.z - startZ)) {
			return true;
		}
		if (isIn(way, way.x, way.y, way.z)) {
			return true;
		}
		double wing = tip * cosine, middle = way.y + tall / 2, dip = tip * sine;
		if (brushes(way.x - way.south * wing, middle - dip, way.z + way.east * wing)) {
			way.toll += BRUSHES;
		}
		if (brushes(way.x + way.south * wing, middle + dip, way.z - way.east * wing)) {
			way.toll += BRUSHES;
		}
		return false;
	}

	/** Whether its body, at a place on its way, is in something. */
	private boolean isIn(Way way, double atX, double atY, double atZ) {
		int bottom = floor(atY), top = floor(atY + tall - ON_TOP);
		double half = this.half - close * Math.max(0, 1 - way.time / CLEARS);
		int endX = floor(atX + half), endZ = floor(atZ + half);
		for (int x = floor(atX - half); x <= endX; x++) {
			for (int z = floor(atZ - half); z <= endZ; z++) {
				if (covered || terrain.top(x, z) > bottom) {
					way.toll += over ? BENEATH : 0;
					for (int y = bottom; y <= top; y++) {
						if (!isOpen(x, y, z)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	private boolean brushes(double x, double y, double z) {
		int blockX = floor(x), blockY = floor(y), blockZ = floor(z);
		return (covered || terrain.top(blockX, blockZ) > blockY)
				&& !isOpen(blockX, blockY, blockZ);
	}

	/** Whether a block is air, read of the world once a look: its ways begin at one place and cross the same blocks. */
	private boolean isOpen(int x, int y, int z) {
		long block = (long) x << 38 | (z & 0x3FFFFFFL) << 12 | y & 0xFFF;
		int slot = (int) (block * 0x9E3779B97F4A7C15L >>> 64 - SEEN_BITS);
		if (seenIn[slot] != look || seen[slot] != block) {
			seenIn[slot] = look;
			seen[slot] = block;
			seenOpen[slot] = terrain.at(x, y, z) == Terrain.Stuff.OPEN;
		}
		return seenOpen[slot];
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}
}
