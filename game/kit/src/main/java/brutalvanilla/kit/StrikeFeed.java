package brutalvanilla.kit;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.jspecify.annotations.Nullable;

/**
 * A {@code wait_and_strike} feed on {@code water_catch} (#450): goes to a spot of the source, holds the wait for the
 * plan's {@code hold}, strikes, plays the {@code finish} if it has one, and hunger falls. One that waits standing in
 * the water ({@code waitZone}) carries the catch out before the finish. It never looks at the world:
 * each tick the caller says where the animal is, its zone, its hunger, how long its action still runs and the spots it
 * senses, moves it towards {@link Step#target} at the plan's speed while the step is {@link Phase#GOING}, and does what
 * {@link Step#cue} says with {@link Step#clip}.
 *
 * <p>Every strike catches: the source says the water and the wait decide the catch, and no plan gives odds.
 *
 * <p>Not here: live prey ({@code hunt}), finding spots, and drawing the catch.
 */
public final class StrikeFeed {
	/**
	 * A compiled feed. {@code startZone}: the zone it must stand in to start, null for any. {@code source}: what it
	 * catches and the zones a spot counts in. {@code gait} and {@code speed}: the way to a spot, null and 0 without an
	 * {@code approach}. {@code strikeWithin}: blocks from the spot at which it waits and strikes. {@code strikeClip}: null
	 * when the strike is the way out of {@code waitClip}. {@code finishClip}: null when it swallows the catch in the strike.
	 * {@code season}: when it starts, which the caller asks. {@code waitZone}: the zone it must stand in to wait and
	 * strike, so it goes on into it from within {@code strikeWithin}; null for any.
	 */
	public record Plan(String behaviour, double hungerAbove, @Nullable String startZone, GroundFood.Source source,
			@Nullable String gait, float speed, double strikeWithin, GroundPlan.Duration hold, String waitClip,
			@Nullable String strikeClip, @Nullable String finishClip, GroundSeason season,
			@Nullable String waitZone) {
		/** A feed in any season. */
		public Plan(String behaviour, double hungerAbove, @Nullable String startZone, GroundFood.Source source,
				@Nullable String gait, float speed, double strikeWithin, GroundPlan.Duration hold, String waitClip,
				@Nullable String strikeClip, @Nullable String finishClip) {
			this(behaviour, hungerAbove, startZone, source, gait, speed, strikeWithin, hold, waitClip, strikeClip,
					finishClip, GroundSeason.ANY, null);
		}

		/** This feed, which starts only in these seasons. */
		public Plan during(GroundSeason season) {
			return new Plan(behaviour, hungerAbove, startZone, source, gait, speed, strikeWithin, hold, waitClip,
					strikeClip, finishClip, season, waitZone);
		}

		/** This feed, which waits and strikes only standing in {@code waitZone}. */
		public Plan in(String waitZone) {
			return new Plan(behaviour, hungerAbove, startZone, source, gait, speed, strikeWithin, hold, waitClip,
					strikeClip, finishClip, season, waitZone);
		}
	}

	/** A spot of a source as the caller senses it: a stable id, the source, its position and its zone. */
	public record Spot(int id, String source, double x, double y, double z, String zone) {}

	public enum Phase { IDLE, GOING, WAITING, STRIKING, CARRYING, FINISHING }

	/** What to do with the clip this tick, as the {@link MobAnimation} call of the same name; given once. */
	public enum Cue { NONE, START, RELEASE, PLAY, HURRY }

	/**
	 * What to do this tick: the phase, the behaviour, the spot (null when idle), the cue with its clip, the hunger to
	 * keep and {@code reason} for the review.
	 */
	public record Step(Phase phase, @Nullable String behaviour, @Nullable Spot target, Cue cue, @Nullable String clip,
			double hunger, String reason) {}

	private final Plan plan;
	private final Random random;
	private Phase phase = Phase.IDLE;
	private @Nullable Spot target;
	private double startHunger;
	private int waited;
	private int hold;
	/** Ticks the finish runs, as first reported; 0 before. */
	private int finishTicks;
	/** Whether the caller has brought the catch to where it is eaten. */
	private boolean ashore;

	public StrikeFeed(Plan plan, Random random) {
		this.plan = plan;
		this.random = random;
	}

	public Phase phase() {
		return phase;
	}

	/** Breaks off the feed (a threat, a rest); the hunger kept stays with the caller, and so does the clip. */
	public void stop() {
		phase = Phase.IDLE;
		target = null;
	}

	/** While {@link Phase#CARRYING}: it is where it eats the catch, on the bank or wherever it got. */
	public void ashore() {
		ashore = true;
	}

