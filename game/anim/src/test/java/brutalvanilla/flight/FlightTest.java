package brutalvanilla.flight;

import static brutalvanilla.flight.Airframe.square;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.DoubleBinaryOperator;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The laws a flight keeps whatever is asked of it, and that the pilot gets birds of two kinds where they want to go. */
class FlightTest {
	private static final double DT = 0.05;
	private static final double NONE = Double.NEGATIVE_INFINITY;
	private static final Airframe EAGLE = Airframe.of(4.5, 2.1, 0.6, 10.0, 30, 2.7, Airframe.Style.SOARER);
	private static final Airframe CHICKEN = Airframe.of(2, 0.75, 0.12, 4.3, 3, 0.15, Airframe.Style.BURSTER);
	private static final Airframe HERON = Airframe.of(1.5, 1.75, 0.36, 7.7, 30, 3.5, Airframe.Style.FLAPPER);
	private static final Airframe[] BIRDS = {EAGLE, HERON};

	/** A bird, its pilot and where it is. */
	private static final class Flight {
		final Flyer flyer;
		final Pilot pilot;
		double x;
		double y;
		double z;
		double time;
		double beats;
		double lowest;

		Flight(Airframe frame, double height) {
			flyer = new Flyer(frame);
			pilot = new Pilot(flyer, DT);
			y = height;
			lowest = height;
			look(0);
		}

		void look(double risingAir) {
			pilot.surroundings(risingAir, y, NONE, 0);
		}

		void moved() {
			x += flyer.dx();
			y += flyer.dy();
			z += flyer.dz();
			time += DT;
			beats += flyer.power() > 0.05 ? flyer.beatRate() * DT : 0;
			lowest = Math.min(lowest, y);
		}

		/** Flies to land there; whether its feet reached the spot. */
		boolean land(double toX, double toY, double toZ) {
			for (double end = time + 60; time < end; ) {
				look(0);
				pilot.land(toX - x, toY - y, toZ - z, Double.NEGATIVE_INFINITY, flyer.frame().cruise(), 0.8);
				moved();
				if (Math.hypot(toX - x, toZ - z) < 0.25 && Math.abs(toY - y) < 0.25) {
					return true;
				}
			}
			return false;
		}
	}

	@Test
	void withoutBeatsTheEnergyNeverRises() {
		for (Airframe frame : BIRDS) {
			Flyer flyer = new Flyer(frame);
			flyer.start(0, frame.cruise(), 0);
			double height = 0;
			double energy = flyer.speedHeight();
			for (int i = 0; i < 2000; i++) {
				double t = i * DT;
				flyer.fly(Math.sin(t), 1 + 1.5 * Math.sin(0.7 * t), 0, Math.max(0, Math.sin(0.3 * t)),
						Math.max(0, Math.cos(0.4 * t)), 0, DT);
				height += flyer.dy();
				double now = height + flyer.speedHeight();
				// A thousandth of a block for the step's own error.
				assertTrue(now <= energy + 1.0E-3, "gained " + (now - energy) + " at " + t);
				energy = now;
			}
		}
	}

	@Test
	void glidesAsFlatAsItsWingsAllow() {
		for (Airframe frame : BIRDS) {
			Flight flight = new Flight(frame, 0);
			flight.flyer.start(0, frame.cruise(), 0);
			for (int i = 0; i < 1200; i++) {
				// Holds the angle of its flattest glide.
				double off = -Math.atan(1 / frame.glideRatio()) - flight.flyer.climb();
				flight.flyer.fly(0, 1 + 2 * off, 0, 0, 0, 0, DT);
				flight.moved();
			}
			double lost = -flight.y + frame.cruise() * frame.cruise() / (2 * Airframe.GRAVITY)
					- flight.flyer.speedHeight();
			assertEquals(frame.glideRatio(), flight.z / lost, 0.12 * frame.glideRatio());
		}
	}

