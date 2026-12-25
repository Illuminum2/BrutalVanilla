package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.GroundCalls;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.SignalDelivery.Channel;
import brutalvanilla.kit.SignalDelivery.Relation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BearPlan;
import brutalvanilla.lab.gen.GreyWolfPlan;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The lab's species that hunt for their only food (#450), each by its own generated plan: hungry, it kills another of
 * the lab's animals and eats it. Then the ground routine around a hunt: rest, a threat, water, and no prey.
 */
public final class HunterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aDomesticCatFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.DOMESTIC_CAT, Species.RED_SQUIRREL, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aEurasianLynxFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.EURASIAN_LYNX, Species.ALPINE_CHAMOIS, 8);
	}

	/** It hunts only with its pack within 10 blocks. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aGoblinFeedsByHunting(GameTestHelper helper) {
		helper.spawnWithNoFreeWill(Species.GOBLIN, START.add(0, 0, -5)).manual();
		feeds(helper, Species.GOBLIN, Species.CHICKEN, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aGreyWolfFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.GREY_WOLF, Species.DOMESTIC_SHEEP, 8);
	}

	/** Thrown up by the last blow, the body is out of reach for a moment: the wolf waits for it to land. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aGreyWolfWaitsForAFallingCarcass(GameTestHelper helper) {
		var wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, START);
		Vec3[] lies = {null};
		int[] held = {0};
		helper.onEachTick(() -> {
			if (wolf.behaviour().equals("eat_kill") && held[0] < 18) {
				helper.getLevel().getEntitiesOfClass(Carcass.class, wolf.getBoundingBox().inflate(6))
						.forEach(body -> {
							lies[0] = lies[0] == null ? body.position() : lies[0];
							body.setPos(++held[0] < 18 ? lies[0].add(0, 2.5, 0) : lies[0]);
						});
			}
			helper.assertFalse(wolf.reason().equals("left its kill"), "left its kill");
		});
		fed(helper, wolf, Species.DOMESTIC_SHEEP, 8)
				.thenExecute(() -> helper.assertTrue(held[0] == 18, "not held up: " + held[0])).thenSucceed();
	}

	/** Farther than the 16 blocks the game looks for a path by itself. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aGreyWolfReachesPrey22BlocksAway(GameTestHelper helper) {
		var wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, START.add(-5, 0, 0));
		helper.onEachTick(() -> helper.assertFalse(wolf.reason().contains("no path"), wolf.reason()));
		fed(helper, wolf, Species.DOMESTIC_SHEEP, 17).thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aSabreToothedTigerFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.SABRE_TOOTHED_TIGER, Species.RED_DEER, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aLionFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.LION, Species.PLAINS_ZEBRA, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.TIGER, Species.RED_DEER, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void anOcelotFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.OCELOT, Species.CHICKEN, 8);
	}

	/** It pounces on the frog, then digs it out: the first scrape lands the hit. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aFennecFoxFeedsByHunting(GameTestHelper helper) {
		feeds(helper, Species.FENNEC_FOX, Species.COMMON_FROG, 8);
	}

	/** Its diet ends at 60 kg: it goes past the grown deer beside it and takes the calf, which it eats. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aLynxTakesADeerCalfAndLeavesTheDeer(GameTestHelper helper) {
		var deer = still(helper, Species.RED_DEER, 5);
		var lynx = helper.spawnWithNoFreeWill(Species.EURASIAN_LYNX, START);
		fed(helper, lynx, Species.RED_DEER, 9, AnimatedMob.YOUNG)
				.thenExecute(() -> helper.assertTrue(deer.getHealth() == deer.getMaxHealth(), "bit the grown deer too"))
				.thenSucceed();
	}

	/** Beside a feed the hunt comes first, as it starts at a higher hunger. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aBearHuntsWhenVeryHungry(GameTestHelper helper) {
		feeds(helper, Species.BEAR, Species.RED_DEER, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aPolarBearHuntsWhenVeryHungry(GameTestHelper helper) {
		feeds(helper, Species.POLAR_BEAR, Species.GREY_SEAL, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aSpottedHyenaHuntsWhenVeryHungry(GameTestHelper helper) {
		feeds(helper, Species.SPOTTED_HYENA, Species.PLAINS_ZEBRA, 8);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aWildBoarHuntsWhenVeryHungry(GameTestHelper helper) {
		feeds(helper, Species.WILD_BOAR, Species.CHICKEN, 8);
	}

	/** From 4 blocks it leaps onto its prey, which it would else have to run to. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aLionLeapsOntoItsPrey(GameTestHelper helper) {
		var lion = new Hunter(helper, Species.LION, LionPlan.PLAN);
		var zebra = still(helper, Species.PLAINS_ZEBRA, 5);
		lion.routine.drives(0.8, 0, false);
		Vec3[] crouched = {null};
		int[] ticks = {0};
		helper.onEachTick(() -> {
			Clip clip = lion.mob.action();
			if (clip != null && clip.name().equals("pounce") && ticks[0]++ < clip.loopEnd() * SECOND) {
				helper.assertTrue(crouched[0] == null || lion.mob.position().distanceTo(crouched[0]) < 0.1,
						"slides in its crouch: " + lion.trace);
				crouched[0] = lion.mob.position();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.said("prey in reach"), "no strike: " + lion.trace))
				.thenExecute(() -> {
					// Only the pounce's hit can have hurt it by now; its knockback may cost a step before the bite.
					helper.assertTrue(zebra.getHealth() < zebra.getMaxHealth(), "the leap did not reach it: " + lion.trace);
					helper.assertTrue(lion.mob.position().distanceTo(crouched[0]) > 1, "did not leap: " + lion.trace);
					// Crouch 1.8 s, leap until 0.7 s after it, then no more than 0.25 s and a tick or two for the rest.
					helper.assertTrue(ticks[0] <= 2.95 * SECOND, "stood in its pounce for " + ticks[0] + " ticks");
				})
				.thenWaitUntil(() -> helper.assertTrue(!zebra.isAlive(), "not killed: " + lion.trace))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aLeapLetsGoOfPreyCarriedOffAFewBlocks(GameTestHelper helper) {
		letsGo(helper, 5, 3);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aLeapLetsGoOfPreyCarriedFarOff(GameTestHelper helper) {
		letsGo(helper, 4, 11);
	}

	/** Its leap has landed and holds the prey; carried off, that moves as before, whatever the hunter does. */
	private static void letsGo(GameTestHelper helper, double from, double off) {
		var lion = new Hunter(helper, Species.LION, LionPlan.PLAN);
		var zebra = still(helper, Species.PLAINS_ZEBRA, from);
		lion.routine.drives(0.8, 0, false);
		Vec3 step = new Vec3(0, 0, 0.2);
		Vec3[] at = {null};
		double[] ran = {0, 0};
		helper.onEachTick(() -> {
			if (zebra.getHealth() == zebra.getMaxHealth()) {
				return;
			}
			int since = at[0] == null ? 0 : (int) (helper.getTick() - (long) ran[1]);
			if (at[0] == null) {
				ran[1] = helper.getTick();
				at[0] = lion.mob.position().add(off + 1, 0, 0);
				zebra.setPos(at[0]);
			} else if (since == 2) {
				at[0] = zebra.position();
			} else if (since == 8) {
				ran[0] = zebra.position().distanceTo(at[0]);
			}
			zebra.setDeltaMovement(step);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(at[0] != null && helper.getTick() - ran[1] > 8, "no leap: " + lion.trace);
			helper.assertTrue(ran[0] > 0.5, "slowed from afar, ran " + ran[0] + ": " + lion.trace);
		});
	}

	/** A pounce that lands in reach costs one hit of its normal damage, then the bite costs another. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aPounceInReachHurtsOnceBeforeTheBite(GameTestHelper helper) {
		var lion = new Hunter(helper, Species.LION, LionPlan.PLAN);
		var zebra = still(helper, Species.PLAINS_ZEBRA, 5);
		lion.routine.drives(0.8, 0, false);
		float[] health = {zebra.getHealth()};
		List<String> hits = new ArrayList<>();
		int[] bites = {0};
		boolean[] biting = {false};
		// The bites begun when its prey lost health the second time.
		int[] second = {0};
		helper.onEachTick(() -> {
			boolean bite = lion.mob.action() != null && lion.mob.action().name().equals("attack");
			bites[0] += bite && !biting[0] ? 1 : 0;
			biting[0] = bite;
			if (zebra.getHealth() < health[0]) {
				Clip clip = lion.mob.action();
				hits.add((clip == null ? "none" : clip.name()) + " " + (health[0] - zebra.getHealth()));
				health[0] = zebra.getHealth();
				second[0] = hits.size() == 2 ? bites[0] : second[0];
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hits.size() >= 2, "no bite after the pounce: " + hits + " " + lion.trace);
			float damage = (float) lion.mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
			helper.assertTrue(hits.get(0).equals("pounce " + damage), "pounce hit: " + hits);
			helper.assertFalse(hits.get(1).startsWith("pounce"), "hit twice in its pounce: " + hits);
			// The game ignores an equal hit just after another: the first bite must not be lost to that.
			helper.assertTrue(second[0] == 1, "a bite did nothing: " + second[0] + " " + lion.trace);
		});
	}

	/** Its prey is gone from where it aimed: the leap costs it nothing. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aPounceThatLandsShortDoesNotHurt(GameTestHelper helper) {
		var lion = new Hunter(helper, Species.LION, LionPlan.PLAN);
		var zebra = still(helper, Species.PLAINS_ZEBRA, 5);
		lion.routine.drives(0.8, 0, false);
		Vec3 from = lion.mob.position();
		helper.startSequence()
				// It has aimed once it moves in its pounce.
				.thenWaitUntil(() -> helper.assertTrue(lion.mob.action() != null && lion.mob.action().name().equals("pounce")
						&& lion.mob.position().distanceTo(from) > 0.3, "no leap: " + lion.trace))
				.thenExecute(() -> zebra.snapTo(zebra.getX() + 8, zebra.getY(), zebra.getZ()))
				.thenWaitUntil(() -> helper.assertTrue(lion.said("prey out of reach"), "no chase: " + lion.trace))
				.thenExecute(() -> helper.assertTrue(zebra.getHealth() == zebra.getMaxHealth(), "hurt: " + lion.trace))
				.thenSucceed();
	}

	/** Its strike has no crouch: from close by too it runs up to its prey while it plays, and hits by its mark. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aPolarBearsRushHitsFromCloseBy(GameTestHelper helper) {
		var bear = new Hunter(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN);
		var sheep = still(helper, Species.DOMESTIC_SHEEP, 2.7);
		bear.routine.drives(0.9, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sheep.getHealth() < sheep.getMaxHealth(), "no hit: " + bear.trace))
				.thenExecute(() -> helper.assertFalse(bear.said("prey out of reach") || bear.said("prey in reach"),
						"its rush did not hit: " + bear.trace))
				.thenSucceed();
	}

	/** A sheep outweighs the cub of 25 kg, not the bear it grows into: from then on it is hungry enough for it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aGrownCubHuntsByItsNewWeight(GameTestHelper helper) {
		var bear = new Hunter(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, AnimatedMob.YOUNG);
		still(helper, Species.DOMESTIC_SHEEP, 10);
		// Held there: it grows, and hungry enough a cub takes the sheep too.
		helper.onEachTick(() -> bear.routine.drives(0.65, 0, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bear.said("not hungry enough for the domestic_sheep"),
						"no word on the sheep: " + bear.trace))
				.thenExecute(() -> helper.assertTrue(!bear.hunts() && bear.mob.growUp(), "hunts, or has no room: " + bear.trace))
				.thenWaitUntil(() -> helper.assertTrue(bear.hunts(), "still hunts as a cub: " + bear.trace))
				.thenSucceed();
	}

	/** One whose pounce kills goes to its meal without a bite. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aPounceThatKillsLeadsToTheMeal(GameTestHelper helper) {
		var lion = new Hunter(helper, Species.LION, LionPlan.PLAN);
		var zebra = still(helper, Species.PLAINS_ZEBRA, 5);
		zebra.setHealth(1);
		lion.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!zebra.isAlive(), "not killed: " + lion.trace))
				.thenExecute(() -> helper.assertTrue(lion.mob.action() != null && lion.mob.action().name().equals("pounce"),
						"not by the pounce: " + lion.trace))
				.thenWaitUntil(() -> helper.assertTrue(lion.routine.behaviour().equals("eat_kill"), "no meal: " + lion.trace))
				.thenExecute(() -> helper.assertFalse(lion.said("prey in reach"), "bit it too: " + lion.trace))
				.thenSucceed();
	}

	/** Only a little hungry, it leaves the deer alone. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void aPeckishBearDoesNotHunt(GameTestHelper helper) {
		var bear = new Hunter(helper, Species.BEAR, BearPlan.PLAN);
		still(helper, Species.RED_DEER, 8);
		helper.onEachTick(() -> {
			bear.routine.drives(0.5, 0, false);
			helper.assertFalse(bear.hunts(), "hunts: " + bear.trace);
		});
		helper.runAfterDelay(300, helper::succeed);
	}

	/** Its groom starts after {@code eat_kill}, which belongs to the hunt and is no feed of its plan. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aSandCatGroomsAfterItsKill(GameTestHelper helper) {
		var cat = helper.spawnWithNoFreeWill(Species.SAND_CAT, START);
		fed(helper, cat, Species.CHICKEN, 8)
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("groom"), "no groom: " + cat.reason()))
				.thenSucceed();
	}

	/** More tired than hungry it sleeps, with prey in front of it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void aTiredHunterRestsFirst(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		var sheep = still(helper, Species.DOMESTIC_SHEEP, 8);
		wolf.routine.drives(0.7, 0.9, false);
		helper.onEachTick(() -> helper.assertFalse(wolf.hunts(), "hunted: " + wolf.trace));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.routine.behaviour().equals("sleep"), "awake: " + wolf.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(sheep.getHealth() == sheep.getMaxHealth(), "hurt"))
				.thenSucceed();
	}

	/** Tired beyond its hunger on the hunt, it lets the prey go and sleeps. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aStrongerDriveToRestEndsAHunt(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		still(helper, Species.DOMESTIC_SHEEP, 10);
		wolf.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.hunts(), "no hunt: " + wolf.trace))
				.thenExecute(() -> wolf.routine.drives(0.7, 0.9, false))
				.thenWaitUntil(() -> helper.assertTrue(wolf.said("time to rest")
						&& wolf.routine.behaviour().equals("sleep"), "did not sleep: " + wolf.trace))
				.thenSucceed();
	}

	/** Also at its kill: it leaves the meal instead of going back to it again and again. */
	@GameTest(structure = PAD, maxTicks = 9600, padding = 40)
	public void aStrongerDriveToRestEndsAMeal(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		still(helper, Species.CHICKEN, 6);
		wolf.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.routine.behaviour().equals("eat_kill")
						&& wolf.mob.phase() == MobAnimation.Phase.HOLD, "not eating: " + wolf.trace))
				.thenExecute(() -> wolf.routine.drives(0, 0.9, false))
				.thenWaitUntil(() -> helper.assertTrue(wolf.routine.behaviour().equals("sleep"),
						"did not sleep: " + wolf.trace))
				.thenExecute(() -> helper.assertTrue(wolf.trace.stream().filter(t -> t.endsWith("eating")).count() == 1,
						"went back to its meal: " + wolf.trace))
				// Rested and hungry it comes back once, as its plan's returns allow.
				.thenExecute(() -> wolf.routine.drives(0.8, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(wolf.trace.stream().filter(t -> t.endsWith("eating")).count() == 2,
						"did not come back to its kill: " + wolf.trace))
				.thenSucceed();
	}

	/** With threat responses in its plan a threat ends the hunt; once it is gone the hunt starts over. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aThreatInterruptsAHunt(GameTestHelper helper) {
		GroundPlan plan = GreyWolfPlan.PLAN;
		var alert = new GroundPlan.Alert("alert", null, 6, false, false, 3 * SECOND);
		var watchful = new GroundPlan(plan.wander(), plan.feeds(), plan.rest(), null,
				new GroundPlan.Threats(alert, null, null, null), null, GroundPlan.Recovery.of(alert), null, List.of(), plan.hunt());
		var wolf = new Hunter(helper, watchful);
		var sheep = still(helper, Species.DOMESTIC_SHEEP, 10);
		wolf.routine.drives(0.8, 0, false);
		Mob[] threat = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.hunts(), "no hunt: " + wolf.trace))
				.thenExecute(() -> threat[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, START.add(1, 0, 3)))
				.thenWaitUntil(() -> helper.assertTrue(wolf.routine.behaviour().equals("alert"), "not alert: " + wolf.trace))
				.thenExecute(() -> {
					helper.assertTrue(sheep.isAlive() && !wolf.hunts(), "still hunts: " + wolf.trace);
					threat[0].discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(!sheep.isAlive(), "not killed after the threat: " + wolf.trace))
				.thenSucceed();
	}

	/** Hit on the hunt it strikes back at once: its threat response comes before the pause its hunt makes after a hit. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aHitOnTheHuntIsAnswered(GameTestHelper helper) {
		GroundPlan plan = GreyWolfPlan.PLAN;
		var alert = new GroundPlan.Alert("alert", null, 6, false, false, 3 * SECOND);
		var defend = new GroundPlan.Defend("defend", "attack", plan.hunt().hunt().chase().gait().speed(), 3 * SECOND,
				5 * SECOND, 16);
		var wolf = new Hunter(helper, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(), null,
				new GroundPlan.Threats(alert, null, defend, null), null, GroundPlan.Recovery.of(alert), null, List.of(), plan.hunt()));
		still(helper, Species.DOMESTIC_SHEEP, 14);
		wolf.routine.drives(0.8, 0, false);
		Mob[] attacker = {null};
		int[] hitAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.hunts(), "no hunt: " + wolf.trace))
				.thenExecute(() -> {
					attacker[0] = helper.spawnWithNoFreeWill(EntityTypes.PIG, START.add(1, 0, 2));
					wolf.mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(attacker[0]), 1);
					hitAt[0] = wolf.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(attacker[0].getLastHurtByMob() == wolf.mob, "no answer: " + wolf.trace))
				.thenExecute(() -> helper.assertTrue(wolf.mob.tickCount - hitAt[0] < 3 * SECOND, "late: " + wolf.trace))
				.thenSucceed();
	}

	/** Also at its kill, which stays its own meanwhile: the strike lands on the attacker. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 40)
	public void aHitAtItsKillIsAnswered(GameTestHelper helper) {
		GroundPlan plan = GreyWolfPlan.PLAN;
		var alert = new GroundPlan.Alert("alert", null, 6, false, false, 3 * SECOND);
		var defend = new GroundPlan.Defend("defend", "attack", plan.hunt().hunt().chase().gait().speed(), 3 * SECOND,
				5 * SECOND, 16);
		var wolf = new Hunter(helper, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(), null,
				new GroundPlan.Threats(alert, null, defend, null), null, GroundPlan.Recovery.of(alert), null, List.of(), plan.hunt()));
		still(helper, Species.CHICKEN, 6);
		wolf.routine.drives(0.8, 0, false);
		Mob[] attacker = {null};
		int[] hitAt = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.eats(), "not eating: " + wolf.trace))
				.thenExecute(() -> {
					attacker[0] = helper.spawnWithNoFreeWill(EntityTypes.PIG, wolf.beside(3));
					wolf.mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(attacker[0]), 1);
					hitAt[0] = wolf.mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(attacker[0].getLastHurtByMob() == wolf.mob,
						"its strike did nothing: " + wolf.trace))
				.thenExecute(() -> helper.assertTrue(attacker[0].getHealth() < attacker[0].getMaxHealth()
						&& wolf.mob.tickCount - hitAt[0] < 5 * SECOND, "late, or no damage: " + wolf.trace))
				.thenSucceed();
	}

	/** Its call at a threat sounds at its kill too: the ocelot behind the wall can only hear it. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 40)
	public void aCallAtItsKillIsHeard(GameTestHelper helper) {
		GroundPlan plan = GreyWolfPlan.PLAN;
		var alert = new GroundPlan.Alert("alert", null, 6, false, false, 3 * SECOND);
		var howl = new GroundCalls.Call("howl", "howl", 0, GroundTime.Gate.ANY,
				new GroundCalls.Sends(GroundRoutine.NOISE, Set.of(Channel.HEARD), 24, Map.of(Relation.OTHER, GroundCalls.ALERT)))
				.at(new GroundCalls.AtAlert(6, null, false, false));
		var wolf = new Hunter(helper, new GroundPlan(plan.wander(), plan.feeds(), plan.rest(), null,
				new GroundPlan.Threats(alert, null, null, null), null, GroundPlan.Recovery.of(alert), null, List.of(howl), plan.hunt()));
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int y = 2; y < 6; y++) {
				helper.setBlock(x, y, 6, Blocks.STONE);
			}
		}
		still(helper, Species.CHICKEN, 6);
		wolf.routine.drives(0.8, 0, false);
		Grazer[] ocelot = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.eats(), "not eating: " + wolf.trace))
				.thenExecute(() -> {
					// Only now, as the chase is a noise too.
					ocelot[0] = helper.spawnWithNoFreeWill(Species.OCELOT, new Vec3(12.5, 2, 2.5));
					ocelot[0].automatic("morning");
					helper.spawnWithNoFreeWill(EntityTypes.WOLF, wolf.beside(4));
				})
				.thenWaitUntil(() -> helper.assertTrue(ocelot[0].reason().equals("a noise nearby"),
						"heard nothing: " + ocelot[0].reason() + ", wolf " + wolf.trace))
				.thenExecute(() -> helper.assertTrue(wolf.routine.behaviour().equals("alert") && !wolf.said("finished eating"),
						"not a call at its kill: " + wolf.trace))
				.thenSucceed();
	}

	/** Swept off its feet, it gives the hunt up. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void deepWaterEndsAHunt(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		still(helper, Species.DOMESTIC_SHEEP, 14);
		for (int x = 4; x <= 10; x++) {
			for (int z = 2; z <= 8; z++) {
				for (int y = 2; y <= 5; y++) {
					boolean edge = x == 4 || x == 10 || z == 2 || z == 8;
					helper.setBlock(x, y, z, edge ? Blocks.STONE : Blocks.WATER);
				}
			}
		}
		wolf.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.hunts(), "no hunt: " + wolf.trace))
				.thenExecute(() -> {
					Vec3 pool = helper.absoluteVec(new Vec3(7.5, 2.5, 5.5));
					wolf.mob.snapTo(pool.x, pool.y, pool.z);
				})
				.thenWaitUntil(() -> helper.assertTrue(wolf.said("water") && !wolf.hunts(), "hunts on: " + wolf.trace))
				.thenSucceed();
	}

	/** Its reason says why it does not hunt while it wanders hungry. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aHungryHunterWithoutPreySaysSo(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		wolf.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(wolf.said("hungry but no prey"), "no reason: " + wolf.trace))
				.thenExecute(() -> helper.assertFalse(wolf.hunts(), "hunts nothing"))
				.thenSucceed();
	}

	/** Hungry by its own generated routine, it kills {@code prey} that stands still, and eats until it is fed. */
	/** A wall hides the grey wolf, a threat to it, so only the noise of the chase stops it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void anOcelotFreezesAtTheNoiseOfAChase(GameTestHelper helper) {
		var wolf = new Hunter(helper, GreyWolfPlan.PLAN);
		still(helper, Species.DOMESTIC_SHEEP, 12);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int y = 2; y < 5; y++) {
				helper.setBlock(x, y, 15, Blocks.STONE);
			}
		}
		Grazer ocelot = helper.spawnWithNoFreeWill(Species.OCELOT, START.add(5, 0, 5));
		ocelot.automatic("morning");
		wolf.routine.drives(0.8, 0, false);
		helper.succeedWhen(() -> {
			helper.assertTrue(ocelot.behaviour().equals("freeze") && ocelot.reason().equals("a noise nearby"),
					ocelot.behaviour() + ": " + ocelot.reason() + ", wolf " + wolf.trace);
			helper.assertTrue(wolf.hunts(), "it froze without a hunt: " + wolf.trace);
		});
	}

	private static void feeds(GameTestHelper helper, EntityType<Grazer> hunter, EntityType<Grazer> prey, double away) {
		fed(helper, helper.spawnWithNoFreeWill(hunter, START), prey, away).thenSucceed();
	}

	private static GameTestSequence fed(GameTestHelper helper, Grazer mob, EntityType<Grazer> prey, double away) {
		return fed(helper, mob, prey, away, AnimatedMob.MAIN);
	}

	private static GameTestSequence fed(GameTestHelper helper, Grazer mob, EntityType<Grazer> prey, double away, String form) {
		grass(helper);
		mob.automatic("day");
		var target = still(helper, prey, away);
		target.setForm(form);
		List<String> trace = trace(helper, mob, () -> mob.behaviour() + ": " + mob.reason());
		return helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!target.isAlive(), "not killed: " + trace))
				.thenExecute(() -> {
					helper.assertTrue(target.getLastHurtByMob() == mob, "killed by something else");
					helper.assertTrue(mob.needs().hunger() > 0.75, "fed before it ate");
				})
				.thenWaitUntil(() -> helper.assertTrue(mob.behaviour().equals("eat_kill") && mob.action() != null
						&& mob.phase() == MobAnimation.Phase.HOLD, "not eating: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(mob.needs().hunger() < 0.05, "not fed: " + trace));
	}

	private static Grazer still(GameTestHelper helper, EntityType<Grazer> type, double away) {
		var mob = helper.spawnWithNoFreeWill(type, START.add(away, 0, 0));
		mob.manual();
		return mob;
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** Each new line with the animal's age when it came. */
	private static List<String> trace(GameTestHelper helper, Grazer mob, Supplier<String> line) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> note(trace, mob, line.get()));
		return trace;
	}

	private static void note(List<String> trace, Grazer mob, String now) {
		if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
			trace.add(mob.tickCount + " " + now);
		}
	}

	/** A hunter whose routine the test ticks itself, at the middle of the day. */
	private static final class Hunter {
		final GameTestHelper helper;
		final Grazer mob;
		final GroundRoutine routine;
		final List<String> trace = new ArrayList<>();

		Hunter(GameTestHelper helper, GroundPlan plan) {
			this(helper, Species.GREY_WOLF, plan);
		}

		Hunter(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan) {
			this(helper, type, plan, AnimatedMob.MAIN);
		}

		Hunter(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, String form) {
			this.helper = helper;
			grass(helper);
			mob = helper.spawnWithNoFreeWill(type, START);
			mob.setForm(form);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					routine.mark(mark);
				}
			});
			// In one callback: the game runs a tick's callbacks in no fixed order, and some states last one tick.
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.DAY);
				note(trace, mob, routine.behaviour() + ": " + routine.reason());
			});
		}

		boolean hunts() {
			return routine.behaviour().equals("hunt");
		}

		/** On the pad, so many blocks from where it is now: a light prey may fall at the far edge. */
		Vec3 beside(double blocks) {
			return helper.relativeVec(mob.position()).add(-blocks, 0, 0);
		}

		boolean eats() {
			return routine.behaviour().equals("eat_kill") && mob.phase() == MobAnimation.Phase.HOLD;
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}
	}
}
