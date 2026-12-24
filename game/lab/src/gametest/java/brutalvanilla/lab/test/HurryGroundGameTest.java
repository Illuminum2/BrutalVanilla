package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Measuring only, not for main: hurrying back to the group on slopes, among trees, over water, in groups, to far calls. */
public final class HurryGroundGameTest {
	private static final String STRIP = "brutalvanilla-lab-test:strip";
	private static final int LONG = 76, WIDE = 25;

	/** The highest ground block at this column. */
	private static int top(String mode, int x) {
		if (mode.equals("valley")) {
			// Two flat heights with a dip of five blocks between them, a step every two blocks.
			return x < 8 ? 8 : x < 18 ? 8 - (x - 6) / 2 + (x - 6) / 12 : Math.clamp(3 + (x - 14) / 2, 3, 8);
		}
		return mode.equals("slope") ? Math.clamp(3 + (x - 4) / 3, 3, 13) : 5;
	}

	private static void ground(GameTestHelper helper, String mode) {
		for (int x = 0; x < LONG; x++) {
			for (int z = 0; z < WIDE; z++) {
				boolean water = x >= 12 && x < 18 && (mode.equals("river") || mode.equals("pond") && z < 18);
				int top = top(mode, x);
				for (int y = 1; y <= top; y++) {
					helper.setBlock(x, y, z, water && y > 2 ? Blocks.WATER : Blocks.STONE);
				}
				boolean edge = x == 0 || z == 0 || x == LONG - 1 || z == WIDE - 1;
				boolean trunk = mode.equals("wood") && x > 6 && x < 32 && x % 4 == 0 && (z + x / 4 * 2) % 5 == 0;
				boolean wall = mode.startsWith("call") && x == 20 && z > 5;
				for (int y = top + 1; y < top + 6; y++) {
					helper.setBlock(x, y, z, edge ? Blocks.BARRIER : wall ? Blocks.STONE : trunk ? Blocks.OAK_LOG : Blocks.AIR);
				}
			}
		}
	}

	private static Grazer put(GameTestHelper helper, EntityType<Grazer> type, String mode, double x, double z, String setting) {
		Grazer animal = helper.spawnWithNoFreeWill(type, new Vec3(x, top(mode, (int) x) + 1, z));
		if (setting.isEmpty()) {
			animal.manual();
		} else {
			animal.automatic(setting);
		}
		return animal;
	}

	private static double nearest(Grazer a, List<Grazer> all) {
		return all.stream().filter(o -> o != a).mapToDouble(a::distanceTo).min().orElseThrow();
	}