	@Test
	void theRealSpeedsOfAGoldenEagleComeOut() {
		// Scaled to the speed it has in life, the numbers must be of a real eagle's size.
		Airframe real = Airframe.of(4.5, 2.1, 0.6, 14, 30, 2.7, Airframe.Style.SOARER);
		assertEquals(8.6, real.stall(), 0.5);
		assertTrue(real.glideRatio() > 12 && real.glideRatio() < 20, "glide " + real.glideRatio());
		assertTrue(real.beatRate() > 2 && real.beatRate() < 4, "beats " + real.beatRate());
	}

	@Test
	void tooSlowItStallsDropsItsNoseAndFliesAgain() {
		for (Airframe frame : BIRDS) {
			Flight flight = new Flight(frame, 30);
			flight.flyer.start(0, 0.7 * frame.stall(), 0);
			double stalled = 0;
			for (int i = 0; i < 10; i++) {
				// Pulls up although it is too slow.
				flight.flyer.fly(0, 1.5, 0, 0, 0, 0, DT);
				flight.moved();
				stalled = Math.max(stalled, flight.flyer.stall());
			}
			assertTrue(stalled > 0.3, "stall " + stalled);
			double steepest = 0;
			for (int i = 0; i < 80; i++) {
				flight.look(0);
				flight.pilot.toward(0, 0, 100, frame.cruise(), 0);
				flight.moved();
				steepest = Math.min(steepest, flight.flyer.climb());
			}
			assertTrue(steepest < Math.toRadians(-20), "nose " + Math.toDegrees(steepest));
			assertTrue(flight.flyer.stall() < 0.05 && flight.flyer.speed() > frame.stall());
			assertTrue(flight.lowest > 20, "fell to " + flight.lowest);
		}
	}

	/** Power it needs to hold its height and speed: straight on, or round a circle. */
	private static double powerFor(Airframe frame, double radius) {
		Flight flight = new Flight(frame, 50);
		flight.flyer.start(0, frame.cruise(), 0);
		double power = 0;
		int counted = 0;
		for (int i = 0; i < 1600; i++) {
			flight.look(0);
			if (radius == 0) {
				flight.pilot.toward(0, 50 - flight.y, 1000, frame.cruise(), 1);
			} else {
				flight.pilot.circle(radius - flight.x, 50 - flight.y, 50 - flight.y, -flight.z, radius, -1, frame.cruise(), 1);
			}
			flight.moved();
			if (i >= 400) {
				power += flight.flyer.power();
				counted++;
			}
		}
		assertEquals(50, flight.y, 2.5);
		return power / counted;
	}

	@Test
	void tighterCirclesCostMoreBeats() {
		for (Airframe frame : BIRDS) {
			double level = powerFor(frame, 0);
			double wide = powerFor(frame, 20);
			double tight = powerFor(frame, 7);
			assertTrue(level > 0 && level < wide && wide < tight, level + " " + wide + " " + tight);
		}
	}

	@Test
	void risingAirCarriesACircleWithoutBeats() {
		Flight flight = new Flight(EAGLE, 30);
		flight.flyer.start(0, EAGLE.cruise(), 0);
		double steepestBank = 0;
		for (int i = 0; i < 1200; i++) {
			flight.look(1.15 * EAGLE.cruise() / EAGLE.glideRatio());
			flight.pilot.circle(16 - flight.x, 28 - flight.y, 32 - flight.y, -flight.z, 16, -1, EAGLE.cruise(), 0.6);
			flight.moved();
			steepestBank = Math.max(steepestBank, Math.abs(flight.flyer.bank()));
		}
		assertEquals(0, flight.beats);
		assertEquals(30, flight.y, 4);
		assertEquals(16, Math.hypot(16 - flight.x, flight.z), 1);
		assertTrue(steepestBank > Math.toRadians(15), "leans into the turn");
	}

