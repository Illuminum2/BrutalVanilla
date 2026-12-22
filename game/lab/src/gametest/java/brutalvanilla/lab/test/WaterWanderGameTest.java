package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CommonHippopotamusPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The hippo's {@code day_in_water} (#385): by day it walks to a pool and swims about in it, at night it comes out again,
 * tired by day it comes out to sleep on its bank, and with no water near it says so.
 */
public final class WaterWanderGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass is at this height, a stone under it; the pool is 2 deep and level with it. */
	private static final int GRASS_Y = 2;
	private static final int POOL_FROM = 10, POOL_TO = 20;
	private static final String WATER = "day_in_water";

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void walksIntoThePoolByDayAndComesOutAtNight(GameTestHelper helper) {
		Hippo hippo = new Hippo(helper, true, null);
		int[] swum = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.swims(), hippo.state()))
				.thenExecuteFor(300, () -> {
					Vec3 at = helper.relativeVec(hippo.mob.position());
					helper.assertTrue(at.x > POOL_FROM && at.x < POOL_TO + 1, "left the pool: " + hippo.state());
					if (hippo.swims() && hippo.mob.getDeltaMovement().horizontalDistance() > 0.01) {
						swum[0]++;
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(swum[0] > 20, "barely swam: " + swum[0] + " ticks");
					hippo.time = LabAnimal.NIGHT;
				})
				.thenWaitUntil(() -> helper.assertTrue(!hippo.mob.isInWater() && hippo.mob.onGround(), hippo.state()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void tiredItComesOutToSleepOnItsBank(GameTestHelper helper) {
		BlockPos bank = new BlockPos(7, GRASS_Y + 1, 12);
		Hippo hippo = new Hippo(helper, true, bank);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.swims(), hippo.state()))
				.thenExecute(() -> hippo.routine.drives(0, 1, false))
				.thenWaitUntil(() -> helper.assertTrue(hippo.mob.action() != null && hippo.mob.phase() == Phase.HOLD
						&& hippo.routine.behaviour().equals("sleep") && !hippo.mob.isInWater(), hippo.state()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void withNoWaterItSaysSo(GameTestHelper helper) {
		Hippo hippo = new Hippo(helper, false, null);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.routine.reason().contains("no water near to stay in"),
						hippo.state()))
				.thenSucceed();
	}

	/** A hippo west of the pool, not hungry nor tired, whose routine the test runs itself. */
	private static final class Hippo {
		final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		long time = LabAnimal.DAY;

		Hippo(GameTestHelper helper, boolean pool, @Nullable BlockPos bank) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean wet = pool && x >= POOL_FROM && x <= POOL_TO && z >= 6 && z <= 18;
					helper.setBlock(x, GRASS_Y - 2, z, Blocks.STONE);
					helper.setBlock(x, GRASS_Y - 1, z, wet ? Blocks.WATER : Blocks.STONE);
					helper.setBlock(x, GRASS_Y, z, wet ? Blocks.WATER : Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.COMMON_HIPPOPOTAMUS, new Vec3(6.5, GRASS_Y + 1, 12.5));
			mob.manual();
			BlockPos marked = bank == null ? null : helper.absolutePos(bank);
			routine = new GroundRoutine(CommonHippopotamusPlan.PLAN, mob, new GroundSite() {
				@Override
				public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
					return feet.equals(marked) ? new GroundRestPlace.Observation("bank", "ground") : null;
				}
			}, 1);
			routine.drives(0, 0, false);
			helper.onEachTick(() -> routine.tick(time));
		}

		boolean swims() {
			return routine.behaviour().equals(WATER) && routine.gait().equals("swim");
		}

		String state() {
			return routine.behaviour() + ": " + routine.reason() + " at " + helper.relativeVec(mob.position());
		}
	}
}
