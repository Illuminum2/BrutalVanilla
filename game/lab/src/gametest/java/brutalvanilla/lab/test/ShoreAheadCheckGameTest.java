package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Animals of the water ashore, with lava, a trench or nothing between them and their pool. Not for main. */
public final class ShoreAheadCheckGameTest {
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_walrus(GameTestHelper h) { run(h, Species.WALRUS, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "lava", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_walrus(GameTestHelper h) { run(h, Species.WALRUS, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava24_1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "lava", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_walrus(GameTestHelper h) { run(h, Species.WALRUS, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "lava", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_walrus(GameTestHelper h) { run(h, Species.WALRUS, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void lava15_1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "lava", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_walrus(GameTestHelper h) { run(h, Species.WALRUS, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "trench", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_walrus(GameTestHelper h) { run(h, Species.WALRUS, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench24_1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "trench", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_walrus(GameTestHelper h) { run(h, Species.WALRUS, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "trench", 15, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_walrus(GameTestHelper h) { run(h, Species.WALRUS, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void trench15_1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "trench", 15, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_walrus(GameTestHelper h) { run(h, Species.WALRUS, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_0_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "flat", 24, false); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_eurasian_otter(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_green_sea_turtle(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_grey_seal(GameTestHelper h) { run(h, Species.GREY_SEAL, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_platypus(GameTestHelper h) { run(h, Species.PLATYPUS, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_walrus(GameTestHelper h) { run(h, Species.WALRUS, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_common_frog(GameTestHelper h) { run(h, Species.COMMON_FROG, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_eurasian_beaver(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, "flat", 24, true); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void flat24_1_capybara(GameTestHelper h) { run(h, Species.CAPYBARA, "flat", 24, true); }

	private static void run(GameTestHelper h, EntityType<Grazer> type, String kind, int end, boolean threat) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean edge = x == 0 || z == 0 || x == 24 || z == 24;
				boolean gap = !edge && x >= 11 && x <= 12 && z < end && !kind.equals("flat");
				boolean pool = !edge && x >= 16;
				for (int y = 0; y <= 11; y++) {
					h.setBlock(x, y, z, edge ? Blocks.BARRIER : y == 0 ? Blocks.STONE : y > 6 ? Blocks.AIR
							: gap ? (kind.equals("trench") ? Blocks.AIR : y == 6 ? Blocks.LAVA : Blocks.STONE)
							: pool && y > 2 ? Blocks.WATER : y == 6 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer mob = h.spawn(type, new Vec3(7.5, 7, 11.5));
		mob.automatic("day");
		Mob[] wolf = {null};
		int[] n = {-1, -1};
		String[] how = {"", ""};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (threat && t == 20) {
				wolf[0] = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(3.5, 7, 11.5));
				wolf[0].setPermanentlyInvulnerable(true);
			}
			Vec3 at = h.relativeVec(mob.position());
			if (n[0] < 0 && (mob.isInLava() || at.y < 5 && at.x < 14)) {
				n[0] = t;
				how[0] = how[1];
			}
			if (n[1] < 0 && mob.isInWater()) {
				n[1] = t;
			}
			how[1] = mob.behaviour() + ": " + mob.reason();
			if (t == 1250) {
				LabMod.LOGGER.info("SHORE {}{} {} {} in {} water {} alive {} at {} how [{}] last {}", kind, end, threat ? "wolf" : "calm", type.toShortString(), n[0], n[1], mob.isAlive(),
						String.format("%.1f %.1f %.1f", at.x, at.y, at.z), how[0], how[1]);
				h.succeed();
			}
		});
	}
}
