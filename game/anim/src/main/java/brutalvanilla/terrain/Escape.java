package brutalvanilla.terrain;

import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Where an animal that flees runs next: a place it gets to straight over the ground as it lies, chosen by what lies
 * there and by how its kind flees. It tries {@link #WAYS} directions at {@link #STAGES} distances, for one that hides also
 * the plants, leaves and gaps round it, and looks closer at the best {@link #CLOSER} of them. That reads some 600 blocks
 * in open country and at most about 3000.
 *
 * @param x      with {@code y} and {@code z}, where its feet stand there
 * @param hidden whether no threat sees it there now
 * @param shelter whether it is in or behind something that is made to hide in, where one that hides stays
 * @param refuge whether it gets there up a rock and no threat does, or only by a long way round
 * @param straight whether it gets there straight on; else the way round has to be searched
 * @param why    what speaks for the place, for the decision log
 */
public record Escape(double x, int y, double z, boolean hidden, boolean shelter, boolean refuge, boolean straight,
		double score, String why) {
	private static final int WAYS = 12, STAGES = 3, CLOSER = 5;
	/** Of the plants and gaps round it, how many it takes for a place to go to. */
	private static final int SHELTERS = 2;
	/** Columns it goes further into plants from where it found them. */
	private static final int DEEP = 2;
	/** Blocks a threat has to walk round to a place on a rock for it to be out of its reach, and columns it looks at for that. */
	private static final int ROUNDABOUT = 12, CUT_OFF = 128;
	/** Blocks between two columns it looks for shelter in, and how far up or down that may lie. */
	private static final int APART = 2, ABOVE = 5;
	/** The shortest run that is one, in blocks. */
	private static final double SHORTEST = 3;
	/** Blocks a way must lead on from a place, and the directions it is looked for in, off the way it came. */
	private static final double ONWARD = 4;
	private static final double[] ON = {0, 50, -50, 100, -100};
	/** Of the places up a rock, how many it looks at whether a threat gets there: that is the dearest look. */
	private static final int ROCKS = 3;
	/** Seconds ahead it reckons a threat goes on as it goes, and the share of the gap that may take it. */
	private static final double AHEAD = 1, GAP = 0.6;
	/** Blocks within which no way may pass a threat, if it is not nearer already. */
	private static final double PASS = 4;
	/** Blocks and degrees of a jink. */
	private static final double JINK = 4, SHARP = 65;

	/** What each thing is worth beside running straight away from the threat, which is worth 2. Estimates, tuned on tests. */
	private static final double BEARING = 0.4, SAME = 0.3, GROUP = 2, SHELTERED = 1.7, UNSEEN = 0.9, UNSEEN_LARGE = 0.3,
			OPEN = 0.15, ENDS = 1.2, TRAP = 4.5, ROUND = 0.4;
	/** The same, by which its hunter reckons where it will run too ({@link Approach}). */
	static final double AWAY = 2, FAR = 0.4, STOPS = 0.5, WATER = 2, REFUGE = 3;

	/**
	 * How a kind of animal flees.
	 *
	 * @param gait  how it goes over the ground
	 * @param width blocks its body is wide
	 * @param leg   blocks it looks and runs ahead at most
	 * @param hides whether it looks for shelter: a small one
	 * @param climb what running uphill is worth to it: above 0 for the sure-footed, below for the heavy
	 * @param open  whether it wants room round it: a large one that lives in a group
	 * @param swims whether water is its refuge
	 */
	public record Kind(Gait gait, double width, double leg, boolean hides, double climb, boolean open, boolean swims) {}

	/** Where an animal stands and the direction it runs in, a unit vector or 0. */
	public record Runner(double x, double y, double z, double wayX, double wayZ) {}

	/** Something it flees: where its feet are, the blocks it goes in a second, how tall it is and how it goes on foot. */
	public record Threat(double x, double y, double z, double wayX, double wayZ, double tall, Gait gait) {
		/** One that goes as most animals do. */
		public Threat(double x, double y, double z, double wayX, double wayZ, double tall) {
			this(x, y, z, wayX, wayZ, tall, new Gait(1, 3, 1));
		}

		private Threat ahead(double gap) {
			double speed = Math.hypot(wayX, wayZ), most = GAP * gap;
			double time = speed * AHEAD > most ? most / speed : AHEAD;
			return new Threat(x + time * wayX, y, z + time * wayZ, wayX, wayZ, tall, gait);
		}
	}

	/** A place on the way of its group, that its members run towards. */
	public record Point(double x, double z) {}

	/** @param high whether a step on the way there is too high for a threat */
	private record Place(double x, int y, double z, double far, int climbs, boolean stops, boolean high, boolean shelter,
			boolean water, boolean straight, double score) {
		Place scored(double score) {
			return new Place(x, y, z, far, climbs, stops, high, shelter, water, straight, score);
		}
	}

	/**
	 * The best place to run to, null where no straight way leads from the threats.
	 *
	 * @param group where its group runs, null for one that runs for itself
	 * @param last  where it was running, null without one: it keeps to that unless another is clearly better
	 * @param round whether it may choose a shelter that it does not get to straight on
	 */
	public static @Nullable Escape plan(Terrain terrain, Kind kind, Runner from, List<Threat> threats, @Nullable Point group,
			@Nullable Escape last, boolean round) {
		return new Planner(terrain, kind, from, threats, group, last, round, new ArrayList<>()).best();
	}

	/**
	 * A sharp turn off its way, for a small fast one with its hunter at its heels: a few blocks to the {@code side} (1 or
	 * -1), or to the other where that is no way. Null with none. Reads at most 60 blocks.
	 */
	public static @Nullable Escape jink(Terrain terrain, Kind kind, Runner from, Threat threat, int side) {
		for (int turn : new int[] {side, -side}) {
			double angle = Math.toRadians(SHARP * turn), cos = Math.cos(angle), sin = Math.sin(angle);
			double toX = from.x + JINK * (from.wayX * cos - from.wayZ * sin);
			double toZ = from.z + JINK * (from.wayX * sin + from.wayZ * cos);
			double nearer = passes(from, toX, toZ, threat) - Math.hypot(threat.x - from.x, threat.z - from.z);
			Footway way = Footway.follow(terrain, from.x, from.y, from.z, toX, toZ, kind.gait);
			if (way.arrives() && nearer > -0.5) {
				return new Escape(toX, way.y(), toZ, false, false, false, true, 0, "a jink");
			}
		}
		return null;
	}

	/** Whether none of these gets to where an animal of this kind stands, or only by a long way round. */
	public static boolean outOfReach(Terrain terrain, Kind kind, List<Threat> threats, double x, double y, double z) {
		int feet = Sight.floor(y + 0.01);
		return threats.stream().allMatch(threat -> threat.gait.up() < kind.gait.up()
				&& Footway.cutOff(terrain, Sight.floor(x), feet, Sight.floor(z), threat.gait, ROUNDABOUT, CUT_OFF,
						at -> at[0] == Sight.floor(threat.x) && at[2] == Sight.floor(threat.z) && Math.abs(at[1] - threat.y) < 2));
	}

	/** Whether a threat sees an animal of this kind at a place. */
	public static boolean sees(Terrain terrain, Threat threat, Kind kind, double x, double y, double z) {
		int feet = Sight.floor(y + 0.01);
		double far = Math.max(1, Math.hypot(threat.x - x, threat.z - z));
		boolean covered = kind.hides && terrain.hides(Sight.floor(x), feet, Sight.floor(z)) && grown(terrain,
				Sight.floor(x) + toward((threat.x - x) / far), feet, Sight.floor(z) + toward((threat.z - z) / far));
		return !covered
				&& Sight.clear(terrain, threat.x, threat.y + 0.85 * threat.tall, threat.z, x, feet + 0.6 * kind.gait.tall(), z);
	}

	/** Whether plants that hide stand in a column beside one at this height, or a step up or down. */
	private static boolean grown(Terrain terrain, int x, int y, int z) {
		if (terrain.hides(x, y, z)) {
			return true;
		}
		int ground = terrain.ground(x, z);
		return Math.abs(ground - y) == 1 && terrain.hides(x, ground, z);
	}

	/** Which column beside one lies in a direction, along one axis: -1, 0 or 1. */
	private static int toward(double way) {
		return way > 0.38 ? 1 : way < -0.38 ? -1 : 0;
	}

	/** Blocks from a threat to the nearest point of a straight way. */
	private static double passes(Runner from, double toX, double toZ, Threat threat) {
		double wayX = toX - from.x, wayZ = toZ - from.z;
		double part = ((threat.x - from.x) * wayX + (threat.z - from.z) * wayZ) / (wayX * wayX + wayZ * wayZ);
		part = Math.clamp(part, 0, 1);
		return Math.hypot(from.x + part * wayX - threat.x, from.z + part * wayZ - threat.z);
	}

	/** One plan, with what it is made from. */
	private record Planner(Terrain terrain, Kind kind, Runner from, List<Threat> threats, @Nullable Point group,
			@Nullable Escape last, boolean round, List<Place> places) {
		@Nullable Escape best() {
			if (last != null && Math.hypot(last.x - from.x, last.z - from.z) > SHORTEST) {
				straight(last.x, last.z, last.shelter, last.refuge);
			}
			if (kind.hides) {
				shelters();
				Escape in = closer();
				// As good as a run straight away over the open: it need not look where else it could run.
				if (in != null && in.shelter && in.straight && in.score >= AWAY + FAR) {
					return in;
				}
			}
			Threat nearest = threats.stream().min(Comparator.comparingDouble(this::gap)).orElseThrow();
			double away = group == null ? Math.atan2(from.z - nearest.z, from.x - nearest.x)
					: Math.atan2(group.z - from.z, group.x - from.x);
			for (int i = 0; i < WAYS; i++) {
				way(away + 2 * Math.PI * i / WAYS);
			}
			return closer();
		}

		/** The best of its places after a closer look at the few that lie best. */
		private @Nullable Escape closer() {
			places.sort(Comparator.comparingDouble((Place place) -> place.score + (place.high ? REFUGE : 0)).reversed());
			Escape best = null;
			int rocks = 0;
			for (Place place : places.subList(0, Math.min(CLOSER, places.size()))) {
				if (best != null && place.score + most(place) <= best.score) {
					continue;
				}
				Escape next = look(place, place.high && rocks++ < ROCKS);
				if ((best == null || next.score > best.score) && wideEnough(next)) {
					best = next;
				}
			}
			return best;
		}

		private double gap(Threat threat) {
			return Math.hypot(threat.x - from.x, threat.z - from.z);
		}

		/** The places along one direction, up to what stops it. */
		private void way(double angle) {
			double wayX = Math.cos(angle), wayZ = Math.sin(angle);
			if (nears(wayX, wayZ)) {
				return;
			}
			double x = from.x, z = from.z, far = 0;
			int y = Sight.floor(from.y + 0.01), climbs = 0;
			boolean high = false;
			List<Place> on = new ArrayList<>(STAGES);
			Stuff stop = null;
			for (int stage = 1; stage <= STAGES && stop == null; stage++) {
				double next = kind.leg * stage / STAGES;
				Footway way = Footway.follow(terrain, x, y, z, from.x + next * wayX, from.z + next * wayZ, kind.gait);
				stop = way.stop();
				far += way.far();
				x = from.x + far * wayX;
				z = from.z + far * wayZ;
				y = way.y();
				climbs += way.climbs();
				high |= way.highest() > stepped();
				// A ledge under a wall is as good a place as any before it.
				if ((stop == null || high && way.climbs() > 0) && far >= SHORTEST) {
					on.add(new Place(x, y, z, far, climbs, false, high, false, false, true, 0));
				}
			}
			if (stop == Stuff.WATER && kind.swims && round) {
				add(new Place(x + 2 * wayX, y, z + 2 * wayZ, far + 2, climbs, false, false, false, true, false, 0));
			}
			for (Place place : on) {
				boolean stops = stop != null && far - place.far < ONWARD && !place.high;
				add(new Place(place.x, place.y, place.z, place.far, place.climbs, stops, place.high, false, false, true, 0));
			}
		}

		/** The highest step that one of its threats takes. */
		private int stepped() {
			int up = 0;
			for (Threat threat : threats) {
				up = Math.max(up, threat.gait.up());
			}
			return up;
		}

		/** Whether a direction leads at a threat, so that it need not be looked along. */
		private boolean nears(double wayX, double wayZ) {
			return threats.stream().anyMatch(threat -> passes(from, from.x + SHORTEST * wayX, from.z + SHORTEST * wayZ, threat)
					< 0.75 * Math.min(PASS, gap(threat)));
		}

		private void straight(double x, double z, boolean shelter, boolean refuge) {
			Footway way = Footway.follow(terrain, from.x, from.y, from.z, x, z, kind.gait);
			if (way.arrives()) {
				add(new Place(x, way.y(), z, way.far(), way.climbs(), false,
						refuge || way.highest() > stepped(), shelter, false, true, 0));
			} else if (shelter && round) {
				int ground = terrain.ground(Sight.floor(x), Sight.floor(z));
				if (Math.abs(ground - from.y) <= ABOVE && terrain.at(Sight.floor(x), ground, Sight.floor(z)) == Stuff.OPEN) {
					add(new Place(x, ground, z, Math.hypot(x - from.x, z - from.z), 0, false, false, true, false, false, 0));
				}
			}
		}

		/** Scores a place by where it lies, which reads no block; one whose way passes a threat is none. */
		private void add(Place place) {
			double wayX = (place.x - from.x) / place.far, wayZ = (place.z - from.z) / place.far;
			double away = 0, all = 0;
			for (Threat threat : threats) {
				double gap = gap(threat), near = 0.75 * Math.min(PASS, gap);
				Threat ahead = threat.ahead(gap);
				if (passes(from, place.x, place.z, threat) < near || passes(from, place.x, place.z, ahead) < 0.5 * near) {
					return;
				}
				double gained = (Math.hypot(place.x - ahead.x, place.z - ahead.z) - gap) / place.far;
				double off = (towards(wayX, wayZ, threat) + towards(wayX, wayZ, ahead)) / 2;
				double weight = 1 / (gap + 2);
				away += weight * (Math.clamp(gained, -1, 1) + off) / 2;
				all += weight;
			}
			away /= all;
			if (away < 0 && !place.shelter && !place.water) {
				return;
			}
			double score = AWAY * away + FAR * Math.min(1, place.far / kind.leg)
					+ BEARING * (wayX * from.wayX + wayZ * from.wayZ);
			if (group != null) {
				double toX = group.x - from.x, toZ = group.z - from.z, to = Math.hypot(toX, toZ);
				score += to < 1 ? 0 : GROUP * (wayX * toX + wayZ * toZ) / to;
			}
			if (last != null && Math.hypot(last.x - place.x, last.z - place.z) < 2) {
				score += SAME;
			}
			score += kind.climb * (kind.climb > 0 ? Math.max(0, place.y - from.y) : place.climbs) / place.far;
			score += (place.water ? WATER : 0) + (place.shelter ? SHELTERED : 0) - (place.stops ? STOPS : 0)
					- (place.shelter && !place.straight ? ROUND : 0);
			places.add(place.scored(score));
		}

		/** From 1 for a direction straight away from a threat to -1 for one straight at it. */
		private double towards(double wayX, double wayZ, Threat threat) {
			double gap = gap(threat);
			return gap < 0.1 ? 0 : (wayX * (from.x - threat.x) + wayZ * (from.z - threat.z)) / gap;
		}

		/** The plants, leaves and low gaps that lie best, looking at every second column round it, the best first. */
		private void shelters() {
			int feet = Sight.floor(from.y + 0.01), reach = (int) kind.leg;
			int baseX = Sight.floor(from.x), baseZ = Sight.floor(from.z);
			Threat nearest = threats.stream().min(Comparator.comparingDouble(this::gap)).orElseThrow();
			double away = Math.atan2(from.z - nearest.z, from.x - nearest.x);
			int found = 0;
			for (int[] off : Round.OF[Math.floorMod(Math.round(away * Round.TURNS / (2 * Math.PI)), Round.TURNS)]) {
				if (off[0] * off[0] + off[1] * off[1] > reach * reach) {
					continue;
				}
				double[] spot = shelter(baseX + off[0], baseZ + off[1], feet, nearest);
				if (spot != null) {
					straight(spot[0], spot[1], true, false);
					if (++found == SHELTERS) {
						return;
					}
				}
			}
		}

		/** Where it would hide by a column: in the plants or the gap there, behind the leaves; null with nothing. */
		private double @Nullable [] shelter(int x, int z, int feet, Threat threat) {
			int ground = terrain.ground(x, z);
			boolean near = Math.abs(ground - feet) <= ABOVE;
			if (terrain.hides(x, near ? ground : feet, z)) {
				return within(x, near ? ground : feet, z, threat);
			}
			if (ground > feet && lowGap(x, feet, z)) {
				return new double[] {x + 0.5, z + 0.5};
			}
			if (near && terrain.solid(x, ground, z)) {
				double wayX = x + 0.5 - threat.x, wayZ = z + 0.5 - threat.z, far = Math.hypot(wayX, wayZ);
				return far < 1 ? null : new double[] {Sight.floor(x + 0.5 + 1.6 * wayX / far) + 0.5,
						Sight.floor(z + 0.5 + 1.6 * wayZ / far) + 0.5};
			}
			return null;
		}

		/**
		 * The column by this one in which plants stand round it on the most sides, and towards the threat in any case: it goes
		 * in from the sides that are open. Null where there is none, as in a single plant or a row across the threat's way.
		 */
		private double @Nullable [] within(int x, int y, int z, Threat threat) {
			double far = Math.max(1, Math.hypot(threat.x - x - 0.5, threat.z - z - 0.5));
			int sideX = toward((threat.x - x - 0.5) / far), sideZ = toward((threat.z - z - 0.5) / far);
			double[] best = null;
			int most = -1;
			for (int in = 0; in <= DEEP && grown(terrain, x, y, z); in++) {
				int east = grown(terrain, x + 1, y, z) ? 1 : 0, west = grown(terrain, x - 1, y, z) ? 1 : 0;
				int south = grown(terrain, x, y, z + 1) ? 1 : 0, north = grown(terrain, x, y, z - 1) ? 1 : 0;
				int sides = east + west + south + north;
				if (sides > most && grown(terrain, x + sideX, y, z + sideZ)) {
					most = sides;
					best = new double[] {x + 0.5, z + 0.5};
				}
				if (east == west && south == north) {
					break;
				}
				x += east - west;
				z += south - north;
			}
			return best;
		}

		/** Whether it fits in there and none of what hunts it does. */
		private boolean lowGap(int x, int y, int z) {
			int tall = kind.gait.tall();
			return threats.stream().allMatch(threat -> threat.tall > tall) && terrain.at(x, y, z) == Stuff.OPEN
					&& terrain.solid(x, y + tall, z);
		}

		/** What a closer look can add to a place's score at most. */
		private double most(Place place) {
			return (place.high ? REFUGE : 0) + (kind.hides ? UNSEEN + (place.shelter ? 0 : SHELTERED)
					: (group == null ? UNSEEN_LARGE : 0) + (kind.open ? OPEN * ON.length : 0));
		}

		/** The same place with what is seen from there and where it leads on. */
		private Escape look(Place place, boolean rock) {
			double score = place.score;
			// A herd keeps together, whatever tree stands before one of it for a moment.
			boolean hidden = (group == null || kind.hides)
					&& threats.stream().noneMatch(t -> sees(terrain, t, kind, place.x, place.y, place.z));
			boolean gap = kind.hides && lowGap(Sight.floor(place.x), place.y, Sight.floor(place.z));
			boolean shelter = kind.hides && (gap || place.shelter && hidden);
			hidden |= gap;
			score += hidden ? kind.hides ? UNSEEN : UNSEEN_LARGE : 0;
			score += (shelter ? SHELTERED : 0) - (place.shelter ? SHELTERED : 0);
			boolean refuge = rock && outOfReach(terrain, kind, threats, place.x, place.y, place.z);
			score += refuge ? REFUGE : 0;
			if (!place.water && !shelter && !refuge) {
				score += onward(place);
			}
			String why = refuge ? "onto rock out of its reach" : place.water ? "into the water"
					: gap ? "into a gap it fits in" : shelter ? "to shelter"
					: hidden ? "out of sight" : kind.climb > 0 && place.y > from.y + 1 ? "uphill"
					: group != null ? "with its group" : "over open ground";
			return new Escape(place.x, place.y, place.z, hidden, shelter, refuge, place.straight, score, why);
		}

		/**
		 * What the ways that lead on from a place are worth, not counting those back: below 0 where too few do, and where
		 * none leads a whole leg on before a threat is there, as in a plateau's corner. It follows them far only until one does.
		 */
		private double onward(Place place) {
			double angle = Math.atan2(place.z - from.z, place.x - from.x), room = 0;
			int on = 0;
			for (double turn : ON) {
				double to = angle + Math.toRadians(turn), wayX = Math.cos(to), wayZ = Math.sin(to);
				double look = room < kind.leg ? kind.leg : ONWARD;
				Footway way = Footway.follow(terrain, place.x, place.y, place.z, place.x + look * wayX, place.z + look * wayZ,
						kind.gait);
				double far = way.arrives() ? look : way.far();
				on += far >= ONWARD ? 1 : 0;
				if (far > room && isFirst(place, far, wayX, wayZ)) {
					room = far;
				}
				if (on == 2 && room >= kind.leg && !kind.open) {
					break;
				}
			}
			return (kind.open ? OPEN * on : 0) - (on < 2 ? ENDS * (2 - on) : 0) - TRAP * (1 - room / kind.leg);
		}

		/** Whether it gets to the end of a way on from a place before any threat does, were they as fast as it. */
		private boolean isFirst(Place place, double on, double wayX, double wayZ) {
			double x = place.x + on * wayX, z = place.z + on * wayZ;
			return threats.stream().allMatch(threat -> Math.hypot(threat.x - x, threat.z - z) > place.far + on);
		}

		/** Whether a wide body gets there too: the lines its sides go along are free as well. */
		private boolean wideEnough(Escape to) {
			if (kind.width <= 1 || !to.straight) {
				return true;
			}
			double far = Math.hypot(to.x - from.x, to.z - from.z), half = kind.width / 2 - 0.1;
			double wayX = (to.x - from.x) / far, wayZ = (to.z - from.z) / far;
			for (int side = -1; side <= 1; side += 2) {
				double asideX = -side * half * wayZ, asideZ = side * half * wayX;
				// From its middle, as its side may touch a trunk that it runs away from.
				double atX = from.x + kind.width * wayX + asideX, atZ = from.z + kind.width * wayZ + asideZ;
				Footway way = Footway.follow(terrain, from.x, from.y, from.z, atX, atZ, kind.gait);
				if (way.arrives()) {
					way = Footway.follow(terrain, atX, way.y(), atZ, to.x + asideX, to.z + asideZ, kind.gait);
				}
				if (!way.arrives() && way.stop() != Stuff.WATER) {
					return false;
				}
			}
			return true;
		}
	}

	/** The columns a shelter is looked for in, for each direction it flees in, those that lie best first. */
	private static final class Round {
		private static final int TURNS = 16, REACH = 16;
		private static final int[][][] OF = new int[TURNS][][];

		static {
			for (int turn = 0; turn < TURNS; turn++) {
				double angle = 2 * Math.PI * turn / TURNS, awayX = Math.cos(angle), awayZ = Math.sin(angle);
				List<int[]> columns = new ArrayList<>();
				for (int x = -REACH; x <= REACH; x += APART) {
					for (int z = -REACH + (x / APART & 1); z <= REACH; z += APART) {
						double far = Math.hypot(x, z);
						// Half of the round lies on the side of the threat.
						if (far <= REACH && far >= SHORTEST && x * awayX + z * awayZ >= -0.3 * far) {
							columns.add(new int[] {x, z});
						}
					}
				}
				columns.sort(Comparator.comparingDouble(at -> {
					double far = Math.hypot(at[0], at[1]);
					return far / REACH - 1.5 * (at[0] * awayX + at[1] * awayZ) / far;
				}));
				OF[turn] = columns.toArray(int[][]::new);
			}
		}
	}
}
