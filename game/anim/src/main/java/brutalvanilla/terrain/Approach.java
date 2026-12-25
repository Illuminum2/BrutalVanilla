package brutalvanilla.terrain;

import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The side from which a hunter on the ground does best to strike its prey. Struck, the prey runs off away from it, by the
 * way that {@link Escape} would like best: that should be slow for it, as uphill for a heavy one, or blocked, and not lead
 * to its refuge. The hunter also comes out of its sight and from behind it, the more so where it fights back, and never
 * from where the last run would not get to it or carry the hunter over a cliff. Reads up to about 2500 blocks.
 *
 * @param way    the points it goes by, in a bow round its prey; from the last one it goes straight at it
 * @param walked whether the way is known to be walkable; else only a search for a path can tell
 * @param reason what speaks for this side, for the review
 */
public record Approach(List<Point> way, boolean walked, String reason) {
	/** The sides looked at, all round, and the half of them it goes to by either way round. */
	private static final int SIDES = 16, HALF = SIDES / 2;
	/** The cosine and the sine of the angle between two sides, by how many they are apart. */
	private static final double[] COS = new double[SIDES], SIN = new double[SIDES];

	static {
		for (int i = 0; i < SIDES; i++) {
			COS[i] = Math.cos(i * 2 * Math.PI / SIDES);
			SIN[i] = Math.sin(i * 2 * Math.PI / SIDES);
		}
	}

	/** How far outside its strike it goes round, at the least and at the most. */
	private static final double KEEPS_OFF = 1.5, WIDEST = 5;
	/** Blocks behind the prey it needs to stop, and the fewest it takes. */
	private static final double ROOM = 2.5, LEAST_ROOM = 1;
	/** What each side is judged by. Going round in the open on level ground must never be worth {@link #BETTER}. */
	private static final double SLOW_RUN = 3, LEAPS_DOWN = 0.15, BEHIND = 0.25, HIDDEN = 0.4, HIDDEN_WAY = 0.3,
			OVER_THE_EDGE = 0.8;
	/** {@link #BEHIND} of prey that fights back, for which it goes round on level ground too. */
	private static final double OUT_OF_ITS_REACH = 0.6;
	/** Blocks of its prey's run that are looked at. */
	private static final double RUN = 11;
	/** How well its prey gets on where it reaches its refuge, 1 on level ground, and what it gains down a slope of one in one. */
	private static final double SAFE = 1.3, DOWNHILL = 0.06;
	/** The sine of the angle between hunter and water from which its prey still gets past it, as {@link Escape} has it. */
	private static final double PASSES = 0.75;
	private static final double NO_WAY_KNOWN = 0.6, KEEPS = 0.2, OUT_OF_REACH = -1;
	/** How much better than the straight way another must be. */
	private static final double BETTER = 0.5;
	/** From how much of being behind it, and of what its prey's run is worth, a reason says so. */
	private static final double CLEARLY = 0.4, CLEARLY_SLOW = 0.25;

	public record Point(double x, int y, double z) {
		double off(double x, double z) {
			return Math.hypot(this.x - x, this.z - z);
		}
	}

	/**
	 * @param strike blocks from which it strikes
	 * @param eyes   how high above the ground it is seen
	 * @param toll   what a block of a way round costs: little for one that lies in ambush, much for one that runs its
	 *               prey down
	 */
	public record Hunter(double x, double y, double z, Gait gait, double strike, double eyes, double toll) {}

	/**
	 * @param lookX  the way it looks, of length 1 with {@code lookZ}
	 * @param fights whether it fights back, so that it is not to be met face to face
	 * @param kind   how it flees
	 * @param slows  the share of its speed that a slope of one in one takes from it
	 */
	public record Prey(double x, double y, double z, double eyes, double lookX, double lookZ, boolean fights,
			Escape.Kind kind, double slows) {}

	/** @param last the approach under way, which only a clearly better one replaces; null for none */
	public static @Nullable Approach plan(Terrain terrain, Hunter hunter, Prey prey, @Nullable Approach last) {
		return new Ring(terrain, hunter, prey).best(last);
	}

	/** The last point of the way, from which it goes at its prey. */
	public Point from() {
		return way.getLast();
	}

	/**
	 * @param likes how much the prey takes to it, beside its leading away from the hunter
	 * @param gets  how well it gets on there, 1 over level ground
	 * @param ends  whether something stops it
	 */
	private record Run(double likes, double gets, boolean refuge, boolean water, boolean ends) {}

	/** The points all round the prey, the first on the hunter's side. */
	private static final class Ring {
		private final Terrain terrain;
		private final Hunter hunter;
		private final Prey prey;
		private final double radius;
		private final Point[] points = new Point[SIDES];
		private final boolean[] hidden = new boolean[SIDES];
		private final double behind;
		/** Where the prey would get to from the middle towards each point. */
		private final Run[] runs = new Run[SIDES];
		/** Which of them it takes when it is struck from each side. */
		private final Run[] flees = new Run[SIDES];
		private final boolean hasRefuge;

