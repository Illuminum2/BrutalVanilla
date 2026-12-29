package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A whole dig on live prey (#385, #450): both animals live by their own compiled plan. {@link DigOutGameTest} has the
 * dig's rules on prey that is held still.
 */
public final class BadgerDigGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final BlockPos BURROW = new BlockPos(12, 2, 12);
	private static final Vec3 BADGER = new Vec3(4.5, 2.0, 12.5);

	/** It smells the rabbit asleep in its burrow, digs it out, kills it and eats its fill. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aBadgerDigsOutASleepingRabbit(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		// The lab's mark for a burrow.
		helper.setBlock(BURROW, Blocks.CARPET.brown());
		var rabbit = spawn(helper, Species.EUROPEAN_RABBIT, Vec3.atBottomCenterOf(BURROW), "tired", 0, 0.9, 3, 1);
		List<Grazer> badger = new ArrayList<>();
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			note(trace, rabbit);
			badger.forEach(b -> note(trace, b));
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rabbit.action() != null && rabbit.action().name().equals("sleep"),
						"not asleep: " + trace))
				.thenExecute(() -> badger.add(spawn(helper, Species.BADGER, BADGER, "evening", 0.9, 0, 24, 3)))
				.thenWaitUntil(() -> helper.assertTrue(!rabbit.isAlive(), "not killed: " + trace))
				.thenExecute(() -> helper.assertTrue(rabbit.getLastHurtByMob() == badger.getFirst()
						&& trace.stream().anyMatch(t -> t.contains("badger dig_out")), "not dug out: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("badger eat_kill"))
						&& badger.getFirst().needs().hunger() < 0.05, "not fed: " + trace))
				.thenSucceed();
	}

	/** Its health and damage are test values: no species has its own yet. */
	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting, double hunger,
			double tired, double health, double damage) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
		mob.setHealth(mob.getMaxHealth());
		mob.automatic(setting);
		mob.drives(hunger, tired, false);
		return mob;
	}

	private static void note(List<String> trace, Grazer mob) {
		String now = mob.name() + " " + mob.behaviour() + ": " + mob.reason().replaceAll("[0-9.]+", "#");
		if (trace.stream().noneMatch(t -> t.contains(now))) {
			trace.add(mob.tickCount + " " + now);
		}
	}
}