	@Test
	void fromACliffItGlidesFromTheGroundItBeats() {
		for (Airframe frame : BIRDS) {
			Flight cliff = new Flight(frame, 30);
			cliff.pilot.leap(0, 2.2, 0.8, -10, 100, 0);
			Flight ground = new Flight(frame, 0);
			ground.pilot.leap(0, 2.6, 3.1, 10, 100, 0);
			for (int i = 0; i < 50; i++) {
				cliff.look(0);
				cliff.pilot.toward(0, -10, 60 - cliff.z, frame.cruise(), 0.8);
				cliff.moved();
				ground.look(0);
				ground.pilot.toward(0, 10 - ground.y, 60 - ground.z, frame.cruise(), 0.8);
				ground.moved();
			}
			assertEquals(0, cliff.beats);
			assertTrue(cliff.y < 30 && cliff.flyer.speed() > frame.stall());
			assertTrue(ground.beats > 2, "beats " + ground.beats);
			assertTrue(ground.lowest >= 0 && ground.y > 1, "height " + ground.y + ", lowest " + ground.lowest);
		}
	}

	@Test
	void dropsOffACliffForSpeedBeforeItClimbs() {
		for (Airframe frame : BIRDS) {
			Flight flight = new Flight(frame, 20);
			flight.pilot.leap(0, 2.2, 0.8, 10, 100, 1);
			double fastest = 0;
			for (int i = 0; i < 120; i++) {
				flight.look(0);
				flight.pilot.toward(0, 30 - flight.y, 80 - flight.z, frame.cruise(), 0.8);
				flight.moved();
				if (flight.y == flight.lowest) {
					fastest = flight.flyer.speed();
				}
			}
			assertTrue(flight.lowest < 18, "fell to " + flight.lowest);
			assertTrue(flight.lowest > 1, "pulled out at " + flight.lowest);
			assertTrue(fastest > 0.9 * frame.cruise(), "came out of it at " + fastest);
			assertTrue(flight.y > flight.lowest + 1, "and up again, " + flight.y);
		}
	}

	@Test
	void aGamebirdBurstsUpSteeplyThenFlattensOut() {
		Airframe capercaillie = Airframe.of(4, 1.15, 0.19, 13, 6, 1.2, Airframe.Style.BURSTER);
		Flight flight = new Flight(capercaillie, 0);
		flight.pilot.leap(0, 2.6, 3.1, 8, 100, 0);
		while (flight.y < 5 && flight.time < 10) {
			flight.look(0);
			flight.pilot.toward(-flight.x, 8 - flight.y, 60 - flight.z, capercaillie.cruise(), 1);
			flight.moved();
		}
		assertTrue(flight.z < 12, "5 up only after " + flight.z + " blocks");
		double low = flight.z;
		while (flight.z < low + 20 && flight.time < 20) {
			flight.look(0);
			flight.pilot.toward(-flight.x, 8 - flight.y, 60 - flight.z, capercaillie.cruise(), 1);
			flight.moved();
		}
		assertTrue(flight.y > 5 && flight.y < 9, "at " + flight.y);
		assertTrue(flight.flyer.speed() > 10, "speed " + flight.flyer.speed());
	}

	@Test
	void startsHardAndStraightAndTurnsGentlyWhileItIsLow() {
		for (Airframe frame : BIRDS) {
			Flight flight = new Flight(frame, 0);
			flight.pilot.leap(0, 2.6, 3.1, 30, 100, 0);
			double steepest = 0;
			for (int i = 0; i < 1200 && flight.y < 6; i++) {
				flight.look(0);
				flight.pilot.circle(16 - flight.x, 30 - flight.y, 40 - flight.y, -flight.z, 16, -1, frame.cruise(), 0.5);
				flight.moved();
				steepest = Math.max(steepest, Math.abs(flight.flyer.bank()));
				if (i == 38) {
					assertEquals(0, flight.x, 0.1);
					assertTrue(flight.flyer.power() > 0.9, "power " + flight.flyer.power());
				}
			}
			assertTrue(flight.y >= 6 && flight.time < 8, "at " + flight.y + " after " + flight.time + " s");
			assertTrue(steepest < Math.toRadians(25), "leans " + Math.toDegrees(steepest));
		}
	}

