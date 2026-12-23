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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ShoreCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final String[] SETTINGS = {"day", "idle", "tired", "evening", "night", "dusk", "wolf", "morning"};
	private static final int TURN = 1000;

	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void crocodile0(GameTestHelper h) { run(h, Species.CROCODILE, Blocks.WOOL.lightBlue(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void crocodile1(GameTestHelper h) { run(h, Species.CROCODILE, Blocks.WOOL.lightBlue(), true, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void otter0(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, Blocks.WOOL.lightBlue(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void otter1(GameTestHelper h) { run(h, Species.EURASIAN_OTTER, Blocks.WOOL.lightBlue(), true, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void shark0(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Blocks.WOOL.lightBlue(), false, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void shark1(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Blocks.WOOL.lightBlue(), false, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void turtle0(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, Blocks.WOOL.lime(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void turtle1(GameTestHelper h) { run(h, Species.GREEN_SEA_TURTLE, Blocks.WOOL.lime(), true, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void seal0(GameTestHelper h) { run(h, Species.GREY_SEAL, Blocks.WOOL.lightBlue(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void seal1(GameTestHelper h) { run(h, Species.GREY_SEAL, Blocks.WOOL.lightBlue(), true, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void pike0(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Blocks.WOOL.lightBlue(), false, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void pike1(GameTestHelper h) { run(h, Species.NORTHERN_PIKE, Blocks.WOOL.lightBlue(), false, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void orca0(GameTestHelper h) { run(h, Species.ORCA, Blocks.WOOL.lightBlue(), false, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void shark21(GameTestHelper h) { run(h, Species.GREAT_WHITE_SHARK, Blocks.WOOL.lightBlue(), false, 2); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void orca1(GameTestHelper h) { run(h, Species.ORCA, Blocks.WOOL.lightBlue(), false, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void platypus0(GameTestHelper h) { run(h, Species.PLATYPUS, Blocks.WOOL.black(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void platypus1(GameTestHelper h) { run(h, Species.PLATYPUS, Blocks.WOOL.black(), true, 1); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void walrus0(GameTestHelper h) { run(h, Species.WALRUS, Blocks.WOOL.magenta(), true, 0); }
	@GameTest(structure = PAD, maxTicks = 9000, padding = 40, skyAccess = true) public void walrus1(GameTestHelper h) { run(h, Species.WALRUS, Blocks.WOOL.magenta(), true, 1); }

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

	private static void run(GameTestHelper helper, EntityType<Grazer> type, Block food, boolean lands, int seed) {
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
					set(helper, x, top, z, food);
				}
			}
		}
		for (int x = FROM - 8; x <= TO + 8; x += 8) {
			for (int z = FROM - 8; z <= TO + 8; z += 8) {
				BlockPos at = helper.absolutePos(new BlockPos(x, 2, z));
				helper.getLevel().setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
			}
		}
		List<Watch> all = new ArrayList<>();
		all.add(new Watch(helper, type, new Vec3(MID + 0.5, TOP - 2, MID + 0.5)));
		all.add(new Watch(helper, type, lands ? new Vec3(MID + 0.5, TOP + 3, 32.5) : new Vec3(MID + 3.5, TOP - 2, MID + 5.5)));
		Mob[] wolf = {null};
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick % TURN == 10 && tick / TURN < 8) {
				String setting = SETTINGS[(int) (tick / TURN)];
				if (setting.equals("wolf")) {
					wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(MID + 0.5, TOP + 2, 31.5));
				} else {
					all.forEach(w -> w.mob.automatic(setting));
				}
			}
			if (wolf[0] != null && wolf[0].isAlive()) {
				if (tick % TURN == 500) {
					wolf[0].discard();
				} else if (tick % 10 == 0 && all.get(1).mob.isAlive()) {
					wolf[0].getNavigation().moveTo(all.get(1).mob, 1);
				}
			}
			all.forEach(w -> w.tick(tick < 10 ? "start" : SETTINGS[(int) Math.min(7, (tick - 10) / TURN)]));
		});
		helper.runAfterDelay(8 * TURN + 20, () -> {
			for (int i = 0; i < 2; i++) {
				Watch w = all.get(i);
				String who = seed + "" + i;
				w.close();
				LabMod.LOGGER.info("SHORE {} seed {} no {} alive {} health {}/{} minair {} at {}", w.mob.name(), seed, i, w.mob.isAlive(),
						w.mob.getHealth(), w.mob.getMaxHealth(), w.air, w.at(w.mob.position()));
				w.time.forEach((k, v) -> LabMod.LOGGER.info("SHORE time {} {} {} {}s", w.mob.name(), who, k, v / 20));
				w.stuck.forEach(s -> LabMod.LOGGER.info("SHORE still {} {} {}", w.mob.name(), who, s));
			}
			helper.succeed();
		});
	}

	private static final class Watch {
		final GameTestHelper helper;
		final Grazer mob;
		final Map<String, Integer> time = new TreeMap<>();
		final List<String> stuck = new ArrayList<>();
		int air = Integer.MAX_VALUE;
		private String doing = "";
		private final Map<String, Integer> why = new TreeMap<>();
		private Vec3 from = Vec3.ZERO;
		private int since;
		private float health;

		Watch(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
			this.helper = helper;
			mob = helper.spawnWithNoFreeWill(type, at);
			health = mob.getHealth();
		}

		String at(Vec3 pos) {
			Vec3 r = helper.relativeVec(pos);
			return String.format("%.1f %.1f %.1f", r.x, r.y, r.z);
		}

		void tick(String setting) {
			if (!mob.isAlive()) {
				return;
			}
			air = Math.min(air, mob.getAirSupply());
			time.merge(setting + (mob.isInWater() ? " water " : " land ") + mob.behaviour(), 1, Integer::sum);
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
			why.merge(mob.reason().replaceAll("[0-9.]+", "#") + " v" + (int) (mob.getDeltaMovement().horizontalDistance() * 200) / 10.0, 1, Integer::sum);
		}

		void close() {
			if (mob.tickCount - since > 300) {
				stuck.add("STILL " + (mob.tickCount - since) / 20 + "s " + doing + " at " + at(from) + (mob.isInWater() ? " in water" : " on land") + ": "
						+ why + " needs " + mob.needs());
			}
		}
	}
}
