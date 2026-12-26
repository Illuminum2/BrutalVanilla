package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.kit.HerdEscape;
import brutalvanilla.kit.HerdEscape.Decision;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.HerdEscape.Rule;
import brutalvanilla.kit.HerdEscape.Seen;
import brutalvanilla.kit.HerdEscape.Start;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Group escape (#381), without a world: who may start a flight when a companion flees, and away from what. The owner's
 * decision: flee away from the last known danger position of a visible member fleeing a directly sensed threat, never
 * relay second-hand flight, defer when the position is unknown, never refresh a stale observation into a new threat.
 * {@code group} stands for the members #380's observation counts as eligible that show the plan's group_state.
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
	private static final long FRESH = Long.MIN_VALUE;
	private static final Vec3 WOLF = new Vec3(10, 64, 0);
	private static final Vec3 LION = new Vec3(-20, 64, 5);

	private static Start start(Rule rule, Flight flight, double threat, int sinceHurt, List<Seen> group) {
		return HerdEscape.decide(rule, flight, threat, sinceHurt, group, FRESH).start();
	}

	private static Seen direct(Vec3 danger, long at) {
		return new Seen(Flight.DIRECT, danger, at, false);
	}

	/** The direct triggers stay GroundFlee's, with or without a group start in the plan. */
	@Test
	void directThreatAndHitStillStartTheFlight() {
		assertEquals(Start.FLEE, start(ZEBRA, Flight.NONE, 10, NEVER, List.of()), "threat at 10");
		assertEquals(Start.NONE, start(ZEBRA, Flight.NONE, 10.01, NEVER, List.of()), "just outside");
		assertEquals(Start.FLEE, start(ZEBRA, Flight.NONE, NONE, 0, List.of()), "just hit");
		assertEquals(Start.NONE, start(ZEBRA, Flight.NONE, NONE, 100, List.of()), "hit 5 s ago");
		assertEquals(Start.FLEE, start(DONKEY, Flight.NONE, 2, NEVER, List.of()), "donkey");
	}

	/** Two animals: B sees A fleeing a wolf it sensed itself and runs away from where A last sensed it. */
	@Test
	void aMemberFleeingADirectThreatStartsAGroupFlightAwayFromItsDanger() {
		Seen a = direct(WOLF, 100);
		Decision b = HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER, List.of(a), FRESH);
		assertEquals(Start.GROUP, b.start());
		assertEquals(a, b.source());
		assertEquals(WOLF, b.source().danger());
	}

	/** Three in a chain: C sees only B, whose flight is second-hand; it is never relayed. */
	@Test
	void secondHandFlightIsNeverRelayed() {
		Seen b = new Seen(Flight.GROUP, WOLF, 100, false);
		Decision c = HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER, List.of(b), FRESH);
		assertEquals(Start.NONE, c.start(), c.reason());
		assertNull(c.source());
		assertEquals(Start.GROUP, start(RED_DEER, Flight.NONE, NONE, NEVER, List.of(b, direct(WOLF, 100))),
				"C also sees A");
	}

	/** A member that sensed the danger but whose position is unknown: eligible, but no movement. */
	@Test
	void anUnknownDangerPositionDefersGroupOnlyMovement() {
		Decision deferred = HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER,
				List.of(new Seen(Flight.DIRECT, null, 100, false)), FRESH);
		assertEquals(Start.DEFERRED, deferred.start());
		assertTrue(deferred.reason().contains(HerdEscape.MISSING), deferred.reason());
		assertEquals(Start.GROUP, start(RED_DEER, Flight.NONE, NONE, NEVER,
				List.of(new Seen(Flight.DIRECT, null, 120, false), direct(WOLF, 100))), "a known position wins");
	}

	/** With several members it runs from the freshest known observation. */
	@Test
	void theFreshestKnownObservationIsTheSource() {
		Decision d = HerdEscape.decide(ZEBRA, Flight.NONE, NONE, NEVER,
				List.of(direct(WOLF, 100), direct(LION, 140), direct(WOLF, 120)), FRESH);
		assertEquals(LION, d.source().danger());
	}

	/**
	 * An observation it has already fled from (its own last sense or an earlier group flight's source) is stale: it
	 * starts nothing until the member senses the danger again.
	 */
	@Test
	void aStaleObservationIsNeverRefreshedIntoANewThreat() {
		List<Seen> a = List.of(direct(WOLF, 100));
		assertEquals(Start.NONE, HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER, a, 100).start(), "answered");
		assertEquals(Start.NONE, HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER, a, 130).start(), "older");
		assertEquals(Start.GROUP, HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER, List.of(direct(WOLF, 101)),
				100).start(), "sensed again");
		assertEquals(Start.NONE, HerdEscape.decide(RED_DEER, Flight.NONE, NONE, NEVER,
				List.of(new Seen(Flight.DIRECT, null, 100, false)), 100).start(), "stale and unknown");
	}

	/** A real threat or hit wins over the group, and takes over a flight that only the group started. */
	@Test
	void aDirectThreatOverridesGroupFlight() {
		List<Seen> a = List.of(direct(WOLF, 100));
		Decision threat = HerdEscape.decide(ZEBRA, Flight.NONE, 6, NEVER, a, FRESH);
		assertEquals(new Decision(Start.FLEE, "threat at 6.0, within 10.0", null), threat);
		assertEquals(Start.FLEE, start(ZEBRA, Flight.NONE, NONE, 0, a), "hit");
		assertEquals(Start.FLEE, start(ZEBRA, Flight.GROUP, 6, NEVER, a), "group flight, then a lion at 6");
		assertEquals(Start.FLEE, start(ZEBRA, Flight.GROUP, NONE, 0, a), "group flight, then hit");
		assertEquals(Start.RUNNING, start(ZEBRA, Flight.GROUP, NONE, NEVER, a), "group flight runs on");
		assertEquals(Start.RUNNING, start(ZEBRA, Flight.DIRECT, 6, 0, a), "a direct flight is not restarted");
	}

	/** A plan without group_state ignores the group. */
	@Test
	void aPlanWithoutGroupStartDoesNothing() {
		assertEquals(Start.NONE, start(DONKEY, Flight.NONE, NONE, NEVER, List.of(direct(WOLF, 100))));
	}

	/**
	 * The two- and three-animal cases over time. The wolf is sensed by animal 0 on the first thinks only, each flight
	 * lasts a few thinks (a stand-in for GroundFlee's end), animal 0's own flight runs longer than the others', and each
	 * animal sees the others' states from the think before. Everyone sees everyone, or a chain where animal i sees only
	 * i - 1. Each observation starts at most one group flight per animal, everything is calm once animal 0's flight
	 * ends, and in the chain nobody beyond animal 1 runs.
	 */
	@Test
	void twoAndThreeAnimalsNeverKeepEachOtherRunning() {
		for (int animals = 2; animals <= 3; animals++) {
			for (boolean chain : new boolean[] {false, true}) {
				String name = animals + (chain ? " in a chain" : " all in sight");
				List<String> starts = run(animals, chain);
				assertEquals(1, starts.stream().filter(s -> s.endsWith("direct 0")).count(), name + ": " + starts);
				for (int i = 1; i < animals; i++) {
					String group = "group " + i;
					long n = starts.stream().filter(s -> s.endsWith(group)).count();
					assertTrue(n <= DANGER, name + ": " + starts);
					assertEquals(!chain || i == 1, n > 0, name + ": " + starts);
				}
				assertTrue(starts.stream().allMatch(s -> Integer.parseInt(s.split(":")[0]) < LONG_FLIGHT),
						name + ": " + starts);
			}
		}
	}

	private static final int THINKS = 1000;
	private static final int DANGER = 2;
	private static final int FLIGHT = 3;
	private static final int LONG_FLIGHT = 10;

	/** The starts, as "think: direct i" or "think: group i". */
	private static List<String> run(int animals, boolean chain) {
		int[] left = new int[animals];
		Seen[] shows = new Seen[animals];
		long[] answered = new long[animals];
		java.util.Arrays.fill(answered, FRESH);
		java.util.Arrays.fill(shows, new Seen(Flight.NONE, null, 0, false));
		List<String> starts = new ArrayList<>();
		for (int think = 0; think < THINKS; think++) {
			Seen[] before = shows.clone();
			for (int i = 0; i < animals; i++) {
				List<Seen> group = new ArrayList<>();
				for (int j = 0; j < animals; j++) {
					boolean inSight = chain ? j == i - 1 : j != i;
					if (inSight && before[j].flight() != Flight.NONE) {
						group.add(before[j]);
					}
				}
				boolean senses = i == 0 && think < DANGER;
				if (senses) {
					answered[i] = think;
				}
				Decision d = HerdEscape.decide(ZEBRA, shows[i].flight(), senses ? 5 : NONE, NEVER, group,
						answered[i]);
				String at = think + ": ";
				switch (d.start()) {
					case RUNNING -> {
						if (senses) {
							shows[i] = new Seen(Flight.DIRECT, WOLF, think, false);
						}
						if (--left[i] == 0) {
							shows[i] = new Seen(Flight.NONE, null, 0, false);
						}
					}
					case FLEE -> {
						left[i] = i == 0 ? LONG_FLIGHT : FLIGHT;
						shows[i] = new Seen(Flight.DIRECT, WOLF, think, false);
						starts.add(at + "direct " + i);
					}
					case GROUP -> {
						left[i] = FLIGHT;
						answered[i] = d.source().sensedAt();
						shows[i] = new Seen(Flight.GROUP, d.source().danger(), d.source().sensedAt(), false);
						starts.add(at + "group " + i);
					}
					default -> {
					}
				}
			}
		}
		return starts;
	}
}
