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
public final class HurryAllGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	private static void run(GameTestHelper helper, String name, EntityType<Grazer> type, double off, String mode) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
				boolean wall = mode.equals("call") && x + z == 24 && x > 3 && z > 3;
				for (int y = 2; y < 7; y++) {
					helper.setBlock(x, y, z, wall || mode.equals("call") && x + z == 25 && x > 3 && z > 3 ? Blocks.STONE : Blocks.AIR);
				}
			}
		}
		Grazer a = helper.spawnWithNoFreeWill(type, new Vec3(1.5, 2, 1.5));
		Grazer b = helper.spawnWithNoFreeWill(type, new Vec3(1.5 + off, 2, 1.5 + off));
		a.automatic("morning");
		if (mode.equals("still")) {
			b.manual();
		} else {
			b.automatic(mode.equals("call") ? "idle" : "morning");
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
	public void stillAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 16.4, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 16.4, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 16.4, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 16.4, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 16.4, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 16.4, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void livePlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void stillSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "still");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void liveSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "live");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 21, "call");
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void callSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 21, "call");
	}
}
