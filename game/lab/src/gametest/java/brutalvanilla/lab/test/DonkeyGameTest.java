package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The donkey's solitary routine (#272) from a repeatable start: fixed seed and drives, and day or night set by the
 * test ({@link Grazer#automatic}). They run with {@code ./gradlew :lab:runGameTest}.
 */
public final class DonkeyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	/** Near one side, so a flight has the length of the pad ahead of it. */
	private static final Vec3 EDGE = new Vec3(12.5, 2.0, 19.5);
	private static final double WALK = 0.9;
	private static final double SPEED_TOLERANCE = 0.25;

	/** Rested and not hungry on grass (it only wanders towards grass), it wanders at the plan's walk. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void wandersAtItsWalk(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "morning");
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("wander"),
						"not wandering: " + donkey.reason()))
				.thenExecuteAfter(10, () -> from[0] = donkey.position())
				.thenExecuteAfter(20, () -> {
					double speed = Math.hypot(donkey.getX() - from[0].x, donkey.getZ() - from[0].z);
					helper.assertTrue(Math.abs(speed - WALK) <= SPEED_TOLERANCE, "wandered at " + speed + " blocks/s");
					helper.assertTrue(donkey.gait().equals("walk"), "gait " + donkey.gait());
				})
				.thenSucceed();
	}

	/** Hungry on grass, it grazes, holds, and releases on its own once fed. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void grazesOnGrassThenReleases(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGrazing(donkey) && donkey.isHeld()
						&& donkey.phase() == Phase.HOLD, "graze not held"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Hungry on stone alone, it never starts grazing. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void stoneAloneCannotStartGrazing(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "day");
		helper.onEachTick(() -> helper.assertFalse(isGrazing(donkey), "grazed on stone"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Tired at night, it sleeps; when the night ends, it gets up and is back at its standing height. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void sleepsAtNightAndStandsUpAfter(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "night");
		float standing = donkey.getBbHeight();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() != null
						&& donkey.action().name().equals("sleep") && donkey.phase() == Phase.HOLD, "not asleep"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.getBbHeight() < standing,
						"height " + donkey.getBbHeight() + " asleep, standing " + standing))
				.thenExecute(() -> donkey.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.action() == null, "still asleep in the morning"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.getBbHeight() == standing,
						"height " + donkey.getBbHeight() + " after waking, standing " + standing))
				.thenSucceed();
	}

	/**
	 * A wolf 2 blocks off, inside the plan's threat_within of 3: the donkey flees, really gains ground on it, stops on
	 * its own, and once the wolf is gone goes back to its routine (#355).
	 */
	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void fleesANearThreatAndRecovers(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "morning", EDGE);
		Mob wolf = wolf(helper, 2);
		double near = donkey.distanceTo(wolf);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("flee"),
						"not fleeing: " + donkey.behaviour() + ", " + donkey.reason()))
				.thenWaitUntil(() -> helper.assertTrue(donkey.gait().equals("run"), "gait " + donkey.gait()))
				.thenWaitUntil(() -> helper.assertTrue(!donkey.behaviour().equals("flee"), "still fleeing"))
				.thenExecute(() -> {
					double far = donkey.distanceTo(wolf);
					helper.assertTrue(far >= near + 3, "only got from " + near + " to " + far + " blocks away");
					wolf.discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("wander")
						|| donkey.behaviour().equals("graze"), "not back to its routine: " + donkey.behaviour()))
				.thenSucceed();
	}

	/** The control: a wolf 4 blocks off, outside threat_within, never starts a flight. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void doesNotFleeAThreatFurtherOff(GameTestHelper helper) {
		// On stone it has nowhere to wander, so it cannot walk into the 3 blocks by itself.
		Grazer donkey = spawn(helper, Blocks.STONE, "morning", EDGE);
		wolf(helper, 4);
		helper.onEachTick(() -> helper.assertFalse(donkey.behaviour().equals("flee"), "fled: " + donkey.reason()));
		helper.runAfterDelay(150, helper::succeed);
	}

	/** A hit from outside threat_within starts one flight, not a second one within the 5 s the hit counts. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void fleesOnceFromAHit(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "morning", EDGE);
		Mob wolf = wolf(helper, 5);
		int[] flights = {0};
		boolean[] before = {false};
		helper.onEachTick(() -> {
			boolean now = donkey.behaviour().equals("flee");
			flights[0] += now && !before[0] ? 1 : 0;
			before[0] = now;
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("alert"), "chose " + donkey.behaviour()))
				.thenExecute(() -> donkey.hurtServer(helper.getLevel(), donkey.damageSources().mobAttack(wolf), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("flee") && donkey.reason().startsWith("hit by"),
						donkey.behaviour() + ", " + donkey.reason()))
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("alert"), "then " + donkey.behaviour()))
				.thenExecuteFor(120, () -> helper.assertTrue(flights[0] == 1, flights[0] + " flights from one hit"))
				.thenSucceed();
	}

	/** Asleep with a wolf beside it, it gets up where it lies and only then runs: a lying body never slides. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void getsUpBeforeItFlees(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.STONE, "night", EDGE);
		Vec3[] lay = {null};
		helper.onEachTick(() -> {
			if (lay[0] != null && donkey.action() != null) {
				helper.assertTrue(donkey.position().distanceTo(lay[0]) < 0.1, "slid while " + donkey.phase());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("sleep") && donkey.phase() == Phase.HOLD,
						"not asleep"))
				.thenExecute(() -> {
					lay[0] = donkey.position();
					wolf(helper, 2);
				})
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("flee"), "chose " + donkey.behaviour()))
				.thenExecute(() -> helper.assertTrue(donkey.action() != null, "ran without getting up"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.gait().equals("run") && donkey.action() == null,
						"gait " + donkey.gait()))
				.thenWaitUntil(() -> helper.assertTrue(donkey.position().distanceTo(lay[0]) > 3, "did not get away"))
				.thenSucceed();
	}

	/** Only watching a wolf 5 blocks off, it lifts its head out of the grass in 0.6 s, not at a snap. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void liftsItsHeadWithoutASnapToWatch(GameTestHelper helper) {
		leavesGrazing(helper, 5, "alert", GrazeExit.ALERT);
	}

	/** The control: a wolf it runs from still gets its head up in 0.25 s. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void liftsItsHeadAtOnceToFlee(GameTestHelper helper) {
		leavesGrazing(helper, 2, "flee", GrazeExit.URGENT);
	}

	private static void leavesGrazing(GameTestHelper helper, double blocks, String behaviour, int ticks) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "day", EDGE);
		GrazeExit exit = new GrazeExit(helper, donkey);
		helper.startSequence()
				.thenWaitUntil(exit::assertHeadDown)
				.thenExecute(() -> wolf(helper, blocks))
				.thenWaitUntil(() -> exit.assertLeaving(behaviour))
				.thenWaitUntil(() -> helper.assertFalse(isGrazing(donkey), "still grazing"))
				.thenExecuteAfter(1, () -> exit.assertTook(ticks))
				.thenSucceed();
	}

	/**
	 * Hit while its head comes up to watch: the hurry given stands, so it turns to flee once that is over. The
	 * response is chosen every 10 ticks, so the flight waits for the last 2 or so of the 12, not for another choice.
	 * When it then runs depends on how soon a random point away is found (#385), so only that it runs is checked.
	 */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void runsOnceItsHeadIsUpWhenHitMeanwhile(GameTestHelper helper) {
		Grazer donkey = spawn(helper, Blocks.GRASS_BLOCK, "day", EDGE);
		GrazeExit exit = new GrazeExit(helper, donkey);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(exit::assertHeadDown)
				.thenExecute(() -> wolf[0] = wolf(helper, 5))
				.thenWaitUntil(() -> exit.assertLeaving("alert"))
				.thenExecute(() -> donkey.hurtServer(helper.getLevel(), donkey.damageSources().mobAttack(wolf[0]), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("flee") && !isGrazing(donkey),
						"chose " + donkey.behaviour()))
				.thenExecute(() -> helper.assertTrue(exit.since() <= GrazeExit.ALERT + 4,
						"head up to flee only " + exit.since() + " ticks after it began to look up"))
				.thenWaitUntil(() -> helper.assertTrue(donkey.gait().equals("run"), "gait " + donkey.gait()))
				.thenSucceed();
	}

	/** A wolf without a mind of its own, {@code blocks} from {@link #EDGE} towards the near side of the pad. */
	private static Mob wolf(GameTestHelper helper, double blocks) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, EDGE.add(0, 0, blocks));
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting) {
		return spawn(helper, floor, setting, CENTRE);
	}

	private static Grazer spawn(GameTestHelper helper, Block floor, String setting, Vec3 at) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, floor);
			}
		}
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, at);
		donkey.automatic(setting);
		return donkey;
	}

	private static boolean isGrazing(Grazer donkey) {
		return donkey.action() != null && donkey.action().name().equals("graze");
	}
}
