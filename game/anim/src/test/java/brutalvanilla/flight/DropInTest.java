package brutalvanilla.flight;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A bird comes down steeply between walls and in under a crown, and only where there is a way. */
class DropInTest {
	private static final double DT = 0.05;

	/** A yard, 5 blocks across and 4 high. */
	private static final Pilot.Room YARD = (x, y, z) -> y > -0.1 && (y > 4 || Math.abs(x) < 2 && Math.abs(z) < 2);
	/** Under a roof 2 blocks up, 4 blocks across and open to the east. */
	private static final Pilot.Room ROOFED = (x, y, z) -> y > -0.1 && (y < 1.2 || y > 4 || x > 2);
	private static final Pilot.Room SHUT = (x, y, z) -> y > 4 || y > -0.1 && y < 1.2 && Math.abs(x) < 2 && Math.abs(z) < 2;

	@Test
	void getsDownIntoAYard() {
		arrives(YARD, 5, 8, 1);
	}

	@Test
	void goesInUnderARoofByTheGapBesideIt() {
		arrives(ROOFED, 1, 7, 0);
	}

	@Test
	void doesNotSetOutWithNoWayIn() {
		var drop = new DropIn(DT);
		assertFalse(finds(drop, SHUT, 1, 7, 0));
		assertFalse(drop.looks(), "goes on with a look that has ended");
	}

	@Test
	void looksAtAFewWaysInATick() {
		int[] asked = {0};
		Pilot.Room counted = (x, y, z) -> {
			asked[0]++;
			return SHUT.at(x, y, z);
		};
		var drop = new DropIn(DT);
		int most = 0, first = 0, second = 0;
		while (first == 0 || drop.looks()) {
			asked[0] = 0;
			drop.begin(1, 7, 0, 5, 0, 2, counted);
			most = Math.max(most, asked[0]);
			first += asked[0];
		}
		assertTrue(most < first / 3, "asked " + most + " of " + first + " times in one tick");
		while (second == 0 || drop.looks()) {
			asked[0] = 0;
			drop.begin(1, 7, 0, 5, 0, 2, counted);
			second += asked[0];
		}
		assertTrue(second < first / 3, "forgot which ways are shut: " + second + " after " + first);
	}

	private static boolean finds(DropIn drop, Pilot.Room room, double x, double y, double z) {
		DropIn.Look look = DropIn.Look.LOOKS_ON;
		for (int tick = 0; look == DropIn.Look.LOOKS_ON; tick++) {
			assertTrue(tick < 20, "never done");
			look = drop.begin(x, y, z, 5, 0, 2, room);
		}
		return look == DropIn.Look.GOES;
	}

	private static void arrives(Pilot.Room room, double x, double y, double z) {
		var drop = new DropIn(DT);
		assertTrue(finds(drop, room, x, y, z), "found no way");
		int ticks = 0;
		while (!drop.arrived()) {
			drop.step();
			assertTrue(room.at(drop.x(), drop.y(), drop.z()), "in a wall at " + drop.x() + " " + drop.y() + " " + drop.z());
			assertTrue(++ticks < 200, "never there");
		}
	}
}