	private static void run(GameTestHelper helper, String name, EntityType<Grazer> type, double off, String mode) {
		ground(helper, mode);
		List<Grazer> all = new ArrayList<>();
		all.add(put(helper, type, mode, 3.5, 12.5, "morning"));
		double far = 3.5 + off;
		String others = mode.equals("free") ? "morning" : mode.startsWith("call") ? "idle" : "";
		if (mode.startsWith("call") && type != Species.DONKEY) {
			all.get(0).automatic("evening");
			all.get(0).drives(0, 0, false);
			others = "evening";
		}
		all.add(put(helper, type, mode, far, 12.5, others));
		if (mode.startsWith("call")) {
			all.get(1).drives(0, 0, true);
		}
		int logged = 1;
		if (mode.equals("herd") || mode.equals("free") || mode.equals("pair")) {
			all.add(put(helper, type, mode, far + 5, 8.5, others));
			all.add(put(helper, type, mode, far + 5, 16.5, others));
		}
		if (mode.equals("pair") || mode.equals("free")) {
			all.add(put(helper, type, mode, 3.5, 17.5, "morning"));
		}
		if (mode.equals("free")) {
			logged = all.size();
		}
		int watched = logged;
		StringBuilder log = new StringBuilder();
		String[] last = new String[all.size()];
		int[] n = {0}, starts = {0}, arrived = {-1};
		double[] best = {1e9}, health = {all.get(0).getHealth()};
		helper.onEachTick(() -> {
			n[0]++;
			Grazer a = all.get(0);
			double d = a.distanceTo(all.get(1));
			best[0] = Math.min(best[0], d);
			for (int i = 0; i < watched; i++) {
				Grazer one = all.get(i);
				String now = one.behaviour() + "/" + one.gait();
				if (!now.equals(last[i])) {
					if (i == 0 && one.behaviour().startsWith("follow")) {
						starts[0]++;
					}
					last[i] = now;
					if (log.length() < 1500) {
						log.append(String.format(Locale.ROOT, " | %d:%d %s x%.0f near %.1f (%s)", i, n[0], now,
								helper.relativeVec(one.position()).x, nearest(one, all), one.reason()));
					}
				}
			}
			if (arrived[0] < 0 && d < 13) {
				arrived[0] = n[0];
			}
		});
		helper.runAfterDelay(1200, () -> {
			Grazer a = all.get(0);
			System.out.println(String.format(Locale.ROOT, "HURRY %s %s arrived %d best %.1f end %.1f starts %d hurt %.0f",
					mode, name, arrived[0], best[0], a.distanceTo(all.get(1)), starts[0], health[0] - a.getHealth()) + log);
			helper.succeed();
		});
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopePlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void slopeSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "slope");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleyReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleySaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void valleySpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "valley");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void riverSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "river");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pondSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "pond");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void herdSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "herd");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairPlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void pairSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "pair");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeAddax(GameTestHelper helper) {
		run(helper, "ADDAX", Species.ADDAX, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeAlpineChamois(GameTestHelper helper) {
		run(helper, "ALPINE_CHAMOIS", Species.ALPINE_CHAMOIS, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeAlpineIbex(GameTestHelper helper) {
		run(helper, "ALPINE_IBEX", Species.ALPINE_IBEX, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeCapybara(GameTestHelper helper) {
		run(helper, "CAPYBARA", Species.CAPYBARA, 23, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeCattle(GameTestHelper helper) {
		run(helper, "CATTLE", Species.CATTLE, 23, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeChicken(GameTestHelper helper) {
		run(helper, "CHICKEN", Species.CHICKEN, 23, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeCommonOstrich(GameTestHelper helper) {
		run(helper, "COMMON_OSTRICH", Species.COMMON_OSTRICH, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeDomesticSheep(GameTestHelper helper) {
		run(helper, "DOMESTIC_SHEEP", Species.DOMESTIC_SHEEP, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeDromedary(GameTestHelper helper) {
		run(helper, "DROMEDARY", Species.DROMEDARY, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeGoblin(GameTestHelper helper) {
		run(helper, "GOBLIN", Species.GOBLIN, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeHorse(GameTestHelper helper) {
		run(helper, "HORSE", Species.HORSE, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeLion(GameTestHelper helper) {
		run(helper, "LION", Species.LION, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freePlainsZebra(GameTestHelper helper) {
		run(helper, "PLAINS_ZEBRA", Species.PLAINS_ZEBRA, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeRedDeer(GameTestHelper helper) {
		run(helper, "RED_DEER", Species.RED_DEER, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeReindeer(GameTestHelper helper) {
		run(helper, "REINDEER", Species.REINDEER, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeReticulatedGiraffe(GameTestHelper helper) {
		run(helper, "RETICULATED_GIRAFFE", Species.RETICULATED_GIRAFFE, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeSaigaAntelope(GameTestHelper helper) {
		run(helper, "SAIGA_ANTELOPE", Species.SAIGA_ANTELOPE, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void freeSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 30, "free");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfarDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 45, "callfar");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfarGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 45, "callfar");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfarSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 45, "callfar");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfartherDonkey(GameTestHelper helper) {
		run(helper, "DONKEY", Species.DONKEY, 60, "callfarther");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfartherGreyWolf(GameTestHelper helper) {
		run(helper, "GREY_WOLF", Species.GREY_WOLF, 60, "callfarther");
	}

	@GameTest(structure = STRIP, maxTicks = 1300, padding = 8)
	public void callfartherSpottedHyena(GameTestHelper helper) {
		run(helper, "SPOTTED_HYENA", Species.SPOTTED_HYENA, 60, "callfarther");
	}
}
