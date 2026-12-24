package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.RedDeerPlan;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rut fights as the ground routine runs them (#384, #385): two red deer with their whole compiled plan, by day. */
public final class RutRoutineGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 41;
	private static final String FIGHT = RedDeerPlan.PLAN.rut().fight().name();

	/** In their season they fight, both at once, and then go on with their day, their urge spent. */
	@GameTest(structure = PAD, maxTicks = 2600, padding = 48)
	public void stagsFightInAutumnAndGoOnWithTheirDay(GameTestHelper helper) {
		floor(helper);
		Stag a = new Stag(helper, 16.5, Season.AUTUMN), b = new Stag(helper, 24.5, Season.AUTUMN);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(a.fights() && b.fights(), a + " / " + b))
				.thenWaitUntil(() -> helper.assertTrue(!a.fights() && !b.fights(), a + " / " + b))
				.thenExecuteFor(200, () -> helper.assertTrue(!a.fights() && !b.fights(), "again: " + a + " / " + b))
				.thenWaitUntil(() -> helper.assertTrue(!a.routine.behaviour().equals("idle"), "stands since: " + a))
				.thenSucceed();
	}

	/** Out of season the urge is gone, even one the lab filled. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 48)
	public void stagsLeaveEachOtherAloneInSpring(GameTestHelper helper) {
		floor(helper);
		Stag a = new Stag(helper, 16.5, Season.SPRING), b = new Stag(helper, 24.5, Season.SPRING);
		helper.startSequence()
				.thenExecuteFor(400, () -> helper.assertTrue(!a.fights() && !b.fights(), a + " / " + b))
				.thenSucceed();
	}

	/** A hind has no use for the rut's urge: she neither fights nor roars nor keeps one a scene gave her. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 48)
	public void hindsTakeNoPartInTheRut(GameTestHelper helper) {
		floor(helper);
		Stag stag = new Stag(helper, 12.5, Season.AUTUMN), a = new Stag(helper, 20.5, Season.AUTUMN),
				b = new Stag(helper, 28.5, Season.AUTUMN);
		a.mob.setForm("female");
		b.mob.setForm("female");
		helper.startSequence()
				.thenIdle(40)  // the first thoughts empty the urge the test gave them
				.thenExecuteFor(600, () -> {
					for (Stag hind : List.of(a, b)) {
						helper.assertTrue(!hind.fights() && !hind.routine.behaviour().equals("roar"), hind.toString());
						helper.assertTrue(hind.routine.needs().urge() == 0, "urge " + hind.routine.needs().urge());
					}
					helper.assertTrue(!stag.fights() && stag.routine.needs().urge() > 0, "the stag: " + stag);
				})
				.thenSucceed();
	}

	/** A wolf comes first: the fight ends for both, and the one that senses it runs. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aWolfBreaksUpTheFight(GameTestHelper helper) {
		floor(helper);
		Stag a = new Stag(helper, 16.5, Season.AUTUMN), b = new Stag(helper, 24.5, Season.AUTUMN);
		double[] ran = {0};
		Vec3[] from = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(a.fights() && b.fights(), a + " / " + b))
				.thenIdle(20)
				.thenExecute(() -> {
					helper.spawnWithNoFreeWill(EntityTypes.WOLF, a.mob.position().subtract(helper.absoluteVec(Vec3.ZERO))
							.add(-3, 0, 0));
					from[0] = a.mob.position();
				})
				.thenWaitUntil(() -> helper.assertTrue(!a.fights() && !b.fights(), a + " / " + b))
				.thenWaitUntil(() -> {
					ran[0] = Math.max(ran[0], a.mob.position().distanceTo(from[0]));
					helper.assertTrue(ran[0] > 6, "only " + ran[0] + " blocks off: " + a);
				})
				.thenSucceed();
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static final class Stag {
		final LabAnimal mob;
		final GroundRoutine routine;

		Stag(GameTestHelper helper, double x, Season season) {
			mob = helper.spawnWithNoFreeWill(Species.RED_DEER, new Vec3(x, 2, 20.5));
			mob.manual();
			routine = new GroundRoutine(RedDeerPlan.PLAN, mob, GroundSite.GRASS, 1);
			routine.seasons(place -> season);
			routine.drives(0, 0, true);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		boolean fights() {
			return routine.behaviour().equals(FIGHT);
		}

		@Override
		public String toString() {
			return routine.behaviour() + " (" + routine.reason() + ")";
		}
	}
}
