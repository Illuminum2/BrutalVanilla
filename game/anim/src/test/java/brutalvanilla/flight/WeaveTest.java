package brutalvanilla.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.function.LongFunction;

/** Flying animals find their way through woods and over a stepped mountain. */
class WeaveTest {
	private static final double DT = 0.05;
	/** Ticks a trip takes, and between two looks. */
	private static final int MINUTE = 1200, LOOKS = 5;
	private static final int SEEDS = 4;

	private record Bird(String name, Airframe frame, double height) {
		@Override
		public String toString() {
			return name;
		}
	}

	private static final double WIDTH = 0.5;
	private static final Bird PARROT = new Bird("parrot",
					Airframe.of(1, 1, 0.18, 10.8, 20, 3, Airframe.Style.FLAPPER), 0.6),
			BAT = new Bird("bat", Airframe.of(0.005, 0.21, 0.0063, 5.2, 30, 8, Airframe.Style.FLAPPER), 0.5),
			GROUSE = new Bird("grouse", Airframe.of(4, 1.15, 0.19, 13, 6, 1.2, Airframe.Style.BURSTER), 0.7),
			HERON = new Bird("heron", Airframe.of(1.5, 1.75, 0.36, 7.7, 30, 3.5, Airframe.Style.FLAPPER), 1.1),
			EAGLE = new Bird("eagle", Airframe.of(4.5, 2.04, 0.6, 10, 30, 2.7, Airframe.Style.SOARER), 0.8);

	/** A flight through made-up land that stops at blocks as the game does. */
	private static final class Trip {
		final Bird bird;
		final Wood wood;
		final Flyer flyer;
		final Pilot pilot;
		final Outlook outlook;
		final boolean looks;
		double x, y, z, climb = Double.NEGATIVE_INFINITY;
		double lastX, lastZ;
		int ticks;
		/** Times it ran into something, ticks it did, and the most of those in a row. */
		int contacts, touching, held;
		private int lastHit = -10, row;
		double mostRoll;

		Trip(Bird bird, Wood wood, boolean looks, double x, double y, double z, double heading) {
			this.bird = bird;
			this.wood = wood;
			this.looks = looks;
			this.x = x;
			this.y = y;
			this.z = z;
			flyer = new Flyer(bird.frame);
			pilot = new Pilot(flyer, DT);
			outlook = new Outlook(flyer, pilot, WIDTH, bird.height);
			flyer.start(heading, bird.frame.cruise(), 0);
		}

		double room() {
			int block = (int) Math.floor(y - 0.01), lowest = block - 40;
			while (block > lowest && !wood.solid((int) Math.floor(x), block, (int) Math.floor(z))) {
				block--;
			}
			return y - block - 1;
		}

		void toward(double toX, double toY, double toZ) {
			double room = room();
			boolean another = Math.hypot(toX - lastX, toZ - lastZ) > 3;
			lastX = toX;
			lastZ = toZ;
			if (looks && (ticks % LOOKS == 0 || another)) {
				climb = outlook.look(wood, (east, south) -> true, x, y, z, new Outlook.Goal(toX, toY, toZ), room);
			}
			pilot.surroundings(0, room, climb, 0);
			pilot.toward(toX - x, toY - y, toZ - z, bird.frame.cruise(), 1);
			move();
		}

		private boolean taken(double atX, double atY, double atZ) {
			return wood.takes(atX, atY, atZ, WIDTH, bird.height);
		}

