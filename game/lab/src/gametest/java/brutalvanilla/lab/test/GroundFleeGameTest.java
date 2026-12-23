package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The solitary escape (#352) on the server: a donkey under manual control, so its routine does not run, and the test
 * driving {@link GroundFlee} as the integration (#355) will: {@code consider} on start, {@code tick} every tick. The
 * wolf stands still. They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class GroundFleeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 41;
	private static final int FLOOR_Y = 1;
	/** Blocks from the centre to the wall of a pen. */
	private static final int WALL = 4;
	private static final Vec3 CENTRE = new Vec3(20.5, 2.0, 20.5);
	/** The donkey's effective flee row, as {@code GroundFleeTest.DONKEY}. */
	private static final GroundFlee.Plan DONKEY = new GroundFlee.Plan("flee", "run", 7.6F, 3, 5 * 20, 12,
			new Duration(4 * 20, 8 * 20));
	private static final int MAX_TIME = 8 * 20;

	/** A wolf 2 blocks east: it runs away from it, in its run, and stops once the wolf is 12 off or its time is up. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void runsAwayFromAThreatTwoBlocksOff(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		Mob wolf = wolf(helper, 2);
		Vec3 start = donkey.position();
		GroundFlee flee = new GroundFlee(DONKEY, donkey, new Random(1));
		helper.assertTrue(flee.consider(wolf), "did not start: " + flee.reason());
		int[] ticks = {0};
		boolean[] ran = {false};
		helper.onEachTick(() -> {
			if (flee.tick()) {
				ticks[0]++;
				ran[0] |= flee.gait().equals("run");
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(flee.fleeing(), "still fleeing"))
				.thenExecute(() -> {
					helper.assertTrue(ran[0], "never in its run");
					helper.assertTrue(ticks[0] <= MAX_TIME, "ran " + ticks[0] + " ticks");
					// Away, not towards: the move has no part towards the wolf, and the gap grew by more than 3.
					Vec3 moved = donkey.position().subtract(start);
					Vec3 fromWolf = start.subtract(wolf.position());
					helper.assertTrue(moved.x * fromWolf.x + moved.z * fromWolf.z > 0, "moved towards the wolf: " + moved);
					double off = donkey.distanceTo(wolf);
					helper.assertTrue(off > 2 + 3, "only " + off + " off the wolf");
					helper.assertTrue(off >= 12 || ticks[0] >= 4 * 20, "stopped at " + off + " after " + ticks[0]);
				})
				// Recovery: calm, standing, and no new flight while nothing triggers one.
				.thenExecuteFor(40, () -> {
					helper.assertFalse(flee.consider(null), "started again without a trigger");
					helper.assertTrue(flee.gait().equals("stand"), "gait " + flee.gait());
				})
				.thenSucceed();
	}

	/** A wolf 4 blocks off, outside threat_within 3, does not start it. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 48)
	public void aThreatFourBlocksOffDoesNotStartIt(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		Mob wolf = wolf(helper, 4);
		GroundFlee flee = new GroundFlee(DONKEY, donkey, new Random(1));
		helper.onEachTick(() -> helper.assertFalse(flee.consider(wolf), "fled from 4 blocks: " + flee.reason()));
		helper.runAfterDelay(40, helper::succeed);
	}

	/** Hit by a wolf 10 blocks off: one flight, and no second one on the same hit inside its five seconds. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void aHitStartsOneFlightOnly(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		Mob wolf = wolf(helper, 10);
		GroundFlee flee = new GroundFlee(DONKEY, donkey, new Random(1));
		donkey.hurtServer((ServerLevel) donkey.level(), donkey.damageSources().mobAttack(wolf), 1.0F);
		int hitAt = donkey.tickCount;
		helper.assertTrue(flee.consider(wolf), "a hit did not start it: " + flee.reason());
		helper.assertTrue(flee.reason().startsWith("hit by wolf"), flee.reason());
		helper.onEachTick(flee::tick);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(flee.fleeing(), "still fleeing"))
				.thenExecute(() -> {
					helper.assertTrue(donkey.tickCount - hitAt < 5 * 20, "the test needs the hit still remembered");
					helper.assertFalse(flee.consider(wolf), "a second flight on the same hit");
				})
				.thenSucceed();
	}

	/** A hit five seconds old is forgotten: it does not start a flight. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48)
	public void aHitOutsideTheMemoryDoesNotStartIt(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		Mob wolf = wolf(helper, 10);
		GroundFlee flee = new GroundFlee(DONKEY, donkey, new Random(1));
		donkey.hurtServer((ServerLevel) donkey.level(), donkey.damageSources().mobAttack(wolf), 1.0F);
		helper.runAfterDelay(5 * 20, () -> {
			helper.assertFalse(flee.consider(wolf), "fled on an old hit: " + flee.reason());
			helper.succeed();
		});
	}

	/** Walled in with the wolf: it cannot get 12 away, so its time ends it, and it stays inside the walls. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void aBlockedFlightEndsInItsTime(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		wall(helper);
		Mob wolf = wolf(helper, 2);
		Vec3 start = donkey.position();
		GroundFlee flee = new GroundFlee(DONKEY, donkey, new Random(1));
		helper.assertTrue(flee.consider(wolf), "did not start: " + flee.reason());
		int[] ticks = {0};
		helper.onEachTick(() -> {
			if (flee.tick()) {
				ticks[0]++;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(flee.fleeing(), "still fleeing"))
				.thenExecute(() -> {
					helper.assertTrue(ticks[0] >= 4 * 20 - 1 && ticks[0] <= MAX_TIME, "ended after " + ticks[0]);
					helper.assertTrue(flee.reason().startsWith("ran "), flee.reason());
					helper.assertTrue(Math.abs(donkey.getX() - start.x) < 4 && Math.abs(donkey.getZ() - start.z) < 4,
							"left the walls");
				})
				.thenSucceed();
	}

	/** Walled in long enough for its searches to fail, it still runs out soon after the wall behind it is gone. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48)
	public void runsOutOnceItsPenIsOpen(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		wall(helper);
		Mob wolf = wolf(helper, 2);
		int out = (int) CENTRE.x - WALL;
		GroundFlee flee = new GroundFlee(new GroundFlee.Plan("flee", "run", 7.6F, 3, 5 * 20, 12,
				new Duration(20 * 20, 20 * 20)), donkey, new Random(1));
		helper.assertTrue(flee.consider(wolf), "did not start: " + flee.reason());
		helper.onEachTick(flee::tick);
		helper.startSequence()
				.thenIdle(4 * 20)
				.thenExecute(() -> {
					helper.assertTrue(flee.fleeing() && helper.relativeVec(donkey.position()).x > out,
							"not penned: " + flee.reason());
					for (int z = out + 1; z < out + 2 * WALL; z++) {
						for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
							helper.setBlock(out, y, z, Blocks.AIR);
						}
					}
				})
				.thenIdle(4 * 20)
				.thenExecute(() -> helper.assertTrue(helper.relativeVec(donkey.position()).x < out,
						"still in its pen: " + flee.reason()))
				.thenSucceed();
	}

	private static void wall(GameTestHelper helper) {
		int c = (int) CENTRE.x;
		for (int x = c - WALL; x <= c + WALL; x++) {
			for (int z = c - WALL; z <= c + WALL; z++) {
				if (Math.abs(x - c) == WALL || Math.abs(z - c) == WALL) {
					for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
	}

	private static Grazer donkey(GameTestHelper helper) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, CENTRE);
		donkey.manual();
		// The points it runs to are drawn from the mob's own random: seed it, so a run repeats.
		donkey.getRandom().setSeed(1);
		return donkey;
	}

	/** A still wolf {@code blocks} east of the donkey. */
	private static Mob wolf(GameTestHelper helper, double blocks) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(blocks, 0, 0));
	}
}
