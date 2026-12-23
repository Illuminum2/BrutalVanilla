package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The game's own animals in powder snow, and ours beside patches of it with a wolf coming twice. Not for main. */
public final class PowderCheckGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inCow(GameTestHelper h) { run(h, EntityTypes.COW, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inSheep(GameTestHelper h) { run(h, EntityTypes.SHEEP, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inRabbit(GameTestHelper h) { run(h, EntityTypes.RABBIT, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inFox(GameTestHelper h) { run(h, EntityTypes.FOX, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inWolf(GameTestHelper h) { run(h, EntityTypes.WOLF, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inGoat(GameTestHelper h) { run(h, EntityTypes.GOAT, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inHorse(GameTestHelper h) { run(h, EntityTypes.HORSE, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void inChicken(GameTestHelper h) { run(h, EntityTypes.CHICKEN, false); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0RedDeer(GameTestHelper h) { run(h, Species.RED_DEER, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0DomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0AlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0AlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0Reindeer(GameTestHelper h) { run(h, Species.REINDEER, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0MuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0GreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0PolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0EurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0WoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0EuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near0Moose(GameTestHelper h) { run(h, Species.MOOSE, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1RedDeer(GameTestHelper h) { run(h, Species.RED_DEER, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1DomesticSheep(GameTestHelper h) { run(h, Species.DOMESTIC_SHEEP, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1AlpineIbex(GameTestHelper h) { run(h, Species.ALPINE_IBEX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1AlpineChamois(GameTestHelper h) { run(h, Species.ALPINE_CHAMOIS, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1Reindeer(GameTestHelper h) { run(h, Species.REINDEER, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1MuskOx(GameTestHelper h) { run(h, Species.MUSK_OX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1GreyWolf(GameTestHelper h) { run(h, Species.GREY_WOLF, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1PolarBear(GameTestHelper h) { run(h, Species.POLAR_BEAR, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1EurasianLynx(GameTestHelper h) { run(h, Species.EURASIAN_LYNX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1WoollyRhinoceros(GameTestHelper h) { run(h, Species.WOOLLY_RHINOCEROS, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1EuropeanRabbit(GameTestHelper h) { run(h, Species.EUROPEAN_RABBIT, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void near1Moose(GameTestHelper h) { run(h, Species.MOOSE, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearCowGame(GameTestHelper h) { run(h, EntityTypes.COW, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearSheepGame(GameTestHelper h) { run(h, EntityTypes.SHEEP, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearRabbitGame(GameTestHelper h) { run(h, EntityTypes.RABBIT, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearFoxGame(GameTestHelper h) { run(h, EntityTypes.FOX, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearWolfGame(GameTestHelper h) { run(h, EntityTypes.WOLF, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearGoatGame(GameTestHelper h) { run(h, EntityTypes.GOAT, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearHorseGame(GameTestHelper h) { run(h, EntityTypes.HORSE, true); }
	@GameTest(structure = PAD, maxTicks = 1700, padding = 24) public void nearChickenGame(GameTestHelper h) { run(h, EntityTypes.CHICKEN, true); }

	private static void run(GameTestHelper h, EntityType<? extends Mob> type, boolean near) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean edge = x == 0 || z == 0 || x == 24 || z == 24;
				boolean snow = !edge && (near ? x % 6 < 3 && z % 6 < 3 : x >= 9 && x <= 15 && z >= 9 && z <= 15);
				for (int y = 0; y <= 6; y++) {
					h.setBlock(x, y, z, edge ? Blocks.BARRIER : y == 0 ? Blocks.STONE : y > 2 ? Blocks.AIR
							: snow ? Blocks.POWDER_SNOW : y == 2 ? Blocks.GRASS_BLOCK : Blocks.STONE);
				}
			}
		}
		Mob mob = h.spawn(type, near ? new Vec3(10.5, 3, 10.5) : new Vec3(12.5, 1.1, 12.5));
		int[] n = {0, 0, -1, 0};
		String[] first = {""};
		Vec3[] before = {null};
		Mob[] wolf = {null};
		h.onEachTick(() -> {
			int t = (int) h.getTick();
			if (t == 20 && mob instanceof Grazer g) {
				g.automatic("day");
			}
			if (near && (t == 400 || t == 1000)) {
				wolf[0] = h.spawnWithNoFreeWill(EntityTypes.WOLF, t == 400 ? new Vec3(10.5, 3, 4.5) : new Vec3(16.5, 3, 16.5));
			}
			if (near && (t == 700 || t == 1300)) {
				wolf[0].discard();
			}
			if (!mob.isAlive()) {
				return;
			}
			Vec3 at = h.relativeVec(mob.position());
			boolean in = at.y < 2.5;
			n[0] += in ? 1 : 0;
			n[1] = Math.max(n[1], mob.getTicksFrozen());
			if (in && n[3] == 0) {
				var path = mob.getNavigation().getPath();
				StringBuilder nodes = new StringBuilder();
				for (int i = 0; path != null && i < path.getNodeCount(); i++) {
					var q = h.relativePos(path.getNodePos(i));
					boolean powder = h.getLevel().getBlockState(path.getNodePos(i).below()).is(Blocks.POWDER_SNOW);
					nodes.append(i == path.getNextNodeIndex() ? " >" : " ").append(q.getX()).append(",").append(q.getZ()).append(powder ? "P" : "").append(":").append(path.getNode(i).type);
				}
				LabMod.LOGGER.info("ENTER {} w {} from {} at {} v {} straight {} done {} path {}", EntityType.getKey(type).getPath(), mob.getBbWidth(), before[0], h.relativeVec(mob.position()),
						mob.getDeltaMovement(), mob instanceof Grazer g && g.isMoving(), mob.getNavigation().isDone(), nodes);
				n[3] = t;
				first[0] = mob instanceof Grazer g ? g.behaviour() + ": " + g.reason() : "";
			}
			before[0] = at;
			if (!in && n[2] < 0 && t > 5 && mob.onGround()) {
				n[2] = t;
			}
		});
		h.runAfterDelay(1600, () -> {
			LabMod.LOGGER.info("POWDER {} {} {} ticksIn {} firstIn {} out {} frozen {} hp {} of {} alive {} atEnd {} first {}", near ? "near" : "in",
					mob instanceof Grazer ? "ours" : "game", EntityType.getKey(type).getPath(), n[0], n[3], n[2], n[1], mob.getHealth(), mob.getMaxHealth(), mob.isAlive(),
					h.relativeVec(mob.position()).y < 2.5, first[0]);
			h.succeed();
		});
	}
}
