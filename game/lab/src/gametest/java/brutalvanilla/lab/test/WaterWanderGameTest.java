package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CommonHippopotamusPlan;
import brutalvanilla.lab.gen.EuropeanHerringGullPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The hippo's {@code day_in_water} (#385): by day it walks to a pool and swims about in it, at night it comes out again,
 * tired by day it comes out to sleep on its bank, and with no water near it says so. The gull's {@code float}: on water
 * it stays there until it is hungry, and it does not go there for it.
 */
public final class WaterWanderGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The grass is at this height, a stone under it; the pool is 2 deep and level with it. */
	private static final int GRASS_Y = 2;
	private static final int POOL_FROM = 10, POOL_TO = 20;
	private static final Vec3 WEST = new Vec3(6.5, GRASS_Y + 1, 12.5);
	private static final String WATER = "day_in_water";

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void walksIntoThePoolByDayAndComesOutAtNight(GameTestHelper helper) {
		Swimmer hippo = new Swimmer(helper, true, null);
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
		Swimmer hippo = new Swimmer(helper, true, bank);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.swims(), hippo.state()))
				.thenExecute(() -> hippo.routine.drives(0, 1, false))
				.thenWaitUntil(() -> helper.assertTrue(hippo.mob.action() != null && hippo.mob.phase() == Phase.HOLD
						&& hippo.routine.behaviour().equals("sleep") && !hippo.mob.isInWater(), hippo.state()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 32)
	public void withNoWaterItSaysSo(GameTestHelper helper) {
		Swimmer hippo = new Swimmer(helper, false, null);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hippo.routine.reason().contains("no water near to stay in"),
						hippo.state()))
				.thenSucceed();
	}

	/** Between trunks and banks it swims only where its whole body has room, instead of pushing against them. */
	@GameTest(structure = PAD, maxTicks = 2100, padding = 32)
	public void theHippoDoesNotPushAgainstTrunksInItsPool(GameTestHelper helper) {
		Swimmer hippo = new Swimmer(helper, true, null, Species.COMMON_HIPPOPOTAMUS, CommonHippopotamusPlan.PLAN,
				new Vec3(15.5, GRASS_Y + 0.2, 12.5));
		for (int[] trunk : new int[][] {{13, 10}, {18, 10}, {13, 15}, {18, 15}}) {
			for (int y = GRASS_Y - 1; y <= GRASS_Y + 2; y++) {
				helper.setBlock(trunk[0], y, trunk[1], Blocks.OAK_LOG);
			}
		}
		Vec3[] last = {hippo.mob.position()};
		int[] ticks = {0, 0, 0};
		helper.startSequence()
				.thenExecuteFor(2000, () -> {
					hippo.routine.drives(0, 0, false);
					Vec3 at = hippo.mob.position();
					boolean moved = Math.hypot(at.x - last[0].x, at.z - last[0].z) > 0.005;
					boolean wants = hippo.swims() && hippo.routine.reason().startsWith("swimming about");
					last[0] = at;
					ticks[0] += wants && moved ? 1 : 0;
					ticks[1] = wants && !moved ? ticks[1] + 1 : 0;
					ticks[2] = Math.max(ticks[2], ticks[1]);
				})
				.thenExecute(() -> {
					helper.assertTrue(ticks[0] > 200, "swam for only " + ticks[0] + " ticks, " + hippo.state());
					helper.assertTrue(ticks[2] <= 20, "pushed for " + ticks[2] + " ticks without getting on");
				})
				.thenSucceed();
	}

	/** On the pool the gull swims about; hungry, it leaves it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGullFloatsUntilItIsHungry(GameTestHelper helper) {
		Swimmer gull = new Swimmer(helper, true, null, Species.EUROPEAN_HERRING_GULL, EuropeanHerringGullPlan.PLAN,
				new Vec3(15.5, GRASS_Y + 0.5, 12.5));
		int[] swum = {0};
		helper.startSequence()
				.thenExecuteFor(300, () -> {
					gull.routine.drives(0, 0, false);
					swum[0] += gull.routine.behaviour().equals("float") && gull.routine.gait().equals("swim")
							&& gull.mob.getDeltaMovement().horizontalDistance() > 0.01 ? 1 : 0;
				})
				.thenExecute(() -> {
					helper.assertTrue(swum[0] > 20, "swam for " + swum[0] + " ticks, " + gull.state());
					gull.routine.drives(1, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(!gull.mob.isInWater() && gull.mob.onGround(), gull.state()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void theGullComesAshoreToSleepAtNight(GameTestHelper helper) {
		gullSleepsAshore(helper, new Vec3(15.5, GRASS_Y + 0.5, 12.5), LabAnimal.NIGHT, 0);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void theTiredGullComesAshoreToSleepAtNight(GameTestHelper helper) {
		gullSleepsAshore(helper, new Vec3(18.5, GRASS_Y + 0.5, 8.5), LabAnimal.NIGHT, 1);
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void theTiredGullComesAshoreToSleepByDay(GameTestHelper helper) {
		gullSleepsAshore(helper, new Vec3(12.5, GRASS_Y + 0.5, 16.5), LabAnimal.DAY, 1);
	}

	/** Its plan makes do with the ground: with no ledge near it swims to land at once, by no flight, and sleeps there. */
	private static void gullSleepsAshore(GameTestHelper helper, Vec3 at, long time, double tired) {
		Swimmer gull = new Swimmer(helper, true, null, Species.EUROPEAN_HERRING_GULL, EuropeanHerringGullPlan.PLAN, at);
		gull.time = time;
		gull.routine.drives(0, tired, false);
		List<String> seen = new ArrayList<>();
		helper.onEachTick(() -> {
			String does = gull.routine.behaviour() + ": " + gull.routine.reason();
			if (seen.isEmpty() || !seen.getLast().contains(does)) {
				seen.add(gull.mob.tickCount + " " + gull.state());
			}
		});
		helper.startSequence()
				.thenExecuteFor(200, () -> helper.assertFalse(gull.mob.isNoGravity(), "flew: " + seen))
				.thenExecute(() -> helper.assertTrue(gull.mob.onGround() && !gull.mob.isInWater(), "still afloat: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(gull.routine.behaviour().equals("sleep")
						&& gull.mob.phase() == Phase.HOLD && !gull.mob.isInWater(), "not asleep: " + seen))
				.thenExecuteFor(100, () -> helper.assertTrue(gull.routine.behaviour().equals("sleep"), gull.state()))
				.thenSucceed();
	}

	/** On the grass beside the pool it has no reason to go in. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void theGullDoesNotGoToWaterToFloat(GameTestHelper helper) {
		Swimmer gull = new Swimmer(helper, true, null, Species.EUROPEAN_HERRING_GULL, EuropeanHerringGullPlan.PLAN, WEST);
		helper.startSequence()
				.thenExecuteFor(300, () -> {
					gull.routine.drives(0, 0, false);
					String reason = gull.routine.reason();
					helper.assertFalse(reason.contains("its water") || reason.contains("no water near"), gull.state());
				})
				.thenSucceed();
	}

	/** An animal west of the pool or where it is put, not hungry nor tired, whose routine the test runs itself. */
	private static final class Swimmer {
		final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		long time = LabAnimal.DAY;

		Swimmer(GameTestHelper helper, boolean pool, @Nullable BlockPos bank) {
			this(helper, pool, bank, Species.COMMON_HIPPOPOTAMUS, CommonHippopotamusPlan.PLAN, WEST);
		}

		Swimmer(GameTestHelper helper, boolean pool, @Nullable BlockPos bank, EntityType<? extends Grazer> species,
				GroundPlan plan, Vec3 at) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean wet = pool && x >= POOL_FROM && x <= POOL_TO && z >= 6 && z <= 18;
					helper.setBlock(x, GRASS_Y - 2, z, Blocks.STONE);
					helper.setBlock(x, GRASS_Y - 1, z, wet ? Blocks.WATER : Blocks.STONE);
					helper.setBlock(x, GRASS_Y, z, wet ? Blocks.WATER : Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(species, at);
			mob.manual();
			BlockPos marked = bank == null ? null : helper.absolutePos(bank);
			routine = new GroundRoutine(plan, mob, new GroundSite() {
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
