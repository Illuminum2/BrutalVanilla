package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.Escape.Kind;
import brutalvanilla.terrain.Escape.Point;
import brutalvanilla.terrain.Escape.Runner;
import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Where which kind of animal runs, on country made for it. The threat comes from the west, towards the animal at 0. */
class EscapeTest {
	private static final Kind RABBIT = new Kind(new Gait(1, 3, 1), 0.5, 16, true, -0.3, false, false);
	private static final Kind DEER = new Kind(new Gait(1, 3, 2), 1.2, 16, false, -0.3, true, false);
	private static final Kind IBEX = new Kind(new Gait(2, 3, 2), 0.9, 16, false, 2.5, true, false);
	private static final Kind OX = new Kind(new Gait(1, 3, 2), 1.4, 16, false, -1, true, false);
	private static final Kind CAPYBARA = new Kind(new Gait(1, 3, 1), 0.8, 16, false, -0.3, false, true);

	private static Threat west(double y) {
		return new Threat(-6.5, y, 0.5, 5, 0, 1.2);
	}

	private static @Nullable Escape flees(Land land, Kind kind, double y) {
		return Escape.plan(land, kind, new Runner(0.5, y, 0.5, 0, 0), List.of(west(y)), null, null, true);
	}

	private static Escape found(@Nullable Escape to) {
		assertNotNull(to, "no way");
		return to;
	}

	@Test
	void onAMeadowItRunsStraightAway() {
		for (Kind kind : List.of(RABBIT, DEER, IBEX, OX, CAPYBARA)) {
			Escape to = found(flees(new Land((x, z) -> 0), kind, 0));
			assertEquals(16.5, to.x(), 0.1, kind + " " + to);
			assertEquals(0.5, to.z(), 0.1, kind + " " + to);
		}
	}

	/** Its middle passes the trunk's corner by 0.2 blocks, half its body is 0.35 wide. */
	@Test
	void aNarrowBodyDoesNotRunAgainstTheCornerOfATrunk() {
		Land land = new Land((x, z) -> 0);
		for (int y = 0; y < 5; y++) {
			land.set(5, y, 1, Stuff.SOLID);
		}
		Kind narrow = new Kind(new Gait(1, 3, 2), 0.7, 16, false, -0.3, false, false);
		Escape to = found(Escape.plan(land, narrow, new Runner(0.5, 0, 0.8, 0, 0), List.of(new Threat(-6.5, 0, 0.8, 5, 0, 1.2)),
				null, null, true));
		double part = (5.5 - 0.5) / (to.x() - 0.5), past = 0.8 + part * (to.z() - 0.8);
		assertTrue(past < 1 - 0.35 || past > 2 + 0.35, "passes it at " + past + ": " + to);
	}

	/** A bush of one block it could hop over, which would cost it its speed. */
	@Test
	void itRunsRoundABushAndNotOverIt() {
		Land land = new Land((x, z) -> 0);
		land.set(6, 0, 0, Stuff.SOLID);
		for (Kind kind : List.of(DEER, OX)) {
			Escape to = found(flees(land, kind, 0));
			Footway way = Footway.follow(land, 0.5, 0, 0.5, to.x(), to.z(), kind.gait());
			assertEquals(0, way.climbs(), kind + " " + to);
			assertTrue(to.x() > 12, kind + " " + to);
		}
	}

	@Test
	void aSmallOneRunsBehindTheOnlyHedgeAndADeerPastIt() {
		Land land = new Land((x, z) -> 0);
		for (int x = 4; x <= 7; x++) {
			for (int y = 0; y < 2; y++) {
				land.set(x, y, 7, Stuff.SOLID);
			}
		}
		// Leaves: a crown's columns stand on the ground below them.
		Escape rabbit = found(flees(land, RABBIT, 0));
		assertTrue(rabbit.shelter() && !rabbit.straight() && rabbit.z() > 7 && rabbit.x() > 3, rabbit.toString());
		Escape direct = found(Escape.plan(land, RABBIT, new Runner(0.5, 0, 0.5, 0, 0), List.of(west(0)), null, null, false));
		assertTrue(direct.straight(), direct.toString());
		Escape deer = found(flees(land, DEER, 0));
		assertTrue(deer.x() > 12, deer.toString());
	}

	@Test
	void aSmallOneRunsIntoTallPlantsAndUnderALowRoof() {
		Land plants = new Land((x, z) -> 0).plant(6, 0, -5).plant(7, 0, -5).plant(6, 0, -6).plant(7, 0, -6);
		Escape to = found(flees(plants, RABBIT, 0));
		assertTrue(to.shelter() && to.x() < 8 && to.z() < -4, to.toString());
		Land gap = new Land((x, z) -> 0);
		for (int x = 5; x <= 7; x++) {
			for (int z = 4; z <= 6; z++) {
				gap.set(x, 1, z, Stuff.SOLID);
			}
		}
		to = found(Escape.plan(new Roofed(gap), RABBIT, new Runner(0.5, 0, 0.5, 0, 0), List.of(west(0)), null, null, true));
		assertEquals("into a gap it fits in", to.why());
	}