	/**
	 * {@code actionTicks}: 0 with no action playing or waiting, else the ticks the one playing runs if released now
	 * ({@code ceil(secondsLeftIfReleased() * 20)}, at least 1).
	 */
	public Step tick(double x, double y, double z, String zone, double hunger, int actionTicks, List<Spot> sensed) {
		return switch (phase) {
			case IDLE -> begin(x, y, z, zone, hunger, sensed);
			case GOING, WAITING -> atSpot(x, y, z, zone, hunger, sensed);
			case STRIKING -> struck(hunger, actionTicks);
			case CARRYING -> ashore ? eat(hunger) : step(Cue.NONE, null, hunger, "carrying the catch to the bank");
			case FINISHING -> finishing(hunger, actionTicks);
		};
	}

	private Step begin(double x, double y, double z, String zone, double hunger, List<Spot> sensed) {
		if (!(hunger > plan.hungerAbove())) {
			return idle(hunger, "not hungry enough to fish");
		}
		if (plan.startZone() != null && !plan.startZone().equals(zone)) {
			return idle(hunger, "fishes only from " + plan.startZone() + ", not from " + zone);
		}
		Spot nearest = sensed.stream().filter(this::counts)
				.min(Comparator.comparingDouble(s -> distance(s, x, y, z))).orElse(null);
		if (nearest == null) {
			return idle(hunger, "no " + plan.source().name() + " spot sensed");
		}
		if (plan.speed() <= 0 && distance(nearest, x, y, z) > plan.strikeWithin()) {
			return idle(hunger, "no spot in reach and no approach");
		}
		target = nearest;
		phase = Phase.GOING;
		return atSpot(x, y, z, zone, hunger, sensed);
	}

	/** On the way to the spot or waiting at it: the spot is followed by its id. */
	private Step atSpot(double x, double y, double z, String zone, double hunger, List<Spot> sensed) {
		int id = target.id();
		Spot spot = sensed.stream().filter(s -> s.id() == id && counts(s)).findFirst().orElse(null);
		if (spot == null) {
			Cue cue = phase == Phase.WAITING ? Cue.HURRY : Cue.NONE;
			stop();
			return new Step(Phase.IDLE, null, null, cue, cue == Cue.NONE ? null : plan.waitClip(), hunger, "spot gone");
		}
		target = spot;
		if (distance(spot, x, y, z) > plan.strikeWithin()
				|| plan.waitZone() != null && !plan.waitZone().equals(zone)) {
			Cue cue = phase == Phase.WAITING ? Cue.HURRY : Cue.NONE;
			phase = Phase.GOING;
			return step(cue, cue == Cue.NONE ? null : plan.waitClip(), hunger, "going to the spot");
		}
		if (phase == Phase.GOING) {
			phase = Phase.WAITING;
			waited = 0;
			hold = plan.hold().sample(random);
			return step(Cue.START, plan.waitClip(), hunger, "waiting at the spot");
		}
		if (++waited < hold) {
			return step(Cue.NONE, null, hunger, "waiting at the spot");
		}
		phase = Phase.STRIKING;
		// Without a strike clip the wait's way out is the strike.
		return plan.strikeClip() == null ? step(Cue.RELEASE, plan.waitClip(), hunger, "strikes")
				: step(Cue.PLAY, plan.strikeClip(), hunger, "strikes");
	}

	private Step struck(double hunger, int actionTicks) {
		if (actionTicks > 0) {
			return step(Cue.NONE, null, hunger, "striking");
		}
		if (plan.finishClip() == null) {
			return done("swallowed the catch");
		}
		if (plan.waitZone() != null) {
			phase = Phase.CARRYING;
			ashore = false;
			return step(Cue.NONE, null, hunger, "carrying the catch to the bank");
		}
		return eat(hunger);
	}

	private Step eat(double hunger) {
		phase = Phase.FINISHING;
		startHunger = hunger;
		finishTicks = 0;
		return step(Cue.PLAY, plan.finishClip(), hunger, "eating the catch");
	}

	private Step finishing(double hunger, int actionTicks) {
		if (actionTicks <= 0) {
			return done("finished the catch");
		}
		if (finishTicks == 0) {
			finishTicks = actionTicks;
		}
		int eaten = Math.max(0, finishTicks - actionTicks);
		return step(Cue.NONE, null, PredatorFeed.hungerWhileEating(startHunger, eaten, finishTicks),
				"eating the catch");
	}

	/** One catch ends all its hunger, as a routine's feed does at the end of its hold. shortcut: provisional. */
	private Step done(String reason) {
		stop();
		return new Step(Phase.IDLE, plan.behaviour(), null, Cue.NONE, null, 0, reason);
	}

	private boolean counts(Spot s) {
		return s.source().equals(plan.source().name()) && plan.source().where().contains(s.zone());
	}

	private Step step(Cue cue, @Nullable String clip, double hunger, String reason) {
		return new Step(phase, plan.behaviour(), target, cue, clip, hunger, reason);
	}

	private static Step idle(double hunger, String reason) {
		return new Step(Phase.IDLE, null, null, Cue.NONE, null, hunger, reason);
	}

	private static double distance(Spot s, double x, double y, double z) {
		double dx = s.x() - x, dy = s.y() - y, dz = s.z() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
