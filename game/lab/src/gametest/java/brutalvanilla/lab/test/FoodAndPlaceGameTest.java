package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.PredatorFeedDriver;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.ParrotPlan;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Feeding on a plan's own source and resting at its place (#385), on the lab's carpet marks: green for browse, red for
 * fruit, gray for a ledge, brown for a burrow, purple for a roost. The grass lies under every mark, so a wrong choice
 * would find it.
 */
public final class FoodAndPlaceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final Block BROWSE = Blocks.CARPET.green();
	private static final Block FRUIT = Blocks.CARPET.red();
	private static final Block LEDGE = Blocks.CARPET.gray();
	private static final Block BURROW = Blocks.CARPET.brown();
	private static final Block ROOST = Blocks.CARPET.purple();

	/**
	 * The carrion mark (#478): each pink carpet is one unowned, unattended carcass in the ground zone, seen within reach
	 * only, with an id that stays while it lies there; it is neither food at the feet nor a place, and no other mark is
	 * a carcass.
	 */
	@GameTest(structure = PAD, maxTicks = 20, padding = 32)
	public void carrionMarkIsACarcassSeenWithinReach(GameTestHelper helper) {
		helper.runAfterDelay(1, () -> {
			BlockPos centre = helper.absolutePos(BlockPos.containing(CENTRE));
			Vec3 from = Vec3.atBottomCenterOf(centre);
			BlockPos mark = new BlockPos(18, FLOOR_Y + 1, 12);
			BlockPos carcass = helper.absolutePos(mark);
			helper.setBlock(mark.below(), Blocks.GRASS_BLOCK);        // the pad is bare; a carpet needs ground
			helper.setBlock(mark.north().below(), Blocks.GRASS_BLOCK);
			var level = helper.getLevel();
			helper.assertTrue(Marks.SITE.carcasses(level, from, 10).isEmpty(), "a carcass with no mark");
			helper.setBlock(mark, FRUIT);
			helper.assertTrue(Marks.SITE.carcasses(level, from, 10).isEmpty(), "fruit seen as a carcass");
			helper.setBlock(mark, Blocks.CARPET.pink());
			List<PredatorFeedDriver.Seen> seen = Marks.SITE.carcasses(level, from, 10);
			helper.assertTrue(seen.size() == 1, "not one carcass: " + seen);
			PredatorFeedDriver.Seen it = seen.getFirst();
			helper.assertTrue(it.x() == carcass.getX() + 0.5 && it.y() == carcass.getY() && it.z() == carcass.getZ() + 0.5,
					"carcass not where its mark lies: " + it);
			helper.assertTrue(it.zone().equals(GroundSite.GROUND) && !it.own() && !it.hunterAtIt(), "not unowned and "
					+ "unattended on the ground: " + it);
			helper.assertTrue(Marks.SITE.carcasses(level, from, 10).equals(seen), "its id changed while it lies there");
			helper.assertTrue(Marks.SITE.carcasses(level, from, 5).isEmpty(), "seen beyond reach");
			helper.assertFalse(Marks.SITE.food(level, carcass).contains("carrion"), "carrion eaten at the feet");
			helper.assertTrue(Marks.SITE.place(level, carcass) == null, "carrion taken for a place");
			helper.setBlock(mark.north(), Blocks.CARPET.pink());
			helper.assertTrue(Marks.SITE.carcasses(level, from, 10).size() == 2, "two carpets are not two carcasses: "
					+ Marks.SITE.carcasses(level, from, 10));
			helper.setBlock(mark, Blocks.AIR);
			helper.setBlock(mark.north(), Blocks.AIR);
			helper.assertTrue(Marks.SITE.carcasses(level, from, 10).isEmpty(), "a carcass after its mark is gone");
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void giraffeBrowsesThenReleases(GameTestHelper helper) {
		feedsThenReleases(helper, Species.RETICULATED_GIRAFFE, BROWSE, "browse");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void bearEatsFruitThenReleases(GameTestHelper helper) {
		feedsThenReleases(helper, Species.BEAR, FRUIT, "eat_ground");
	}

	/** Grass is no substitute for browse, nor is fruit: hungry on both, the giraffe only walks and says why. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void giraffeEatsNeitherGrassNorFruit(GameTestHelper helper) {
		Grazer giraffe = spawn(helper, Species.RETICULATED_GIRAFFE, FRUIT, "day");
		boolean[] said = {false};
		helper.onEachTick(() -> {
			helper.assertTrue(giraffe.action() == null, "ate: " + giraffe.reason());
			said[0] |= giraffe.reason().contains("hungry but no browse here");
		});
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(said[0], "never said what it lacks: " + giraffe.reason());
			helper.succeed();
		});
	}

	/** Hungry with its browse in reach but none under it, the giraffe walks there in its wander gait and eats on it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void giraffeWalksToItsBrowseAndEatsThere(GameTestHelper helper) {
		walksToItsFoodAndEats(helper, Species.RETICULATED_GIRAFFE, BROWSE, "browse", "browse");
	}

	/** Two that stand nearest to the same leaves do not push each other off them: the second goes to the next. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void twoGiraffesEatAtDifferentLeaves(GameTestHelper helper) {
		Grazer first = spawn(helper, Species.RETICULATED_GIRAFFE, Blocks.AIR, "day");
		Grazer second = helper.spawnWithNoFreeWill(Species.RETICULATED_GIRAFFE, CENTRE.add(0, 0, 3));
		helper.setBlock(16, FLOOR_Y + 1, 13, BROWSE);
		helper.setBlock(20, FLOOR_Y + 1, 13, BROWSE);
		second.automatic("day");
		int[] together = {0};
		helper.onEachTick(() -> together[0] = grazes(first) && grazes(second) ? together[0] + 1 : 0);
		helper.succeedWhen(() -> helper.assertTrue(together[0] >= 100, "not both eating for 5 s: " + first.reason() + " | "
				+ second.reason()));
	}

	private static boolean grazes(Grazer mob) {
		return plays(mob, "browse") && mob.phase() == Phase.HOLD;
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void bearWalksToItsFruitAndEatsThere(GameTestHelper helper) {
		walksToItsFoodAndEats(helper, Species.BEAR, FRUIT, "eat_ground", "fruit");
	}

	/** Food its plan does not name is none, however near: the giraffe does not go to fruit. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void giraffeDoesNotWalkToOtherFood(GameTestHelper helper) {
		Grazer giraffe = spawn(helper, Species.RETICULATED_GIRAFFE, Blocks.AIR, "day");
		patch(helper, 18, FRUIT);
		helper.onEachTick(() -> {
			helper.assertTrue(giraffe.action() == null, "ate: " + giraffe.reason());
			helper.assertFalse(giraffe.reason().contains("going to"), "went for fruit: " + giraffe.reason());
		});
		helper.runAfterDelay(300, helper::succeed);
	}

	/** Food it cannot climb to does not hold it: hungry beside a rock too high to jump, the bear goes on wandering. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void bearWandersOnWithFruitOutOfReach(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, Blocks.AIR, "day");
		helper.setBlock(18, FLOOR_Y + 1, 12, Blocks.STONE);
		helper.setBlock(18, FLOOR_Y + 2, 12, Blocks.STONE);
		helper.setBlock(18, FLOOR_Y + 3, 12, FRUIT);
		boolean[] wandered = {false};
		helper.onEachTick(() -> {
			helper.assertFalse(plays(bear, "eat_ground"), "ate without fruit");
			wandered[0] |= bear.reason().startsWith("wandering") && bear.reason().contains("hungry but no fruit here");
		});
		helper.runAfterDelay(650, () -> {
			helper.assertTrue(wandered[0], "held by fruit out of reach: " + bear.reason());
			helper.succeed();
		});
	}

	/** The nearest fruit lies on a rock too high to jump: at its first look the bear goes to the fruit beyond it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void bearGoesToFartherFruitWhenTheNearestIsOutOfReach(GameTestHelper helper) {
		goesPastTheRock(helper, Species.BEAR, FRUIT, "day", "eat_ground", "going to its fruit");
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void ibexGoesToAFartherLedgeWhenTheNearestIsOutOfReach(GameTestHelper helper) {
		goesPastTheRock(helper, Species.ALPINE_IBEX, LEDGE, "night", "sleep", "going to its ledge");
	}

	/** A rock with the mark on top 2 blocks off and a patch of it 5 blocks off on the other side. */
	private static void goesPastTheRock(GameTestHelper helper, EntityType<Grazer> type, Block mark, String setting,
			String clip, String going) {
		Grazer mob = spawn(helper, type, Blocks.AIR, setting);
		helper.setBlock(14, FLOOR_Y + 1, 12, Blocks.STONE);
		helper.setBlock(14, FLOOR_Y + 2, 12, Blocks.STONE);
		helper.setBlock(14, FLOOR_Y + 3, 12, mark);
		patch(helper, 6, mark);
		boolean[] wandered = {false};
		helper.onEachTick(() -> wandered[0] |= mob.reason().startsWith("wandering"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(mob.reason().contains(going), "not on its way: " + mob.reason()))
				.thenExecute(() -> helper.assertFalse(wandered[0], "wandered off before it looked farther"))
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, clip) && mob.phase() == Phase.HOLD,
						"not there: " + mob.reason()))
				.thenExecute(() -> helper.assertTrue(helper.getLevel().getBlockState(mob.blockPosition()).is(mark),
						"off its mark at " + helper.relativePos(mob.blockPosition())))
				.thenSucceed();
	}

	/** Its fruit goes while it walks there: it does not eat where the fruit was, and wanders on. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void bearWandersOnWhenItsFruitGoesOnTheWay(GameTestHelper helper) {
		Grazer bear = spawn(helper, Species.BEAR, Blocks.AIR, "day");
		patch(helper, 18, FRUIT);
		helper.onEachTick(() -> helper.assertFalse(plays(bear, "eat_ground"), "ate without fruit"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.reason().contains("going to its fruit"),
						"not on its way: " + bear.reason()))
				.thenExecute(() -> patch(helper, 18, Blocks.AIR))
				.thenWaitUntil(() -> helper.assertTrue(bear.reason().startsWith("wandering"), "not wandering: "
						+ bear.reason()))
				.thenSucceed();
	}

	/** By day the parrot may rest or eat, both 4 blocks off on either side: hungrier than tired, it goes to its fruit. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void hungrierThanTiredTheParrotGoesToItsFruitFirst(GameTestHelper helper) {
		goesFirst(helper, 0.95, 0.8, "eat_held", "sleep");
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void moreTiredThanHungryTheParrotGoesToItsRoostFirst(GameTestHelper helper) {
		goesFirst(helper, 0.4, 0.95, "sleep", "eat_held");
	}

	private static void goesFirst(GameTestHelper helper, double hunger, double tired, String first, String other) {
		Grazer parrot = spawn(helper, Species.PARROT, Blocks.AIR, "day");
		parrot.manual();
		patch(helper, 16, FRUIT);
		patch(helper, 8, ROOST);
		var routine = new GroundRoutine(ParrotPlan.PLAN, parrot, Marks.SITE, 1);
		routine.drives(hunger, tired, false);
		helper.onEachTick(() -> {
			routine.tick(LabAnimal.DAY);
			helper.assertFalse(plays(parrot, other), other + " first: " + routine.reason());
			if (plays(parrot, first)) {
				helper.succeed();
			}
		});
	}

	private static void walksToItsFoodAndEats(GameTestHelper helper, EntityType<Grazer> type, Block food, String clip,
			String source) {
		Grazer mob = spawn(helper, type, Blocks.AIR, "day");
		patch(helper, 18, food);
		boolean[] said = {false};
		helper.onEachTick(() -> said[0] |= mob.reason().equals("hungry, going to its " + source));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, clip) && mob.phase() == Phase.HOLD,
						"not eating: " + mob.reason()))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getBlockState(mob.blockPosition()).is(food),
							"eats off its " + source + " at " + helper.relativePos(mob.blockPosition()));
					helper.assertTrue(said[0], "never said it was going to its " + source);
				})
				.thenSucceed();
	}

	/** With its browse taken away while it feeds, it stops. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void giraffeStopsWhenItsBrowseIsGone(GameTestHelper helper) {
		Grazer giraffe = spawn(helper, Species.RETICULATED_GIRAFFE, BROWSE, "day");
		boolean[] left = {false};
		helper.onEachTick(() -> left[0] |= giraffe.reason().equals("left browse"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(giraffe, "browse") && giraffe.phase() == Phase.HOLD,
						"not browsing: " + giraffe.reason()))
				.thenExecute(() -> mark(helper, Blocks.AIR))
				.thenWaitUntil(() -> helper.assertTrue(giraffe.action() == null, "still browsing"))
				.thenExecute(() -> helper.assertTrue(left[0], "stopped for another reason: " + giraffe.reason()))
				.thenSucceed();
	}

	/** Tired off its burrow, the marmot stays up, says why, and grazes when hungry without breaking off to rest. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void marmotStaysUpWithoutABurrowAndStillGrazes(GameTestHelper helper) {
		Grazer marmot = spawn(helper, Species.ALPINE_MARMOT, Blocks.AIR, "night");
		boolean[] said = {false};
		helper.onEachTick(() -> {
			helper.assertFalse(plays(marmot, "sleep"), "slept without a burrow");
			helper.assertFalse(marmot.reason().equals("time to rest"), "left its food for a rest it cannot take");
			said[0] |= marmot.reason().contains("tired but no burrow seen");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(said[0], "never said what it lacks: " + marmot.reason()))
				.thenWaitUntil(() -> helper.assertTrue(plays(marmot, "graze") && marmot.phase() == Phase.HOLD,
						"not grazing: " + marmot.reason()))
				.thenWaitUntil(() -> helper.assertTrue(marmot.action() == null, "graze not released"))
				.thenSucceed();
	}

	/** Their plans make do with the ground: with no place of theirs near they look for one first, then lie down. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void chamoisWithNoLedgeSleepsOnTheGround(GameTestHelper helper) {
		looksThenSleepsOnTheGround(helper, Species.ALPINE_CHAMOIS, "night", "tired but no ledge seen");
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void rabbitWithNoBurrowSleepsInTheGrass(GameTestHelper helper) {
		looksThenSleepsOnTheGround(helper, Species.EUROPEAN_RABBIT, "tired", "tired but no burrow seen");
	}

	@GameTest(structure = PAD, maxTicks = 1400, padding = 32)
	public void gullWithNoLedgeSleepsOnTheGround(GameTestHelper helper) {
		looksThenSleepsOnTheGround(helper, Species.EUROPEAN_HERRING_GULL, "night", "tired but no ledge seen");
	}

	private static void looksThenSleepsOnTheGround(GameTestHelper helper, EntityType<Grazer> type, String setting,
			String lacks) {
		Grazer mob = spawn(helper, type, Blocks.AIR, setting);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(mob.reason().contains(lacks), "never looked: " + mob.reason()))
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, "sleep") && mob.phase() == Phase.HOLD,
						"not asleep: " + mob.reason()))
				.thenSucceed();
	}

	/** Tired off its ledge with one in reach, the ibex walks there in its wander gait and sleeps on it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void ibexWalksToItsLedgeAndSleepsThere(GameTestHelper helper) {
		walksToItsPlaceAndSleeps(helper, Species.ALPINE_IBEX, LEDGE, "night", "ledge");
	}

	/** A den is its entrance (the owner's decision on #375): the badger walks to it and sleeps there by day. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void badgerWalksToItsDenAndSleepsThere(GameTestHelper helper) {
		walksToItsPlaceAndSleeps(helper, Species.BADGER, Blocks.CARPET.white(), "tired", "den");
	}

	/** Another place than its own is no rest place, however near: the marmot does not go to a roost. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void marmotDoesNotWalkToAnotherPlace(GameTestHelper helper) {
		Grazer marmot = spawn(helper, Species.ALPINE_MARMOT, Blocks.AIR, "night");
		patch(helper, 18, ROOST);
		helper.onEachTick(() -> {
			helper.assertFalse(plays(marmot, "sleep"), "slept without a burrow");
			helper.assertFalse(marmot.reason().contains("going to"), "went for a roost: " + marmot.reason());
		});
		helper.runAfterDelay(300, helper::succeed);
	}

	/** A burrow it cannot climb to does not hold it: tired beside a rock too high to jump, the marmot goes on wandering. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void marmotWandersOnWithABurrowOutOfReach(GameTestHelper helper) {
		Grazer marmot = spawn(helper, Species.ALPINE_MARMOT, Blocks.AIR, "night");
		helper.setBlock(18, FLOOR_Y + 1, 12, Blocks.STONE);
		helper.setBlock(18, FLOOR_Y + 2, 12, Blocks.STONE);
		helper.setBlock(18, FLOOR_Y + 3, 12, BURROW);
		boolean[] wandered = {false};
		helper.onEachTick(() -> {
			helper.assertFalse(plays(marmot, "sleep"), "slept without a burrow");
			wandered[0] |= marmot.reason().startsWith("wandering") && marmot.reason().contains("tired but no burrow seen");
		});
		helper.runAfterDelay(650, () -> {
			helper.assertTrue(wandered[0], "held by a burrow out of reach: " + marmot.reason());
			helper.succeed();
		});
	}

	/** A 3 by 3 patch of {@code mark} on the grass, centred {@code centre} blocks along the pad and level with the spawn point. */
	private static void patch(GameTestHelper helper, int centre, Block mark) {
		for (int x = centre - 1; x <= centre + 1; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, mark);
			}
		}
	}

	private static void walksToItsPlaceAndSleeps(GameTestHelper helper, EntityType<Grazer> type, Block mark,
			String setting, String place) {
		Grazer mob = spawn(helper, type, Blocks.AIR, setting);
		patch(helper, 18, mark);
		boolean[] said = {false};
		helper.onEachTick(() -> said[0] |= mob.reason().contains("going to its " + place));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, "sleep") && mob.phase() == Phase.HOLD,
						"not asleep: " + mob.reason()))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getBlockState(mob.blockPosition()).is(mark),
							"asleep off its " + place + " at " + helper.relativePos(mob.blockPosition()));
					helper.assertTrue(said[0], "never said it was going to its " + place);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void ibexSleepsOnItsLedge(GameTestHelper helper) {
		sleepsOnTheLedge(helper, Species.ALPINE_IBEX);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void chamoisSleepsOnItsLedge(GameTestHelper helper) {
		sleepsOnTheLedge(helper, Species.ALPINE_CHAMOIS);
	}

	/** On a ledge it is in the cliff zone, and style/sources.toml has grass on the ground only. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void ibexFindsNoGrassOnALedge(GameTestHelper helper) {
		Grazer ibex = spawn(helper, Species.ALPINE_IBEX, LEDGE, "day");
		helper.onEachTick(() -> helper.assertFalse(plays(ibex, "graze"), "grazed on a ledge"));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** The burrow goes while it lies down: it gets up again rather than sleep there, and goes on to graze. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 32)
	public void losingTheBurrowBeforeSleepGetsTheMarmotUp(GameTestHelper helper) {
		Grazer marmot = spawn(helper, Species.ALPINE_MARMOT, BURROW, "night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(marmot, "sleep") && marmot.phase() == Phase.IN, "not lying down"))
				.thenExecute(() -> mark(helper, Blocks.AIR))
				.thenExecuteAfter(1, () -> helper.assertTrue(!marmot.isHeld() && marmot.reason().equals("no burrow seen"),
						"lies on: " + marmot.reason()))
				.thenWaitUntil(() -> {
					helper.assertFalse(plays(marmot, "sleep") && marmot.phase() == Phase.HOLD, "slept without a burrow");
					helper.assertTrue(plays(marmot, "graze"), "not up and grazing: " + marmot.reason());
				})
				.thenSucceed();
	}

	/** Once asleep it sleeps on: no plan wakes it for a lost place. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void losingTheLedgeAsleepDoesNotWakeTheIbex(GameTestHelper helper) {
		Grazer ibex = spawn(helper, Species.ALPINE_IBEX, LEDGE, "night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(ibex, "sleep") && ibex.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> mark(helper, Blocks.AIR))
				.thenExecuteAfter(100, () -> helper.assertTrue(plays(ibex, "sleep") && ibex.isHeld(),
						"woke: " + ibex.reason()))
				.thenSucceed();
	}

	/** The rock goes from under it while it lies down: it is up by its plan's quick wake, not by the whole sleep clip. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void fallingWhileLyingDownGetsTheIbexUpQuickly(GameTestHelper helper) {
		Grazer ibex = spawnOnARock(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(ibex, "sleep") && ibex.phase() == Phase.IN, "not lying down"))
				.thenExecute(() -> rock(helper, Blocks.AIR, Blocks.AIR))
				.thenExecuteAfter(QUICK, () -> assertUpAfterItsFall(helper, ibex))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void pushedOffItsLedgeAsleepTheIbexGetsUpQuickly(GameTestHelper helper) {
		Grazer ibex = spawnOnARock(helper);
		double[] lay = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(ibex, "sleep") && ibex.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> lay[0] = ibex.getY())
				.thenWaitUntil(() -> {
					ibex.setDeltaMovement(0.4, ibex.getDeltaMovement().y, 0);
					helper.assertTrue(ibex.getY() < lay[0] - 0.1, "still on its ledge");
				})
				.thenExecuteAfter(QUICK, () -> assertUpAfterItsFall(helper, ibex))
				.thenSucceed();
	}

	/** Knocked up a little and back onto its ledge, it has not fallen off and sleeps on. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aKnockThatEndsOnTheLedgeDoesNotWakeTheIbex(GameTestHelper helper) {
		Grazer ibex = spawnOnARock(helper);
		boolean[] lifted = {false};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(ibex, "sleep") && ibex.phase() == Phase.HOLD, "not asleep"))
				.thenExecute(() -> ibex.setDeltaMovement(0, 0.4, 0))
				.thenExecuteFor(40, () -> {
					lifted[0] |= !ibex.onGround();
					helper.assertTrue(plays(ibex, "sleep") && ibex.isHeld(), "woke: " + ibex.reason());
				})
				.thenExecute(() -> helper.assertTrue(lifted[0] && ibex.onGround(), "never knocked up and back"))
				.thenSucceed();
	}

	/** The parrot sleeps at its roost off the ground, at night and by day when tired, then comes down and wanders. */
	// Up to half a minute of preening at a time may come before the walk down.
	@GameTest(structure = PAD, maxTicks = 3600, padding = 32)
	public void parrotSleepsAtItsRoostThenComesDown(GameTestHelper helper) {
		Grazer parrot = spawn(helper, Species.PARROT, Blocks.AIR, "tired");
		for (int x = 11; x <= 13; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, Blocks.OAK_LOG);
				helper.setBlock(x, FLOOR_Y + 2, z, ROOST);
			}
		}
		double grass = parrot.getY();
		parrot.snapTo(parrot.getX(), grass + 1 + 1 / 16.0, parrot.getZ());
		helper.startSequence()
				.thenWaitUntil(() -> asleepOnIts(helper, parrot, grass))
				.thenExecute(() -> parrot.automatic("morning"))
				.thenWaitUntil(() -> helper.assertFalse(plays(parrot, "sleep"), "still asleep by day, not tired"))
				.thenExecute(() -> parrot.automatic("night"))
				.thenWaitUntil(() -> asleepOnIts(helper, parrot, grass))
				.thenExecute(() -> parrot.automatic("morning"))
				.thenWaitUntil(() -> helper.assertTrue(parrot.getY() < grass + 0.5 && parrot.onGround(),
						"not down: " + parrot.reason()))
				.thenSucceed();
	}

	/** A path that found no way is not searched again at once: a step built to the burrow is seen a little later. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aBurrowWithNoWayUpIsNotSearchedForAgainAtOnce(GameTestHelper helper) {
		Grazer marmot = spawn(helper, Species.ALPINE_MARMOT, Blocks.AIR, "night");
		// Bare stone: with no grass to wander to it stays put and chooses again every think.
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.STONE);
			}
		}
		// Two up: as high as it looks for a place, and higher than it steps.
		for (int y = 1; y <= 2; y++) {
			helper.setBlock(18, FLOOR_Y + y, 12, Blocks.STONE);
		}
		helper.setBlock(18, FLOOR_Y + 3, 12, BURROW);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> helper.setBlock(17, FLOOR_Y + 1, 12, Blocks.STONE))
				.thenExecuteFor(50, () -> helper.assertFalse(marmot.reason().contains("going to its burrow"),
						"searched again at once: " + marmot.reason()))
				.thenWaitUntil(() -> helper.assertTrue(marmot.reason().contains("going to its burrow"), marmot.reason()))
				.thenSucceed();
	}

	private static void asleepOnIts(GameTestHelper helper, Grazer parrot, double grass) {
		helper.assertTrue(plays(parrot, "sleep") && parrot.phase() == Phase.HOLD, "not asleep: " + parrot.reason());
		helper.assertTrue(parrot.getY() > grass + 1, "asleep on the ground");
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void parrotDoesNotSleepOnOrdinaryGround(GameTestHelper helper) {
		staysUp(helper, Blocks.AIR, "tired but no roost seen");
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void parrotDoesNotSleepOnALedge(GameTestHelper helper) {
		staysUp(helper, LEDGE, "tired but at ledge, needs roost");
	}

	private static void staysUp(GameTestHelper helper, Block mark, String why) {
		Grazer parrot = spawn(helper, Species.PARROT, mark, "night");
		boolean[] said = {false};
		helper.onEachTick(() -> {
			helper.assertFalse(plays(parrot, "sleep"), "slept without a roost");
			said[0] |= parrot.reason().contains(why);
		});
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(said[0], "never said what it lacks: " + parrot.reason());
			helper.succeed();
		});
	}

	/** Ticks for a fall of {@link #ROCK_TOP} blocks and the hurry after it; the sleep clip released takes far longer. */
	private static final int QUICK = 30;
	private static final int ROCK_TOP = 3;

	private static void assertUpAfterItsFall(GameTestHelper helper, Grazer ibex) {
		helper.assertFalse(plays(ibex, "sleep"), "still in its sleep clip, " + ibex.phase() + ", "
				+ ibex.secondsLeftIfReleased() + " s left: " + ibex.reason());
		helper.assertTrue(ibex.onGround(), "still falling");
	}

	/** A tired ibex on the ledge on top of a rock, the grass below it. */
	private static Grazer spawnOnARock(GameTestHelper helper) {
		Grazer ibex = spawn(helper, Species.ALPINE_IBEX, Blocks.AIR, "night");
		rock(helper, Blocks.STONE, LEDGE);
		ibex.snapTo(ibex.getX(), ibex.getY() + ROCK_TOP, ibex.getZ());
		return ibex;
	}

	private static void rock(GameTestHelper helper, Block stone, Block top) {
		for (int x = 11; x <= 13; x++) {
			for (int z = 11; z <= 13; z++) {
				for (int y = 1; y <= ROCK_TOP; y++) {
					helper.setBlock(x, FLOOR_Y + y, z, stone);
				}
				helper.setBlock(x, FLOOR_Y + ROCK_TOP + 1, z, top);
			}
		}
	}

	private static void feedsThenReleases(GameTestHelper helper, EntityType<Grazer> type, Block food, String clip) {
		Grazer mob = spawn(helper, type, food, "day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, clip) && mob.phase() == Phase.HOLD,
						"not feeding: " + mob.reason()))
				.thenWaitUntil(() -> helper.assertTrue(mob.action() == null, clip + " not released"))
				.thenExecute(() -> helper.assertTrue(mob.needs().hunger() < 0.3, "still hungry " + mob.needs()))
				.thenSucceed();
	}

	private static void sleepsOnTheLedge(GameTestHelper helper, EntityType<Grazer> type) {
		Grazer mob = spawn(helper, type, LEDGE, "night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(plays(mob, "sleep") && mob.phase() == Phase.HOLD,
						"not asleep: " + mob.reason()))
				.thenSucceed();
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, Block mark, String setting) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		mark(helper, mark);
		Grazer mob = helper.spawnWithNoFreeWill(type, CENTRE);
		mob.automatic(setting);
		return mob;
	}

	private static void mark(GameTestHelper helper, Block mark) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y + 1, z, mark);
			}
		}
	}

	private static boolean plays(Grazer mob, String clip) {
		return mob.action() != null && mob.action().name().equals(clip);
	}
}