		private void move() {
			double dx = flyer.dx(), dy = flyer.dy(), dz = flyer.dz();
			double upward = taken(x, y + dy, z) ? 0 : dy, east = dx, south = dz;
			// The longer way first.
			if (Math.abs(dx) < Math.abs(dz)) {
				south = taken(x, y + upward, z + dz) ? 0 : dz;
				east = taken(x + dx, y + upward, z + south) ? 0 : dx;
			} else {
				east = taken(x + dx, y + upward, z) ? 0 : dx;
				south = taken(x + east, y + upward, z + dz) ? 0 : dz;
			}
			if (east != dx || upward != dy || south != dz) {
				contacts += lastHit < ticks - 5 ? 1 : 0;
				touching++;
				held = Math.max(held, ++row);
				lastHit = ticks;
				flyer.bumped(east, upward, south, DT);
			} else {
				row = 0;
			}
			x += east;
			y += upward;
			z += south;
			mostRoll = Math.max(mostRoll, Math.abs(flyer.bankRate()));
			ticks++;
		}
	}

	/** What came of a minute's flight from goal to goal in each of the lands. */
	private static final class Flights {
		int contacts, held, reached;
		double mostRoll;
		/** Seconds to the goals it reached, and those the straight way there would have taken. */
		double took, straight;

		double detour() {
			return took / straight;
		}
	}

	/** Goals 35 blocks and more apart, as high above the ground as {@code low} to {@code high}, among the trees. */
	private static Flights fly(Bird bird, LongFunction<Wood> lands, double low, double high) {
		var flights = new Flights();
		for (int seed = 0; seed < SEEDS; seed++) {
			Wood wood = lands.apply(seed);
			var random = new Random(seed);
			double[] from = place(wood, random, 60, low, low);
			var trip = new Trip(bird, wood, true, from[0], from[1], from[2], random.nextDouble() * 6);
			double[] to = null;
			double way = 0;
			int begun = 0;
			for (int i = 0; i < MINUTE; i++) {
				while (to == null || way < 35 && begun == i) {
					to = place(wood, random, 120, low, high);
					way = Math.hypot(to[0] - trip.x, to[2] - trip.z);
					begun = i;
				}
				trip.toward(to[0], to[1], to[2]);
				if (Math.hypot(to[0] - trip.x, to[2] - trip.z) < 2 && Math.abs(to[1] - trip.y) < 2) {
					flights.reached++;
					flights.straight += way / bird.frame.cruise();
					flights.took += (i + 1 - begun) * DT;
					to = null;
				}
			}
			flights.contacts += trip.contacts;
			flights.held = Math.max(flights.held, trip.held);
			flights.mostRoll = Math.max(flights.mostRoll, trip.mostRoll);
		}
		return flights;
	}

	private static double[] place(Wood wood, Random random, int wide, double low, double high) {
		while (true) {
			double x = random.nextInt(wide) - wide / 2 + 0.5, z = random.nextInt(wide) - wide / 2 + 0.5;
			double y = wood.ground((int) Math.floor(x), (int) Math.floor(z)) + low + random.nextDouble() * (high - low);
			if (!wood.takes(x, y - 1, z, 3, 3)) {
				return new double[] {x, y, z};
			}
		}
	}

	private static int mountain(int x, int z) {
		return (int) (12 + 10 * Math.sin(x * 0.09) * Math.cos(z * 0.07) + 6 * Math.sin((x + 2 * z) * 0.05));
	}

	@Test
	void aGamebirdGetsThroughADenseWood() {
		int contacts = 0;
		for (int apart : new int[] {5, 4}) {
			Flights flights = fly(GROUSE, seed -> new Wood((x, z) -> 1).trees(apart, seed), 2, 4);
			contacts += flights.contacts;
			assertTrue(flights.detour() < 3, apart + " apart takes " + flights.detour() + " times the straight way");
		}
		assertTrue(contacts <= 10, contacts + " contacts");
	}

	@Test
	void smallBirdsAndAHeronWeaveThroughAWood() {
		for (Bird bird : new Bird[] {PARROT, BAT, HERON}) {
			for (int apart : new int[] {8, 6, 5}) {
				Flights flights = fly(bird, seed -> new Wood((x, z) -> 1).trees(apart, seed), 2, 4);
				String which = bird + " with trunks " + apart + " apart: ";
				assertTrue(flights.contacts <= 3, which + flights.contacts + " contacts");
				assertTrue(flights.reached >= 3 * SEEDS, which + flights.reached + " goals reached");
				assertTrue(flights.detour() < 2, which + "takes " + flights.detour() + " times the straight way");
			}
		}
	}

