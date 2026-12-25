package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * How deep an animal floats goes by its body, not by its box: the water comes over the middle of its body, but not to its
 * nostrils. The pixels are measured on the models as they swim.
 */
public final class FloatingGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, DEEP = 4;
	/** Still water is lower than its block's top by this. */
	private static final double LIP = 1 / 9.0;
	private static final int STEADY = 20;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOtterShowsHeadAndBack(GameTestHelper helper) {
		floats(helper, Species.EURASIAN_OTTER, 4.5, 5.7);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theCrocodileShowsEyesAndNostrils(GameTestHelper helper) {
		floats(helper, Species.CROCODILE, 7.5, 9.5);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theSealFloatsOverItsMiddle(GameTestHelper helper) {
		floats(helper, Species.GREY_SEAL, 5, 10.1);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theCapybaraShowsEyesAndNostrils(GameTestHelper helper) {
		floats(helper, Species.CAPYBARA, 6.5, 8.5);
	}

	/** Its feet hang more than a block below the surface. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theBearShowsHeadAndBack(GameTestHelper helper) {
		floats(helper, Species.BEAR, 15, 17);
	}

	/** It is built lower than a grown one: on the waterline of those its nose is under. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theKittenFloatsByItsOwnBody(GameTestHelper helper) {
		floats(helper, Species.DOMESTIC_CAT, LabAnimal.YOUNG, 2.3, 3.3);
	}

	/** Its plumage carries it high: the water stays under the middle of its body. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32, skyAccess = true)
	public void theGullSitsHigh(GameTestHelper helper) {
		floats(helper, Species.EUROPEAN_HERRING_GULL, 1.2, 4.1);
	}

	/** In water with nowhere to stand, its surface is for a while from {@code low} to {@code high} pixels above the feet. */
	private static void floats(GameTestHelper helper, EntityType<? extends LabAnimal> species, double low, double high) {
		floats(helper, species, LabAnimal.MAIN, low, high);
	}

	private static void floats(GameTestHelper helper, EntityType<? extends LabAnimal> species, String form, double low, double high) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x > 0 && x < PAD_SIZE - 1 && z > 0 && z < PAD_SIZE - 1;
				helper.setBlock(x, 0, z, Blocks.STONE);
				for (int y = 1; y <= DEEP + 4; y++) {
					helper.setBlock(x, y, z, !pool ? Blocks.STONE : y <= DEEP ? Blocks.WATER : Blocks.AIR);
				}
			}
		}
		LabAnimal mob = helper.spawn(species, new Vec3(12.5, DEEP, 12.5));
		mob.setForm(form);
		mob.automatic("idle");
		int[] steady = {0};
		double[] over = {0};
		helper.onEachTick(() -> {
			over[0] = 16 * (DEEP + 1 - LIP - helper.relativeVec(mob.position()).y);
			steady[0] = over[0] >= low && over[0] <= high && !mob.isUnderWater() ? steady[0] + 1 : 0;
		});
		helper.succeedWhen(() -> helper.assertTrue(steady[0] >= STEADY, "the water is " + over[0] + " pixels above its feet, not "
				+ low + " to " + high));
	}
}
