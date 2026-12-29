package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Runs down made-up slopes, an animal of a block's width that falls three blocks unhurt. */
class DownhillTest {
	private static final int FALL = 3;
	private static final double HALF = 0.5, FAST = 0.5;

	/** The deepest fall of a run eastward from there over 30 blocks, reckoned as the game does; braking or not. */
	private static int deepest(Land land, double x, double most, boolean brakes) {
		return deepest(land, x, most, brakes, FALL, false);
	}

	/** The same of one that falls so many blocks unhurt and may keep its pace in the air. */
	private static int deepest(Land land, double x, double most, boolean brakes, int fall,
			boolean keeps) {
		double y = land.ground((int) x, 0), end = x + 30, speed = most, want = most, falls = 0, top = y;
		int deepest = 0;
		while (x < end) {
			int under = Math.max(land.ground(Sight.floor(x - HALF), 0), land.ground(Sight.floor(x + HALF), 0));
			if (y > under) {
				falls = (falls + 0.08) * 0.98;
				y = Math.max(under, y - falls);
			}
			if (y <= under) {
				deepest = Math.max(deepest, (int) Math.round(top - under));
				y = under;
				top = y;
				falls = 0;
				want = brakes ? Downhill.speed(land, x, y, 0.5, 1, 0, 0.546 * speed, most, HALF, fall, keeps) : most;
				speed += (want - speed) * 0.45;
			}
			x += speed;
			speed = falls > 0 ? 0.91 * speed + (keeps ? 0.09 * want : 0) : speed;
		}
		return deepest;
	}

	@Test
	void aRunnerTakesNoHurtDownASlope() {
		for (int steep : new int[] {3, 4}) {	// that many down in two
			Land slope = new Land((x, z) -> 90 - steep * Math.clamp(x, 0, 40) / 2);
			assertTrue(deepest(slope, -10, FAST, false) > FALL, "the slope hurts nobody");
			for (double at = 0; at < 1; at += 0.1) {
				int fell = deepest(slope, -10 + at, FAST, true);
				assertTrue(fell <= FALL, steep + " in 2: fell " + fell);
			}
		}
	}

	/** One that takes ten blocks and keeps its pace in the air: it brakes on what is too steep for that, and only there. */
	@Test
	void aBounderTakesNoHurtAndKeepsItsPaceWhereItCan() {
		int fall = 10;
		double run = 0.41;
		Land steep = new Land((x, z) -> 90 - 2 * Math.clamp(x, 0, 20));
		Land even = new Land((x, z) -> 90 - Math.clamp(x, 0, 30));
		assertTrue(deepest(steep, -10, run, false, fall, true) > fall, "the slope hurts nobody");
		for (double at = 0; at < 1; at += 0.1) {
			int fell = deepest(steep, -10 + at, run, true, fall, true);
			assertTrue(fell <= fall, "fell " + fell);
			assertEquals(run, Downhill.speed(even, at, even.ground(0, 0), 0.5, 1, 0, 0.546 * run, run, HALF, fall, true), 1e-6);
		}
	}

	@Test
	void itSlowsBeforeADropTooDeep() {
		Land cliff = new Land((x, z) -> x < 0 ? 60 : 50);
		assertEquals(0.2 * FAST, Downhill.speed(cliff, -1.5, 60, 0.5, 1, 0, 0.546 * FAST, FAST, HALF, FALL, false), 1e-6);
		assertEquals(FAST, Downhill.speed(cliff, -8, 60, 0.5, 1, 0, 0.546 * FAST, FAST, HALF, FALL, false), 1e-6);
	}

	@Test
	void waterBreaksItsFall() {
		Land pool = new Land((x, z) -> x < 0 ? 60 : 50);
		for (int x = 0; x < 12; x++) {
			pool.set(x, 59, 0, Terrain.Stuff.WATER);
		}
		assertEquals(FAST, Downhill.speed(pool, -1.5, 60, 0.5, 1, 0, 0.546 * FAST, FAST, HALF, FALL, false), 1e-6);
	}