	@Test
	void travelsAtAHeightOnALongWay() {
		Flight flight = new Flight(HERON, 0);
		flight.pilot.leap(0, 2.6, 3.1, 0, 100, 0);
		double highest = 0;
		double high = 0;
		while (flight.time < 60 && Math.hypot(flight.x, 120 - flight.z) > 0.25) {
			flight.look(0);
			flight.pilot.land(-flight.x, -flight.y, 120 - flight.z, 12 - flight.y, HERON.cruise(), 0.8);
			flight.moved();
			highest = Math.max(highest, flight.y);
			high += flight.y > 9 ? DT : 0;
		}
		assertTrue(flight.time < 25, "took " + flight.time + " s");
		assertEquals(12, highest, 1.5);
		assertTrue(high > 4, "up there for " + high + " s");
	}

	@Test
	void aSoarerWindsUpOnRisingAirWithoutBeats() {
		Flight flight = new Flight(EAGLE, 20);
		flight.flyer.start(0, EAGLE.cruise(), 0);
		while (flight.time < 60 && flight.y < 50) {
			flight.look(EAGLE.cruise() / EAGLE.glideRatio() + 2);
			flight.pilot.toward(-flight.x, 55 - flight.y, 30 - flight.z, EAGLE.cruise(), 0.8);
			flight.moved();
		}
		assertTrue(flight.y >= 50, "came to " + flight.y);
		assertTrue(flight.beats < 6, "beats " + flight.beats);
	}

	@Test
	void rollsOntoACircleOnceAndStays() {
		for (Airframe frame : BIRDS) {
			for (double out : new double[] {2, 16, 50}) {
				Flight flight = new Flight(frame, 30);
				flight.flyer.start(0, frame.cruise(), 0);
				double steepest = 0;
				for (int i = 0; i < 800; i++) {
					flight.look(2);
					flight.pilot.circle(out - flight.x, -5, 5, -flight.z, 16, -1, frame.cruise(), 0.6);
					flight.moved();
					double bank = -flight.flyer.bank();
					steepest = Math.max(steepest, bank);
					assertTrue(bank > Math.toRadians(-12), "leans the wrong way by " + Math.toDegrees(-bank) + " from " + out);
				}
				double held = -flight.flyer.bank();
				assertEquals(16, Math.hypot(out - flight.x, flight.z), 1.5);
				assertTrue(steepest < held + Math.toRadians(16), "swings to " + Math.toDegrees(steepest) + " from " + out);
			}
		}
	}

	@Test
	void divesOntoStandingAndRunningPrey() {
		double reach = 1.4;
		double dive = 24;
		for (double above : new double[] {17, 19, 22}) {
			for (double slope : new double[] {1.3, 1.5, 1.7}) {
				for (double off : new double[] {-15, 0, 15}) {
					for (double runs : new double[] {0, 5}) {
						Flight flight = new Flight(EAGLE, above);
						double preyX = 0;
						double preyZ = slope * above;
						double lead = Math.min(1.5, Math.hypot(above, preyZ) / (dive / 2));
						flight.flyer.start(Math.atan2(-runs * lead, preyZ) + Math.toRadians(off), EAGLE.cruise(), 0.3);
						double nearest = above;
						while (nearest > reach && flight.y > 0 && flight.time < 6) {
							double away = Math.hypot(Math.hypot(preyX - flight.x, preyZ - flight.z), flight.y);
							lead = Math.min(1.5, away / Math.max(dive / 2, flight.flyer.speed()));
							flight.look(0);
							flight.pilot.dive(preyX + runs * lead - flight.x, -flight.y, preyZ - flight.z, dive);
							flight.moved();
							preyX += runs * DT;
							nearest = Math.min(nearest,
									Math.hypot(Math.hypot(preyX - flight.x, preyZ - flight.z), flight.y));
						}
						assertTrue(nearest <= reach, "passes " + nearest + " from its prey, from " + above + " up, "
								+ preyZ + " across, " + off + " degrees off, at one that runs " + runs);
					}
				}
			}
		}
	}

