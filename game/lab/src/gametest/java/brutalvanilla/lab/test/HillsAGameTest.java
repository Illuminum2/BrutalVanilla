package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class HillsAGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int MID = 12, R = 44, LOW = -3, WATER = 5;

	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill0(GameTestHelper h) { run(h, Species.RED_DEER, 0, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill1(GameTestHelper h) { run(h, Species.RED_DEER, 1, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill2(GameTestHelper h) { run(h, Species.RED_DEER, 2, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill3(GameTestHelper h) { run(h, Species.RED_DEER, 3, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill4(GameTestHelper h) { run(h, Species.RED_DEER, 4, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill5(GameTestHelper h) { run(h, Species.RED_DEER, 5, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill6(GameTestHelper h) { run(h, Species.RED_DEER, 6, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerhill7(GameTestHelper h) { run(h, Species.RED_DEER, 7, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake0(GameTestHelper h) { run(h, Species.RED_DEER, 0, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake1(GameTestHelper h) { run(h, Species.RED_DEER, 1, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake2(GameTestHelper h) { run(h, Species.RED_DEER, 2, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake3(GameTestHelper h) { run(h, Species.RED_DEER, 3, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake4(GameTestHelper h) { run(h, Species.RED_DEER, 4, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake5(GameTestHelper h) { run(h, Species.RED_DEER, 5, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake6(GameTestHelper h) { run(h, Species.RED_DEER, 6, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void reddeerlake7(GameTestHelper h) { run(h, Species.RED_DEER, 7, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill0(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 0, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill1(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 1, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill2(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 2, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill3(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 3, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill4(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 4, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill5(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 5, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill6(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 6, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebrahill7(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 7, false); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake0(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 0, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake1(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 1, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake2(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 2, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake3(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 3, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake4(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 4, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake5(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 5, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake6(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 6, true); }
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true) public void plainszebralake7(GameTestHelper h) { run(h, Species.PLAINS_ZEBRA, 7, true); }

	private static double lake(int x, int z, int side) {
		double a = side * Math.PI / 4;
		return Math.hypot(x - MID - 17 * Math.cos(a), z - MID - 17 * Math.sin(a)) - 7;
	}

	private static int ground(int x, int z, int side, boolean lake) {
		double hills = 7 + 2.6 * Math.sin(x * 0.21 + side) + 2.2 * Math.sin(z * 0.19 + 2 * side);
		double d = lake ? lake(x, z, side) : 99;
		return d < 0 ? Math.max(LOW + 1, WATER - 1 - (int) (-d)) : (int) Math.max(WATER, d < 6 ? WATER + (hills - WATER) * d / 6 : hills);
	}

	private static void set(GameTestHelper h, int x, int y, int z, Block block) {
		h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState(), 18);
	}

	private static void run(GameTestHelper helper, EntityType<Grazer> type, int side, boolean lake) {
		for (int x = MID - R; x <= MID + R; x++) {
			for (int z = MID - R; z <= MID + R; z++) {
				int top = ground(x, z, side, lake);
				boolean wet = lake && lake(x, z, side) < 0;
				for (int y = LOW; y <= 16; y++) {
					set(helper, x, y, z, y <= top ? y == top && !wet ? Blocks.GRASS_BLOCK : Blocks.DIRT : wet && y <= WATER ? Blocks.WATER : Blocks.AIR);
				}
				if (!wet && Math.hypot(x - MID, z - MID) > 5 && Math.floorMod(x * 7 + z * 13 + side, 41) == 0) {
					for (int y = 1; y <= 4; y++) {
						set(helper, x, top + y, z, Blocks.OAK_LOG);
					}
				}
			}
		}
		for (int x = MID - R; x <= MID + R + 15; x += 16) {
			for (int z = MID - R; z <= MID + R + 15; z += 16) {
				BlockPos at = helper.absolutePos(new BlockPos(x, 2, z));
				helper.getLevel().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
			}
		}
		double a = side * Math.PI / 4;
		List<Grazer> herd = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			int x = MID - 2 + 2 * (i % 3), z = MID - 1 + 2 * (i / 3);
			Grazer each = helper.spawnWithNoFreeWill(type, new Vec3(x + 0.5, ground(x, z, side, lake) + 1, z + 0.5));
			each.automatic("morning");
			herd.add(each);
		}
		int wx = (int) Math.floor(MID - 8 * Math.cos(a)), wz = (int) Math.floor(MID - 8 * Math.sin(a));
		for (int y = 1; y <= 4; y++) {
			set(helper, wx, ground(wx, wz, side, lake) + y, wz, Blocks.AIR);
		}
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(wx + 0.5, ground(wx, wz, side, lake) + 1, wz + 0.5));
		String who = type.toShortString() + (lake ? " lake " : " hill ") + side;
		Map<Grazer, Integer> off = new HashMap<>();
		Map<Grazer, Vec3> from = new HashMap<>();
		long[] first = {-1};
		helper.onEachTick(() -> {
			for (Grazer each : herd) {
				if (each.behaviour().equals("flee") || each.behaviour().equals("bolt")) {
					if (first[0] < 0) {
						first[0] = helper.getTick();
					}
					from.putIfAbsent(each, each.position());
					if (each.getNavigation().getTargetPos() != null && !each.getNavigation().isDone() && !off.containsKey(each)) {
						Vec3 middle = herd.stream().map(Grazer::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / herd.size());
						Vec3 way = middle.subtract(wolf.position()).horizontal().normalize();
						Vec3 to = Vec3.atBottomCenterOf(each.getNavigation().getTargetPos()).subtract(each.position()).horizontal();
						off.put(each, (int) Math.round(Math.toDegrees(Math.acos(Math.clamp(to.normalize().dot(way), -1, 1)))));
					}
				}
			}
			if (first[0] >= 0 && helper.getTick() == first[0] + 160 || helper.getTick() == 390) {
				Vec3 middle = herd.stream().map(Grazer::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / herd.size());
				double wide = herd.stream().mapToDouble(o -> o.position().distanceTo(middle)).max().orElse(0);
				double near = herd.stream().mapToDouble(o -> o.distanceTo(wolf)).min().orElse(0);
				LabMod.LOGGER.info("HERDRUN {} fled {} off {} wide {} near {} wet {}", who, from.size(), off.values().stream().sorted().toList(),
						Math.round(wide), Math.round(near), herd.stream().filter(Grazer::isInWater).count());
				helper.succeed();
			}
		});
	}
}
