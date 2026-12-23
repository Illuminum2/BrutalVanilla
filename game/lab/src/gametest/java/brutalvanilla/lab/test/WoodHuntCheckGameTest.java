package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Hungry ground hunters and their prey on a wooded hillside, or the same without trees. Not for main. */
public final class WoodHuntCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FROM = -20, TO = 44, MID = 12, LOW = -6, HIGH = 26;

	private static final Map<EntityType<Grazer>, double[]> STATS = Map.ofEntries(
			Map.entry(Species.LION, new double[] {32, 10}),
			Map.entry(Species.TIGER, new double[] {32, 10}),
			Map.entry(Species.EURASIAN_LYNX, new double[] {18, 6}),
			Map.entry(Species.OCELOT, new double[] {12, 4}),
			Map.entry(Species.GREY_WOLF, new double[] {20, 5}),
			Map.entry(Species.SPOTTED_HYENA, new double[] {22, 6}),
			Map.entry(Species.BEAR, new double[] {30, 8}),
			Map.entry(Species.GOBLIN, new double[] {14, 4}),
			Map.entry(Species.PLAINS_ZEBRA, new double[] {25, 4}),
			Map.entry(Species.DOMESTIC_SHEEP, new double[] {10, 2}),
			Map.entry(Species.ALPINE_CHAMOIS, new double[] {12, 3}),
			Map.entry(Species.EUROPEAN_RABBIT, new double[] {3, 1}),
			Map.entry(Species.RED_DEER, new double[] {18, 4}),
			Map.entry(Species.ALPINE_MARMOT, new double[] {5, 1}));

	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0Lion(GameTestHelper h) { run(h, true, 0, Species.LION, 1, Species.PLAINS_ZEBRA, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0Tiger(GameTestHelper h) { run(h, true, 0, Species.TIGER, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0EurasianLynx(GameTestHelper h) { run(h, true, 0, Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0Ocelot(GameTestHelper h) { run(h, true, 0, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0GreyWolf(GameTestHelper h) { run(h, true, 0, Species.GREY_WOLF, 3, Species.RED_DEER, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0SpottedHyena(GameTestHelper h) { run(h, true, 0, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0Bear(GameTestHelper h) { run(h, true, 0, Species.BEAR, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods0Goblin(GameTestHelper h) { run(h, true, 0, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1Lion(GameTestHelper h) { run(h, true, 1, Species.LION, 1, Species.PLAINS_ZEBRA, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1Tiger(GameTestHelper h) { run(h, true, 1, Species.TIGER, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1EurasianLynx(GameTestHelper h) { run(h, true, 1, Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1Ocelot(GameTestHelper h) { run(h, true, 1, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1GreyWolf(GameTestHelper h) { run(h, true, 1, Species.GREY_WOLF, 3, Species.RED_DEER, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1SpottedHyena(GameTestHelper h) { run(h, true, 1, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1Bear(GameTestHelper h) { run(h, true, 1, Species.BEAR, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods1Goblin(GameTestHelper h) { run(h, true, 1, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2Lion(GameTestHelper h) { run(h, true, 2, Species.LION, 1, Species.PLAINS_ZEBRA, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2Tiger(GameTestHelper h) { run(h, true, 2, Species.TIGER, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2EurasianLynx(GameTestHelper h) { run(h, true, 2, Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2Ocelot(GameTestHelper h) { run(h, true, 2, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2GreyWolf(GameTestHelper h) { run(h, true, 2, Species.GREY_WOLF, 3, Species.RED_DEER, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2SpottedHyena(GameTestHelper h) { run(h, true, 2, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2Bear(GameTestHelper h) { run(h, true, 2, Species.BEAR, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void woods2Goblin(GameTestHelper h) { run(h, true, 2, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0Lion(GameTestHelper h) { run(h, false, 0, Species.LION, 1, Species.PLAINS_ZEBRA, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0Tiger(GameTestHelper h) { run(h, false, 0, Species.TIGER, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0EurasianLynx(GameTestHelper h) { run(h, false, 0, Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0Ocelot(GameTestHelper h) { run(h, false, 0, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0GreyWolf(GameTestHelper h) { run(h, false, 0, Species.GREY_WOLF, 3, Species.RED_DEER, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0SpottedHyena(GameTestHelper h) { run(h, false, 0, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0Bear(GameTestHelper h) { run(h, false, 0, Species.BEAR, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open0Goblin(GameTestHelper h) { run(h, false, 0, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1Lion(GameTestHelper h) { run(h, false, 1, Species.LION, 1, Species.PLAINS_ZEBRA, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1Tiger(GameTestHelper h) { run(h, false, 1, Species.TIGER, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1EurasianLynx(GameTestHelper h) { run(h, false, 1, Species.EURASIAN_LYNX, 1, Species.ALPINE_CHAMOIS, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1Ocelot(GameTestHelper h) { run(h, false, 1, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1GreyWolf(GameTestHelper h) { run(h, false, 1, Species.GREY_WOLF, 3, Species.RED_DEER, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1SpottedHyena(GameTestHelper h) { run(h, false, 1, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 4, "evening"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1Bear(GameTestHelper h) { run(h, false, 1, Species.BEAR, 1, Species.DOMESTIC_SHEEP, 4, "day"); }
	@GameTest(structure = PAD, maxTicks = 5000, padding = 56, skyAccess = true) public void open1Goblin(GameTestHelper h) { run(h, false, 1, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 4, "day"); }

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

	private static void run(GameTestHelper helper, boolean woods, int seed, EntityType<Grazer> kind, int pack, EntityType<Grazer> game, int herd, String setting) {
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
				boolean edge = x == FROM || z == FROM || x == TO || z == TO;
				for (int y = LOW; y <= HIGH; y++) {
					set(helper, x, y, z, edge ? Blocks.BARRIER.defaultBlockState() : y < top ? dirt : y == top ? grass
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
		List<Grazer> hunters = new ArrayList<>(), prey = new ArrayList<>();
		for (int i = 0; i < pack; i++) {
			hunters.add(put(helper, kind, 10, 6 + 3 * i));
		}
		for (int i = 0; i < herd; i++) {
			prey.add(put(helper, game, 20 + 5 * (i % 3), 6 + 6 * (i % 4)));
		}
		prey.forEach(r -> r.automatic("day"));
		hunters.forEach(h -> h.automatic(setting));
		String who = kind.toShortString() + " " + (woods ? "woods " : "open ") + seed;
		Map<String, Integer> events = new TreeMap<>(), doing = new TreeMap<>();
		List<String> still = new ArrayList<>();
		String[] last = new String[pack];
		int[] since = new int[pack], up = new int[pack];
		Vec3[] at = new Vec3[pack];
		int[] eaten = {0}, dead = {0};
		helper.onEachTick(() -> {
			prey.stream().filter(p -> p.isAlive() && helper.getTick() % 600 == 0).forEach(p -> p.drives(0.8, 0, false));
			for (int i = 0; i < pack; i++) {
				Grazer h = hunters.get(i);
				if (!h.isAlive()) {
					continue;
				}
				String now = h.behaviour() + ": " + h.reason().replaceAll("[0-9.]+", "#");
				doing.merge(h.behaviour(), 1, Integer::sum);
				boolean chance = h.behaviour().equals("hunt") || h.behaviour().equals("eat_kill") || h.behaviour().equals("carry") || h.behaviour().equals("follow_pack");
				if (!now.equals(last[i])) {
					events.merge(now, 1, Integer::sum);
				}
				boolean waits = h.getTarget() instanceof AnimatedMob t && t.headUp() && now.contains("in reach") && !now.contains("prey in reach");
				if (!chance || !now.equals(last[i]) || h.action() != null || waits || at[i] == null || h.position().distanceTo(at[i]) > 0.7) {
					if (at[i] != null && h.tickCount - since[i] > 160) {
						Vec3 r = helper.relativeVec(at[i]);
						still.add(String.format("%ds at %.1f %.1f %.1f ground %d doing %s target %s navdone %s hit %s", (h.tickCount - since[i]) / 20, r.x, r.y, r.z,
								ground((int) Math.floor(r.x), (int) Math.floor(r.z), seed), last[i],
								h.getTarget() == null ? "none" : helper.relativeVec(h.getTarget().position()), h.getNavigation().isDone(), h.horizontalCollision));
					}
					since[i] = h.tickCount;
					at[i] = h.position();
				}
				last[i] = now;
			}
		});
		helper.runAfterDelay(4800, () -> {
			LabMod.LOGGER.info("WOOD {} alive {}/{} prey left {}/{} hunger {}", who, hunters.stream().filter(Mob::isAlive).count(), pack,
					prey.stream().filter(Mob::isAlive).count(), herd, hunters.stream().map(h -> String.format("%.2f", h.needs().hunger())).toList());
			prey.stream().filter(p -> !p.isAlive()).forEach(p -> LabMod.LOGGER.info("WOOD death {} by {} at {}", who,
					p.getLastDamageSource() == null ? "?" : p.getLastDamageSource().getMsgId(), helper.relativeVec(p.position())));
			LabMod.LOGGER.info("WOOD doing {} {}", who, doing);
			events.forEach((k, v) -> LabMod.LOGGER.info("WOOD event {} | {} | {}", who, v, k));
			still.forEach(l -> LabMod.LOGGER.info("WOOD still {} {}", who, l));
			helper.succeed();
		});
	}

	private static Grazer put(GameTestHelper helper, EntityType<Grazer> type, int x, int z) {
		int y = helper.relativePos(helper.getLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				helper.absolutePos(new BlockPos(x, 0, z)))).getY();
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x + 0.5, y, z + 0.5));
		double[] stats = STATS.get(type);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats[0]);
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats[1]);
		mob.setHealth(mob.getMaxHealth());
		return mob;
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