	@Test
	void roamsFromPatchToPatchNearItsPlace() {
		Roaming roaming = new Roaming(new Random(7), 16);
		int patches = 0;
		double x = 0;
		double z = 0;
		for (double t = 0; t < 600; t += DT) {
			double oldX = roaming.x();
			double oldRadius = roaming.radius();
			// It always gets to the patch it is sent to.
			boolean another = roaming.step(-x, -z, DT);
			patches += another ? 1 : 0;
			assertTrue(another || oldX == roaming.x() && Math.abs(roaming.radius() - oldRadius) < 0.1, "wanders in between");
			assertTrue(Math.hypot(roaming.x(), roaming.z()) < 1.5 * 16 && roaming.radius() > 8 && roaming.radius() < 28);
			assertTrue(roaming.bottom() < roaming.top());
			x = roaming.x();
			z = roaming.z();
		}
		assertTrue(patches >= 600 / 50 && patches <= 600 / 18, patches + " patches");
	}

	/** Off the ground, to one that circles low or high over it: its climb away ends, and it has the bank and the speed to join. */
	@Test
	void comesUpToAnotherThatSoars() {
		Airframe frame = Airframe.of(8, 2.55, 1, 11, 15, 1.4, Airframe.Style.SOARER);
		for (double height : new double[]{4, 8, 30}) {
			for (double rises : new double[]{0, 0.6}) {
				for (int seed = 0; seed < 24; seed++) {
					comesUpTo(frame, height, rises, seed);
				}
			}
		}
	}

	private static void comesUpTo(Airframe frame, double height, double rises, int seed) {
		Random random = new Random(seed);
		double radius = 1.3 * square(frame.cruise()) / (Airframe.GRAVITY * Math.tan(Math.toRadians(27)));
		Flight leads = new Flight(frame, height), follows = new Flight(frame, 0);
		leads.flyer.start(6 * random.nextDouble(), frame.cruise(), 0);
		follows.x = 8 * random.nextDouble();
		follows.z = 8 * random.nextDouble();
		follows.look(0);
		follows.pilot.leap(6 * random.nextDouble(), 3, 2, height, 30, 0);
		int side = seed % 2 == 0 ? 1 : -1;
		for (double t = 0; t < 60; t += DT) {
			leads.look(rises);
			leads.pilot.circle(-leads.x, height - leads.y, height + 10 - leads.y, -leads.z, radius, side,
					frame.cruise(), 0.6);
			leads.moved();
			follows.look(rises);
			follows.pilot.along(leads.x - follows.x, leads.y - follows.y, leads.z - follows.z,
					leads.flyer.dx() / DT, leads.flyer.dy() / DT, leads.flyer.dz() / DT,
					leads.flyer.bend() * leads.flyer.forward(), 1.35 * frame.cruise(), 1);
			follows.moved();
			double off = Math.hypot(Math.hypot(leads.x - follows.x, leads.z - follows.z), leads.y - follows.y);
			assertTrue(t < 30 || off < 30, off + " off its place at " + t + ", " + height + " up in air that rises "
					+ rises + ", seed " + seed);
		}
	}

