package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every species in a barn, in a running stream, in powder snow and on the flat pad; logs who gets out. Not for main. */
public final class BuiltGroundCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SIZE = 25, WOLF = 500, GONE = 800, END = 1000;

	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatAddax(GameTestHelper h) { run(h, Species.ADDAX, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatAfricanBushElephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatAlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatAlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatAlpineMarmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatBadger(GameTestHelper h) { run(h, Species.BADGER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatBear(GameTestHelper h) { run(h, Species.BEAR, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatBrownThroatedSloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCapybara(GameTestHelper h) { run(h, Species.CAPYBARA, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCattle(GameTestHelper h) { run(h, Species.CATTLE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatChicken(GameTestHelper h) { run(h, Species.CHICKEN, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCommonFrog(GameTestHelper h) { run(h, Species.COMMON_FROG, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCommonHippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCommonOstrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCommonPipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatCrocodile(GameTestHelper h) { run(h, Species.CROCODILE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatDomesticCat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatDomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatDonkey(GameTestHelper h) { run(h, Species.DONKEY, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatDromedary(GameTestHelper h) { run(h, Species.DROMEDARY, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatEurasianBeaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatEurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatEurasianOtter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatEuropeanHerringGull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatEuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatFennecFox(GameTestHelper h) { run(h, Species.FENNEC_FOX, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGoblin(GameTestHelper h) { run(h, Species.GOBLIN, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGoldenEagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGreatWhiteShark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGreenSeaTurtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGreySeal(GameTestHelper h) { run(h, Species.GREY_SEAL, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatGriffonVulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatHeron(GameTestHelper h) { run(h, Species.HERON, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatHorse(GameTestHelper h) { run(h, Species.HORSE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatLion(GameTestHelper h) { run(h, Species.LION, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatMoose(GameTestHelper h) { run(h, Species.MOOSE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatMuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatNorthernPike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatOcelot(GameTestHelper h) { run(h, Species.OCELOT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatOrca(GameTestHelper h) { run(h, Species.ORCA, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatParrot(GameTestHelper h) { run(h, Species.PARROT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatPlainsZebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatPlatypus(GameTestHelper h) { run(h, Species.PLATYPUS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatPolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatRedDeer(GameTestHelper h) { run(h, Species.RED_DEER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatRedSquirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatReindeer(GameTestHelper h) { run(h, Species.REINDEER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatReticulatedGiraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatSabreToothedTiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatSaigaAntelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatSandCat(GameTestHelper h) { run(h, Species.SAND_CAT, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatSpottedHyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatStripedSkunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatThreeBandedArmadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatTiger(GameTestHelper h) { run(h, Species.TIGER, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatWalrus(GameTestHelper h) { run(h, Species.WALRUS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatWesternCapercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatWhiteRhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatWildBoar(GameTestHelper h) { run(h, Species.WILD_BOAR, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void flatWoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "flat"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnAddax(GameTestHelper h) { run(h, Species.ADDAX, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnAfricanBushElephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnAlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnAlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnAlpineMarmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnBadger(GameTestHelper h) { run(h, Species.BADGER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnBear(GameTestHelper h) { run(h, Species.BEAR, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnBrownThroatedSloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCapybara(GameTestHelper h) { run(h, Species.CAPYBARA, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCattle(GameTestHelper h) { run(h, Species.CATTLE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnChicken(GameTestHelper h) { run(h, Species.CHICKEN, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCommonFrog(GameTestHelper h) { run(h, Species.COMMON_FROG, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCommonHippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCommonOstrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCommonPipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnCrocodile(GameTestHelper h) { run(h, Species.CROCODILE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnDomesticCat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnDomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnDonkey(GameTestHelper h) { run(h, Species.DONKEY, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnDromedary(GameTestHelper h) { run(h, Species.DROMEDARY, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnEurasianBeaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnEurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnEurasianOtter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnEuropeanHerringGull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnEuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnFennecFox(GameTestHelper h) { run(h, Species.FENNEC_FOX, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGoblin(GameTestHelper h) { run(h, Species.GOBLIN, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGoldenEagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGreatWhiteShark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGreenSeaTurtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGreySeal(GameTestHelper h) { run(h, Species.GREY_SEAL, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnGriffonVulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnHeron(GameTestHelper h) { run(h, Species.HERON, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnHorse(GameTestHelper h) { run(h, Species.HORSE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnLion(GameTestHelper h) { run(h, Species.LION, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnMoose(GameTestHelper h) { run(h, Species.MOOSE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnMuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnNorthernPike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnOcelot(GameTestHelper h) { run(h, Species.OCELOT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnOrca(GameTestHelper h) { run(h, Species.ORCA, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnParrot(GameTestHelper h) { run(h, Species.PARROT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnPlainsZebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnPlatypus(GameTestHelper h) { run(h, Species.PLATYPUS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnPolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnRedDeer(GameTestHelper h) { run(h, Species.RED_DEER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnRedSquirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnReindeer(GameTestHelper h) { run(h, Species.REINDEER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnReticulatedGiraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnSabreToothedTiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnSaigaAntelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnSandCat(GameTestHelper h) { run(h, Species.SAND_CAT, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnSpottedHyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnStripedSkunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnThreeBandedArmadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnTiger(GameTestHelper h) { run(h, Species.TIGER, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnWalrus(GameTestHelper h) { run(h, Species.WALRUS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnWesternCapercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnWhiteRhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnWildBoar(GameTestHelper h) { run(h, Species.WILD_BOAR, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void barnWoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "barn"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamAddax(GameTestHelper h) { run(h, Species.ADDAX, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamAfricanBushElephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamAlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamAlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamAlpineMarmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamBadger(GameTestHelper h) { run(h, Species.BADGER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamBear(GameTestHelper h) { run(h, Species.BEAR, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamBrownThroatedSloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCapybara(GameTestHelper h) { run(h, Species.CAPYBARA, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCattle(GameTestHelper h) { run(h, Species.CATTLE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamChicken(GameTestHelper h) { run(h, Species.CHICKEN, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCommonFrog(GameTestHelper h) { run(h, Species.COMMON_FROG, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCommonHippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCommonOstrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCommonPipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamCrocodile(GameTestHelper h) { run(h, Species.CROCODILE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamDomesticCat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamDomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamDonkey(GameTestHelper h) { run(h, Species.DONKEY, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamDromedary(GameTestHelper h) { run(h, Species.DROMEDARY, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamEurasianBeaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamEurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamEurasianOtter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamEuropeanHerringGull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamEuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamFennecFox(GameTestHelper h) { run(h, Species.FENNEC_FOX, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGoblin(GameTestHelper h) { run(h, Species.GOBLIN, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGoldenEagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGreatWhiteShark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGreenSeaTurtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGreySeal(GameTestHelper h) { run(h, Species.GREY_SEAL, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamGriffonVulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamHeron(GameTestHelper h) { run(h, Species.HERON, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamHorse(GameTestHelper h) { run(h, Species.HORSE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamLion(GameTestHelper h) { run(h, Species.LION, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamMoose(GameTestHelper h) { run(h, Species.MOOSE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamMuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamNorthernPike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamOcelot(GameTestHelper h) { run(h, Species.OCELOT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamOrca(GameTestHelper h) { run(h, Species.ORCA, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamParrot(GameTestHelper h) { run(h, Species.PARROT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamPlainsZebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamPlatypus(GameTestHelper h) { run(h, Species.PLATYPUS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamPolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamRedDeer(GameTestHelper h) { run(h, Species.RED_DEER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamRedSquirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamReindeer(GameTestHelper h) { run(h, Species.REINDEER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamReticulatedGiraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamSabreToothedTiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamSaigaAntelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamSandCat(GameTestHelper h) { run(h, Species.SAND_CAT, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamSpottedHyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamStripedSkunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamThreeBandedArmadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamTiger(GameTestHelper h) { run(h, Species.TIGER, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamWalrus(GameTestHelper h) { run(h, Species.WALRUS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamWesternCapercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamWhiteRhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamWildBoar(GameTestHelper h) { run(h, Species.WILD_BOAR, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void streamWoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "stream"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowAddax(GameTestHelper h) { run(h, Species.ADDAX, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowAfricanBushElephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowAlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowAlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowAlpineMarmot(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowBadger(GameTestHelper h) { run(h, Species.BADGER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowBear(GameTestHelper h) { run(h, Species.BEAR, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowBrownThroatedSloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCapybara(GameTestHelper h) { run(h, Species.CAPYBARA, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCattle(GameTestHelper h) { run(h, Species.CATTLE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowChicken(GameTestHelper h) { run(h, Species.CHICKEN, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCommonFrog(GameTestHelper h) { run(h, Species.COMMON_FROG, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCommonHippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCommonOstrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCommonPipistrelle(GameTestHelper h) { run(h, Species.COMMON_PIPISTRELLE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowCrocodile(GameTestHelper h) { run(h, Species.CROCODILE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowDomesticCat(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowDomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowDonkey(GameTestHelper h) { run(h, Species.DONKEY, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowDromedary(GameTestHelper h) { run(h, Species.DROMEDARY, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowEurasianBeaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowEurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowEurasianOtter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowEuropeanHerringGull(GameTestHelper h) { run(h, Species.EUROPEAN_HERRING_GULL, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowEuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowFennecFox(GameTestHelper h) { run(h, Species.FENNEC_FOX, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGoblin(GameTestHelper h) { run(h, Species.GOBLIN, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGoldenEagle(GameTestHelper h) { run(h, Species.GOLDEN_EAGLE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGreatWhiteShark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGreenSeaTurtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGreySeal(GameTestHelper h) { run(h, Species.GREY_SEAL, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowGriffonVulture(GameTestHelper h) { run(h, Species.GRIFFON_VULTURE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowHeron(GameTestHelper h) { run(h, Species.HERON, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowHorse(GameTestHelper h) { run(h, Species.HORSE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowLion(GameTestHelper h) { run(h, Species.LION, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowMoose(GameTestHelper h) { run(h, Species.MOOSE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowMuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowNorthernPike(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowOcelot(GameTestHelper h) { run(h, Species.OCELOT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowOrca(GameTestHelper h) { run(h, Species.ORCA, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowParrot(GameTestHelper h) { run(h, Species.PARROT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowPlainsZebra(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowPlatypus(GameTestHelper h) { run(h, Species.PLATYPUS, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowPolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowRedDeer(GameTestHelper h) { run(h, Species.RED_DEER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowRedSquirrel(GameTestHelper h) { run(h, Species.RED_SQUIRREL, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowReindeer(GameTestHelper h) { run(h, Species.REINDEER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowReticulatedGiraffe(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowSabreToothedTiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowSaigaAntelope(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowSandCat(GameTestHelper h) { run(h, Species.SAND_CAT, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowSpottedHyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowStripedSkunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowThreeBandedArmadillo(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowTiger(GameTestHelper h) { run(h, Species.TIGER, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowWalrus(GameTestHelper h) { run(h, Species.WALRUS, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowWesternCapercaillie(GameTestHelper h) { run(h, Species.WESTERN_CAPERCAILLIE, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowWhiteRhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowWildBoar(GameTestHelper h) { run(h, Species.WILD_BOAR, "snow"); }
	@GameTest(structure = PAD, maxTicks = 1100, padding = 24) public void snowWoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "snow"); }

	/** Lays the ground and gives where the animal starts. */
	private static Vec3 lay(GameTestHelper h, String kind) {
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
				for (int y = 0; y <= 9; y++) {
					h.setBlock(x, y, z, y == 0 ? Blocks.STONE : edge ? Blocks.BARRIER : Blocks.AIR);
				}
				if (!edge) {
					h.setBlock(x, 1, z, Blocks.STONE);
					h.setBlock(x, 2, z, Blocks.GRASS_BLOCK);
				}
			}
		}
		switch (kind) {
			case "barn" -> {
				for (int x = 1; x < SIZE - 1; x++) {
					for (int z = 1; z < 8; z++) {
						h.setBlock(x, 2, z, x < 7 ? Blocks.DIRT_PATH : x < 13 ? Blocks.FARMLAND : Blocks.GRASS_BLOCK);
						if (x >= 15) {
							h.setBlock(x, 3, z, x < 18 || x > 21 ? Blocks.STONE_SLAB : Blocks.STONE);
							if (x > 18 && x < 21) {
								h.setBlock(x, 4, z, Blocks.STONE_SLAB);
							}
						}
					}
				}
				// Walls 10 to 20 deep, a door two wide and three high in the north wall, the roof on top of it.
				for (int x = 6; x <= 18; x++) {
					for (int z = 10; z <= 20; z++) {
						boolean wall = x == 6 || x == 18 || z == 10 || z == 20;
						for (int y = 3; y <= 5; y++) {
							boolean door = z == 10 && (x == 11 || x == 12);
							h.setBlock(x, y, z, wall && !door ? Blocks.OAK_PLANKS : Blocks.AIR);
						}
						h.setBlock(x, 6, z, Blocks.OAK_PLANKS);
					}
				}
				return new Vec3(12.5, 3, 15.5);
			}
			case "stream" -> {
				for (int x = 1; x < SIZE - 1; x++) {
					int top = x < 9 ? 5 : x < 17 ? 4 : 3;
					for (int z = 1; z < SIZE - 1; z++) {
						boolean bed = z >= 11 && z <= 13;
						for (int y = 2; y <= top; y++) {
							h.setBlock(x, y, z, bed && y == top ? Blocks.AIR : y == top ? Blocks.GRASS_BLOCK : Blocks.STONE);
						}
					}
				}
				for (int z = 11; z <= 13; z++) {
					h.setBlock(1, 5, z, Blocks.WATER);
					h.setBlock(9, 4, z, Blocks.WATER);
					h.setBlock(17, 3, z, Blocks.WATER);
				}
				return new Vec3(12.5, 4.1, 12.5);
			}
			case "snow" -> {
				for (int x = 9; x <= 15; x++) {
					for (int z = 9; z <= 15; z++) {
						h.setBlock(x, 1, z, Blocks.POWDER_SNOW);
						h.setBlock(x, 2, z, Blocks.POWDER_SNOW);
					}
				}
				return new Vec3(12.5, 1.1, 12.5);
			}
			default -> {
				return new Vec3(12.5, 3, 15.5);
			}
		}
	}

	private static boolean out(String kind, Vec3 at, Grazer mob) {
		return switch (kind) {
			case "barn" -> at.x < 6 || at.x > 19 || at.z < 10 || at.z > 21 || at.y > 6;
			case "stream" -> !mob.isInWater() && mob.onGround();
			case "snow" -> at.y >= 2.9 && (at.x < 9 || at.x > 16 || at.z < 9 || at.z > 16);
			default -> at.distanceTo(new Vec3(12.5, 3, 15.5)) > 3;
		};
	}

	private static void run(GameTestHelper h, EntityType<Grazer> type, String kind) {
		Vec3 start = lay(h, kind);
		Grazer mob = h.spawnWithNoFreeWill(type, start);
		boolean fits = h.getLevel().noCollision(mob);
		mob.manual();
		Mob[] wolf = {null};
		Map<String, Integer> did = new TreeMap<>();
		// out at, ticks in a wall, longest push, ticks wet, lowest air, longest push's start, push now, frozen most
		int[] n = {-1, 0, 0, 0, 9999, 0, 0, 0};
		float[] low = {mob.getHealth()};
		String[] pushed = {""};
		Vec3[] last = {mob.position()};
		double[] path = {0};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (t == 20) {
				mob.automatic("day");
			}
			if (t == WOLF) {
				wolf[0] = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(3.5, kind.equals("stream") ? 6 : 3, 4.5));
			}
			if (t == GONE) {
				wolf[0].discard();
			}
			if (t < 20 || t >= END || !mob.isAlive()) {
				return;
			}
			Vec3 at = h.relativeVec(mob.position());
			double step = mob.position().distanceTo(last[0]);
			path[0] += step;
			last[0] = mob.position();
			if (n[0] < 0 && out(kind, at, mob)) {
				n[0] = t;
			}
			n[1] += mob.isInWall() ? 1 : 0;
			n[3] += mob.isInWater() ? 1 : 0;
			n[4] = Math.min(n[4], mob.getAirSupply());
			n[7] = Math.max(n[7], mob.getTicksFrozen());
			low[0] = Math.min(low[0], mob.getHealth());
			boolean wants = mob.isMoving() || !mob.getNavigation().isDone();
			n[6] = wants && mob.action() == null && step < 0.01 ? n[6] + 1 : 0;
			if (n[6] > n[2]) {
				n[2] = n[6];
				pushed[0] = String.format("%.1f %.1f %.1f %s: %s", at.x, at.y, at.z, mob.behaviour(), mob.reason());
			}
			did.merge(mob.behaviour(), 1, Integer::sum);
		});
		h.runAfterDelay(END + 10, () -> {
			Vec3 at = h.relativeVec(mob.position());
			LabMod.LOGGER.info("BUILT {} {} fits {} out {} alive {} low {} of {} wall {} air {} frozen {} wet {} push {} path {} end {} did {} why {} pushed at {}", kind, mob.name(), fits,
					n[0], mob.isAlive(), low[0], mob.getMaxHealth(), n[1], n[4], n[7], n[3], n[2], String.format("%.0f", path[0]),
					String.format("%.1f,%.1f,%.1f", at.x, at.y, at.z), did, mob.reason(), pushed[0]);
			h.succeed();
		});
	}
}