	/** Its line passes high over the brook and comes down beyond it. */
	@Test
	void aBrookOnASteepSlopeDoesNotKeepItFromBraking() {
		int fall = 10;
		double run = 0.41;
		for (int steep : new int[] {2, 3}) {
			for (int brook = 1; brook <= 3; brook++) {
				Land slope = new Land((x, z) -> 90 - steep * Math.clamp(x, 0, 20));
				Land wet = new Land(slope::ground).set(brook, 89 - steep * brook, 0, Terrain.Stuff.WATER);
				boolean brakes = false;
				for (double x = -1; x < 0; x += 0.1) {
					double dry = Downhill.speed(slope, x, 90, 0.5, 1, 0, 0.546 * run, run, HALF, fall, true);
					brakes |= dry < run;
					assertEquals(dry, Downhill.speed(wet, x, 90, 0.5, 1, 0, 0.546 * run, run, HALF, fall, true), 1e-6,
							steep + " in 1 with a brook in column " + brook);
				}
				assertTrue(brakes, steep + " in 1 is too steep for its pace");
			}
		}
	}

	/** Its bed lies deeper than the animal falls unhurt, its surface does not. */
	@Test
	void aLakeBelowIsASoftLanding() {
		Land lake = new Land((x, z) -> x < 0 ? 60 : 50);
		for (int x = 0; x < 12; x++) {
			for (int y = 50; y < 60 - FALL; y++) {
				lake.set(x, y, 0, Terrain.Stuff.WATER);
			}
		}
		assertEquals(FAST, Downhill.speed(lake, -1.5, 60, 0.5, 1, 0, 0.546 * FAST, FAST, HALF, FALL, false), 1e-6);
	}

	/** However many speeds it tries, it reads no block twice. */
	@Test
	void itReadsEachColumnOnce() {
		int fall = 10;
		double run = 0.41;
		for (int steep = 0; steep <= 12; steep++) {
			int down = steep;
			Land slope = new Land((x, z) -> 90 - down * Math.clamp(x, 0, 20));
			List<List<Integer>> reads = new ArrayList<>();
			Terrain counted = new Terrain() {
				@Override
				public Stuff at(int x, int y, int z) {
					reads.add(List.of(x, y, z));
					return slope.at(x, y, z);
				}

				@Override
				public int top(int x, int z) {
					return slope.top(x, z);
				}

				@Override
				public int ground(int x, int z) {
					return slope.ground(x, z);
				}
			};
			Downhill.speed(counted, -0.5, 90, 0.5, 1, 0, 0.546 * run, run, HALF, fall, true);
			assertEquals(Set.copyOf(reads).size(), reads.size(), steep + " in 1");
		}
	}

	@Test
	void levelGroundUphillAndASingleStepDoNotSlowIt() {
		for (Land land : new Land[] {new Land((x, z) -> 60), new Land((x, z) -> 60 + x), new Land((x, z) -> x < 1 ? 60 : 58),
				new Land((x, z) -> 60 - Math.floorDiv(x, 4))}) {
			assertEquals(FAST, Downhill.speed(land, 0.5, land.ground(0, 0), 0.5, 1, 0, 0.546 * FAST, FAST, HALF, FALL, false), 1e-6);
		}
	}

	/** Its steps can jump over the corner of a hole that its line only clips, with nothing lower behind it. */
	@Test
	void aHoleItsLineOnlyClipsEndsItsLook() {
		Land hole = new Land((x, z) -> x == 0 && z == 0 ? 58 : 60);
		assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
			for (double fast : new double[] {0.22, 0.35, FAST, 0.65}) {
				for (int turn = 0; turn < 360; turn++) {
					double wayX = Math.cos(Math.toRadians(turn)), wayZ = Math.sin(Math.toRadians(turn));
					for (double aside = -1; aside <= 1; aside += 0.05) {
						double x = 0.5 - wayX - aside * wayZ, z = 0.5 - wayZ + aside * wayX;
						double run = Downhill.speed(hole, x, 60, z, wayX, wayZ, 0.546 * fast, fast, HALF, FALL, false);
						assertEquals(fast, run, 1e-6, "a hole of two blocks hurts nobody");
					}
				}
			}
		});
	}
}