	@Test
	void noneIsHeldByATrunkOrAStep() {
		for (Bird bird : new Bird[] {PARROT, BAT, GROUSE, HERON, EAGLE}) {
			Flights wood = fly(bird, seed -> new Wood((x, z) -> 1).trees(4, seed), 2, 4);
			Flights mountain = fly(bird, _ -> new Wood(WeaveTest::mountain), 2, 5);
			for (Flights flights : new Flights[] {wood, mountain}) {
				assertTrue(flights.held <= 40, bird + " was held for " + flights.held + " ticks");
				assertTrue(flights.contacts <= 4 * SEEDS, bird + " had " + flights.contacts + " contacts");
				assertTrue(flights.reached > SEEDS, bird + " reached " + flights.reached + " goals");
			}
		}
	}

	/** To and fro past 16 trees; in both of these woods it comes to a stop right beside a leaf. */
	@Test
	void anEagleStoppedBesideALeafDoesNotPushAgainstIt() {
		for (int seed : new int[] {176, 457}) {
			var random = new Random(seed);
			var land = new Wood((x, z) -> 1);
			for (int x = 3; x < 25; x += 6) {
				for (int z = 3; z < 25; z += 6) {
					land.ragged(x + random.nextInt(3) - 1, z + random.nextInt(3) - 1, random);
				}
			}
			var trip = new Trip(EAGLE, land, true, -4, 5, 12.5, -Math.PI / 2);
			int reached = 0;
			for (int i = 0; i < 900; i++) {
				double x = reached % 2 == 0 ? 29 : -4;
				trip.toward(x, 5, 12.5);
				if (Math.hypot(Math.hypot(trip.x - x, trip.z - 12.5), trip.y - 5) < 2.5) {
					reached++;
				}
			}
			assertTrue(trip.held <= 10, "in wood " + seed + " it was held for " + trip.held + " ticks");
			assertTrue(reached >= 2, "in wood " + seed + " it reached " + reached + " goals");
		}
	}

	/** Its feet a hair below the top of a row of blocks: the game holds it against them, so it has to rise or turn. */
	@Test
	void anEagleAHairBelowTheTopOfABlockDoesNotPushAgainstIt() {
		var land = new Wood((x, z) -> 1);
		for (int x = -3; x <= 5; x++) {
			land.set(x, 4, 10);
		}
		for (int side = -2; side <= 2; side++) {
			double heading = Math.PI + side * Math.PI / 8;
			var trip = new Trip(EAGLE, land, true, 2.5, 4.991, 11.3, heading);
			trip.flyer.start(heading, 1, 0);
			for (int i = 0; i < 100 && trip.z > 5; i++) {
				trip.toward(2.5, 4.991, -20);
			}
			assertTrue(trip.held <= 10, "heading " + heading + " it was held for " + trip.held + " ticks");
			assertTrue(trip.z <= 5, "heading " + heading + " it is still at " + trip.z);
		}
	}

