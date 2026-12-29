package brutalvanilla.kit;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * What one ground hunter hunts, and how its hunt goes on, to eat its own kill (#450). Compiled once per species by
 * {@code tools/hunt_plan.py}. It never looks at the world: the caller senses the prey and reports the hunt's progress;
 * {@link HuntDriver} does both for an animal in the world.
 *
 * <p>An ambush stalks to within its {@code strike_within}, plays its strike, runs after prey that is out of reach then
 * and finishes it. A pursuit starts with the run. A hunt ends with the kill, or is given up.
 *
 * <p>A group's choice of prey is {@link GroupHunt}'s. What it does with its kill is {@link KillCarry}'s: carrying it to
 * a place, and coming back to it. Not here: roles in a group, its signals, digging prey out and giving way
 * at the kill.
 *
 * <p>The food web's appeal decides only where a hunt starts ({@link #choose}): prey of a lower grade is hunted only by
 * a hungrier hunter ({@code docs/behaviour/design.md}, step 4).
 *
 * @param eatKill how it eats its kill, null for a hunter that swallows it ({@link WaterHuntDriver} only)
 * @param carry   the plan's {@code carry} behaviour, null with none
 * @param returns the plan's {@code returns} of its {@code eat_kill}: how many times it comes back to eat again
 * @param noisy   its chase is heard around it (its hunt {@code sends = "noise"})
 */
public record HuntRoutine(Hunt hunt, Action eatKill, @Nullable Carry carry, int returns, boolean noisy) {
	public HuntRoutine(Hunt hunt, Action eatKill, @Nullable Carry carry, int returns) {
		this(hunt, eatKill, carry, returns, false);
	}

	public HuntRoutine(Hunt hunt, Action eatKill) {
		this(hunt, eatKill, null, 0);
	}

	/** The same with its chase heard around it. */
	public HuntRoutine heard() {
		return new HuntRoutine(hunt, eatKill, carry, returns, true);
	}

	/** The same for this hunter in the form it has now: until it grows up it hunts {@link #forYoung as a young one}. */
	HuntRoutine of(AnimatedMob hunter) {
		if (hunt.mass() == Double.POSITIVE_INFINITY) {
			return this;
		}
		double own = GroundRoutine.ownMass(hunter, hunt.mass());
		return hunter.isYoung() ? forYoung(own) : weighs(own);
	}

	/**
	 * The same for a young one of this mass in kg. Its diet takes prey as much lighter as it is lighter than a grown one,
	 * and none heavier than itself: it lives off what its parents kill, and alone off small prey.
	 */
	public HuntRoutine forYoung(double kg) {
		double share = kg / hunt.mass();
		return with(hunt.diet().stream().map(d -> new Diet(d.least() * share, Math.min(d.most() * share, kg), d.where(),
				d.how(), d.never(), d.prefers(), d.ownSpecies())).toList(), kg);
	}

	/** The same for a hunter of this mass in kg: prey heavier than it is less appealing. */
	public HuntRoutine weighs(double kg) {
		return with(hunt.diet(), kg);
	}

	private HuntRoutine with(List<Diet> diet, double kg) {
		Hunt h = hunt;
		return new HuntRoutine(new Hunt(h.behaviour(), h.hungerAbove(), h.within(), h.packWithin(), h.mob(), h.zones(),
				diet, h.stalk(), h.chase(), h.finish(), h.finishOnTheRun(), h.time(), h.group(), kg), eatKill, carry,
				returns, noisy);
	}

	/**
	 * Its {@code carry} ({@code not at_place} its {@code to}): after the kill it walks to the nearest {@code to} in its hunt's reach in this gait and eats there.
	 *
	 * @param threatWithin its {@code threat_within}, null when a threat is no condition
	 */
	public record Carry(String behaviour, Gait gait, GroundRestPlace to, @Nullable Double threatWithin) {}

	/**
	 * A hunting behaviour.
	 *
	 * @param within     blocks within which it starts on prey
	 * @param packWithin blocks within which a member of its group must be to start, null when it hunts alone too
	 * @param mob        its own species, which it takes only by a diet's {@code own_species}
	 * @param zones      the zones it moves in: a refuge it can follow prey into is none
	 * @param stalk      its approach and strike, null for a pursuit
	 * @param finish     the clip that kills, by its {@code hit} mark
	 * @param finishOnTheRun whether it runs on in its chase's gait while it finishes
	 * @param time       how long a hunt may take
	 * @param group      whether it hunts as a group ({@link GroupHunt}), as its plan's {@code together} says
	 * @param mass       its own mass in kg ({@link #weighs}); infinite where no prey counts as heavier
	 */
	public record Hunt(String behaviour, double hungerAbove, double within, @Nullable Double packWithin, String mob,
			Set<String> zones, List<Diet> diet, @Nullable Stalk stalk, Chase chase, String finish,
			boolean finishOnTheRun, Duration time, boolean group, double mass) {
		public Hunt(String behaviour, double hungerAbove, double within, @Nullable Double packWithin, String mob,
				Set<String> zones, List<Diet> diet, @Nullable Stalk stalk, Chase chase, String finish,
				boolean finishOnTheRun, Duration time, boolean group) {
			this(behaviour, hungerAbove, within, packWithin, mob, zones, diet, stalk, chase, finish, finishOnTheRun, time,
					group, Double.POSITIVE_INFINITY);
		}

		public Hunt(String behaviour, double hungerAbove, double within, @Nullable Double packWithin, String mob,
				Set<String> zones, List<Diet> diet, @Nullable Stalk stalk, Chase chase, String finish,
				boolean finishOnTheRun, Duration time) {
			this(behaviour, hungerAbove, within, packWithin, mob, zones, diet, stalk, chase, finish, finishOnTheRun, time,
					false);
		}
	}

	/**
	 * Its approach, and the clip it strikes with from {@code strikeWithin} blocks.
	 *
	 * @param approach how it creeps in the open
	 * @param unseen   how it goes while its prey cannot see it
	 */
	public record Stalk(Gait approach, String strike, double strikeWithin, boolean endsSpotted, Gait unseen) {
		/** One that creeps all the way. */
		public Stalk(Gait approach, String strike, double strikeWithin, boolean endsSpotted) {
			this(approach, strike, strikeWithin, endsSpotted, approach);
		}

		/** One whose plan does not end by {@code spotted}. */
		public Stalk(Gait approach, String strike, double strikeWithin) {
			this(approach, strike, strikeWithin, false);
		}
	}

	/** Provisional: the share of its threats' range within which an animal sees one that stalks it (#385). */
	private static final double STALK_SEEN = 1.0 / 3;
	/** Provisional: within how many times the distance it strikes from it runs at prey that has spotted it. */
	private static final double RUSHES = 2;
	/** Provisional: how bold prey is that fights back, and the least share of the hunter's mass it then must have. */
	private static final double FIGHTS_BACK = 0.5, HURTS = 1.0 / 3;

	/**
	 * Blocks within which prey that senses a threat at {@code range} sees a hunter that stalks it. With its head down,
	 * eating or asleep, it never does: a stalk strikes from 4 blocks, so else no awake prey was ever caught unseen.
	 */
	public static double stalkSeen(double range, boolean headDown) {
		return headDown ? 0 : range * STALK_SEEN;
	}

	/** Its run after prey, and the blocks it runs in one hunt before it gives up. */
	public record Chase(Gait gait, double max) {}

	/** How it takes prey, with the share of the prey's speed it needs ({@code style/profile.toml}, {@code [how.*]}). */
	public enum How {
		RUSH(0.8), PURSUIT(1), AMBUSH(0.5),
		/** From a wait, at prey within reach: how fast that is does not matter. */
		STRIKE(0),
		/** A dive from the air ({@link StoopDriver}) at prey in the open, however fast it is. */
		STOOP(0);

		final double speed;

		How(double speed) {
			this.speed = speed;
		}
	}

	/** A {@code [[diet]]} entry on animals; {@code where}: the zones it takes them in, with its own top speed there. */
	public record Diet(double least, double most, Map<String, Float> where, How how, List<Selector> never,
			List<Selector> prefers, boolean ownSpecies) {}

	/** A diet's selector: {@code key} is {@code mob}, {@code kind}, {@code defence} or {@code archetype}. */
	public record Selector(String key, String value) {
		boolean matches(Profile prey) {
			return switch (key) {
				case "mob" -> prey.mob().equals(value);
				case "kind" -> prey.kinds().contains(value);
				case "defence" -> prey.defences().contains(value);
				case "archetype" -> value.equals(prey.archetype());
				default -> throw new IllegalArgumentException("unknown diet selector " + key);
			};
		}
	}

	/**
	 * What a diet asks of an animal: its plan's profile in the form it has ({@code hunt_plan.prey_profiles}).
	 *
	 * @param speed   its top speed on the ground
	 * @param refuges the zones it lives in where a hunter may not follow
	 * @param appeal  what its defences and group leave of its appeal to any hunter, 1 for none
	 *                ({@code behaviour_check.own_appeal})
	 * @param escapes the zones of its short escapes ({@code escape}), such as a chicken's flapping hop
	 * @param bold    0 to 1, how near a threat may come before it gives way
	 * @param places  the zones of the marked places it lives at or goes to: no other place is one to it
	 */
	public record Profile(String mob, @Nullable String archetype, double mass, Set<String> kinds, Set<String> defences,
			float speed, Set<String> refuges, double appeal, Set<String> escapes, double bold,
			Set<String> places) {
		/** One that is not bold. */
		public Profile(String mob, @Nullable String archetype, double mass, Set<String> kinds, Set<String> defences,
				float speed, Set<String> refuges, double appeal, Set<String> escapes) {
			this(mob, archetype, mass, kinds, defences, speed, refuges, appeal, escapes, 0, refuges);
		}

		/** One that nothing makes less appealing. */
		public Profile(String mob, @Nullable String archetype, double mass, Set<String> kinds, Set<String> defences,
				float speed, Set<String> refuges) {
			this(mob, archetype, mass, kinds, defences, speed, refuges, 1, Set.of());
		}

		/**
		 * Whether a warning of the other's drives this one off ({@code give_way_or_answer}, style/signals.toml): not the
		 * heavier one, nor one at least as bold with a defence besides its group.
		 */
		public boolean givesWayTo(Profile other) {
			return mass <= other.mass && (bold < other.bold || defences.stream().allMatch("group"::equals));
		}

		/**
		 * Whether a hunter of this mass must not meet it face to face: it is bold, armed with more than its group, and big
		 * enough to hurt it.
		 */
		public boolean fightsBack(double hunter) {
			return bold >= FIGHTS_BACK && mass >= HURTS * hunter && !defences.stream().allMatch("group"::equals);
		}
	}

	/** The food web's grades of appeal, best first ({@code behaviour_check.GRADES}). */
	public enum Grade {
		YES("yes"), LOW("low"), HUNGRY_ONLY("hungry only");

		public final String word;

		Grade(String word) {
			this.word = word;
		}

		/** The hunger above which a hunter starts on prey of this grade: the gap from its own to full, in thirds. */
		public double hungerAbove(double hunts) {
			return hunts + ordinal() * (1 - hunts) / values().length;
		}
	}

	/** An animal it senses: a stable id (such as the entity id), the zone it is in and the blocks to it. */
	public record Prey(int id, Profile profile, String zone, double distance) {}

	/** {@code member}: blocks to the nearest member of its group, infinite with none. */
	public record Now(double hunger, double member, List<Prey> sensed) {}

	/** The prey to hunt, null for none; {@code reason} for the review either way. */
	public record Decision(@Nullable Prey prey, String reason) {}

	public enum Phase { STALK, POUNCE, CHASE, FINISH, KILLED, GIVEN_UP }

	/**
	 * A hunt under way.
	 *
	 * @param alive   whether its prey still lives
	 * @param killed  whether its own strike killed it
	 * @param blocked whether no path leads to it
	 * @param refused why its diet no longer allows it ({@link #refuses}), null while it does
	 * @param inReach whether its finish would land now
	 * @param playing whether its strike's or finish's clip still plays
	 * @param chased  blocks it ran after it
	 * @param ticks   since the hunt began, of {@code limit}
	 * @param spottedBy the prey's name once it has spotted the hunter, null while it has not
	 */
	public record Progress(Phase phase, boolean alive, boolean killed, boolean blocked, @Nullable String refused,
			double distance, boolean inReach, boolean playing, double chased, int ticks, int limit,
			@Nullable String spottedBy) {
		/** One whose prey has not spotted it, or cannot. */
		public Progress(Phase phase, boolean alive, boolean killed, boolean blocked, @Nullable String refused,
				double distance, boolean inReach, boolean playing, double chased, int ticks, int limit) {
			this(phase, alive, killed, blocked, refused, distance, inReach, playing, chased, ticks, limit, null);
		}
	}

	/** The phase to be in now, with why it changed; null while it does not. */
	public record Next(Phase phase, @Nullable String reason) {}

	/**
	 * The prey to start on: of what its diet allows within its reach and it is hungry enough for ({@link #grade}), what
	 * it prefers, then the better grade, then the nearest.
	 */
	public Decision choose(Now now) {
		if (!(now.hunger() > hunt.hungerAbove())) {
			return new Decision(null, "not hungry enough to hunt");
		}
		if (hunt.packWithin() != null && now.member() > hunt.packWithin()) {
			return new Decision(null, "its pack is not within " + hunt.packWithin() + " blocks");
		}
		var near = now.sensed().stream().filter(p -> p.distance() <= hunt.within())
				.sorted(Comparator.comparingDouble(Prey::distance)).toList();
		var allowed = near.stream().filter(p -> refuses(p) == null).toList();
		var best = allowed.stream().filter(p -> now.hunger() > grade(p).hungerAbove(hunt.hungerAbove()))
				.min(Comparator.comparing((Prey p) -> !prefers(p)).thenComparing(this::grade)
						.thenComparingDouble(Prey::distance));
		if (best.isPresent()) {
			return new Decision(best.get(), "hungry, " + best.get().profile().mob() + " in reach");
		}
		if (!allowed.isEmpty()) {
			Prey first = allowed.getFirst();
			return new Decision(null, "not hungry enough for the " + first.profile().mob() + " (appeal "
					+ grade(first).word + ")");
		}
		// Those of its own species are its company, not prey it leaves.
		return new Decision(null, near.stream().filter(p -> !p.profile().mob().equals(hunt.mob())).findFirst()
				.map(p -> "leaves the " + refuses(p)).orElse("no prey within " + hunt.within() + " blocks"));
	}

	/**
	 * How appealing this prey is to it, by the best of the diets that allow it: the food web's rule
	 * ({@code tools/behaviour_check.py}, {@code take} and {@code grade}). Its defences and group, half for prey heavier
	 * than the hunter, half again for a preferred one up to 1; a short escape costs a chase one grade.
	 */
	public Grade grade(Prey prey) {
		Profile profile = prey.profile();
		Grade best = Grade.HUNGRY_ONLY;
		for (Diet diet : hunt.diet()) {
			if (refuses(diet, prey) != null) {
				continue;
			}
			double appeal = profile.appeal() * (profile.mass() > hunt.mass() ? 0.5 : 1);
			if (diet.prefers().stream().anyMatch(s -> s.matches(profile))) {
				appeal = Math.min(1, appeal * 1.5);
			}
			int i = appeal >= 0.4 ? 0 : appeal >= 0.15 ? 1 : 2;
			boolean chased = diet.how() == How.RUSH || diet.how() == How.PURSUIT;
			if (chased && !hunt.zones().containsAll(profile.escapes())) {
				i++;
			}
			Grade grade = Grade.values()[Math.min(i, Grade.values().length - 1)];
			best = grade.compareTo(best) < 0 ? grade : best;
		}
		return best;
	}

	/** The zones in which it takes any prey at all. */
	Set<String> takesIn() {
		return hunt.diet().stream().flatMap(diet -> diet.where().keySet().stream()).collect(Collectors.toSet());
	}

	/** Why its diet does not allow this prey where it is, null when it does. */
	public @Nullable String refuses(Prey prey) {
		String why = null;
		for (Diet diet : hunt.diet()) {
			String no = refuses(diet, prey);
			if (no == null) {
				return null;
			}
			why = why == null ? no : why;
		}
		return prey.profile().mob() + " " + why;
	}

	/** The food web's rule ({@code tools/behaviour_check.py}, {@code take} and {@code catches}) but for its appeal. */
	private @Nullable String refuses(Diet diet, Prey prey) {
		Profile profile = prey.profile();
		if (profile.mob().equals(hunt.mob()) && !diet.ownSpecies()) {
			return "of its own species";
		}
		if (profile.mass() < diet.least() || profile.mass() > diet.most()) {
			return "of " + profile.mass() + " kg, outside "
					+ String.format(Locale.ROOT, "%.1f to %.1f", diet.least(), diet.most());
		}
		if (diet.never().stream().anyMatch(s -> s.matches(profile))) {
			return "its diet never takes";
		}
		Float speed = diet.where().get(prey.zone());
		if (speed == null) {
			return "in " + prey.zone();
		}
		double need = diet.how().speed;
		if (diet.how() != How.AMBUSH && diet.how() != How.STRIKE && diet.how() != How.STOOP) {
			// A flier takes off from a hunter that runs it down; one near its burrow must be caught well before it.
			if (profile.refuges().contains("air") && !hunt.zones().contains("air")) {
				return "that would fly off";
			}
			// Steep rock is walked: there the ground itself decides who gets away.
			if (profile.refuges().stream().anyMatch(zone -> !zone.equals("cliff") && !hunt.zones().contains(zone))) {
				need *= 1.5;
			}
		}
		return speed >= need * profile.speed() ? null : "too fast for it";
	}

	/** Whether it takes prey from an ambush, so that it may lie in wait at an edge. */
	boolean ambushes() {
		return hunt.diet().stream().anyMatch(d -> d.how() == How.AMBUSH);
	}

	private boolean prefers(Prey prey) {
		return hunt.diet().stream().anyMatch(d -> refuses(d, prey) == null
				&& d.prefers().stream().anyMatch(s -> s.matches(prey.profile())));
	}

	/** Whether it strikes from where it stands, as a heron in the shallows. */
	boolean waits() {
		return hunt.diet().stream().anyMatch(d -> d.how() == How.STRIKE);
	}

	/** The phase a hunt begins in. */
	public Phase first() {
		return hunt.stalk() == null ? Phase.CHASE : Phase.STALK;
	}

	/** How the hunt goes on. A strike or finish under way plays out, unless its prey is dead or gone. */
	public Next next(Progress now) {
		if (now.killed()) {
			return new Next(Phase.KILLED, "killed its prey");
		}
		if (!now.alive()) {
			return new Next(Phase.GIVEN_UP, "prey gone");
		}
		if (now.playing()) {
			return new Next(now.phase(), null);
		}
		String over = now.refused() != null ? now.refused()
				: now.ticks() >= now.limit() ? "hunted for " + now.limit() / 20 + " s"
				: now.chased() > hunt.chase().max() ? "chased " + hunt.chase().max() + " blocks"
				: now.blocked() ? "no path to its prey" : null;
		if (over != null) {
			return new Next(Phase.GIVEN_UP, over);
		}
		if (now.phase() == Phase.STALK) {
			boolean close = now.inReach() || now.distance() <= hunt.stalk().strikeWithin();
			if (close) {
				return new Next(Phase.POUNCE, "close enough to strike");
			}
			if (now.spottedBy() != null && now.distance() <= RUSHES * hunt.stalk().strikeWithin()) {
				return new Next(Phase.CHASE, "spotted by the " + now.spottedBy() + ": rushes it");
			}
			return hunt.stalk().endsSpotted() && now.spottedBy() != null
					? new Next(Phase.GIVEN_UP, "spotted by the " + now.spottedBy()) : new Next(Phase.STALK, null);
		}
		if (now.inReach()) {
			return new Next(Phase.FINISH, "prey in reach");
		}
		return now.phase() == Phase.CHASE ? new Next(Phase.CHASE, null) : new Next(Phase.CHASE, "prey out of reach");
	}
}
