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

public final class ShoreThreeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 4800;

	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf0(GameTestHelper h) { run(h, Species.GREY_WOLF, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf1(GameTestHelper h) { run(h, Species.GREY_WOLF, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf2(GameTestHelper h) { run(h, Species.GREY_WOLF, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf3(GameTestHelper h) { run(h, Species.GREY_WOLF, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf4(GameTestHelper h) { run(h, Species.GREY_WOLF, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greywolf5(GameTestHelper h) { run(h, Species.GREY_WOLF, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena0(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena1(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena2(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena3(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena4(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void spottedhyena5(GameTestHelper h) { run(h, Species.SPOTTED_HYENA, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer0(GameTestHelper h) { run(h, Species.RED_DEER, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer1(GameTestHelper h) { run(h, Species.RED_DEER, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer2(GameTestHelper h) { run(h, Species.RED_DEER, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer3(GameTestHelper h) { run(h, Species.RED_DEER, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer4(GameTestHelper h) { run(h, Species.RED_DEER, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reddeer5(GameTestHelper h) { run(h, Species.RED_DEER, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer0(GameTestHelper h) { run(h, Species.REINDEER, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer1(GameTestHelper h) { run(h, Species.REINDEER, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer2(GameTestHelper h) { run(h, Species.REINDEER, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer3(GameTestHelper h) { run(h, Species.REINDEER, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer4(GameTestHelper h) { run(h, Species.REINDEER, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void reindeer5(GameTestHelper h) { run(h, Species.REINDEER, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant0(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant1(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant2(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant3(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant4(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void africanbushelephant5(GameTestHelper h) { run(h, Species.AFRICAN_BUSH_ELEPHANT, 5); }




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
		mob.automatic("day");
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
