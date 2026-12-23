package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Put in a pool two and three blocks deep, does it get out before it runs out of air? Not for main. */
public final class MoosePoolCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose2a(GameTestHelper h) { run(h, Species.MOOSE, 2, 3); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose2b(GameTestHelper h) { run(h, Species.MOOSE, 2, 1); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose2c(GameTestHelper h) { run(h, Species.MOOSE, 2, 2.3); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose3a(GameTestHelper h) { run(h, Species.MOOSE, 3, 3); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose3b(GameTestHelper h) { run(h, Species.MOOSE, 3, 0); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void moose1(GameTestHelper h) { run(h, Species.MOOSE, 1, 3); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void deer2(GameTestHelper h) { run(h, Species.RED_DEER, 2, 1); }
	@GameTest(structure = PAD, maxTicks = 1500, padding = 24) public void bear2(GameTestHelper h) { run(h, Species.BEAR, 2, 1); }

	private static void run(GameTestHelper h, EntityType<Grazer> type, int depth, double y) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean pool = x >= 7 && x <= 17 && z >= 7 && z <= 17;
				for (int py = -1; py <= 2; py++) {
					h.setBlock(x, py, z, pool && py > 2 - depth ? Blocks.WATER : py == 2 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer mob = h.spawnWithNoFreeWill(type, new Vec3(12.5, y, 12.5));
		mob.automatic("day");
		float[] low = {9999, 9999};
		int[] out = {-1};
		h.onEachTick(() -> {
			low[0] = Math.min(low[0], mob.getAirSupply());
			low[1] = Math.min(low[1], mob.getHealth());
			if (out[0] < 0 && mob.tickCount > 20 && mob.onGround() && !mob.isInWater()) {
				out[0] = mob.tickCount;
			}
			if (h.getTick() % 100 == 20) {
				Vec3 at = h.relativeVec(mob.position());
				LabMod.LOGGER.info("POOL {} depth {} from {} t {} at {} eye {} air {} hp {} water {} ground {} {} {}: {}", mob.name(), depth, y,
						h.getTick(), String.format("%.1f %.2f %.1f", at.x, at.y, at.z), String.format("%.2f", mob.getEyeHeight()),
						mob.getAirSupply(), mob.getHealth(), mob.isInWater(), mob.onGround(), mob.behaviour(), mob.gait(), mob.reason());
			}
		});
		h.runAfterDelay(1420, () -> {
			LabMod.LOGGER.info("POOLEND {} depth {} from {} outAt {} lowestAir {} lowestHp {} alive {}", mob.name(), depth, y, out[0], low[0], low[1], mob.isAlive());
			h.succeed();
		});
	}
}
