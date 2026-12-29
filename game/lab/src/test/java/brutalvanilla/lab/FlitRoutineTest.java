package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.FlitGround;
import brutalvanilla.kit.FlitRoutine;
import brutalvanilla.kit.FlitRoutine.Airborne;
import brutalvanilla.kit.FlitRoutine.Choice;
import brutalvanilla.kit.FlitRoutine.Flit;
import brutalvanilla.kit.FlitRoutine.Hawk;
import brutalvanilla.kit.FlitRoutine.Now;
import brutalvanilla.kit.FlitRoutine.Rest;
import brutalvanilla.kit.FlitRoutine.Where;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.GroundPlan.Recovery;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The choices of an animal that lives on the wing (#449), with the common pipistrelle's plan as merged. No world. */
class FlitRoutineTest {
	// What tools/flit_plan.py writes for mobs/common_pipistrelle.
	static final FlitRoutine BAT = new FlitRoutine(new Flit("wander", 32),
			new Hawk("hawk_insects", 0.3, new Duration(400, 1200)),
			new Rest(new Action("sleep", "roost", new Duration(1200, 6000)), 0.6, "roost", false,
					new Recovery(20, 200)),
			new Airborne("get_airborne", 1, 5, 20));

	private static FlitRoutine.Decision choose(Where where, double hunger, double tired, boolean day) {
		return BAT.choose(new Now(where, hunger, tired, day, true, false));
	}

	@Test
	void itComesDownWornOutFarFromItsRoostAndCrawlsIdleOnTheGround() {
		var ground = new FlitGround(new FlitGround.Crawl("crawl", 2, 0.17F),
				new FlitGround.ComeDown("come_down", 0.85, 48, 3, 10));
		var flying = choose(Where.AIR, 0, 0.9, false);
		assertEquals(Choice.COME_DOWN, ground.choose(flying, Where.AIR, 0.9, 49).choice());
		assertEquals(flying, ground.choose(flying, Where.AIR, 0.9, 48));
		assertEquals(flying, ground.choose(flying, Where.AIR, 0.85, 49));
		var down = choose(Where.GROUND, 0, 0, false);
		assertEquals(Choice.CRAWL, ground.choose(down, Where.GROUND, 0, 5).choice());
		var up = BAT.choose(new Now(Where.GROUND, 0, 0, false, true, true));
		assertEquals(up, ground.choose(up, Where.GROUND, 0, 5));
	}

	@Test
	void byNightItFlitsAndHawksInsectsWhenHungry() {
		var idle = choose(Where.AIR, 0.3, 0.1, false);
		assertEquals(Choice.FLIT, idle.choice());
		assertEquals("wander", idle.behaviour());
		var hungry = choose(Where.AIR, 0.31, 0.1, false);
		assertEquals(Choice.HAWK, hungry.choice());
		assertEquals("hawk_insects", hungry.behaviour());
	}

	/** {@code any [tired, day]}: by day it roosts even hungry; by night the stronger drive wins. */
	@Test
	void itGoesToItsRoostTiredOrByDay() {
		assertEquals(Choice.TO_ROOST, choose(Where.AIR, 0.9, 0.0, true).choice());
		assertEquals(Choice.TO_ROOST, choose(Where.AIR, 0.1, 0.7, false).choice());
		assertEquals(Choice.TO_ROOST, choose(Where.AIR, 0.7, 0.8, false).choice());
		assertEquals(Choice.HAWK, choose(Where.AIR, 0.8, 0.7, false).choice());
		assertEquals(Choice.REST, choose(Where.ROOST, 0.9, 0.0, true).choice());
		assertEquals(Choice.REST, choose(Where.ROOST, 0.1, 0.7, false).choice());
	}

	@Test
	void restedByNightItLeavesItsRoost() {
		assertEquals(Choice.FLIT, choose(Where.ROOST, 0.1, 0.0, false).choice());
		assertEquals(Choice.HAWK, choose(Where.ROOST, 0.5, 0.0, false).choice());
	}

	@Test
	void withItsRoostOutOfReachItStaysOnTheWing() {
		var d = BAT.choose(new Now(Where.AIR, 0.1, 0.9, true, false, false));
		assertEquals(Choice.FLIT, d.choice());
		assertTrue(d.reason().contains("roost is out of reach"), d.reason());
		assertEquals(Choice.HAWK, BAT.choose(new Now(Where.AIR, 0.5, 0.9, true, false, false)).choice());
	}

	/** On the ground nothing but {@code get_airborne} runs: hawking and wandering start in the air only. */
	@Test
	void onTheGroundItOnlyGetsUpAgain() {
		assertNull(choose(Where.GROUND, 0.9, 0.9, true).choice());
		var up = BAT.choose(new Now(Where.GROUND, 0.9, 0.9, true, true, true));
		assertEquals(Choice.TAKE_OFF, up.choice());
		assertEquals("get_airborne", up.behaviour());
	}

	@Test
	void itsPointsKeepTheirDistances() {
		var random = new Random(7);
		for (int i = 0; i < 200; i++) {
			double[] flit = BAT.flitTarget(random, 100, -50);
			assertTrue(Math.hypot(flit[0] - 100, flit[2] + 50) <= 32, "within range of its roost");
			assertTrue(flit[1] >= FlitRoutine.LOW && flit[1] <= FlitRoutine.HIGH, "height " + flit[1]);
			double[] up = BAT.airborneTarget(random, 0, 0);
			double away = Math.hypot(up[0], up[2]);
			assertTrue(away >= 5 - 1e-9 && away <= 20 + 1e-9, "distance " + away);
			double[] home = BAT.homewardTarget(random, 0, 0, 60, -80);
			double nearer = 100 - Math.hypot(home[0] - 60, home[2] + 80);
			assertTrue(nearer >= 5 - 1e-9 && nearer <= 20 + 1e-9, "tired, straight towards its roost: " + nearer);
		}
	}

	@Test
	void invalidPlanDataNamesItsKey() {
		assertTrue(assertThrows(IllegalArgumentException.class, () -> new Flit("wander", 0)).getMessage()
				.contains("wander.range"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> new Airborne("up", 0, 5, 20)).getMessage()
				.contains("up.starts.now_and_then"));
		assertTrue(assertThrows(IllegalArgumentException.class, () -> new Airborne("up", 1, 20, 5)).getMessage()
				.contains("up.distance"));
	}
}
