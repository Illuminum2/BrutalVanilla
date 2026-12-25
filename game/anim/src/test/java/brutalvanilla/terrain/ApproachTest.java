package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.Approach.Hunter;
import brutalvanilla.terrain.Approach.Point;
import brutalvanilla.terrain.Approach.Prey;
import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain.Stuff;
import org.junit.jupiter.api.Test;

/** From which side a cat strikes prey at the middle of made-up mountains. */
class ApproachTest {
	private static final Gait CAT = new Gait(1, 3, 1);
	private static final double STRIKE = 4, AMBUSHER = 0.015, PURSUER = 0.06;
	/** Up towards the west, a block on each block. */
	private static final Land SLOPE = new Land((x, z) -> 64 - x);
	/** Along z, five blocks wide: a wall of three to the west, a cliff of twelve to the east. */
	private static final Land LEDGE = new Land((x, z) -> x < -2 ? 67 : x > 2 ? 52 : 64);

	@Test
	void goesStraightOnLevelGround() {
		var plain = new Land((x, z) -> 64);
		for (int look = 0; look < 16; look++) {
			double angle = look * Math.PI / 8;
			assertNull(Approach.plan(plain, hunter(plain, 12, 0, AMBUSHER),
					new Prey(0.5, 64, 0.5, 1, Math.cos(angle), Math.sin(angle)), null));
		}
	}

	@Test
	void comesFromBehindAtPreyThatFightsBack() {
		var plain = new Land((x, z) -> 64);
		for (int look = 0; look < 16; look++) {
			double angle = look * Math.PI / 8, lookX = Math.cos(angle), lookZ = Math.sin(angle);
			Approach approach = Approach.plan(plain, hunter(plain, 12, 0, AMBUSHER),
					new Prey(0.5, 64, 0.5, 1, lookX, lookZ, true, false, false), null);
			Point from = approach == null ? new Point(12, 64, 0.5) : approach.from();
			double off = Math.hypot(from.x() - 0.5, from.z() - 0.5);
			assertTrue(((from.x() - 0.5) * lookX + (from.z() - 0.5) * lookZ) / off < 0.5,
					"from " + from + " at one that looks " + lookX + " " + lookZ);
		}
	}

	@Test
	void cutsItsPreyOffFromItsRefuge() {
		var rock = new Land((x, z) -> 64 + Math.max(0, z - 1));
		assertCutsOff(rock, new Prey(0.5, 64, 0.5, 1, 1, 0, false, true, false));
		var shore = new Land((x, z) -> 64);
		for (int x = -14; x <= 14; x++) {
			for (int z = 11; z <= 14; z++) {
				shore.set(x, 63, z, Stuff.WATER);
			}
		}
		assertCutsOff(shore, new Prey(0.5, 64, 0.5, 1, 1, 0, false, false, true));
	}

	/** With the refuge towards larger z it strikes from there. */
	private static void assertCutsOff(Land land, Prey prey) {
		Approach approach = Approach.plan(land, hunter(land, 12, 0, AMBUSHER), prey, null);
		assertNotNull(approach);
		assertTrue(approach.from().z() > 2, "from " + approach);
		assertTrue(approach.reason().contains("refuge"), approach.reason());
	}

	@Test
	void comesFromAboveOnASlope() {
		for (int side = 0; side < 16; side++) {
			double angle = side * Math.PI / 8;
			int x = (int) Math.round(12 * Math.cos(angle)), z = (int) Math.round(12 * Math.sin(angle));
			Approach approach = plan(SLOPE, x, z, AMBUSHER);
			Point from = approach == null ? new Point(x, 64 - x, z) : approach.from();
			assertTrue(from.x() < -3, "from " + from + " when at " + x + " " + z);
			if (approach != null) {
				assertTrue(approach.reason().startsWith("from above"), approach.reason());
				assertTrue(approach.walked());
			}
		}
	}

