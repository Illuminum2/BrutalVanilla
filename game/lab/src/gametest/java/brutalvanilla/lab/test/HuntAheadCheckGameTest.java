package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Hungry ground hunters with prey behind a strip of lava, a trench or nothing. Not for main. */
public final class HuntAheadCheckGameTest {
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_lion(GameTestHelper h) { run(h, 14, Species.LION, Species.PLAINS_ZEBRA, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_tiger(GameTestHelper h) { run(h, 14, Species.TIGER, Species.DOMESTIC_SHEEP, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_eurasian_lynx(GameTestHelper h) { run(h, 14, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_ocelot(GameTestHelper h) { run(h, 14, Species.OCELOT, Species.EUROPEAN_RABBIT, "lava", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_grey_wolf(GameTestHelper h) { run(h, 14, Species.GREY_WOLF, Species.RED_DEER, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_spotted_hyena(GameTestHelper h) { run(h, 14, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "lava", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava1_bear(GameTestHelper h) { run(h, 14, Species.BEAR, Species.DOMESTIC_SHEEP, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_lion(GameTestHelper h) { run(h, 14, Species.LION, Species.PLAINS_ZEBRA, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_tiger(GameTestHelper h) { run(h, 14, Species.TIGER, Species.DOMESTIC_SHEEP, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_eurasian_lynx(GameTestHelper h) { run(h, 14, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_ocelot(GameTestHelper h) { run(h, 14, Species.OCELOT, Species.EUROPEAN_RABBIT, "lava", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_grey_wolf(GameTestHelper h) { run(h, 14, Species.GREY_WOLF, Species.RED_DEER, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_spotted_hyena(GameTestHelper h) { run(h, 14, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "lava", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_lava2_bear(GameTestHelper h) { run(h, 14, Species.BEAR, Species.DOMESTIC_SHEEP, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_lion(GameTestHelper h) { run(h, 14, Species.LION, Species.PLAINS_ZEBRA, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_tiger(GameTestHelper h) { run(h, 14, Species.TIGER, Species.DOMESTIC_SHEEP, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_eurasian_lynx(GameTestHelper h) { run(h, 14, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_ocelot(GameTestHelper h) { run(h, 14, Species.OCELOT, Species.EUROPEAN_RABBIT, "trench", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_grey_wolf(GameTestHelper h) { run(h, 14, Species.GREY_WOLF, Species.RED_DEER, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_spotted_hyena(GameTestHelper h) { run(h, 14, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "trench", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench1_bear(GameTestHelper h) { run(h, 14, Species.BEAR, Species.DOMESTIC_SHEEP, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_lion(GameTestHelper h) { run(h, 14, Species.LION, Species.PLAINS_ZEBRA, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_tiger(GameTestHelper h) { run(h, 14, Species.TIGER, Species.DOMESTIC_SHEEP, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_eurasian_lynx(GameTestHelper h) { run(h, 14, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_ocelot(GameTestHelper h) { run(h, 14, Species.OCELOT, Species.EUROPEAN_RABBIT, "trench", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_grey_wolf(GameTestHelper h) { run(h, 14, Species.GREY_WOLF, Species.RED_DEER, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_spotted_hyena(GameTestHelper h) { run(h, 14, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "trench", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end14_trench2_bear(GameTestHelper h) { run(h, 14, Species.BEAR, Species.DOMESTIC_SHEEP, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_lion(GameTestHelper h) { run(h, 16, Species.LION, Species.PLAINS_ZEBRA, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_tiger(GameTestHelper h) { run(h, 16, Species.TIGER, Species.DOMESTIC_SHEEP, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_eurasian_lynx(GameTestHelper h) { run(h, 16, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_ocelot(GameTestHelper h) { run(h, 16, Species.OCELOT, Species.EUROPEAN_RABBIT, "lava", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_grey_wolf(GameTestHelper h) { run(h, 16, Species.GREY_WOLF, Species.RED_DEER, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_spotted_hyena(GameTestHelper h) { run(h, 16, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "lava", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava1_bear(GameTestHelper h) { run(h, 16, Species.BEAR, Species.DOMESTIC_SHEEP, "lava", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_lion(GameTestHelper h) { run(h, 16, Species.LION, Species.PLAINS_ZEBRA, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_tiger(GameTestHelper h) { run(h, 16, Species.TIGER, Species.DOMESTIC_SHEEP, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_eurasian_lynx(GameTestHelper h) { run(h, 16, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_ocelot(GameTestHelper h) { run(h, 16, Species.OCELOT, Species.EUROPEAN_RABBIT, "lava", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_grey_wolf(GameTestHelper h) { run(h, 16, Species.GREY_WOLF, Species.RED_DEER, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_spotted_hyena(GameTestHelper h) { run(h, 16, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "lava", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_lava2_bear(GameTestHelper h) { run(h, 16, Species.BEAR, Species.DOMESTIC_SHEEP, "lava", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_lion(GameTestHelper h) { run(h, 16, Species.LION, Species.PLAINS_ZEBRA, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_tiger(GameTestHelper h) { run(h, 16, Species.TIGER, Species.DOMESTIC_SHEEP, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_eurasian_lynx(GameTestHelper h) { run(h, 16, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_ocelot(GameTestHelper h) { run(h, 16, Species.OCELOT, Species.EUROPEAN_RABBIT, "trench", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_grey_wolf(GameTestHelper h) { run(h, 16, Species.GREY_WOLF, Species.RED_DEER, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_spotted_hyena(GameTestHelper h) { run(h, 16, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "trench", 1, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench1_bear(GameTestHelper h) { run(h, 16, Species.BEAR, Species.DOMESTIC_SHEEP, "trench", 1, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_lion(GameTestHelper h) { run(h, 16, Species.LION, Species.PLAINS_ZEBRA, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_tiger(GameTestHelper h) { run(h, 16, Species.TIGER, Species.DOMESTIC_SHEEP, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_eurasian_lynx(GameTestHelper h) { run(h, 16, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_ocelot(GameTestHelper h) { run(h, 16, Species.OCELOT, Species.EUROPEAN_RABBIT, "trench", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_grey_wolf(GameTestHelper h) { run(h, 16, Species.GREY_WOLF, Species.RED_DEER, "trench", 2, "day"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_spotted_hyena(GameTestHelper h) { run(h, 16, Species.SPOTTED_HYENA, Species.DOMESTIC_SHEEP, "trench", 2, "evening"); }
	@GameTest(structure = "brutalvanilla-lab-test:pad", maxTicks = 1300, padding = 40) public void end16_trench2_bear(GameTestHelper h) { run(h, 16, Species.BEAR, Species.DOMESTIC_SHEEP, "trench", 2, "day"); }

	private static void run(GameTestHelper h, int end, EntityType<Grazer> type, EntityType<Grazer> game, String kind, int width, String setting) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean edge = x == 0 || z == 0 || x == 24 || z == 24;
				boolean gap = !edge && z < end && x >= 13 && x < 13 + width && !kind.equals("flat");
				for (int y = 0; y <= 11; y++) {
					h.setBlock(x, y, z, edge ? Blocks.BARRIER : y == 0 ? Blocks.STONE : y > 6 ? Blocks.AIR
							: gap ? (kind.equals("trench") ? Blocks.AIR : y == 6 ? Blocks.LAVA : Blocks.STONE)
							: y == 6 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Grazer mob = h.spawn(type, new Vec3(5.5, 7, 12.5));
		Grazer prey = h.spawnWithNoFreeWill(game, new Vec3(13.5 + width, 7, 12.5));
		prey.manual();
		Vec3 stays = prey.position();
		mob.automatic(setting);
		int[] n = {0, -1};
		String[] how = {"", ""};
		Set<String> said = new LinkedHashSet<>();
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (prey.isAlive()) {
				prey.snapTo(stays.x, stays.y, stays.z);
			}
			if (t % 300 == 5) {
				mob.drives(0.9, 0, false);
			}
			if ("hunt".equals(mob.behaviour())) {
				n[0]++;
			}
			if (said.size() < 14) {
				said.add(mob.behaviour() + ": " + mob.reason().replaceAll("[0-9.]+", "#"));
			}
			Vec3 at = h.relativeVec(mob.position());
			if (n[1] < 0 && (at.y < 5 || mob.isInLava())) {
				n[1] = t;
				how[0] = how[1];
			}
			how[1] = mob.behaviour() + ": " + mob.reason() + " " + (mob.action() == null ? "-" : mob.action().name());
			if (t == 1250) {
				LabMod.LOGGER.info("HUNT end{} {}{} {} in {} huntTicks {} alive {} prey {} x {} how [{}] last {}", end, kind, width, type.toShortString(), n[1], n[0], mob.isAlive(),
						prey.isAlive() ? prey.getHealth() : "dead", String.format("%.1f", at.x), how[0], how[1]);
				h.succeed();
			}
		});
	}
}
