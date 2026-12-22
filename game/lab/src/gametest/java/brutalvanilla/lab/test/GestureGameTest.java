package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A gesture asked for on the server ({@code gesture}): synched over a running action, with its mark reported. */
public final class GestureGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 60, padding = 8)
	public void aWhistleGoesOverAnAction(GameTestHelper helper) {
		helper.setBlock(2, 1, 2, Blocks.STONE);
		Grazer marmot = helper.spawnWithNoFreeWill(Species.ALPINE_MARMOT, new Vec3(2.5, 2, 2.5));
		int[] sounded = {0};
		marmot.listen(new MobAnimation.ActionListener() {
			@Override
			public void mark(Clip clip, String mark) {
				if (clip.name().equals("whistle") && mark.equals("sound")) {
					sounded[0]++;
				}
			}
		});
		marmot.start("lookout");
		marmot.gesture("whistle");
		helper.assertTrue(marmot.lastGesture().name().equals("whistle"), "synched " + marmot.lastGesture());
		helper.assertTrue(marmot.action().name().equals("lookout"), "the action is now " + marmot.action());
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(sounded[0] == 1, "sounded " + sounded[0] + " times");
			helper.succeed();
		});
	}
}
