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

public final class LongTwoGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int TOP = 3, FROM = -14, TO = 38, MID = 12;
	private static final int END = 9600;

	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonhippopotamusday0(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonhippopotamusday1(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonhippopotamusevening0(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonhippopotamusevening1(GameTestHelper h) { run(h, Species.COMMON_HIPPOPOTAMUS, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonostrichday0(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonostrichday1(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonostrichevening0(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void commonostrichevening1(GameTestHelper h) { run(h, Species.COMMON_OSTRICH, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticcatday0(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticcatday1(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticcatevening0(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticcatevening1(GameTestHelper h) { run(h, Species.DOMESTIC_CAT, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticsheepday0(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticsheepday1(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticsheepevening0(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void domesticsheepevening1(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void donkeyday0(GameTestHelper h) { run(h, Species.DONKEY, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void donkeyday1(GameTestHelper h) { run(h, Species.DONKEY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void donkeyevening0(GameTestHelper h) { run(h, Species.DONKEY, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void donkeyevening1(GameTestHelper h) { run(h, Species.DONKEY, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void dromedaryday0(GameTestHelper h) { run(h, Species.DROMEDARY, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void dromedaryday1(GameTestHelper h) { run(h, Species.DROMEDARY, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void dromedaryevening0(GameTestHelper h) { run(h, Species.DROMEDARY, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void dromedaryevening1(GameTestHelper h) { run(h, Species.DROMEDARY, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianbeaverday0(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianbeaverday1(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianbeaverevening0(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianbeaverevening1(GameTestHelper h) { run(h, Species.EURASIAN_BEAVER, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianlynxday0(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianlynxday1(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianlynxevening0(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void eurasianlynxevening1(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void europeanrabbitday0(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void europeanrabbitday1(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void europeanrabbitevening0(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void europeanrabbitevening1(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void fennecfoxday0(GameTestHelper h) { run(h, Species.FENNEC_FOX, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void fennecfoxday1(GameTestHelper h) { run(h, Species.FENNEC_FOX, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void fennecfoxevening0(GameTestHelper h) { run(h, Species.FENNEC_FOX, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void fennecfoxevening1(GameTestHelper h) { run(h, Species.FENNEC_FOX, 1, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void goblinday0(GameTestHelper h) { run(h, Species.GOBLIN, 0, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void goblinday1(GameTestHelper h) { run(h, Species.GOBLIN, 1, "day"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void goblinevening0(GameTestHelper h) { run(h, Species.GOBLIN, 0, "evening"); }
	@GameTest(structure = PAD, maxTicks = 9800, padding = 40, skyAccess = true) public void goblinevening1(GameTestHelper h) { run(h, Species.GOBLIN, 1, "evening"); }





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
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(MID + 0.5, TOP + 5, MID + 17.5));
		mob.automatic(setting);
		String who = type.toShortString() + " " + (setting.equals("day") ? seed : 10 + seed);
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
			if (++n[0] == 200) {
				n[1]++;
				n[2] += 199;
				LabMod.LOGGER.info("SWIM {} t{} STUCK {}: {} at {} wet {} hit {}", who, tick, mob.behaviour(), mob.reason(), at(helper, mob.position()),
						mob.isInWater(), mob.horizontalCollision);
			}
			n[2] += n[0] >= 200 ? 1 : 0;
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
