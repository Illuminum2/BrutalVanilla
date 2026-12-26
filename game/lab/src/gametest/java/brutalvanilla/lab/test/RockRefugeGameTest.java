package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts of a wolf pack beside a rock face with ledges one block wide, each two blocks above the last, which a wolf
 * does not get up and an animal of the cliffs does. Each prints a line of figures ({@code Rock: ...}).
 */
public final class RockRefugeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	private static final int HALF = 34, SHELL = 3;
	private static final int LONGEST = 90 * SECOND;
	/** Where the rock begins east of the prey, its ledges, their height over each other, and the top of its face. */
	private static final int FOOT = 9, LEDGES = 5, STEP = 2, TOP = 20;
	/** Every so many blocks a gully two wide parts the ledges. */
	private static final int BUTTRESS = 11, GULLY = 2;

	private static final IntBinaryOperator ROCK = (x, z) -> x < FOOT ? 0
			: x >= FOOT + LEDGES ? TOP : Math.floorMod(z + BUTTRESS / 2, BUTTRESS) < GULLY ? 0 : STEP * (x - FOOT + 1);

	@GameTest(structure = PAD, maxTicks = LONGEST + SECOND, padding = 40, skyAccess = true)
	public void anIbexFleesFromWolvesOntoTheRock(GameTestHelper helper) {
		hunt(helper, Species.ALPINE_IBEX);
	}

	@GameTest(structure = PAD, maxTicks = LONGEST + SECOND, padding = 40, skyAccess = true)
	public void aChamoisFleesFromWolvesOntoTheRock(GameTestHelper helper) {
		hunt(helper, Species.ALPINE_CHAMOIS);
	}

	private static void hunt(GameTestHelper helper, EntityType<Grazer> hunted) {
		Walls.open(helper);
		Vec3 middle = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		build(helper, middle);
		Grazer prey = spawn(helper, middle, hunted, 0, 0);
		prey.automatic("morning");
		List<Grazer> pack = IntStream.range(0, 3).mapToObj(i -> spawn(helper, middle, Species.GREY_WOLF, -13, 2 * i - 2)).toList();
		pack.forEach(wolf -> {
			wolf.automatic("day");
			wolf.drives(0.95, 0, false);
		});
		int[] ticks = new int[5];
		boolean[] hunts = {false, false};
		double[] rose = {0};
		var why = new TreeMap<String, Integer>();
		helper.onEachTick(() -> {
			if (hunts[1]) {
				return;
			}
			double up = prey.getY() - middle.y - 1;
			boolean hunting = pack.stream().anyMatch(wolf -> wolf.behaviour().equals("hunt"));
			hunts[0] |= hunting;
			ticks[0]++;
			rose[0] = Math.max(rose[0], up);
			if (up >= 2 * STEP - 0.5) {
				Vec3 to = pack.stream().map(Grazer::position).min(Comparator.comparingDouble(prey.position()::distanceTo))
						.orElseThrow().subtract(prey.position()).multiply(1, 0, 1).normalize();
				ticks[1]++;
				ticks[2] += Math.hypot(prey.getX() - prey.xo, prey.getZ() - prey.zo) < 0.02 ? 1 : 0;
				double yaw = Math.toRadians(prey.yBodyRot);
				ticks[3] += -Math.sin(yaw) * to.x + Math.cos(yaw) * to.z > 0.5 ? 1 : 0;
			}
			why.merge(prey.behaviour() + ": " + prey.reason().replaceAll("[0-9.]+", "#"), 1, Integer::sum);
			hunts[1] = prey.isDeadOrDying() || hunts[0] && !hunting && ticks[0] > 20 * SECOND || ticks[0] > LONGEST - SECOND;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hunts[1], "hunts on");
			System.out.printf("Rock: %s caught=%d hunted=%b ticks=%d up=%.1f onrock=%d still=%d facing=%d wolves=%s why=%s%n", prey.name(),
					prey.isDeadOrDying() ? 1 : 0, hunts[0], ticks[0], rose[0], ticks[1], ticks[2], ticks[3],
					pack.stream().map(Grazer::reason).toList(), why);
			helper.assertTrue(hunts[0], "never hunted");
			helper.assertTrue(prey.isAlive() && ticks[1] > 0, "not safe on the rock: " + why);
		});
	}

	private static void build(GameTestHelper helper, Vec3 middle) {
		var level = helper.getLevel();
		for (int x = -HALF; x <= HALF; x++) {
			for (int z = -HALF; z <= HALF; z++) {
				int top = ROCK.applyAsInt(x, z);
				for (int y = x >= FOOT ? 1 - SHELL : top - SHELL; y <= top; y++) {
					level.setBlock(BlockPos.containing(middle.add(x, y - 1, z)),
							(top == 0 && y == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static Grazer spawn(GameTestHelper helper, Vec3 middle, EntityType<Grazer> type, double x, double z) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
		CombatStats.apply(mob);
		mob.snapTo(middle.x + x, middle.y + 1, middle.z + z, helper.getLevel().getRandom().nextFloat() * 360, 0);
		return mob;
	}
}