	@Test
	void keepsOffItsPreyOnTheWayRound() {
		Approach approach = plan(SLOPE, 12, 0, AMBUSHER);
		assertNotNull(approach);
		double x = 12.5, z = 0.5;
		for (Point next : approach.way()) {
			for (double part = 0; part <= 1; part += 0.1) {
				double off = Math.hypot(x + part * (next.x() - x) - 0.5, z + part * (next.z() - z) - 0.5);
				assertTrue(off > STRIKE, "as near as " + off);
			}
			x = next.x();
			z = next.z();
		}
	}

	@Test
	void oneThatRunsItsPreyDownTakesNoWideWay() {
		assertNull(plan(SLOPE, 12, 0, PURSUER));
	}

	@Test
	void onALedgeNeverFromTheDrop() {
		for (int z : new int[] {-12, 12}) {
			Approach along = plan(LEDGE, 0, z, AMBUSHER);
			assertTrue(along == null || along.from().x() < 2.5, "from " + along);
		}
		// From the top it leaps down onto it, but not out over the ledge: aslant.
		Approach down = plan(LEDGE, -12, 0, AMBUSHER);
		assertTrue(down == null || down.from().x() < 2.5, "from " + down);
	}

	@Test
	void doesNotRunAtPreyOnTheEdge() {
		var cliff = new Land((x, z) -> x > 0 ? 50 : 64);
		Approach approach = plan(cliff, -12, 0, AMBUSHER);
		assertNotNull(approach, "it would run over the edge");
		assertTrue(Math.abs(approach.from().z() - 0.5) > 5 && approach.from().x() < 1, "from " + approach.from());
		assertTrue(approach.reason().endsWith("can stop"), approach.reason());
	}

	@Test
	void comesOverTheRidgeThatHidesIt() {
		// A ridge of four blocks to the south, the hunter in the open to the east.
		var land = new Land((x, z) -> 64 + Math.max(0, 4 - Math.abs(z - 4)));
		Approach approach = plan(land, 12, 0, AMBUSHER);
		assertNotNull(approach);
		assertTrue(approach.from().z() > 4, "from " + approach.from());
	}

	@Test
	void inAGullyItMayOnlyComeAlong() {
		var gully = new Land((x, z) -> Math.abs(x) <= 1 ? 64 : 72);
		assertNull(plan(gully, 0, 12, AMBUSHER));
	}

	@Test
	void keepsToItsSide() {
		var ridge = new Land((x, z) -> 64 - x);
		Approach first = plan(ridge, 12, 0, AMBUSHER);
		Approach again = Approach.plan(ridge, hunter(ridge, 11, 4, AMBUSHER), prey(ridge), first);
		assertNotNull(again);
		assertTrue(again.from().off(first.from().x(), first.from().z()) < 5, first + " then " + again);
	}

	@Test
	void readsNoMoreThanItSays() {
		int[] reads = {0};
		for (Land land : new Land[] {SLOPE, LEDGE}) {
			reads[0] = 0;
			Terrain counted = new Terrain() {
				@Override
				public Stuff at(int x, int y, int z) {
					reads[0]++;
					return land.at(x, y, z);
				}

				@Override
				public int top(int x, int z) {
					reads[0]++;
					return land.top(x, z);
				}

				@Override
				public int ground(int x, int z) {
					reads[0]++;
					return land.ground(x, z);
				}
			};
			Approach.plan(counted, hunter(land, 12, 0, AMBUSHER), prey(land), null);
			assertFalse(reads[0] > 2000, "reads " + reads[0]);
			System.out.println("Approach: " + reads[0] + " reads");
		}
	}

	private static Approach plan(Land land, int x, int z, double toll) {
		return Approach.plan(land, hunter(land, x, z, toll), prey(land), null);
	}

	private static Hunter hunter(Land land, int x, int z, double toll) {
		return new Hunter(x + 0.5, land.ground(x, z), z + 0.5, CAT, STRIKE, 0.5, toll);
	}

	/** It looks north. */
	private static Prey prey(Land land) {
		return new Prey(0.5, land.ground(0, 0), 0.5, 1, 0, -1);
	}
}
