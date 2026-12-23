package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BankSwimGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 6, TO = 18, WATER = 4, END = 1800;

	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianottertired0(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotternight0(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greysealtired0(GameTestHelper h) { run(h, Species.GREY_SEAL, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greysealnight0(GameTestHelper h) { run(h, Species.GREY_SEAL, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void walrustired0(GameTestHelper h) { run(h, Species.WALRUS, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void walrusnight0(GameTestHelper h) { run(h, Species.WALRUS, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void platypustired0(GameTestHelper h) { run(h, Species.PLATYPUS, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void platypusnight0(GameTestHelper h) { run(h, Species.PLATYPUS, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greenseaturtletired0(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greenseaturtlenight0(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodiletired0(GameTestHelper h) { run(h, Species.CROCODILE, "tired", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilenight0(GameTestHelper h) { run(h, Species.CROCODILE, "night", 0, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill0a(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 0, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill0b(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 0, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill0c(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 0, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill0d(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 0, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill0a(GameTestHelper h) { run(h, Species.CROCODILE, "day", 0, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill0b(GameTestHelper h) { run(h, Species.CROCODILE, "day", 0, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill0c(GameTestHelper h) { run(h, Species.CROCODILE, "day", 0, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill0d(GameTestHelper h) { run(h, Species.CROCODILE, "day", 0, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianottertired1(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotternight1(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greysealtired1(GameTestHelper h) { run(h, Species.GREY_SEAL, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greysealnight1(GameTestHelper h) { run(h, Species.GREY_SEAL, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void walrustired1(GameTestHelper h) { run(h, Species.WALRUS, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void walrusnight1(GameTestHelper h) { run(h, Species.WALRUS, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void platypustired1(GameTestHelper h) { run(h, Species.PLATYPUS, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void platypusnight1(GameTestHelper h) { run(h, Species.PLATYPUS, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greenseaturtletired1(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void greenseaturtlenight1(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodiletired1(GameTestHelper h) { run(h, Species.CROCODILE, "tired", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilenight1(GameTestHelper h) { run(h, Species.CROCODILE, "night", 1, null); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill1a(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 1, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill1b(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 1, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill1c(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 1, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void eurasianotterkill1d(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, "day", 1, Species.COMMON_FROG); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill1a(GameTestHelper h) { run(h, Species.CROCODILE, "day", 1, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill1b(GameTestHelper h) { run(h, Species.CROCODILE, "day", 1, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill1c(GameTestHelper h) { run(h, Species.CROCODILE, "day", 1, Species.CAPYBARA); }
	@GameTest(structure = PAD, maxTicks = 1900, padding = 32) public void crocodilekill1d(GameTestHelper h) { run(h, Species.CROCODILE, "day", 1, Species.CAPYBARA); }

	private static void run(GameTestHelper helper, EntityType<Grazer> species, String setting, int high, EntityType<Grazer> hunted) {
		int bank = WATER + high;
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				helper.setBlock(x, 0, z, Blocks.STONE);
				for (int y = 1; y <= bank; y++) {
					helper.setBlock(x, y, z, pool ? y <= WATER ? Blocks.WATER : Blocks.AIR : Blocks.GRASS_BLOCK);
				}
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(species, new Vec3(12.5, WATER - 1, 12.5));
		mob.automatic(setting);
		Grazer prey = hunted == null ? null : helper.spawnWithNoFreeWill(hunted, new Vec3(TO + 1.7, bank + 1, 12.5));
		if (prey != null) {
			prey.setHealth(1);
		}
		String who = species.toShortString() + " " + (hunted == null ? setting : "kill") + " high" + high;
		int[] n = new int[4];
		String[] last = {""};
		Map<String, Integer> time = new TreeMap<>();
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > END) {
				return;
			}
			String now = mob.behaviour() + ": " + mob.reason();
			if (!now.equals(last[0])) {
				LabMod.LOGGER.info("BANK {} t{} {} at {} wet {}", who, tick, now, helper.relativeVec(mob.position()), mob.isInWater());
				last[0] = now;
			}
			time.merge(mob.behaviour() + (mob.isInWater() ? " wet" : ""), 1, Integer::sum);
			if (n[0] == 0 && !mob.isInWater() && mob.onGround()) {
				n[0] = (int) tick;
			}
			n[1] += mob.isInWater() && mob.horizontalCollision ? 1 : 0;
			n[2] += !mob.isInWater() && !mob.onGround() ? 1 : 0;
		});
		helper.runAfterDelay(END + 10, () -> {
			LabMod.LOGGER.info("BANK {} SUM ashore {} pressed {} inair {} alive {} prey {} hunger {} time {}", who, n[0], n[1], n[2], mob.isAlive(), prey == null ? "-" : prey.isAlive(), mob.needs().hunger(), time);
			helper.succeed();
		});
	}
}
