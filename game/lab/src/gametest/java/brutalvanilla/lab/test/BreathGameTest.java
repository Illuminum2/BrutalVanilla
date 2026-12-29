package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Each diver holds its own breath: as long as its plan's dive, with its reserve on top. */
public class BreathGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SIZE = 25, SECOND = 20, VANILLA = 300;
	private static final Vec3 BED = new Vec3(12.5, 1, 12.5);

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void thePlatypusStaysDownForItsDive(GameTestHelper helper) {
		water(helper);
		LabAnimal platypus = helper.spawn(Species.PLATYPUS, BED);
		platypus.automatic("night");
		int[] dive = new int[1];
		helper.onEachTick(() -> {
			if (!platypus.behaviour().equals("surface")) {
				dive[0]++;
			} else {
				helper.assertTrue(dive[0] >= 30 * SECOND, "comes up after " + dive[0] + " ticks");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(platypus.behaviour().equals("surface"), "still down after " + dive[0]);
			helper.assertTrue(dive[0] <= 36 * SECOND, "a dive of " + dive[0] + " ticks");
		});
	}

	@GameTest(structure = PAD)
	public void aSealHoldsItsBreathLongerThanAPlatypusAndAFishNone(GameTestHelper helper) {
		LabAnimal platypus = helper.spawn(Species.PLATYPUS, BED);
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, BED);
		LabAnimal pike = helper.spawn(Species.NORTHERN_PIKE, BED);
		helper.assertTrue(platypus.getAirSupply() == platypus.getMaxAirSupply(), "starts with " + platypus.getAirSupply());
		helper.assertTrue(seal.getMaxAirSupply() > 2 * platypus.getMaxAirSupply(), "seal " + seal.getMaxAirSupply());
		helper.assertTrue(pike.getMaxAirSupply() == VANILLA, "pike " + pike.getMaxAirSupply());
		helper.succeed();
	}

	@GameTest(structure = PAD)
	public void itsBreathIsSaved(GameTestHelper helper) {
		LabAnimal seal = helper.spawn(Species.GREY_SEAL, BED);
		seal.setAirSupply(1234);
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		seal.saveWithoutId(saved);
		LabAnimal loaded = helper.spawn(Species.GREY_SEAL, BED);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
		helper.assertTrue(loaded.getAirSupply() == 1234, "loaded with " + loaded.getAirSupply());
		helper.succeed();
	}

	/** With no way up it is hurt once its breath is gone, and not before. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void itDrownsWithoutAir(GameTestHelper helper) {
		water(helper);
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				helper.setBlock(x, 4, z, Blocks.GLASS);
			}
		}
		LabAnimal platypus = helper.spawn(Species.PLATYPUS, BED);
		platypus.automatic("night");
		platypus.setAirSupply(3 * SECOND);
		helper.onEachTick(() -> helper.assertTrue(platypus.getAirSupply() <= 0 || platypus.getHealth() == platypus.getMaxHealth()
				|| platypus.tickCount > 4 * SECOND, "hurt with air " + platypus.getAirSupply()));
		helper.succeedWhen(() -> helper.assertTrue(platypus.getHealth() < platypus.getMaxHealth(), "does not drown"));
	}

	private static void water(GameTestHelper helper) {
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				boolean wall = x == 0 || x == SIZE - 1 || z == 0 || z == SIZE - 1;
				helper.setBlock(x, 0, z, Blocks.DIRT);
				for (int y = 1; y <= 4; y++) {
					helper.setBlock(x, y, z, wall ? Blocks.GLASS : Blocks.WATER);
				}
			}
		}
	}
}
