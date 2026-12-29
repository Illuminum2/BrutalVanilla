package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Land animals in a pool whose banks all lie one block above the water get out of it (#385, #447). */
public final class HighBankGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 8, TO = 16, WATER = 2, BANK = WATER + 1;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aSheepGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.DOMESTIC_SHEEP);
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aHorseGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.HORSE);
	}

	/** One whose plan crosses water. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aCapybaraGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.CAPYBARA);
	}

	/** One of the smallest. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aFrogGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.COMMON_FROG);
	}

	/** One that lies so deep that its feet hang below the water's top block. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aBearGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.BEAR);
	}

	/** In water one block deep it wades, and from its floor the bank is two blocks up. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aMooseThatWadesGetsUpAHighBank(GameTestHelper helper) {
		getsOut(helper, Species.MOOSE, 1);
	}

	private static void getsOut(GameTestHelper helper, EntityType<Grazer> species) {
		getsOut(helper, species, WATER);
	}

	private static void getsOut(GameTestHelper helper, EntityType<Grazer> species, int deep) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				helper.setBlock(x, 0, z, Blocks.STONE);
				for (int y = 1; y <= WATER; y++) {
					helper.setBlock(x, y, z, pool && y > WATER - deep ? Blocks.WATER : Blocks.DIRT);
				}
				helper.setBlock(x, BANK, z, pool ? Blocks.AIR : Blocks.GRASS_BLOCK);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(species, new Vec3(12.5, WATER, 12.5));
		mob.automatic("day");
		boolean[] swam = {false};
		helper.onEachTick(() -> swam[0] |= mob.isInWater());
		helper.succeedWhen(() -> {
			Vec3 at = helper.relativeVec(mob.position());
			helper.assertTrue(swam[0] && !mob.isInWater() && mob.onGround() && at.y > BANK + 0.9,
					"still in the pool: " + mob.behaviour() + ": " + mob.reason() + " at " + at);
		});
	}
}
