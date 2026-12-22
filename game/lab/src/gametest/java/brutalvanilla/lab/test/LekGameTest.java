package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.WesternCapercailliePlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The capercaillie's {@code lek_standoff} as the ground routine runs it (#385): two cocks with their compiled plan. */
public final class LekGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final String STANDOFF = WesternCapercailliePlan.PLAN.rut().fight().name();
	private static final int FLOOR = 25;

	/** In spring both display at the same time, then go on with their day. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void cocksFaceEachOtherAtTheLek(GameTestHelper helper) {
		floor(helper);
		Cock a = new Cock(helper, 8.5, Season.SPRING), b = new Cock(helper, 14.5, Season.SPRING);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(a.displays() && b.displays(), a + " / " + b))
				.thenWaitUntil(() -> helper.assertTrue(!a.faces() && !b.faces(), a + " / " + b))
				.thenSucceed();
	}

	/** Out of the lek's season neither starts one. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void cocksIgnoreEachOtherInAutumn(GameTestHelper helper) {
		floor(helper);
		Cock a = new Cock(helper, 8.5, Season.AUTUMN), b = new Cock(helper, 14.5, Season.AUTUMN);
		helper.startSequence()
				.thenExecuteFor(600, () -> helper.assertTrue(!a.faces() && !b.faces(), a + " / " + b))
				.thenSucceed();
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static final class Cock {
		final LabAnimal mob;
		final GroundRoutine routine;

		Cock(GameTestHelper helper, double x, Season season) {
			mob = helper.spawnWithNoFreeWill(Species.WESTERN_CAPERCAILLIE, new Vec3(x, 2, 12.5));
			mob.manual();
			routine = new GroundRoutine(WesternCapercailliePlan.PLAN, mob, GroundSite.GRASS, 1);
			routine.seasons(place -> season);
			routine.drives(0, 0, true);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		boolean faces() {
			return routine.behaviour().equals(STANDOFF);
		}

		boolean displays() {
			return faces() && mob.action() != null && mob.action().name().equals("display");
		}

		@Override
		public String toString() {
			return routine.behaviour() + " (" + routine.reason() + ")";
		}
	}
}
