package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.PackChase.Point;
import brutalvanilla.terrain.PackChase.Prey;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Three in a row behind prey at the origin that runs to +x. */
class PackChaseTest {
	private static final Gait WOLF = new Gait(1, 3, 1);
	private static final Land FLAT = new Land((x, z) -> 0);
	private static final Point AT = new Point(0.5, 0, 0.5);
	private static final Prey PREY = new Prey(AT, 1, 0);
	private static final List<Point> QUEUE = List.of(new Point(-5.5, 0, 0.5), new Point(-7.5, 0, 0.7), new Point(-9.5, 0, 0.3));

	private static Point place(Land land, List<Point> pack, int own, Prey prey) {
		return PackChase.place(land, WOLF, pack, own, prey, 1);
	}

	@Test
	void theNearestDrivesAndTheOthersFanOutToBothSidesAhead() {
		assertEquals(AT, place(FLAT, QUEUE, 0, PREY));
		Point one = place(FLAT, QUEUE, 1, PREY), other = place(FLAT, QUEUE, 2, PREY);
		assertTrue(one.z() > 5 && one.x() > 3, "wide and ahead: " + one);
		assertTrue(other.z() < -5 && other.x() > 3, "wide and ahead on the other side: " + other);
	}

	@Test
	void theOneInsideTheBendGoesIn() {
		List<Point> fan = List.of(new Point(-6, 0, 0.5), new Point(-3, 0, 6), new Point(-3, 0, -6));
		assertEquals(AT, place(FLAT, fan, 0, PREY));
		Point turned = new Point(1, 0, 3);
		assertEquals(turned, place(FLAT, fan, 1, new Prey(turned, 0, 1)));
	}

	@Test
	void twoAreOneBehindAndOneOnItsOwnSide() {
		Point right = place(FLAT, List.of(new Point(-5, 0, 0.5), new Point(-6, 0, 2)), 1, PREY);
		Point left = place(FLAT, List.of(new Point(-5, 0, 0.5), new Point(-6, 0, -2)), 1, PREY);
		assertTrue(right.z() > 3 && left.z() < -2, right + ", " + left);
	}

	@Test
	void atThePreyTheyAreABodyApart() {
		List<Point> close = List.of(new Point(-0.5, 0, 0.5), new Point(-0.6, 0, 0.9), new Point(-0.6, 0, 0.1));
		assertEquals(1.5, place(FLAT, close, 1, new Prey(AT, 0, 0)).z(), 0.2);
		assertEquals(-0.5, place(FLAT, close, 2, new Prey(AT, 0, 0)).z(), 0.2);
	}

	@Test
	void besideACliffItKeepsToTheGround() {
		Land cliff = new Land((x, z) -> z >= 4 ? -20 : 0);
		Point to = place(cliff, QUEUE, 1, PREY);
		assertTrue(to.z() < 4 && to.y() == 0, "not over the edge: " + to);
	}

	@Test
	void pastATrunkItKeepsItsSide() {
		Land wood = new Land((x, z) -> 0);
		for (int x = -7; x < 5; x++) {
			wood.set(x, 0, 2, Stuff.SOLID).set(x, 1, 2, Stuff.SOLID);
		}
		assertTrue(place(wood, QUEUE, 1, PREY).z() > 1);
	}

	@Test
	void onASlopeTheHighestStaysAbove() {
		Land slope = new Land((x, z) -> z);
		List<Point> pack = List.of(new Point(-6.5, 0, 0.5), new Point(-7.5, 3, 3.5), new Point(-7.5, -3, -2.5));
		Point above = place(slope, pack, 1, PREY);
		assertEquals(5, above.y());
		assertEquals(0.5, above.x(), 0.01);
		List<Point> over = List.of(new Point(-6.5, 0, 0.5), new Point(1.5, 5, 5.5), new Point(-7.5, -3, -2.5));
		assertTrue(place(slope, over, 1, PREY).y() < 5, "from there it comes down on it");
	}
}
