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

/** Animals that defend themselves, with a wolf across a trench, lava or flat ground. Not for main. */
public final class ChargeCheckGameTest {
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_african_bush_elephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "african_bush_elephant", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_badger(GameTestHelper h) { run(h, Species.BADGER, "badger", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_bear(GameTestHelper h) { run(h, Species.BEAR, "bear", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_brown_throated_sloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "brown_throated_sloth", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_common_hippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "common_hippopotamus", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_common_ostrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "common_ostrich", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "crocodile", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_goblin(GameTestHelper h) { run(h, Species.GOBLIN, "goblin", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_great_white_shark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "great_white_shark", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_grey_wolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "grey_wolf", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_horse(GameTestHelper h) { run(h, Species.HORSE, "horse", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_lion(GameTestHelper h) { run(h, Species.LION, "lion", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_moose(GameTestHelper h) { run(h, Species.MOOSE, "moose", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_musk_ox(GameTestHelper h) { run(h, Species.MUSK_OX, "musk_ox", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_polar_bear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "polar_bear", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_sabre_toothed_tiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "sabre_toothed_tiger", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_spotted_hyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "spotted_hyena", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_striped_skunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "striped_skunk", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_tiger(GameTestHelper h) { run(h, Species.TIGER, "tiger", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_walrus(GameTestHelper h) { run(h, Species.WALRUS, "walrus", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_white_rhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "white_rhinoceros", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_wild_boar(GameTestHelper h) { run(h, Species.WILD_BOAR, "wild_boar", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void trench_woolly_rhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "woolly_rhinoceros", "trench"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_african_bush_elephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "african_bush_elephant", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_badger(GameTestHelper h) { run(h, Species.BADGER, "badger", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_bear(GameTestHelper h) { run(h, Species.BEAR, "bear", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_brown_throated_sloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "brown_throated_sloth", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_common_hippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "common_hippopotamus", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_common_ostrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "common_ostrich", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "crocodile", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_goblin(GameTestHelper h) { run(h, Species.GOBLIN, "goblin", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_great_white_shark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "great_white_shark", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_grey_wolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "grey_wolf", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_horse(GameTestHelper h) { run(h, Species.HORSE, "horse", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_lion(GameTestHelper h) { run(h, Species.LION, "lion", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_moose(GameTestHelper h) { run(h, Species.MOOSE, "moose", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_musk_ox(GameTestHelper h) { run(h, Species.MUSK_OX, "musk_ox", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_polar_bear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "polar_bear", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_sabre_toothed_tiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "sabre_toothed_tiger", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_spotted_hyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "spotted_hyena", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_striped_skunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "striped_skunk", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_tiger(GameTestHelper h) { run(h, Species.TIGER, "tiger", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_walrus(GameTestHelper h) { run(h, Species.WALRUS, "walrus", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_white_rhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "white_rhinoceros", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_wild_boar(GameTestHelper h) { run(h, Species.WILD_BOAR, "wild_boar", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void lava_woolly_rhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "woolly_rhinoceros", "lava"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_african_bush_elephant(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, "african_bush_elephant", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_badger(GameTestHelper h) { run(h, Species.BADGER, "badger", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_bear(GameTestHelper h) { run(h, Species.BEAR, "bear", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_brown_throated_sloth(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, "brown_throated_sloth", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_common_hippopotamus(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, "common_hippopotamus", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_common_ostrich(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, "common_ostrich", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_crocodile(GameTestHelper h) { run(h, Species.CROCODILE, "crocodile", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_goblin(GameTestHelper h) { run(h, Species.GOBLIN, "goblin", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_great_white_shark(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, "great_white_shark", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_grey_wolf(GameTestHelper h) { run(h, Species.GREY_WOLF, "grey_wolf", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_horse(GameTestHelper h) { run(h, Species.HORSE, "horse", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_lion(GameTestHelper h) { run(h, Species.LION, "lion", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_moose(GameTestHelper h) { run(h, Species.MOOSE, "moose", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_musk_ox(GameTestHelper h) { run(h, Species.MUSK_OX, "musk_ox", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_polar_bear(GameTestHelper h) { run(h, Species.POLAR_BEAR, "polar_bear", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_sabre_toothed_tiger(GameTestHelper h) { run(h, Species.SABRE_TOOTHED_TIGER, "sabre_toothed_tiger", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_spotted_hyena(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, "spotted_hyena", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_striped_skunk(GameTestHelper h) { run(h, Species.STRIPED_SKUNK, "striped_skunk", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_tiger(GameTestHelper h) { run(h, Species.TIGER, "tiger", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_walrus(GameTestHelper h) { run(h, Species.WALRUS, "walrus", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_white_rhinoceros(GameTestHelper h) { run(h, Species.WHITE_RHINOCEROS, "white_rhinoceros", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_wild_boar(GameTestHelper h) { run(h, Species.WILD_BOAR, "wild_boar", "flat"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 700, padding = 24) public void flat_woolly_rhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, "woolly_rhinoceros", "flat"); }

	private static void run(GameTestHelper h, EntityType<Grazer> type, String name, String kind) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean edge = x == 0 || z == 0 || x == 24 || z == 24;
				boolean gap = !edge && x >= 11 && x <= 13 && !kind.equals("flat");
				for (int y = 0; y <= 11; y++) {
					h.setBlock(x, y, z, edge ? Blocks.BARRIER : y == 0 ? Blocks.STONE : y > 6 ? Blocks.AIR
							: gap ? (kind.equals("trench") ? Blocks.AIR : y == 6 ? Blocks.LAVA : Blocks.STONE)
							: y == 6 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer mob = h.spawn(type, new Vec3(8.5, 7, 12.5));
		Mob wolf = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(14.5, 7, 12.5));
		wolf.setPermanentlyInvulnerable(true);
		Vec3 stays = wolf.position();
		mob.automatic("day");
		int[] n = {0, -1, 0};
		String[] how = {"", ""};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			wolf.snapTo(stays.x, stays.y, stays.z);
			if (t == 250 && mob.isAlive() && n[1] < 0) {
				mob.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(wolf), 1);
			}
			if ("defend".equals(mob.behaviour())) {
				n[0]++;
			}
			Vec3 at = h.relativeVec(mob.position());
			if (n[1] < 0 && (at.y < 5 || mob.isInLava())) {
				n[1] = t;
				how[0] = how[1];
			}
			how[1] = mob.behaviour() + ": " + mob.reason();
			if (t == 650) {
				LabMod.LOGGER.info("CHARGE {} {} in {} defendTicks {} alive {} at {} how [{}]", kind, name, n[1], n[0], mob.isAlive(), at, how[0]);
				h.succeed();
			}
		});
	}
}
