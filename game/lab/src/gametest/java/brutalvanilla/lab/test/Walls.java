package brutalvanilla.lab.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** The barrier walls the game puts round a test's room, up to its full height. */
final class Walls {
	private Walls() {}

	/**
	 * Takes them down, where a test needs the open country: they hide what is beyond them from sight, and a flier needs
	 * more room than a pad to climb and turn in.
	 */
	static void open(GameTestHelper helper) {
		BlockPos.betweenClosedStream(helper.getBounds().inflate(1))
				.filter(pos -> helper.getLevel().getBlockState(pos).is(Blocks.BARRIER))
				.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
	}
}
