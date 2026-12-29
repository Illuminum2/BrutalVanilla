package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.DonkeyPlan;
import brutalvanilla.lab.gen.MuskOxPlan;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A donkey does not get used to a wolf that stands about near it: its patience over, it moves off and only then goes
 * about its day. One asleep does not trouble it, and one with nowhere to go stays on guard. A musk ox is no prey to one wolf
 * and outweighs it, but does not get used to one that stays after its warning either.
 */
public final class CloseWatchGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	private static final Vec3 WOLF = new Vec3(8.5, 2.0, 12.5);
	private static final int GONE = DonkeyPlan.PLAN.threats().alert().goneTicks();
	private static final List<String> DAY = List.of("graze", "idle", "wander");
	/** From where it notices a wolf that does nothing: a third of its alert's distance. */
	private static final double NEAR = DonkeyPlan.PLAN.threats().alert().within() / 3;

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40)
	public void movesOffFromFourBlocks(GameTestHelper helper) {
		movesOff(helper, new Vec3(4, 0, 0));
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40)
	public void movesOffFromFiveBlocks(GameTestHelper helper) {
		movesOff(helper, new Vec3(0, 0, 5));
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40)
	public void movesOffFromSevenBlocks(GameTestHelper helper) {
		movesOff(helper, new Vec3(5, 0, -5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 40)
	public void warnedOneIsNoCompanyAtThreeBlocks(GameTestHelper helper) {
		staysWaryOfOneItWarned(helper, new Vec3(3, 0, 0));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 40)
	public void warnedOneIsNoCompanyAtFiveBlocks(GameTestHelper helper) {
		staysWaryOfOneItWarned(helper, new Vec3(0, 0, -5));
	}

	/** It grazes where it is, hungry beside a wolf that sleeps. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40)
	public void grazesBesideOneAsleep(GameTestHelper helper) {
		floor(helper);
		Grazer wolf = wolf(helper);
		helper.onEachTick(() -> wolf.drives(0, 1, false));
		Grazer[] donkey = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.behaviour().equals("sleep"), "awake: " + wolf.reason()))
				.thenExecute(() -> donkey[0] = donkey(helper, new Vec3(5, 0, 0)))
				.thenExecute(() -> donkey[0].drives(1, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(donkey[0].behaviour().equals("graze"), "does not graze: " + donkey[0].reason()))
				.thenExecute(() -> helper.assertTrue(donkey[0].distanceTo(wolf) < NEAR, "went " + donkey[0].distanceTo(wolf) + " off"))
				.thenSucceed();
	}

	/** In a pen with the wolf, at its far end. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 40)
	public void staysOnGuardInACorner(GameTestHelper helper) {
		floor(helper);
		pen(helper);
		Grazer wolf = wolf(helper);
		helper.onEachTick(() -> stands(wolf));
		Grazer donkey = donkey(helper, new Vec3(4.2, 0, 0));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("alert"), "not alert: " + donkey.reason()))
				.thenExecute(() -> donkey.drives(1, 0, false))
				.thenExecuteFor(3 * GONE, () -> helper.assertTrue(donkey.behaviour().equals("alert"),
						donkey.behaviour() + ": " + donkey.reason()))
				.thenSucceed();
	}

	/** It never goes off to feed from a corner, and looks for a way ever more seldom. */
	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 40)
	public void looksForAWayOffEverMoreSeldom(GameTestHelper helper) {
		floor(helper);
		pen(helper);
		Grazer wolf = wolf(helper);
		helper.onEachTick(() -> stands(wolf));
		Grazer donkey = donkey(helper, new Vec3(4.2, 0, 0));
		TickCost cost = TickCost.watch(donkey);
		int[] looks = {0}, first = {0};
		helper.onEachTick(() -> {
			if (donkey.reason().startsWith("watches") || donkey.behaviour().equals("alert")) {
				looks[0] += cost.paths > 0 ? 1 : 0;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(looks[0] > 0, "has not looked: " + donkey.reason()))
				.thenExecuteAfter(18 * SECOND, () -> first[0] = looks[0])
				.thenExecuteAfter(36 * SECOND, () -> {
					TickCost.forget(List.of(donkey));
					helper.assertTrue(first[0] <= 4 && looks[0] - first[0] <= 4, first[0] + " looks in 18 s, then "
							+ (looks[0] - first[0]) + " in 36 s");
				})
				.thenSucceed();
	}

	/** One that follows a player does no harm to the livestock beside it: while that hunts nothing it feeds there. */
	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = 40)
	public void aDonkeyGrazesBesideAnOwnedWolfThatStands(GameTestHelper helper) {
		floor(helper);
		pen(helper);
		Grazer wolf = wolf(helper);
		ServerPlayer player = TemptGameTest.player(helper, 22, Items.STICK);
		wolf.setOwner(player);
		helper.onEachTick(() -> stands(wolf));
		Grazer donkey = donkey(helper, new Vec3(3.5, 0, 0));
		helper.onEachTick(() -> donkey.drives(1, 0, false));
		int[] ate = {0};
		helper.onEachTick(() -> ate[0] += donkey.behaviour().startsWith("graze") && donkey.distanceTo(wolf) < NEAR ? 1 : 0);
		helper.succeedWhen(() -> {
			helper.assertTrue(ate[0] > 5 * SECOND, "grazed " + ate[0] + " ticks: " + donkey.behaviour() + ", "
					+ donkey.reason() + ", " + donkey.distanceTo(wolf) + " from the wolf, " + wolf.behaviour() + " " + wolf.reason());
			TemptGameTest.remove(helper, player);
		});
	}

	private static void movesOff(GameTestHelper helper, Vec3 away) {
		floor(helper);
		Grazer wolf = wolf(helper);
		Grazer donkey = donkey(helper, away);
		int[] near = {0};
		helper.onEachTick(() -> {
			stands(wolf);
			near[0] = donkey.behaviour().equals("graze") && donkey.distanceTo(wolf) < NEAR ? near[0] + 1 : 0;
			// It may bow its head before its next look at the wolf.
			helper.assertTrue(near[0] <= 2 * SECOND, "grazes on " + donkey.distanceTo(wolf) + " from the wolf: " + donkey.reason());
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("alert"), "not alert: " + donkey.reason()))
				.thenExecute(() -> donkey.drives(1, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(donkey.behaviour().equals("graze") && donkey.distanceTo(wolf) >= NEAR,
						donkey.behaviour() + " " + donkey.distanceTo(wolf) + " from the wolf: " + donkey.reason()))
				.thenSucceed();
	}

	/** The wolf outlasts its charges, and stays. */
	private static void staysWaryOfOneItWarned(GameTestHelper helper, Vec3 away) {
		floor(helper);
		Grazer wolf = wolf(helper);
		wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		wolf.setHealth(1000);
		wolf.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		helper.onEachTick(() -> stands(wolf));
		Grazer ox = helper.spawnWithNoFreeWill(Species.MUSK_OX, WOLF.add(away));
		ox.automatic("morning");
		double near = MuskOxPlan.PLAN.threats().warn().within();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ox.behaviour().equals("warn"), "does not warn: " + ox.reason()))
				.thenExecute(() -> ox.drives(1, 0, false))
				.thenExecuteFor(60 * SECOND, () -> helper.assertTrue(
						DAY.stream().noneMatch(ox.behaviour()::equals) || ox.reason().startsWith("moves off") || ox.distanceTo(wolf) >= near,
						ox.behaviour() + " " + ox.distanceTo(wolf) + " from the wolf: " + ox.reason()))
				.thenSucceed();
	}

	/** Awake, fed and rested, it goes nowhere. */
	private static void stands(Grazer wolf) {
		wolf.drives(0, 0, false);
		wolf.getNavigation().stop();
	}

	private static Grazer wolf(GameTestHelper helper) {
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, WOLF);
		wolf.automatic("morning");
		return wolf;
	}

	private static Grazer donkey(GameTestHelper helper, Vec3 away) {
		Grazer donkey = helper.spawnWithNoFreeWill(Species.DONKEY, WOLF.add(away));
		donkey.automatic("morning");
		return donkey;
	}

	/** Round the wolf, three wide and seven long. */
	private static void pen(GameTestHelper helper) {
		for (int x = 6; x <= 14; x++) {
			for (int z = 10; z <= 14; z++) {
				if (x == 6 || x == 14 || z == 10 || z == 14) {
					helper.setBlock(x, 2, z, Blocks.STONE);
					helper.setBlock(x, 3, z, Blocks.STONE);
				}
			}
		}
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}
}
