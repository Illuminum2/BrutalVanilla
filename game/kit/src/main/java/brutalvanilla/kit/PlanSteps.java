package brutalvanilla.kit;

import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.pathfinder.Path;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one behaviour a plan writes as its own {@code steps} outside its threat responses (#385), compiled by
 * {@code tools/steps_plan.py}. shortcut: one step, as no such plan has more.
 *
 * <p>It owns the animal only while {@link #active()}. While it is not, the caller ticks it only where its routine is
 * free to choose something new, as starting breaks off any walk; so {@code now_and_then} is drawn only then, and comes
 * up less often than once in its minutes of play. While it is, the caller ticks it every tick, moves the animal no
 * other way and calls {@link #stop} when something more urgent takes over. A hit ends it by itself. It does not feed: what it does leaves hunger as it was.
 */
public final class PlanSteps {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Ticks after a hit in which it does not start. shortcut: provisional, as {@link StrikeDriver}'s. */
	private static final int SHAKEN = 3 * SECOND;

	/**
	 * Either an {@code action}, until it has played to its end, or a {@code gait}, towards the threat until within
	 * {@code threatWithin} blocks of it or, with a {@code time}, until that has run.
	 */
	public record Step(@Nullable String action, @Nullable String gait, float speed, GroundPlan.@Nullable Duration time,
			double threatWithin) {
		public static Step action(String clip) {
			return new Step(clip, null, 0, null, 0);
		}

		public static Step approach(String gait, float speed, GroundPlan.@Nullable Duration time, double threatWithin) {
			return new Step(null, gait, speed, time, threatWithin);
		}
	}

	/**
	 * The behaviour with its {@code starts}: {@code hungerBelow} and {@code threatWithin} are infinite and
	 * {@code minutes} ({@code now_and_then}) and {@code groupBeyond} are 0 where the plan has no such test.
	 */
	public record Plan(String name, String state, double hungerBelow, double minutes, GroundSeason season,
			double threatWithin, double groupBeyond, Step step) {
		/**
		 * @param distance blocks to the threat, infinite with none
		 * @param member   blocks to the nearest member of its group, infinite with none
		 *                 ({@link HerdObservation.Observation#nearestDistance})
		 */
		public boolean ready(GroundSeason.@Nullable Season now, double hunger, boolean due, double distance,
				double member) {
			return season.open(now) && hunger < hungerBelow && (minutes == 0 || due)
					&& (threatWithin == Double.POSITIVE_INFINITY || distance <= threatWithin)
					&& (groupBeyond == 0 || member > groupBeyond)
					// Else a walk towards the threat would end as it starts.
					&& (step.gait == null || distance > step.threatWithin && distance < Double.POSITIVE_INFINITY);
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	private boolean active;
	private boolean completed;
	private boolean due;
	/** The age at which its walk's time has run. */
	private int until;
	private String reason = "settling";

	public PlanSteps(Plan plan, AnimatedMob mob, long seed) {
		this.plan = plan;
		this.mob = mob;
		random = new Random(seed);
	}

	public boolean active() {
		return active;
	}

	boolean completed() {
		return completed;
	}

	public String behaviour() {
		return active ? plan.name : "idle";
	}

	/** The public state others see. */
	public String state() {
		return active ? plan.state : "idle";
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		return active && plan.step.gait != null && !mob.getNavigation().isDone() ? plan.step.gait : "stand";
	}

	/** Makes its {@code now_and_then} due, or not: a scene's controlled input. */
	public void set(boolean due) {
		this.due = due;
	}

	/** Breaks off, leaving no clip or move of its own. */
	public void stop(String why) {
		if (!active) {
			return;
		}
		active = false;
		reason = why;
		if (plan.step.gait != null) {
			mob.getNavigation().stop();
			mob.stopMove();
		} else if (mob.hasWaiting()) {
			mob.cut();
		} else if (mob.action() != null && mob.action().name().equals(plan.step.action)) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	/**
	 * One tick.
	 *
	 * @param season the season at its place, null while unknown
	 * @param threat the nearest threat it senses, null with none
	 * @param member as in {@link Plan#ready}
	 */
	public void tick(GroundSeason.@Nullable Season season, double hunger, @Nullable Entity threat, double member) {
		if (mob.thinks() && plan.minutes > 0 && plan.season.open(season)
				&& random.nextDouble() < THINK / (plan.minutes * 60 * SECOND)) {
			due = true;
		}
		boolean shaken = mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < SHAKEN;
		if (shaken) {
			if (active) {
				stop("hit by " + EntityType.getKey(mob.getLastHurtByMob().getType()).getPath());
			}
			return;
		}
		double distance = threat == null ? Double.POSITIVE_INFINITY : mob.distanceTo(threat);
		if (!active) {
			start(season, hunger, distance, member);
		} else if (plan.step.gait == null) {
			if (mob.action() == null && !mob.hasWaiting()) {
				active = false;
				completed = true;
				reason = "done: " + plan.name;
			}
		} else if (threat == null) {
			stop("lost the threat");
		} else if (distance <= plan.step.threatWithin) {
			stop("near enough");
		} else if (plan.step.time != null && mob.tickCount >= until) {
			stop("its time is up");
		} else if (mob.thinks()) {
			walk(threat);
		}
	}

	private void start(GroundSeason.@Nullable Season season, double hunger, double distance, double member) {
		if (mob.action() != null || mob.hasWaiting() || !mob.onGround()
				|| !plan.ready(season, hunger, due, distance, member)) {
			return;
		}
		active = true;
		completed = false;
		due = false;
		reason = plan.name;
		mob.getNavigation().stop();
		mob.stopMove();
		if (plan.step.action != null) {
			// Played, not started: its hold loop would never end by itself.
			mob.play(plan.step.action);
		} else if (plan.step.time != null) {
			until = mob.tickCount + plan.step.time.sample(random);
		}
	}

	/** On towards the threat; with no way there it stays. {@link #tick} ends it at the distance it keeps. */
	private void walk(Entity threat) {
		Path path = mob.getNavigation().createPath(threat, 1);
		if (path != null) {
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.step.speed));
		}
	}
}
