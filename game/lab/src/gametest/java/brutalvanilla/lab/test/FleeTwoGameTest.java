package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class FleeTwoGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 2400;

	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void dromedary0(GameTestHelper h) { run(h, Species.DROMEDARY, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void dromedary1(GameTestHelper h) { run(h, Species.DROMEDARY, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void dromedary2(GameTestHelper h) { run(h, Species.DROMEDARY, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianbeaver0(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianbeaver1(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianbeaver2(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianlynx0(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianlynx1(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void eurasianlynx2(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void europeanrabbit0(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void europeanrabbit1(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void europeanrabbit2(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void fennecfox0(GameTestHelper h) { run(h, Species.FENNEC_FOX, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void fennecfox1(GameTestHelper h) { run(h, Species.FENNEC_FOX, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void fennecfox2(GameTestHelper h) { run(h, Species.FENNEC_FOX, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void horse0(GameTestHelper h) { run(h, Species.HORSE, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void horse1(GameTestHelper h) { run(h, Species.HORSE, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void horse2(GameTestHelper h) { run(h, Species.HORSE, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void moose0(GameTestHelper h) { run(h, Species.MOOSE, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void moose1(GameTestHelper h) { run(h, Species.MOOSE, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void moose2(GameTestHelper h) { run(h, Species.MOOSE, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void ocelot0(GameTestHelper h) { run(h, Species.OCELOT, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void ocelot1(GameTestHelper h) { run(h, Species.OCELOT, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void ocelot2(GameTestHelper h) { run(h, Species.OCELOT, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void plainszebra0(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void plainszebra1(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void plainszebra2(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void reddeer0(GameTestHelper h) { run(h, Species.RED_DEER, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void reddeer1(GameTestHelper h) { run(h, Species.RED_DEER, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void reddeer2(GameTestHelper h) { run(h, Species.RED_DEER, 2); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void redsquirrel0(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 0); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void redsquirrel1(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 1); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40, skyAccess = true) public void redsquirrel2(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 2); }





	/** Distance from the shore, negative in the lake. */
	private static double off(int x, int z, int seed) {
		double a = Math.atan2(z - MID, x - MID);
		return Math.hypot(x - MID, z - MID) - 13 - 2 * Math.sin(3 * a + seed) - 1.2 * Math.sin(7 * a + 2 * seed);
	}

	/** The top solid layer of this column; a stream leads out to the west. */
	private static int ground(int x, int z, int seed) {
		double d = off(x, z, seed), a = Math.atan2(z - MID, x - MID);
		if (x < MID && x > FROM + 1 && Math.abs(z - MID - 3 * Math.sin(x * 0.3)) < 1.5) {
			return Math.min(TOP - 1, d < 0 ? TOP - 1 - (int) (-d / 2) : TOP - 1);
		}
		if (Math.abs(x - 7) <= 1 && Math.abs(z - 15) <= 1) {
			return TOP + 1;
		}
		boolean east = Math.abs(a) < 0.8, north = a < -0.8 && a > -2.4;
		if (d < 0) {
			return TOP - Math.min(7, east ? 4 + (int) (-d) : 1 + (int) (-d * 0.6));
		}
		return TOP + (east ? 2 : north ? Math.min(3, 1 + (int) (d / 3)) : (int) Math.min(1, d / 6));
	}

	private static void set(GameTestHelper helper, int x, int y, int z, Block block) {
		helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState(), 18);
	}

	private static void run(GameTestHelper helper, EntityType<Grazer> type, int seed) {
		for (int x = FROM; x <= TO; x++) {
			for (int z = FROM; z <= TO; z++) {
				int top = ground(x, z, seed);
				boolean edge = x == FROM || z == FROM || x == TO || z == TO;
				for (int y = -6; y <= TOP + 8; y++) {
					set(helper, x, y, z, edge ? Blocks.BARRIER : y <= top ? y == top && top >= TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT
							: y <= TOP ? Blocks.WATER : Blocks.AIR);
				}
				double d = off(x, z, seed);
				if (!edge && top >= TOP && d > 0.5 && d < 5 && Math.floorMod(x * 7 + z * 13, 17) == 0) {
					for (int y = 1; y <= 4; y++) {
						set(helper, x, top + y, z, Blocks.OAK_LOG);
					}
				} else if (top >= TOP && d > 1 && d < 6 && Math.floorMod(x * 5 + z * 11, 23) == 0) {
					set(helper, x, top + 1, z, Math.floorMod(x + z, 3) == 0 ? Blocks.CARPET.cyan() : Math.floorMod(x + z, 3) == 1
							? Blocks.CARPET.white() : Blocks.CARPET.brown());
				} else if (d < -1 && top < TOP && Math.floorMod(x * 5 + z * 3, 19) == 0) {
					set(helper, x, top, z, Blocks.SAND);
				}
			}
		}
		for (int x = FROM - 8; x <= TO + 8; x += 8) {
			for (int z = FROM - 8; z <= TO + 8; z += 8) {
				BlockPos at = helper.absolutePos(new BlockPos(x, 2, z));
				helper.getLevel().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(MID + 0.5, TOP + 5, MID + 17.5));
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, new Vec3(MID + 7.5, TOP + 5, MID + 17.5));
		for (Grazer each : new Grazer[] {mob, wolf}) {
			each.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			each.setHealth(1000);
			each.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0.1);
		}
		mob.automatic("morning");
		wolf.automatic("day");
		String who = type.toShortString() + " " + seed;
		Map<String, Integer> time = new TreeMap<>(), hunts = new TreeMap<>();
		int[] n = new int[6];
		Vec3[] still = {Vec3.ZERO, Vec3.ZERO};
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > END || !mob.isAlive() || !wolf.isAlive()) {
				return;
			}
			time.merge(mob.behaviour() + (mob.isInWater() ? " wet" : ""), 1, Integer::sum);
			hunts.merge(wolf.behaviour() + (wolf.isInWater() ? " wet" : ""), 1, Integer::sum);
			n[4] = Math.min(n[4], Math.min(mob.getAirSupply(), wolf.getAirSupply()));
			for (int i = 0; i < 2; i++) {
				Grazer each = i == 0 ? mob : wolf;
				boolean busy = each.behaviour().contains("flee") || each.behaviour().contains("hunt") || each.behaviour().contains("swim") || each.behaviour().contains("cross");
				if (!busy || each.position().distanceTo(still[i]) > 0.7) {
					still[i] = each.position();
					n[i] = 0;
				} else if (++n[i] == 100) {
					n[2 + i]++;
					LabMod.LOGGER.info("FLEE {} t{} STUCK {} {}: {} at {} wet {} hit {} ground {} other {}", who, tick, i == 0 ? "prey" : "wolf", each.behaviour(), each.reason(), at(helper, each.position()),
							each.isInWater(), each.horizontalCollision, each.onGround(), at(helper, (i == 0 ? wolf : mob).position()));
				}
			}
		});
		helper.runAfterDelay(END + 20, () -> {
			LabMod.LOGGER.info("FLEE {} SUM alive {} {} prey stuck {} wolf stuck {} air {} prey {} wolf {}", who, mob.isAlive(), wolf.isAlive(), n[2], n[3], n[4], time, hunts);
			helper.succeed();
		});
	}

	private static String at(GameTestHelper helper, Vec3 pos) {
		Vec3 r = helper.relativeVec(pos);
		return String.format("%.1f %.1f %.1f", r.x, r.y, r.z);
	}
}
