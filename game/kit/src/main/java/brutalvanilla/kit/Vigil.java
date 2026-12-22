package brutalvanilla.kit;

/**
 * How long a threat that comes no nearer holds an animal's alert. Without an end a bear asleep in sight kept a herd
 * standing all day (#385).
 */
final class Vigil {
	/** Blocks a threat must come nearer to be news again. Provisional. */
	private static final double NEWS_STEP = 2;
	/** Ticks without a think on it, as in a flight or a burrow, after which it looks afresh: two thinks. */
	private static final int AWAY = 20;

	static final String USED_TO = "watched it long enough";

	private double newsAt = Double.POSITIVE_INFINITY;
	private int newsSince;
	private int asked;

	/**
	 * Asked on every think: whether it has watched the threat for {@code ticks} without its coming nearer. It then goes
	 * about its day, until the threat comes nearer than it was or an alarm is heard.
	 *
	 * @param distance    to the threat, infinite with none
	 * @param sinceSensed ticks since a threat or an alarm was last sensed
	 * @param ticks       its alert's {@code threat_gone}
	 */
	boolean over(double distance, boolean alarm, int sinceSensed, int now, int ticks) {
		boolean afresh = now - asked > AWAY;
		asked = now;
		if (distance == Double.POSITIVE_INFINITY) {
			if (sinceSensed >= ticks) {
				newsAt = distance;
			}
			return false;
		}
		if (alarm || afresh || distance < newsAt - NEWS_STEP) {
			newsAt = distance;
			newsSince = now;
		}
		if (now - newsSince < ticks) {
			return false;
		}
		// One that draws back and returns is news.
		newsAt = Math.max(newsAt, distance);
		return true;
	}
}
