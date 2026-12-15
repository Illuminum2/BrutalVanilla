package brutalvanilla.kit;

import java.util.Random;
import org.jspecify.annotations.Nullable;

/** Compiled once per species. Only the routine's changing drives and timers belong on each animal. */
public record GroundPlan(Wander wander, Feed feed, Rest rest, @Nullable Pastime pastime) {
	public record Duration(int minTicks, int maxTicks) {
		public int sample(Random random) {
			return random.nextInt(minTicks, maxTicks + 1);
		}
	}

	public record Action(String name, String clip, Duration hold) {}
	public record Wander(String name, String gait, float speed, double radius) {}
	public record Feed(Action action, double hungerAbove, float stepSpeed) {}
	public enum Time { ANY, DAY, NIGHT }

	public record Rest(Action action, double tiredAbove, Time time) {
		boolean allowed(boolean night) {
			return time == Time.ANY || time == (night ? Time.NIGHT : Time.DAY);
		}
	}
	public record Pastime(Action action, double minutes) {}

	/** Score only eligible drives. Once feeding or resting, finish the bout before scoring again. */
	public @Nullable Action choose(double hunger, double tired, boolean night, boolean grass, boolean pastimeDue) {
		boolean hungry = grass && hunger > feed.hungerAbove;
		if (tired > rest.tiredAbove && rest.allowed(night) && (!hungry || tired >= hunger)) {
			return rest.action;
		}
		if (hungry) {
			return feed.action;
		}
		return pastimeDue && pastime != null ? pastime.action : null;
	}
}
