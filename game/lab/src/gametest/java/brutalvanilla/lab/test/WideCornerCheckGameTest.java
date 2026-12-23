package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every species on a path round the end of a trench. Not for main. */
public final class WideCornerCheckGameTest {
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_addax(GameTestHelper h) { run(h, Species.ADDAX, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_african_bush_elephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_alpine_chamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_alpine_ibex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_alpine_marmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_badger(GameTestHelper h) { run(h, Species.BADGER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_bear(GameTestHelper h) { run(h, Species.BEAR, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_brown_throated_sloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_cattle(GameTestHelper h) { run(h, Species.CATTLE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_chicken(GameTestHelper h) { run(h, Species.CHICKEN, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_common_hippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_common_ostrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_common_pipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_domestic_cat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_domestic_sheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_donkey(GameTestHelper h) { run(h, Species.DONKEY, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_dromedary(GameTestHelper h) { run(h, Species.DROMEDARY, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_eurasian_lynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_european_herring_gull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_european_rabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_fennec_fox(GameTestHelper h) { run(h, Species.FENNEC_FOX, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_goblin(GameTestHelper h) { run(h, Species.GOBLIN, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_golden_eagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_great_white_shark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_grey_wolf(GameTestHelper h) { run(h, Species.GREY_WOLF, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_griffon_vulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_heron(GameTestHelper h) { run(h, Species.HERON, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_horse(GameTestHelper h) { run(h, Species.HORSE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_lion(GameTestHelper h) { run(h, Species.LION, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_moose(GameTestHelper h) { run(h, Species.MOOSE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_musk_ox(GameTestHelper h) { run(h, Species.MUSK_OX, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_northern_pike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_ocelot(GameTestHelper h) { run(h, Species.OCELOT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_orca(GameTestHelper h) { run(h, Species.ORCA, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_parrot(GameTestHelper h) { run(h, Species.PARROT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_plains_zebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_polar_bear(GameTestHelper h) { run(h, Species.POLAR_BEAR, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_red_deer(GameTestHelper h) { run(h, Species.RED_DEER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_red_squirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_reindeer(GameTestHelper h) { run(h, Species.REINDEER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_reticulated_giraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_sabre_toothed_tiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_saiga_antelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_sand_cat(GameTestHelper h) { run(h, Species.SAND_CAT, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_spotted_hyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_striped_skunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_three_banded_armadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_tiger(GameTestHelper h) { run(h, Species.TIGER, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_walrus(GameTestHelper h) { run(h, Species.WALRUS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_western_capercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_white_rhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_wild_boar(GameTestHelper h) { run(h, Species.WILD_BOAR, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side0_woolly_rhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_addax(GameTestHelper h) { run(h, Species.ADDAX, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_african_bush_elephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_alpine_chamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_alpine_ibex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_alpine_marmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_badger(GameTestHelper h) { run(h, Species.BADGER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_bear(GameTestHelper h) { run(h, Species.BEAR, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_brown_throated_sloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_cattle(GameTestHelper h) { run(h, Species.CATTLE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_chicken(GameTestHelper h) { run(h, Species.CHICKEN, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_common_hippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_common_ostrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_common_pipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_domestic_cat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_domestic_sheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_donkey(GameTestHelper h) { run(h, Species.DONKEY, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_dromedary(GameTestHelper h) { run(h, Species.DROMEDARY, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_eurasian_lynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_european_herring_gull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_european_rabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_fennec_fox(GameTestHelper h) { run(h, Species.FENNEC_FOX, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_goblin(GameTestHelper h) { run(h, Species.GOBLIN, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_golden_eagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_great_white_shark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_grey_wolf(GameTestHelper h) { run(h, Species.GREY_WOLF, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_griffon_vulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_heron(GameTestHelper h) { run(h, Species.HERON, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_horse(GameTestHelper h) { run(h, Species.HORSE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_lion(GameTestHelper h) { run(h, Species.LION, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_moose(GameTestHelper h) { run(h, Species.MOOSE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_musk_ox(GameTestHelper h) { run(h, Species.MUSK_OX, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_northern_pike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_ocelot(GameTestHelper h) { run(h, Species.OCELOT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_orca(GameTestHelper h) { run(h, Species.ORCA, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_parrot(GameTestHelper h) { run(h, Species.PARROT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_plains_zebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_polar_bear(GameTestHelper h) { run(h, Species.POLAR_BEAR, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_red_deer(GameTestHelper h) { run(h, Species.RED_DEER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_red_squirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_reindeer(GameTestHelper h) { run(h, Species.REINDEER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_reticulated_giraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_sabre_toothed_tiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_saiga_antelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_sand_cat(GameTestHelper h) { run(h, Species.SAND_CAT, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_spotted_hyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_striped_skunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_three_banded_armadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_tiger(GameTestHelper h) { run(h, Species.TIGER, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_walrus(GameTestHelper h) { run(h, Species.WALRUS, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_western_capercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_white_rhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_wild_boar(GameTestHelper h) { run(h, Species.WILD_BOAR, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 450, padding = 16) public void side1_woolly_rhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, true); }

	private static void run(GameTestHelper h, EntityType<Grazer> type, boolean mirror) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean gap = x >= 11 && x <= 12 && (mirror ? z >= 10 : z < 15);
				for (int y = 0; y <= 6; y++) {
					h.setBlock(x, y, z, y == 0 ? Blocks.STONE : gap ? Blocks.AIR : y == 6 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		double z = mirror ? 13.5 : 11.5;
		Grazer mob = h.spawnWithNoFreeWill(type, new Vec3(6.5, 7, z));
		mob.manual();
		Vec3 to = h.absoluteVec(new Vec3(18.5, 7, z));
		int[] n = {-1, -1, 0};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (t == 5) {
				n[2] = mob.getNavigation().moveTo(to.x, to.y, to.z, mob.speedModifier(3)) ? 1 : 0;
			}
			Vec3 at = h.relativeVec(mob.position());
			if (n[0] < 0 && at.y < 5) {
				n[0] = t;
			}
			if (n[1] < 0 && mob.distanceToSqr(to) < 6) {
				n[1] = t;
			}
			if (t == 400) {
				LabMod.LOGGER.info("CORNER {} width {} {} way {} fell {} there {} at {}", String.format(java.util.Locale.ROOT, "%.2f", mob.getBbWidth()), type.toShortString(), mirror ? "right" : "left", n[2], n[0], n[1],
						String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", at.x, at.y, at.z));
				h.succeed();
			}
		});
	}
}
