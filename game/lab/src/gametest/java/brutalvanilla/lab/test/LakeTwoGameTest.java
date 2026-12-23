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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class LakeTwoGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 1200;

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void donkey0(GameTestHelper h) { run(h, Species.DONKEY, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void donkey1(GameTestHelper h) { run(h, Species.DONKEY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void donkey2(GameTestHelper h) { run(h, Species.DONKEY, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void donkey3(GameTestHelper h) { run(h, Species.DONKEY, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void dromedary0(GameTestHelper h) { run(h, Species.DROMEDARY, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void dromedary1(GameTestHelper h) { run(h, Species.DROMEDARY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void dromedary2(GameTestHelper h) { run(h, Species.DROMEDARY, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void dromedary3(GameTestHelper h) { run(h, Species.DROMEDARY, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianbeaver0(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianbeaver1(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianbeaver2(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 2, "evening"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianbeaver3(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 3, "evening"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianlynx0(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianlynx1(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianlynx2(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void eurasianlynx3(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void europeanrabbit0(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void europeanrabbit1(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void europeanrabbit2(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void europeanrabbit3(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void fennecfox0(GameTestHelper h) { run(h, Species.FENNEC_FOX, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void fennecfox1(GameTestHelper h) { run(h, Species.FENNEC_FOX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void fennecfox2(GameTestHelper h) { run(h, Species.FENNEC_FOX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void fennecfox3(GameTestHelper h) { run(h, Species.FENNEC_FOX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void goblin0(GameTestHelper h) { run(h, Species.GOBLIN, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void goblin1(GameTestHelper h) { run(h, Species.GOBLIN, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void goblin2(GameTestHelper h) { run(h, Species.GOBLIN, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void goblin3(GameTestHelper h) { run(h, Species.GOBLIN, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void greywolf0(GameTestHelper h) { run(h, Species.GREY_WOLF, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void greywolf1(GameTestHelper h) { run(h, Species.GREY_WOLF, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void greywolf2(GameTestHelper h) { run(h, Species.GREY_WOLF, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void greywolf3(GameTestHelper h) { run(h, Species.GREY_WOLF, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void horse0(GameTestHelper h) { run(h, Species.HORSE, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void horse1(GameTestHelper h) { run(h, Species.HORSE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void horse2(GameTestHelper h) { run(h, Species.HORSE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void horse3(GameTestHelper h) { run(h, Species.HORSE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void lion0(GameTestHelper h) { run(h, Species.LION, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void lion1(GameTestHelper h) { run(h, Species.LION, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void lion2(GameTestHelper h) { run(h, Species.LION, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void lion3(GameTestHelper h) { run(h, Species.LION, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void moose0(GameTestHelper h) { run(h, Species.MOOSE, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void moose1(GameTestHelper h) { run(h, Species.MOOSE, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void moose2(GameTestHelper h) { run(h, Species.MOOSE, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void moose3(GameTestHelper h) { run(h, Species.MOOSE, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void muskox0(GameTestHelper h) { run(h, Species.MUSK_OX, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void muskox1(GameTestHelper h) { run(h, Species.MUSK_OX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void muskox2(GameTestHelper h) { run(h, Species.MUSK_OX, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void muskox3(GameTestHelper h) { run(h, Species.MUSK_OX, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void ocelot0(GameTestHelper h) { run(h, Species.OCELOT, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void ocelot1(GameTestHelper h) { run(h, Species.OCELOT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void ocelot2(GameTestHelper h) { run(h, Species.OCELOT, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void ocelot3(GameTestHelper h) { run(h, Species.OCELOT, 3, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void plainszebra0(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void plainszebra1(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void plainszebra2(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 2, "day"); }
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40, skyAccess = true) public void plainszebra3(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 3, "day"); }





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

	private static void run(GameTestHelper helper, EntityType<Grazer> type, int seed, String setting) {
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
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(MID + 0.5, TOP - 1, MID + 0.5));
		mob.automatic(setting);
		String who = type.toShortString() + " " + seed;
		Vec3[] still = {Vec3.ZERO};
		int[] n = new int[6];
		boolean[] over = {false};
		Map<String, Integer> time = new TreeMap<>();
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > END || over[0]) {
				return;
			}
			if (!mob.isAlive()) {
				over[0] = true;
				LabMod.LOGGER.info("SWIM {} t{} DIED of {} {}: {} at {}", who, tick, mob.getLastDamageSource() == null ? "?"
						: mob.getLastDamageSource().getMsgId(), mob.behaviour(), mob.reason(), at(helper, mob.position()));
				return;
			}
			time.merge(mob.behaviour() + (mob.isInWater() ? " wet" : ""), 1, Integer::sum);
			if (n[5] == 0 && !mob.isInWater() && mob.onGround()) {
				n[5] = (int) tick;
				LabMod.LOGGER.info("SWIM {} t{} ASHORE at {}", who, tick, at(helper, mob.position()));
			}
			n[3] += mob.isUnderWater() ? 1 : 0;
			n[4] += mob.getAirSupply() <= 0 ? 1 : 0;
			boolean tries = mob.isMoving() || !mob.getNavigation().isDone() || mob.isInWater() && mob.horizontalCollision;
			if (!tries || mob.position().distanceTo(still[0]) > 0.5) {
				still[0] = mob.position();
				n[0] = 0;
				return;
			}
			if (++n[0] == 100) {
				n[1]++;
				n[2] += 99;
				LabMod.LOGGER.info("SWIM {} t{} STUCK {}: {} at {} wet {} hit {}", who, tick, mob.behaviour(), mob.reason(), at(helper, mob.position()),
						mob.isInWater(), mob.horizontalCollision);
			}
			n[2] += n[0] >= 100 ? 1 : 0;
		});
		helper.runAfterDelay(END + 20, () -> {
			LabMod.LOGGER.info("SWIM {} SUM alive {} times {} ticks {} under {} noair {} all {}", who, mob.isAlive(), n[1], n[2], n[3], n[4], time);
			helper.succeed();
		});
	}

	private static String at(GameTestHelper helper, Vec3 pos) {
		Vec3 r = helper.relativeVec(pos);
		return String.format("%.1f %.1f %.1f", r.x, r.y, r.z);
	}
}
