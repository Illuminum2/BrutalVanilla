package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A big bird where it has no room to fly: it comes down, stays on its feet and walks out before it flies again
 * ({@code HemmedIn}, {@code ComingDown}).
 */
public final class TightPlaceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, FLOOR_Y = 1, SIZE = 25;
	/** Blocks of air between floor and roof. */
	private static final int HIGH = 8;
	/** Seconds it is watched, and the longest it may be on the wing at one go: it circles 10 s, then looks for a place. */
	private static final int WATCHED = 90, ALOFT = 25;

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleInACaveComesDownFromTheMiddle(GameTestHelper helper) {
		comesDown(helper, new Vec3(12.5, FLOOR_Y + 1, 12.5), new Vec3(6.5, FLOOR_Y + 1, 6.5));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleInACaveComesDownFromACorner(GameTestHelper helper) {
		comesDown(helper, new Vec3(4.5, FLOOR_Y + 1, 4.5), new Vec3(18.5, FLOOR_Y + 1, 18.5));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleInACaveComesDownFromItsSide(GameTestHelper helper) {
		comesDown(helper, new Vec3(20.5, FLOOR_Y + 1, 12.5), new Vec3(12.5, FLOOR_Y + 1, 12.5));
	}

	/** In a closed cave with a threat that stands still: it is on the wing for short flights only. */
	private static void comesDown(GameTestHelper helper, Vec3 at, Vec3 threat) {
		Walls.open(helper);
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				boolean wall = x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
				for (int y = FLOOR_Y; y <= FLOOR_Y + HIGH + 1; y++) {
					boolean solid = wall || y == FLOOR_Y || y > FLOOR_Y + HIGH;
					helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)),
							(solid ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		Grazer eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, at);
		eagle.automatic("day");
		eagle.drives(0, 0, false);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, threat);
		wolf.setNoAi(true);
		List<String> trace = new ArrayList<>();
		int[] flown = {0, 0, 0};
		helper.onEachTick(() -> {
			flown[0] = eagle.isNoGravity() ? flown[0] + 1 : 0;
			flown[1] = Math.max(flown[1], flown[0]);
			flown[2] += eagle.isNoGravity() ? 1 : 0;
			String now = eagle.behaviour() + ": " + eagle.reason().replaceAll(" at [0-9.]+", "");
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(eagle.tickCount + (eagle.isNoGravity() ? " air " : " ground ") + now);
			}
		});
		helper.startSequence()
				.thenExecuteFor(WATCHED * SECOND, () -> helper.assertTrue(flown[0] < ALOFT * SECOND,
						"on the wing for " + ALOFT + " s: " + trace))
				.thenExecute(() -> {
					System.out.println("TIGHT longest " + flown[1] + " of " + flown[2] + " ticks aloft: " + trace);
					helper.assertTrue(flown[1] > 0, "never flew: " + trace);
					helper.assertTrue(flown[2] < WATCHED * SECOND / 2, "mostly on the wing, " + flown[2] + " ticks: " + trace);
				})
				.thenSucceed();
	}
}
