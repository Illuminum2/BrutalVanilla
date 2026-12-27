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
	/** The height of a rock in the cave, and the blocks between it and the walls. */
	private static final int ROCK = 5, ROUND = 1;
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
		cave(helper, 0, 0);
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
			note(trace, eagle);
		});
		helper.startSequence()
				.thenExecuteFor(WATCHED * SECOND, () -> helper.assertTrue(flown[0] < ALOFT * SECOND,
						"on the wing for " + ALOFT + " s: " + trace))
				.thenExecute(() -> {
					helper.assertTrue(flown[1] > 0, "never flew: " + trace);
					helper.assertTrue(flown[2] < WATCHED * SECOND / 2, "mostly on the wing, " + flown[2] + " ticks: " + trace);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleGetsDownFromItsRockFromTheMiddle(GameTestHelper helper) {
		getsOffARock(helper, new Vec3(12.5, FLOOR_Y + ROCK + 1, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleGetsDownFromItsRockFromASide(GameTestHelper helper) {
		getsOffARock(helper, new Vec3(12.5, FLOOR_Y + ROCK + 1, 5.5));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleGetsDownFromItsRockFromACorner(GameTestHelper helper) {
		getsOffARock(helper, new Vec3(6.5, FLOOR_Y + ROCK + 1, 18.5));
	}

	/** It has come down on a rock that no walk leads off but over its edge, higher than most animals fall unhurt. */
	private static void getsOffARock(GameTestHelper helper, Vec3 at) {
		cave(helper, ROCK, ROUND);
		Grazer eagle = drivenUp(helper, at);
		double top = helper.absoluteVec(at).y;
		boolean[] walked = {false};
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			walked[0] |= eagle.onGround() && eagle.getY() > top - 1 && eagle.reason().startsWith("no room to take off");
			note(trace, eagle);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(walked[0], "never walked on the rock: " + trace);
			helper.assertTrue(eagle.onGround() && eagle.getY() < top - 1, "still up there: " + trace);
			helper.assertTrue(eagle.getHealth() == eagle.getMaxHealth(), "hurt");
		});
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void anEagleStaysOutOfAHole(GameTestHelper helper) {
		cave(helper, ROCK, 0);
		for (BlockPos pos : BlockPos.betweenClosed(12, FLOOR_Y + 1, 12, 14, FLOOR_Y + ROCK, 14)) {
			helper.setBlock(pos, Blocks.AIR);
		}
		Grazer eagle = drivenUp(helper, new Vec3(6.5, FLOOR_Y + ROCK + 1, 12.5));
		double top = eagle.getY();
		boolean[] walked = {false};
		helper.onEachTick(() -> walked[0] |= eagle.reason().startsWith("no room to take off"));
		helper.startSequence()
				.thenExecuteFor(WATCHED * SECOND, () -> helper.assertTrue(eagle.getY() > top - 1, "down in the hole"))
				.thenExecute(() -> helper.assertTrue(walked[0], "never walked"))
				.thenSucceed();
	}

	/** An eagle that a wolf beside it makes take off; from there on it is the cave alone that keeps it. */
	private static Grazer drivenUp(GameTestHelper helper, Vec3 at) {
		Grazer eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, at);
		eagle.automatic("day");
		eagle.drives(0, 0, false);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, at.add(4, 0, 0));
		wolf.setNoAi(true);
		helper.onEachTick(() -> {
			if (eagle.isNoGravity()) {
				wolf.discard();
			}
		});
		return eagle;
	}

	private static void note(List<String> trace, Grazer eagle) {
		String now = eagle.behaviour() + ": " + eagle.reason().replaceAll(" at [0-9.]+", "");
		if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
			trace.add(eagle.tickCount + (eagle.isNoGravity() ? " air " : " ground ") + now);
		}
	}

	/** A closed cave, in it a rock of that height, that many blocks from its walls; as high above it as without. */
	private static void cave(GameTestHelper helper, int rock, int round) {
		Walls.open(helper);
		int roof = FLOOR_Y + rock + HIGH;
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				int in = Math.min(Math.min(x, z), SIZE - 1 - Math.max(x, z));
				for (int y = FLOOR_Y; y <= roof + 1; y++) {
					boolean solid = in == 0 || y <= (in > round ? FLOOR_Y + rock : FLOOR_Y) || y > roof;
					helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, z)),
							(solid ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
