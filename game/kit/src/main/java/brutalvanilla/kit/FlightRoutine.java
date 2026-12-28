package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of a soaring bird (#449): circling on its own ({@code soar}, which counts as its wandering, owner
 * on #375), coming down to a carcass and eating it, flying to its rest place ({@code fly_to}) apart from sleeping there,
 * and starting over after a rest. It never looks at the world: where the bird is, its drives, the time of day and the
 * nearest carcass are inputs, and the circle's points are plain coordinates.
 *
 * <p>Order, most urgent first: rest when it is due (at night before hunger, by day when tiredness is the stronger
 * drive), flying to the rest place first unless it stands there; food in reach when hungry enough; the {@code fly_to}
 * on its own start; soaring when hungry by day. A bird aloft with none of these goes back to its rest place.
 *
 * <p>Not here: flying itself (the integration moves it at the plan's gait speeds and plays {@code take_off} and
 * {@code land} when {@link Decision#takeOff} or a landing asks), finding the place, who is at a carcass, the hunt
 * itself ({@link StoopDriver}), fleeing by air, pastimes, and wing timing (#253).
 */
public record FlightRoutine(Soar soar, Feed feed, FlyTo flyTo, Rest rest, @Nullable Watch watch) {
	/** That watches from no perch. */
	public FlightRoutine(Soar soar, Feed feed, FlyTo flyTo, Rest rest) {
		this(soar, feed, flyTo, rest, null);
	}

	/**
	 * Blocks within which it stands at the food: also at a corner beside it, 1.41 off, where another is on it, as a walk
	 * ends up to 0.2 short of its goal.
	 */
	public static final double AT_FOOD = 1.7;
	/** The farthest carcass it walks to from the ground. shortcut: provisional, no plan gives it. */
	private static final double WALKS = 4;

	/** {@code soar}: blocks above the ground, how long one soar lasts in ticks, and its {@code hunger_above}. */
	public record Soar(String name, double height, Duration time, double hungerAbove) {
		public Soar {
			if (!(height > 0)) {
				throw new IllegalArgumentException(name + ".height: expected blocks > 0, got " + height);
			}
		}
	}

	/**
	 * A feed on carrion: its {@code hunger_above}, {@code carcass_within} in blocks, and the zones its diet takes carrion
	 * in, which say what kills of other animals it comes to.
	 *
	 * @param comes what brings it to a kill another is still at ({@link FoodSignal}), null to wait until that one has left
	 */
	public record Feed(Action action, double hungerAbove, double carcassWithin, Set<String> zones,
			FoodSignal.@Nullable Comes comes) {
		public Feed {
			zones = Set.copyOf(zones);
			if (!(carcassWithin >= 0)) {
				throw new IllegalArgumentException(action.name() + ".starts.carcass_within: expected blocks >= 0, got "
						+ carcassWithin);
			}
		}

		/** That comes to no kill another is at. */
		public Feed(Action action, double hungerAbove, double carcassWithin, Set<String> zones) {
			this(action, hungerAbove, carcassWithin, zones, null);
		}

		/** On carcasses that lie on the ground. */
		public Feed(Action action, double hungerAbove, double carcassWithin) {
			this(action, hungerAbove, carcassWithin, Set.of("ground"));
		}
	}

	/**
	 * {@code fly_to} its place {@code to}, started by {@code tired_above} or by its own window (an input). {@code minutes}
	 * is its {@code now_and_then}, 0 with none: the driver draws it and passes it in as that window.
	 */
	public record FlyTo(String name, String to, double tiredAbove, double minutes) {
		public FlyTo {
			if (!(minutes >= 0 && minutes < Double.POSITIVE_INFINITY)) {
				throw new IllegalArgumentException(name + ".starts.now_and_then: expected minutes > 0, got " + minutes);
			}
		}

		/** With no {@code now_and_then}. */
		public FlyTo(String name, String to, double tiredAbove) {
			this(name, to, tiredAbove, 0);
		}
	}

	/**
	 * A rest at the {@code fly_to}'s place; {@code orNight}: its starts is {@code any} of tired and night.
	 *
	 * @param hurry    how a hit gets it up, its {@code wake}: hurried out of its clip, or let go of it
	 * @param recovery how long a hit then keeps it from resting again, null where nothing does
	 */
	public record Rest(Action action, double tiredAbove, boolean orNight, boolean hurry,
			GroundPlan.@Nullable Recovery recovery) {
		public Rest(Action action, double tiredAbove, boolean orNight) {
			this(action, tiredAbove, orNight, false, null);
		}
	}

	/**
	 * A watch from a high perch in its soar's time of day: hungry, it takes turns at it with soaring; else it stays there.
	 *
	 * @param within blocks to each side it looks for a perch in
	 * @param hold   how long one turn lasts in ticks
	 */
	public record Watch(String name, int within, Duration hold) {}

	public enum Where { AIR, GROUND, LEDGE }

	/**
	 * What the bird knows this think.
	 *
	 * @param where       in the air, on the ground, or standing at its rest place
	 * @param day         its soar's time of day holds
	 * @param night       its rest's time of day holds
	 * @param flyToWindow its {@code fly_to}'s other start holds (the vulture's dusk, the eagle's {@code now_and_then})
	 * @param carcass     blocks to the nearest carcass it may eat, infinite with none
	 * @param watches     it is its turn to watch rather than to soar
	 * @param perched     it stands where it watches from
	 */
	public record Now(Where where, double hunger, double tired, boolean day, boolean night, boolean flyToWindow,
			double carcass, boolean watches, boolean perched) {
		public Now(Where where, double hunger, double tired, boolean day, boolean night, boolean flyToWindow,
				double carcass) {
			this(where, hunger, tired, day, night, flyToWindow, carcass, false, false);
		}
	}

	/** {@code FOLLOW} is a young one's, by {@link AirFollow}. */
	public enum Choice { SOAR, GO_TO_FOOD, FEED, FLY_TO_LEDGE, WATCH, REST, FOLLOW }

	/**
	 * The choice, null to stay as it is; the plan behaviour it runs, the action for a feed or rest, whether it takes off
	 * first, and {@code reason} for the review.
	 */
	public record Decision(@Nullable Choice choice, @Nullable String behaviour, @Nullable Action action,
			boolean takeOff, String reason) {}

	public Decision choose(Now now) {
		boolean aloft = now.where == Where.AIR;
		boolean feeds = now.hunger > feed.hungerAbove && now.carcass <= feed.carcassWithin;
		boolean nightRest = rest.orNight && now.night;
		boolean restDue = now.tired > rest.tiredAbove || nightRest;
		if (restDue && (nightRest || !feeds || now.tired >= now.hunger)) {
			String why = nightRest ? "night" : "tired";
			return now.where == Where.LEDGE ? new Decision(Choice.REST, rest.action.name(), rest.action, false,
					why + ", at its " + flyTo.to)
					: new Decision(Choice.FLY_TO_LEDGE, flyTo.name, null, !aloft, why + ", to its " + flyTo.to);
		}
		if (feeds) {
			// Also at its ledge: one loaded at its kill has its rest place there.
			boolean at = !aloft && now.carcass <= AT_FOOD;
			return at ? new Decision(Choice.FEED, feed.action.name(), feed.action, false, "hungry, at a carcass")
					: new Decision(Choice.GO_TO_FOOD, feed.action.name(), null,
							!aloft && (now.where != Where.GROUND || now.carcass > WALKS),
							"hungry, carcass within " + feed.carcassWithin);
		}
		boolean homeTired = now.tired > flyTo.tiredAbove;
		if ((homeTired || now.flyToWindow) && now.where != Where.LEDGE) {
			return new Decision(Choice.FLY_TO_LEDGE, flyTo.name, null, !aloft, "time for its " + flyTo.to);
		}
		if (homeTired) {
			// What sends it home keeps it there: soaring would only bring it straight back.
			return new Decision(null, null, null, false, "tired, staying at its " + flyTo.to);
		}
		if (watch != null && now.day && (now.watches || now.hunger <= soar.hungerAbove)) {
			return now.perched ? new Decision(null, null, null, false, "watching from its perch")
					: new Decision(Choice.WATCH, watch.name, null, !aloft, "to a perch with a view");
		}
		if (now.day && now.hunger > soar.hungerAbove) {
			return new Decision(Choice.SOAR, soar.name, null, !aloft, "hungry by day: circling");
		}
		return aloft ? new Decision(Choice.FLY_TO_LEDGE, flyTo.name, null, false, "nothing keeps it aloft")
				: new Decision(null, null, null, false, "idle");
	}

	/**
	 * Whether a hunt may take the place of {@link #choose}'s choice: a rest that is due and carrion in reach come first,
	 * as they do before soaring.
	 */
	public boolean mayHunt(Now now) {
		boolean feeds = now.hunger > feed.hungerAbove && now.carcass <= feed.carcassWithin;
		return !feeds && !(rest.orNight && now.night) && !(now.tired > rest.tiredAbove && now.tired >= now.hunger);
	}

	/** Whether no rest is due and no food in reach, so that a young one may keep to its parent. */
	public boolean free(Now now) {
		return !(rest.orNight && now.night) && now.tired <= rest.tiredAbove
				&& !(now.hunger > feed.hungerAbove && now.carcass <= feed.carcassWithin);
	}

	/** The same bird at its own kill, which it eats whatever its hunger ({@code has_food}) while it is this near. */
	public FlightRoutine atKill(Action eatKill, double within) {
		return new FlightRoutine(soar, new Feed(eatKill, -1, within), flyTo, rest, watch);
	}

	/** Blocks over the ground it soars at. */
	public double soarHeight() {
		return soar.height;
	}
}
