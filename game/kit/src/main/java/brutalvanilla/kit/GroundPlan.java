package brutalvanilla.kit;

import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.ThreatStart.Facts;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * Compiled once per species. Only the routine's changing drives and timers belong on each animal.
 *
 * @param feeds    in plan order; none only beside a carrion feed, a strike feed or a hunt, as a pure scavenger's, fisher's or hunter's (#450)
 * @param recovery how long a hit keeps it from resting again, null where nothing does; a running alert gives its own
 * @param carrion  its feed on carrion, null without one: then it never eats a carcass (#450)
 * @param calls    the calls it makes now and then, in plan order ({@link GroundCalls}, #385)
 * @param young    what its young do otherwise, null for a plan compiled without it
 * @param pastimes in plan order ({@link GroundPastimes}); {@code pastime} is the first, or the only one given there
 * @param winter   its sleep through a season, null without one (#385)
 * @param crossing its {@code cross_water}, null without one: then it never paths through water
 * @param rut      its fights with a rival in their season, null without them (#384)
 * @param modes    its {@code change_mode} leaps and shakes ({@link ChangeMode}), null without one
 * @param strike   its feed at the water ({@link StrikeDriver}), null for one that does not fish (#450)
 * @param hunt     its hunt for live prey and its meal at the kill, null without one (#450)
 * @param flights  its short flights ({@link AirEscape}), in plan order; none for an animal that never takes off
 * @param climb    its climb up a tree and what starts it, null without one
 * @param steps    the behaviours it writes as its own steps ({@link PlanSteps}), in plan order
 * @param dig      its digging prey out of a burrow and its meal at the kill, null without one (#450)
 * @param seasonal its further wanders, each in its season ({@link #wanderIn}), in plan order
 * @param chained  its feeds that follow right after another behaviour, in plan order
 * @param tempt    the item ids that draw it after a player who holds one, none for most
 * @param owner    what it does for an owner, null for one that cannot be tamed
 */
public record GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
		@Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion, List<GroundCalls.Call> calls,
		@Nullable Young young, List<Pastime> pastimes, @Nullable Hibernate winter, @Nullable Crossing crossing,
		@Nullable Rut rut, ChangeMode.@Nullable Plan modes, StrikeFeed.@Nullable Plan strike,
		@Nullable HuntRoutine hunt, List<AirEscape.Flight> flights,
		GroundClimb.@Nullable Plan climb, List<PlanSteps.Plan> steps, @Nullable DigOut dig, List<Wander> seasonal,
		List<Then> chained, List<String> tempt, @Nullable Owner owner) {
	public GroundPlan {
		tempt = List.copyOf(tempt);
		seasonal = List.copyOf(seasonal);
		chained = List.copyOf(chained);
		steps = List.copyOf(steps);
		feeds = List.copyOf(feeds);
		calls = List.copyOf(calls);
		flights = List.copyOf(flights);
		pastimes = pastimes.isEmpty() && pastime != null ? List.of(pastime) : List.copyOf(pastimes);
		pastime = pastimes.isEmpty() ? null : pastimes.getFirst();
		recovery = recovery == null && threats != null && threats.alert != null ? Recovery.of(threats.alert()) : recovery;
		if (feeds.isEmpty() && carrion == null && strike == null && hunt == null && dig == null) {
			throw new IllegalArgumentException("a ground plan needs a feed, a carrion feed, a strike feed or a hunt");
		}
	}

	/** A plan that never crosses water, without rut fights or a hunt. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion, List<GroundCalls.Call> calls,
			@Nullable Young young, List<Pastime> pastimes, @Nullable Hibernate winter) {
		this(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes, winter, null, null,
				null, null, null, List.of(), null, List.of(), null, List.of(), List.of(), List.of(), null);
	}

	/** A plan whose young do as the grown, with at most one pastime. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion, List<GroundCalls.Call> calls) {
		this(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, null, List.of(), null);
	}

	/** A plan that hunts, which may be its only way to feed; its young do as the grown. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion, List<GroundCalls.Call> calls,
			HuntRoutine hunt) {
		this(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, null, List.of(), null, null, null, null, null, hunt,
				List.of(), null, List.of(), null, List.of(), List.of(), List.of(), null);
	}

	/** A plan without calls. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion) {
		this(wander, feeds, rest, pastime, threats, follow, recovery, carrion, List.of());
	}

	/** This plan with its young's part. */
	public GroundPlan with(Young young) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan, whose animal also crosses water as {@code crossing} says. */
	public GroundPlan withCrossing(Crossing crossing) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** A plan without a carrion feed. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow, @Nullable Recovery recovery) {
		this(wander, feeds, rest, pastime, threats, follow, recovery, null);
	}

	/** A plan whose recovery after a hit is its running alert's, or none while its threat responses are deferred. */
	public GroundPlan(Wander wander, List<Feed> feeds, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow) {
		this(wander, feeds, rest, pastime, threats, follow, null);
	}

	/** A plan with one feed. */
	public GroundPlan(Wander wander, Feed feed, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
			@Nullable Follow follow) {
		this(wander, List.of(feed), rest, pastime, threats, follow);
	}

	/** A plan whose only feed is its fishing (the heron, #450). */
	public GroundPlan(Wander wander, StrikeFeed.Plan strike, Rest rest, @Nullable Pastime pastime,
			@Nullable Threats threats, @Nullable Follow follow, @Nullable Recovery recovery) {
		this(wander, List.of(), rest, pastime, threats, follow, recovery, null, List.of(), null, List.of(), null, null,
				null, null, strike, null, List.of(), null, List.of(), null, List.of(), List.of(), List.of(), null);
	}

	/** A plan that fishes and hunts (the heron, #450). */
	public GroundPlan(Wander wander, StrikeFeed.Plan strike, Rest rest, @Nullable Pastime pastime,
			@Nullable Threats threats, @Nullable Follow follow, @Nullable Recovery recovery, @Nullable Carrion carrion,
			List<GroundCalls.Call> calls, HuntRoutine hunt) {
		this(wander, List.of(), rest, pastime, threats, follow, recovery, carrion, calls, null, List.of(), null, null,
				null, null, strike, hunt, List.of(), null, List.of(), null, List.of(), List.of(), List.of(), null);
	}

	/** This plan with these pastimes, in plan order. */
	public GroundPlan withPastimes(List<Pastime> pastimes) {
		return new GroundPlan(wander, feeds, rest, null, threats, follow, recovery, carrion, calls, young, pastimes, winter,
				crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with these short flights. */
	public GroundPlan flying(List<AirEscape.Flight> flights) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with these behaviours of its own steps. */
	public GroundPlan stepping(List<PlanSteps.Plan> steps) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan, whose animal also fishes, beside its feeds (#385). */
	public GroundPlan with(StrikeFeed.Plan strike) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan, whose animal also digs prey out of a burrow (#450). */
	public GroundPlan with(DigOut dig) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with a climb. */
	public GroundPlan with(GroundClimb.Plan climb) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with a sleep through its season. */
	public GroundPlan with(Hibernate winter) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with its leaps into a zone and shake after the water. */
	public GroundPlan with(ChangeMode.Plan modes) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan with its rut fights. */
	public GroundPlan with(Rut rut) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/**
	 * This plan with the rest that holds now as its rest: the nap while its own starts hold and the basic rest's do
	 * not, else this plan as it is. {@link GroundRoutine} asks between actions, so a sleep keeps the rest it began.
	 */
	GroundPlan napping(double hunger, double tired, Phase now) {
		Nap nap = rest.nap();
		if (nap == null || rest.wanted(tired, now) || !(hunger < nap.hungerBelow()) || !nap.rest().wanted(tired, now)) {
			return this;
		}
		return new GroundPlan(wander, feeds, nap.rest(), pastime, threats, follow, recovery, carrion, calls, young,
				pastimes, winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/**
	 * The first feed in plan order: the only one of most plans. {@link #feedFor} chooses among several. A plan whose only
	 * feed is carrion or live prey has none: there it throws.
	 */
	public Feed feed() {
		return feeds.getFirst();
	}

	/** This plan with these wanders, each walked instead of {@link #wander} while its season is open. */
	public GroundPlan withWanders(List<Wander> seasonal) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan, whose animal follows a player holding one of these items ({@link Tempt}). */
	public GroundPlan tempting(List<String> tempt) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/** This plan, whose animal can have an owner ({@link Owned}). */
	public GroundPlan owned(Owner owner) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/**
	 * What it does for its owner.
	 *
	 * @param sit     the clip it holds when told to sit, null without that command
	 * @param greet   the clip it greets its owner with, null without one
	 * @param shoulder the clip it perches in on its owner's shoulder, null for one that does not get on
	 * @param defends it turns on what hurts its owner as on what hurts one of its group
	 */
	public record Owner(boolean follows, @Nullable String sit, @Nullable String greet, @Nullable String shoulder,
			boolean defends) {}

	/** This plan with these feeds, each following right after the behaviour it names. */
	public GroundPlan withChained(List<Then> chained) {
		return new GroundPlan(wander, feeds, rest, pastime, threats, follow, recovery, carrion, calls, young, pastimes,
				winter, crossing, rut, modes, strike, hunt, flights, climb, steps, dig, seasonal, chained, tempt, owner);
	}

	/**
	 * A feed whose {@code starts} is {@code after}: it comes at the first decision after that behaviour ended, hungry or
	 * not, before any other feed, where its food is. Its feed's threshold is below any hunger.
	 */
	public record Then(String after, Feed feed) {}

	/** The wander it walks in this season: the first of its seasonal ones that is open, else its {@link #wander}. */
	public Wander wanderIn(@Nullable Season season) {
		return seasonal.stream().filter(w -> w.season().open(season)).findFirst().orElse(wander);
	}

	public record Duration(int minTicks, int maxTicks) {
		public int sample(Random random) {
			return random.nextInt(minTicks, maxTicks + 1);
		}
	}

	public record Action(String name, String clip, Duration hold) {}

	/**
	 * {@code when}: the times of day it may start a walk ({@link GroundTime}, #447). {@code home}: the place that is its
	 * home once it finds one, {@link GroundRestPlace#ANYWHERE} for a plan without one, whose home is where it started.
	 * {@code season}: the seasons it is walked in, {@link GroundSeason#ANY} for the one of any season.
	 */
	public record Wander(String name, String gait, float speed, double radius, Gate when, GroundRestPlace home,
			GroundSeason season, @Nullable GroundMovement movement) {
		/** A walk without trial movement. */
		public Wander(String name, String gait, float speed, double radius, Gate when, GroundRestPlace home,
				GroundSeason season) {
			this(name, gait, speed, radius, when, home, season, null);
		}

		/** Bind the species' movement options once to its primary ground gait. */
		public Wander withMovement(GroundMovement movement) {
			return new Wander(name, gait, speed, radius, when, home, season, movement);
		}

		/** A wander in any season. */
		public Wander(String name, String gait, float speed, double radius, Gate when, GroundRestPlace home) {
			this(name, gait, speed, radius, when, home, GroundSeason.ANY);
		}

		/** A wander without a home place. */
		public Wander(String name, String gait, float speed, double radius, Gate when) {
			this(name, gait, speed, radius, when, GroundRestPlace.ANYWHERE);
		}

		/** A wander at any time of day. */
		public Wander(String name, String gait, float speed, double radius) {
			this(name, gait, speed, radius, Gate.ANY);
		}
	}

	/**
	 * {@code source}: what it eats, where {@code diet} allows it. {@code when}: the times of day it may start.
	 * {@code range}: blocks from its home it keeps within, 0 for no limit of its own. {@code minutes}: its
	 * {@code starts.now_and_then}, 0 for one that runs whenever it is hungry; the routine draws it.
	 * {@code season}: the seasons it may start in. {@code near}: its {@code starts.place_within}, the place it must have
	 * near, null for none. {@code afloat}: its {@code starts.in_zone}, "water" or "shallows": it eats it floating, held
	 * where its crossing keeps it afloat. To one that floats, water a block deep is shallows, however small it is.
	 */
	public record Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet,
			Gate when, double range, double minutes, GroundSeason season, GroundPastimes.@Nullable Near near, boolean afloat) {
		/** A feed that needs no place near. */
		public Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet,
				Gate when, double range, double minutes, GroundSeason season) {
			this(action, hungerAbove, stepSpeed, source, diet, when, range, minutes, season, null, false);
		}

		/** This feed, which starts only with such a place near. */
		public Feed near(String place, double blocks) {
			return new Feed(action, hungerAbove, stepSpeed, source, diet, when, range, minutes, season,
					new GroundPastimes.Near(place, blocks), afloat);
		}

		/** This feed, eaten afloat. */
		public Feed floating() {
			return new Feed(action, hungerAbove, stepSpeed, source, diet, when, range, minutes, season, near, true);
		}

		/** Its food is in the shallows and not on the ground, so the animal wades in for it. */
		public boolean wades() {
			var zones = diet.zones(source);
			return zones.contains("shallows") && !zones.contains(GroundSite.GROUND);
		}

		/** A feed in any season. */
		public Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet,
				Gate when, double range, double minutes) {
			this(action, hungerAbove, stepSpeed, source, diet, when, range, minutes, GroundSeason.ANY);
		}

		/** A feed that runs whenever it is hungry. */
		public Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet,
				Gate when, double range) {
			this(action, hungerAbove, stepSpeed, source, diet, when, range, 0);
		}

		/** A feed without a range. */
		public Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet,
				Gate when) {
			this(action, hungerAbove, stepSpeed, source, diet, when, 0);
		}

		/** A feed at any time of day. */
		public Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet) {
			this(action, hungerAbove, stepSpeed, source, diet, Gate.ANY);
		}
	}

	/**
	 * A feed on carrion (#450): its action, whose name is the feed behaviour's, what {@link PredatorFeed} decides it by,
	 * its {@code move} in blocks per second on the way to the carcass, and the times of day it may start. It eats a
	 * carcass only standing at it ({@link PredatorFeed#AT_FOOD}) and walks there first. A plan that takes live prey and
	 * has no carrion feed has none of this, so it is never fed carrion instead. {@code comes}: how it answers another's
	 * kill, null when it never goes to one.
	 */
	public record Carrion(Action action, PredatorFeed.CarrionFeed feed, float speed, Gate when,
			FoodSignal.@Nullable Comes comes) {
		public Carrion {
			if (!action.name().equals(feed.behaviour())) {
				throw new IllegalArgumentException("carrion action " + action.name() + " is not its feed "
						+ feed.behaviour());
			}
		}

		/** A carrion feed at any time of day. */
		public Carrion(Action action, PredatorFeed.CarrionFeed feed, float speed) {
			this(action, feed, speed, Gate.ANY, null);
		}

		/** The same, drawn to the kills of others by the {@code food} signal. */
		public Carrion with(FoodSignal.Comes comes) {
			return new Carrion(action, feed, speed, when, comes);
		}

		/** Blocks within which a carcass may start it: its {@code carcass_within}, or where it stands. */
		public double reach() {
			return feed.reach();
		}
	}

	/**
	 * The gates a plan compiled before {@link Gate} names its rest's time by: {@code time_is} day or night, or none.
	 * A day is {@link Phase#DAY} alone, so a day sleeper gets up at dusk and a night sleeper at dawn (#447).
	 */
	public static final class Time {
		public static final Gate ANY = Gate.ANY;
		public static final Gate DAY = Gate.is(Phase.DAY);
		public static final Gate NIGHT = Gate.is(Phase.NIGHT);

		private Time() {}
	}

	/** A second rest beside the basic one (the addax's shade): only while hunger is below {@code hungerBelow}. */
	public record Nap(Rest rest, double hungerBelow) {}

	/**
	 * {@code time}: the times of day it rests at, {@link Gate#ANY} for any hour. {@code either}: tired or at that time,
	 * whichever comes first; without it both. {@code tiredInTime}: with {@code either}, it must also be tired above this
	 * at that time, below 0 for any tiredness. {@code hurry}: how it gets up when fear passes {@code wakeAbove} (a hit
	 * is fear 1). {@code at}: only there. {@code nap}: its second rest, null without one.
	 */
	public record Rest(Action action, double tiredAbove, Gate time, boolean either, double tiredInTime, boolean hurry,
			double wakeAbove, GroundRestPlace at, @Nullable Nap nap) {
		public Rest(Action action, double tiredAbove, Gate time, boolean either, double tiredInTime, boolean hurry,
				double wakeAbove, GroundRestPlace at) {
			this(action, tiredAbove, time, either, tiredInTime, hurry, wakeAbove, at, null);
		}

		public Rest(Action action, double tiredAbove, Gate time, boolean either, boolean hurry, double wakeAbove,
				GroundRestPlace at) {
			this(action, tiredAbove, time, either, -1, hurry, wakeAbove, at);
		}

		public Rest(Action action, double tiredAbove, Gate time, boolean hurry, double wakeAbove, GroundRestPlace at) {
			this(action, tiredAbove, time, false, hurry, wakeAbove, at);
		}

		/** This rest with a nap beside it. */
		public Rest napping(Rest nap, double hungerBelow) {
			return new Rest(action, tiredAbove, time, either, tiredInTime, hurry, wakeAbove, at, new Nap(nap, hungerBelow));
		}

		/**
		 * Whether {@code fear} keeps it from lying down, as that would wake it at once (#385). {@code fade}: how much
		 * fear may have faded since it last sensed. Without a {@code wake_above}, 1, only a hit wakes it.
		 */
		public boolean tooAfraid(double fear, double fade) {
			return wakeAbove < 1 && fear > wakeAbove - fade;
		}

		boolean wanted(double tired, Phase now) {
			return either ? tired > tiredAbove || time.open(now) && tired > tiredInTime
					: tired > tiredAbove && time.open(now);
		}

		/** Whether a rest under way may go on; its time ends it, unless it is tired enough to rest at any time. */
		boolean lasts(double tired, Phase now) {
			return time.open(now) || either && tired > tiredAbove;
		}

		/** Its plan's own sleep time holds now; never for a rest at any hour. */
		boolean scheduled(Phase now) {
			return !time.equals(Gate.ANY) && time.open(now);
		}
	}

	/**
	 * {@code cross_water}: the animal may path through water, swimming in {@code gait} at {@code speed} blocks per second
	 * ({@code profile.moves.swim}) while its body is in it ({@link GroundCrossing}).
	 */
	public record Crossing(String name, String gait, float speed, GroundWaterWander.@Nullable Plan wander) {
		public Crossing(String name, String gait, float speed) {
			this(name, gait, speed, null);
		}

		/** This crossing, whose animal also wanders in water. */
		public Crossing wandering(GroundWaterWander.Plan wander) {
			return new Crossing(name, gait, speed, wander);
		}
	}

	/**
	 * {@code starts}: when it may start ({@link GroundPastimes}). {@code minutes}: its {@code now_and_then}, 0 with none.
	 * {@code at}: where it plays, which it walks to first like a rest place; anywhere without one. {@code untilPrey}: it
	 * ends early when prey of its hunt is this near, 0 for never. {@code watch}: it looks out, so its head stays up.
	 */
	public record Pastime(Action action, double minutes, GroundPastimes.Cond starts, GroundRestPlace at,
			double untilPrey, boolean watch) {
		public Pastime(Action action, double minutes, GroundPastimes.Cond starts, GroundRestPlace at, double untilPrey) {
			this(action, minutes, starts, at, untilPrey, false);
		}

		/** One that plays its hold out. */
		public Pastime(Action action, double minutes, GroundPastimes.Cond starts, GroundRestPlace at) {
			this(action, minutes, starts, at, 0);
		}

		/** Idle, now and then, anywhere: the one form there was. */
		public Pastime(Action action, double minutes) {
			this(action, minutes, new GroundPastimes.All(List.of(new GroundPastimes.Idle(), new GroundPastimes.Paced())),
					GroundRestPlace.ANYWHERE);
		}

		/** This pastime as a sentry's watch. */
		public Pastime watching() {
			return new Pastime(action, minutes, starts, at, untilPrey, true);
		}
	}

	/** The fight, and the kilograms of each form of its species: the lighter of two gives in. */
	public record Rut(RutDriver.Plan fight, Map<String, Double> mass) {}

	/**
	 * Sleeps through the seasons of {@code when} at its place {@code at} ({@code hibernate}, #385): it goes there before
	 * any other choice and lies until the season has passed, whatever its hunger. Only a hit wakes it, as no plan gives a
	 * fear that does. The action's hold is not used, as the season ends it.
	 */
	public record Hibernate(Action action, GroundRestPlace at, GroundSeason when) {}

	/**
	 * Once a hit has woken it, it does not choose rest again until no threat was sensed within {@code within} blocks
	 * for {@code goneTicks}: its alert's own {@code starts.threat_within} and {@code ends.threat_gone}, also while its
	 * threat responses are deferred. The attacker counts as a threat, whatever it is. It may still feed and walk (the
	 * owner on #385).
	 */
	public record Recovery(double within, int goneTicks) {
		public static Recovery of(Alert alert) {
			return new Recovery(alert.within(), alert.goneTicks());
		}

		/** Whether it may rest again, {@code sinceSensed} ticks after it last sensed a threat. */
		public boolean over(int sinceSensed) {
			return sinceSensed >= goneTicks;
		}
	}

	/** The faster gait of a {@link Follow} and its blocks per second. */
	public record Hurry(String gait, float speed) {}

	/**
	 * Regrouping ({@code follow_group}): starts when the nearest member it can see is further than {@code beyond}
	 * ({@code group_beyond}), walks in {@code gait} until one is within {@code keepWithin}. A member is seen within
	 * {@code sight} blocks ({@code profile.senses.sight}); with none in sight it is alone and stays.
	 * {@code hurry}: how it goes instead once its group was further than {@link #HURRY_BEYOND}, until it is back.
	 */
	public record Follow(String name, String gait, float speed, @Nullable Hurry hurry, double beyond,
			double keepWithin, double sight) {
		/** Blocks from its group beyond which it hurries back (owner's decision, 2026-12-23, for every species). */
		public static final double HURRY_BEYOND = 20;

		/** Whether it hurries to one this far off; {@code already}: it does so now, and keeps on until it is back. */
		public boolean hurries(double nearest, boolean already) {
			return hurry != null && (already || nearest > HURRY_BEYOND);
		}

		/** {@code nearest}: to the nearest member in sight, infinite with none. */
		public boolean leftBehind(double nearest) {
			return nearest > beyond && nearest <= sight;
		}

		/** True once a member is near enough again, or none is in sight any more. */
		public boolean regrouped(double nearest) {
			return nearest <= keepWithin || nearest > sight;
		}
	}

	/**
	 * The young ({@code profile.young}), which otherwise live by the same plan as the grown.
	 *
	 * @param scale  their size against the main form's, from the two masses
	 * @param follow how one goes after its parent, in place of the group's rule while it sees one; null for young that
	 *               live on their own ({@code care = "none"})
	 * @param stand  when one warns or defends where a grown one would ({@code defence} and {@code bold} of the young)
	 * @param parent the form of the grown one it takes for its parent before any other ({@code follows})
	 * @param stayIn the zones of water it lives in until it is grown ({@code stay_in}, {@link WaterYoung}), empty for one
	 *               that lives where the grown do
	 */
	public record Young(double scale, @Nullable Follow follow, Stand stand, String parent, Set<String> stayIn) {
		/** One that takes the main form for its parent first. */
		public Young(double scale, @Nullable Follow follow, Stand stand) {
			this(scale, follow, stand, AnimatedMob.MAIN, Set.of());
		}

		/** One that never warns or defends, as where the plan says nothing of the young's defence. */
		public Young(double scale, @Nullable Follow follow) {
			this(scale, follow, Stand.NEVER);
		}

		/** The same with a parent of another form. */
		public Young after(String form) {
			return new Young(scale, follow, stand, form, stayIn);
		}

		/** The same, living in these zones of water only. */
		public Young in(Set<String> zones) {
			return new Young(scale, follow, stand, parent, zones);
		}

		/**
		 * Whom of its kind one without a parent takes for it: the nearest grown one of the {@code parent} form that it
		 * sees, else the nearest grown one; null with none in sight.
		 */
		@Nullable AnimatedMob adopt(AnimatedMob young, List<AnimatedMob> kind) {
			return kind.stream()
					.filter(o -> !o.isYoung() && young.distanceTo(o) <= follow.sight() && young.hasLineOfSight(o))
					.min(Comparator.comparing((AnimatedMob o) -> !o.form().equals(parent))
							.thenComparingDouble(young::distanceToSqr))
					.orElse(null);
		}

		public enum Stand {
			AS_GROWN,
			/** Only with a grown one of its kind in sight ({@code defence = ["group"]}). */
			WITH_GROUP,
			NEVER
		}
	}

	/**
	 * Whose alarm it runs from at once, without looking first ({@code [reactions.alarm]}); it only watches at others'.
	 * {@code GROUP_LOOKS} runs from none and does not even watch at its group's: it glances at the caller (the badger).
	 */
	public enum AlarmFlight {
		NOBODY, GROUP, ANYBODY, GROUP_LOOKS
	}

	/** What a noise does to it: it only looks, or it is alarmed too, by any or only by that of a threat. */
	public enum Noise {
		IGNORED, LOOKS, ALARMS, THREAT_ALARMS
	}

	/**
	 * Watches a threat within {@code within} (or on a neighbour's alarm) until none was sensed for {@code goneTicks}.
	 * {@code gather}: the speed at which its herd draws up against it, 0 where each stays where it is.
	 */
	public record Alert(String name, @Nullable String clip, double within, boolean hearsAlarm, boolean sendsAlarm,
			int goneTicks, Noise noise, AlarmFlight runs, float gather) {
		/** Each stays where it is. */
		public Alert(String name, @Nullable String clip, double within, boolean hearsAlarm, boolean sendsAlarm,
				int goneTicks, Noise noise, AlarmFlight runs) {
			this(name, clip, within, hearsAlarm, sendsAlarm, goneTicks, noise, runs, 0);
		}

		/** Without a reaction of its own: deaf to noise, and it watches at an alarm. */
		public Alert(String name, @Nullable String clip, double within, boolean hearsAlarm, boolean sendsAlarm,
				int goneTicks) {
			this(name, clip, within, hearsAlarm, sendsAlarm, goneTicks, Noise.IGNORED, AlarmFlight.NOBODY);
		}

		/** This one, whose herd draws up at that speed. */
		public Alert gathering(float speed) {
			return new Alert(name, clip, within, hearsAlarm, sendsAlarm, goneTicks, noise, runs, speed);
		}
	}
	/** {@code within}: the furthest any of its starts reaches. */
	public record Warn(Action action, double within, ThreatStart starts) {
		public Warn(Action action, double within) {
			this(action, within, ThreatStart.any(ThreatStart.all(ThreatStart.within(within))));
		}
	}

	/** Blocks in body coordinates, measured on the striking bones of one adult form. */
	public record Tip(float near, float far, float halfWidth, float bottom, float top) {}

	/** The striking front one tick before the hit mark and at that mark. */
	public record Sweep(Tip before, Tip hit) {}

	/** A forward strike with a known gait and the fronts measured for its adult forms. */
	public record Front(String gait, Map<String, Sweep> forms) {
		public Front {
			forms = Map.copyOf(forms);
		}
	}

	/**
	 * Charges when its {@code starts} hold; gives up beyond. {@code bluff}: the share of charges that stop short and
	 * strike nothing. {@code running}: it strikes in its charge, whose end the strike's {@code hit} mark is; else it
	 * stops to strike. {@code behind}: it strikes behind itself, so it turns its hindquarters to the threat first.
	 */
	public record Defend(String name, String strike, float speed, int hurtTicks, double beyond, double bluff,
			ThreatStart starts, double groupBeyond, boolean running, boolean behind, @Nullable Front front) {
		public Defend(String name, String strike, float speed, int hurtTicks, double beyond, double bluff,
				ThreatStart starts, double groupBeyond, boolean running, boolean behind) {
			this(name, strike, speed, hurtTicks, beyond, bluff, starts, groupBeyond, running, behind, null);
		}

		/** Binds the measured contact of a forward strike. */
		public Defend sweeping(String gait, Map<String, Sweep> forms) {
			return new Defend(name, strike, speed, hurtTicks, beyond, bluff, starts, groupBeyond, running, behind,
					new Front(gait, forms));
		}

		/** One that stops to strike. */
		public Defend(String name, String strike, float speed, int hurtTicks, double beyond, double bluff,
				ThreatStart starts, double groupBeyond) {
			this(name, strike, speed, hurtTicks, beyond, bluff, starts, groupBeyond, false, false);
		}

		/** This one, striking as it runs. */
		public Defend onTheRun() {
			return new Defend(name, strike, speed, hurtTicks, beyond, bluff, starts, groupBeyond, true, false, front);
		}

		/** This one, turning its hindquarters to the threat to strike. */
		public Defend hindFirst() {
			return new Defend(name, strike, speed, hurtTicks, beyond, bluff, starts, groupBeyond, false, true);
		}

		/** Whether its group is near or not. */
		public Defend(String name, String strike, float speed, int hurtTicks, double beyond, double bluff,
				ThreatStart starts) {
			this(name, strike, speed, hurtTicks, beyond, bluff, starts, Double.POSITIVE_INFINITY);
		}

		/** Charges after a threat stayed {@code staysTicks} past a finished warning, or after a hit. */
		public Defend(String name, String strike, float speed, int staysTicks, int hurtTicks, double beyond,
				double bluff) {
			this(name, strike, speed, hurtTicks, beyond, bluff, ThreatStart.any(
					ThreatStart.all(ThreatStart.stays(staysTicks)), ThreatStart.all(ThreatStart.hurt(hurtTicks))));
		}

		public Defend(String name, String strike, float speed, int staysTicks, int hurtTicks, double beyond) {
			this(name, strike, speed, staysTicks, hurtTicks, beyond, 0);
		}
	}

	/**
	 * A flight ({@link GroundFlee}); {@code sendsAlarm} as it starts one of its own. With a {@code groupState}
	 * ({@code starts.group_state}) it also flees when a member of its group within {@code sight} blocks shows that state
	 * ({@link HerdEscape}, #381). {@code starts}: when its own threats and hits start it; {@code run} only has the
	 * furthest distance and the longest time after a hit any of them reaches. {@code first}: an action it plays to its
	 * end before it runs, as the saiga's leap; not when it joins its group's flight.
	 * With a {@code refuge} it runs there and hides ({@link GroundRefuge}).
	 */
	public record Flee(GroundFlee.Plan run, boolean sendsAlarm, @Nullable String groupState, double sight,
			ThreatStart starts, @Nullable String first, GroundRefuge.@Nullable Plan refuge) {
		public Flee(GroundFlee.Plan run, boolean sendsAlarm, @Nullable String groupState, double sight,
				ThreatStart starts, @Nullable String first) {
			this(run, sendsAlarm, groupState, sight, starts, first, null);
		}

		public Flee(GroundFlee.Plan run, boolean sendsAlarm, @Nullable String groupState, double sight,
				ThreatStart starts) {
			this(run, sendsAlarm, groupState, sight, starts, null);
		}

		/** A flight from any threat within its distance, any hit, and with its group. */
		public Flee(GroundFlee.Plan run, boolean sendsAlarm, @Nullable String groupState, double sight) {
			this(run, sendsAlarm, groupState, sight, ThreatStart.any(ThreatStart.all(ThreatStart.within(run.threatWithin())),
					ThreatStart.all(ThreatStart.hurt(run.hurtTicks()))));
		}

		/** A flight only its own threats and hits start. */
		public Flee(GroundFlee.Plan run, boolean sendsAlarm) {
			this(run, sendsAlarm, null, 0);
		}

		/** The same flight, to this refuge. */
		public Flee to(GroundRefuge.Plan refuge) {
			return new Flee(run, sendsAlarm, groupState, sight, starts, first, refuge);
		}
	}
	/** Stays where it is in {@code clip}, as an armadillo in its ball, until no threat was sensed for {@code goneTicks}. */
	public record Hide(String name, String clip, int goneTicks, ThreatStart starts) {}
	/**
	 * {@code alert} is null in a plan that watches for nothing: then only its other responses run, and between a warning
	 * and its {@code defend} it goes on facing the threat, as a swimmer does ({@link SwimThreats}).
	 *
	 * {@code bolt}: a second flight, faster or with an action before it, that runs instead of {@code flee} when its own
	 * starts hold. {@code hide} comes before every other response: its plan says itself where it would rather run.
	 */
	public record Threats(@Nullable Alert alert, @Nullable Warn warn, @Nullable Defend defend, @Nullable Flee flee,
			@Nullable Flee bolt, @Nullable Hide hide) {
		public Threats(@Nullable Alert alert, @Nullable Warn warn, @Nullable Defend defend, @Nullable Flee flee,
				@Nullable Flee bolt) {
			this(alert, warn, defend, flee, bolt, null);
		}

		public Threats(@Nullable Alert alert, @Nullable Warn warn, @Nullable Defend defend, @Nullable Flee flee) {
			this(alert, warn, defend, flee, null);
		}

		/** Blocks its warning or its charge reaches, 0 with neither. */
		public double reach() {
			return Math.max(warn == null ? 0 : warn.within, defend == null ? 0 : defend.beyond);
		}

		/** Ticks it watches a threat that comes no nearer: its alert's {@code threat_gone}, without one 10 s. */
		int watches() {
			return alert != null ? alert.goneTicks : 200;
		}

		/** Blocks within which it senses a threat: its alert's, else the furthest any of its responses reaches. */
		public double senses() {
			if (alert != null) {
				return alert.within;
			}
			double furthest = reach();
			for (Flee flight : new Flee[]{flee, bolt}) {
				furthest = Math.max(furthest, flight == null ? 0 : flight.starts.within());
			}
			return Math.max(furthest, hide == null ? 0 : hide.starts.within());
		}
	}
	/** {@code GUARD}: it holds between the threat and its young, where without them it would flee. */
	public enum Response { ALERT, WARN, DEFEND, FLEE, HIDE, GUARD }

	/** The feed for this hunger while the season is unknown, so none that waits for one. */
	public @Nullable Feed feedFor(double hunger, Phase now, Predicate<Feed> here) {
		return feedFor(hunger, now, null, here);
	}

	/**
	 * The feed for this hunger: of those whose threshold it passes, whose time of day and season it is and whose source
	 * may be eaten {@code here}, the one with the highest threshold, the first in plan order among equals (#375). Null when
	 * none qualifies.
	 */
	public @Nullable Feed feedFor(double hunger, Phase now, @Nullable Season season, Predicate<Feed> here) {
		Feed best = null;
		for (Feed feed : feeds) {
			if (hunger > feed.hungerAbove && feed.when.open(now) && feed.season.open(season)
					&& (best == null || feed.hungerAbove > best.hungerAbove)
					&& here.test(feed)) {
				best = feed;
			}
		}
		return best;
	}

	/** The choice of an animal that stands where it may rest, in the middle of the day or of the night. */
	public @Nullable Action choose(double hunger, double tired, boolean night, boolean food, boolean pastimeDue) {
		return choose(hunger, tired, night, food, true, pastimeDue);
	}

	/** The choice where every feed's source may be eaten, or none, in the middle of the day or of the night. */
	public @Nullable Action choose(double hunger, double tired, boolean night, boolean food, boolean restPlace,
			boolean pastimeDue) {
		return choose(hunger, tired, night ? Phase.NIGHT : Phase.DAY, food, restPlace, pastimeDue);
	}

	/** The choice where every feed's source may be eaten, or none. */
	public @Nullable Action choose(double hunger, double tired, Phase now, boolean food, boolean restPlace,
			boolean pastimeDue) {
		return choose(hunger, tired, now, feedFor(hunger, now, feed -> food && feed.minutes == 0), restPlace, pastimeDue);
	}

	/**
	 * Score only eligible drives. Once feeding or resting, finish the bout before scoring again. While the plan's sleep
	 * time lasts, a wanted rest comes before any hunger (the owner on #385); otherwise the stronger drive wins.
	 *
	 * @param now       the time of day ({@link GroundTime#phase})
	 * @param feed      the one it is hungry for here and now ({@link #feedFor}), null with none
	 * @param restPlace it stands where its rest needs it to ({@link GroundRestPlace})
	 */
	public @Nullable Action choose(double hunger, double tired, Phase now, @Nullable Feed feed, boolean restPlace,
			boolean pastimeDue) {
		return choose(hunger, tired, now, feed, false, restPlace, pastimeDue);
	}

	/**
	 * As above, with its {@link #carrion} feed as one more feed after those in plan order: it takes a carcass when
	 * {@code carrion} (its {@link PredatorFeed} chose one, so its hunger and time of day passed) and its threshold is
	 * higher than {@code feed}'s, or there is no such feed (#450).
	 */
	public @Nullable Action choose(double hunger, double tired, Phase now, @Nullable Feed feed, boolean carrion,
			boolean restPlace, boolean pastimeDue) {
		return choose(hunger, tired, now, feed, carrion, restPlace, pastimeDue ? pastime : null);
	}

	/** As above, with the pastime it would start if nothing more urgent comes first, null for none. */
	public @Nullable Action choose(double hunger, double tired, Phase now, @Nullable Feed feed, boolean carrion,
			boolean restPlace, @Nullable Pastime pastime) {
		Carrion scavenge = this.carrion;
		Action eat = scavenge != null && carrion && (feed == null || scavenge.feed().hungerAbove() > feed.hungerAbove)
				? scavenge.action : feed == null ? null : feed.action;
		if (restPlace && wantsRest(tired, now) && (eat == null || rest.scheduled(now) || tired >= hunger)) {
			return rest.action;
		}
		if (eat != null) {
			return eat;
		}
		return pastime == null ? null : pastime.action;
	}

	/** It would rest now, wherever it stands. */
	boolean wantsRest(double tired, Phase now) {
		return rest.wanted(tired, now);
	}

	/** It wants to rest more than to eat: its sleep time comes before any hunger, else the stronger drive wins. */
	boolean restsFirst(double hunger, double tired, Phase now) {
		return wantsRest(tired, now) && (rest.scheduled(now) || tired >= hunger);
	}

	/** Its wander's time of day: outside it the animal stands where it is between other choices. */
	public boolean wanders(Phase now) {
		return wander.when.open(now);
	}

	/** The response in a plan that tests only distance, hits and staying; see {@link #respond(Facts, int, boolean, boolean)}. */
	public @Nullable Response respond(double distance, int sinceSensed, int sinceHurt, boolean alarm, boolean warned,
			int stayed, boolean alerted) {
		return respond(new Facts(distance, sinceHurt, warned, stayed), sinceSensed, alarm, alerted);
	}

	/**
	 * The response to a threat; null when there is nothing to answer. Between a flee and a warn or defend whose starts
	 * both hold, the more specific one runs, and on a tie the flee (the owner on #385). One that would stand its ground
	 * for its young if the threat came nearer does not flee before that and leave them.
	 *
	 * @param sinceSensed ticks since a threat or an alarm was last sensed
	 * @param alarm       a neighbour's alarm was just heard
	 * @param alerted     already responding, so the alert lasts until the threat is gone
	 */
	public @Nullable Response respond(Facts facts, int sinceSensed, boolean alarm, boolean alerted) {
		if (threats == null) {
			return null;
		}
		if (threats.hide != null && threats.hide.starts.strength(facts) > 0) {
			return Response.HIDE;
		}
		Flee flight = flight(facts);
		if (flight != null && flight.starts.strength(facts) >= stands(facts)) {
			return guards(facts) ? Response.GUARD : Response.FLEE;
		}
		if (defends(facts) > 0) {
			return Response.DEFEND;
		}
		if (facts.mayStand() && !facts.warned() && threats.warn != null && threats.warn.starts.strength(facts) > 0) {
			return Response.WARN;
		}
		Alert alert = threats.alert;
		if (alert == null) {
			// Without an alert it stays on what it has answered while that is in reach of its warning or charge.
			return facts.warned() && threats.defend != null
					|| alerted && facts.mayStand() && facts.distance() <= threats.reach() ? Response.ALERT : null;
		}
		if (facts.distance() <= alert.within || alarm && (alert.hearsAlarm || alert.noise != Noise.IGNORED) || alerted && sinceSensed < alert.goneTicks) {
			return Response.ALERT;
		}
		return null;
	}

	/** Its flight whose starts hold now, of two the bolt; null with none. */
	public @Nullable Flee flight(Facts facts) {
		if (threats.bolt != null && threats.bolt.starts.strength(facts) > 0) {
			return threats.bolt;
		}
		return threats.flee != null && threats.flee.starts.strength(facts) > 0 ? threats.flee : null;
	}

	/**
	 * How specific its reason to stand its ground is, 0 with none. A warning it has given still counts where a defend
	 * may follow: the animal waits there to see whether the threat stays.
	 */
	public int stands(Facts facts) {
		int warns = facts.mayStand() && threats.warn != null && (!facts.warned() || threats.defend != null)
				? threats.warn.starts.strength(facts) : 0;
		return Math.max(defends(facts), warns);
	}

	/** Whether it would warn or defend rather than flee once the threat came as near as its plan says for one with young. */
	private boolean guards(Facts facts) {
		double near = Math.max(threats.warn == null ? 0 : threats.warn.starts.withinForYoung(),
				threats.defend == null ? 0 : threats.defend.starts.withinForYoung());
		if (!facts.withYoung() || near == 0) {
			return false;
		}
		Facts nearer = facts.at(Math.min(facts.distance(), near));
		Flee flight = flight(nearer);
		return stands(nearer) > (flight == null ? 0 : flight.starts.strength(nearer));
	}

	private int defends(Facts facts) {
		return facts.mayStand() && threats.defend != null && facts.distance() <= threats.defend.beyond
				&& (threats.defend.groupBeyond == Double.POSITIVE_INFINITY || facts.member() <= threats.defend.groupBeyond)
				? threats.defend.starts.strength(facts) : 0;
	}
}
