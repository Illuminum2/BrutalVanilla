package brutalvanilla.lab.test;

import brutalvanilla.kit.StrikeContactChecks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AfricanBushElephantPlan;
import brutalvanilla.lab.gen.WoollyRhinocerosPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class StrikeContactGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 80, padding = 22)
	public void turningTusks(GameTestHelper helper) {
		var actor = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, 12, 2, 12);
		var checks = new StrikeContactChecks(helper, actor, AfricanBushElephantPlan.PLAN);
		checks.flanks(2.45, .020);
		checks.limits();
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 80, padding = 22)
	public void coveredTusks(GameTestHelper helper) {
		var actor = helper.spawnWithNoFreeWill(Species.AFRICAN_BUSH_ELEPHANT, 12, 2, 12);
		new StrikeContactChecks(helper, actor, AfricanBushElephantPlan.PLAN).cover(3.7, 3);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 80, padding = 22)
	public void turningHorn(GameTestHelper helper) {
		var actor = helper.spawnWithNoFreeWill(Species.WOOLLY_RHINOCEROS, 12, 2, 12);
		var checks = new StrikeContactChecks(helper, actor, WoollyRhinocerosPlan.PLAN);
		checks.flanks(1.55, .005);
		checks.limits();
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 80, padding = 22)
	public void coveredHorn(GameTestHelper helper) {
		var actor = helper.spawnWithNoFreeWill(Species.WOOLLY_RHINOCEROS, 12, 2, 12);
		new StrikeContactChecks(helper, actor, WoollyRhinocerosPlan.PLAN).cover(2, 2);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 80, padding = 22)
	public void pushedAndTeleported(GameTestHelper helper) {
		var actor = helper.spawnWithNoFreeWill(Species.WOOLLY_RHINOCEROS, 12, 2, 12);
		new StrikeContactChecks(helper, actor, WoollyRhinocerosPlan.PLAN).crossings();
		helper.succeed();
	}
}
