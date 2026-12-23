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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Two of each climber for a day in a wood on a slope, a wolf comes twice to those that run from it; logs who stays where. Not for main. */
public final class ClimbersCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FROM = -20, TO = 44, MID = 12, LOW = -6, HIGH = 26;
	private static final String[] SETTINGS = {"day", "wolf", "day", "night", "morning", "wolf", "day", "evening"};
	private static final int TURN = 800;

	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void sloth0(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 0); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void sloth1(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 1); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void sloth2(GameTestHelper h) { run(h, Species.BROWN_THROATED_SLOTH, 2); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void squirrel0(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 0); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void squirrel1(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 1); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void squirrel2(GameTestHelper h) { run(h, Species.RED_SQUIRREL, 2); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void bear0(GameTestHelper h) { run(h, Species.BEAR, 0); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void bear1(GameTestHelper h) { run(h, Species.BEAR, 1); }
	@GameTest(structure = PAD, maxTicks = 6700, padding = 56, skyAccess = true) public void bear2(GameTestHelper h) { run(h, Species.BEAR, 2); }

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

	private static void run(GameTestHelper helper, EntityType<Grazer> type, int seed) {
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
				if (!tarn(x, z) && Math.floorMod(x * 5 + z * 11 + seed, 97) == 0) {
					set(helper, x, top + 1, z, Blocks.CARPET.pink().defaultBlockState());
				}
			}
		}
		for (int x = FROM + 4; x < TO - 3; x += 8) {
			for (int z = FROM + 4; z < TO - 3; z += 8) {
				int tx = x + Math.floorMod(x * 3 + z + seed, 3), tz = z + Math.floorMod(z * 5 + x + seed, 3);
				if (Math.hypot(tx + 8, tz - MID) < 9) {
					continue;
				}
				int top = ground(tx, tz, seed);
				if (Math.floorMod(x / 8 * 3 + z / 8 * 5 + seed, 7) == 0) {
					crag(helper, tx, top, tz, 5 + Math.floorMod(x + z, 5), stone);
				} else if (Math.floorMod(x / 8 + z / 8 + seed, 3) == 0) {
					big(helper, tx, top, tz, 10 + Math.floorMod(x + z + seed, 4), log, leaves);
				} else {
					tree(helper, tx, top, tz, 5 + Math.floorMod(x + 2 * z + seed, 3), log, leaves);
				}
			}
		}
		// Bars keep the birds on this ground: beyond it nothing ticks.
		BlockState bars = Blocks.IRON_BARS.defaultBlockState();
		for (int i = FROM; i <= TO; i++) {
			for (int y = LOW; y <= HIGH + 24; y++) {
				BlockState alongZ = bars.setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, true)
						.setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, true);
				BlockState alongX = bars.setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, true)
						.setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, true);
				set(helper, FROM - 1, y, i, alongZ);
				set(helper, TO + 1, y, i, alongZ);
				set(helper, i, y, FROM - 1, alongX);
				set(helper, i, y, TO + 1, alongX);
			}
		}
		List<Watch> all = new ArrayList<>();
		all.add(new Watch(helper, type, seed, new Vec3(MID + 0.5, ground(MID, MID, seed) + 1, MID + 0.5)));
		all.add(new Watch(helper, type, seed, new Vec3(4.5, ground(4, 2, seed) + 1, 2.5)));
		Mob[] wolf = {null};
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			int turn = (int) Math.min(SETTINGS.length - 1, Math.max(0, tick - 10) / TURN);
			if (tick % TURN == 10 && tick / TURN < SETTINGS.length) {
				String setting = SETTINGS[(int) (tick / TURN)];
				if (setting.equals("wolf") && type != Species.BROWN_THROATED_SLOTH) {
					wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(MID + 0.5, ground(MID, 20, seed) + 1, 20.5));
				} else {
					all.forEach(w -> w.mob.automatic(setting.equals("wolf") ? "day" : setting));
				}
			}
			if (wolf[0] != null && wolf[0].isAlive()) {
				if (tick % TURN == 600) {
					wolf[0].discard();
				} else if (tick % 10 == 0 && all.get(1).mob.isAlive()) {
					wolf[0].getNavigation().moveTo(all.get(1).mob, 1);
				}
			}
			all.forEach(w -> w.tick(tick < 10 ? "start" : SETTINGS[turn]));
		});
		helper.runAfterDelay(SETTINGS.length * TURN + 20, () -> {
			for (int i = 0; i < all.size(); i++) {
				Watch w = all.get(i);
				String who = w.mob.name() + " " + seed + i;
				w.close();
				LabMod.LOGGER.info("CLIMBER {} alive {} health {}/{} minair {} at {} blocks {}", who, w.mob.isAlive(), w.mob.getHealth(),
						w.mob.getMaxHealth(), w.air, w.at(w.mob.position()), w.inBlock);
				w.time.forEach((k, v) -> LabMod.LOGGER.info("CLIMBER time {} {} {}s", who, k, v / 20));
				w.stuck.forEach(s -> LabMod.LOGGER.info("CLIMBER still {} {}", who, s));
			}
			helper.succeed();
		});
	}

	/** A trunk two blocks thick with a crown nine wide, and branches under it on four sides at different heights. */
	private static void big(GameTestHelper helper, int x, int top, int z, int height, BlockState log, BlockState leaves) {
		for (int dx = -4; dx <= 5; dx++) {
			for (int dz = -4; dz <= 5; dz++) {
				for (int y = height - 2; y <= height + 2; y++) {
					if (Math.hypot(dx - 0.5, dz - 0.5) < 4.8 - Math.abs(y - height + 1)) {
						set(helper, x + dx, top + y, z + dz, leaves);
					}
				}
			}
		}
		for (int y = -2; y <= height; y++) {
			for (int i = 0; i < 4; i++) {
				set(helper, x + i % 2, top + y, z + i / 2, log);
			}
		}
		int[][] branches = {{2, 0, 4}, {-1, 1, 5}, {0, 2, 6}, {1, -1, 7}};
		for (int[] b : branches) {
			set(helper, x + b[0], top + b[2], z + b[1], log);
			set(helper, x + b[0], top + b[2] + 1, z + b[1], leaves);
		}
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

	private static final class Watch {
		final GameTestHelper helper;
		final Grazer mob;
		final int seed;
		final Map<String, Integer> time = new TreeMap<>(), why = new TreeMap<>();
		final List<String> stuck = new ArrayList<>();
		int air = Integer.MAX_VALUE, inBlock, since;
		private String doing = "";
		private Vec3 from = Vec3.ZERO;
		private float health;

		Watch(GameTestHelper helper, EntityType<Grazer> type, int seed, Vec3 at) {
			this.seed = seed;
			this.helper = helper;
			mob = helper.spawnWithNoFreeWill(type, at);
			health = mob.getHealth();
		}

		String at(Vec3 pos) {
			Vec3 r = helper.relativeVec(pos);
			return String.format("%.1f %.1f %.1f (%.1f up)", r.x, r.y, r.z,
					r.y - 1 - ground((int) Math.floor(r.x), (int) Math.floor(r.z), seed));
		}

		void tick(String setting) {
			if (!mob.isAlive()) {
				return;
			}
			air = Math.min(air, mob.getAirSupply());
			if (mob.isInWall()) {
				inBlock++;
			}
			time.merge(setting + (mob.isInWater() ? " water " : mob.onGround() ? " ground " : " air ") + mob.behaviour(), 1, Integer::sum);
			if (mob.getHealth() < health) {
				stuck.add(setting + " HURT " + health + " to " + mob.getHealth() + " by " + (mob.getLastDamageSource() == null ? "?"
						: mob.getLastDamageSource().getMsgId()) + " at " + at(mob.position()) + " " + mob.behaviour() + ": " + mob.reason());
			}
			health = mob.getHealth();
			String now = mob.behaviour();
			if (!now.equals(doing) || mob.action() != null || mob.position().distanceTo(from) > 1.5) {
				close();
				doing = now;
				from = mob.position();
				since = mob.tickCount;
				why.clear();
			}
			why.merge(setting + ": " + mob.reason().replaceAll("[0-9.]+", "#"), 1, Integer::sum);
		}

		void close() {
			if (mob.tickCount - since > 200) {
				stuck.add("STILL " + (mob.tickCount - since) / 20 + "s " + doing + " at " + at(from)
						+ (mob.isInWater() ? " in water" : mob.onGround() ? " on ground" : " in air") + ": " + why + " needs " + mob.needs());
			}
		}
	}
}
