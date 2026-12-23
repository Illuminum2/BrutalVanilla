package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class PackOneGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int MID = 12, R = 44, LOW = -3, WATER = 5;

	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerhill0(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 0, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerhill2(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 2, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerhill4(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 4, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerhill6(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 6, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerlake0(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 0, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerlake2(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 2, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerlake4(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 4, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfreddeerlake6(GameTestHelper h) { run(h, Species.RED_DEER, Species.GREY_WOLF, 6, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheephill0(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 0, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheephill2(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 2, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheephill4(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 4, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheephill6(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 6, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheeplake0(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 0, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheeplake2(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 2, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheeplake4(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 4, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfdomesticsheeplake6(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, Species.GREY_WOLF, 6, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarhill0(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 0, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarhill2(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 2, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarhill4(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 4, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarhill6(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 6, false); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarlake0(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 0, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarlake2(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 2, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarlake4(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 4, true); }
	@GameTest(structure = PAD, maxTicks = 2600, padding = 64, skyAccess = true) public void greywolfwildboarlake6(GameTestHelper h) { run(h, Species.WILD_BOAR, Species.GREY_WOLF, 6, true); }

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

	private static void run(GameTestHelper helper, EntityType<Grazer> type, EntityType<Grazer> hunter, int side, boolean lake) {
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
		List<Grazer> pack = new ArrayList<>();
		for (int i = -1; i <= 1; i++) {
			int x = (int) Math.floor(MID - 14 * Math.cos(a) + 2 * i * Math.sin(a)), z = (int) Math.floor(MID - 14 * Math.sin(a) - 2 * i * Math.cos(a));
			for (int y = 1; y <= 4; y++) {
				set(helper, x, ground(x, z, side, lake) + y, z, Blocks.AIR);
			}
			Grazer each = helper.spawnWithNoFreeWill(hunter, new Vec3(x + 0.5, ground(x, z, side, lake) + 1, z + 0.5));
			each.automatic("evening");
			pack.add(each);
		}
		String who = hunter.toShortString() + ">" + type.toShortString() + (lake ? " lake " : " hill ") + side;
		Map<String, Integer> time = new TreeMap<>();
		Map<Grazer, Vec3> at = new HashMap<>();
		Map<Grazer, Integer> held = new HashMap<>();
		int[] n = new int[3];
		boolean[] dead = new boolean[9];
		List<Grazer> all = new ArrayList<>(herd);
		all.addAll(pack);
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick > 2400) {
				return;
			}
			for (int i = 0; i < all.size(); i++) {
				Grazer each = all.get(i);
				if (!each.isAlive()) {
					if (!dead[i]) {
						dead[i] = true;
						n[i < 6 ? 0 : 1]++;
						LabMod.LOGGER.info("PACK {} t{} DEAD {} by {} air {}", who, tick, each.getType().toShortString(), each.getLastDamageSource(), each.getAirSupply());
					}
					continue;
				}
				if (i >= 6) {
					time.merge(each.behaviour(), 1, Integer::sum);
				}
				boolean busy = each.behaviour().equals("hunt") || each.behaviour().equals("flee") || each.behaviour().equals("bolt");
				if (!busy || at.get(each) == null || each.position().distanceTo(at.get(each)) > 0.7) {
					at.put(each, each.position());
					held.put(each, 0);
				} else if (held.merge(each, 1, Integer::sum) == 100) {
					n[2]++;
					LabMod.LOGGER.info("PACK {} t{} STUCK {} {}: {} at {} wet {} hit {}", who, tick, each.getType().toShortString(), each.behaviour(), each.reason(),
							helper.relativeVec(each.position()), each.isInWater(), each.horizontalCollision);
				}
			}
		});
		helper.runAfterDelay(2420, () -> {
			LabMod.LOGGER.info("PACK {} SUM prey dead {} hunters dead {} stuck {} pack {}", who, n[0], n[1], n[2], time);
			helper.succeed();
		});
	}
}
