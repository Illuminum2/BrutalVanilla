package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.lab.gen.DonkeyPlay;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The escape selector (#352), without a world: when a flight starts and when it ends, from plan inputs. */
class GroundFleeTest {
	/**
	 * The donkey's effective flee row as the compiler will hand it over (#355): gait run from herd_grazer at the
	 * plan's run speed, its own starts (threat_within 3, hurt 5 s), distance 12 and time [4, 8] s.
	 */
	static final GroundFlee.Plan DONKEY = new GroundFlee.Plan("flee", "run", 7.6F, 3, 5 * 20, 12,
			new Duration(4 * 20, 8 * 20));
	private static final int NEVER = Integer.MAX_VALUE / 2;
	private static final double NONE = Double.POSITIVE_INFINITY;

	@Test
	void runsAtThePlansRunGait() {
		assertEquals("run", DonkeyPlay.RIG.gaitFor(DONKEY.speed()).name());
	}

	/** Unhurt: a threat 2 blocks away starts it, one 4 blocks away does not; the boundary itself counts. */
	@Test
	void anUnhurtDonkeyFleesOnlyWithinThreeBlocks() {
		assertFalse(DONKEY.starts(4, NEVER), "4 blocks");
		assertFalse(DONKEY.starts(3.01, NEVER), "just outside");
		assertTrue(DONKEY.starts(3, NEVER), "at 3");
		assertTrue(DONKEY.starts(2, NEVER), "2 blocks");
		assertFalse(DONKEY.starts(NONE, NEVER), "no threat");
	}

	/** A hit starts it inside the five-second memory, not outside it, wherever the attacker is. */
	@Test
	void aRecentHitStartsItInsideTheFiveSecondMemory() {
		assertTrue(DONKEY.starts(20, 0), "just hit");
		assertTrue(DONKEY.starts(20, 99), "4.95 s ago");
		assertFalse(DONKEY.starts(20, 100), "5 s ago");
		assertFalse(DONKEY.starts(20, 400), "20 s ago");
	}

	/** Whichever comes first: the threat 12 blocks off, or the sampled time. */
	@Test
	void endsAtTheDistanceOrTheTime() {
		int limit = 120;
		assertFalse(DONKEY.ends(11.9, 0, limit), "still near, just started");
		assertTrue(DONKEY.ends(12, 0, limit), "12 blocks off");
		assertTrue(DONKEY.ends(NONE, 0, limit), "threat gone");
		assertFalse(DONKEY.ends(5, limit - 1, limit), "near, time not up");
		assertTrue(DONKEY.ends(5, limit, limit), "near, but time is up");
	}

	/** The time limit is sampled from the plan's range, and only from it. */
	@Test
	void timeLimitStaysInThePlansRange() {
		Random random = new Random(1);
		for (int i = 0; i < 200; i++) {
			int limit = DONKEY.time().sample(random);
			assertTrue(limit >= 80 && limit <= 160, "limit " + limit);
		}
	}
}
