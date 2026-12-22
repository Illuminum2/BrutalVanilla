package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.RutDriver;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AlpineIbexPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ibex's two clashes as the ground routine runs them (#384, #385): {@code spar} in its rut and {@code play_spar}
 * now and then all year, both on its one {@code clash} interaction. Two bucks with their whole compiled plan, by day.
 */
public final class IbexSparGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 41;
	private static final GroundPlan.Rut RUT = AlpineIbexPlan.PLAN.rut();
	private static final String SPAR = RUT.fight().name(), PLAY = RUT.fight().play().name();

	/** In summer, out of its rut, a bout in play is due now and then: both clash, then go on with their day. */
	@GameTest(structure = PAD, maxTicks = 2600, padding = 48)
	public void bucksSparInPlayInSummer(GameTestHelper helper) {
		floor(helper);
		// Its 20 minutes on average would outlast the test: the same plan, due within seconds.
		GroundPlan soon = AlpineIbexPlan.PLAN.with(new GroundPlan.Rut(new RutDriver.Plan(SPAR, RUT.fight().sight(),
				RUT.fight().encounter(), new RutDriver.Play(PLAY, 0.05)), RUT.mass()));
		Buck a = new Buck(helper, soon, 16.5, Season.SUMMER), b = new Buck(helper, soon, 24.5, Season.SUMMER);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(a.does(PLAY) && b.does(PLAY), a + " / " + b))
				.thenWaitUntil(() -> helper.assertTrue(a.mob.action() != null
						&& a.mob.action().name().equals("clash"), "no clash: " + a))
				.thenWaitUntil(() -> helper.assertTrue(!a.does(PLAY) && !b.does(PLAY), a + " / " + b))
				.thenExecuteFor(100, () -> helper.assertTrue(!a.does(SPAR) && !b.does(SPAR), "rut in summer: " + a))
				.thenSucceed();
	}

	/** In its rut it is the fight, {@code spar}, that the bucks start. */
	@GameTest(structure = PAD, maxTicks = 2600, padding = 48)
	public void bucksSparInTheirRut(GameTestHelper helper) {
		floor(helper);
		Buck a = new Buck(helper, AlpineIbexPlan.PLAN, 16.5, Season.WINTER);
		Buck b = new Buck(helper, AlpineIbexPlan.PLAN, 24.5, Season.WINTER);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(a.does(SPAR) && b.does(SPAR), a + " / " + b))
				.thenWaitUntil(() -> helper.assertTrue(!a.does(SPAR) && !b.does(SPAR), a + " / " + b))
				.thenSucceed();
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static final class Buck {
		final LabAnimal mob;
		final GroundRoutine routine;

		Buck(GameTestHelper helper, GroundPlan plan, double x, Season season) {
			mob = helper.spawnWithNoFreeWill(Species.ALPINE_IBEX, new Vec3(x, 2, 20.5));
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS, 1);
			routine.seasons(place -> season);
			routine.drives(0, 0, true);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		boolean does(String behaviour) {
			return routine.behaviour().equals(behaviour);
		}

		@Override
		public String toString() {
			return routine.behaviour() + " (" + routine.reason() + ")";
		}
	}
}