	@Test
	void aSmallOneGoesABlockDeepIntoPlants() {
		// One plant alone, and one row across its way, hide nothing.
		assertFalse(found(flees(new Land((x, z) -> 0).plant(8, 0, 0), RABBIT, 0)).shelter());
		Land row = new Land((x, z) -> 0);
		for (int z = -4; z <= 4; z++) {
			row.plant(8, 0, z);
		}
		assertFalse(found(flees(row, RABBIT, 0)).shelter());
		Land patch = new Land((x, z) -> 0);
		for (int x = 8; x <= 11; x++) {
			for (int z = -2; z <= 2; z++) {
				patch.plant(x, 0, z);
			}
		}
		Escape to = found(flees(patch, RABBIT, 0));
		assertTrue(to.shelter() && to.x() > 9 && to.x() < 11 && Math.abs(to.z() - 0.5) < 2, to.toString());
	}

	/** Ledges one wide with steps of 2 from x 6 on, up to a face at x 11. */
	private static Land ledges() {
		return new Land((x, z) -> x < 6 ? 0 : x < 11 ? 2 * (x - 5) : 30);
	}

	@Test
	void onlyWhatHopsUpTwoBlocksGetsOutOfReachOnLedges() {
		Escape ibex = found(flees(ledges(), IBEX, 0));
		assertTrue(ibex.refuge() && ibex.y() >= 4, ibex.toString());
		Escape deer = found(flees(ledges(), DEER, 0));
		assertTrue(!deer.refuge() && deer.y() == 0, deer.toString());
		// One that hops as well follows it there.
		Threat hops = new Threat(-6.5, 0, 0.5, 5, 0, 1.2, new Gait(2, 3, 2));
		assertFalse(found(Escape.plan(ledges(), IBEX, new Runner(0.5, 0, 0.5, 0, 0), List.of(hops), null, null, true)).refuge());
	}

	@Test
	void aWayRoundTakesAPlaceItsSafety() {
		Land ledges = ledges();
		assertTrue(Escape.outOfReach(ledges, IBEX, List.of(west(0)), 7.5, 4, 0.5));
		// A stair of single steps along the face, off to the side.
		Land stair = new Land((x, z) -> x < 6 ? 0 : x >= 11 ? 30 : z < 3 ? 2 * (x - 5) : Math.clamp(12 - z, 0, 2 * (x - 5)));
		assertFalse(Escape.outOfReach(stair, IBEX, List.of(new Threat(7.5, 0, 12.5, 0, 0, 1.2)), 7.5, 4, 0.5));
	}

	@Test
	void oneInAStreamIsNotCutOffUnlessItsBankIsTooHigh() {
		// A gully with walls on both sides, so that the ground is soon walked over; a stream runs along its far end.
		for (int bank : new int[] {0, 2}) {
			Land gully = new Land((x, z) -> z < 0 || z > 2 || x < -9 || x > 3 ? 30 : x < -5 ? -bank : 0);
			for (int x = -9; x < -5; x++) {
				for (int z = 0; z <= 2; z++) {
					gully.set(x, -bank - 1, z, Stuff.WATER).set(x, -bank - 2, z, Stuff.WATER);
				}
			}
			Threat swims = new Threat(-7.5, -bank - 0.6, 1.5, 0, 0, 1.2);
			assertEquals(bank == 2, Escape.outOfReach(gully, IBEX, List.of(swims), 0.5, 0, 1.5), "bank " + bank);
		}
	}

	@Test
	void oneFarAlongTheSameLedgeIsNotCutOff() {
		Land ledge = new Land((x, z) -> x < 0 ? -20 : x > 0 ? 30 : 0);
		for (int far : new int[] {5, 12, 13, 16}) {
			assertFalse(Escape.outOfReach(ledge, IBEX, List.of(new Threat(0.5, 0, far + 0.5, 0, 0, 1.2)), 0.5, 0, 0.5), far + " off");
		}
		// The ledge ends before it gets there.
		Land broken = new Land((x, z) -> x < 0 || z == 8 ? -20 : x > 0 ? 30 : 0);
		assertTrue(Escape.outOfReach(broken, IBEX, List.of(new Threat(0.5, 0, 16.5, 0, 0, 1.2)), 0.5, 0, 0.5));
	}

	/** As the game's height map has it: over the highest block that is no leaf. */
	private record Roofed(Land land) implements Terrain {
		@Override
		public Stuff at(int x, int y, int z) {
			return land.at(x, y, z);
		}