	@Test
	void keepsItsPlaceByAnotherThatSoars() {
		for (Airframe frame : BIRDS) {
			for (int seed = 0; seed < 24; seed++) {
				Random random = new Random(seed);
				double radius = square(frame.cruise()) / (Airframe.GRAVITY * Math.tan(Math.toRadians(27)));
				Roaming roaming = new Roaming(random, radius);
				Flight leads = new Flight(frame, 60), follows = new Flight(frame, 55 + 10 * random.nextDouble());
				leads.flyer.start(6 * random.nextDouble(), frame.cruise(), 0);
				follows.flyer.start(6 * random.nextDouble(), frame.cruise(), 0);
				follows.x = 30 * (random.nextDouble() - 0.5);
				follows.z = 30 * (random.nextDouble() - 0.5);
				int side = seed % 2 == 0 ? 1 : -1;
				int near = 0, steps = 0;
				double bank = 0, rolling = 0;
				String of = "seed " + seed + " of span " + frame.span();
				for (double t = 0; t < 180; t += DT) {
					if (roaming.step(-leads.x, -leads.z, DT)) {
						side = -side;
					}
					double rises = roaming.inside(-leads.x, -leads.z) ? 1.2 : 0;
					leads.look(rises);
					double up = 60 - leads.y;
					leads.pilot.circle(roaming.x() - leads.x, up + roaming.bottom(), up + roaming.top(),
							roaming.z() - leads.z, roaming.radius(), side, frame.cruise(), 0.6);
					leads.moved();
					follows.look(rises);
					follows.pilot.along(leads.x - follows.x, leads.y - follows.y, leads.z - follows.z,
							leads.flyer.dx() / DT, leads.flyer.dy() / DT, leads.flyer.dz() / DT,
							leads.flyer.bend() * leads.flyer.forward(), 1.35 * frame.cruise(), 1);
					follows.moved();
					if (t > 30) {
						double off = Math.hypot(Math.hypot(leads.x - follows.x, leads.z - follows.z), leads.y - follows.y);
						// Wider only for the moment in which the other rolls into a new circle.
						assertTrue(off < 15, of + ": " + off + " off its place at " + t);
						near += off < 4 ? 1 : 0;
						steps++;
						double roll = (follows.flyer.bank() - bank) / DT;
						assertTrue(steps < 3 || Math.abs(roll - rolling) < 0.5, of + " jerks at " + t);
						rolling = roll;
						assertTrue(Math.abs(follows.flyer.bank()) < Math.toRadians(45),
								of + " leans " + Math.toDegrees(follows.flyer.bank()) + " at " + t);
					}
					bank = follows.flyer.bank();
				}
				assertTrue(near > 0.75 * steps, of + ": by its place for " + near + " of " + steps);
			}
		}
	}

	@Test
	void landsOnTheSpotSlowlyFromWhereverItComes() {
		double[][] spots = {{22, 8, 30}, {0, 1, 45}, {3, 6, -5}, {6, 25, 12}, {-14, 0, 2}};
		for (Airframe frame : BIRDS) {
			for (double[] spot : spots) {
				Flight flight = new Flight(frame, 3);
				flight.flyer.start(0, frame.cruise(), 0);
				assertTrue(flight.land(spot[0], spot[1], spot[2]), "reached " + spot[1]);
				assertTrue(flight.flyer.speed() < 2.2, "speed " + flight.flyer.speed());
				assertTrue(flight.lowest > -0.3, "lowest " + flight.lowest);
			}
		}
	}

	@Test
	void noAngleEverJumps() {
		// Goals thrown about at random moments, landings among them; the worst a pilot can be asked.
		DoubleBinaryOperator turned = (from, to) -> Math.abs(Math.IEEEremainder(to - from, 2 * Math.PI));
		for (Airframe frame : BIRDS) {
			Flight flight = new Flight(frame, 25);
			flight.pilot.leap(0, 2.2, 0.8, 1, 100, 0);
			double bank = 0;
			double rolling = 0;
			double heading = 0;
			for (int i = 0; i < 4000; i++) {
				double part = Math.floor(i / 70.0);
				double toX = 25 * Math.sin(part * 2.4);
				double toZ = 25 * Math.cos(part * 1.7);
				double toY = 25 + 8 * Math.sin(part);
				flight.look(0);
				if (part % 3 == 0) {
					flight.pilot.land(toX - flight.x, toY - flight.y, toZ - flight.z,
							Double.NEGATIVE_INFINITY, frame.cruise(), 1);
				} else {
					flight.pilot.toward(toX - flight.x, toY - flight.y, toZ - flight.z, frame.cruise(), 1);
				}
				flight.moved();
				double roll = (flight.flyer.bank() - bank) / DT;
				assertTrue(Math.abs(roll) < 1.7, "rolls at " + roll);
				assertTrue(Math.abs(roll - rolling) < 0.5, "roll jerks by " + (roll - rolling));
				assertTrue(turned.applyAsDouble(heading, flight.flyer.heading()) / DT < 6, "heading at " + i);
				bank = flight.flyer.bank();
				rolling = roll;
				heading = flight.flyer.heading();
			}
		}
	}

