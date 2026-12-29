package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
	private static int deepest(Land land, double x, double most, boolean brakes, int fall, boolean keeps) {
		Run run = new Run(land, x, most, brakes, fall, keeps);
		for (int tick = 0; tick < 600 && run.x < x + 30; tick++) {
			run.tick();
		}
		return run.deepest;
	}

	/** An animal that wants to run eastward. */
	private static final class Run {
		private final Land land;
		private final double most;
		private final boolean brakes, keeps;
		private final int fall;
		private double x, y, speed, falls, top;
		private boolean onGround = true;
		private int deepest;

		Run(Land land, double x, double most, boolean brakes, int fall, boolean keeps) {
			this.land = land;
			this.x = x;
			this.most = most;
			this.brakes = brakes;
			this.fall = fall;
			this.keeps = keeps;
			y = top = land.ground(Sight.floor(x), 0);
			speed = 0.546 * most;
			falls = 0.0784;
		}

		void tick() {
			double pace = brakes ? most * Downhill.share(land, new Downhill.Mover(x, y, 0.5, speed, -falls, 0, 1, 0, most, HALF,
					onGround, top - y, fall, keeps)) : most;
			boolean ground = onGround;
			speed += ground ? 0.454 * pace : keeps ? 0.09 * pace : 0.0133 * Math.sqrt(pace);
			int under = Math.max(land.ground(Sight.floor(x - HALF + 1e-4), 0), land.ground(Sight.floor(x + HALF - 1e-4), 0));
			onGround = y - falls <= under;
			y = Math.max(under, y - falls);
			if (onGround) {
				deepest = Math.max(deepest, (int) Math.round(top - under));
				top = y;
				falls = 0;
			}
			x += speed;
			speed *= ground ? 0.546 : 0.91;
			falls = (falls + 0.08) * 0.98;
		}
	}

	/** The share of its pace it runs on eastward at from there on its ground, already at that pace. */
	private static double share(Terrain land, double x, double y, double pace, int fall, boolean keeps) {
		return Downhill.share(land,
				new Downhill.Mover(x, y, 0.5, 0.546 * pace, -0.0784, 0, 1, 0, pace, HALF, true, 0, fall, keeps));
	}

	@Test
	void aRunnerTakesNoHurtDownASlope() {
		for (int steep : new int[] {3, 4}) {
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
			assertEquals(1, share(even, at, even.ground(0, 0), run, fall, true));
		}
	}

	/** It runs up to the rim and stands there. */
	@Test
	void itStopsBeforeADropTooDeep() {
		Land cliff = new Land((x, z) -> x < 0 ? 60 : 50);
		for (double at = 0; at < 1; at += 0.1) {
			Run run = new Run(cliff, -10 + at, FAST, true, FALL, false);
			IntStream.range(0, 100).forEach(tick -> run.tick());
			assertEquals(60, run.y);
			assertTrue(run.x > -0.6, "stopped at " + run.x);
		}
	}

	/** From a carpet or up to four layers of snow a way of three blocks down leads on, from a slab one of two. */
	@Test
	void whatLiesOnTheRimMakesTheDropNoDeeper() {
		for (double lies : new double[] {0, 0.0625, 0.125, 0.375}) {
			assertTrue(leavesTheRim(3, lies), "stays at the rim on " + lies);
			assertTrue(!leavesTheRim(4, lies), "goes over a drop too deep from " + lies);
		}
	}

	/** Whether one that creeps over a rim so deep, with something lying on it, goes on at any pace. */
	private static boolean leavesTheRim(int deep, double lies) {
		Land rim = new Land((x, z) -> x < 0 ? 60 : 60 - deep);
		for (int x = -4; x < 0 && lies > 0; x++) {
			for (int z = -1; z <= 1; z++) {
				rim.carpet(x, 60, z);
			}
		}
		return Downhill.share(rim, new Downhill.Mover(HALF - 0.05, 60 + lies, 0.5, 0, -0.0784, 0, 1, 0, FAST, HALF, true, 0,
				FALL, false)) > 0;
	}

	/** It goes down onto a ledge a block wide over a drop too deep, from the rim and from another ledge, and stays there. */
	@Test
	void itLandsOnANarrowLedgeSoThatItCanStopThere() {
		for (int step = 1; step <= FALL; step++) {
			for (int ledges = 1; ledges <= 3; ledges++) {
				int down = step, last = ledges;
				Land face = new Land((x, z) -> x < last ? 60 - down * Math.clamp(x + 1, 0, last) : 30);
				for (boolean keeps : new boolean[] {false, true}) {
					for (double at = 0; at < 1; at += 0.1) {
						assertTrue(deepest(face, -10 + at, FAST, false, FALL, keeps) > FALL, "the ledge holds one at a run");
						Run run = new Run(face, -10 + at, FAST, true, FALL, keeps);
						IntStream.range(0, 200).forEach(tick -> run.tick());
						assertEquals(60 - down * last, run.y, last + " ledges " + down + " under each other, down to " + run.x);
					}
				}
			}
		}
	}

	@Test
	void whatIsCarriedToTheEdgeTurnsBackAtFullPace() {
		Land cliff = new Land((x, z) -> x < 0 ? 60 : 50);
		assertEquals(1, Downhill.share(cliff,
				new Downhill.Mover(0.45, 60, 0.5, 0.2, -0.0784, 0, -1, 0, FAST, HALF, true, 0, FALL, false)));
		assertEquals(0, Downhill.share(cliff,
				new Downhill.Mover(0.45, 60, 0.5, 0.2, -0.0784, 0, 1, 0, FAST, HALF, true, 0, FALL, false)));
	}

	@Test
	void waterBreaksItsFall() {
		Land pool = new Land((x, z) -> x < 0 ? 60 : 50);
		for (int x = 0; x < 12; x++) {
			pool.set(x, 59, 0, Terrain.Stuff.WATER);
		}
		assertEquals(1, share(pool, -1.5, 60, FAST, FALL, false));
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
				assertTrue(deepest(wet, -10, run, false, fall, true) > fall, steep + " in 1 hurts nobody");
				for (double at = 0; at < 1; at += 0.1) {
					int fell = deepest(wet, -10 + at, run, true, fall, true);
					assertTrue(fell <= fall, steep + " in 1 with a brook in column " + brook + ": fell " + fell);
				}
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
		assertEquals(1, share(lake, -1.5, 60, FAST, FALL, false));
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
			share(counted, -0.5, 90, run, fall, true);
			assertEquals(Set.copyOf(reads).size(), reads.size(), steep + " in 1");
		}
	}

	@Test
	void levelGroundUphillAndASingleStepDoNotSlowIt() {
		for (Land land : new Land[] {new Land((x, z) -> 60), new Land((x, z) -> 60 + x), new Land((x, z) -> x < 1 ? 60 : 58),
				new Land((x, z) -> 60 - Math.floorDiv(x, 4))}) {
			assertEquals(1, share(land, 0.5, land.ground(0, 0), FAST, FALL, false));
		}
	}

	/** What is left of a movement after a minute of friction is too small to divide by. */
	@Test
	void theLeastMovementSlidesNoFarther() {
		Land rim = new Land((x, z) -> x < 1 ? 60 : 40);
		assertTimeoutPreemptively(Duration.ofSeconds(10), () -> assertTrue(Downhill.rests(rim,
				new Downhill.Mover(0.4, 60, 0.5, Double.MIN_VALUE, -0.0784, 0, 1, 0, FAST, HALF, true, 0, FALL, false))));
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
						double share = Downhill.share(hole, new Downhill.Mover(x, 60, z, 0.546 * fast * wayX, -0.0784,
								0.546 * fast * wayZ, wayX, wayZ, fast, HALF, true, 0, FALL, false));
						assertEquals(1, share, "a hole of two blocks hurts nobody");
					}
				}
			}
		});
	}
}
