package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A herd that draws up against a wolf that stands 12 blocks from its middle: past its warning, within its alert. */
public final class HerdStandGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;

	/** Six musk oxen in two rows close a ring round their two calves, heads outward, and stay in it. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void muskOxenCloseARingRoundTheirCalves(GameTestHelper helper) {
		floor(helper);
		List<Grazer> herd = IntStream.range(0, 6).mapToObj(i -> ox(helper, 4.5 + 4 * (i % 3), 10 + 5.0 * (i / 3))).toList();
		List<Grazer> calves = List.of(ox(helper, 14.5, 9), ox(helper, 14.5, 16));
		calves.forEach(calf -> calf.setForm("young"));
		wolf(helper);
		helper.startSequence()
				.thenWaitUntil(() -> formed(helper, herd, calves))
				.thenIdle(100)
				.thenExecute(() -> formed(helper, herd, calves))
				.thenSucceed();
	}

	private static void formed(GameTestHelper helper, List<Grazer> herd, List<Grazer> calves) {
		Vec3 middle = herd.stream().map(Grazer::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / herd.size());
		for (Grazer ox : herd) {
			Vec3 out = ox.position().subtract(middle);
			helper.assertTrue(out.horizontalDistance() > 2 && out.horizontalDistance() < 5, "off by " + out.horizontalDistance());
			double yaw = Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG - 90;
			double turned = Math.abs(Mth.wrapDegrees(yaw - ox.getYRot()));
			helper.assertTrue(turned < 80, "looks " + turned + " from outward: " + ox.behaviour() + ", "
					+ ox.reason() + ", " + ox.action());
		}
		calves.forEach(calf -> helper.assertTrue(calf.position().distanceTo(middle) < 2,
				"calf " + calf.position().distanceTo(middle) + " from the middle: " + calf.behaviour() + ", " + calf.reason()));
	}

	private static Grazer ox(GameTestHelper helper, double x, double z) {
		Grazer ox = helper.spawn(Species.MUSK_OX, new Vec3(x, FLOOR_Y + 1, z));
		ox.automatic("morning");
		return ox;
	}

	private static void wolf(GameTestHelper helper) {
		Mob wolf = helper.spawn(EntityTypes.WOLF, new Vec3(21.5, FLOOR_Y + 1, 12.5));
		wolf.setNoAi(true);
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
	}
}