		Ring(Terrain terrain, Hunter hunter, Prey prey) {
			this.terrain = terrain;
			this.hunter = hunter;
			this.prey = prey;
			double toX = hunter.x - prey.x, toZ = hunter.z - prey.z, off = Math.hypot(toX, toZ);
			double first = Math.atan2(toZ, toX);
			boolean refuge = false;
			for (int i = 0; i < SIDES; i++) {
				double angle = first + i * 2 * Math.PI / SIDES;
				runs[i] = run(Math.cos(angle), Math.sin(angle));
				refuge |= runs[i].refuge;
			}
			hasRefuge = refuge;
			// Close in, to fit in between the prey and its refuge.
			radius = Math.clamp(off, hunter.strike + KEEPS_OFF, hunter.strike + (refuge ? KEEPS_OFF : WIDEST));
			for (int i = 0; i < SIDES; i++) {
				double angle = first + i * 2 * Math.PI / SIDES;
				points[i] = at(Math.cos(angle), Math.sin(angle), radius);
				hidden[i] = hides(points[i]);
				flees[i] = flees(i);
			}
			behind = prey.fights ? OUT_OF_ITS_REACH : BEHIND;
		}

		/** Its prey's run in one direction, judged as {@link Escape} judges a way. */
		private Run run(double wayX, double wayZ) {
			Escape.Kind kind = prey.kind;
			Footway way = Footway.follow(terrain, prey.x, prey.y, prey.z, prey.x + RUN * wayX, prey.z + RUN * wayZ, kind.gait());
			boolean water = way.stop() == Stuff.WATER && kind.swims(), ends = !way.arrives() && !water;
			boolean refuge = water || kind.climb() > 0 && way.highest() > hunter.gait.up();
			double far = Math.max(1, way.far()), uphill = way.climbs() / far, reach = water ? 1 : way.far() / RUN;
			double likes = Escape.FAR * reach + kind.climb() * (kind.climb() > 0 ? Math.max(0, way.y() - prey.y) / far : uphill)
					- (ends ? Escape.STOPS : 0) + (water ? Escape.WATER : refuge ? Escape.REFUGE : 0);
			double gets = refuge ? SAFE : reach * (1 - prey.slows * Math.min(1, uphill) + DOWNHILL * Math.min(1, way.drops() / far));
			return new Run(likes, gets, refuge, water, ends);
		}

		/** Where it runs when it is struck from there: not back towards the hunter, but past it into water. */
		private Run flees(int side) {
			Run best = null;
			double most = Double.NEGATIVE_INFINITY;
			for (int i = 0; i < SIDES; i++) {
				int apart = Math.floorMod(side + HALF - i, SIDES);
				double away = COS[apart];
				boolean passes = away >= -0.01 || runs[i].water && Math.abs(SIN[apart]) > PASSES;
				if (passes && Escape.AWAY * away + runs[i].likes > most) {
					most = Escape.AWAY * away + runs[i].likes;
					best = runs[i];
				}
			}
			return best;
		}

		/** What its prey's run from there is worth to the hunter: 0 for one over level ground, below that into its refuge. */
		private double slowRun(int side) {
			return SLOW_RUN * (1 - flees[side].gets);
		}

		@Nullable Approach best(@Nullable Approach last) {
			double straight = Math.max(OUT_OF_REACH, worth(0));
			// The farthest it can go each way round, and what that costs up to each point.
			double[] costs = new double[SIDES];
			int[] turns = new int[SIDES];
			for (int turn : new int[] {1, -1}) {
				double cost = 0;
				for (int step = 1; step <= HALF; step++) {
					Point from = points[Math.floorMod((step - 1) * turn, SIDES)];
					int to = Math.floorMod(step * turn, SIDES);
					Footway leg = walk(from, points[to]);
					if (!leg.arrives() || Math.abs(leg.y() - points[to].y) > 1) {
						break;
					}
					cost += hunter.toll * (leg.far() + leg.climbs()) - (hidden[to] ? HIDDEN_WAY / HALF : 0);
					if (turns[to] == 0 || cost < costs[to]) {
						costs[to] = cost;
						turns[to] = turn;
					}
				}
			}
			int best = 0;
			double most = straight + BETTER;
			for (int i = 1; i < SIDES; i++) {
				double cost = turns[i] != 0 ? costs[i]
						: NO_WAY_KNOWN + hunter.toll * radius * Math.min(i, SIDES - i) * 2 * Math.PI / SIDES;
				double kept = last != null && last.from().off(points[i].x, points[i].z) < radius / 2 ? KEEPS : 0;
				// What the look at the ground could add at most: a side that cannot win is not looked at.
				if (slowRun(i) + LEAPS_DOWN + behind + HIDDEN + kept - cost <= most) {
					continue;
				}
				double worth = worth(i) + kept - cost;
				if (worth > most) {
					most = worth;
					best = i;
				}
			}
			return best == 0 ? null : new Approach(way(best, turns[best]), turns[best] != 0, reason(best, straight == OUT_OF_REACH));
		}

