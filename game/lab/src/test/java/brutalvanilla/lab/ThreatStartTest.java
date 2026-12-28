package brutalvanilla.lab;

import static brutalvanilla.kit.ThreatStart.all;
import static brutalvanilla.kit.ThreatStart.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundPlan.Response;
import brutalvanilla.kit.ThreatStart;
import brutalvanilla.kit.ThreatStart.Facts;
import brutalvanilla.lab.gen.AddaxPlan;
import brutalvanilla.lab.gen.BadgerPlan;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.CommonOstrichPlan;
import brutalvanilla.lab.gen.DomesticSheepPlan;
import brutalvanilla.lab.gen.GoblinPlan;
import brutalvanilla.lab.gen.HorsePlan;
import brutalvanilla.lab.gen.ThreeBandedArmadilloPlan;
import brutalvanilla.lab.gen.WhiteRhinocerosPlan;
import brutalvanilla.lab.gen.WildBoarPlan;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which response a threat gets in a plan with a flee beside a warn or defend, or with two (the owner on #385). */
class ThreatStartTest {
	private static final int NEVER = Integer.MAX_VALUE / 2;
	private static final double NONE = Double.POSITIVE_INFINITY;
	private static final double WOLF = 40, MAMMOTH = 6000;

	private static Facts facts(double distance, int sinceHurt, double mass, boolean young) {
		return new Facts(distance, sinceHurt, false, 0, 0.5, mass, false, young, NONE);
	}

	private static Response respond(GroundPlan plan, Facts facts) {
		return plan.respond(facts, 0, false, false);
	}

	@Test
	void theMostSpecificAlternativeCounts() {
		ThreatStart starts = any(all(ThreatStart.within(10)), all(ThreatStart.within(6), ThreatStart.withYoung()),
				all(ThreatStart.hurt(100)));
		assertEquals(0, starts.strength(facts(11, NEVER, WOLF, true)));
		assertEquals(1, starts.strength(facts(9, NEVER, WOLF, true)));
		assertEquals(2, starts.strength(facts(6, NEVER, WOLF, true)));
		assertEquals(2, starts.strength(facts(9, 99, WOLF, false)), "a hit counts two");
		assertEquals(0, starts.strength(facts(NONE, 0, 0, true)), "nothing there to answer");
		assertEquals(1, any(all(ThreatStart.not(ThreatStart.heavier(100)))).strength(facts(5, NEVER, WOLF, false)));
	}

	@Test
	void aRhinoGivesWayOnlyToSomethingHeavier() {
		GroundPlan plan = WhiteRhinocerosPlan.PLAN;
		assertEquals(Response.WARN, respond(plan, facts(8, NEVER, WOLF, false)));
		assertEquals(Response.DEFEND, respond(plan, facts(8, 0, WOLF, false)));
		assertEquals(Response.FLEE, respond(plan, facts(8, NEVER, MAMMOTH, false)));
		assertEquals(Response.FLEE, respond(plan, facts(8, 0, MAMMOTH, false)), "both count two: it flees");
	}

	@Test
	void anOstrichWarnsALighterThreatAndKicksOneThatStays() {
		GroundPlan plan = CommonOstrichPlan.PLAN;
		assertEquals(Response.FLEE, respond(plan, facts(11, NEVER, WOLF, false)));
		assertEquals(Response.WARN, respond(plan, facts(5, NEVER, WOLF, false)));
		assertEquals(Response.FLEE, respond(plan, facts(5, NEVER, MAMMOTH, false)));
		assertEquals(Response.WARN, respond(plan, facts(9, NEVER, MAMMOTH, true)), "with chicks, whatever it is");
		assertEquals(Response.ALERT, respond(plan, new Facts(5, NEVER, true, 59, 1, WOLF, false, false, NONE)),
				"warned: it stands and waits whether the threat stays");
		assertEquals(Response.DEFEND, respond(plan, new Facts(5, NEVER, true, 60, 1, WOLF, false, false, NONE)));
		assertEquals(Response.DEFEND, respond(plan, facts(2.5, 0, MAMMOTH, false)), "hit from close by");
		assertEquals(Response.FLEE, respond(plan, facts(7, 0, WOLF, false)), "hit from further off");
	}

	@Test
	void aGoblinsChargeBreaksWhenItsPackIsGone() {
		assertEquals(Response.DEFEND, respond(GoblinPlan.PLAN, new Facts(12, 60, false, 0, 1, WOLF, false, false, 16)));
		assertNull(respond(GoblinPlan.PLAN, new Facts(12, 60, false, 0, 1, WOLF, false, false, 17)));
	}

	@Test
	void sheepHorseAndBoarRunUnlessTheirPlanSaysMore() {
		assertEquals(Response.FLEE, respond(DomesticSheepPlan.PLAN, facts(3, NEVER, WOLF, false)));
		assertEquals(Response.WARN, respond(DomesticSheepPlan.PLAN, facts(3, NEVER, WOLF, true)), "a ewe with a lamb");
		assertEquals(Response.FLEE, respond(DomesticSheepPlan.PLAN, new Facts(3, NEVER, true, 1, 1, WOLF, false, true, NONE)),
				"stamped, it has nothing else to wait for");
		assertEquals(Response.FLEE, respond(HorsePlan.PLAN, facts(3, NEVER, WOLF, false)));
		assertEquals(Response.DEFEND, respond(HorsePlan.PLAN, facts(3, 0, WOLF, false)));
		assertEquals(Response.FLEE, respond(HorsePlan.PLAN, facts(4, 0, WOLF, false)));
		assertEquals(Response.FLEE, respond(WildBoarPlan.PLAN, facts(7, NEVER, WOLF, false)));
		assertEquals(Response.DEFEND, respond(WildBoarPlan.PLAN, facts(7, 0, WOLF, false)));
		assertEquals(Response.DEFEND, respond(WildBoarPlan.PLAN, facts(7, NEVER, WOLF, true)), "with piglets");
	}

	@Test
	void ofTwoFleesTheFasterRuns() {
		assertEquals("flee", CattlePlan.PLAN.flight(facts(11, NEVER, WOLF, false)).run().name());
		assertEquals("panic", CattlePlan.PLAN.flight(facts(3, NEVER, WOLF, false)).run().name());
		assertEquals("flee", CattlePlan.PLAN.flight(facts(11, 0, WOLF, false)).run().name(), "hit, but not afraid enough");
		assertEquals("panic", CattlePlan.PLAN.flight(new Facts(11, 0, false, 0, 1, WOLF, false, false, NONE)).run().name());
		assertEquals("bolt", AddaxPlan.PLAN.flight(facts(11, 0, WOLF, false)).run().name());
		assertNull(CattlePlan.PLAN.flight(facts(13, NEVER, WOLF, false)));
	}

	@Test
	void theHippoRunsForTheWaterOnlyFromLand() {
		ThreatStart starts = any(all(ThreatStart.not(ThreatStart.inWater()), ThreatStart.fearAbove(0.7)));
		Facts land = new Facts(3, NEVER, false, 0, 0.9, WOLF, false, false, NONE, false, false);
		Facts water = new Facts(3, NEVER, false, 0, 0.9, WOLF, false, false, NONE, false, true);
		assertEquals(2, starts.strength(land));
		assertEquals(0, starts.strength(water));
	}

	@Test
	void aPlaceNearDecidesBetweenRunningAndStaying() {
		assertEquals(Response.FLEE, respond(ThreeBandedArmadilloPlan.PLAN, near(8, WOLF, 6)));
		assertEquals(Response.HIDE, respond(ThreeBandedArmadilloPlan.PLAN, near(8, WOLF, 7)), "cover too far off");
		assertEquals(Response.HIDE, respond(ThreeBandedArmadilloPlan.PLAN, near(4, WOLF, 6)), "no time left to run");
		assertEquals(Response.FLEE, respond(BadgerPlan.PLAN, near(5, WOLF, 16)));
		assertEquals(Response.WARN, respond(BadgerPlan.PLAN, near(5, WOLF, 17)), "den too far off");
		assertEquals(Response.WARN, respond(BadgerPlan.PLAN, near(5, 5, 16)), "lighter than the badger");
	}

	/** {@code threat_heavier} goes by its own form's mass where it is known: to a cub a wolf is heavy, to a tiger it is not. */
	@Test
	void aCubJudgesByItsOwnWeight() {
		var gives = any(all(ThreatStart.heavier(220)));
		assertEquals(0, gives.strength(wolfTo(0)));
		assertEquals(0, gives.strength(wolfTo(190)));
		assertEquals(1, gives.strength(wolfTo(15)));
	}

	/** What its plan leaves a young one that may not stand its ground: here its alert, or its flight where it has one. */
	@Test
	void aYoungOneThatMayNotStandNeitherWarnsNorDefends() {
		var near = new Facts(5, NEVER, false, 0);
		var hit = new Facts(5, 0, false, 0);
		assertEquals(Response.WARN, BearPlan.PLAN.respond(near, 0, false, false));
		assertEquals(Response.DEFEND, BearPlan.PLAN.respond(hit, 0, false, false));
		for (Facts facts : List.of(near, hit)) {
			assertEquals(Response.ALERT, BearPlan.PLAN.respond(facts.withMayStand(false), 0, false, false));
			assertEquals(0, BearPlan.PLAN.stands(facts.withMayStand(false)));
		}
		assertEquals(Response.DEFEND, WildBoarPlan.PLAN.respond(hit, 0, false, false));
		assertEquals(Response.FLEE, WildBoarPlan.PLAN.respond(hit.withMayStand(false), 0, false, false));
	}

	/** Where the flight starts farther off than what it does for its young, one with young holds in between. */
	@Test
	void oneThatStandsByItsYoungDoesNotFleeFromFartherOff() {
		for (GroundPlan plan : List.of(WildBoarPlan.PLAN, CommonOstrichPlan.PLAN)) {
			assertEquals(Response.FLEE, respond(plan, facts(11, NEVER, WOLF, false)));
			assertEquals(Response.GUARD, respond(plan, facts(11, NEVER, WOLF, true)));
			assertEquals(Response.FLEE, respond(plan, facts(11, NEVER, WOLF, true).withMayStand(false)), "itself young");
		}
		assertEquals(Response.DEFEND, respond(WildBoarPlan.PLAN, facts(8, NEVER, WOLF, true)));
		assertEquals(Response.WARN, respond(CommonOstrichPlan.PLAN, facts(9, NEVER, WOLF, true)));
		assertEquals(Response.FLEE, respond(HorsePlan.PLAN, facts(11, NEVER, WOLF, true)), "its plan names no young");
	}

	private static Facts wolfTo(double own) {
		return new Facts(5, NEVER, false, 0, 0, WOLF, false, false, NONE, false, false, false, (kind, blocks) -> false, own);
	}

	/** A threat with the nearest place of any kind {@code place} blocks off. */
	private static Facts near(double distance, double mass, double place) {
		return new Facts(distance, NEVER, false, 0, 0.5, mass, false, false, NONE, false, false, false,
				(kind, blocks) -> place <= blocks);
	}
}
