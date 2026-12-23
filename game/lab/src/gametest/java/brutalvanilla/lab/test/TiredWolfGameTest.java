package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Not for main: what a tired, hungry wolf does with prey and a threat near it. Each scene logs and passes. */
public final class TiredWolfGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 WOLF = new Vec3(4.5, 2.0, 12.5);

	@GameTest(structure = PAD, maxTicks = 6200, padding = 64)
	public void passesEvery6(GameTestHelper helper) {
		run(helper, "passes 6 s", 120);
	}

	@GameTest(structure = PAD, maxTicks = 6200, padding = 64)
	public void passesEvery12(GameTestHelper helper) {
		run(helper, "passes 12 s", 240);
	}

	@GameTest(structure = PAD, maxTicks = 6200, padding = 64)
	public void passesEvery30(GameTestHelper helper) {
		run(helper, "passes 30 s", 600);
	}

	@GameTest(structure = PAD, maxTicks = 6200, padding = 64)
	public void nobodyPasses(GameTestHelper helper) {
		run(helper, "nobody", 0);
	}

	/** Two wolves, as one alone would flee; a threat stands 8.8 blocks off for 2 s of each period, else 30 above. */
	private static void run(GameTestHelper helper, String scene, int period) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, WOLF);
		wolf.automatic("day");
		wolf.drives(0.7, 0.95, false);
		Grazer mate = helper.spawnWithNoFreeWill(Species.GREY_WOLF, WOLF.add(0, 0, 3));
		mate.manual();
		Mob threat = period == 0 ? null : helper.spawn(EntityTypes.WOLF, WOLF.add(0, 30, 0));
		if (threat != null) {
			threat.setNoAi(true);
		}
		Grazer[] sheep = {helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, WOLF.add(12, 0, 8))};
		sheep[0].manual();
		// Asleep, woken, kills, eating, near but out of sight, tick of the last death.
		int[] count = {0, 0, 0, 0, 0, 0};
		String[] last = {""};
		StringBuilder first = new StringBuilder();
		helper.onEachTick(() -> {
			if (threat != null) {
				boolean near = helper.getTick() % period >= period - 40;
				Vec3 at = wolf.position().add(near ? helper.relativeVec(wolf.position()).x > 12.5 ? -8.8 : 8.8 : 0, near ? 0 : 30, 0);
				threat.setPos(at.x, at.y, at.z);
			}
			String now = wolf.behaviour();
			if (wolf.reason().startsWith("woken: fear") && !last[0].startsWith("woken: fear")) {
				count[1]++;
			}
			last[0] = wolf.reason();
			count[0] += now.equals("sleep") ? 1 : 0;
			count[3] += now.equals("eat_kill") && wolf.reason().equals("eating") ? 1 : 0;
			if (threat != null && helper.getTick() % period == period - 10 && !wolf.hasLineOfSight(threat)) {
				count[4]++;
			}
			if (!sheep[0].isAlive() && count[5] == 0) {
				count[2]++;
				count[5] = (int) helper.getTick();
			} else if (count[5] > 0 && helper.getTick() > count[5] + 1200) {
				count[5] = 0;
				sheep[0] = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, WOLF.add(12, 0, 8));
				sheep[0].manual();
			}
			if (helper.getTick() % 600 == 0 && wolf.needs() != null) {
				first.append(String.format(" %d:h%.2f/t%.2f", helper.getTick(), wolf.needs().hunger(), wolf.needs().tired()));
			}
		});
		helper.runAfterDelay(6000, () -> {
			System.out.printf("TIREDWOLF [%s] slept %d of 6000, woken by fear %d, kills %d, ate %d ticks, unseen %d;%s%n", scene, count[0],
					count[1], count[2], count[3], count[4], first);
			helper.succeed();
		});
	}
}
