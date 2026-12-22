package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The badger digs prey out of a burrow by its own generated plan (#450): hungry, it walks to a rabbit on the lab's burrow
 * mark, digs for it, kills it and eats it there. A rabbit in the open it leaves alone.
 */
public final class DiggerGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);
	/** The burrow mark, 8 blocks from it. */
	private static final BlockPos HOLE = new BlockPos(14, 2, 12);

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aBadgerDigsARabbitOutAndEatsIt(GameTestHelper helper) {
		ground(helper);
		helper.setBlock(HOLE, Blocks.CARPET.brown());
		var badger = helper.spawnWithNoFreeWill(Species.BADGER, START);
		badger.automatic("day");
		var rabbit = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, Vec3.atBottomCenterOf(HOLE));
		rabbit.manual();
		List<String> trace = trace(helper, badger);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains(" dig_out: ")),
						"no dig: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(!rabbit.isAlive(), "not killed: " + trace))
				.thenExecute(() -> {
					helper.assertTrue(rabbit.getLastHurtByMob() == badger, "killed by something else");
					helper.assertTrue(badger.needs().hunger() > 0.5, "fed before it ate: " + trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(badger.behaviour().equals("eat_kill") && badger.action() != null
						&& badger.phase() == MobAnimation.Phase.HOLD, "not eating: " + trace))
				.thenSucceed();
	}

	/** It has no chase: a rabbit off any burrow stays unharmed, while the badger feeds as it otherwise would. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 40)
	public void aBadgerLeavesARabbitInTheOpen(GameTestHelper helper) {
		ground(helper);
		var badger = helper.spawnWithNoFreeWill(Species.BADGER, START);
		badger.automatic("day");
		var rabbit = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, Vec3.atBottomCenterOf(HOLE));
		rabbit.manual();
		List<String> trace = trace(helper, badger);
		helper.onEachTick(() -> helper.assertFalse(badger.behaviour().equals("dig_out"), "dug: " + trace));
		helper.startSequence()
				.thenIdle(30 * SECOND)
				.thenExecute(() -> helper.assertTrue(rabbit.getHealth() == rabbit.getMaxHealth(), "hurt: " + trace))
				.thenSucceed();
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** Each new line with the animal's age when it came. */
	private static List<String> trace(GameTestHelper helper, Grazer mob) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = mob.behaviour() + ": " + mob.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(mob.tickCount + " " + now);
			}
		});
		return trace;
	}
}