		@Override
		public int top(int x, int z) {
			return land.top(x, z);
		}

		@Override
		public int ground(int x, int z) {
			return land.top(x, z);
		}
	}

	@Test
	void aLakeIsShunnedAlongItsShoreOrTaken() {
		Land lake = new Land((x, z) -> 0);
		for (int x = 5; x < 40; x++) {
			for (int z = -40; z < 40; z++) {
				lake.set(x, -1, z, Stuff.WATER);
			}
		}
		for (Kind kind : List.of(RABBIT, DEER)) {
			Escape to = found(flees(lake, kind, 0));
			assertTrue(to.x() < 5 && Math.abs(to.z()) > 9, kind + " " + to);
		}
		Escape to = found(flees(lake, CAPYBARA, 0));
		assertEquals("into the water", to.why());
		assertTrue(to.x() > 5, to.toString());
	}

	@Test
	void itDoesNotRunIntoACanyonThatEnds() {
		// Mouth at x 4, five wide, closed at x 18; open country north and south of the animal, rock from x 4 on.
		Land canyon = new Land((x, z) -> x >= 4 && (Math.abs(z) > 2 || x >= 18) ? 12 : 0);
		for (Kind kind : List.of(RABBIT, DEER, IBEX)) {
			Escape to = found(flees(canyon, kind, 0));
			assertTrue(to.x() < 4 && Math.abs(to.z()) > 9, kind + " " + to);
		}
	}

	@Test
	void theSureFootedRunUpAMountainAndTheHeavyAlongIt() {
		// It rises to the north, one in two; the threat comes along the slope.
		Land slope = new Land((x, z) -> -Math.floorDiv(z, 2));
		Escape ibex = found(flees(slope, IBEX, -Math.floorDiv(0, 2)));
		assertTrue(ibex.y() >= 4, ibex.toString());
		Escape ox = found(flees(slope, OX, 0));
		assertTrue(ox.y() <= 0, ox.toString());
	}

	@Test
	void aThreatGoingToCutItOffTurnsIt() {
		// It stands north west of it and runs east: straight away would be south east, into its way.
		Runner deer = new Runner(0.5, 0, 0.5, 0, 0);
		Escape still = found(Escape.plan(new Land((x, z) -> 0), DEER, deer, List.of(new Threat(-5, 0, -5, 0, 0, 1)), null, null, true));
		Escape cut = found(Escape.plan(new Land((x, z) -> 0), DEER, deer, List.of(new Threat(-5, 0, -5, 9, 0, 1)), null, null, true));
		assertTrue(cut.x() < still.x() - 3 && cut.z() > still.z(), still + " " + cut);
	}

	@Test
	void ofTwoThreatsItRunsBetween() {
		Escape to = found(Escape.plan(new Land((x, z) -> 0), DEER, new Runner(0.5, 0, 0.5, 0, 0),
				List.of(new Threat(-6, 0, 0.5, 0, 0, 1), new Threat(0.5, 0, -6, 0, 0, 1)), null, null, true));
		assertTrue(to.x() > 5 && to.z() > 5, to.toString());
	}

	@Test
	void aHerdRunsOneWay() {
		Land land = new Land((x, z) -> 0).tree(9, 3, 4, 2).tree(6, -4, 4, 2);
		double[][] members = {{0.5, 0.5}, {-1.5, 5.5}, {2.5, -4.5}, {3.5, 3.5}};
		for (double[] at : members) {
			Escape to = found(Escape.plan(land, DEER, new Runner(at[0], 0, at[1], 0, 0), List.of(west(0)),
					new Point(40, 1), null, true));
			assertTrue(to.x() - at[0] > 8 && Math.abs(to.z() - at[1]) < 0.75 * (to.x() - at[0]), to.toString());
		}
	}

	@Test
	void itKeepsItsWayUntilTheThreatTurns() {
		Land land = new Land((x, z) -> 0);
		Escape first = found(flees(land, DEER, 0));
		Runner on = new Runner(6.5, 0, 0.5, 1, 0);
		Escape next = found(Escape.plan(land, DEER, on, List.of(new Threat(0, 0, 1.5, 7, 0, 1)), null, first, true));
		assertTrue(next.x() > 15 && Math.abs(next.z()) < 6, next.toString());
		Escape turned = found(Escape.plan(land, DEER, on, List.of(new Threat(9, 0, -4, -3, 5, 1)), null, first, true));
		assertTrue(turned.z() > 5, turned.toString());
	}

	@Test
	void walledInThereIsNoWay() {
		assertNull(flees(new Land((x, z) -> Math.max(Math.abs(x), Math.abs(z)) >= 2 ? 3 : 0), RABBIT, 0));
	}

