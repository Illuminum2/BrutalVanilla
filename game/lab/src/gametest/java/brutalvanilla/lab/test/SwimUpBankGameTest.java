package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Swimmers in a pool whose banks all lie one block above the water get up them to rest and with or to a kill (#385, #448, #450). */
public final class SwimUpBankGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 6, TO = 18, WATER = 4, HIGH = 1, BANK = WATER + HIGH;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theWalrusHaulsOutOnAHighBank(GameTestHelper helper) {
		sleepsAshore(helper, Species.WALRUS, "tired", Blocks.AIR);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOtterGetsUpToItsDen(GameTestHelper helper) {
		sleepsAshore(helper, Species.EURASIAN_OTTER, "tired", Blocks.CARPET.white());
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theSealGetsUpToItsBank(GameTestHelper helper) {
		sleepsAshore(helper, Species.GREY_SEAL, "tired", Blocks.CARPET.cyan());
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theCrocodileGetsUpToItsBank(GameTestHelper helper) {
		sleepsAshore(helper, Species.CROCODILE, "night", Blocks.CARPET.cyan());
	}

	/** Its body is put on the bank as it dies, as if thrown there: it gets up to it, drags it into the water and eats it there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theCrocodileGetsUpToItsKill(GameTestHelper helper) {
		pool(helper, Blocks.AIR);
		Grazer crocodile = helper.spawnWithNoFreeWill(Species.CROCODILE, new Vec3(12.5, WATER, 12.5));
		Grazer prey = helper.spawnWithNoFreeWill(Species.CAPYBARA, new Vec3(17.5, WATER, 12.5));
		prey.setHealth(1);
		crocodile.automatic("day");
		Vec3 held = helper.absoluteVec(new Vec3(17.5, WATER, 12.5)), lies = helper.absoluteVec(new Vec3(TO + 3, BANK + 1, 12.5));
		var seen = new LinkedHashSet<String>();
		boolean[] laid = {false}, dragged = {false};
		helper.onEachTick(() -> {
			seen.add(crocodile.behaviour() + ": " + crocodile.reason());
			dragged[0] |= crocodile.reason().equals("drags its kill into the water") && up(helper, crocodile);
			if (prey.isAlive()) {
				prey.snapTo(held.x, held.y, held.z);
			}
			laid[0] = laid[0] || Carcasses.layAt(prey, lies);
		});
		helper.succeedWhen(() -> helper.assertTrue(dragged[0] && seen.contains("eat_kill: eating") && crocodile.isInWater(),
				"does not eat, at " + helper.relativeVec(crocodile.position()) + ": " + seen));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void theOtterTakesItsCatchUp(GameTestHelper helper) {
		pool(helper, Blocks.CARPET.cyan());
		Grazer otter = helper.spawnWithNoFreeWill(Species.EURASIAN_OTTER, new Vec3(9.5, WATER, 12.5));
		Vec3 at = new Vec3(13.5, WATER, 12.5), held = helper.absoluteVec(at);
		Grazer frog = helper.spawnWithNoFreeWill(Species.COMMON_FROG, at);
		frog.setHealth(1);
		otter.automatic("day");
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			seen.add(otter.behaviour() + ": " + otter.reason());
			if (frog.isAlive()) {
				frog.snapTo(held.x, held.y, held.z);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(seen.contains("eat_kill: eating") && up(helper, otter),
				"does not eat ashore, at " + helper.relativeVec(otter.position()) + ": " + seen));
	}

	private static void sleepsAshore(GameTestHelper helper, EntityType<Grazer> species, String setting, Block place) {
		pool(helper, place);
		Grazer mob = helper.spawnWithNoFreeWill(species, new Vec3(12.5, WATER - 1, 12.5));
		mob.automatic(setting);
		var seen = new LinkedHashSet<String>();
		helper.onEachTick(() -> seen.add(mob.behaviour() + ": " + mob.reason()));
		helper.succeedWhen(() -> helper.assertTrue(mob.behaviour().equals("sleep") && up(helper, mob),
				"does not sleep ashore, at " + helper.relativeVec(mob.position()) + ": " + seen));
	}

	/** Whether it stands on the bank. */
	private static boolean up(GameTestHelper helper, Grazer mob) {
		return !mob.isInWater() && mob.onGround() && helper.relativeVec(mob.position()).y > BANK + 0.9;
	}

	/** 4 deep, with this mark on its east bank. */
	private static void pool(GameTestHelper helper, Block place) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				helper.setBlock(x, 0, z, Blocks.STONE);
				for (int y = 1; y <= BANK; y++) {
					helper.setBlock(x, y, z, pool ? y <= WATER ? Blocks.WATER : Blocks.AIR : Blocks.GRASS_BLOCK);
				}
				helper.setBlock(x, BANK + 1, z, x > TO + 1 && x < TO + 5 && z > 9 && z < 16 ? place : Blocks.AIR);
			}
		}
	}
}
