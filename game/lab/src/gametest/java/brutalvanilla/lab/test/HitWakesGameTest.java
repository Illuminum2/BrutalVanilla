package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CattlePlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A hit gets a sleeper up by its plan's {@code wake} (design §7) although its threat responses are deferred (#385).
 * The cattle's plan without them, whose {@code wake} is {@code hurry}. {@link ReviewGameTest} has the bison, whose responses run.
 */
public final class HitWakesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	/** Ticks for the hurried way up; the sleep clip released takes far longer. */
	private static final int QUICK = 40;
	private static final double TIRED = 0.9;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitWakesTheSleeper(GameTestHelper helper) {
		hitWhile(helper, Phase.HOLD);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitWhileLyingDownGetsItUp(GameTestHelper helper) {
		hitWhile(helper, Phase.IN);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void aBrokenSleepTakesOffItsShare(GameTestHelper helper) {
		Grazer cow = spawn(helper);
		var rest = CattlePlan.PLAN.rest();
		int hold = 200;
		GroundRoutine routine = routine(helper, cow, TIRED, new GroundPlan.Rest(new GroundPlan.Action(rest.action().name(),
				rest.action().clip(), new GroundPlan.Duration(hold, hold)), rest.tiredAbove(), rest.time(), rest.either(),
				rest.hurry(), rest.wakeAbove(), rest.at()));
		BrokenSleep.takesOffItsShare(helper, () -> sleeps(cow) && cow.phase() == Phase.HOLD, hold, () -> hit(helper, cow),
				() -> routine.needs().tired());
	}

	/** Hit while it still stood, it lies down and falls asleep undisturbed: that hit is over. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitBeforeItLiesDownDoesNotWakeIt(GameTestHelper helper) {
		Grazer cow = spawn(helper);
		GroundRoutine routine = routine(helper, cow, 0);
		helper.onEachTick(() -> helper.assertFalse(routine.reason().startsWith("woken"), "got up: " + routine.reason()));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					hit(helper, cow);
					routine.drives(0, TIRED, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow), "not lying down"))
				.thenExecute(() -> helper.assertTrue(cow.getLastHurtByMob() != null, "the game forgot the hit already"))
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow) && cow.phase() == Phase.HOLD, "not asleep"))
				.thenSucceed();
	}

	/** The bat's own plan: hanging by day, it lets go in a hurry rather than sleep its clip's loop out. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aHitBatLetsGoAtOnce(GameTestHelper helper) {
		helper.setBlock(12, 7, 12, Blocks.STONE);
		LabAnimal bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(12.5, 6, 12.5));
		bat.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.action() != null && bat.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> {
					Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(3.5, 2, 3.5));
					bat.hurtServer(helper.getLevel(), bat.damageSources().mobAttack(wolf), 0.5F);
				})
				.thenExecuteAfter(QUICK, () -> helper.assertTrue(bat.action() == null,
						"still hanging: " + bat.behaviour() + ", " + bat.reason()))
				.thenSucceed();
	}

	/** Its plan's {@code wake_above} 0.8 of an alert within 20: within 4 blocks, and it does not hang so near again. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aThreatNearGetsASleepingBatUp(GameTestHelper helper) {
		LabAnimal bat = sleepingBat(helper);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.action() != null && bat.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, 2, 13.5)))
				.thenExecuteAfter(QUICK, () -> helper.assertTrue(bat.action() == null,
						"still hanging: " + bat.behaviour() + ", " + bat.reason()))
				.thenExecuteFor(400, () -> helper.assertTrue(bat.action() == null || bat.distanceTo(wolf[0]) > 4,
						"hangs beside it: " + bat.reason() + " at " + bat.distanceTo(wolf[0])))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aThreatFartherOffDoesNotWakeABat(GameTestHelper helper) {
		LabAnimal bat = sleepingBat(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.action() != null && bat.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(18.5, 2, 12.5)))
				.thenExecuteFor(200, () -> helper.assertTrue(bat.action() != null && bat.phase() == Phase.HOLD,
						"woke: " + bat.reason()))
				.thenSucceed();
	}

	/** A pipistrelle hanging by day two blocks above the floor. */
	private static LabAnimal sleepingBat(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		helper.setBlock(12, 5, 12, Blocks.STONE);
		LabAnimal bat = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(12.5, 4, 12.5));
		bat.automatic("day");
		return bat;
	}

	/** Still tired at night, it would sleep for minutes without the hit. */
	private static void hitWhile(GameTestHelper helper, Phase phase) {
		Grazer cow = spawn(helper);
		GroundRoutine routine = routine(helper, cow, TIRED);
		int[] at = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow) && cow.phase() == phase, "not in " + phase))
				.thenExecute(() -> {
					hit(helper, cow);
					at[0] = cow.tickCount;
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(routine.reason().equals("woken: hit by wolf"),
						"sleeps on: " + routine.reason()))
				.thenWaitUntil(() -> helper.assertFalse(sleeps(cow), "still in its sleep clip"))
				.thenExecute(() -> helper.assertTrue(cow.tickCount - at[0] <= QUICK,
						"up only after " + (cow.tickCount - at[0]) + " ticks"))
				.thenSucceed();
	}

	private static void hit(GameTestHelper helper, Grazer cow) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 2));
		cow.hurtServer(helper.getLevel(), cow.damageSources().mobAttack(wolf), 1.0F);
	}

	private static Grazer spawn(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, CENTRE);
		cow.manual();
		return cow;
	}

	/** Its routine at night without threat responses, which the test runs itself. */
	private static GroundRoutine routine(GameTestHelper helper, Grazer cow, double tired) {
		return routine(helper, cow, tired, CattlePlan.PLAN.rest());
	}

	private static GroundRoutine routine(GameTestHelper helper, Grazer cow, double tired, GroundPlan.Rest rest) {
		GroundPlan plan = CattlePlan.PLAN;
		GroundRoutine routine = new GroundRoutine(
				new GroundPlan(plan.wander(), plan.feeds(), rest, null, null, null), cow, GroundSite.GRASS, 1);
		routine.drives(0, tired, false);
		helper.onEachTick(() -> routine.tick(LabAnimal.NIGHT));
		return routine;
	}

	private static boolean sleeps(Grazer cow) {
		return cow.action() != null && cow.action().name().equals("sleep");
	}
}
