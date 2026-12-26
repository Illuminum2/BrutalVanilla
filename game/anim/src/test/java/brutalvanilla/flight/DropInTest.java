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
		assertFalse(new DropIn(DT).begin(1, 7, 0, 5, 0, 0, SHUT));
	}

	private static void arrives(Pilot.Room room, double x, double y, double z) {
		var drop = new DropIn(DT);
		assertTrue(drop.begin(x, y, z, 5, 0, 2, room), "found no way");
		int ticks = 0;
		while (!drop.arrived()) {
			drop.step();
			assertTrue(room.at(drop.x(), drop.y(), drop.z()), "in a wall at " + drop.x() + " " + drop.y() + " " + drop.z());
			assertTrue(++ticks < 200, "never there");
		}
	}
}
