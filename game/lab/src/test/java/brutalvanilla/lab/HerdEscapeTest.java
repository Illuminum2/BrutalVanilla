package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape;
import brutalvanilla.kit.HerdEscape.Decision;
import brutalvanilla.kit.HerdEscape.Rule;
import brutalvanilla.kit.HerdEscape.Start;
import org.junit.jupiter.api.Test;

/**
 * Group escape (#381), without a world: who may start a flight when a companion flees. {@code groupSeen} stands for
 * {@code stateSeen} of #380's observation, which already leaves out hidden, dead, unrelated and out-of-sight animals.
 */
class HerdEscapeTest {
	/**
	 * The zebra's flee row: its own starts (threat_within 10, hurt 5 s, group_state fleeing), run 9.0 blocks/s and the
	 * flee template's distance 32 and time [10, 20] s, as the plan has no numbers of its own.
	 */
	static final Rule ZEBRA = new Rule(new GroundFlee.Plan("flee", "run", 9.0F, 10, 5 * 20, 32,
			new Duration(10 * 20, 20 * 20)), "fleeing");
	/** The red deer takes herd_grazer's flee unchanged: threat_within 12, hurt 5 s, group_state fleeing. */
	static final Rule RED_DEER = new Rule(new GroundFlee.Plan("flee", "run", 8.2F, 12, 5 * 20, 32,
			new Duration(10 * 20, 20 * 20)), "fleeing");
	/** The donkey's flee has no group start. */
	static final Rule DONKEY = new Rule(GroundFleeTest.DONKEY, null);
	private static final int NEVER = Integer.MAX_VALUE / 2;
	private static final double NONE = Double.POSITIVE_INFINITY;

	private static Start start(Rule rule, boolean fleeing, double threat, int sinceHurt, boolean groupSeen) {
		return HerdEscape.decide(rule, fleeing, threat, sinceHurt, groupSeen).start();
	}

	/** The direct triggers stay GroundFlee's, with or without a group start in the plan. */
	@Test
	void directThreatAndHitStillStartTheFlight() {
		assertEquals(Start.FLEE, start(ZEBRA, false, 10, NEVER, false), "threat at 10");
		assertEquals(Start.NONE, start(ZEBRA, false, 10.01, NEVER, false), "just outside");
		assertEquals(Start.FLEE, start(ZEBRA, false, NONE, 0, false), "just hit");
		assertEquals(Start.NONE, start(ZEBRA, false, NONE, 100, false), "hit 5 s ago");
		assertEquals(Start.FLEE, start(DONKEY, false, 2, NEVER, false), "donkey");
	}

	/**
	 * The owner's example on #381: red deer A sees calm B at 3 blocks and fleeing C at 8, both in sight, so #380 gives
	 * stateSeen. A is eligible, but nothing says where the danger is: the movement is deferred, no predator is made.
	 * Hide C and the group start clears on the next observation.
	 */
	@Test
	void aVisibleFleeingCompanionMakesItEligibleButMovesNothing() {
		Decision seen = HerdEscape.decide(RED_DEER, false, NONE, NEVER, true);
		assertEquals(Start.DEFERRED, seen.start());
		assertTrue(seen.reason().contains(HerdEscape.MISSING), seen.reason());
		assertEquals(Start.NONE, start(RED_DEER, false, NONE, NEVER, false), "C hidden");
	}

	/** A hidden or unrelated fleeing animal is not in stateSeen (#380); a plan without group_state ignores it anyway. */
	@Test
	void anUnrelatedOrHiddenAnimalOrAPlanWithoutGroupStartDoesNothing() {
		assertEquals(Start.NONE, start(ZEBRA, false, NONE, NEVER, false), "hidden or unrelated");
		assertEquals(Start.NONE, start(DONKEY, false, NONE, NEVER, true), "donkey has no group_state");
	}

	/** A real threat or hit wins over the group: GroundFlee runs from the threat, never from the companion. */
	@Test
	void aSimultaneousDirectThreatFleesFromTheThreat() {
		Decision threat = HerdEscape.decide(ZEBRA, false, 6, NEVER, true);
		assertEquals(Start.FLEE, threat.start());
		assertEquals("threat at 6.0, within 10.0", threat.reason());
		assertEquals(new Decision(Start.FLEE, "hit"), HerdEscape.decide(ZEBRA, false, NONE, 0, true));
	}

	/** The last fleeing companion calms: eligibility clears, but a flight underway is not cancelled. */
	@Test
	void theLastCompanionCalming() {
		assertEquals(Start.DEFERRED, start(ZEBRA, false, NONE, NEVER, true));
		assertEquals(Start.NONE, start(ZEBRA, false, NONE, NEVER, false), "next observation");
		assertEquals(Start.RUNNING, start(ZEBRA, true, NONE, NEVER, false), "own flight runs on");
		assertEquals(Start.RUNNING, start(ZEBRA, true, NONE, NEVER, true), "and is not started twice");
	}

	/**
	 * Interrupted (GroundFlee.stop), it recovers into a flight only from a direct trigger still there; an answered hit
	 * (the caller passes NEVER) and the group alone do not start it again.
	 */
	@Test
	void interruptionAndRecovery() {
		assertEquals(Start.FLEE, start(ZEBRA, false, 5, NEVER, true), "threat still at 5");
		assertEquals(Start.NONE, start(ZEBRA, false, NONE, NEVER, false), "hit already answered");
		assertEquals(Start.DEFERRED, start(ZEBRA, false, NONE, NEVER, true), "only the group");
	}

	/**
	 * Why a stale observation must not start a flight. The danger is near animal 0 for the first thinks only; each
	 * flight lasts a few thinks (a stand-in for GroundFlee's end); each animal sees the others' states from the think
	 * before. If group_state started a flight, the animals would keep restarting each other after the danger is
	 * gone, with two and with three. Deferred, the last flight starts while the danger is there.
	 */
	@Test
	void aStaleObservationCannotRestartFlightForever() {
		for (int animals = 2; animals <= 3; animals++) {
			assertEquals(0, startsAfterDangerGone(animals, false), animals + " animals, deferred");
			int literal = startsAfterDangerGone(animals, true);
			assertTrue(literal >= THINKS / (FLIGHT + 1), animals + " animals, group starts: " + literal);
		}
	}

	private static final int THINKS = 1000;
	private static final int DANGER = 2;
	private static final int FLIGHT = 3;

	/** @param groupStarts what the plan's literal reading would do: a deferred group start runs as a flight */
	private static int startsAfterDangerGone(int animals, boolean groupStarts) {
		int[] left = new int[animals];
		int starts = 0;
		for (int think = 0; think < THINKS; think++) {
			boolean[] seen = new boolean[animals];
			for (int i = 0; i < animals; i++) {
				for (int j = 0; j < animals; j++) {
					seen[i] |= i != j && left[j] > 0;
				}
			}
			for (int i = 0; i < animals; i++) {
				double threat = i == 0 && think < DANGER ? 5 : NONE;
				Start start = start(ZEBRA, left[i] > 0, threat, NEVER, seen[i]);
				if (start == Start.RUNNING) {
					left[i]--;
				} else if (start == Start.FLEE || groupStarts && start == Start.DEFERRED) {
					left[i] = FLIGHT;
					starts += think >= DANGER ? 1 : 0;
				}
			}
		}
		return starts;
	}
}
