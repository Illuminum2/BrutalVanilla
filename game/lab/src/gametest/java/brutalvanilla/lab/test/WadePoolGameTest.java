package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class WadePoolGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 8, TO = 16, WATER = 4, BANK = WATER + 1, END = 800;

	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void addax1(GameTestHelper h) { run(h, Species.ADDAX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void addax2(GameTestHelper h) { run(h, Species.ADDAX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void addax3(GameTestHelper h) { run(h, Species.ADDAX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void africanbushelephant1(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void africanbushelephant2(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void africanbushelephant3(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinechamois1(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinechamois2(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinechamois3(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpineibex1(GameTestHelper h) { run(h, Species.ALPINE_IBEX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpineibex2(GameTestHelper h) { run(h, Species.ALPINE_IBEX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpineibex3(GameTestHelper h) { run(h, Species.ALPINE_IBEX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinemarmot1(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinemarmot2(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void alpinemarmot3(GameTestHelper h) { run(h, Species.ALPINE_MARMOT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void badger1(GameTestHelper h) { run(h, Species.BADGER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void badger2(GameTestHelper h) { run(h, Species.BADGER, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void badger3(GameTestHelper h) { run(h, Species.BADGER, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void bear1(GameTestHelper h) { run(h, Species.BEAR, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void bear2(GameTestHelper h) { run(h, Species.BEAR, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void bear3(GameTestHelper h) { run(h, Species.BEAR, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void brownthroatedsloth1(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void brownthroatedsloth2(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void brownthroatedsloth3(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void capybara1(GameTestHelper h) { run(h, Species.CAPYBARA, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void capybara2(GameTestHelper h) { run(h, Species.CAPYBARA, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void capybara3(GameTestHelper h) { run(h, Species.CAPYBARA, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void cattle1(GameTestHelper h) { run(h, Species.CATTLE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void cattle2(GameTestHelper h) { run(h, Species.CATTLE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void cattle3(GameTestHelper h) { run(h, Species.CATTLE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonfrog1(GameTestHelper h) { run(h, Species.COMMON_FROG, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonfrog2(GameTestHelper h) { run(h, Species.COMMON_FROG, 2, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonfrog3(GameTestHelper h) { run(h, Species.COMMON_FROG, 3, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonhippopotamus1(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonhippopotamus2(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 2, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonhippopotamus3(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 3, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonostrich1(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonostrich2(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void commonostrich3(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticcat1(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticcat2(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticcat3(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticsheep1(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticsheep2(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void domesticsheep3(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void donkey1(GameTestHelper h) { run(h, Species.DONKEY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void donkey2(GameTestHelper h) { run(h, Species.DONKEY, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void donkey3(GameTestHelper h) { run(h, Species.DONKEY, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void dromedary1(GameTestHelper h) { run(h, Species.DROMEDARY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void dromedary2(GameTestHelper h) { run(h, Species.DROMEDARY, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void dromedary3(GameTestHelper h) { run(h, Species.DROMEDARY, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianbeaver1(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianbeaver2(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 2, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianbeaver3(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 3, "evening"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianlynx1(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianlynx2(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void eurasianlynx3(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void europeanrabbit1(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void europeanrabbit2(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void europeanrabbit3(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void fennecfox1(GameTestHelper h) { run(h, Species.FENNEC_FOX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void fennecfox2(GameTestHelper h) { run(h, Species.FENNEC_FOX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void fennecfox3(GameTestHelper h) { run(h, Species.FENNEC_FOX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void goblin1(GameTestHelper h) { run(h, Species.GOBLIN, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void goblin2(GameTestHelper h) { run(h, Species.GOBLIN, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void goblin3(GameTestHelper h) { run(h, Species.GOBLIN, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void greywolf1(GameTestHelper h) { run(h, Species.GREY_WOLF, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void greywolf2(GameTestHelper h) { run(h, Species.GREY_WOLF, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void greywolf3(GameTestHelper h) { run(h, Species.GREY_WOLF, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void horse1(GameTestHelper h) { run(h, Species.HORSE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void horse2(GameTestHelper h) { run(h, Species.HORSE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void horse3(GameTestHelper h) { run(h, Species.HORSE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void lion1(GameTestHelper h) { run(h, Species.LION, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void lion2(GameTestHelper h) { run(h, Species.LION, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void lion3(GameTestHelper h) { run(h, Species.LION, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void moose1(GameTestHelper h) { run(h, Species.MOOSE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void moose2(GameTestHelper h) { run(h, Species.MOOSE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void moose3(GameTestHelper h) { run(h, Species.MOOSE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void muskox1(GameTestHelper h) { run(h, Species.MUSK_OX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void muskox2(GameTestHelper h) { run(h, Species.MUSK_OX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void muskox3(GameTestHelper h) { run(h, Species.MUSK_OX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void ocelot1(GameTestHelper h) { run(h, Species.OCELOT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void ocelot2(GameTestHelper h) { run(h, Species.OCELOT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void ocelot3(GameTestHelper h) { run(h, Species.OCELOT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void plainszebra1(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void plainszebra2(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void plainszebra3(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void polarbear1(GameTestHelper h) { run(h, Species.POLAR_BEAR, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void polarbear2(GameTestHelper h) { run(h, Species.POLAR_BEAR, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void polarbear3(GameTestHelper h) { run(h, Species.POLAR_BEAR, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reddeer1(GameTestHelper h) { run(h, Species.RED_DEER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reddeer2(GameTestHelper h) { run(h, Species.RED_DEER, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reddeer3(GameTestHelper h) { run(h, Species.RED_DEER, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void redsquirrel1(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void redsquirrel2(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void redsquirrel3(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reindeer1(GameTestHelper h) { run(h, Species.REINDEER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reindeer2(GameTestHelper h) { run(h, Species.REINDEER, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reindeer3(GameTestHelper h) { run(h, Species.REINDEER, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reticulatedgiraffe1(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reticulatedgiraffe2(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void reticulatedgiraffe3(GameTestHelper h) { run(h, Species.RETICULATED_GIRAFFE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sabretoothedtiger1(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sabretoothedtiger2(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sabretoothedtiger3(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void saigaantelope1(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void saigaantelope2(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void saigaantelope3(GameTestHelper h) { run(h, Species.SAIGA_ANTELOPE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sandcat1(GameTestHelper h) { run(h, Species.SAND_CAT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sandcat2(GameTestHelper h) { run(h, Species.SAND_CAT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void sandcat3(GameTestHelper h) { run(h, Species.SAND_CAT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void spottedhyena1(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void spottedhyena2(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void spottedhyena3(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void stripedskunk1(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void stripedskunk2(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void stripedskunk3(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void threebandedarmadillo1(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void threebandedarmadillo2(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void threebandedarmadillo3(GameTestHelper h) { run(h, Species.THREE_BANDED_ARMADILLO, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void tiger1(GameTestHelper h) { run(h, Species.TIGER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void tiger2(GameTestHelper h) { run(h, Species.TIGER, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void tiger3(GameTestHelper h) { run(h, Species.TIGER, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void whiterhinoceros1(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void whiterhinoceros2(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void whiterhinoceros3(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void wildboar1(GameTestHelper h) { run(h, Species.WILD_BOAR, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void wildboar2(GameTestHelper h) { run(h, Species.WILD_BOAR, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void wildboar3(GameTestHelper h) { run(h, Species.WILD_BOAR, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void woollyrhinoceros1(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void woollyrhinoceros2(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void woollyrhinoceros3(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void heron1(GameTestHelper h) { run(h, Species.HERON, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void heron2(GameTestHelper h) { run(h, Species.HERON, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 900, padding = 32) public void heron3(GameTestHelper h) { run(h, Species.HERON, 3, "day"); }

	private static void run(GameTestHelper helper, EntityType<Grazer> type, int deep, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = 0; y <= BANK; y++) {
					helper.setBlock(x, y, z, !pool ? y == BANK ? Blocks.GRASS_BLOCK : Blocks.DIRT
							: y <= WATER - deep ? Blocks.STONE : y <= WATER ? Blocks.WATER : Blocks.AIR);
				}
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, WATER - deep + 1, 12.5));
		mob.automatic(setting);
		int[] out = {-1};
		helper.onEachTick(() -> {
			if (out[0] < 0 && !mob.isInWater() && mob.onGround() && helper.relativeVec(mob.position()).y > BANK + 0.9) {
				out[0] = (int) helper.getTick();
			}
		});
		helper.runAfterDelay(END, () -> {
			LabMod.LOGGER.info("WADE {} deep {} out {} alive {} {}: {} at {}", type.toShortString(), deep, out[0], mob.isAlive(), mob.behaviour(), mob.reason(), helper.relativeVec(mob.position()));
			helper.succeed();
		});
	}
}
