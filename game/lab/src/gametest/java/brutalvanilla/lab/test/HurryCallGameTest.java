package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Measuring only, not for main: how each species hurries back to its group. */
public final class HurryCallGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	private static void run(GameTestHelper helper, String name, EntityType<Grazer> type, double off, String mode) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
				boolean wall = (mode.equals("call") || mode.equals("dusk") || mode.equals("night")) && x + z == 24 && x > 3 && z > 3;
				for (int y = 2; y < 7; y++) {
					helper.setBlock(x, y, z, wall || (mode.equals("call") || mode.equals("dusk") || mode.equals("night")) && x + z == 25 && x > 3 && z > 3 ? Blocks.STONE : Blocks.AIR);
				}
			}
		}
		Grazer a = helper.spawnWithNoFreeWill(type, new Vec3(1.5, 2, 1.5));
		Grazer b = helper.spawnWithNoFreeWill(type, new Vec3(1.5 + off, 2, 1.5 + off));
		a.automatic("morning");
		if (mode.equals("still")) {
			b.manual();
		} else {
			a.automatic(mode.equals("dusk") ? "dusk" : mode.equals("night") ? "evening" : "morning");
			a.drives(0, 0, false);
			b.automatic(mode.equals("call") ? "idle" : mode.equals("dusk") ? "dusk" : mode.equals("night") ? "evening" : "morning");
			b.drives(0, 0, true);
		}
		StringBuilder log = new StringBuilder();
		String[] last = {"", ""};
		Vec3[] was = {a.position()};
		double[] top = {0};
		int[] n = {0};
		helper.onEachTick(() -> {
			n[0]++;
			top[0] = Math.max(top[0], a.position().subtract(was[0]).horizontalDistance() * 20);
			was[0] = a.position();
			Grazer[] both = {a, b};
			for (int i = 0; i < 2; i++) {
				String now = both[i].behaviour() + "/" + both[i].gait();
				if (!now.equals(last[i]) && (i == 0 || !mode.equals("still"))) {
					last[i] = now;
					log.append(String.format(Locale.ROOT, " | %s%d %s %.1f", i == 0 ? "" : "b", n[0], now, a.distanceTo(b)));
				}
			}
		});
		helper.runAfterDelay(1200, () -> {
			System.out.println(String.format(Locale.ROOT, "HURRY %s %s end %.1f top %.1f", mode, name, a.distanceTo(b), top[0]) + log);
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void duskDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "dusk");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void nightDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "night");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void duskGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "dusk");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void nightGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "night");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void duskSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "dusk");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void nightSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "night");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void duskLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 21, "dusk");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void nightLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 21, "night");
	}
}
