package brutalvanilla.kit;

import java.util.Random;
import org.jspecify.annotations.Nullable;

/** Compiled once per species. Only the routine's changing drives and timers belong on each animal. */
public record GroundPlan(Wander wander, Feed feed, Rest rest, @Nullable Pastime pastime, @Nullable Threats threats,
		@Nullable Follow follow) {
	public record Duration(int minTicks, int maxTicks) {
		public int sample(Random random) {
			return random.nextInt(minTicks, maxTicks + 1);
		}
	}

	public record Action(String name, String clip, Duration hold) {}
	public record Wander(String name, String gait, float speed, double radius) {}
	/** {@code source}: what it eats, where {@code diet} allows it. */
	public record Feed(Action action, double hungerAbove, float stepSpeed, GroundFood.Source source, GroundFood diet) {}
	public enum Time { ANY, DAY, NIGHT }

	/** {@code hurry}: how it gets up when fear passes {@code wakeAbove} (a hit is fear 1). {@code at}: only there. */
	public record Rest(Action action, double tiredAbove, Time time, boolean hurry, double wakeAbove,
			GroundRestPlace at) {
		boolean allowed(boolean night) {
			return time == Time.ANY || time == (night ? Time.NIGHT : Time.DAY);
		}
	}
	public record Pastime(Action action, double minutes) {}

	/**
	 * Regrouping ({@code follow_group}): starts when the nearest member it can see is further than {@code beyond}
	 * ({@code group_beyond}), walks in {@code gait} until one is within {@code keepWithin}. A member is seen within
	 * {@code sight} blocks ({@code profile.senses.sight}); with none in sight it is alone and stays.
	 * shortcut: {@code hurry} is carried but not played, as no distance tells walking from hurrying yet (#327).
	 */
	public record Follow(String name, String gait, float speed, @Nullable String hurry, double beyond,
			double keepWithin, double sight) {
		/** {@code nearest}: to the nearest member in sight, infinite with none. */
		public boolean leftBehind(double nearest) {
			return nearest > beyond && nearest <= sight;
		}

		/** True once a member is near enough again, or none is in sight any more. */
		public boolean regrouped(double nearest) {
			return nearest <= keepWithin || nearest > sight;
		}
	}

	/** Watches a threat within {@code within} (or on a neighbour's alarm) until none was sensed for {@code goneTicks}. */
	public record Alert(String name, @Nullable String clip, double within, boolean hearsAlarm, boolean sendsAlarm,
			int goneTicks) {}
	public record Warn(Action action, double within) {}
	/** Charges after a threat stayed {@code staysTicks} past a finished warning, or after a hit; gives up beyond. */
	public record Defend(String name, String strike, float speed, int staysTicks, int hurtTicks, double beyond) {}
	/** A solitary flight ({@link GroundFlee}); {@code sendsAlarm} as it starts. */
	public record Flee(GroundFlee.Plan run, boolean sendsAlarm) {}
	/** shortcut: no plan runs a flee beside a warn or defend, as the format does not say which wins (#355). */
	public record Threats(Alert alert, @Nullable Warn warn, @Nullable Defend defend, @Nullable Flee flee) {}
	public enum Response { ALERT, WARN, DEFEND, FLEE }

	/** The choice of an animal that stands where it may rest. */
	public @Nullable Action choose(double hunger, double tired, boolean night, boolean food, boolean pastimeDue) {
		return choose(hunger, tired, night, food, true, pastimeDue);
	}

	/**
	 * Score only eligible drives. Once feeding or resting, finish the bout before scoring again.
	 *
	 * @param food      its source may be eaten here ({@link GroundFood})
	 * @param restPlace it stands where its rest needs it to ({@link GroundRestPlace})
	 */
	public @Nullable Action choose(double hunger, double tired, boolean night, boolean food, boolean restPlace,
			boolean pastimeDue) {
		boolean hungry = food && hunger > feed.hungerAbove;
		if (restPlace && wantsRest(tired, night) && (!hungry || tired >= hunger)) {
			return rest.action;
		}
		if (hungry) {
			return feed.action;
		}
		return pastimeDue && pastime != null ? pastime.action : null;
	}

	/** Tired enough at an hour it rests, wherever it stands. */
	boolean wantsRest(double tired, boolean night) {
		return tired > rest.tiredAbove && rest.allowed(night);
	}

	/**
	 * The response to a threat, most urgent first; null when there is nothing to answer.
	 *
	 * @param distance    to the threat, infinite with none
	 * @param sinceSensed ticks since a threat or an alarm was last sensed
	 * @param sinceHurt   ticks since the last hit
	 * @param alarm       a neighbour's alarm was just heard
	 * @param warned      a warning ran its full hold at this threat, which has not left the warning distance since
	 * @param stayed      ticks the threat has stayed since that warning
	 * @param alerted     already responding, so the alert lasts until the threat is gone
	 */
	public @Nullable Response respond(double distance, int sinceSensed, int sinceHurt, boolean alarm, boolean warned,
			int stayed, boolean alerted) {
		if (threats == null) {
			return null;
		}
		Flee flee = threats.flee;
		if (flee != null && distance < Double.POSITIVE_INFINITY && flee.run.starts(distance, sinceHurt)) {
			return Response.FLEE;
		}
		Defend defend = threats.defend;
		if (defend != null && distance <= defend.beyond
				&& (sinceHurt < defend.hurtTicks || warned && stayed >= defend.staysTicks)) {
			return Response.DEFEND;
		}
		Warn warn = threats.warn;
		if (warn != null && !warned && distance <= warn.within) {
			return Response.WARN;
		}
		Alert alert = threats.alert;
		if (distance <= alert.within || alarm && alert.hearsAlarm || alerted && sinceSensed < alert.goneTicks) {
			return Response.ALERT;
		}
		return null;
	}
}
