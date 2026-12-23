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

public final class ShoreSwimGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 4800;

	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal0(GameTestHelper h) { run(h, Species.GREY_SEAL, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal1(GameTestHelper h) { run(h, Species.GREY_SEAL, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal2(GameTestHelper h) { run(h, Species.GREY_SEAL, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal3(GameTestHelper h) { run(h, Species.GREY_SEAL, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal4(GameTestHelper h) { run(h, Species.GREY_SEAL, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greyseal5(GameTestHelper h) { run(h, Species.GREY_SEAL, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle0(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle1(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle2(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle3(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle4(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greenseaturtle5(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter0(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter1(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter2(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter3(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter4(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void eurasianotter5(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus0(GameTestHelper h) { run(h, Species.PLATYPUS, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus1(GameTestHelper h) { run(h, Species.PLATYPUS, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus2(GameTestHelper h) { run(h, Species.PLATYPUS, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus3(GameTestHelper h) { run(h, Species.PLATYPUS, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus4(GameTestHelper h) { run(h, Species.PLATYPUS, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void platypus5(GameTestHelper h) { run(h, Species.PLATYPUS, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus0(GameTestHelper h) { run(h, Species.WALRUS, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus1(GameTestHelper h) { run(h, Species.WALRUS, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus2(GameTestHelper h) { run(h, Species.WALRUS, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus3(GameTestHelper h) { run(h, Species.WALRUS, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus4(GameTestHelper h) { run(h, Species.WALRUS, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void walrus5(GameTestHelper h) { run(h, Species.WALRUS, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca0(GameTestHelper h) { run(h, Species.ORCA, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca1(GameTestHelper h) { run(h, Species.ORCA, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca2(GameTestHelper h) { run(h, Species.ORCA, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca3(GameTestHelper h) { run(h, Species.ORCA, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca4(GameTestHelper h) { run(h, Species.ORCA, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void orca5(GameTestHelper h) { run(h, Species.ORCA, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark0(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark1(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark2(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark3(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark4(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void greatwhiteshark5(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, 5); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike0(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 0); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike1(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 1); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike2(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 2); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike3(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 3); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike4(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 4); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 40, skyAccess = true) public void northernpike5(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, 5); }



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
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(MID + 0.5, TOP - 2, MID + 0.5));
		mob.automatic("day");
		String who = type.toShortString() + " " + seed;
		Vec3[] still = {Vec3.ZERO};
		int[] n = new int[5];
		Map<String, Integer> stuck = new TreeMap<>(), time = new TreeMap<>();
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > END || !mob.isAlive()) {
				return;
			}
			time.merge(mob.behaviour(), 1, Integer::sum);
			boolean pressed = mob.isInWater() && mob.horizontalCollision;
			if (!pressed || mob.position().distanceTo(still[0]) > 0.3) {
				still[0] = mob.position();
				n[0] = 0;
				return;
			}
			if (++n[0] == 60) {
				n[1]++;
				n[2] += 59;
				LabMod.LOGGER.info("SWIM {} t{} STUCK {}: {} at {}", who, tick, mob.behaviour(), mob.reason(), at(helper, mob.position()));
			}
			if (n[0] >= 60) {
				n[2]++;
				stuck.merge(mob.behaviour(), 1, Integer::sum);
			}
		});
		helper.runAfterDelay(END + 20, () -> {
			LabMod.LOGGER.info("SWIM {} SUM alive {} times {} ticks {} by {} all {}", who, mob.isAlive(), n[1], n[2], stuck, time);
			helper.succeed();
		});
	}

	private static String at(GameTestHelper helper, Vec3 pos) {
		Vec3 r = helper.relativeVec(pos);
		return String.format("%.1f %.1f %.1f", r.x, r.y, r.z);
	}
}
