package brutalvanilla.kit;

import brutalvanilla.kit.PredatorFeed.Carcass;
import brutalvanilla.kit.PredatorFeed.Decision;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import org.jspecify.annotations.Nullable;

/**
 * Carries out a {@link PredatorFeed} decision over time (#475): goes to the chosen carcass, eats it only within
 * {@link PredatorFeed#AT_FOOD}, and lowers hunger while it eats. It never looks at the world: each tick the caller says
 * where the animal is, its hunger and the carcasses it senses, and moves it towards {@link Step#target} at its feed's
 * gait while the step is {@link Phase#GOING}.
 *
 * <p>The carcass it goes for is followed by its id; when that one is no longer sensed the feed ends, keeping the hunger
 * eaten off so far. Which entities are carcasses, whose kill each is and the walk itself are the caller's (#478, #385).
 */
public final class PredatorFeedDriver {
	/**
	 * A carcass as the caller senses it: a stable id (such as the entity id), its position, the zone it lies in, whether it
	 * is this animal's own kill, whether its hunter is still at it and whether the {@code food} signal brings it there.
	 */
	public record Seen(int id, double x, double y, double z, String zone, boolean own, boolean hunterAtIt,
			boolean called) {
		public Seen(int id, double x, double y, double z, String zone, boolean own, boolean hunterAtIt) {
			this(id, x, y, z, zone, own, hunterAtIt, false);
		}
	}

	public enum Phase { IDLE, GOING, EATING }

	/**
	 * What to do this tick: the phase, its behaviour, the carcass to go to or eat at (null when idle), the hunger to keep
	 * and {@code reason} for the review.
	 */
	public record Step(Phase phase, @Nullable String behaviour, @Nullable Seen target, double hunger, String reason) {}

	private final PredatorFeed choice;
	private final ToIntFunction<String> holdFor;
	private Phase phase = Phase.IDLE;
	private @Nullable String behaviour;
	private int targetId;
	private double startHunger;
	private int held;
	private int hold;

	/** {@code holdFor}: ticks one bout of a behaviour lasts, from its plan action's hold. */
	public PredatorFeedDriver(PredatorFeed choice, ToIntFunction<String> holdFor) {
		this.choice = choice;
		this.holdFor = holdFor;
	}

	public Phase phase() {
		return phase;
	}

	/** Whether it goes for or eats this carcass. */
	boolean follows(int id) {
		return phase != Phase.IDLE && targetId == id;
	}

	/** Ticks its meal still takes, 0 while it does not eat. */
	int ticksLeft() {
		return phase == Phase.EATING ? hold - held : 0;
	}

	/** Breaks off the feed (a threat, a rest); the hunger already eaten off stays with the caller. */
	public void stop() {
		phase = Phase.IDLE;
		behaviour = null;
	}

	public Step tick(double x, double y, double z, double hunger, List<Seen> sensed) {
		return tick(x, y, z, hunger, sensed, PredatorFeed.AT_FOOD);
	}

	/** @param atFood blocks from the food within which it eats, which may differ from tick to tick */
	Step tick(double x, double y, double z, double hunger, List<Seen> sensed, double atFood) {
		if (phase == Phase.IDLE) {
			return start(x, y, z, hunger, sensed, atFood);
		}
		Seen target = sensed.stream().filter(s -> s.id() == targetId).findFirst().orElse(null);
		if (target == null) {
			stop();
			return new Step(Phase.IDLE, null, null, hunger, "carcass gone");
		}
		if (phase == Phase.GOING) {
			return approach(target, x, y, z, hunger, atFood);
		}
		if (distance(target, x, y, z) > atFood) {
			// Pushed off the food: walk back; the next bout starts from the hunger it kept.
			phase = Phase.GOING;
			return new Step(Phase.GOING, behaviour, target, hunger, "pushed off the carcass, going back");
		}
		held++;
		if (held >= hold) {
			String done = behaviour;
			stop();
			return new Step(Phase.IDLE, done, null, 0, "finished eating");
		}
		return new Step(Phase.EATING, behaviour, target, PredatorFeed.hungerWhileEating(startHunger, held, hold),
				"eating");
	}

	private Step start(double x, double y, double z, double hunger, List<Seen> sensed, double atFood) {
		var carcasses = new ArrayList<Carcass>(sensed.size());
		for (Seen s : sensed) {
			carcasses.add(new Carcass(distance(s, x, y, z), s.zone(), s.own(), s.hunterAtIt(), s.called()));
		}
		Decision decision = choice.decide(hunger, carcasses, atFood);
		if (decision.kind() == null) {
			return new Step(Phase.IDLE, null, null, hunger, decision.reason());
		}
		// decide returns one of the carcasses passed in, so its index names the one sensed.
		int index = 0;
		while (carcasses.get(index) != decision.target()) {
			index++;
		}
		phase = Phase.GOING;
		behaviour = decision.behaviour();
		targetId = sensed.get(index).id();
		return approach(sensed.get(index), x, y, z, hunger, atFood);
	}

	private Step approach(Seen target, double x, double y, double z, double hunger, double atFood) {
		if (distance(target, x, y, z) > atFood) {
			return new Step(Phase.GOING, behaviour, target, hunger, "going to the carcass");
		}
		phase = Phase.EATING;
		startHunger = hunger;
		held = 0;
		hold = holdFor.applyAsInt(behaviour);
		if (hold <= 0) {
			throw new IllegalArgumentException(behaviour + ".hold: expected ticks > 0, got " + hold);
		}
		return new Step(Phase.EATING, behaviour, target, hunger, "at the carcass");
	}

	private static double distance(Seen s, double x, double y, double z) {
		double dx = s.x() - x, dy = s.y() - y, dz = s.z() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