		/** What striking from this side is worth, without the way there; minus infinity where it cannot. */
		private double worth(int side) {
			Point from = points[side];
			double toX = (from.x - prey.x) / radius, toZ = (from.z - prey.z) / radius;
			Footway run = walk(from, new Point(prey.x, 0, prey.z));
			int foot = (int) Math.floor(prey.y + 0.01);
			if (!run.arrives() || Math.abs(run.y() - foot) > 1) {
				return Double.NEGATIVE_INFINITY;
			}
			Footway beyond = Footway.follow(terrain, prey.x, prey.y, prey.z, prey.x - toX * ROOM, prey.z - toZ * ROOM, hunter.gait);
			boolean edge = !beyond.arrives() && beyond.stop() != Stuff.SOLID;
			if (edge && beyond.far() < LEAST_ROOM) {
				return Double.NEGATIVE_INFINITY;
			}
			return slowRun(side) + LEAPS_DOWN * Math.max(0, above(side)) - behind * (toX * prey.lookX + toZ * prey.lookZ)
					+ (hides(strikes(side)) ? HIDDEN : 0) - (edge ? OVER_THE_EDGE * (1 - beyond.far() / ROOM) : 0);
		}

		/** Its height above the prey where it strikes, 1 for as many blocks as it is off. */
		private double above(int side) {
			return Math.clamp((strikes(side).y - prey.y) / hunter.strike, -1, 1);
		}

		private Point strikes(int side) {
			return at((points[side].x - prey.x) / radius, (points[side].z - prey.z) / radius, hunter.strike);
		}

		private Point at(double wayX, double wayZ, double off) {
			double x = prey.x + wayX * off, z = prey.z + wayZ * off;
			return new Point(x, terrain.ground(Sight.floor(x), Sight.floor(z)), z);
		}

		private boolean hides(Point at) {
			return !Sight.clear(terrain, prey.x, prey.y + prey.eyes, prey.z, at.x, at.y + hunter.eyes, at.z);
		}

		private Footway walk(Point from, Point to) {
			return Footway.follow(terrain, from.x, from.y, from.z, to.x, to.z, hunter.gait);
		}

		/** Round to that side, but straight to the farthest point it can without coming near its prey. */
		private List<Point> way(int side, int turn) {
			if (turn == 0) {
				return List.of(points[side]);
			}
			int steps = Math.floorMod(side * turn, SIDES);
			int first = 1;
			for (int step = 2; step <= steps && clears(points[Math.floorMod(step * turn, SIDES)]); step++) {
				first = step;
			}
			var way = new ArrayList<Point>();
			for (int step = first; step <= steps; step++) {
				way.add(points[Math.floorMod(step * turn, SIDES)]);
			}
			return List.copyOf(way);
		}

		private boolean clears(Point to) {
			double wayX = to.x - hunter.x, wayZ = to.z - hunter.z;
			double part = Math.clamp(((prey.x - hunter.x) * wayX + (prey.z - hunter.z) * wayZ) / (wayX * wayX + wayZ * wayZ), 0, 1);
			if (Math.hypot(hunter.x + part * wayX - prey.x, hunter.z + part * wayZ - prey.z) < hunter.strike + KEEPS_OFF / 2) {
				return false;
			}
			Footway leg = Footway.follow(terrain, hunter.x, hunter.y, hunter.z, to.x, to.z, hunter.gait);
			return leg.arrives() && Math.abs(leg.y() - to.y) <= 1;
		}

		/** @param stops whether the straight way would not get there, or over the edge */
		private String reason(int side, boolean stops) {
			var why = new ArrayList<String>();
			Run away = flees[side];
			if (hasRefuge && !away.refuge) {
				why.add("from between it and its refuge");
			} else if (slowRun(side) > CLEARLY_SLOW) {
				why.add(away.ends ? "from where its way out ends" : "from below");
			}
			if (hides(strikes(side))) {
				why.add("out of its sight");
			}
			if (-((points[side].x - prey.x) * prey.lookX + (points[side].z - prey.z) * prey.lookZ) / radius > CLEARLY) {
				why.add("from behind");
			}
			if (stops) {
				why.add("from where its run gets there and can stop");
			}
			return why.isEmpty() ? "from a better side" : String.join(", ", why);
		}
	}
}