	@Test
	void aJinkGoesAsideNeverIntoARock() {
		Land land = new Land((x, z) -> 0);
		Runner rabbit = new Runner(0.5, 0, 0.5, 1, 0);
		Threat fox = new Threat(-1.5, 0, 0.5, 7, 0, 1);
		assertTrue(found(Escape.jink(land, RABBIT, rabbit, fox, 1)).z() > 3);
		assertTrue(found(Escape.jink(land, RABBIT, rabbit, fox, -1)).z() < -2);
		Land rock = new Land((x, z) -> z > 2 ? 4 : 0);
		assertTrue(found(Escape.jink(rock, RABBIT, rabbit, fox, 1)).z() < -2);
	}

	/** A slope up from x 4 to 32, a top 12 wide and 48 long at 28, and sheer drops on its three other sides. */
	private static final Land MOUNTAIN = new Land((x, z) -> x < 4 || x > 44 || Math.abs(z) > 24 ? 0 : Math.min(28, x - 4));

	/** Ticks until one of the herd is caught or has no way left, up to 400, with a hunter as fast as it straight behind it. */
	private static int chased(Land land, Kind kind, double x, double z, double fromX, double fromZ) {
		double[] me = {x, land.ground((int) x, (int) z), z}, wolf = {fromX, land.ground((int) fromX, (int) fromZ), fromZ};
		double wayX = 0, wayZ = 0, speed = 0.45;
		Escape to = null;
		for (int tick = 0; tick < 400; tick++) {
			double gap = Math.hypot(me[0] - wolf[0], me[2] - wolf[2]);
			if (gap < 1.5) {
				return tick;
			}
			double huntX = (me[0] - wolf[0]) / gap, huntZ = (me[2] - wolf[2]) / gap;
			if (tick % 10 == 0 && (to == null || tick % 20 == 0 || Math.hypot(to.x() - me[0], to.z() - me[2]) < 3)) {
				Point group = new Point(me[0] + 16 * huntX, me[2] + 16 * huntZ);
				Threat threat = new Threat(wolf[0], wolf[1], wolf[2], 9 * huntX, 9 * huntZ, 1.2);
				to = Escape.plan(land, kind, new Runner(me[0], me[1], me[2], wayX, wayZ), List.of(threat), group, to, true);
				if (to == null) {
					return tick;
				}
			}
			double left = Math.hypot(to.x() - me[0], to.z() - me[2]);
			wayX = left < speed ? 0 : (to.x() - me[0]) / left;
			wayZ = left < speed ? 0 : (to.z() - me[2]) / left;
			go(land, me, wayX * speed, wayZ * speed);
			go(land, wolf, huntX * speed, huntZ * speed);
		}
		return 400;
	}

	private static void go(Land land, double[] at, double x, double z) {
		at[0] += x;
		at[2] += z;
		at[1] = land.ground(Sight.floor(at[0]), Sight.floor(at[2]));
	}

	/** The corner lies where its group and the way straight from the hunter lead: seen only from close by it is a trap. */
	@Test
	void aHerdOnAMountainTopDoesNotEndInItsCorner() {
		int caught = 0;
		for (double z : new double[] {-12.5, -4.5, 4.5, 12.5}) {
			for (double aside : new double[] {-4, 0, 4}) {
				caught += chased(MOUNTAIN, DEER, 30.5, z, 20.5, z + aside) < 400 ? 1 : 0;
			}
		}
		assertTrue(caught <= 1, caught + " of 12 end in a corner");
	}

	/** What a plan reads, which is what it costs: a block is 12 to 22 ns in the game. */
	@Test
	void aPlanReadsFewBlocks() {
		Land wood = new Land((x, z) -> (x + 2 * z) / 9);
		for (int x = -20; x < 20; x += 5) {
			for (int z = -20; z < 20; z += 5) {
				wood.tree(x + (z & 3), z + (x & 3), 4, 2);
			}
		}
		for (Kind kind : List.of(RABBIT, DEER, IBEX)) {
			Counted counted = new Counted(wood);
			Escape to = Escape.plan(counted, kind, new Runner(0.5, wood.ground(0, 0), 0.5, 0, 0), List.of(west(0)), null, null, true);
			System.out.println(counted.reads + " blocks: " + to);
			assertTrue(counted.reads < 3000, counted.reads + " blocks");
			assertFalse(to == null);
		}
	}

	private static final class Counted implements Terrain {
		private final Terrain of;
		private int reads;

		private Counted(Terrain of) {
			this.of = of;
		}

		@Override
		public Stuff at(int x, int y, int z) {
			reads++;
			return of.at(x, y, z);
		}

		@Override
		public int top(int x, int z) {
			reads++;
			return of.top(x, z);
		}

		@Override
		public int ground(int x, int z) {
			reads++;
			return of.ground(x, z);
		}

		@Override
		public boolean hides(int x, int y, int z) {
			reads++;
			return of.hides(x, y, z);
		}
	}
}
