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
 * @param straight whether it gets there straight on; else the way round has to be searched
 * @param why    what speaks for the place, for the decision log
 */
public record Escape(double x, int y, double z, boolean hidden, boolean shelter, boolean straight, double score,
		String why) {
	private static final int WAYS = 12, STAGES = 3, CLOSER = 9;
	/** Of the plants and gaps round it, how many it takes for a place to go to. */
	private static final int SHELTERS = 5;
	/** Blocks between two columns it looks for shelter in, and how far up or down that may lie. */
	private static final int APART = 2, ABOVE = 5;
	/** The shortest run that is one, in blocks. */
	private static final double SHORTEST = 3;
	/** Blocks a way must lead on from a place, and the directions it is looked for in, off the way it came. */
	private static final double ONWARD = 4;
	private static final double[] ON = {0, 50, -50, 100, -100};
	/** Seconds ahead it reckons a threat goes on as it goes, and the share of the gap that may take it. */
	private static final double AHEAD = 1, GAP = 0.6;
	/** Blocks within which no way may pass a threat, if it is not nearer already. */
	private static final double PASS = 4;
	/** Blocks and degrees of a jink. */
	private static final double JINK = 4, SHARP = 65;

	/** What each thing is worth beside running straight away from the threat, which is worth 2. Estimates, tuned on tests. */
	private static final double AWAY = 2, FAR = 0.4, BEARING = 0.4, SAME = 0.3, GROUP = 2, SHELTERED = 1.7,
			UNSEEN = 0.9, UNSEEN_LARGE = 0.3, OPEN = 0.15, ENDS = 1.2, STOPS = 0.5, WATER = 2,
			ROUND = 0.4;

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

	/** Something it flees: where its feet are, the blocks it goes in a second, and how tall it is. */
	public record Threat(double x, double y, double z, double wayX, double wayZ, double tall) {
		private Threat ahead(double gap) {
			double speed = Math.hypot(wayX, wayZ), most = GAP * gap;
			double time = speed * AHEAD > most ? most / speed : AHEAD;
			return new Threat(x + time * wayX, y, z + time * wayZ, wayX, wayZ, tall);
		}
	}

	/** A place on the way of its group, that its members run towards. */
	public record Point(double x, double z) {}

	private record Place(double x, int y, double z, double far, int climbs, boolean stops, boolean shelter, boolean water,
			boolean straight, double score) {
		Place scored(double score) {
			return new Place(x, y, z, far, climbs, stops, shelter, water, straight, score);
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
				return new Escape(toX, way.y(), toZ, false, false, true, 0, "a jink");
			}
		}
		return null;
	}

	/** Whether a threat sees an animal of this kind at a place. */
	public static boolean sees(Terrain terrain, Threat threat, Kind kind, double x, double y, double z) {
		int feet = Sight.floor(y + 0.01);
		return !(kind.hides && terrain.hides(Sight.floor(x), feet, Sight.floor(z)))
				&& Sight.clear(terrain, threat.x, threat.y + 0.85 * threat.tall, threat.z, x, feet + 0.6 * kind.gait.tall(), z);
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
			Threat nearest = threats.stream().min(Comparator.comparingDouble(this::gap)).orElseThrow();
			double away = group == null ? Math.atan2(from.z - nearest.z, from.x - nearest.x)
					: Math.atan2(group.z - from.z, group.x - from.x);
			for (int i = 0; i < WAYS; i++) {
				way(away + 2 * Math.PI * i / WAYS);
			}
			if (kind.hides) {
				shelters();
			}
			if (last != null && Math.hypot(last.x - from.x, last.z - from.z) > SHORTEST) {
				straight(last.x, last.z, last.shelter);
			}
			places.sort(Comparator.comparingDouble(Place::score).reversed());
			Escape best = null;
			for (Place place : places.subList(0, Math.min(CLOSER, places.size()))) {
				if (best != null && place.score + most(place) <= best.score) {
					continue;
				}
				Escape next = look(place);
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
				if (stop == null && far >= SHORTEST) {
					on.add(new Place(x, y, z, far, climbs, false, false, false, true, 0));
				}
			}
			if (stop == Stuff.WATER && kind.swims && round) {
				add(new Place(x + 2 * wayX, y, z + 2 * wayZ, far + 2, climbs, false, false, true, false, 0));
			}
			for (Place place : on) {
				boolean stops = stop != null && far - place.far < ONWARD;
				add(new Place(place.x, place.y, place.z, place.far, place.climbs, stops, false, false, true, 0));
			}
		}

		/** Whether a direction leads at a threat, so that it need not be looked along. */
		private boolean nears(double wayX, double wayZ) {
			return threats.stream().anyMatch(threat -> passes(from, from.x + SHORTEST * wayX, from.z + SHORTEST * wayZ, threat)
					< 0.75 * Math.min(PASS, gap(threat)));
		}

		private void straight(double x, double z, boolean shelter) {
			Footway way = Footway.follow(terrain, from.x, from.y, from.z, x, z, kind.gait);
			if (way.arrives()) {
				add(new Place(x, way.y(), z, way.far(), way.climbs(), false, shelter, false, true, 0));
			} else if (shelter && round) {
				int ground = terrain.ground(Sight.floor(x), Sight.floor(z));
				if (Math.abs(ground - from.y) <= ABOVE && terrain.at(Sight.floor(x), ground, Sight.floor(z)) == Stuff.OPEN) {
					add(new Place(x, ground, z, Math.hypot(x - from.x, z - from.z), 0, false, true, false, false, 0));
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
			score += (place.water ? WATER : 0) + (place.shelter ? SHELTERED : 0) - (place.stops ? STOPS : 0) - (place.shelter && !place.straight ? ROUND : 0);
			places.add(place.scored(score));
		}

		/** From 1 for a direction straight away from a threat to -1 for one straight at it. */
		private double towards(double wayX, double wayZ, Threat threat) {
			double gap = gap(threat);
			return gap < 0.1 ? 0 : (wayX * (from.x - threat.x) + wayZ * (from.z - threat.z)) / gap;
		}

		/** The nearest plants, leaves and low gaps that lie well, every second column round it. */
		private void shelters() {
			int feet = Sight.floor(from.y + 0.01), reach = (int) kind.leg;
			int baseX = Sight.floor(from.x), baseZ = Sight.floor(from.z);
			record Spot(double x, double z, double cost) {}
			List<Spot> spots = new ArrayList<>();
			Threat nearest = threats.stream().min(Comparator.comparingDouble(this::gap)).orElseThrow();
			for (int dx = -reach; dx <= reach; dx += APART) {
				for (int dz = -reach + (dx / APART & 1); dz <= reach; dz += APART) {
					int far = dx * dx + dz * dz;
					if (far > reach * reach || far < SHORTEST * SHORTEST) {
						continue;
					}
					// Half of the round lies on the side of the threat.
					double off = (dx * (from.x - nearest.x) + dz * (from.z - nearest.z)) / Math.sqrt(far) / Math.max(0.1, gap(nearest));
					if (off < -0.3) {
						continue;
					}
					int x = baseX + dx, z = baseZ + dz;
					double[] spot = shelter(x, z, feet, nearest);
					if (spot != null) {
						spots.add(new Spot(spot[0], spot[1], Math.sqrt(far) / reach - 1.5 * off));
					}
				}
			}
			spots.sort(Comparator.comparingDouble(Spot::cost));
			spots.stream().limit(SHELTERS).forEach(spot -> straight(spot.x, spot.z, true));
		}

		/** Where it would hide by a column: in the plant or the gap there, behind the leaves; null with nothing. */
		private double @Nullable [] shelter(int x, int z, int feet, Threat threat) {
			int ground = terrain.ground(x, z);
			if (ground > feet + ABOVE || ground < feet - ABOVE) {
				ground = feet;
			}
			if (terrain.hides(x, ground, z)) {
				return new double[] {x + 0.5, z + 0.5};
			}
			if (ground > feet && lowGap(x, feet, z)) {
				return new double[] {x + 0.5, z + 0.5};
			}
			if (ground == terrain.ground(x, z) && terrain.solid(x, ground, z)) {
				double wayX = x + 0.5 - threat.x, wayZ = z + 0.5 - threat.z, far = Math.hypot(wayX, wayZ);
				return far < 1 ? null : new double[] {Sight.floor(x + 0.5 + 1.6 * wayX / far) + 0.5,
						Sight.floor(z + 0.5 + 1.6 * wayZ / far) + 0.5};
			}
			return null;
		}

		/** Whether it fits in there and none of what hunts it does. */
		private boolean lowGap(int x, int y, int z) {
			int tall = kind.gait.tall();
			return threats.stream().allMatch(threat -> threat.tall > tall) && terrain.at(x, y, z) == Stuff.OPEN
					&& terrain.solid(x, y + tall, z);
		}

		/** What a closer look can add to a place's score at most. */
		private double most(Place place) {
			return kind.hides ? UNSEEN + (place.shelter ? 0 : SHELTERED)
					: (group == null ? UNSEEN_LARGE : 0) + (kind.open ? OPEN * ON.length : 0);
		}

		/** The same place with what is seen from there and where it leads on. */
		private Escape look(Place place) {
			double score = place.score;
			// A herd keeps together, whatever tree stands before one of it for a moment.
			boolean hidden = (group == null || kind.hides) && threats.stream().noneMatch(t -> sees(terrain, t, kind, place.x, place.y, place.z));
			boolean gap = kind.hides && lowGap(Sight.floor(place.x), place.y, Sight.floor(place.z));
			boolean shelter = kind.hides && (gap || place.shelter && hidden);
			hidden |= gap;
			score += hidden ? kind.hides ? UNSEEN : UNSEEN_LARGE : 0;
			score += (shelter ? SHELTERED : 0) - (place.shelter ? SHELTERED : 0);
			int on = 0;
			if (!place.water && !shelter) {
				on = onward(place);
				score -= on < 2 ? ENDS * (2 - on) : 0;
				score += kind.open ? OPEN * on : 0;
			}
			String why = place.water ? "into the water" : gap ? "into a gap it fits in" : shelter ? "to shelter"
					: hidden ? "out of sight" : kind.climb > 0 && place.y > from.y + 1 ? "uphill"
					: group != null ? "with its group" : "over open ground";
			return new Escape(place.x, place.y, place.z, hidden, shelter, place.straight, score, why);
		}

		/** Ways that lead on from a place, not counting those back; as many as matter to it. */
		private int onward(Place place) {
			double angle = Math.atan2(place.z - from.z, place.x - from.x);
			int on = 0;
			for (double turn : ON) {
				double to = angle + Math.toRadians(turn);
				on += Footway.follow(terrain, place.x, place.y, place.z, place.x + ONWARD * Math.cos(to),
						place.z + ONWARD * Math.sin(to), kind.gait).arrives() ? 1 : 0;
				if (on == 2 && !kind.open) {
					return on;
				}
			}
			return on;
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
}
