package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A hit gets a sleeper up by its plan's {@code wake} (design §7) although its threat responses are deferred (#385).
 * The cattle's are, and its {@code wake} is {@code hurry}. {@link ReviewGameTest} has the bison, whose responses run.
 */
public final class HitWakesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	/** Ticks for the hurried way up; the sleep clip released takes far longer. */
	private static final int QUICK = 40;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitWakesTheSleeper(GameTestHelper helper) {
		hitWhile(helper, Phase.HOLD);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitWhileLyingDownGetsItUp(GameTestHelper helper) {
		hitWhile(helper, Phase.IN);
	}

	/** Hit while it still stood, it lies down and falls asleep undisturbed: that hit is over. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHitBeforeItLiesDownDoesNotWakeIt(GameTestHelper helper) {
		Grazer cow = spawn(helper, "morning");
		helper.onEachTick(() -> helper.assertFalse(cow.reason().startsWith("woken"), "got up: " + cow.reason()));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					hit(helper, cow);
					cow.automatic("night");
				})
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow), "not lying down"))
				.thenExecute(() -> helper.assertTrue(cow.getLastHurtByMob() != null, "the game forgot the hit already"))
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow) && cow.phase() == Phase.HOLD, "not asleep"))
				.thenSucceed();
	}

	/** Still tired at night, it would sleep for minutes without the hit. */
	private static void hitWhile(GameTestHelper helper, Phase phase) {
		Grazer cow = spawn(helper, "night");
		int[] at = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sleeps(cow) && cow.phase() == phase, "not in " + phase))
				.thenExecute(() -> {
					hit(helper, cow);
					at[0] = cow.tickCount;
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(cow.reason().equals("woken: hit by wolf"),
						"sleeps on: " + cow.reason()))
				.thenWaitUntil(() -> helper.assertFalse(sleeps(cow), "still in its sleep clip"))
				.thenExecute(() -> helper.assertTrue(cow.tickCount - at[0] <= QUICK,
						"up only after " + (cow.tickCount - at[0]) + " ticks"))
				.thenSucceed();
	}

	private static void hit(GameTestHelper helper, Grazer cow) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 0, 2));
		cow.hurtServer(helper.getLevel(), cow.damageSources().mobAttack(wolf), 1.0F);
	}

	private static Grazer spawn(GameTestHelper helper, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, CENTRE);
		cow.automatic(setting);
		return cow;
	}

	private static boolean sleeps(Grazer cow) {
		return cow.action() != null && cow.action().name().equals("sleep");
	}
}