	/** Seconds of full beats straight on at its cruise, all else put into height: what it wins or loses. */
	private static double climbs(Flyer flyer, int seconds) {
		double height = 0;
		for (int i = 0; i < seconds / DT; i++) {
			flyer.fly(0, Math.clamp(flyer.speed() / CHICKEN.cruise(), 0.5, 1.5), 1, 0, 0, 0, DT);
			height += flyer.dy();
		}
		return height;
	}

	@Test
	void aChickensBurstIsSoonSpentAndComesBackWithRest() {
		Flyer chicken = new Flyer(CHICKEN);
		chicken.start(0, CHICKEN.cruise(), 0);
		assertTrue(climbs(chicken, 3) > 2, "its burst does not lift it");
		climbs(chicken, 5);
		assertTrue(climbs(chicken, 5) < -1, "spent, it still climbs");
		assertEquals(CHICKEN.sustained(), chicken.strength(), 0.05);
		chicken.rest(30);
		assertEquals(1, chicken.strength(), 1.0E-6);
	}

	@Test
	void anEagleBeatsOnAtACalmEffortForEver() {
		Flyer eagle = new Flyer(EAGLE);
		eagle.start(0, EAGLE.cruise(), 0);
		for (int i = 0; i < 300 / DT; i++) {
			eagle.fly(0, 1, 0.6, 0, 0, 0, DT);
		}
		assertEquals(1, eagle.strength(), 1.0E-6);
	}

	/**
	 * Turning away from a line ahead, a bird needs less room to the side it leans to, and never more than was reckoned:
	 * up to 10 blocks less.
	 */
	@Test
	void aTurnAwayIsReckonedWithTheRollItTakes() {
		for (Airframe frame : BIRDS) {
			double right = roomToTurn(frame, 1);
			double left = roomToTurn(frame, -1);
			assertTrue(right + 2 < left, "right " + right + ", left " + left);
			for (int side : new int[]{1, -1}) {
				Flight flight = leaning(frame);
				double farthest = 0;
				while (flight.time < 6) {
					flight.pilot.surroundings(0, flight.y, NONE, side);
					flight.pilot.toward(0, 0, 100, frame.cruise(), 1);
					flight.moved();
					farthest = Math.max(farthest, flight.z);
				}
				double room = side > 0 ? right : left;
				assertTrue(farthest < room && farthest > room - 10, "side " + side + ": " + farthest + " of " + room);
			}
		}
	}

	private static double roomToTurn(Airframe frame, int side) {
		double room = 0;
		while (true) {
			double line = room += 0.25;
			if (leaning(frame).pilot.envelope().turnsAway(side, 0, 0, (x, z) -> z < line) == Integer.MAX_VALUE) {
				return room;
			}
		}
	}

	/** Heading south in a turn to the right. */
	private static Flight leaning(Airframe frame) {
		var flight = new Flight(frame, 60);
		flight.flyer.start(0, frame.cruise(), 0);
		while (flight.flyer.bank() < 0.6) {
			flight.flyer.fly(0.8, 1.2, 0.5, 0, 0, 0, DT);
		}
		return flight;
	}
}
