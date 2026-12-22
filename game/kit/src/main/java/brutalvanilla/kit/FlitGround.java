package brutalvanilla.kit;

import brutalvanilla.kit.FlitRoutine.Choice;
import brutalvanilla.kit.FlitRoutine.Decision;
import brutalvanilla.kit.FlitRoutine.Where;
import org.jspecify.annotations.Nullable;

/**
 * What an animal that lives on the wing does with the ground (#449), over {@link FlitRoutine}'s choice: idle there it
 * crawls about, and worn out far from its roost it comes down. {@link FlitDriver} moves it.
 */
public record FlitGround(@Nullable Crawl crawl, @Nullable ComeDown comeDown) {
	/** A {@code wander} on the ground: within {@code range} blocks of where it set out, at {@code speed} a second. */
	public record Crawl(String name, double range, float speed) {}

	/**
	 * Tired above {@code tiredAbove} and its roost more than {@code beyond} blocks away, it lands {@code low} to
	 * {@code high} blocks off.
	 */
	public record ComeDown(String name, double tiredAbove, double beyond, double low, double high) {}

	public Decision choose(Decision routine, Where where, double tired, double roost) {
		if (comeDown != null && where == Where.AIR && tired > comeDown.tiredAbove && roost > comeDown.beyond) {
			return new Decision(Choice.COME_DOWN, comeDown.name, "worn out, far from its roost");
		}
		if (crawl != null && where == Where.GROUND && routine.choice() == null) {
			return new Decision(Choice.CRAWL, crawl.name, "on the ground: crawling about");
		}
		return routine;
	}
}
