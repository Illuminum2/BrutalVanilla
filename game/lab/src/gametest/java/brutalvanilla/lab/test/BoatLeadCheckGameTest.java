package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Each species rides a boat and is let out, and is tied to a post while a wolf comes; logs what it does. Not for main. */
public final class BoatLeadCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int RIDE = 300, TIED = 350, END = 550;

	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatAddax(GameTestHelper h) { boat(h, Species.ADDAX); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadAddax(GameTestHelper h) { lead(h, Species.ADDAX, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatAfricanBushElephant(GameTestHelper h) { boat(h, Species.AFRICAN_BUSH_ELEPHANT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadAfricanBushElephant(GameTestHelper h) { lead(h, Species.AFRICAN_BUSH_ELEPHANT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatAlpineChamois(GameTestHelper h) { boat(h, Species.ALPINE_CHAMOIS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadAlpineChamois(GameTestHelper h) { lead(h, Species.ALPINE_CHAMOIS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatAlpineIbex(GameTestHelper h) { boat(h, Species.ALPINE_IBEX); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadAlpineIbex(GameTestHelper h) { lead(h, Species.ALPINE_IBEX, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatAlpineMarmot(GameTestHelper h) { boat(h, Species.ALPINE_MARMOT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadAlpineMarmot(GameTestHelper h) { lead(h, Species.ALPINE_MARMOT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatBadger(GameTestHelper h) { boat(h, Species.BADGER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadBadger(GameTestHelper h) { lead(h, Species.BADGER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatBear(GameTestHelper h) { boat(h, Species.BEAR); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadBear(GameTestHelper h) { lead(h, Species.BEAR, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatBrownThroatedSloth(GameTestHelper h) { boat(h, Species.BROWN_THROATED_SLOTH); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadBrownThroatedSloth(GameTestHelper h) { lead(h, Species.BROWN_THROATED_SLOTH, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCapybara(GameTestHelper h) { boat(h, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCapybara(GameTestHelper h) { lead(h, Species.CAPYBARA, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCattle(GameTestHelper h) { boat(h, Species.CATTLE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCattle(GameTestHelper h) { lead(h, Species.CATTLE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatChicken(GameTestHelper h) { boat(h, Species.CHICKEN); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadChicken(GameTestHelper h) { lead(h, Species.CHICKEN, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCommonFrog(GameTestHelper h) { boat(h, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCommonFrog(GameTestHelper h) { lead(h, Species.COMMON_FROG, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCommonHippopotamus(GameTestHelper h) { boat(h, Species.COMMON_HIPPOPOTAMUS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCommonHippopotamus(GameTestHelper h) { lead(h, Species.COMMON_HIPPOPOTAMUS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCommonOstrich(GameTestHelper h) { boat(h, Species.COMMON_OSTRICH); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCommonOstrich(GameTestHelper h) { lead(h, Species.COMMON_OSTRICH, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCommonPipistrelle(GameTestHelper h) { boat(h, Species.COMMON_PIPISTRELLE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCommonPipistrelle(GameTestHelper h) { lead(h, Species.COMMON_PIPISTRELLE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatCrocodile(GameTestHelper h) { boat(h, Species.CROCODILE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadCrocodile(GameTestHelper h) { lead(h, Species.CROCODILE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatDomesticCat(GameTestHelper h) { boat(h, Species.DOMESTIC_CAT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadDomesticCat(GameTestHelper h) { lead(h, Species.DOMESTIC_CAT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatDomesticSheep(GameTestHelper h) { boat(h, Species.DOMESTIC_SHEEP); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadDomesticSheep(GameTestHelper h) { lead(h, Species.DOMESTIC_SHEEP, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatDonkey(GameTestHelper h) { boat(h, Species.DONKEY); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadDonkey(GameTestHelper h) { lead(h, Species.DONKEY, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatDromedary(GameTestHelper h) { boat(h, Species.DROMEDARY); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadDromedary(GameTestHelper h) { lead(h, Species.DROMEDARY, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatEurasianBeaver(GameTestHelper h) { boat(h, Species.EURASIAN_BEAVER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadEurasianBeaver(GameTestHelper h) { lead(h, Species.EURASIAN_BEAVER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatEurasianLynx(GameTestHelper h) { boat(h, Species.EURASIAN_LYNX); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadEurasianLynx(GameTestHelper h) { lead(h, Species.EURASIAN_LYNX, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatEurasianOtter(GameTestHelper h) { boat(h, Species.EURASIAN_OTTER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadEurasianOtter(GameTestHelper h) { lead(h, Species.EURASIAN_OTTER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatEuropeanHerringGull(GameTestHelper h) { boat(h, Species.EUROPEAN_HERRING_GULL); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadEuropeanHerringGull(GameTestHelper h) { lead(h, Species.EUROPEAN_HERRING_GULL, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatEuropeanRabbit(GameTestHelper h) { boat(h, Species.EUROPEAN_RABBIT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadEuropeanRabbit(GameTestHelper h) { lead(h, Species.EUROPEAN_RABBIT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatFennecFox(GameTestHelper h) { boat(h, Species.FENNEC_FOX); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadFennecFox(GameTestHelper h) { lead(h, Species.FENNEC_FOX, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGoblin(GameTestHelper h) { boat(h, Species.GOBLIN); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGoblin(GameTestHelper h) { lead(h, Species.GOBLIN, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGoldenEagle(GameTestHelper h) { boat(h, Species.GOLDEN_EAGLE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGoldenEagle(GameTestHelper h) { lead(h, Species.GOLDEN_EAGLE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGreatWhiteShark(GameTestHelper h) { boat(h, Species.GREAT_WHITE_SHARK); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGreatWhiteShark(GameTestHelper h) { lead(h, Species.GREAT_WHITE_SHARK, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGreenSeaTurtle(GameTestHelper h) { boat(h, Species.GREEN_SEA_TURTLE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGreenSeaTurtle(GameTestHelper h) { lead(h, Species.GREEN_SEA_TURTLE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGreySeal(GameTestHelper h) { boat(h, Species.GREY_SEAL); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGreySeal(GameTestHelper h) { lead(h, Species.GREY_SEAL, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGreyWolf(GameTestHelper h) { boat(h, Species.GREY_WOLF); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGreyWolf(GameTestHelper h) { lead(h, Species.GREY_WOLF, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatGriffonVulture(GameTestHelper h) { boat(h, Species.GRIFFON_VULTURE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadGriffonVulture(GameTestHelper h) { lead(h, Species.GRIFFON_VULTURE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatHeron(GameTestHelper h) { boat(h, Species.HERON); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadHeron(GameTestHelper h) { lead(h, Species.HERON, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatHorse(GameTestHelper h) { boat(h, Species.HORSE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadHorse(GameTestHelper h) { lead(h, Species.HORSE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatLion(GameTestHelper h) { boat(h, Species.LION); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadLion(GameTestHelper h) { lead(h, Species.LION, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatMoose(GameTestHelper h) { boat(h, Species.MOOSE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadMoose(GameTestHelper h) { lead(h, Species.MOOSE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatMuskOx(GameTestHelper h) { boat(h, Species.MUSK_OX); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadMuskOx(GameTestHelper h) { lead(h, Species.MUSK_OX, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatNorthernPike(GameTestHelper h) { boat(h, Species.NORTHERN_PIKE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadNorthernPike(GameTestHelper h) { lead(h, Species.NORTHERN_PIKE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatOcelot(GameTestHelper h) { boat(h, Species.OCELOT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadOcelot(GameTestHelper h) { lead(h, Species.OCELOT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatOrca(GameTestHelper h) { boat(h, Species.ORCA); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadOrca(GameTestHelper h) { lead(h, Species.ORCA, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatParrot(GameTestHelper h) { boat(h, Species.PARROT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadParrot(GameTestHelper h) { lead(h, Species.PARROT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatPlainsZebra(GameTestHelper h) { boat(h, Species.PLAINS_ZEBRA); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadPlainsZebra(GameTestHelper h) { lead(h, Species.PLAINS_ZEBRA, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatPlatypus(GameTestHelper h) { boat(h, Species.PLATYPUS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadPlatypus(GameTestHelper h) { lead(h, Species.PLATYPUS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatPolarBear(GameTestHelper h) { boat(h, Species.POLAR_BEAR); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadPolarBear(GameTestHelper h) { lead(h, Species.POLAR_BEAR, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatRedDeer(GameTestHelper h) { boat(h, Species.RED_DEER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadRedDeer(GameTestHelper h) { lead(h, Species.RED_DEER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatRedSquirrel(GameTestHelper h) { boat(h, Species.RED_SQUIRREL); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadRedSquirrel(GameTestHelper h) { lead(h, Species.RED_SQUIRREL, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatReindeer(GameTestHelper h) { boat(h, Species.REINDEER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadReindeer(GameTestHelper h) { lead(h, Species.REINDEER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatReticulatedGiraffe(GameTestHelper h) { boat(h, Species.RETICULATED_GIRAFFE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadReticulatedGiraffe(GameTestHelper h) { lead(h, Species.RETICULATED_GIRAFFE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatSabreToothedTiger(GameTestHelper h) { boat(h, Species.SABRE_TOOTHED_TIGER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadSabreToothedTiger(GameTestHelper h) { lead(h, Species.SABRE_TOOTHED_TIGER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatSaigaAntelope(GameTestHelper h) { boat(h, Species.SAIGA_ANTELOPE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadSaigaAntelope(GameTestHelper h) { lead(h, Species.SAIGA_ANTELOPE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatSandCat(GameTestHelper h) { boat(h, Species.SAND_CAT); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadSandCat(GameTestHelper h) { lead(h, Species.SAND_CAT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatSpottedHyena(GameTestHelper h) { boat(h, Species.SPOTTED_HYENA); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadSpottedHyena(GameTestHelper h) { lead(h, Species.SPOTTED_HYENA, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatStripedSkunk(GameTestHelper h) { boat(h, Species.STRIPED_SKUNK); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadStripedSkunk(GameTestHelper h) { lead(h, Species.STRIPED_SKUNK, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatThreeBandedArmadillo(GameTestHelper h) { boat(h, Species.THREE_BANDED_ARMADILLO); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadThreeBandedArmadillo(GameTestHelper h) { lead(h, Species.THREE_BANDED_ARMADILLO, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatTiger(GameTestHelper h) { boat(h, Species.TIGER); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadTiger(GameTestHelper h) { lead(h, Species.TIGER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatWalrus(GameTestHelper h) { boat(h, Species.WALRUS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadWalrus(GameTestHelper h) { lead(h, Species.WALRUS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatWesternCapercaillie(GameTestHelper h) { boat(h, Species.WESTERN_CAPERCAILLIE); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadWesternCapercaillie(GameTestHelper h) { lead(h, Species.WESTERN_CAPERCAILLIE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatWhiteRhinoceros(GameTestHelper h) { boat(h, Species.WHITE_RHINOCEROS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadWhiteRhinoceros(GameTestHelper h) { lead(h, Species.WHITE_RHINOCEROS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatWildBoar(GameTestHelper h) { boat(h, Species.WILD_BOAR); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadWildBoar(GameTestHelper h) { lead(h, Species.WILD_BOAR, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void boatWoollyRhinoceros(GameTestHelper h) { boat(h, Species.WOOLLY_RHINOCEROS); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void leadWoollyRhinoceros(GameTestHelper h) { lead(h, Species.WOOLLY_RHINOCEROS, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedDomesticSheep(GameTestHelper h) { lead(h, Species.DOMESTIC_SHEEP, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeDomesticSheep(GameTestHelper h) { lead(h, Species.DOMESTIC_SHEEP, false); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedRedDeer(GameTestHelper h) { lead(h, Species.RED_DEER, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeRedDeer(GameTestHelper h) { lead(h, Species.RED_DEER, false); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedHorse(GameTestHelper h) { lead(h, Species.HORSE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeHorse(GameTestHelper h) { lead(h, Species.HORSE, false); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedCattle(GameTestHelper h) { lead(h, Species.CATTLE, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeCattle(GameTestHelper h) { lead(h, Species.CATTLE, false); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedGoblin(GameTestHelper h) { lead(h, Species.GOBLIN, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeGoblin(GameTestHelper h) { lead(h, Species.GOBLIN, false); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeTiedEuropeanRabbit(GameTestHelper h) { lead(h, Species.EUROPEAN_RABBIT, true); }
	@GameTest(structure = PAD, maxTicks = 600, padding = 24) public void probeFreeEuropeanRabbit(GameTestHelper h) { lead(h, Species.EUROPEAN_RABBIT, false); }

	private static void ground(GameTestHelper h, boolean pool) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean wet = pool && x >= 7 && x <= 17 && z >= 7 && z <= 17;
				h.setBlock(x, 0, z, Blocks.STONE);
				h.setBlock(x, 1, z, wet ? Blocks.WATER : Blocks.STONE);
				h.setBlock(x, 2, z, wet ? Blocks.WATER : Blocks.GRASS_BLOCK);
			}
		}
	}

	private static void boat(GameTestHelper h, EntityType<Grazer> type) {
		ground(h, true);
		Grazer mob = h.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
		var boat = h.spawn(EntityTypes.OAK_BOAT, new Vec3(12.5, 3, 12.5));
		boolean fits = boat.hasEnoughSpaceFor(mob);
		boolean rides = mob.startRiding(boat, true, true);
		mob.automatic("day");
		Watch w = new Watch(h, mob);
		Mob[] wolf = {null};
		int[] off = {0};
		double[] drift = {0};
		h.onEachTick(() -> {
			long t = h.getTick();
			if (t == 150) {
				wolf[0] = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(4.5, 3, 12.5));
			}
			if (t < RIDE) {
				off[0] += mob.isPassenger() ? 0 : 1;
				drift[0] = Math.max(drift[0], h.relativeVec(boat.position()).distanceTo(new Vec3(12.5, 3, 12.5)));
			} else if (t == RIDE) {
				LabMod.LOGGER.info("BOATLEAD boat {} fits {} rides {} ticksOff {} boatWent {}", mob.name(), fits, rides, off[0],
						String.format("%.1f", drift[0]));
				w.report("boat", "riding");
				wolf[0].discard();
				mob.stopRiding();
				boat.discard();
			}
			w.tick();
		});
		h.runAfterDelay(END, () -> {
			w.report("boat", "after");
			h.succeed();
		});
	}

	private static void lead(GameTestHelper h, EntityType<Grazer> type, boolean tie) {
		ground(h, false);
		BlockPos post = new BlockPos(12, 3, 12);
		h.setBlock(post, Blocks.OAK_FENCE);
		Grazer mob = h.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 15.5));
		mob.automatic("day");
		var knot = LeashFenceKnotEntity.getOrCreateKnot(h.getLevel(), h.absolutePos(post));
		boolean can = mob.canBeLeashed();
		if (tie) {
			mob.setLeashedTo(knot, true);
		}
		Watch w = new Watch(h, mob);
		Mob[] wolf = {null};
		int[] loose = {-1};
		double[] far = {0};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (t == 100) {
				w.report("lead", "calm");
				wolf[0] = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, 3, 20.5));
			}
			if (t < TIED) {
				if (!mob.isLeashed() && loose[0] < 0) {
					loose[0] = t;
				}
				if (mob.isLeashed()) {
					far[0] = Math.max(far[0], mob.distanceTo(knot));
				}
			} else if (t == TIED) {
				LabMod.LOGGER.info("BOATLEAD lead {} tied " + tie + " can {} looseAt {} farthest {}", mob.name(), can, loose[0], String.format("%.1f", far[0]));
				w.report("lead", "wolf");
				wolf[0].discard();
				mob.removeLeash();
			}
			if (t >= 98 && t < 130) {
				var nav = mob.getNavigation();
				LabMod.LOGGER.info("TRACE {} tied {} t {} {} z {} moving {} nav {}", mob.name(), tie, t, mob.behaviour(), String.format("%.2f", h.relativeVec(mob.position()).z), mob.isMoving(), nav.getPath() == null ? "none" : h.relativePos(nav.getTargetPos()) + " done " + nav.isDone());
			}
			w.tick();
		});
		h.runAfterDelay(END, () -> {
			w.report("lead", "after");
			h.succeed();
		});
	}

	private static final class Watch {
		final GameTestHelper h;
		final Grazer mob;
		final Map<String, Integer> did = new TreeMap<>();
		float health;
		int wants, still, air;
		double path;
		Vec3 last, from;

		Watch(GameTestHelper h, Grazer mob) {
			this.h = h;
			this.mob = mob;
			reset();
		}

		void reset() {
			did.clear();
			health = mob.getHealth();
			wants = 0;
			still = 0;
			path = 0;
			air = 9999;
			last = from = mob.position();
		}

		void tick() {
			did.merge(mob.behaviour() + "/" + mob.gait(), 1, Integer::sum);
			boolean want = mob.isMoving() || !mob.getNavigation().isDone();
			double step = mob.position().distanceTo(last);
			wants += want ? 1 : 0;
			still += want && step < 0.005 ? 1 : 0;
			path += step;
			last = mob.position();
			air = Math.min(air, mob.getAirSupply());
		}

		void report(String what, String phase) {
			Vec3 at = h.relativeVec(mob.position());
			LabMod.LOGGER.info("BOATLEAD {} {} {} hp {} to {} alive {} air {} wants {} pushes {} path {} net {} at {} water {} ground {} nograv {} did {} why {}",
					what, phase, mob.name(), health, mob.getHealth(), mob.isAlive(), air, wants, still, String.format("%.1f", path),
					String.format("%.1f", mob.position().distanceTo(from)), String.format("%.1f %.1f %.1f", at.x, at.y, at.z),
					mob.isInWater(), mob.onGround(), mob.isNoGravity(), did, mob.reason());
			reset();
		}
	}
}
