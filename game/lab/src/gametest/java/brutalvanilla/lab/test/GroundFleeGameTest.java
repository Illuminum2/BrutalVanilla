package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundFlee;
import brutalvanilla.kit.GroundPlan.Duration;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.List;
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
		int c = (int) CENTRE.x;
		for (int x = c - 4; x <= c + 4; x++) {
			for (int z = c - 4; z <= c + 4; z++) {
				if (Math.abs(x - c) == 4 || Math.abs(z - c) == 4) {
					for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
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

	/** Its time is up after a second, but a wolf runs after it for four, held up twice: it flees until that lets up. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48)
	public void aFlightGoesOnWhileItsHunterComesOn(GameTestHelper helper) {
		followed(helper, true);
	}

	/** The wolf it fled from stands still far behind, and another comes on: it flees that one without a halt. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48)
	public void aFlightGoesOnFromTheNextHunter(GameTestHelper helper) {
		followed(helper, false);
	}

	/** A wolf that never lets up: the donkey runs on long past its second, but not for ever, as it tires. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aFlightEndsOnceItIsSpent(GameTestHelper helper) {
		Grazer donkey = donkey(helper);
		Mob wolf = wolf(helper, 2);
		GroundFlee flee = new GroundFlee(new GroundFlee.Plan("flee", "run", 7.6F, 3, 0, 9, new Duration(20, 20)), donkey,
				new Random(1));
		helper.assertTrue(flee.consider(wolf), "did not start: " + flee.reason());
		int[] ticks = {0};
		helper.onEachTick(() -> {
			comesOn(wolf, donkey);
			if (flee.tick()) {
				ticks[0]++;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(flee.fleeing(), "still fleeing"))
				.thenExecute(() -> helper.assertTrue(ticks[0] > 5 * 20, "ended after " + ticks[0] + " ticks: " + flee.reason()))
				.thenSucceed();
	}

	/** One tick of a run after it, up to 3 blocks from it. */
	private static void comesOn(Mob wolf, Grazer donkey) {
		Vec3 way = donkey.position().subtract(wolf.position());
		wolf.setPos(wolf.position().add(way.scale(Math.max(0.2, Math.min(0.4, way.length() - 3)) / way.length())));
	}

	private static void followed(GameTestHelper helper, boolean first) {
		Grazer donkey = donkey(helper);
		donkey.setPos(helper.absoluteVec(CENTRE.add(-15, 0, 0)));
		Mob wolf = wolf(helper, -17);
		Mob comes = first ? wolf : wolf(helper, -18);
		GroundFlee flee = new GroundFlee(new GroundFlee.Plan("flee", "run", 4, 3, 0, 9, new Duration(20, 20)), donkey,
				new Random(1));
		helper.assertTrue(flee.consider(wolf), "did not start: " + flee.reason());
		flee.others(List.of(wolf, comes));
		int follows = 4 * 20;
		int[] ticks = {0};
		helper.onEachTick(() -> {
			if (ticks[0]++ < follows && ticks[0] % 30 < 20) {
				comesOn(comes, donkey);
			}
			boolean flees = flee.tick();
			helper.assertTrue(flees || ticks[0] > follows, "ended after " + ticks[0] + " ticks: " + flee.reason());
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(flee.fleeing(), "still fleeing"))
				.thenSucceed();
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