	/** Its head right at the underside of a crown, where the game stops it: that crown is not in its way. */
	@Test
	void noneIsHeldWithItsHeadRightUnderACrown() {
		for (Bird bird : new Bird[] {PARROT, HERON, EAGLE}) {
			var land = new Wood((x, z) -> 1);
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					land.set(x, 6, z);
				}
			}
			// What it was on its way past.
			for (int x = -2; x <= 2; x++) {
				for (int y = 1; y < 6; y++) {
					land.set(x, y, 1);
				}
			}
			var trip = new Trip(bird, land, true, 0.5, 6 - bird.height, 0.7, 0);
			trip.flyer.start(0, 0, 0);
			for (int i = 0; i < 100 && trip.z < 8; i++) {
				trip.toward(0.5, 5, 30);
			}
			assertTrue(trip.held <= 10, bird + " was held for " + trip.held + " ticks");
			assertTrue(trip.z >= 8, bird + " is still at " + trip.z);
		}
	}

	@Test
	void itRollsNoFasterThanInTheOpen() {
		Flights open = fly(PARROT, _ -> new Wood((x, z) -> 1), 10, 14);
		Flights wood = fly(PARROT, seed -> new Wood((x, z) -> 1).trees(6, seed), 2, 4);
		assertTrue(wood.mostRoll < 1.1 * open.mostRoll, wood.mostRoll + " instead of " + open.mostRoll);
	}

	@Test
	void inTheOpenItFliesAsWithoutALook() {
		for (Bird bird : new Bird[] {PARROT, EAGLE}) {
			var land = new Wood((x, z) -> 1);
			var looks = new Trip(bird, land, true, 0, 15, 0, 1);
			var blind = new Trip(bird, land, false, 0, 15, 0, 1);
			for (int i = 0; i < 400; i++) {
				double x = i < 200 ? 40 : -30, z = i < 200 ? 30 : 10;
				looks.toward(x, 17, z);
				blind.toward(x, 17, z);
			}
			assertEquals(blind.x, looks.x, 1.0E-9);
			assertEquals(blind.y, looks.y, 1.0E-9);
			assertEquals(blind.z, looks.z, 1.0E-9);
		}
	}

	@Test
	void comingRightUpToAWallItTurnsAwayAndGoesRound() {
		for (Bird bird : new Bird[] {PARROT, GROUSE, EAGLE}) {
			var land = new Wood((x, z) -> z >= 3 && z <= 4 && Math.abs(x) < 12 ? 30 : 1);
			var trip = new Trip(bird, land, true, 0.5, 4, 0.5, 0);
			boolean there = false;
			for (int i = 0; i < 600 && !there; i++) {
				trip.toward(0.5, 4, 20.5);
				there = Math.hypot(trip.x - 0.5, trip.z - 20.5) < 2;
			}
			assertTrue(trip.held <= 10, bird + " was held for " + trip.held + " ticks");
			assertTrue(there, bird + " is still at " + trip.x + " " + trip.y + " " + trip.z);
		}
	}

	@Test
	void outOfAYardItGoesOverTheWall() {
		for (Bird bird : new Bird[] {PARROT, BAT, GROUSE, HERON, EAGLE}) {
			var land = new Wood((x, z) -> Math.max(Math.abs(x), Math.abs(z)) == 13 ? 13 : 1);
			var trip = new Trip(bird, land, true, 0.5, 4, 0.5, 0);
			boolean there = false;
			for (int i = 0; i < 900 && !there; i++) {
				trip.toward(30.5, 6, 0.5);
				there = Math.hypot(trip.x - 30.5, trip.z - 0.5) < 2 && Math.abs(trip.y - 6) < 2;
			}
			assertTrue(there, bird + " is still at " + trip.x + " " + trip.y + " " + trip.z);
			assertTrue(trip.held <= 10, bird + " was held for " + trip.held + " ticks");
		}
	}

	@Test
	void itDivesOnlyOnAFreeLine() {
		var flyer = new Flyer(EAGLE.frame);
		var pilot = new Pilot(flyer, DT);
		flyer.start(0, EAGLE.frame.cruise(), 0);
		assertTrue(pilot.divesFree(0, -20, 28, 24, 1.4, (_, _, _) -> true), "waits with nothing in its way");
		assertFalse(pilot.divesFree(0, -20, 28, 24, 1.4, (_, y, z) -> z < 20 || z > 22 || y > -8), "dives into what stands there");
		assertFalse(pilot.divesFree(0, -20, -28, 24, 1.4, (_, _, _) -> true), "dives at what lies behind it");
	}
}
