package brutalvanilla.lab.test;

import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.AlpineMarmotPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Sleeping through a season (#385) with the marmot's plan: its {@code hibernation} is autumn and winter, at a burrow
 * (brown carpet). It stands on grass and hungry, so in any other season it would feed.
 */
public final class HibernateGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 START = new Vec3(6.5, 2, 12.5);
	private static final BlockPos BURROW = new BlockPos(12, 2, 12);

	/** Hungry and in the middle of the day it goes to its burrow, lies there while the winter lasts, and gets up after. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itSleepsUntilItsSeasonIsOver(GameTestHelper helper) {
		var marmot = new Marmot(helper, true, Season.WINTER);
		helper.startSequence()
				.thenWaitUntil(() -> marmot.expect(helper, "hibernate"))
				.thenExecute(() -> helper.assertTrue(marmot.mob.blockPosition().equals(helper.absolutePos(BURROW)),
						"lies at " + helper.relativePos(marmot.mob.blockPosition())))
				.thenExecuteFor(400, () -> marmot.expect(helper, "hibernate"))
				.thenExecute(() -> marmot.season = Season.SPRING)
				.thenWaitUntil(() -> marmot.expect(helper, "feed"))
				.thenSucceed();
	}

	/** A hit gets it up; once no threat was near for its alert's ten seconds, it goes back to sleep. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void aHitWakesItUntilItHasRecovered(GameTestHelper helper) {
		var marmot = new Marmot(helper, true, Season.WINTER);
		int[] woken = {0};
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> marmot.expect(helper, "hibernate"))
				.thenExecuteAfter(60, () -> {
					wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, 2, 15.5));
					marmot.mob.hurtServer(helper.getLevel(), marmot.mob.damageSources().mobAttack(wolf[0]), 1);
				})
				.thenWaitUntil(() -> helper.assertFalse(marmot.routine.behaviour().equals("hibernate"), "slept on"))
				.thenExecute(() -> {
					woken[0] = marmot.mob.tickCount;
					wolf[0].discard();
				})
				.thenWaitUntil(() -> marmot.expect(helper, "hibernate"))
				.thenExecute(() -> helper.assertTrue(marmot.mob.tickCount - woken[0] >= 150,
						"back after " + (marmot.mob.tickCount - woken[0]) + " ticks"))
				.thenSucceed();
	}

	/** In summer, in an unknown season, and in winter without a burrow in reach it lives on: it feeds. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void inSummerItFeeds(GameTestHelper helper) {
		feeds(helper, new Marmot(helper, true, Season.SUMMER));
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void inAnUnknownSeasonItFeeds(GameTestHelper helper) {
		feeds(helper, new Marmot(helper, true, null));
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void withoutABurrowItFeeds(GameTestHelper helper) {
		feeds(helper, new Marmot(helper, false, Season.WINTER));
	}

	private static void feeds(GameTestHelper helper, Marmot marmot) {
		helper.startSequence().thenWaitUntil(() -> marmot.expect(helper, "feed")).thenSucceed();
	}

	/** A marmot whose routine the test ticks at noon, in the season the test sets. */
	private static final class Marmot {
		final Grazer mob;
		final GroundRoutine routine;
		Season season;

		Marmot(GameTestHelper helper, boolean burrow, Season season) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			if (burrow) {
				helper.setBlock(BURROW, Blocks.CARPET.brown());
			}
			this.season = season;
			mob = helper.spawnWithNoFreeWill(Species.ALPINE_MARMOT, START);
			mob.manual();
			routine = new GroundRoutine(AlpineMarmotPlan.PLAN, mob, Marks.SITE, 1);
			routine.seasons(place -> this.season);
			routine.drives(0.8, 0, false);
			helper.onEachTick(() -> routine.tick(LabAnimal.DAY));
		}

		void expect(GameTestHelper helper, String behaviour) {
			helper.assertTrue(routine.behaviour().equals(behaviour),
					"not " + behaviour + ": " + routine.behaviour() + ", " + routine.reason());
		}
	}
}
