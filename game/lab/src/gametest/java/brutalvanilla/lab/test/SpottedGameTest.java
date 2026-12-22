package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.TigerPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A stalk ends once its prey has spotted the hunter ({@code spotted}). Prey takes no cat for a threat otherwise, but sees
 * one that stalks it from a third of its threats' range, unless its head is down. Prey without a routine never notices:
 * {@link HunterGameTest}.
 */
public final class SpottedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/** Its alert reaches 24 blocks, so it sees the tiger from 8: no sooner, then it runs. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aTigerGivesUpOnADeerThatSeesItFromNear(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(9.5, 0, 0));
		tiger.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> {
			boolean aware = deer.said("tiger at ");
			if (!aware) {
				// It would else walk about and meet the tiger, or graze and miss it.
				deer.routine.drives(0, 0, false);
				deer.mob.getNavigation().stop();
				helper.assertTrue(tiger.mob.distanceTo(deer.mob) > 7.5, "not seen: " + deer.trace);
			} else if (deer.seenAt == 0) {
				deer.seenAt = tiger.mob.distanceTo(deer.mob);
			}
		});
		givesUp(helper, tiger, deer, "spotted by the red_deer", () -> helper.assertTrue(deer.seenAt <= 8.2,
				"seen from " + deer.seenAt + ": " + deer.trace));
	}

	/** Its head is down, so the tiger gets to its strike. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aGrazingDeerDoesNotSeeTheTiger(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(6, 0, 0));
		helper.onEachTick(() -> deer.routine.drives(1, 0, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.routine.behaviour().equals("graze"), "no meal: " + deer.trace))
				.thenExecute(() -> tiger.routine.drives(0.8, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(tiger.said("close enough to strike"), "no strike: " + tiger.trace))
				.thenExecute(() -> helper.assertFalse(tiger.said("spotted"), "spotted: " + deer.trace))
				.thenSucceed();
	}

	/** A swimmer ashore sees its hunter by the same rule. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aPolarBearGivesUpOnASealThatSeesIt(GameTestHelper helper) {
		grass(helper);
		var bear = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, START);
		var seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, START.add(8, 0, 0));
		seal.automatic("morning");
		bear.routine.drives(0.8, 0, false);
		helper.succeedWhen(() -> helper.assertTrue(bear.said("spotted by the grey_seal"),
				"not given up: " + bear.trace + ", seal " + seal.behaviour() + ": " + seal.reason()));
	}

	/** The zebra does not see the lion as a threat, but the alarm of one of its herd is about it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aLionGivesUpOnAZebraThatHeardAnAlarmAboutIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(8, 0, 0));
		var sentry = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(8, 0, 10));
		sentry.manual();
		lion.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.routine.behaviour().equals("hunt"), "no hunt: " + lion.trace))
				.thenExecute(() -> {
					sentry.earTarget(lion.mob);
					zebra.routine.hear(GroundRoutine.ALARM, sentry);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.said("spotted by the plains_zebra"),
						"not given up: " + lion.trace))
				.thenSucceed();
	}

	/** Nothing tags a hyena as a threat, but one that runs at it is one: the deer is off before the first bite. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aDeerRunsFromAHyenaThatChargesIt(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START.add(-3, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		helper.startSequence()
				.thenIdle(2 * SECOND)
				.thenExecute(() -> {
					helper.assertFalse(deer.said("hyena"), "minds a hyena that does not hunt: " + deer.trace);
					hyena.routine.drives(0.9, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(deer.trace.getLast().contains("flee: "), "does not run: " + deer.trace
						+ ", hyena " + hyena.trace))
				.thenExecute(() -> helper.assertTrue(deer.mob.getHealth() == deer.mob.getMaxHealth(),
						"ran only once it was bitten: " + deer.trace))
				.thenSucceed();
	}

	/** Its flight ends after 10 to 20 seconds. With the hyena still after it, it is off again at once, bitten or not. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aDeerRunsOnWhileAHyenaChasesIt(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START.add(-3, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		deer.mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		deer.mob.setHealth(1000);
		hyena.routine.drives(0.9, 0, false);
		int[] flights = {0};
		int[] stood = {0};
		helper.onEachTick(() -> {
			// The hits are not what it runs from here.
			deer.mob.setLastHurtByMob(null);
			boolean chased = hyena.routine.behaviour().equals("hunt") && hyena.mob.distanceTo(deer.mob) < 12;
			if (deer.mob.flight() != null) {
				flights[0] += flights[0] == 0 || stood[0] > 0 ? 1 : 0;
				stood[0] = 0;
			} else if (flights[0] > 0 && chased) {
				helper.assertTrue(++stood[0] <= SECOND, "stands while it is chased: " + deer.trace);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(flights[0] >= 2, flights[0] + " flights: " + deer.trace
				+ ", hyena " + hyena.trace));
	}

	/** It gives up once, unhurt prey, and does not start the same stalk again. */
	private static void givesUp(GameTestHelper helper, Animal hunter, Animal prey, String why, Runnable then) {
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said(why), "not given up: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					then.run();
					helper.assertTrue(prey.mob.getHealth() == prey.mob.getMaxHealth(), "hurt: " + hunter.trace);
					helper.assertFalse(hunter.routine.behaviour().equals("hunt"), "stalks on: " + hunter.trace);
					helper.assertTrue(hunter.trace.stream().filter(t -> t.contains(" hunt: hungry")).count() == 1,
							"tried again: " + hunter.trace);
				})
				.thenSucceed();
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** One whose routine the test ticks itself, at the middle of the day. */
	private static final class Animal {
		final Grazer mob;
		final GroundRoutine routine;
		final List<String> trace = new ArrayList<>();
		/** Blocks to the hunter when it first saw it. */
		double seenAt;

		Animal(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 at) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
			routine.drives(0, 0, false);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					routine.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.DAY);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}
	}
}
