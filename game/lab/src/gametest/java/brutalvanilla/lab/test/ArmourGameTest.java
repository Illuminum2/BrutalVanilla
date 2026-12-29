package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.MobAnimation.Phase;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What {@code defence = ["armour"]} in a plan is worth: a closed ball is shut to an animal's teeth and weakens a weapon, a
 * hide weakens both, and nothing keeps out a fall or magic. The hunter that cannot open the ball leaves it.
 */
public final class ArmourGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 PREY = new Vec3(12.5, 2, 12.5);
	private static final Vec3 BESIDE = new Vec3(12.5, 2, 14.5);
	private static final Vec3 HUNTER = new Vec3(12.5, 2, 4.5);
	/** An iron sword's. */
	private static final float HIT = 6;
	private static final int LEFT_ALONE = 200;

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void noAnimalBitesIntoAClosedBall(GameTestHelper helper) {
		Grazer ball = live(helper, Species.THREE_BANDED_ARMADILLO);
		Mob vanilla = helper.spawnWithNoFreeWill(EntityTypes.WOLF, BESIDE);
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, BESIDE);
		helper.startSequence()
				.thenWaitUntil(() -> closed(helper, ball))
				.thenExecute(() -> {
					Vec3 moves = ball.getDeltaMovement();
					for (Mob biter : new Mob[] {vanilla, wolf}) {
						ball.damageCooldownTime = 0;
						biter.doHurtTarget(helper.getLevel(), ball);
						helper.assertTrue(ball.getHealth() == ball.getMaxHealth(), "bitten by " + biter);
						helper.assertTrue(ball.getDeltaMovement().equals(moves), "thrown about by " + biter);
					}
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aClosedBallWeakensAWeaponButNoFallOrMagic(GameTestHelper helper) {
		Grazer ball = live(helper, Species.THREE_BANDED_ARMADILLO);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, BESIDE);
		helper.startSequence()
				.thenWaitUntil(() -> closed(helper, ball))
				.thenExecute(() -> {
					float hit = takes(helper, ball, weapon(helper));
					helper.assertTrue(hit > 0 && hit < HIT / 2, "a sword took " + hit);
					passes(helper, ball);
				})
				.thenSucceed();
	}

	/** Its hide or carapace is always on, and worth less than the ball. */
	@GameTest(structure = PAD, padding = 32)
	public void aHideWeakensAWeaponLessThanABall(GameTestHelper helper) {
		for (EntityType<Grazer> type : List.of(Species.CROCODILE, Species.GREEN_SEA_TURTLE,
				Species.THREE_BANDED_ARMADILLO)) {
			Grazer open = still(helper, type);
			helper.runAfterDelay(2, () -> {
				float hit = takes(helper, open, weapon(helper));
				helper.assertTrue(hit > HIT / 2 && hit < HIT, type + ": a sword took " + hit);
				passes(helper, open);
			});
		}
		helper.runAfterDelay(3, helper::succeed);
	}

	/** Its shell is soft: its plan names no defence. */
	@GameTest(structure = PAD, padding = 32)
	public void aYoungOneHasNoArmour(GameTestHelper helper) {
		Grazer young = still(helper, Species.THREE_BANDED_ARMADILLO);
		young.setForm(AnimatedMob.YOUNG);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(takes(helper, young, weapon(helper)) == HIT, "protected");
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1500, padding = 48)
	public void aHungryWolfGivesUpAClosedBall(GameTestHelper helper) {
		Grazer ball = live(helper, Species.THREE_BANDED_ARMADILLO);
		Grazer wolf = hungryWolf(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.reason().contains("cannot bite into"),
						"goes on: " + wolf.reason() + ", the ball has " + ball.getHealth()))
				.thenExecuteFor(LEFT_ALONE, () -> helper.assertTrue(wolf.getTarget() != ball, "back at it: " + wolf.reason()))
				.thenExecute(() -> helper.assertTrue(ball.getHealth() == ball.getMaxHealth(), "bitten"))
				.thenSucceed();
	}

	/** The ball hangs over the edge of a step: a path to the block beside it ends too far off for a bite. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48)
	public void aHungryWolfGetsAtABallUpAStep(GameTestHelper helper) {
		Grazer ball = live(helper, Species.THREE_BANDED_ARMADILLO);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 13; z < PAD_SIZE; z++) {
				helper.setBlock(x, 2, z, Blocks.STONE);
			}
		}
		// Its side to the wolf, where it is narrowest.
		ball.snapTo(helper.absoluteVec(PREY.add(0, 1, 0.42)), 90, 0);
		ball.setYBodyRot(ball.getYRot());
		Grazer wolf = hungryWolf(helper);
		wolf.setPos(helper.absoluteVec(PREY.add(0, 0, -1)));
		helper.succeedWhen(() -> helper.assertTrue(wolf.reason().contains("cannot bite into"),
				"goes on: " + wolf.reason() + ", " + wolf.distanceTo(ball) + " off"));
	}

	/** Without its routine it never closes. */
	@GameTest(structure = PAD, maxTicks = 1500, padding = 48)
	public void aHungryWolfKillsAnOpenOne(GameTestHelper helper) {
		Grazer open = still(helper, Species.THREE_BANDED_ARMADILLO);
		Grazer wolf = hungryWolf(helper);
		helper.succeedWhen(() -> helper.assertTrue(!open.isAlive(), open.getHealth() + " health; " + wolf.reason()));
	}

	private static void closed(GameTestHelper helper, Grazer mob) {
		helper.assertTrue(mob.behaviour().equals("roll_up") && mob.phase() == Phase.HOLD,
				"not closed: " + mob.behaviour() + ", " + mob.reason());
	}

	private static void passes(GameTestHelper helper, Grazer mob) {
		var sources = helper.getLevel().damageSources();
		for (DamageSource source : new DamageSource[] {sources.fall(), sources.magic(), sources.drown()}) {
			float took = takes(helper, mob, source);
			helper.assertTrue(took == HIT, source + " took " + took);
		}
	}

	private static DamageSource weapon(GameTestHelper helper) {
		return helper.getLevel().damageSources().playerAttack(helper.makeMockPlayer(GameType.SURVIVAL));
	}

	/** What a hit of {@link #HIT} costs it, unhurt as it is before. */
	private static float takes(GameTestHelper helper, Grazer mob, DamageSource source) {
		mob.setHealth(mob.getMaxHealth());
		mob.damageCooldownTime = 0;
		mob.hurtServer(helper.getLevel(), source, HIT);
		return mob.getMaxHealth() - mob.getHealth();
	}

	private static Grazer hungryWolf(GameTestHelper helper) {
		Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, HUNTER);
		wolf.automatic("morning");
		wolf.drives(1, 0, false);
		return wolf;
	}

	private static Grazer live(GameTestHelper helper, EntityType<Grazer> type) {
		Grazer mob = still(helper, type);
		mob.automatic("morning");
		return mob;
	}

	private static Grazer still(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(type, PREY);
		mob.manual();
		return mob;
	}
}
