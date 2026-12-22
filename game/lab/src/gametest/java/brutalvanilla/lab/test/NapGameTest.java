package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AddaxPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The addax's second rest (#385): by day, not hungry, it lies up in cover, without being tired. Hungry, it does not;
 * and its night sleep stays its sleep.
 */
public final class NapGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final BlockPos COVER = new BlockPos(17, 2, 12);

	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void walksToCoverAndLiesUpByDay(GameTestHelper helper) {
		Addax addax = new Addax(helper, LabAnimal.DAY, 0, 0);
		helper.startSequence()
				.thenWaitUntil(() -> {
					addax.assertLies("shade");
					helper.assertTrue(addax.mob.blockPosition().equals(helper.absolutePos(COVER)),
							"lies at " + helper.relativeVec(addax.mob.position()));
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void hungryItDoesNotLieUp(GameTestHelper helper) {
		Addax addax = new Addax(helper, LabAnimal.DAY, 0.6, 0);
		helper.onEachTick(() -> helper.assertFalse(addax.routine.behaviour().equals("shade"),
				"lies up hungry: " + addax.routine.reason()));
		helper.runAfterDelay(250, helper::succeed);
	}

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void tiredAtNightItSleepsWhereItStands(GameTestHelper helper) {
		Addax addax = new Addax(helper, LabAnimal.NIGHT, 0, 1);
		helper.startSequence()
				.thenWaitUntil(() -> addax.assertLies("sleep"))
				.thenSucceed();
	}

	/** An addax whose routine the test runs itself, with one block of cover marked. */
	private static final class Addax {
		final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;

		Addax(GameTestHelper helper, long time, double hunger, double tired) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.ADDAX, CENTRE);
			mob.manual();
			BlockPos cover = helper.absolutePos(COVER);
			routine = new GroundRoutine(AddaxPlan.PLAN, mob, new GroundSite() {
				@Override
				public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
					return feet.equals(cover) ? new GroundRestPlace.Observation("cover", "ground") : null;
				}
			}, 1);
			routine.drives(hunger, tired, false);
			helper.onEachTick(() -> routine.tick(time));
		}

		void assertLies(String rest) {
			helper.assertTrue(mob.action() != null && mob.phase() == Phase.HOLD && routine.behaviour().equals(rest),
					routine.behaviour() + ": " + routine.reason() + " at " + helper.relativeVec(mob.position()));
		}
	}
}
