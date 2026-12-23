package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A hungry eagle and four rabbits on a wooded hillside, or the same without trees; logs its stoops. Not for main. */
public final class EagleHuntCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FROM = -20, TO = 44, MID = 12, LOW = -6, HIGH = 26;

	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods0(GameTestHelper h) { run(h, true, 0); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods1(GameTestHelper h) { run(h, true, 1); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods2(GameTestHelper h) { run(h, true, 2); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods3(GameTestHelper h) { run(h, true, 3); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods4(GameTestHelper h) { run(h, true, 4); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void woods5(GameTestHelper h) { run(h, true, 5); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open0(GameTestHelper h) { run(h, false, 0); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open1(GameTestHelper h) { run(h, false, 1); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open2(GameTestHelper h) { run(h, false, 2); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open3(GameTestHelper h) { run(h, false, 3); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open4(GameTestHelper h) { run(h, false, 4); }
	@GameTest(structure = PAD, maxTicks = 3700, padding = 56, skyAccess = true) public void open5(GameTestHelper h) { run(h, false, 5); }

	/** The top solid layer: a hillside that rises to the east, uneven, with a steep tarn in the west. */
	private static int ground(int x, int z, int seed) {
		if (tarn(x, z)) {
			return -3;
		}
		return 1 + Math.max(0, (x + 4) / 5) + (int) Math.round(1.2 * Math.sin(z * 0.35 + seed) + Math.sin(x * 0.5 + z * 0.2 + 2 * seed));
	}

	private static boolean tarn(int x, int z) {
		return Math.hypot(x + 8, z - MID) < 6;
	}

	private static void set(GameTestHelper helper, int x, int y, int z, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)), state, 18);
	}

	private static void run(GameTestHelper helper, boolean woods, int seed) {
		for (int x = FROM - 32; x <= TO + 32; x += 16) {
			for (int z = FROM - 32; z <= TO + 32; z += 16) {
				BlockPos at = helper.absolutePos(new BlockPos(x, 2, z));
				helper.getLevel().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
			}
		}
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState(),
				stone = Blocks.STONE.defaultBlockState(), log = Blocks.OAK_LOG.defaultBlockState(),
				leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int x = FROM; x <= TO; x++) {
			for (int z = FROM; z <= TO; z++) {
				int top = ground(x, z, seed);
				for (int y = LOW; y <= HIGH; y++) {
					set(helper, x, y, z, y < top ? dirt : y == top ? grass
							: tarn(x, z) && y <= 0 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
			}
		}
		for (int x = FROM + 4; woods && x < TO - 3; x += 8) {
			for (int z = FROM + 4; z < TO - 3; z += 8) {
				int tx = x + Math.floorMod(x * 3 + z + seed, 3), tz = z + Math.floorMod(z * 5 + x + seed, 3);
				if (Math.hypot(tx + 8, tz - MID) < 9) {
					continue;
				}
				int top = ground(tx, tz, seed);
				if (Math.floorMod(x / 8 * 3 + z / 8 * 5 + seed, 7) == 0) {
					crag(helper, tx, top, tz, 5 + Math.floorMod(x + z, 5), stone);
				} else {
					tree(helper, tx, top, tz, 5 + Math.floorMod(x + 2 * z + seed, 3), log, leaves);
				}
			}
		}
		Grazer eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, new Vec3(4.5, ground(4, 2, seed) + 1, 2.5));
		List<Grazer> rabbits = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			int x = 8 + 7 * i, z = 8 + 5 * (i % 3);
			rabbits.add(helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, new Vec3(x + 0.5, helper.relativePos(helper.getLevel()
					.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
							helper.absolutePos(new BlockPos(x, 0, z)))).getY(), z + 0.5)));
		}
		rabbits.forEach(r -> r.automatic("day"));
		eagle.automatic("day");
		String who = (woods ? "woods " : "open ") + seed;
		Map<String, Integer> events = new TreeMap<>();
		List<String> long_ = new ArrayList<>();
		String[] last = {"", ""};
		int[] since = {0, 0};
		Vec3[] at = {eagle.position()};
		helper.onEachTick(() -> {
			String now = eagle.behaviour() + ": " + eagle.reason().replaceAll("[0-9.]+", "#");
			if (!now.equals(last[0])) {
				events.merge(now, 1, Integer::sum);
				last[0] = now;
			}
			if (!eagle.behaviour().equals("hunt") || eagle.position().distanceTo(at[0]) > 2) {
				if (eagle.tickCount - since[0] > 100 && last[1].equals("hunt")) {
					Vec3 r = helper.relativeVec(at[0]);
					long_.add(String.format("%ds at %.1f %.1f %.1f over ground %d", (eagle.tickCount - since[0]) / 20, r.x, r.y, r.z,
							ground((int) Math.floor(r.x), (int) Math.floor(r.z), seed)));
				}
				since[0] = eagle.tickCount;
				at[0] = eagle.position();
			}
			last[1] = eagle.behaviour();
		});
		helper.runAfterDelay(3600, () -> {
			LabMod.LOGGER.info("EAGLE {} alive {} rabbits left {} needs {}", who, eagle.isAlive(),
					rabbits.stream().filter(Mob::isAlive).count(), eagle.needs());
			events.forEach((k, v) -> LabMod.LOGGER.info("EAGLE event {} | {} | {}", who, v, k));
			long_.forEach(l -> LabMod.LOGGER.info("EAGLE hangs {} {}", who, l));
			helper.succeed();
		});
	}

	/** A trunk with a crown five wide, and a bare branch under it that holds a roost. */
	private static void tree(GameTestHelper helper, int x, int top, int z, int height, BlockState log, BlockState leaves) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int y = height - 1; y <= height + 1; y++) {
					if (Math.abs(dx) + Math.abs(dz) < (y > height ? 2 : 4)) {
						set(helper, x + dx, top + y, z + dz, leaves);
					}
				}
			}
		}
		for (int y = 1; y <= height; y++) {
			set(helper, x, top + y, z, log);
		}
		set(helper, x + 1, top + height - 3, z, log);
		set(helper, x + 1, top + height - 2, z, Blocks.CARPET.purple().defaultBlockState());
	}

	/** A rock three wide and {@code height} high with a ledge on it. */
	private static void crag(GameTestHelper helper, int x, int top, int z, int height, BlockState stone) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = -2; y <= height - (dx == 1 ? 2 : 0); y++) {
					set(helper, x + dx, top + y, z + dz, stone);
				}
			}
		}
		set(helper, x, top + height + 1, z, Blocks.CARPET.gray().defaultBlockState());
	}
}
