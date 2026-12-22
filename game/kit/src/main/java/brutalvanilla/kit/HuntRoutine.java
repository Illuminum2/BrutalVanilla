package brutalvanilla.kit;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * a place, and coming back to it. Not here: roles in a group, its signals, digging prey out, giving way
 * at the kill, and the food web's appeal (a well defended prey is hunted like any other).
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
	 * @param group      whether it hunts as a group ({@link GroupHunt}): a pack hunter's, whose archetype runs prey down
	 *                   together
	 */
	public record Hunt(String behaviour, double hungerAbove, double within, @Nullable Double packWithin, String mob,
			Set<String> zones, List<Diet> diet, @Nullable Stalk stalk, Chase chase, String finish,
			boolean finishOnTheRun, Duration time, boolean group) {
		public Hunt(String behaviour, double hungerAbove, double within, @Nullable Double packWithin, String mob,
				Set<String> zones, List<Diet> diet, @Nullable Stalk stalk, Chase chase, String finish,
				boolean finishOnTheRun, Duration time) {
			this(behaviour, hungerAbove, within, packWithin, mob, zones, diet, stalk, chase, finish, finishOnTheRun, time,
					false);
		}
	}

	/** Its approach unseen, and the clip it strikes with from {@code strikeWithin} blocks. */
	public record Stalk(Gait approach, String strike, double strikeWithin, boolean endsSpotted) {
		/** One whose plan does not end by {@code spotted}. */
		public Stalk(Gait approach, String strike, double strikeWithin) {
			this(approach, strike, strikeWithin, false);
		}
	}

	/** Provisional: the share of its threats' range within which an animal sees one that stalks it (#385). */
	private static final double STALK_SEEN = 1.0 / 3;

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
	 */
	public record Profile(String mob, @Nullable String archetype, double mass, Set<String> kinds, Set<String> defences,
			float speed, Set<String> refuges) {}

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

	/** The prey to start on: of what its diet allows within its reach, what it prefers, then the nearest. */
	public Decision choose(Now now) {
		if (!(now.hunger() > hunt.hungerAbove())) {
			return new Decision(null, "not hungry enough to hunt");
		}
		if (hunt.packWithin() != null && now.member() > hunt.packWithin()) {
			return new Decision(null, "its pack is not within " + hunt.packWithin() + " blocks");
		}
		var near = now.sensed().stream().filter(p -> p.distance() <= hunt.within())
				.sorted(Comparator.comparingDouble(Prey::distance)).toList();
		var best = near.stream().filter(p -> refuses(p) == null)
				.min(Comparator.comparing((Prey p) -> !prefers(p)).thenComparingDouble(Prey::distance));
		if (best.isPresent()) {
			return new Decision(best.get(), "hungry, " + best.get().profile().mob() + " in reach");
		}
		return new Decision(null, near.isEmpty() ? "no prey within " + hunt.within() + " blocks"
				: "leaves the " + refuses(near.getFirst()));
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
			return "of " + profile.mass() + " kg, outside " + diet.least() + " to " + diet.most();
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
			if (!hunt.zones().containsAll(profile.refuges())) {
				need *= 1.5;
			}
		}
		return speed >= need * profile.speed() ? null : "too fast for it";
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
			if (hunt.stalk().endsSpotted() && now.spottedBy() != null) {
				return new Next(Phase.GIVEN_UP, "spotted by the " + now.spottedBy());
			}
			boolean close = now.inReach() || now.distance() <= hunt.stalk().strikeWithin();
			return close ? new Next(Phase.POUNCE, "close enough to strike") : new Next(Phase.STALK, null);
		}
		if (now.inReach()) {
			return new Next(Phase.FINISH, "prey in reach");
		}
		return now.phase() == Phase.CHASE ? new Next(Phase.CHASE, null) : new Next(Phase.CHASE, "prey out of reach");
	}
}
