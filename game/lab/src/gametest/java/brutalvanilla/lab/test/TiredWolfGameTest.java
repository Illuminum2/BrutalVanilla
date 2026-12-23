package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Not for main: what a tired, hungry wolf does with prey and a threat near it. Each scene logs and passes. */
public final class TiredWolfGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 WOLF = new Vec3(4.5, 2.0, 12.5);
	private static final int TICKS = 1800;

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void aloneWithPrey(GameTestHelper helper) {
		run(helper, "alone", "day", 1, 0, true, null);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void aloneAtNight(GameTestHelper helper) {
		run(helper, "alone, night", "night", 1, 0, true, null);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void packWithPrey(GameTestHelper helper) {
		run(helper, "pack", "day", 3, 0, true, null);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void threatAndPrey(GameTestHelper helper) {
		run(helper, "threat at 8.8", "day", 1, 8.8, true, EntityTypes.WOLF);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void threatNoPrey(GameTestHelper helper) {
		run(helper, "threat at 8.8, no prey", "day", 1, 8.8, false, EntityTypes.WOLF);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void packThreatAndPrey(GameTestHelper helper) {
		run(helper, "pack, threat at 8.8", "day", 3, 8.8, true, EntityTypes.WOLF);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 64)
	public void farThreatAndPrey(GameTestHelper helper) {
		run(helper, "threat at 14", "day", 1, 14, true, EntityTypes.WOLF);
	}

	private static void run(GameTestHelper helper, String scene, String time, int wolves, double threatAt, boolean prey,
			EntityType<?> threat) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		List<Grazer> pack = new ArrayList<>();
		for (int i = 0; i < wolves; i++) {
			Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, WOLF.add(0, 0, 3 * i));
			wolf.automatic(time);
			wolf.drives(1, 1, false);
			pack.add(wolf);
		}
		if (threat != null) {
			var other = helper.spawn(threat, WOLF.add(threatAt, 0, 0));
			if (other instanceof net.minecraft.world.entity.Mob mob) {
				mob.setNoAi(true);
			}
		}
		Grazer sheep = prey ? helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, WOLF.add(12, 0, 8)) : null;
		if (sheep != null) {
			sheep.manual();
		}
		String[] last = new String[wolves];
		helper.onEachTick(() -> {
			for (int i = 0; i < wolves; i++) {
				Grazer wolf = pack.get(i);
				String now = wolf.behaviour() + ": " + wolf.reason().replaceAll("[0-9.]+", "#");
				if (!now.equals(last[i]) && wolf.needs() != null) {
					last[i] = now;
					System.out.printf("TIREDWOLF [%s] %d wolf%d %s: %s (hunger %.2f tired %.2f, prey %s)%n", scene, helper.getTick(),
							i, wolf.behaviour(), wolf.reason(), wolf.needs().hunger(), wolf.needs().tired(),
							sheep == null ? "none" : sheep.isAlive() ? "alive" : "dead");
				}
			}
		});
		helper.runAfterDelay(TICKS, helper::succeed);
	}
}
